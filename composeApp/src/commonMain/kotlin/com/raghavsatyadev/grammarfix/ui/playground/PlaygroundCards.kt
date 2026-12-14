@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.raghavsatyadev.grammarfix.engine.BenchmarkSentences
import com.raghavsatyadev.grammarfix.engine.SuggestionKind
import com.raghavsatyadev.grammarfix.engine.TextSuggestion
import com.raghavsatyadev.grammarfix.engine.TonePreset
import com.raghavsatyadev.grammarfix.engine.kind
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
import grammarfix.composeapp.generated.resources.ic_check_filled
import grammarfix.composeapp.generated.resources.ic_clear_filled
import grammarfix.composeapp.generated.resources.ic_play_arrow_filled
import grammarfix.composeapp.generated.resources.no_issues
import grammarfix.composeapp.generated.resources.overlay_accept
import grammarfix.composeapp.generated.resources.overlay_kind_add
import grammarfix.composeapp.generated.resources.overlay_kind_remove
import grammarfix.composeapp.generated.resources.overlay_kind_replace
import grammarfix.composeapp.generated.resources.samples_title
import grammarfix.composeapp.generated.resources.suggestions_title
import grammarfix.composeapp.generated.resources.tone_picker_title
import grammarfix.composeapp.generated.resources.tone_result_title
import io.github.raghavsatyadev.appkit.components.IconTooltip
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Top-billing hero writing workspace: an open header directly on the warm parchment / walnut canvas
 * paired with a focused sheet surface and the single primary Check CTA.
 */
@Composable
internal fun EditorHeroSection(
  text: String,
  isAnalyzing: Boolean,
  onTextChange: (String) -> Unit,
  onCheckNow: () -> Unit,
) {
  val wordCount =
    if (text.isBlank()) 0 else text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(Res.string.editor_label),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.weight(1f),
      )
      if (isAnalyzing) {
        ReasoningStatePill(label = stringResource(Res.string.analyzing))
      } else if (wordCount > 0) {
        StatusPill(text = "$wordCount", tone = StatusTone.NEUTRAL)
      }
    }

    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier = Modifier.fillMaxWidth().luminousWritingCanvas(isReasoning = isAnalyzing),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = text,
          onValueChange = onTextChange,
          placeholder = { Text(stringResource(Res.string.editor_placeholder)) },
          textStyle = MaterialTheme.typography.bodyLarge,
          minLines = 4,
          shape = MaterialTheme.shapes.large,
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            ),
          trailingIcon = {
            if (text.isNotEmpty()) {
              val clearLabel = stringResource(Res.string.action_clear)
              IconTooltip(clearLabel) {
                IconButton(shapes = IconButtonDefaults.shapes(), onClick = { onTextChange("") }) {
                  Icon(
                    vectorResource(Res.drawable.ic_clear_filled),
                    contentDescription = clearLabel,
                  )
                }
              }
            }
          },
          modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp),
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
  }
}

/**
 * Compact inline M3E pill strip for tone presets — sits directly on the canvas without a heavy
 * wrapper card, morphing the active preset into a warm terracotta squircle.
 */
@Composable
internal fun TonePillStrip(
  tones: List<TonePreset>,
  selectedId: String,
  onSelect: (String) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = stringResource(Res.string.tone_picker_title),
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 4.dp, end = 4.dp),
    )
    tones.forEach { tone ->
      val selected = tone.id == selectedId
      Surface(
        onClick = { onSelect(tone.id) },
        shape = if (selected) MaterialTheme.shapes.medium else CircleShape,
        color =
          if (selected) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor =
          if (selected) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurfaceVariant,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
          if (selected) {
            Icon(
              vectorResource(Res.drawable.ic_check_filled),
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = toneName(tone),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          )
        }
      }
    }
  }
}

/**
 * Horizontal peek strip of readable prose samples + compact tonal `Run all 10` pill, replacing
 * anonymous `#1..#10` placeholder chips so users see real sentences at a glance.
 */
@Composable
internal fun SamplePeekSection(
  activeText: String,
  benchmarkProgress: Int?,
  onSample: (String) -> Unit,
  onRunBenchmark: () -> Unit,
) {
  val samples = BenchmarkSentences.all
  val total = samples.size

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(Res.string.samples_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f),
      )
      FilledTonalButton(
        shapes = ButtonDefaults.shapes(),
        onClick = onRunBenchmark,
        enabled = benchmarkProgress == null,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
      ) {
        if (benchmarkProgress != null) {
          LoadingIndicator(Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text =
              stringResource(
                Res.string.benchmark_running,
                benchmarkProgress.toString(),
                total.toString(),
              ),
            style = MaterialTheme.typography.labelLarge,
          )
        } else {
          Icon(
            vectorResource(Res.drawable.ic_play_arrow_filled),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = stringResource(Res.string.benchmark_run, total.toString()),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      itemsIndexed(samples) { index, sentence ->
        val isSelected = activeText == sentence
        val container =
          if (isSelected) MaterialTheme.colorScheme.secondaryContainer
          else MaterialTheme.colorScheme.surfaceContainerLow
        val onContainer =
          if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
          else MaterialTheme.colorScheme.onSurface
        val eyebrowColor =
          if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
          else MaterialTheme.colorScheme.primary

        Surface(
          onClick = { onSample(sentence) },
          enabled = benchmarkProgress == null,
          shape = MaterialTheme.shapes.large,
          color = container,
          contentColor = onContainer,
          modifier = Modifier.width(232.dp),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = (index + 1).toString().padStart(2, '0'),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = eyebrowColor,
            )
            Text(
              text = sampleSnippet(sentence),
              style = MaterialTheme.typography.bodySmall,
              color = onContainer.copy(alpha = 0.9f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

private fun sampleSnippet(sentence: String): String =
  sentence.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()

/** The model's whole rewrite, to take or leave — rendered as a warm editorial sheet. */
@Composable
internal fun ToneResultCard(
  toneLabel: String,
  rewritten: String,
  canApply: Boolean,
  onApply: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.extraLarge,
    color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = stringResource(Res.string.tone_result_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
        StatusPill(toneLabel, StatusTone.ACTIVE)
      }
      Text(
        text = rewritten,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
      )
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
}

@Composable
internal fun SuggestionsCard(
  suggestions: List<TextSuggestion>,
  onAccept: (Int) -> Unit,
  onAcceptAll: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(Res.string.suggestions_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f),
      )
      if (suggestions.isEmpty()) {
        StatusPill(stringResource(Res.string.no_issues), StatusTone.POSITIVE)
      } else {
        StatusPill(suggestions.size.toString(), StatusTone.NEGATIVE)
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      suggestions.forEachIndexed { index, suggestion ->
        SuggestionRow(
          suggestion = suggestion,
          shape = segmentedItemShape(index = index, count = suggestions.size),
          onAccept = { onAccept(index) },
        )
      }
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

private fun segmentedItemShape(index: Int, count: Int): Shape {
  val outer = 24.dp
  val inner = 6.dp
  return when {
    count <= 1 -> RoundedCornerShape(outer)
    index == 0 ->
      RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
    index == count - 1 ->
      RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
    else -> RoundedCornerShape(inner)
  }
}

@Composable
private fun SuggestionRow(suggestion: TextSuggestion, shape: Shape, onAccept: () -> Unit) {
  val haptics = LocalHapticFeedback.current
  Surface(
    shape = shape,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
    ) {
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (suggestion.kind != SuggestionKind.ADD) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
            ) {
              Text(
                text = suggestion.original,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textDecoration = TextDecoration.LineThrough,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          if (suggestion.kind == SuggestionKind.REPLACE) {
            Icon(
              vectorResource(Res.drawable.ic_arrow_forward_filled),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
          }
          if (suggestion.kind != SuggestionKind.REMOVE) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            ) {
              Text(
                text = suggestion.replacement,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }
      }
      val acceptLabel = stringResource(Res.string.overlay_accept)
      IconTooltip(acceptLabel) {
        FilledTonalIconButton(
          shapes = IconButtonDefaults.shapes(),
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onAccept()
          },
        ) {
          Icon(vectorResource(Res.drawable.ic_check_filled), contentDescription = acceptLabel)
        }
      }
    }
  }
}
