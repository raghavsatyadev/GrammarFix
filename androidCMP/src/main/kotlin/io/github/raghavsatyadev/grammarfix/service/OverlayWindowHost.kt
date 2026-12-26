package io.github.raghavsatyadev.grammarfix.service

import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.grammarfix.ui.DismissTarget
import io.github.raghavsatyadev.grammarfix.ui.DockSpace
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What tapping the idle bubble does. */
internal enum class BubbleTapAction {
  REWRITE,
  OPEN_APP,
  /** The field is empty: there is nothing to open the overlay over, so the tap does nothing. */
  NOTHING,
}

/**
 * What a tap on the idle bubble does, given the focused field's text — null when no editable field
 * of another app is focused.
 *
 * Pure, so the rule is tested without a window or an accessibility node.
 */
internal fun bubbleTapAction(fieldText: String?): BubbleTapAction =
  when {
    fieldText == null -> BubbleTapAction.OPEN_APP
    fieldText.isBlank() -> BubbleTapAction.NOTHING
    else -> BubbleTapAction.REWRITE
  }

/**
 * Owns the overlay [WindowManager] windows (main overlay + drag-to-dismiss target), their
 * positioning, docking above/over the keyboard, and configuration-change clamping.
 */
internal class OverlayWindowHost(
  private val context: Context,
  private val lifecycleOwner: LifecycleOwner,
  private val savedStateOwner: SavedStateRegistryOwner,
  private val onOutsideTouch: () -> Unit,
  private val onDismissConfirmed: () -> Unit,
  private val themeMode: StateFlow<AppThemeMode>? = null,
) {
  private val windowManager: WindowManager =
    context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

  private var overlayView: View? = null
  private var params: WindowManager.LayoutParams? = null
  private var floatingX: Int
  private var floatingY: Int
  private var docked: Boolean = false
  private var undockedWidth: Int = 0
  private var undockedHeight: Int = 0

  private val _dockSpace = MutableStateFlow(DockSpace())
  val dockSpace: StateFlow<DockSpace> = _dockSpace.asStateFlow()

  private val dismissArmed = MutableStateFlow(false)
  private var dismissView: ComposeView? = null
  private var drag: DragToDismiss? = null

  init {
    val (restingX, restingY) =
      OverlayPlacement.restingPosition(context.resources.displayMetrics.density)
    floatingX = restingX
    floatingY = restingY
  }

  fun attach(composeView: ComposeView) {
    val root =
      object : FrameLayout(context) {
        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
          if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onOutsideTouch()
            return true
          }
          return super.dispatchTouchEvent(event)
        }
      }
    root.setViewTreeLifecycleOwner(lifecycleOwner)
    root.setViewTreeSavedStateRegistryOwner(savedStateOwner)
    root.addView(composeView)
    overlayView = root

    params =
      WindowManager.LayoutParams(
          WindowManager.LayoutParams.WRAP_CONTENT,
          WindowManager.LayoutParams.WRAP_CONTENT,
          overlayWindowType(),
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
          PixelFormat.TRANSLUCENT,
        )
        .apply {
          gravity = Gravity.TOP or Gravity.START
          x = floatingX
          y = floatingY
          softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        }

    try {
      windowManager.addView(root, params)
    } catch (e: Exception) {
      Log.e(TAG, "Error adding overlay window", e)
    }
  }

  fun post(action: () -> Unit) {
    overlayView?.post(action)
  }

  fun setVisible(visible: Boolean) {
    overlayView?.visibility = if (visible) View.VISIBLE else View.GONE
  }

  fun isFocusable(): Boolean =
    params?.let { it.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE == 0 } ?: false

  fun setFocusable(focusable: Boolean) {
    val p = params ?: return
    val flags =
      if (focusable) p.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
      else p.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
    if (flags == p.flags) return
    p.flags = flags
    updateWindowLayout()
  }

  fun applyDockedLayout(docked: Boolean) {
    val p = params ?: return
    val wasDocked = this.docked
    if (docked) {
      if (!wasDocked) recordUndockedSize()
      this.docked = true
    } else {
      if (!wasDocked) recordUndockedSize()
      this.docked = false
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      p.fitInsetsTypes = if (docked) 0 else WindowInsets.Type.systemBars()
    }
    if (docked) {
      p.width = WindowManager.LayoutParams.MATCH_PARENT
      p.gravity = Gravity.BOTTOM or Gravity.START
      p.x = 0
      p.y = dockOffset()
      _dockSpace.value = dockSpaceFor(p.y)
    } else {
      p.width = WindowManager.LayoutParams.WRAP_CONTENT
      p.gravity = Gravity.TOP or Gravity.START
      clampFloatingPosition()
      p.x = floatingX
      p.y = floatingY
    }
    updateWindowLayout()
  }

  fun positionPillAbove(bounds: Rect) {
    val pillTop = OverlayPlacement.pillTopFor(bounds.top, context.resources.displayMetrics.density)
    if (pillTop != null) {
      floatingY = pillTop
      clampFloatingPosition()
      params?.y = floatingY
      updateWindowLayout()
    }
  }

  fun redock(isDocked: Boolean) {
    val p = params ?: return
    if (!isDocked) return
    val y = dockOffset()
    _dockSpace.value = dockSpaceFor(y)
    if (p.y == y) return
    p.y = y
    updateWindowLayout()
  }

  fun onConfigurationChanged(
    @Suppress("UNUSED_PARAMETER") newConfig: Configuration,
    isDocked: Boolean,
  ) {
    if (drag != null) endDrag(cancelled = true)
    GrammarAccessibilityService.clearLastKeyboardHeight()
    val p = params ?: return
    if (isDocked) {
      val y = dockOffset()
      _dockSpace.value = dockSpaceFor(y)
      p.y = y
    } else {
      if (!docked) recordUndockedSize()
      clampFloatingPosition()
      p.x = floatingX
      p.y = floatingY
    }
    updateWindowLayout()
  }

  private fun recordUndockedSize() {
    val view = overlayView ?: return
    // Right after undocking the view still has the sheet's size until the next layout pass.
    if (view.isLayoutRequested) return
    if (view.width > 0) undockedWidth = view.width
    if (view.height > 0) undockedHeight = view.height
  }

  private fun clampFloatingPosition() {
    val (screenW, screenH) = screenSize()
    val maxX = (screenW - undockedWidth).coerceAtLeast(0)
    val maxY = (screenH - undockedHeight).coerceAtLeast(0)
    floatingX = floatingX.coerceIn(0, maxX)
    floatingY = floatingY.coerceIn(0, maxY)
  }

  fun startDrag() {
    val p = params ?: return
    val bounds = screenSize()
    drag =
      DragToDismiss.forScreen(bounds.first, bounds.second, context.resources.displayMetrics.density)
        .apply { start(p.x, p.y) }
    dismissArmed.value = false

    if (dismissView != null) return
    val view =
      ComposeView(context).apply {
        setViewTreeLifecycleOwner(lifecycleOwner)
        setViewTreeSavedStateRegistryOwner(savedStateOwner)
        setContent {
          val armed by dismissArmed.collectAsStateWithLifecycle()
          val mode = themeMode?.collectAsStateWithLifecycle()?.value
          DismissTarget(armed, darkTheme = mode?.isDark ?: true)
        }
      }
    val targetParams =
      WindowManager.LayoutParams(
          WindowManager.LayoutParams.MATCH_PARENT,
          WindowManager.LayoutParams.WRAP_CONTENT,
          overlayWindowType(),
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
          PixelFormat.TRANSLUCENT,
        )
        .apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL }
    try {
      windowManager.addView(view, targetParams)
      dismissView = view
    } catch (e: Exception) {
      Log.e(TAG, "Error adding the close target window", e)
    }
  }

  fun moveBy(delta: Offset) {
    val p = params ?: return
    val session = drag
    if (session == null) {
      p.x += delta.x.toInt()
      p.y += delta.y.toInt()
    } else {
      val view = overlayView
      val at = session.move(delta.x.toInt(), delta.y.toInt(), view?.width ?: 0, view?.height ?: 0)
      p.x = at.x
      p.y = at.y
      dismissArmed.value = session.isArmed
    }
    if (!docked) recordUndockedSize()
    floatingX = p.x
    floatingY = p.y
    updateWindowLayout()
  }

  fun endDrag(cancelled: Boolean) {
    val dismiss = drag?.end(cancelled) == true
    drag = null
    dismissArmed.value = false
    removeDismissTarget()
    if (!dismiss) return
    val view = overlayView
    if (view != null) view.post { onDismissConfirmed() } else onDismissConfirmed()
  }

  fun destroy() {
    removeDismissTarget()
    drag = null
    overlayView?.let { view ->
      try {
        windowManager.removeView(view)
      } catch (e: Exception) {
        Log.e(TAG, "Error removing overlay view", e)
      }
    }
    overlayView = null
  }

  private fun removeDismissTarget() {
    val view = dismissView ?: return
    dismissView = null
    try {
      windowManager.removeView(view)
    } catch (e: Exception) {
      Log.e(TAG, "Error removing the close target window", e)
    }
  }

  private fun dockOffset(): Int {
    val ownKeyboard =
      if (SHEET_COVERS_KEYBOARD) isFocusable() else !GrammarAccessibilityService.keyboardHeld()
    val keyboard = if (ownKeyboard) GrammarAccessibilityService.keyboardHeight() else 0
    return when {
      keyboard > 0 -> keyboard
      GrammarAccessibilityService.lastKeyboardHeight() > 0 -> 0
      else -> navigationBarHeight()
    }
  }

  private fun dockSpaceFor(offset: Int): DockSpace {
    val density = context.resources.displayMetrics.density
    val (_, screenH) = screenSize()
    val topInset = statusBarHeight()
    val availablePx = (screenH - offset - topInset - (16 * density).toInt()).coerceAtLeast(1)
    val maxHeight: Dp = (availablePx / density).dp
    val keyboard =
      GrammarAccessibilityService.keyboardHeight().takeIf { it > 0 }
        ?: GrammarAccessibilityService.lastKeyboardHeight()
    if (offset != 0 || keyboard == 0) {
      return DockSpace(maxHeight = maxHeight)
    }
    val minHeight = (keyboard / density).dp.coerceAtMost(maxHeight)
    return DockSpace(
      minHeight = minHeight,
      bottomInset = (navigationBarHeight() / density).dp,
      maxHeight = maxHeight,
    )
  }

  private fun navigationBarHeight(): Int {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return 0
    val insets = windowManager.currentWindowMetrics.windowInsets
    return insets.getInsets(WindowInsets.Type.navigationBars()).bottom
  }

  private fun statusBarHeight(): Int {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return 0
    val insets = windowManager.currentWindowMetrics.windowInsets
    return insets.getInsets(WindowInsets.Type.statusBars()).top
  }

  private fun screenSize(): Pair<Int, Int> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = windowManager.currentWindowMetrics.bounds
      bounds.width() to bounds.height()
    } else {
      val metrics = DisplayMetrics()
      @Suppress("DEPRECATION") windowManager.defaultDisplay.getRealMetrics(metrics)
      metrics.widthPixels to metrics.heightPixels
    }

  private fun updateWindowLayout() {
    if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED) return
    try {
      windowManager.updateViewLayout(overlayView, params)
    } catch (e: Exception) {
      Log.e(TAG, "Error updating window layout", e)
    }
  }

  private fun overlayWindowType(): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
      @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
    }

  companion object {
    private const val TAG = "OverlayWindowHost"
    val SHEET_COVERS_KEYBOARD = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  }
}
