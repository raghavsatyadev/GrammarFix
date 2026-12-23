package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.engine.DiffItem
import io.github.raghavsatyadev.grammarfix.engine.TextSuggestion
import io.github.raghavsatyadev.grammarfix.engine.TonePreset
import io.github.raghavsatyadev.grammarfix.engine.isWithin

/** What the floating overlay shows. */
@Immutable
sealed interface SuggestionOverlayState {
  /** Watching the focused field; nothing to suggest. */
  data object Idle : SuggestionOverlayState

  /** The user typed; the model is checking the new text. */
  data object Checking : SuggestionOverlayState

  /**
   * Fixes waiting to be reviewed.
   *
   * [text] is the text they were found in. The sheet reads each fix inside that sentence rather
   * than on its own, so the overlay needs the whole of it, not just the words that change.
   */
  data class Review(
    val text: String,
    val items: List<TextSuggestion>,
    /** Which fix the sheet is showing. */
    val index: Int = 0,
    /** The sheet is open, instead of the collapsed pill. */
    val open: Boolean = false,
    /**
     * The text the user selected when the sheet opened. The sheet then offers only the fixes inside
     * it; null covers the whole text.
     */
    val scope: IntRange? = null,
  ) : SuggestionOverlayState {
    val current: TextSuggestion?
      get() = items.getOrNull(index)

    /** The fixes the sheet lists, each with its index in [items]. */
    val visible: List<IndexedValue<TextSuggestion>>
      get() = items.withIndex().filter { it.value.isWithin(scope) }

    /** The text the sheet speaks for: the selection, or all of [text]. */
    val scopedText: String
      get() =
        scope?.let {
          text.substring(it.first.coerceIn(0, text.length), (it.last + 1).coerceIn(0, text.length))
        } ?: text
  }

  /** A fix was applied; the sheet holds its place while the text is checked again. */
  data object Working : SuggestionOverlayState

  /** The sheet is open and every fix has been handled; says so instead of vanishing. */
  data object AllClear : SuggestionOverlayState

  /**
   * The rewrite panel (#31): the whole of [original] rewritten in one tone, picked from a row of
   * chips, or by an instruction the user typed.
   *
   * It opens from the review sheet's header and shares its frame, so it replaces the sheet in place
   * rather than appearing as a second window.
   */
  data class Rewrite(
    /** The field's text when the panel opened; every chip rewrites this, never a rewrite of it. */
    val original: String,
    /** Built-in tones and the user's own, in the order the Tones tab lists them. */
    val tones: List<TonePreset>,
    /**
     * The tone behind [result]: a chip's id, or [DefaultTonePresets.INSTRUCTION_ID] for a typed
     * instruction, in which case no chip is selected.
     */
    val selectedId: String,
    /** The typed instruction behind [result]. Shown as the title; never stored anywhere. */
    val instruction: String? = null,
    val result: RewriteResult = RewriteResult.Loading,
  ) : SuggestionOverlayState

  data class Error(val message: String) : SuggestionOverlayState

  /** The accessibility service is off, so nothing can be checked until the user turns it on. */
  data object AccessibilityOff : SuggestionOverlayState
}

/** Where a rewrite has got to. The panel keeps its size through all three. */
@Immutable
sealed interface RewriteResult {
  /** The model is running; the panel shows skeleton lines and cannot be accepted yet. */
  data object Loading : RewriteResult

  /** The model's rewrite, and its word diff against the original for highlighting the changes. */
  data class Ready(val text: String, val diffs: List<DiffItem>) : RewriteResult

  data class Failed(val message: String) : RewriteResult
}

/** True while the overlay is a docked sheet rather than a floating bubble. */
val SuggestionOverlayState.isDocked: Boolean
  get() =
    when (this) {
      SuggestionOverlayState.Working,
      SuggestionOverlayState.AllClear,
      is SuggestionOverlayState.Rewrite -> true
      is SuggestionOverlayState.Review -> open
      else -> false
    }

/** Everything the overlay can ask its host to do. Indexes point into the current suggestions. */
@Immutable
data class SuggestionOverlayActions(
  val onAccept: (index: Int) -> Unit,
  val onDismiss: (index: Int) -> Unit,
  val onAcceptAll: () -> Unit,
  /** The collapsed pill was tapped: dock the sheet and start reviewing. */
  val onOpenSheet: () -> Unit,
  /** Back to the pill, with the remaining fixes still waiting. */
  val onCloseSheet: () -> Unit,
  /** A drag has begun: the host shows its drop-to-close target ([DismissTarget]). */
  val onDragStart: () -> Unit,
  /** The user is dragging the overlay; move the window by this amount. */
  val onDrag: (Offset) -> Unit,
  /** The user let go. If the overlay came to rest on the close target, the host closes it. */
  val onDragEnd: () -> Unit,
  /** The drag was interrupted rather than released, so it must never close anything. */
  val onDragCancel: () -> Unit,
  /**
   * The idle bubble was tapped. As in Grammarly, a field with no issues opens the rewrite panel
   * over its text; with no field, or nothing in it to rewrite, the host brings the app to the front
   * instead (#23). Only the host can tell which, so the bubble just reports the tap.
   */
  val onBubbleTap: () -> Unit,
  /** The sheet's rewrite button: open the rewrite panel over the field's whole text (#31). */
  val onOpenRewrite: () -> Unit,
  /** A tone chip was tapped: drop the rewrite in flight and start this one. */
  val onSelectTone: (id: String) -> Unit,
  /** The instruction field was sent: rewrite with the user's own words as a one-off tone. */
  val onSendInstruction: (instruction: String) -> Unit,
  /**
   * The instruction field wants the keyboard, or is done with it. The overlay's window never takes
   * focus otherwise, so the host has to let it for as long as the user is typing an instruction.
   */
  val onInstructionFocus: (focused: Boolean) -> Unit,
  /** `Use this version`: write the rewrite into the field, the way Accept writes a fix. */
  val onUseRewrite: () -> Unit,
  /** Leave the rewrite panel for whatever it was opened from: the sheet, or the idle bubble. */
  val onCloseRewrite: () -> Unit,
  /** `Detect tone` was tapped: read the tone of [text], the text the sheet is showing (#32). */
  val onDetectTone: (text: String) -> Unit = {},
  /** Undo: put the field back the way it was before the overlay's last change. */
  val onUndo: () -> Unit = {},
)
