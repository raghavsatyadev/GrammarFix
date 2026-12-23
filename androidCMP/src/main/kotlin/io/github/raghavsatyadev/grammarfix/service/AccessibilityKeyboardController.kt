package io.github.raghavsatyadev.grammarfix.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.SHOW_MODE_AUTO
import android.accessibilityservice.AccessibilityService.SHOW_MODE_HIDDEN
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tracks soft-keyboard height and temporarily hides/restores the IME while the overlay sheet is
 * docked on Android versions where overlays cannot draw over the keyboard.
 */
internal class AccessibilityKeyboardController(
  private val service: AccessibilityService,
  private val scope: CoroutineScope,
  private val focusedEditable: () -> AccessibilityNodeInfo?,
) {
  private var keyboardWasUp = false
  private var keyboardHidden = false
  private var keyboardAllowed = false

  /**
   * The keyboard's height the last time it was up, in pixels. The docked sheet takes this exact
   * room when it hides the keyboard, so it looks like the keyboard turned into the sheet.
   */
  var lastKeyboardHeight: Int = 0
    private set

  val isKeyboardHeld: Boolean
    get() = keyboardHidden && !keyboardAllowed

  fun recordCurrentHeight() {
    imeHeight().takeIf { it > 0 }?.let { lastKeyboardHeight = it }
  }

  fun clearLastHeight() {
    lastKeyboardHeight = 0
  }

  /**
   * Hides the keyboard while the sheet is open, remembering whether it was up so [restore] puts it
   * back only if it was.
   */
  fun hide() {
    if (keyboardHidden) return
    val height = imeHeight()
    keyboardWasUp = height > 0
    if (height > 0) lastKeyboardHeight = height
    keyboardHidden = true
    keyboardAllowed = false
    service.softKeyboardController.setShowMode(SHOW_MODE_HIDDEN)
  }

  /**
   * The sheet closed: lets the keyboard back, and reopens it over the field if it was up before.
   */
  fun restore() {
    if (!keyboardHidden) return
    keyboardHidden = false
    service.softKeyboardController.setShowMode(SHOW_MODE_AUTO)
    if (!keyboardWasUp) return
    scope.launch {
      delay(KEYBOARD_RESTORE_DELAY_MS)
      if (!keyboardHidden && imeHeight() == 0) {
        focusedEditable()?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
      }
    }
  }

  /**
   * Lets the keyboard show while the rewrite panel's instruction field has focus, and hides it
   * again after. Only matters while the sheet is keeping it hidden.
   */
  fun allow(allowed: Boolean) {
    if (!keyboardHidden) return
    keyboardAllowed = allowed
    service.softKeyboardController.setShowMode(if (allowed) SHOW_MODE_AUTO else SHOW_MODE_HIDDEN)
  }

  /** How tall the on-screen keyboard is right now, in pixels, or zero when none is showing. */
  fun imeHeight(): Int {
    val ime =
      service.windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }
        ?: return 0
    val bounds = Rect().also { ime.getBoundsInScreen(it) }
    return bounds.height().coerceAtLeast(0)
  }

  private companion object {
    const val KEYBOARD_RESTORE_DELAY_MS = 250L
  }
}
