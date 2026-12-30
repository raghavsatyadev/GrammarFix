@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.hero_dev_tools_toggle
import grammarfix.composeapp.generated.resources.ic_expand_more_filled
import grammarfix.composeapp.generated.resources.inference_failed
import io.github.raghavsatyadev.grammarfix.engine.CorrectionResult
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.engine.DownloadProgress
import io.github.raghavsatyadev.grammarfix.engine.DownloadStatus
import io.github.raghavsatyadev.grammarfix.engine.GrammarAssistantViewModel
import io.github.raghavsatyadev.grammarfix.engine.GrammarDiffAnalyzer
import io.github.raghavsatyadev.grammarfix.engine.TextAnalysis
import io.github.raghavsatyadev.grammarfix.engine.TextSuggestion
import io.github.raghavsatyadev.grammarfix.engine.TonePreset
import io.github.raghavsatyadev.grammarfix.engine.dictation.VoiceDictationState
import io.github.raghavsatyadev.grammarfix.ui.components.PreviewContentPadding
import io.github.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface
import io.github.raghavsatyadev.grammarfix.ui.dictation.StopDictationWhenHidden
import io.github.raghavsatyadev.grammarfix.ui.dictation.VoiceDictationActions
import io.github.raghavsatyadev.grammarfix.ui.dictation.rememberVoiceDictationActions
import io.github.raghavsatyadev.grammarfix.ui.tone.toneName
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel

/** Pure UI state for [PlaygroundScreenContent]. */
@Immutable
data class PlaygroundUiState(
  val text: String = "",
  val canUndoDraft: Boolean = false,
  val isAnalyzing: Boolean = false,
  val result: CorrectionResult? = null,
  val analysis: TextAnalysis? = null,
  val benchmarkProgress: Int? = null,
  val ramHistory: List<Float> = emptyList(),
  val ramMb: Float = 0f,
  val tones: List<TonePreset> = DefaultTonePresets.all,
  val selectedTone: TonePreset = DefaultTonePresets.POLISH,
  val downloadProgress: DownloadProgress = DownloadProgress(status = DownloadStatus.COMPLETED),
  val showDeveloperTools: Boolean = false,
  val voice: VoiceDictationState = VoiceDictationState(),
)

/**
 * Hero Home screen: clean text box, tone pills, one Fix Grammar CTA, inline diff, and 1-tap Copy.
 */
@Composable
fun PlaygroundScreen(
  viewModel: GrammarAssistantViewModel = koinViewModel(),
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
  showDeveloperTools: Boolean = false,
  onOpenModelTab: () -> Unit = {},
  hasPlayedMorph: (String) -> Boolean = { false },
  onMorphPlayed: (String) -> Unit = {},
) {
  val text by viewModel.inputText.collectAsStateWithLifecycle()
  val canUndoDraft by viewModel.canUndoDraft.collectAsStateWithLifecycle()
  val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
  val result by viewModel.correctionResult.collectAsStateWithLifecycle()
  val analysis by viewModel.analysis.collectAsStateWithLifecycle()
  val benchmarkProgress by viewModel.benchmarkProgress.collectAsStateWithLifecycle()
  val ramHistory by viewModel.ramUsageHistory.collectAsStateWithLifecycle()
  val ramMb by viewModel.currentRamUsageMb.collectAsStateWithLifecycle()
  val tones by viewModel.tonePresets.collectAsStateWithLifecycle()
  val selectedTone by viewModel.selectedTone.collectAsStateWithLifecycle()
  val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
  val voice by viewModel.voiceState.collectAsStateWithLifecycle()
  val voiceActions = rememberVoiceDictationActions(viewModel)
  StopDictationWhenHidden(viewModel)

  PlaygroundScreenContent(
    state =
      PlaygroundUiState(
        text = text,
        canUndoDraft = canUndoDraft,
        isAnalyzing = isAnalyzing,
        result = result,
        analysis = analysis,
        benchmarkProgress = benchmarkProgress,
        ramHistory = ramHistory,
        ramMb = ramMb,
        tones = tones,
        selectedTone = selectedTone,
        downloadProgress = downloadProgress,
        showDeveloperTools = showDeveloperTools,
        voice = voice,
      ),
    voiceActions = voiceActions,
    onTextChange = viewModel::onInputTextChanged,
    onClearText = viewModel::clearInput,
    onUndoDraft = viewModel::undoDraftRestore,
    onCheckNow = viewModel::checkNow,
    onSample = viewModel::loadSample,
    onRunBenchmark = viewModel::runBenchmark,
    onSelectTone = viewModel::selectTone,
    onAcceptSuggestion = viewModel::acceptSuggestion,
    onAcceptAllSuggestions = viewModel::acceptAllSuggestions,
    onApplyRewrite = viewModel::applyRewrite,
    onStartModelDownload = viewModel::startModelDownload,
    onOpenModelTab = onOpenModelTab,
    onDevToolsExpandedChange = viewModel::setRamMonitoringEnabled,
    hasPlayedMorph = hasPlayedMorph,
    onMorphPlayed = onMorphPlayed,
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
  onClearText: () -> Unit = { onTextChange("") },
  onUndoDraft: () -> Unit = {},
  onStartModelDownload: () -> Unit = {},
  onOpenModelTab: () -> Unit = {},
  onDevToolsExpandedChange: (Boolean) -> Unit = {},
  hasPlayedMorph: (String) -> Boolean = { false },
  onMorphPlayed: (String) -> Unit = {},
  voiceActions: VoiceDictationActions = VoiceDictationActions(),
) {
  var devToolsExpanded by rememberSaveable { mutableStateOf(false) }
  val devToolsVisible =
    state.showDeveloperTools && (devToolsExpanded || state.benchmarkProgress != null)
  LaunchedEffect(devToolsVisible) { onDevToolsExpandedChange(devToolsVisible) }
  DisposableEffect(Unit) { onDispose { onDevToolsExpandedChange(false) } }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 680.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(contentPadding)
    ) {
      ModelReadinessBanner(
        progress = state.downloadProgress,
        onStartDownload = onStartModelDownload,
        onOpenModelTab = onOpenModelTab,
        modifier = Modifier.padding(bottom = 16.dp),
      )

      EditorHeroSection(
        text = state.text,
        isAnalyzing = state.isAnalyzing,
        canUndoDraft = state.canUndoDraft,
        onTextChange = onTextChange,
        onClearText = onClearText,
        onUndoDraft = onUndoDraft,
        onCheckNow = onCheckNow,
        voice = state.voice,
        voiceActions = voiceActions,
      )

      Spacer(Modifier.height(16.dp))

      TonePillStrip(
        tones = state.tones,
        selectedId = state.selectedTone.id,
        onSelect = onSelectTone,
      )

      val current = state.result
      val resultMatchesText =
        current != null && current.isSuccess && current.originalText == state.text
      if (current != null && !current.isSuccess) {
        Text(
          text = current.errorMessage ?: stringResource(Res.string.inference_failed),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.padding(top = 16.dp, start = 4.dp, end = 4.dp),
        )
      }

      var displayedResult by remember { mutableStateOf<CorrectionResult?>(null) }
      if (resultMatchesText && current != null) {
        displayedResult = current
      }

      AnimatedVisibility(visible = resultMatchesText) {
        val shown = displayedResult
        if (shown != null) {
          val shownTone =
            state.tones.firstOrNull { it.id == shown.tonePresetId } ?: state.selectedTone
          val resultKey =
            "${shown.originalText}\u0000${shown.correctedText}\u0000${shown.tonePresetId}"
          HeroDiffResultCard(
            toneLabel = toneName(shownTone),
            originalText = shown.originalText,
            correctedText = shown.correctedText,
            diffs = shown.diffs,
            onApply = onApplyRewrite,
            modifier = Modifier.padding(top = 16.dp),
            alreadyPlayed = hasPlayedMorph(resultKey),
            onPlayed = { onMorphPlayed(resultKey) },
          )
        }
      }

      // Polish mode also exposes granular word-by-word fixes beneath the inline diff card.
      val resultIsRewrite = current != null && current.tonePresetId != DefaultTonePresets.POLISH_ID
      val suggestions = state.analysis?.suggestions
      val showSuggestions = resultMatchesText && !suggestions.isNullOrEmpty() && !resultIsRewrite
      var displayedSuggestions by remember { mutableStateOf<List<TextSuggestion>>(emptyList()) }
      if (showSuggestions && !suggestions.isNullOrEmpty()) {
        displayedSuggestions = suggestions
      }
      AnimatedVisibility(visible = showSuggestions) {
        SuggestionsCard(
          suggestions = displayedSuggestions,
          onAccept = onAcceptSuggestion,
          onAcceptAll = onAcceptAllSuggestions,
          modifier = Modifier.padding(top = 16.dp),
        )
      }

      // Developer-only samples & RAM telemetry stay tucked behind an expandable toggle.
      if (state.showDeveloperTools) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
          horizontalArrangement = Arrangement.Center,
        ) {
          TextButton(
            shapes = ButtonDefaults.shapes(),
            onClick = { devToolsExpanded = !devToolsExpanded },
          ) {
            Text(stringResource(Res.string.hero_dev_tools_toggle))
            Icon(
              imageVector = vectorResource(Res.drawable.ic_expand_more_filled),
              contentDescription = null,
            )
          }
        }
        AnimatedVisibility(visible = devToolsExpanded || state.benchmarkProgress != null) {
          Column(
            modifier = Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            SamplePeekSection(
              activeText = state.text,
              benchmarkProgress = state.benchmarkProgress,
              onSample = onSample,
              onRunBenchmark = onRunBenchmark,
            )
            if (current != null && current.isSuccess) {
              PerformanceCard(
                result = current,
                ramHistory = state.ramHistory,
                ramMb = state.ramMb,
              )
            }
          }
        }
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
private fun PlaygroundScreenModelNeededLightPreview() {
  PlaygroundPreviewHost(
    state =
      PlaygroundUiState(
        text = SAMPLE_INPUT,
        downloadProgress = DownloadProgress(status = DownloadStatus.NOT_DOWNLOADED),
        tones = previewPlaygroundTones,
      ),
    darkTheme = false,
  )
}
