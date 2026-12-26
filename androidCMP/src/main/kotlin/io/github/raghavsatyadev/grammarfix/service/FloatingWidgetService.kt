package io.github.raghavsatyadev.grammarfix.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.raghavsatyadev.grammarfix.CoreApp
import io.github.raghavsatyadev.grammarfix.MainActivity
import io.github.raghavsatyadev.grammarfix.R
import io.github.raghavsatyadev.grammarfix.data.AppSettingsRepository
import io.github.raghavsatyadev.grammarfix.engine.LlmRuntime
import io.github.raghavsatyadev.grammarfix.engine.TextSuggestion
import io.github.raghavsatyadev.grammarfix.engine.ToneCheck
import io.github.raghavsatyadev.grammarfix.engine.ToneDetector
import io.github.raghavsatyadev.grammarfix.engine.TonePresetRepository
import io.github.raghavsatyadev.grammarfix.service.GrammarAccessibilityService.ApplyResult
import io.github.raghavsatyadev.grammarfix.ui.LocalDockSpace
import io.github.raghavsatyadev.grammarfix.ui.OverlayRewriter
import io.github.raghavsatyadev.grammarfix.ui.RewriteResult
import io.github.raghavsatyadev.grammarfix.ui.SuggestionOverlay
import io.github.raghavsatyadev.grammarfix.ui.SuggestionOverlayActions
import io.github.raghavsatyadev.grammarfix.ui.SuggestionOverlayState
import io.github.raghavsatyadev.grammarfix.ui.isDocked
import io.github.raghavsatyadev.grammarfix.utils.PermissionUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/**
 * Draws the floating suggestion overlay ([SuggestionOverlay]) above other apps.
 *
 * A Compose view in a service window has no activity to take its lifecycle and saved state from, so
 * the service provides both.
 */
class FloatingWidgetService : Service(), LifecycleOwner, SavedStateRegistryOwner {

  private val lifecycleRegistry = LifecycleRegistry(this)
  override val lifecycle: Lifecycle
    get() = lifecycleRegistry

  private val savedStateController = SavedStateRegistryController.create(this)
  override val savedStateRegistry: SavedStateRegistry
    get() = savedStateController.savedStateRegistry

  private val state = MutableStateFlow<SuggestionOverlayState>(SuggestionOverlayState.Idle)
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val rewriter by lazy { OverlayRewriter(LlmRuntime.engine, scope) }
  private val toneDetector: ToneDetector? by lazy {
    runCatching { KoinPlatform.getKoin().get<ToneDetector>() }.getOrNull()
  }
  private val settings: AppSettingsRepository? by lazy {
    runCatching { KoinPlatform.getKoin().get<AppSettingsRepository>() }.getOrNull()
  }

  private var beneathRewrite: SuggestionOverlayState? = null
  private var windowHost: OverlayWindowHost? = null

  override fun onCreate() {
    savedStateController.performAttach()
    savedStateController.performRestore(null)
    super.onCreate()
    lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    instance = this
    _running.value = true
    (application as? CoreApp)?.modelUnloader?.onAssistantRunning(true)
    startForegroundServiceWithNotification()
    initOverlayWindow()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      stopSelf()
      return START_NOT_STICKY
    }
    return START_STICKY
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    windowHost?.onConfigurationChanged(newConfig, state.value.isDocked)
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun startForegroundServiceWithNotification() {
    val channelId = "floating_widget_channel"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          channelId,
          getString(R.string.channel_floating_widget_name),
          NotificationManager.IMPORTANCE_LOW,
        )
      getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    val openAppIntent =
      Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    val openPendingIntent =
      PendingIntent.getActivity(
        this,
        0,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val stopIntent = Intent(this, FloatingWidgetService::class.java).setAction(ACTION_STOP)
    val stopPendingIntent =
      PendingIntent.getService(
        this,
        1,
        stopIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification: Notification =
      NotificationCompat.Builder(this, channelId)
        .setContentTitle(getString(R.string.notification_floating_widget_title))
        .setContentText(getString(R.string.notification_floating_widget_text))
        .setSmallIcon(R.drawable.ic_stat_grammarfix)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setContentIntent(openPendingIntent)
        .addAction(0, getString(R.string.notification_floating_widget_stop), stopPendingIntent)
        .build()

    startForeground(NOTIFICATION_ID, notification)
  }

  private fun initOverlayWindow() {
    val host =
      OverlayWindowHost(
        context = this,
        lifecycleOwner = this,
        savedStateOwner = this,
        onOutsideTouch = ::closeOnOutsideTouch,
        onDismissConfirmed = ::stopSelf,
        themeMode = settings?.themeMode,
      )
    windowHost = host

    val actions =
      SuggestionOverlayActions(
        onAccept = { index -> handle(GrammarAccessibilityService.applySuggestion(index)) },
        onDismiss = { index -> GrammarAccessibilityService.dismissSuggestion(index) },
        onAcceptAll = { handle(GrammarAccessibilityService.applyAll()) },
        onOpenSheet = ::openSheet,
        onCloseSheet = ::closeSheet,
        onDragStart = host::startDrag,
        onDrag = host::moveBy,
        onDragEnd = { host.endDrag(cancelled = false) },
        onDragCancel = { host.endDrag(cancelled = true) },
        onBubbleTap = ::onBubbleTap,
        onOpenRewrite = ::openRewrite,
        onSelectTone = { id ->
          host.setFocusable(false)
          rewriter.select(id)
        },
        onSendInstruction = { instruction ->
          host.setFocusable(false)
          rewriter.instruct(instruction)
        },
        onInstructionFocus = { focused ->
          host.setFocusable(focused)
          if (!OverlayWindowHost.SHEET_COVERS_KEYBOARD) {
            GrammarAccessibilityService.allowKeyboard(focused)
          }
          host.redock(state.value.isDocked)
        },
        onUseRewrite = ::useRewrite,
        onCloseRewrite = ::closeRewrite,
        onDetectTone = { text -> toneDetector?.detectNow(text) },
        onUndo = { handle(GrammarAccessibilityService.undo(), appliedMessage = null) },
      )
    val noTone = MutableStateFlow<ToneCheck?>(null)
    val autoOff = MutableStateFlow(false)

    scope.launch {
      rewriter.state.collect { panel ->
        if (panel != null && state.value is SuggestionOverlayState.Rewrite) setState(panel)
      }
    }

    val view =
      ComposeView(this).apply {
        setViewTreeLifecycleOwner(this@FloatingWidgetService)
        setViewTreeSavedStateRegistryOwner(this@FloatingWidgetService)
        setContent {
          val current by state.collectAsStateWithLifecycle()
          val tone by (toneDetector?.check ?: noTone).collectAsStateWithLifecycle()
          val autoDetect by
            (settings?.detectToneWhileTyping ?: autoOff).collectAsStateWithLifecycle()
          val canUndo by GrammarAccessibilityService.canUndo.collectAsStateWithLifecycle()
          val space by host.dockSpace.collectAsStateWithLifecycle()
          val themeMode = settings?.themeMode?.collectAsStateWithLifecycle()?.value
          CompositionLocalProvider(LocalDockSpace provides space) {
            SuggestionOverlay(
              current,
              actions,
              darkTheme = themeMode?.isDark ?: true,
              tone = tone,
              autoDetectTone = autoDetect,
              canUndo = canUndo,
            )
          }
        }
      }
    host.attach(view)
    if (!PermissionUtils.isAccessibilityServiceEnabled(this)) showAccessibility(on = false)
  }

  private fun openApp() {
    val intent =
      Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    try {
      startActivity(intent)
    } catch (e: Exception) {
      Log.e(TAG, "Error opening the app from the overlay", e)
    }
  }

  private fun onBubbleTap() {
    if (state.value == SuggestionOverlayState.AccessibilityOff) {
      PermissionUtils.openAccessibilitySettings(this)
      return
    }
    val text = GrammarAccessibilityService.beginRewrite()
    when (bubbleTapAction(text)) {
      BubbleTapAction.REWRITE -> openRewrite(text.orEmpty())
      BubbleTapAction.OPEN_APP -> openApp()
      BubbleTapAction.NOTHING -> Unit
    }
  }

  private fun openSheet() {
    val review = state.value as? SuggestionOverlayState.Review ?: return
    if (GrammarAccessibilityService.fieldText().isNullOrBlank()) return
    val scope = GrammarAccessibilityService.beginReview()
    setState(review.copy(open = true, scope = scope))
  }

  private fun closeSheet() {
    setState((state.value as? SuggestionOverlayState.Review)?.copy(open = false, scope = null))
  }

  private fun closeOnOutsideTouch() {
    if (!state.value.isDocked) return
    if (windowHost?.isFocusable() == true) return
    if (state.value is SuggestionOverlayState.Rewrite) closeRewrite()
    closeSheet()
  }

  private fun openRewrite() {
    val text = GrammarAccessibilityService.beginRewrite()
    if (text.isNullOrBlank()) {
      Toast.makeText(this, getString(R.string.toast_no_field), Toast.LENGTH_SHORT).show()
      return
    }
    openRewrite(text)
  }

  private fun openRewrite(text: String) {
    val tones =
      try {
        KoinPlatform.getKoin().get<TonePresetRepository>()
      } catch (e: Exception) {
        Log.e(TAG, "No tone repository for the rewrite panel", e)
        return
      }
    scope.launch {
      tones.awaitLoaded()
      if (state.value !is SuggestionOverlayState.Rewrite) beneathRewrite = state.value
      rewriter.open(text, tones.presets.value, tones.selected.value.id)
      rewriter.state.value?.let(::setState)
    }
  }

  private fun closeRewrite() {
    windowHost?.setFocusable(false)
    rewriter.close()
    val beneath = beneathRewrite
    beneathRewrite = null
    setState(beneath)
  }

  private fun useRewrite() {
    val panel = state.value as? SuggestionOverlayState.Rewrite ?: return
    val ready = panel.result as? RewriteResult.Ready ?: return
    windowHost?.setFocusable(false)
    val result = GrammarAccessibilityService.applyRewrite(panel.original, ready.text)
    if (result != ApplyResult.NO_FIELD) {
      rewriter.close()
      beneathRewrite = null
    }
    handle(result, getString(R.string.toast_rewrite_applied))
    if (result == ApplyResult.APPLIED) setState(SuggestionOverlayState.Working)
  }

  private fun handle(result: ApplyResult, appliedMessage: String? = null) {
    val message =
      when (result) {
        ApplyResult.APPLIED -> appliedMessage
        ApplyResult.STALE -> getString(R.string.toast_text_stale)
        ApplyResult.NO_FIELD -> getString(R.string.toast_no_field)
      }
    if (message != null) Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    if (result == ApplyResult.STALE && state.value is SuggestionOverlayState.Review) {
      setState(
        if (state.value.isDocked) SuggestionOverlayState.Working
        else SuggestionOverlayState.Checking
      )
    }
  }

  private fun showSuggestions(
    text: String,
    suggestions: List<TextSuggestion>,
    bounds: Rect?,
    scope: IntRange?,
  ) {
    val shown = shownOrBeneath()
    val previous = shown as? SuggestionOverlayState.Review
    val open = previous?.open ?: shown.isDocked
    val index = if (previous?.text == text) previous.index.coerceIn(0, suggestions.lastIndex) else 0
    val next = SuggestionOverlayState.Review(text, suggestions, index, open, scope.takeIf { open })
    if (!show(next)) return

    if (bounds != null && !state.value.isDocked) {
      windowHost?.positionPillAbove(bounds)
    }
  }

  private fun shownOrBeneath(): SuggestionOverlayState =
    if (state.value is SuggestionOverlayState.Rewrite) beneathRewrite ?: SuggestionOverlayState.Idle
    else state.value

  private fun show(next: SuggestionOverlayState): Boolean {
    if (state.value is SuggestionOverlayState.Rewrite) {
      beneathRewrite = next
      return false
    }
    setState(next)
    return true
  }

  /** Without the accessibility service no field can be read, so an open panel closes too. */
  private fun showAccessibility(on: Boolean) {
    if (on && state.value != SuggestionOverlayState.AccessibilityOff) return
    if (state.value is SuggestionOverlayState.Rewrite) closeRewrite()
    setState(if (on) SuggestionOverlayState.Idle else SuggestionOverlayState.AccessibilityOff)
    if (!on) windowHost?.setVisible(true)
  }

  private fun setState(next: SuggestionOverlayState?) {
    val target = next ?: SuggestionOverlayState.Idle
    val wasDocked = state.value.isDocked
    state.value = target
    if (!OverlayWindowHost.SHEET_COVERS_KEYBOARD && !wasDocked && target.isDocked) {
      GrammarAccessibilityService.hideKeyboard()
    }
    if (wasDocked && !target.isDocked) {
      GrammarAccessibilityService.endReview()
      if (!OverlayWindowHost.SHEET_COVERS_KEYBOARD) GrammarAccessibilityService.restoreKeyboard()
    }
    windowHost?.applyDockedLayout(target.isDocked)
  }

  override fun onDestroy() {
    if (!OverlayWindowHost.SHEET_COVERS_KEYBOARD && state.value.isDocked) {
      GrammarAccessibilityService.restoreKeyboard()
    }
    scope.cancel()
    toneDetector?.clear()
    lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
    windowHost?.destroy()
    windowHost = null
    if (instance == this) {
      instance = null
      _running.value = false
    }
    GrammarAccessibilityService.onAssistantStopped()
    (application as? CoreApp)?.modelUnloader?.onAssistantRunning(false)
    super.onDestroy()
  }

  companion object {
    private const val TAG = "FloatingWidgetService"
    private const val NOTIFICATION_ID = 1001
    private const val ACTION_STOP = "io.github.raghavsatyadev.grammarfix.action.STOP_ASSISTANT"

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    @Volatile
    var instance: FloatingWidgetService? = null
      private set

    fun isRunning(): Boolean = _running.value

    fun onSuggestions(
      text: String,
      suggestions: List<TextSuggestion>,
      bounds: Rect?,
      scope: IntRange? = null,
    ) {
      if (suggestions.isEmpty()) return onWordCleared(text)
      instance?.let { service ->
        service.windowHost?.post { service.showSuggestions(text, suggestions, bounds, scope) }
      }
    }

    fun onTyping() {
      val service = instance ?: return
      service.windowHost?.post {
        if (service.shownOrBeneath().isDocked) return@post
        service.show(SuggestionOverlayState.Idle)
      }
    }

    fun onChecking(text: String) {
      val service = instance ?: return
      service.windowHost?.post {
        if (service.shownOrBeneath().isDocked) return@post
        service.show(
          if (text.isBlank()) SuggestionOverlayState.Idle else SuggestionOverlayState.Checking
        )
      }
    }

    fun onError(message: String) {
      instance?.let { service ->
        service.windowHost?.post { service.show(SuggestionOverlayState.Error(message)) }
      }
    }

    fun onAccessibilityChanged(on: Boolean) {
      instance?.let { service -> service.windowHost?.post { service.showAccessibility(on) } }
    }

    fun onKeyboardMoved() {
      val service = instance ?: return
      if (!service.state.value.isDocked) return
      service.windowHost?.post { service.windowHost?.redock(service.state.value.isDocked) }
    }

    fun onOwnAppInFront(inFront: Boolean) {
      val service = instance ?: return
      service.windowHost?.post { service.windowHost?.setVisible(!inFront) }
    }

    fun onWordCleared(text: String = "") {
      instance?.let { service ->
        service.windowHost?.post {
          service.show(
            if (service.shownOrBeneath().isDocked && text.isNotBlank())
              SuggestionOverlayState.AllClear
            else SuggestionOverlayState.Idle
          )
        }
      }
    }
  }
}
