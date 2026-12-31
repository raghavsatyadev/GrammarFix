package io.github.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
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
import io.github.raghavsatyadev.appkit.energy.AuroraShape
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyChip
import io.github.raghavsatyadev.appkit.energy.EnergyCometPill
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyOpenRing
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.EnergySectionHeader
import io.github.raghavsatyadev.appkit.energy.FourPointSparkIcon
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.aurora
import io.github.raghavsatyadev.appkit.energy.filamentPill
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy
import io.github.raghavsatyadev.appkit.energy.rememberEnergyTime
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
 * Top-billing Borealis writing workspace: smoked/frost glass card with Cobalt aurora, GrammarFix's
 * single four-colour AI filament input box, live voice dictation, and Check CTA.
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
  val appHue = LocalAppEnergyHue.current
  val scheme = MaterialTheme.colorScheme
  val dark = isDarkEnergy
  val editorTime = rememberEnergyTime(isAnalyzing)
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
        EnergyGhostButton(onClick = onUndoDraft) {
          Text(stringResource(Res.string.action_undo))
        }
      }
      if (isAnalyzing) {
        EnergyCometPill(
          text = stringResource(Res.string.analyzing),
          active = true,
          hue = appHue,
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

    GlassPanel(
      shape = MaterialTheme.shapes.extraLarge,
      hue = appHue,
      glow = { if (isAnalyzing) 0.90f else 0.42f },
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .aurora(
              hue = { appHue },
              shape = AuroraShape.HORIZON,
              time = editorTime,
              gain = { if (isAnalyzing) 0.60f else 0.22f },
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // GrammarFix's single four-colour AI filament writing surface (rounded rect for multiline)
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .filamentPill(continuous = true, cornerRadius = 22.dp)
              .padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 14.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FourPointSparkIcon(
            size = 18.dp,
            spectral = true,
            spinDegPerSec = if (isAnalyzing) 64f else 0f,
            modifier = Modifier.padding(top = 3.dp),
          )
          Box(Modifier.weight(1f).heightIn(min = 104.dp)) {
            if (text.isEmpty()) {
              Text(
                text = stringResource(Res.string.editor_placeholder),
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurfaceVariant.copy(alpha = 0.65f),
              )
            }
            BasicTextField(
              value = text,
              onValueChange = onTextChange,
              readOnly = voice.isBusy,
              textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
              cursorBrush = SolidColor(if (dark) appHue.darkInk else appHue.ink),
              modifier = Modifier.fillMaxWidth().heightIn(min = 104.dp),
            )
          }
          if (text.isNotEmpty() && !voice.isBusy) {
            val clearLabel = stringResource(Res.string.action_clear)
            IconTooltip(clearLabel) {
              EnergyIconButton(onClick = onClearText) {
                Icon(
                  vectorResource(Res.drawable.ic_clear_filled),
                  contentDescription = clearLabel,
                )
              }
            }
          }
        }
        if (voice.isSupported) {
          VoiceDictationBar(voice, voiceActions)
        }
        EnergyButton(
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

/** Borealis tone preset strip with dedicated header above full-width scrollable pills. */
@Composable
internal fun TonePillStrip(
  tones: List<TonePreset>,
  selectedId: String,
  onSelect: (String) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    EnergySectionHeader(
      title = stringResource(Res.string.tone_picker_title),
      hue = EnergyHue.Violet,
    )
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      tones.forEach { tone ->
        val isSelected = tone.id == selectedId
        EnergyChip(
          onClick = { onSelect(tone.id) },
          selected = isSelected,
          hue = EnergyHue.Violet,
          leadingIcon =
            if (isSelected) {
              {
                Icon(
                  vectorResource(Res.drawable.ic_check_filled),
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              }
            } else null,
          modifier =
            Modifier.semantics {
              role = Role.RadioButton
              selected = isSelected
            },
        ) {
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

/** Horizontal peek strip of readable prose samples + compact `Run all 10` pill. */
@Composable
internal fun SamplePeekSection(
  activeText: String,
  benchmarkProgress: Int?,
  onSample: (String) -> Unit,
  onRunBenchmark: () -> Unit,
) {
  val samples = BenchmarkSentences.all
  val total = samples.size
  val appHue = LocalAppEnergyHue.current

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    EnergySectionHeader(
      title = stringResource(Res.string.samples_title),
      hue = appHue,
      trailing = {
        EnergySecondaryButton(
          onClick = onRunBenchmark,
          enabled = benchmarkProgress == null,
        ) {
          if (benchmarkProgress != null) {
            EnergyOpenRing(size = 16.dp, strokeWidth = 2.dp)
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
      },
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      itemsIndexed(samples) { index, sentence ->
        val isSelected = activeText == sentence
        GlassPanel(
          onClick = if (benchmarkProgress == null) ({ onSample(sentence) }) else null,
          shape = MaterialTheme.shapes.large,
          color =
            if (isSelected) MaterialTheme.colorScheme.surfaceContainer
            else MaterialTheme.colorScheme.surfaceContainerLow,
          hue = if (isSelected) EnergyHue.Violet else null,
          glow = { if (isSelected) 0.72f else 0f },
          modifier = Modifier.width(232.dp),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = (index + 1).toString().padStart(2, '0'),
              style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = sampleSnippet(sentence),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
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
