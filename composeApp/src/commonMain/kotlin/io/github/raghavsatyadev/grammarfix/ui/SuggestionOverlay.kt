@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.engine.GrammarDiffAnalyzer
import io.github.raghavsatyadev.grammarfix.engine.TextSuggestion
import io.github.raghavsatyadev.grammarfix.engine.ToneCheck
import io.github.raghavsatyadev.grammarfix.engine.TonePreset
import io.github.raghavsatyadev.grammarfix.engine.ToneStatus
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import io.github.raghavsatyadev.grammarfix.ui.components.previewToneReading

/**
 * The floating assistant: a bubble that becomes a pill when there is something to fix, and opens
 * into a sheet docked above the keyboard where the fixes are reviewed one at a time.
 *
 * Only the collapsed forms are draggable. The sheet is anchored to the bottom of the screen by the
 * host, so there is nowhere for it to be dragged to, and a drag there would fight the buttons.
 * Styled by [AppTheme] so it matches the app.
 *
 * [tone] is the tone detector's latest read (#32) and [autoDetectTone] the "Detect tone while
 * typing" setting; together they decide what the docked sheets say about the tone (see
 * [toneStripState]).
 */
@Composable
fun SuggestionOverlay(
  state: SuggestionOverlayState,
  actions: SuggestionOverlayActions,
  darkTheme: Boolean = true,
  tone: ToneCheck? = null,
  autoDetectTone: Boolean = false,
  canUndo: Boolean = false,
) {
  AppTheme(darkTheme = darkTheme) {
    val docked = state.isDocked
    val dragModifier =
      if (docked) Modifier
      else
        Modifier.pointerInput(actions) {
          detectDragGestures(
            onDragStart = { actions.onDragStart() },
            onDragEnd = { actions.onDragEnd() },
            onDragCancel = { actions.onDragCancel() },
          ) { change, amount ->
            change.consume()
            actions.onDrag(amount)
          }
        }
    val fade = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val slide = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
    AnimatedContent(
      targetState = state,
      contentKey = { it::class to (it as? SuggestionOverlayState.Review)?.open },
      transitionSpec = {
        val sliding = targetState.isDocked || initialState.isDocked
        ContentTransform(
          // The sheet arrives from and leaves towards the screen edge it is docked against. A
          // short slide: the pill and the sheet are very different sizes, and a long one reads
          // as the overlay being slow rather than as it arriving.
          targetContentEnter =
            if (sliding) fadeIn(fade) + slideInVertically(slide) { it / 6 } else fadeIn(fade),
          initialContentExit =
            if (sliding) fadeOut(fade) + slideOutVertically(slide) { it / 6 } else fadeOut(fade),
          // No size animation. Every one of these transitions changes the overlay's size sharply
          // — a 340dp pill becomes a full-width sheet — and springing between the two is what
          // made opening the sheet feel slow. The size snaps; only opacity and offset animate.
          sizeTransform = null,
        )
      },
      // Room for the shadow, which the window would otherwise clip. A docked sheet has no gap to
      // leave: it is flush with the bottom and both side edges.
      modifier = dragModifier.padding(if (docked) 0.dp else 8.dp),
    ) { current ->
      // The text the tone line speaks for: the one the sheet shows, or for the all-clear sheet,
      // which shows none, the one the detector last saw.
      val toneText =
        when (current) {
          is SuggestionOverlayState.Review -> current.scopedText
          is SuggestionOverlayState.Rewrite -> current.original
          SuggestionOverlayState.AllClear -> tone?.text
          else -> null
        }
      val strip = toneStripState(tone, toneText, autoDetectTone)
      val onDetect: () -> Unit = { toneText?.let(actions.onDetectTone) }
      when (current) {
        SuggestionOverlayState.Idle -> IdleBubble(actions, canUndo)
        SuggestionOverlayState.Checking -> CheckingBubble(actions, canUndo)
        SuggestionOverlayState.Working -> WorkingSheet(actions)
        SuggestionOverlayState.AllClear -> AllClearSheet(actions, strip, onDetect, canUndo)
        is SuggestionOverlayState.Error -> ErrorPill(current.message)
        SuggestionOverlayState.AccessibilityOff -> AccessibilityOffPill(actions)
        is SuggestionOverlayState.Review ->
          if (current.open) ReviewSheet(current, actions, strip, onDetect, canUndo)
          else ReviewPill(current, actions, canUndo)
        is SuggestionOverlayState.Rewrite -> RewritePanel(current, actions, strip, onDetect)
      }
    }
  }
}

private val previewOverlayActions =
  SuggestionOverlayActions(
    onAccept = {},
    onDismiss = {},
    onAcceptAll = {},
    onOpenSheet = {},
    onCloseSheet = {},
    onDragStart = {},
    onDrag = {},
    onDragEnd = {},
    onDragCancel = {},
    onBubbleTap = {},
    onOpenRewrite = {},
    onSelectTone = {},
    onSendInstruction = {},
    onInstructionFocus = {},
    onUseRewrite = {},
    onCloseRewrite = {},
  )

private const val PREVIEW_OVERLAY_TEXT =
  "I meant matching the pop up overlay style of Grammarly completely while keeping our theme intact."

private val previewOverlaySuggestions =
  listOf(
    TextSuggestion(original = "pop up", replacement = "pop-up", startIndex = 21, endIndex = 27),
    TextSuggestion(
      original = "completely",
      replacement = "exactly",
      startIndex = 56,
      endIndex = 66,
    ),
  )

private const val PREVIEW_REWRITE_ORIGINAL =
  "hey can u send me that file asap? we need it for the review"

private const val PREVIEW_REWRITE_POLISHED =
  "Hey, can you send me that file as soon as possible? We need it for the review."

private val previewRewriteTones =
  DefaultTonePresets.all +
    TonePreset(id = "custom-1", name = "Concise", systemPrompt = "Keep it brief.")

@Preview(showBackground = true)
@Composable
private fun SuggestionOverlayIdleDarkPreview() {
  SuggestionOverlay(SuggestionOverlayState.Idle, previewOverlayActions, canUndo = true)
}

@Preview(showBackground = true)
@Composable
private fun SuggestionOverlayCheckingDarkPreview() {
  SuggestionOverlay(SuggestionOverlayState.Checking, previewOverlayActions)
}

@Preview(showBackground = true)
@Composable
private fun SuggestionOverlayReviewPillDarkPreview() {
  SuggestionOverlay(
    SuggestionOverlayState.Review(PREVIEW_OVERLAY_TEXT, previewOverlaySuggestions),
    previewOverlayActions,
  )
}

@Preview(showBackground = true)
@Composable
private fun SuggestionOverlayReviewPillLightPreview() {
  SuggestionOverlay(
    SuggestionOverlayState.Review(PREVIEW_OVERLAY_TEXT, previewOverlaySuggestions),
    previewOverlayActions,
    darkTheme = false,
  )
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun SuggestionOverlayReviewSheetDarkPreview() {
  SuggestionOverlay(
    SuggestionOverlayState.Review(PREVIEW_OVERLAY_TEXT, previewOverlaySuggestions, open = true),
    previewOverlayActions,
    tone = ToneCheck(PREVIEW_OVERLAY_TEXT, ToneStatus.Ready(previewToneReading)),
    autoDetectTone = true,
    canUndo = true,
  )
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun SuggestionOverlayReviewSheetLightPreview() {
  SuggestionOverlay(
    SuggestionOverlayState.Review(PREVIEW_OVERLAY_TEXT, previewOverlaySuggestions, open = true),
    previewOverlayActions,
    darkTheme = false,
    tone = ToneCheck(PREVIEW_OVERLAY_TEXT, ToneStatus.Detecting),
    autoDetectTone = true,
  )
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun SuggestionOverlayWorkingSheetDarkPreview() {
  SuggestionOverlay(SuggestionOverlayState.Working, previewOverlayActions)
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun SuggestionOverlayAllClearSheetLightPreview() {
  SuggestionOverlay(
    SuggestionOverlayState.AllClear,
    previewOverlayActions,
    darkTheme = false,
    tone = ToneCheck(PREVIEW_REWRITE_ORIGINAL, ToneStatus.Ready(previewToneReading)),
    canUndo = true,
  )
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun SuggestionOverlayRewriteLoadingDarkPreview() {
  SuggestionOverlay(
    SuggestionOverlayState.Rewrite(
      original = PREVIEW_REWRITE_ORIGINAL,
      tones = previewRewriteTones,
      selectedId = DefaultTonePresets.POLISH_ID,
      result = RewriteResult.Loading,
    ),
    previewOverlayActions,
  )
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun SuggestionOverlayRewriteReadyDarkPreview() {
  SuggestionOverlay(
    SuggestionOverlayState.Rewrite(
      original = PREVIEW_REWRITE_ORIGINAL,
      tones = previewRewriteTones,
      selectedId = DefaultTonePresets.POLISH_ID,
      result =
        RewriteResult.Ready(
          PREVIEW_REWRITE_POLISHED,
          GrammarDiffAnalyzer.computeDiff(PREVIEW_REWRITE_ORIGINAL, PREVIEW_REWRITE_POLISHED),
        ),
    ),
    previewOverlayActions,
    tone = ToneCheck(PREVIEW_REWRITE_ORIGINAL, ToneStatus.Ready(previewToneReading)),
  )
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun SuggestionOverlayRewriteReadyLightPreview() {
  SuggestionOverlay(
    SuggestionOverlayState.Rewrite(
      original = PREVIEW_REWRITE_ORIGINAL,
      tones = previewRewriteTones,
      selectedId = DefaultTonePresets.POLISH_ID,
      result =
        RewriteResult.Ready(
          PREVIEW_REWRITE_POLISHED,
          GrammarDiffAnalyzer.computeDiff(PREVIEW_REWRITE_ORIGINAL, PREVIEW_REWRITE_POLISHED),
        ),
    ),
    previewOverlayActions,
    darkTheme = false,
  )
}

@Preview(showBackground = true)
@Composable
private fun SuggestionOverlayErrorDarkPreview() {
  SuggestionOverlay(
    SuggestionOverlayState.Error("Offline model could not be loaded."),
    previewOverlayActions,
  )
}

@Preview(showBackground = true)
@Composable
private fun SuggestionOverlayAccessibilityOffDarkPreview() {
  SuggestionOverlay(SuggestionOverlayState.AccessibilityOff, previewOverlayActions)
}
