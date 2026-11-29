package com.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.raghavsatyadev.grammarfix.engine.BenchmarkSentences
import com.raghavsatyadev.grammarfix.engine.SuggestionKind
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TonePickerCard(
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
internal fun ToneResultCard(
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
internal fun SamplesCard(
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
internal fun EditorCard(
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
internal fun SuggestionsCard(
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
