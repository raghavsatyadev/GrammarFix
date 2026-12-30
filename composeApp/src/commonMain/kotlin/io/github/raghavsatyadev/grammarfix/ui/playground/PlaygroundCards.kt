@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.playground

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.action_check_now
import grammarfix.composeapp.generated.resources.action_clear
import grammarfix.composeapp.generated.resources.action_undo
import grammarfix.composeapp.generated.resources.analyzing
import grammarfix.composeapp.generated.resources.benchmark_run
import grammarfix.composeapp.generated.resources.benchmark_running
import grammarfix.composeapp.generated.resources.editor_label
import grammarfix.composeapp.generated.resources.editor_placeholder
import grammarfix.composeapp.generated.resources.ic_check_filled
import grammarfix.composeapp.generated.resources.ic_clear_filled
import grammarfix.composeapp.generated.resources.ic_play_arrow_filled
import grammarfix.composeapp.generated.resources.samples_title
import grammarfix.composeapp.generated.resources.tone_picker_title
import grammarfix.composeapp.generated.resources.words_count_cd
import io.github.raghavsatyadev.appkit.components.IconTooltip
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.grammarfix.engine.BenchmarkSentences
import io.github.raghavsatyadev.grammarfix.engine.TonePreset
import io.github.raghavsatyadev.grammarfix.engine.dictation.VoiceDictationState
import io.github.raghavsatyadev.grammarfix.ui.components.StatusPill
import io.github.raghavsatyadev.grammarfix.ui.components.StatusTone
import io.github.raghavsatyadev.grammarfix.ui.dictation.VoiceDictationActions
import io.github.raghavsatyadev.grammarfix.ui.dictation.VoiceDictationBar
import io.github.raghavsatyadev.grammarfix.ui.tone.toneName
import org.jetbrains.compose.resources.pluralStringResource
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
  canUndoDraft: Boolean = false,
  onClearText: () -> Unit = { onTextChange("") },
  onUndoDraft: () -> Unit = {},
  voice: VoiceDictationState = VoiceDictationState(),
  voiceActions: VoiceDictationActions = VoiceDictationActions(),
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
      if (canUndoDraft && !voice.isBusy) {
        TextButton(shapes = ButtonDefaults.shapes(), onClick = onUndoDraft) {
          Text(stringResource(Res.string.action_undo))
        }
      }
      if (isAnalyzing) {
        ReasoningStatePill(
          label = stringResource(Res.string.analyzing),
          animationsEnabled = animationsEnabled(),
        )
      } else if (wordCount > 0) {
        val wordsDescription =
          pluralStringResource(Res.plurals.words_count_cd, wordCount, wordCount)
        StatusPill(
          text = "$wordCount",
          tone = StatusTone.NEUTRAL,
          modifier =
            Modifier.semantics(mergeDescendants = true) {
              contentDescription = wordsDescription
            },
        )
      }
    }

    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      modifier =
        Modifier.fillMaxWidth()
          .luminousWritingCanvas(
            isReasoning = isAnalyzing,
            animationsEnabled = animationsEnabled(),
          ),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = text,
          onValueChange = onTextChange,
          // Typing now would be overwritten by the next dictated words.
          readOnly = voice.isBusy,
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
            if (text.isNotEmpty() && !voice.isBusy) {
              val clearLabel = stringResource(Res.string.action_clear)
              IconTooltip(clearLabel) {
                IconButton(shapes = IconButtonDefaults.shapes(), onClick = onClearText) {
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
        if (voice.isSupported) {
          VoiceDictationBar(voice, voiceActions)
        }
        Button(
          shapes = ButtonDefaults.shapes(),
          onClick = onCheckNow,
          enabled = text.isNotBlank() && !isAnalyzing && !voice.isBusy,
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
 * wrapper card, morphing the active preset into a violet squircle.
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
      val isSelected = tone.id == selectedId
      Surface(
        onClick = { onSelect(tone.id) },
        shape = if (isSelected) MaterialTheme.shapes.medium else CircleShape,
        color =
          if (isSelected) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor =
          if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
          Modifier.semantics {
            role = Role.RadioButton
            selected = isSelected
          },
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
          if (isSelected) {
            Icon(
              vectorResource(Res.drawable.ic_check_filled),
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = toneName(tone),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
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
