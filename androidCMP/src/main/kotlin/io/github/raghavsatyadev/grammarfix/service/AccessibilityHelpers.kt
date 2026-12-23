package io.github.raghavsatyadev.grammarfix.service

import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import io.github.raghavsatyadev.grammarfix.engine.TextAnalysis

/**
 * Whether [text] is worth running the model over, given the analysis we are already showing
 * ([analysed]) and the one already on its way ([pending], running when [isPendingActive]).
 *
 * Pure, and separate from the service, so the rule can be tested without an accessibility node.
 */
internal fun needsAnalysis(
  text: String,
  analysed: String?,
  pending: String?,
  isPendingActive: Boolean,
): Boolean = text != analysed && !(isPendingActive && text == pending)

/**
 * What the user has typed into a field, or "" when it only shows its hint.
 *
 * An empty field reports its hint as its text. Most say so with [showingHint]; WhatsApp's message
 * box does not, and its "Message" was being sent to the model the moment a chat opened.
 */
internal fun typedText(text: CharSequence?, hint: CharSequence?, showingHint: Boolean): String {
  val typed = text?.toString().orEmpty()
  return if (showingHint || (hint != null && typed == hint.toString())) "" else typed
}

/**
 * Whether a field belongs to GrammarFix itself.
 *
 * Pure, like [needsAnalysis], so the rule can be tested without an accessibility node.
 */
internal fun isOurOwnField(fieldPackage: CharSequence?, ownPackage: String): Boolean =
  fieldPackage?.contentEquals(ownPackage) == true

/**
 * Whether the user has left the field the overlay was showing fixes for.
 *
 * Only a focus or window change can mean that: a text or selection event always comes from a field.
 */
internal fun leftTheField(
  eventType: Int,
  hasFocusedField: Boolean,
  activeWindowIsOurs: Boolean,
): Boolean =
  (eventType == AccessibilityEvent.TYPE_VIEW_FOCUSED ||
    eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) &&
    !hasFocusedField &&
    !activeWindowIsOurs

/** The field before and after one change the overlay made, and the fixes it had before. */
internal data class UndoEntry(
  val before: String,
  val analysis: TextAnalysis?,
  val scope: IntRange?,
  val after: String,
  /** How many fixes this change accepted; a rewrite accepts none. */
  val acceptedFixes: Int = 0,
)

/**
 * Replaces [node]'s text with [newText], then selects [selection] or places the caret at the end.
 */
internal fun writeNodeText(
  node: AccessibilityNodeInfo,
  newText: String,
  selection: IntRange? = null,
  tag: String = "GrammarAccessService",
): Boolean {
  val args =
    Bundle().apply {
      putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, newText)
    }
  val success = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
  Log.d(tag, "Text replacement success=$success")
  if (!success) return false

  val start = selection?.first?.coerceIn(0, newText.length) ?: newText.length
  val end = selection?.let { it.last + 1 }?.coerceIn(start, newText.length) ?: newText.length
  val cursor =
    Bundle().apply {
      putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, start)
      putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, end)
    }
  node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, cursor)
  return true
}
