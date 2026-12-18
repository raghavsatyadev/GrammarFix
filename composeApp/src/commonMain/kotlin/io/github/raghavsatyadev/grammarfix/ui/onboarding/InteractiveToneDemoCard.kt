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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.ic_auto_fix_high_filled
import grammarfix.composeapp.generated.resources.ic_check_filled
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

private data class DemoToneSample(
  val id: String,
  val label: String,
  val beforePrefix: String,
  val removed: String,
  val replacement: String,
  val afterSuffix: String,
)

private val DemoToneSamples =
  listOf(
    DemoToneSample(
      id = DefaultTonePresets.POLISH_ID,
      label = "Polish",
      beforePrefix = "We ",
      removed = "was going to teh",
      replacement = "were going to the",
      afterSuffix = " office and forgot the report.",
    ),
    DemoToneSample(
      id = DefaultTonePresets.FORMAL_ID,
      label = "Formal",
      beforePrefix = "We ",
      removed = "was going to teh office",
      replacement = "visited the office yesterday",
      afterSuffix = " and inadvertently left the report behind.",
    ),
    DemoToneSample(
      id = DefaultTonePresets.FRIENDLY_ID,
      label = "Friendly",
      beforePrefix = "Hey! We ",
      removed = "was going to teh",
      replacement = "headed to the",
      afterSuffix = " office and accidentally forgot the report.",
    ),
    DemoToneSample(
      id = DefaultTonePresets.SHORTEN_ID,
      label = "Shorten",
      beforePrefix = "We ",
      removed = "was going to teh office and",
      replacement = "forgot",
      afterSuffix = " the report at the office.",
    ),
  )

/**
 * Interactive live tone preview inside onboarding: tap a tone pill to immediately see how a rough
 * sentence transforms with highlighted before/after diffs.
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
        text = "Live tone preview",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = colors.primary,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      DemoToneSamples.forEach { sample ->
        val selected = sample.id == activeSample.id
        Surface(
          onClick = { onSelectTone(sample.id) },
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
              text = sample.label,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
          }
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(14.dp),
      color = colors.surfaceContainerLowest,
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
