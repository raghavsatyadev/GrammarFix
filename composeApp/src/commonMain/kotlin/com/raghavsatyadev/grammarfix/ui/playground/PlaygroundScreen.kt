package com.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raghavsatyadev.grammarfix.engine.BenchmarkSentences
import com.raghavsatyadev.grammarfix.engine.CorrectionResult
import com.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import com.raghavsatyadev.grammarfix.engine.GrammarAssistantViewModel
import com.raghavsatyadev.grammarfix.engine.SuggestionKind
import com.raghavsatyadev.grammarfix.engine.TextAnalysis
import com.raghavsatyadev.grammarfix.engine.TextSuggestion
import com.raghavsatyadev.grammarfix.engine.TonePreset
import com.raghavsatyadev.grammarfix.engine.kind
import com.raghavsatyadev.grammarfix.ui.components.SectionCard
import com.raghavsatyadev.grammarfix.ui.components.StatusPill
import com.raghavsatyadev.grammarfix.ui.components.StatusTone
import com.raghavsatyadev.grammarfix.ui.tone.toneName
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.action_accept_all
import grammarfix.composeapp.generated.resources.action_check_now
import grammarfix.composeapp.generated.resources.action_clear
import grammarfix.composeapp.generated.resources.action_use_rewrite
import grammarfix.composeapp.generated.resources.analyzing
import grammarfix.composeapp.generated.resources.benchmark_run
import grammarfix.composeapp.generated.resources.benchmark_running
import grammarfix.composeapp.generated.resources.editor_label
import grammarfix.composeapp.generated.resources.editor_placeholder
import grammarfix.composeapp.generated.resources.ic_arrow_forward_filled
import grammarfix.composeapp.generated.resources.ic_auto_fix_high_filled
import grammarfix.composeapp.generated.resources.ic_check_filled
import grammarfix.composeapp.generated.resources.ic_clear_filled
import grammarfix.composeapp.generated.resources.ic_edit_note_filled
import grammarfix.composeapp.generated.resources.ic_palette_filled
import grammarfix.composeapp.generated.resources.ic_play_arrow_filled
import grammarfix.composeapp.generated.resources.inference_failed
import grammarfix.composeapp.generated.resources.no_issues
import grammarfix.composeapp.generated.resources.overlay_accept
import grammarfix.composeapp.generated.resources.overlay_kind_add
import grammarfix.composeapp.generated.resources.overlay_kind_remove
import grammarfix.composeapp.generated.resources.overlay_kind_replace
import grammarfix.composeapp.generated.resources.sample_label
import grammarfix.composeapp.generated.resources.samples_title
import grammarfix.composeapp.generated.resources.suggestions_title
import grammarfix.composeapp.generated.resources.tone_picker_title
import grammarfix.composeapp.generated.resources.tone_result_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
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
  Column(
    modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    SamplesCard(
      benchmarkProgress = state.benchmarkProgress,
      onSample = onSample,
      onRunBenchmark = onRunBenchmark,
    )

    TonePickerCard(
      tones = state.tones,
      selectedId = state.selectedTone.id,
      onSelect = onSelectTone,
    )

    EditorCard(
      text = state.text,
      isAnalyzing = state.isAnalyzing,
      onTextChange = onTextChange,
      onCheckNow = onCheckNow,
    )

    val current = state.result
    if (current != null && !current.isSuccess) {
      Text(
        text = current.errorMessage ?: stringResource(Res.string.inference_failed),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(horizontal = 8.dp),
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

    if (current != null && current.isSuccess) {
      PerformanceCard(result = current, ramHistory = state.ramHistory, ramMb = state.ramMb)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TonePickerCard(
  tones: List<TonePreset>,
  selectedId: String,
  onSelect: (String) -> Unit,
) {
  SectionCard(
    title = stringResource(Res.string.tone_picker_title),
    icon = vectorResource(Res.drawable.ic_palette_filled),
  ) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      tones.forEach { tone ->
        val selected = tone.id == selectedId
        FilterChip(
          selected = selected,
          onClick = { onSelect(tone.id) },
          label = { Text(toneName(tone), style = MaterialTheme.typography.labelMedium) },
          leadingIcon =
            if (selected) {
              {
                Icon(
                  vectorResource(Res.drawable.ic_check_filled),
                  contentDescription = null,
                  Modifier.size(18.dp),
                )
              }
            } else null,
        )
      }
    }
  }
}

/** The model's whole rewrite, to take or leave — the counterpart of the Polish fix list. */
@Composable
private fun ToneResultCard(
  toneLabel: String,
  rewritten: String,
  canApply: Boolean,
  onApply: () -> Unit,
) {
  SectionCard(
    title = stringResource(Res.string.tone_result_title),
    icon = vectorResource(Res.drawable.ic_auto_fix_high_filled),
    trailing = { StatusPill(toneLabel, StatusTone.ACTIVE) },
  ) {
    Surface(
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = rewritten,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(16.dp),
      )
    }
    FilledTonalButton(
      shapes = ButtonDefaults.shapes(),
      onClick = onApply,
      enabled = canApply,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(stringResource(Res.string.action_use_rewrite))
    }
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SamplesCard(
  benchmarkProgress: Int?,
  onSample: (String) -> Unit,
  onRunBenchmark: () -> Unit,
) {
  val total = BenchmarkSentences.all.size
  SectionCard(
    title = stringResource(Res.string.samples_title),
    icon = vectorResource(Res.drawable.ic_auto_fix_high_filled),
  ) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      BenchmarkSentences.all.forEachIndexed { index, sentence ->
        SuggestionChip(
          onClick = { onSample(sentence) },
          enabled = benchmarkProgress == null,
          label = {
            Text(
              stringResource(Res.string.sample_label, (index + 1).toString()),
              style = MaterialTheme.typography.labelSmall,
            )
          },
        )
      }
    }
    FilledTonalButton(
      shapes = ButtonDefaults.shapes(),
      onClick = onRunBenchmark,
      enabled = benchmarkProgress == null,
      modifier = Modifier.fillMaxWidth(),
    ) {
      if (benchmarkProgress != null) {
        LoadingIndicator(Modifier.size(24.dp))
        Spacer(Modifier.width(8.dp))
        Text(
          stringResource(
            Res.string.benchmark_running,
            benchmarkProgress.toString(),
            total.toString(),
          )
        )
      } else {
        Icon(vectorResource(Res.drawable.ic_play_arrow_filled), contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(Res.string.benchmark_run, total.toString()))
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EditorCard(
  text: String,
  isAnalyzing: Boolean,
  onTextChange: (String) -> Unit,
  onCheckNow: () -> Unit,
) {
  SectionCard(
    title = stringResource(Res.string.editor_label),
    icon = vectorResource(Res.drawable.ic_edit_note_filled),
    trailing = {
      if (isAnalyzing) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          LoadingIndicator(Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(
            stringResource(Res.string.analyzing),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    },
  ) {
    OutlinedTextField(
      value = text,
      onValueChange = onTextChange,
      placeholder = { Text(stringResource(Res.string.editor_placeholder)) },
      minLines = 4,
      shape = MaterialTheme.shapes.large,
      trailingIcon = {
        if (text.isNotEmpty()) {
          IconButton(shapes = IconButtonDefaults.shapes(), onClick = { onTextChange("") }) {
            Icon(
              vectorResource(Res.drawable.ic_clear_filled),
              contentDescription = stringResource(Res.string.action_clear),
            )
          }
        }
      },
      modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
    )
    Button(
      shapes = ButtonDefaults.shapes(),
      onClick = onCheckNow,
      enabled = text.isNotBlank() && !isAnalyzing,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(vectorResource(Res.drawable.ic_check_filled), contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text(stringResource(Res.string.action_check_now))
    }
  }
}

@Composable
private fun SuggestionsCard(
  suggestions: List<TextSuggestion>,
  onAccept: (Int) -> Unit,
  onAcceptAll: () -> Unit,
) {
  SectionCard(
    title = stringResource(Res.string.suggestions_title),
    icon = vectorResource(Res.drawable.ic_auto_fix_high_filled),
    trailing = {
      if (suggestions.isEmpty()) {
        StatusPill(stringResource(Res.string.no_issues), StatusTone.POSITIVE)
      } else {
        StatusPill(suggestions.size.toString(), StatusTone.NEGATIVE)
      }
    },
  ) {
    suggestions.forEachIndexed { index, suggestion ->
      SuggestionRow(suggestion, onAccept = { onAccept(index) })
    }
    if (suggestions.size > 1) {
      FilledTonalButton(
        shapes = ButtonDefaults.shapes(),
        onClick = onAcceptAll,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(stringResource(Res.string.action_accept_all))
      }
    }
  }
}

@Composable
private fun SuggestionRow(suggestion: TextSuggestion, onAccept: () -> Unit) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
    ) {
      Column(Modifier.weight(1f)) {
        Text(
          text =
            when (suggestion.kind) {
              SuggestionKind.ADD -> stringResource(Res.string.overlay_kind_add)
              SuggestionKind.REMOVE -> stringResource(Res.string.overlay_kind_remove)
              SuggestionKind.REPLACE ->
                stringResource(Res.string.overlay_kind_replace, suggestion.original)
            },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (suggestion.kind != SuggestionKind.ADD) {
            Text(
              text = suggestion.original,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              textDecoration = TextDecoration.LineThrough,
            )
          }
          if (suggestion.kind == SuggestionKind.REPLACE) {
            Icon(
              vectorResource(Res.drawable.ic_arrow_forward_filled),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 6.dp).size(14.dp),
            )
          }
          if (suggestion.kind != SuggestionKind.REMOVE) {
            Text(
              text = suggestion.replacement,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
      FilledTonalIconButton(shapes = IconButtonDefaults.shapes(), onClick = onAccept) {
        Icon(
          vectorResource(Res.drawable.ic_check_filled),
          contentDescription = stringResource(Res.string.overlay_accept),
        )
      }
    }
  }
}
