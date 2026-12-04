package com.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raghavsatyadev.grammarfix.engine.CorrectionResult
import com.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import com.raghavsatyadev.grammarfix.engine.GrammarAssistantViewModel
import com.raghavsatyadev.grammarfix.engine.GrammarDiffAnalyzer
import com.raghavsatyadev.grammarfix.engine.TextAnalysis
import com.raghavsatyadev.grammarfix.engine.TextSuggestion
import com.raghavsatyadev.grammarfix.engine.TonePreset
import com.raghavsatyadev.grammarfix.ui.components.PreviewContentPadding
import com.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface
import com.raghavsatyadev.grammarfix.ui.tone.toneName
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.inference_failed
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Pure UI state for [PlaygroundScreenContent]. */
@Immutable
data class PlaygroundUiState(
  val text: String = "",
  val isAnalyzing: Boolean = false,
  val result: CorrectionResult? = null,
  val analysis: TextAnalysis? = null,
  val benchmarkProgress: Int? = null,
  val ramHistory: List<Float> = emptyList(),
  val ramMb: Float = 0f,
  val tones: List<TonePreset> = DefaultTonePresets.all,
  val selectedTone: TonePreset = DefaultTonePresets.POLISH,
)

/** Playground tab: type or load a sentence, see and apply the model's fixes, and its speed. */
@Composable
fun PlaygroundScreen(
  viewModel: GrammarAssistantViewModel = koinViewModel(),
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  val text by viewModel.inputText.collectAsStateWithLifecycle()
  val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
  val result by viewModel.correctionResult.collectAsStateWithLifecycle()
  val analysis by viewModel.analysis.collectAsStateWithLifecycle()
  val benchmarkProgress by viewModel.benchmarkProgress.collectAsStateWithLifecycle()
  val ramHistory by viewModel.ramUsageHistory.collectAsStateWithLifecycle()
  val ramMb by viewModel.currentRamUsageMb.collectAsStateWithLifecycle()
  val tones by viewModel.tonePresets.collectAsStateWithLifecycle()
  val selectedTone by viewModel.selectedTone.collectAsStateWithLifecycle()

  PlaygroundScreenContent(
    state =
      PlaygroundUiState(
        text = text,
        isAnalyzing = isAnalyzing,
        result = result,
        analysis = analysis,
        benchmarkProgress = benchmarkProgress,
        ramHistory = ramHistory,
        ramMb = ramMb,
        tones = tones,
        selectedTone = selectedTone,
      ),
    onTextChange = viewModel::onInputTextChanged,
    onCheckNow = viewModel::checkNow,
    onSample = viewModel::loadSample,
    onRunBenchmark = viewModel::runBenchmark,
    onSelectTone = viewModel::selectTone,
    onAcceptSuggestion = viewModel::acceptSuggestion,
    onAcceptAllSuggestions = viewModel::acceptAllSuggestions,
    onApplyRewrite = viewModel::applyRewrite,
    contentPadding = contentPadding,
    modifier = modifier,
  )
}

/** Stateless body of [PlaygroundScreen], free of ViewModels and DI for Compose previews. */
@Composable
fun PlaygroundScreenContent(
  state: PlaygroundUiState,
  onTextChange: (String) -> Unit,
  onCheckNow: () -> Unit,
  onSample: (String) -> Unit,
  onRunBenchmark: () -> Unit,
  onSelectTone: (String) -> Unit,
  onAcceptSuggestion: (Int) -> Unit,
  onAcceptAllSuggestions: () -> Unit,
  onApplyRewrite: () -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .widthIn(max = 680.dp)
          .verticalScroll(rememberScrollState())
          .padding(contentPadding),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      EditorHeroSection(
        text = state.text,
        isAnalyzing = state.isAnalyzing,
        onTextChange = onTextChange,
        onCheckNow = onCheckNow,
      )

      TonePillStrip(
        tones = state.tones,
        selectedId = state.selectedTone.id,
        onSelect = onSelectTone,
      )

      val current = state.result
      if (current != null && !current.isSuccess) {
        Text(
          text = current.errorMessage ?: stringResource(Res.string.inference_failed),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }

      // A rewrite tone restructures whole sentences, so a word-by-word suggestion list would be
      // noise: show the model's text as one block to take or leave. Polish keeps the fix list.
      val isRewrite = state.selectedTone.id != DefaultTonePresets.POLISH_ID
      val suggestions = state.analysis?.suggestions
      AnimatedVisibility(visible = current?.isSuccess == true && suggestions != null && !isRewrite) {
        SuggestionsCard(
          suggestions = suggestions.orEmpty(),
          onAccept = onAcceptSuggestion,
          onAcceptAll = onAcceptAllSuggestions,
        )
      }

      AnimatedVisibility(visible = current?.isSuccess == true && isRewrite) {
        ToneResultCard(
          toneLabel = toneName(state.selectedTone),
          rewritten = current?.correctedText.orEmpty(),
          canApply = current?.correctedText != state.text,
          onApply = onApplyRewrite,
        )
      }

      SamplePeekSection(
        activeText = state.text,
        benchmarkProgress = state.benchmarkProgress,
        onSample = onSample,
        onRunBenchmark = onRunBenchmark,
      )

      if (current != null && current.isSuccess) {
        PerformanceCard(result = current, ramHistory = state.ramHistory, ramMb = state.ramMb)
      }
    }
  }
}

private const val SAMPLE_INPUT = "We was going to teh office yesterday and forget the report."
private const val SAMPLE_POLISHED = "We were going to the office yesterday and forgot the report."
private const val SAMPLE_FRIENDLY =
  "Hey! We headed to the office yesterday and accidentally forgot the report."

private val previewPlaygroundTones =
  DefaultTonePresets.all +
    TonePreset(
      id = "custom-1",
      name = "Concise",
      systemPrompt = "Make the text direct and concise.",
      usesThinking = true,
    )

private val previewPlaygroundSuggestions =
  listOf(
    TextSuggestion(original = "was", replacement = "were", startIndex = 3, endIndex = 6),
    TextSuggestion(original = "teh", replacement = "the", startIndex = 16, endIndex = 19),
    TextSuggestion(original = "forget", replacement = "forgot", startIndex = 41, endIndex = 47),
  )

private val previewRamHistory =
  listOf(1480f, 1510f, 1545f, 1620f, 1790f, 1840f, 1825f, 1810f, 1805f, 1798f)

private val previewSuggestionsState =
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
        suggestions = previewPlaygroundSuggestions,
      ),
    ramHistory = previewRamHistory,
    ramMb = previewRamHistory.last(),
    tones = previewPlaygroundTones,
    selectedTone = DefaultTonePresets.POLISH,
  )

private val previewRewriteState =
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
    tones = previewPlaygroundTones,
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
private fun PlaygroundScreenEmptyDarkPreview() {
  PlaygroundPreviewHost(state = PlaygroundUiState(tones = previewPlaygroundTones), darkTheme = true)
}

@Preview(showBackground = true)
@Composable
private fun PlaygroundScreenSuggestionsDarkPreview() {
  PlaygroundPreviewHost(state = previewSuggestionsState, darkTheme = true)
}

@Preview(showBackground = true)
@Composable
private fun PlaygroundScreenSuggestionsLightPreview() {
  PlaygroundPreviewHost(state = previewSuggestionsState, darkTheme = false)
}

@Preview(showBackground = true)
@Composable
private fun PlaygroundScreenRewriteDarkPreview() {
  PlaygroundPreviewHost(state = previewRewriteState, darkTheme = true)
}

@Preview(showBackground = true)
@Composable
private fun PlaygroundScreenBenchmarkErrorLightPreview() {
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
        tones = previewPlaygroundTones,
      ),
    darkTheme = false,
  )
}
