package io.github.raghavsatyadev.grammarfix

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.ui.UpdateDialog
import io.github.raghavsatyadev.grammarfix.data.AppSettingsRepository
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import io.github.raghavsatyadev.grammarfix.service.FloatingWidgetService
import io.github.raghavsatyadev.grammarfix.service.ModelDownloadForegroundService
import io.github.raghavsatyadev.grammarfix.ui.GrammarFixApp
import io.github.raghavsatyadev.grammarfix.ui.setup.AssistantSetup
import io.github.raghavsatyadev.grammarfix.update.rememberUpdateStrings
import io.github.raghavsatyadev.grammarfix.utils.PermissionUtils
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

  private val settings: AppSettingsRepository by inject()

  private val updates: AppUpdates
    get() = (application as CoreApp).appUpdates

  override fun onCreate(savedInstanceState: Bundle?) {
    val splashScreen = installSplashScreen()
    splashScreen.setKeepOnScreenCondition { settings.onboardingDone.value == null }
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)

    setContent {
      val context = LocalContext.current
      val themeMode by settings.themeMode.collectAsStateWithLifecycle()
      val dark = themeMode.isDark
      LaunchedEffect(dark) {
        val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
      }
      val onboardingDone by settings.onboardingDone.collectAsStateWithLifecycle()
      val firstContentLoaded = onboardingDone != null
      ReportDrawnWhen { firstContentLoaded }
      var hasOverlayPermission by remember {
        mutableStateOf(PermissionUtils.hasOverlayPermission(context))
      }
      var isAccessibilityEnabled by remember {
        mutableStateOf(PermissionUtils.isAccessibilityServiceEnabled(context))
      }
      val isAssistantRunning by FloatingWidgetService.running.collectAsStateWithLifecycle()

      var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }
      var pendingActionKind by rememberSaveable { mutableStateOf<String?>(null) }
      var pendingDownloadUrl by rememberSaveable { mutableStateOf<String?>(null) }

      fun runPendingAction(kind: String, downloadUrl: String?) {
        when (kind) {
          PENDING_START_ASSISTANT -> startAssistant(context)
          PENDING_START_DOWNLOAD ->
            ModelDownloadForegroundService.startDownload(context, downloadUrl.orEmpty())
        }
      }

      val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
          val kind = pendingActionKind
          val url = pendingDownloadUrl
          pendingActionKind = null
          pendingDownloadUrl = null
          if (kind != null) runPendingAction(kind, url)
        }

      fun withNotificationPermissionThen(kind: String, downloadUrl: String? = null) {
        if (
          Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedNotificationPermission &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
              PackageManager.PERMISSION_GRANTED
        ) {
          askedNotificationPermission = true
          pendingActionKind = kind
          pendingDownloadUrl = downloadUrl
          notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
          runPendingAction(kind, downloadUrl)
        }
      }

      LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasOverlayPermission = PermissionUtils.hasOverlayPermission(context)
        isAccessibilityEnabled = PermissionUtils.isAccessibilityServiceEnabled(context)
      }

      GrammarFixApp(
        showDeveloperTools = BuildConfig.DEBUG,
        onStartModelDownload = { url ->
          withNotificationPermissionThen(PENDING_START_DOWNLOAD, url)
        },
        onPauseModelDownload = { ModelDownloadForegroundService.pauseDownload(context) },
        assistantSetup =
          AssistantSetup(
            hasOverlayPermission = hasOverlayPermission,
            isAccessibilityEnabled = isAccessibilityEnabled,
            isAssistantRunning = isAssistantRunning,
            onOpenOverlaySettings = { PermissionUtils.openOverlayPermissionSettings(context) },
            onOpenAccessibilitySettings = { PermissionUtils.openAccessibilitySettings(context) },
            onStartAssistant = {
              if (PermissionUtils.hasOverlayPermission(context)) {
                withNotificationPermissionThen(PENDING_START_ASSISTANT)
              } else {
                PermissionUtils.openOverlayPermissionSettings(context)
              }
            },
            onStopAssistant = {
              context.stopService(Intent(context, FloatingWidgetService::class.java))
            },
            onCheckForUpdates = if (updates.isEnabled) ({ updates.check(manual = true) }) else null,
          ),
      )

      if (updates.isEnabled) {
        LaunchedEffect(onboardingDone) { if (onboardingDone == true) updates.check(manual = false) }
        AppTheme(darkTheme = dark) { UpdateDialog(updates, strings = rememberUpdateStrings()) }
      }
    }
  }

  private fun startAssistant(context: Context) {
    val intent = Intent(context, FloatingWidgetService::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.startForegroundService(intent)
    } else {
      context.startService(intent)
    }
  }

  private companion object {
    const val PENDING_START_ASSISTANT = "start_assistant"
    const val PENDING_START_DOWNLOAD = "start_download"
  }
}
