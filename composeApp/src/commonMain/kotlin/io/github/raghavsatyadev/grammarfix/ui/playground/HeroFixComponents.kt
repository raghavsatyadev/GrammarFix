@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.action_copied
import grammarfix.composeapp.generated.resources.action_copy
import grammarfix.composeapp.generated.resources.action_open_model
import grammarfix.composeapp.generated.resources.action_use_rewrite
import grammarfix.composeapp.generated.resources.hero_diff_title
import grammarfix.composeapp.generated.resources.hero_model_banner_action
import grammarfix.composeapp.generated.resources.hero_model_banner_body
import grammarfix.composeapp.generated.resources.hero_model_banner_downloading
import grammarfix.composeapp.generated.resources.hero_model_banner_title
import grammarfix.composeapp.generated.resources.ic_check_filled
import grammarfix.composeapp.generated.resources.ic_cloud_download_filled
import grammarfix.composeapp.generated.resources.ic_content_copy
import grammarfix.composeapp.generated.resources.no_issues
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.EnergyTaskBanner
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.grammarfix.engine.DiffItem
import io.github.raghavsatyadev.grammarfix.engine.DiffType
import io.github.raghavsatyadev.grammarfix.engine.DownloadProgress
import io.github.raghavsatyadev.grammarfix.engine.DownloadStatus
import io.github.raghavsatyadev.grammarfix.engine.GrammarDiffAnalyzer
import io.github.raghavsatyadev.grammarfix.engine.QWEN3_MODEL_BYTES
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import io.github.raghavsatyadev.grammarfix.ui.components.StatusPill
import io.github.raghavsatyadev.grammarfix.ui.components.StatusTone
import io.github.raghavsatyadev.grammarfix.ui.components.oneDecimal
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Compact banner shown on the Hero Fix screen only when the offline model is not yet ready. Allows
 * starting the download directly or jumping to the Model tab without cluttering the editor.
 */
@Composable
internal fun ModelReadinessBanner(
  progress: DownloadProgress,
  onStartDownload: () -> Unit,
  onOpenModelTab: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (progress.status == DownloadStatus.COMPLETED) return
  val isDownloading = progress.status == DownloadStatus.DOWNLOADING
  val pct = "${progress.progressPercentage.toDouble().oneDecimal()}%"

  if (isDownloading) {
    EnergyTaskBanner(
      title = stringResource(Res.string.hero_model_banner_downloading, pct),
      subtitle = stringResource(Res.string.hero_model_banner_body),
      progress = (progress.progressPercentage / 100f).coerceIn(0f, 1f),
      active = true,
      hue = LocalAppEnergyHue.current,
      modifier = modifier,
    )
    return
  }

  GlassPanel(
    shape = MaterialTheme.shapes.extraLarge,
    hue = LocalAppEnergyHue.current,
    glow = { 0.65f },
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = vectorResource(Res.drawable.ic_cloud_download_filled),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = stringResource(Res.string.hero_model_banner_title),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
      }
      Text(
        text = stringResource(Res.string.hero_model_banner_body),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
      ) {
        EnergySecondaryButton(onClick = onOpenModelTab) {
          Text(stringResource(Res.string.action_open_model))
        }
        EnergyButton(onClick = onStartDownload) {
          Text(stringResource(Res.string.hero_model_banner_action))
        }
      }
    }
  }
}

/** Instant inline before->after diff result card with 1-tap Copy and Replace actions. */
@Suppress("DEPRECATION")
@Composable
internal fun HeroDiffResultCard(
  toneLabel: String,
  originalText: String,
  correctedText: String,
  diffs: List<DiffItem>,
  onApply: () -> Unit,
  modifier: Modifier = Modifier,
  alreadyPlayed: Boolean = false,
  onPlayed: () -> Unit = {},
) {
  val clipboard = LocalClipboardManager.current
  var copied by remember(correctedText) { mutableStateOf(false) }
  LaunchedEffect(copied) {
    if (copied) {
      delay(1800L)
      copied = false
    }
  }

  val hasChanges = correctedText.trim() != originalText.trim()
  val colors = MaterialTheme.colorScheme

  GlassPanel(
    shape = MaterialTheme.shapes.extraLarge,
    color = colors.surfaceContainer,
    hue = if (hasChanges) EnergyHue.Emerald else LocalAppEnergyHue.current,
    glow = { 0.72f },
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(Res.string.hero_diff_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
        if (!hasChanges) {
          StatusPill(stringResource(Res.string.no_issues), StatusTone.POSITIVE)
        } else {
          StatusPill(toneLabel, StatusTone.ACTIVE)
        }
      }

      // Each replaced word turns into the right one in place, once, as the real result shows.
      MorphingDiffText(
        diffs = diffs,
        fallback = correctedText,
        alreadyPlayed = alreadyPlayed,
        onPlayed = onPlayed,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        EnergySecondaryButton(
          onClick = {
            clipboard.setText(AnnotatedString(correctedText))
            copied = true
          },
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector =
              vectorResource(
                if (copied) Res.drawable.ic_check_filled else Res.drawable.ic_content_copy
              ),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(stringResource(if (copied) Res.string.action_copied else Res.string.action_copy))
        }
        if (hasChanges) {
          EnergyButton(
            onClick = onApply,
            hue = EnergyHue.Emerald,
            modifier = Modifier.weight(1f),
          ) {
            Text(stringResource(Res.string.action_use_rewrite))
          }
        }
      }
    }
  }
}

@Composable
internal fun buildInlineDiffAnnotatedString(
  diffs: List<DiffItem>,
  fallback: String,
): AnnotatedString {
  if (diffs.isEmpty()) return AnnotatedString(fallback)
  val colors = MaterialTheme.colorScheme
  val removedStyle =
    SpanStyle(
      color = colors.onErrorContainer,
      background = colors.errorContainer.copy(alpha = 0.50f),
      textDecoration = TextDecoration.LineThrough,
    )
  val addedStyle =
    SpanStyle(
      color = colors.onPrimaryContainer,
      background = colors.primaryContainer.copy(alpha = 0.78f),
      fontWeight = FontWeight.SemiBold,
    )
  return buildAnnotatedString {
    var needsSpace = false
    diffs.forEach { item ->
      if (item.correctedText == "\n" && item.type != DiffType.DELETED) {
        append("\n")
        needsSpace = false
        return@forEach
      }
      if (item.type == DiffType.DELETED && item.originalText == "\n") return@forEach
      if (needsSpace) append(" ")
      when (item.type) {
        DiffType.UNCHANGED -> append(item.correctedText)
        DiffType.DELETED -> withStyle(removedStyle) { append(item.originalText) }
        DiffType.INSERTED -> withStyle(addedStyle) { append(item.correctedText) }
        DiffType.REPLACED -> {
          withStyle(removedStyle) { append(item.originalText) }
          append(" ")
          withStyle(addedStyle) { append(item.correctedText) }
        }
      }
      needsSpace = true
    }
  }
}

@Preview(name = "Hero diff & banner dark", showBackground = true, widthDp = 380)
@Composable
private fun HeroFixComponentsDarkPreview() {
  val original = "We was going to teh office yesterday and forget the report."
  val corrected = "We were going to the office yesterday and forgot the report."
  AppTheme(darkTheme = true) {
    Surface(color = MaterialTheme.colorScheme.surface) {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModelReadinessBanner(
          progress =
            DownloadProgress(
              status = DownloadStatus.DOWNLOADING,
              downloadedBytes = (QWEN3_MODEL_BYTES * 0.42).toLong(),
              totalBytes = QWEN3_MODEL_BYTES,
              progressPercentage = 42.0f,
            ),
          onStartDownload = {},
          onOpenModelTab = {},
        )
        HeroDiffResultCard(
          toneLabel = "Polish",
          originalText = original,
          correctedText = corrected,
          diffs = GrammarDiffAnalyzer.computeDiff(original, corrected),
          onApply = {},
        )
      }
    }
  }
}

@Preview(name = "Hero diff & banner light", showBackground = true, widthDp = 380)
@Composable
private fun HeroFixComponentsLightPreview() {
  val original = "We was going to teh office yesterday and forget the report."
  val corrected = "We were going to the office yesterday and forgot the report."
  AppTheme(darkTheme = false) {
    Surface(color = MaterialTheme.colorScheme.surface) {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ModelReadinessBanner(
          progress = DownloadProgress(status = DownloadStatus.NOT_DOWNLOADED),
          onStartDownload = {},
          onOpenModelTab = {},
        )
        HeroDiffResultCard(
          toneLabel = "Formal",
          originalText = original,
          correctedText = corrected,
          diffs = GrammarDiffAnalyzer.computeDiff(original, corrected),
          onApply = {},
        )
      }
    }
  }
}
