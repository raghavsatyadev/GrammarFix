@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.hero_diff_title
import grammarfix.composeapp.generated.resources.ic_auto_fix_high_filled
import grammarfix.composeapp.generated.resources.ic_check_filled
import grammarfix.composeapp.generated.resources.inference_failed
import grammarfix.composeapp.generated.resources.no_issues
import grammarfix.composeapp.generated.resources.onboarding_try_action
import grammarfix.composeapp.generated.resources.onboarding_try_checking
import grammarfix.composeapp.generated.resources.onboarding_try_default_sentence
import grammarfix.composeapp.generated.resources.onboarding_try_demo_note
import grammarfix.composeapp.generated.resources.onboarding_try_demo_title
import grammarfix.composeapp.generated.resources.onboarding_try_input_label
import grammarfix.composeapp.generated.resources.onboarding_try_tone_label
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.grammarfix.engine.CorrectionResult
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.engine.GrammarDiffAnalyzer
import io.github.raghavsatyadev.grammarfix.engine.TonePreset
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import io.github.raghavsatyadev.grammarfix.ui.components.StatusPill
import io.github.raghavsatyadev.grammarfix.ui.components.StatusTone
import io.github.raghavsatyadev.grammarfix.ui.playground.buildInlineDiffAnnotatedString
import io.github.raghavsatyadev.grammarfix.ui.tone.toneName
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private data class DemoToneSample(
  val id: String,
  val beforePrefix: String,
  val removed: String,
  val replacement: String,
  val afterSuffix: String,
)

private val DemoToneSamples =
  listOf(
    DemoToneSample(
      id = DefaultTonePresets.POLISH_ID,
      beforePrefix = "We ",
      removed = "was going to teh",
      replacement = "were going to the",
      afterSuffix = " office and forgot the report.",
    ),
    DemoToneSample(
      id = DefaultTonePresets.REPHRASE_ID,
      beforePrefix = "We ",
      removed = "was going to teh office and forget",
      replacement = "went to the office and left behind",
      afterSuffix = " the report.",
    ),
    DemoToneSample(
      id = DefaultTonePresets.SHORTEN_ID,
      beforePrefix = "We ",
      removed = "was going to teh office and",
      replacement = "forgot",
      afterSuffix = " the report at the office.",
    ),
    DemoToneSample(
      id = DefaultTonePresets.FRIENDLY_ID,
      beforePrefix = "Hey, we ",
      removed = "was going to teh",
      replacement = "headed to the",
      afterSuffix = " office and accidentally forgot the report.",
    ),
    DemoToneSample(
      id = DefaultTonePresets.FORMAL_ID,
      beforePrefix = "We ",
      removed = "was going to teh office",
      replacement = "visited the office yesterday",
      afterSuffix = " and inadvertently left the report behind.",
    ),
    DemoToneSample(
      id = DefaultTonePresets.ELABORATE_ID,
      beforePrefix = "We ",
      removed = "was going to teh office and forget",
      replacement = "were on our way to the office yesterday when we realized we had forgotten",
      afterSuffix = " the report.",
    ),
  )

/**
 * Interactive "Try it" body inside onboarding: shows a compact default-tone selector alongside
 * either a live editable sentence box backed by the on-device model (when ready) or the sample tone
 * preview card (while the model is not yet downloaded).
 */
@Composable
internal fun OnboardingTryItCard(
  text: String,
  onTextChange: (String) -> Unit,
  tones: List<TonePreset>,
  selectedToneId: String,
  onSelectTone: (String) -> Unit,
  isModelReady: Boolean,
  isTrying: Boolean,
  tryResult: CorrectionResult?,
  onCheckNow: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (!isModelReady) {
    InteractiveToneDemoCard(
      selectedToneId = selectedToneId,
      onSelectTone = onSelectTone,
      modifier = modifier,
    )
    return
  }

  val colors = MaterialTheme.colorScheme
  val activeTone = tones.firstOrNull { it.id == selectedToneId } ?: DefaultTonePresets.POLISH

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    DefaultToneCompactRow(
      tones = tones,
      selectedToneId = activeTone.id,
      onSelectTone = onSelectTone,
    )

    OutlinedTextField(
      value = text,
      onValueChange = onTextChange,
      label = { Text(stringResource(Res.string.onboarding_try_input_label)) },
      minLines = 3,
      shape = MaterialTheme.shapes.large,
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedContainerColor = colors.surfaceContainerLowest,
          unfocusedContainerColor = colors.surfaceContainerLowest,
          focusedBorderColor = colors.primary,
          unfocusedBorderColor = colors.outlineVariant.copy(alpha = 0.55f),
        ),
      modifier = Modifier.fillMaxWidth(),
    )

    Button(
      shapes = ButtonDefaults.shapes(),
      onClick = onCheckNow,
      enabled = text.isNotBlank() && !isTrying,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(
        imageVector = vectorResource(Res.drawable.ic_check_filled),
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(8.dp))
      Text(
        stringResource(
          if (isTrying) Res.string.onboarding_try_checking else Res.string.onboarding_try_action
        )
      )
    }

    if (isTrying) {
      if (animationsEnabled()) {
        LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
      } else {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
      }
    }

    if (tryResult != null) {
      TryItResultCard(toneLabel = toneName(activeTone), result = tryResult)
    }
  }
}

@Composable
private fun TryItResultCard(toneLabel: String, result: CorrectionResult) {
  val colors = MaterialTheme.colorScheme
  if (!result.isSuccess) {
    Text(
      text = result.errorMessage ?: stringResource(Res.string.inference_failed),
      style = MaterialTheme.typography.bodyMedium,
      color = colors.error,
    )
    return
  }

  val hasChanges = result.correctedText.trim() != result.originalText.trim()
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = colors.surfaceContainerHigh,
    contentColor = colors.onSurface,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(Res.string.hero_diff_title),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
        StatusPill(
          text = if (hasChanges) toneLabel else stringResource(Res.string.no_issues),
          tone = if (hasChanges) StatusTone.ACTIVE else StatusTone.POSITIVE,
        )
      }
      Text(
        text = buildInlineDiffAnnotatedString(result.diffs, result.correctedText),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.onSurface,
      )
    }
  }
}

@Composable
private fun DefaultToneCompactRow(
  tones: List<TonePreset>,
  selectedToneId: String,
  onSelectTone: (String) -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = stringResource(Res.string.onboarding_try_tone_label),
      style = MaterialTheme.typography.labelLarge,
      color = colors.onSurfaceVariant,
      modifier = Modifier.padding(end = 4.dp),
    )
    tones.forEach { preset ->
      ToneChip(
        label = toneName(preset),
        selected = preset.id == selectedToneId,
        onClick = { onSelectTone(preset.id) },
      )
    }
  }
}

@Composable
private fun ToneChip(label: String, selected: Boolean, onClick: () -> Unit) {
  val colors = MaterialTheme.colorScheme
  Surface(
    selected = selected,
    onClick = onClick,
    modifier = Modifier.semantics { role = Role.RadioButton },
    shape = if (selected) RoundedCornerShape(12.dp) else CircleShape,
    color = if (selected) colors.primaryContainer else colors.surfaceContainerHighest,
    contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (selected) {
        Icon(
          imageVector = vectorResource(Res.drawable.ic_check_filled),
          contentDescription = null,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      )
    }
  }
}

/**
 * Interactive sample tone preview inside onboarding when the model is not yet downloaded: tap a
 * tone pill to set your default tone and see a sample transformation.
 */
@Composable
internal fun InteractiveToneDemoCard(
  selectedToneId: String,
  onSelectTone: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeSample =
    DemoToneSamples.firstOrNull { it.id == selectedToneId } ?: DemoToneSamples.first()
  val colors = MaterialTheme.colorScheme

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    DefaultToneCompactRow(
      tones = DefaultTonePresets.all,
      selectedToneId = activeSample.id,
      onSelectTone = onSelectTone,
    )

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = vectorResource(Res.drawable.ic_auto_fix_high_filled),
        contentDescription = null,
        tint = colors.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = stringResource(Res.string.onboarding_try_demo_title),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = colors.primary,
      )
    }

    Surface(
      shape = RoundedCornerShape(14.dp),
      color = colors.surfaceContainerLow,
      modifier = Modifier.fillMaxWidth(),
    ) {
      AnimatedContent(
        targetState = activeSample,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "toneDemoPreview",
        modifier = Modifier.padding(12.dp),
      ) { sample ->
        val diffText = buildAnnotatedString {
          append(sample.beforePrefix)
          withStyle(
            SpanStyle(
              color = colors.onErrorContainer,
              background = colors.errorContainer.copy(alpha = 0.55f),
              textDecoration = TextDecoration.LineThrough,
            )
          ) {
            append(sample.removed)
          }
          append(" ")
          withStyle(
            SpanStyle(
              color = colors.onPrimaryContainer,
              background = colors.primaryContainer.copy(alpha = 0.85f),
              fontWeight = FontWeight.SemiBold,
            )
          ) {
            append(sample.replacement)
          }
          append(sample.afterSuffix)
        }
        Text(
          text = diffText,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.onSurface,
        )
      }
    }

    Text(
      text = stringResource(Res.string.onboarding_try_demo_note),
      style = MaterialTheme.typography.bodySmall,
      color = colors.onSurfaceVariant,
    )
  }
}

@Preview(name = "Try it live dark", showBackground = true, widthDp = 380)
@Composable
private fun OnboardingTryItLiveDarkPreview() {
  val original = stringResource(Res.string.onboarding_try_default_sentence)
  val corrected = "We were going to the office yesterday and forgot the report."
  AppTheme(darkTheme = true) {
    Surface(color = MaterialTheme.colorScheme.surface) {
      OnboardingTryItCard(
        text = original,
        onTextChange = {},
        tones = DefaultTonePresets.all,
        selectedToneId = DefaultTonePresets.POLISH_ID,
        onSelectTone = {},
        isModelReady = true,
        isTrying = false,
        tryResult =
          CorrectionResult(
            originalText = original,
            correctedText = corrected,
            latencyMs = 420L,
            isNonThinkingMode = true,
            diffs = GrammarDiffAnalyzer.computeDiff(original, corrected),
          ),
        onCheckNow = {},
        modifier = Modifier.padding(16.dp),
      )
    }
  }
}

@Preview(name = "Try it live light", showBackground = true, widthDp = 380)
@Composable
private fun OnboardingTryItLiveLightPreview() {
  val original = stringResource(Res.string.onboarding_try_default_sentence)
  AppTheme(darkTheme = false) {
    Surface(color = MaterialTheme.colorScheme.surface) {
      OnboardingTryItCard(
        text = original,
        onTextChange = {},
        tones = DefaultTonePresets.all,
        selectedToneId = DefaultTonePresets.FORMAL_ID,
        onSelectTone = {},
        isModelReady = true,
        isTrying = false,
        tryResult = null,
        onCheckNow = {},
        modifier = Modifier.padding(16.dp),
      )
    }
  }
}

@Preview(name = "Interactive tone demo dark", showBackground = true, widthDp = 360)
@Composable
private fun InteractiveToneDemoDarkPreview() {
  AppTheme(darkTheme = true) {
    Surface(color = MaterialTheme.colorScheme.surface) {
      InteractiveToneDemoCard(
        selectedToneId = DefaultTonePresets.POLISH_ID,
        onSelectTone = {},
        modifier = Modifier.padding(16.dp),
      )
    }
  }
}

@Preview(name = "Interactive tone demo light", showBackground = true, widthDp = 360)
@Composable
private fun InteractiveToneDemoLightPreview() {
  AppTheme(darkTheme = false) {
    Surface(color = MaterialTheme.colorScheme.surface) {
      InteractiveToneDemoCard(
        selectedToneId = DefaultTonePresets.FORMAL_ID,
        onSelectTone = {},
        modifier = Modifier.padding(16.dp),
      )
    }
  }
}
