package com.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.raghavsatyadev.grammarfix.engine.CorrectionResult
import com.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import com.raghavsatyadev.grammarfix.engine.GrammarDiffAnalyzer
import com.raghavsatyadev.grammarfix.engine.TextAnalysis
import com.raghavsatyadev.grammarfix.engine.TextSuggestion
import com.raghavsatyadev.grammarfix.engine.TonePreset
import com.raghavsatyadev.grammarfix.ui.components.PreviewContentPadding
import com.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface

private const val SAMPLE_INPUT = "We was going to teh office yesterday and forget the report."
private const val SAMPLE_POLISHED = "We were going to the office yesterday and forgot the report."
private const val SAMPLE_FRIENDLY =
  "Hey! We headed to the office yesterday and accidentally forgot the report."

private val previewTones =
  DefaultTonePresets.all +
    TonePreset(
      id = "custom-1",
      name = "Concise",
      systemPrompt = "Make the text direct and concise.",
      usesThinking = true,
    )

private val previewSuggestions =
  listOf(
    TextSuggestion(original = "was", replacement = "were", startIndex = 3, endIndex = 6),
    TextSuggestion(original = "teh", replacement = "the", startIndex = 16, endIndex = 19),
    TextSuggestion(original = "forget", replacement = "forgot", startIndex = 41, endIndex = 47),
  )

private val previewRamHistory =
  listOf(1480f, 1510f, 1545f, 1620f, 1790f, 1840f, 1825f, 1810f, 1805f, 1798f)

private val suggestionsState =
  PlaygroundUiState(
    text = SAMPLE_INPUT,
    result =
      CorrectionResult(
        originalText = SAMPLE_INPUT,
        correctedText = SAMPLE_POLISHED,
        latencyMs = 485L,
        isNonThinkingMode = true,
        diffs = GrammarDiffAnalyzer.computeDiff(SAMPLE_INPUT, SAMPLE_POLISHED),
        inputWordCount = 11,
        outputWordCount = 11,
        tokensPerSecond = 26.4f,
      ),
    analysis =
      TextAnalysis(
        analyzedText = SAMPLE_INPUT,
        correctedText = SAMPLE_POLISHED,
        suggestions = previewSuggestions,
      ),
    ramHistory = previewRamHistory,
    ramMb = previewRamHistory.last(),
    tones = previewTones,
    selectedTone = DefaultTonePresets.POLISH,
  )

private val rewriteState =
  PlaygroundUiState(
    text = SAMPLE_INPUT,
    result =
      CorrectionResult(
        originalText = SAMPLE_INPUT,
        correctedText = SAMPLE_FRIENDLY,
        latencyMs = 940L,
        isNonThinkingMode = false,
        diffs = GrammarDiffAnalyzer.computeDiff(SAMPLE_INPUT, SAMPLE_FRIENDLY),
        tonePresetId = DefaultTonePresets.FRIENDLY_ID,
        inputWordCount = 11,
        outputWordCount = 13,
        tokensPerSecond = 22.8f,
      ),
    ramHistory = previewRamHistory,
    ramMb = previewRamHistory.last(),
    tones = previewTones,
    selectedTone = DefaultTonePresets.FRIENDLY,
  )

@Composable
private fun PlaygroundPreviewHost(state: PlaygroundUiState, darkTheme: Boolean) {
  ScreenPreviewSurface(darkTheme = darkTheme) {
    PlaygroundScreenContent(
      state = state,
      onTextChange = {},
      onCheckNow = {},
      onSample = {},
      onRunBenchmark = {},
      onSelectTone = {},
      onAcceptSuggestion = {},
      onAcceptAllSuggestions = {},
      onApplyRewrite = {},
      contentPadding = PreviewContentPadding,
    )
  }
}

@Preview(showBackground = true)
@Composable
fun PlaygroundScreenEmptyDarkPreview() {
  PlaygroundPreviewHost(state = PlaygroundUiState(tones = previewTones), darkTheme = true)
}

@Preview(showBackground = true)
@Composable
fun PlaygroundScreenSuggestionsDarkPreview() {
  PlaygroundPreviewHost(state = suggestionsState, darkTheme = true)
}

@Preview(showBackground = true)
@Composable
fun PlaygroundScreenSuggestionsLightPreview() {
  PlaygroundPreviewHost(state = suggestionsState, darkTheme = false)
}

@Preview(showBackground = true)
@Composable
fun PlaygroundScreenRewriteDarkPreview() {
  PlaygroundPreviewHost(state = rewriteState, darkTheme = true)
}

@Preview(showBackground = true)
@Composable
fun PlaygroundScreenBenchmarkErrorLightPreview() {
  PlaygroundPreviewHost(
    state =
      PlaygroundUiState(
        text = SAMPLE_INPUT,
        isAnalyzing = true,
        benchmarkProgress = 4,
        result =
          CorrectionResult(
            originalText = SAMPLE_INPUT,
            correctedText = "",
            latencyMs = 0L,
            isNonThinkingMode = true,
            diffs = emptyList(),
            isSuccess = false,
            errorMessage = "Model file is not downloaded yet. Open the Model tab first.",
          ),
        tones = previewTones,
      ),
    darkTheme = false,
  )
}
