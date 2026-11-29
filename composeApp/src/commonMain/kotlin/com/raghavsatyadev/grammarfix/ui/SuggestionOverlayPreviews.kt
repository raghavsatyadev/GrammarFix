package com.raghavsatyadev.grammarfix.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import com.raghavsatyadev.grammarfix.engine.GrammarDiffAnalyzer
import com.raghavsatyadev.grammarfix.engine.TextSuggestion
import com.raghavsatyadev.grammarfix.engine.ToneCheck
import com.raghavsatyadev.grammarfix.engine.TonePreset
import com.raghavsatyadev.grammarfix.engine.ToneReading
import com.raghavsatyadev.grammarfix.engine.ToneStatus
import com.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface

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

private val previewToneReading =
  ToneReading(listOf("casual", "urgent"), "A relaxed but pressing request for a file.")

@Preview(showBackground = true)
@Composable
fun SuggestionOverlayIdleDarkPreview() {
  SuggestionOverlay(SuggestionOverlayState.Idle, previewOverlayActions, canUndo = true)
}

@Preview(showBackground = true)
@Composable
fun SuggestionOverlayCheckingDarkPreview() {
  SuggestionOverlay(SuggestionOverlayState.Checking, previewOverlayActions)
}

@Preview(showBackground = true)
@Composable
fun SuggestionOverlayReviewPillDarkPreview() {
  SuggestionOverlay(
    SuggestionOverlayState.Review(PREVIEW_OVERLAY_TEXT, previewOverlaySuggestions),
    previewOverlayActions,
  )
}

@Preview(showBackground = true)
@Composable
fun SuggestionOverlayReviewPillLightPreview() {
  SuggestionOverlay(
    SuggestionOverlayState.Review(PREVIEW_OVERLAY_TEXT, previewOverlaySuggestions),
    previewOverlayActions,
    darkTheme = false,
  )
}

@Preview(showBackground = true, widthDp = 411)
@Composable
fun SuggestionOverlayReviewSheetDarkPreview() {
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
fun SuggestionOverlayReviewSheetLightPreview() {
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
fun SuggestionOverlayWorkingSheetDarkPreview() {
  SuggestionOverlay(SuggestionOverlayState.Working, previewOverlayActions)
}

@Preview(showBackground = true, widthDp = 411)
@Composable
fun SuggestionOverlayAllClearSheetLightPreview() {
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
fun SuggestionOverlayRewriteLoadingDarkPreview() {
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
fun SuggestionOverlayRewriteReadyDarkPreview() {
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
fun SuggestionOverlayRewriteReadyLightPreview() {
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
fun SuggestionOverlayErrorDarkPreview() {
  SuggestionOverlay(
    SuggestionOverlayState.Error("Offline model could not be loaded."),
    previewOverlayActions,
  )
}

@Preview(showBackground = true, widthDp = 240)
@Composable
fun DismissTargetRestingDarkPreview() {
  DismissTarget(armed = false, darkTheme = true)
}

@Preview(showBackground = true, widthDp = 240)
@Composable
fun DismissTargetArmedLightPreview() {
  DismissTarget(armed = true, darkTheme = false)
}

@Preview(showBackground = true, widthDp = 380)
@Composable
fun ToneStripStatesDarkPreview() {
  ScreenPreviewSurface(darkTheme = true) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      ToneStrip(ToneStripState.Offer, onDetect = {})
      ToneStrip(ToneStripState.Detecting, onDetect = {})
      ToneStrip(
        ToneStripState.Ready(previewToneReading.labels, previewToneReading.summary),
        onDetect = {},
      )
      ToneStrip(ToneStripState.Failed("Inference cancelled"), onDetect = {})
    }
  }
}
