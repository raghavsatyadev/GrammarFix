package io.github.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.grammarfix.engine.DiffItem
import io.github.raghavsatyadev.grammarfix.engine.DiffType
import io.github.raghavsatyadev.grammarfix.engine.GrammarDiffAnalyzer
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import kotlinx.coroutines.delay

/** Beyond this many words the card falls back to one plain text run: a flow of chips costs more. */
private const val MORPH_WORD_LIMIT = 90

/** The wrong word is read for this long before it turns into the right one. */
private const val MORPH_LEAD_IN_MILLIS = 380L

/** Gap between two fixes turning, so a sentence with several reads left to right. */
private const val MORPH_STAGGER_MILLIS = 120L

/** Only the first few fixes wait their turn; a long list never keeps the user waiting. */
private const val MORPH_STAGGER_STEPS = 5

/**
 * The corrected text as a line of words, where each word the model replaced turns into the right
 * one in place: the wrong word sits in the error colour, then swaps vertically for the corrected
 * one while its chip settles to the accent colour, and the struck original steps in beside it.
 *
 * Only a real result gets here (the caller shows the card once the model's answer matches the text
 * in the editor), so nothing morphs for a fix that never happened. With animations off, in a
 * preview, or for a very long text, the finished diff shows at once.
 */
@Composable
internal fun MorphingDiffText(
  diffs: List<DiffItem>,
  fallback: String,
  modifier: Modifier = Modifier,
  alreadyPlayed: Boolean = false,
  onPlayed: () -> Unit = {},
) {
  if (diffs.isEmpty() || diffs.size > MORPH_WORD_LIMIT) {
    Text(
      text = buildInlineDiffAnnotatedString(diffs = diffs, fallback = fallback),
      style = MaterialTheme.typography.bodyLarge,
      modifier = modifier,
    )
    return
  }
  val systemAnimate = animationsEnabled() && !LocalInspectionMode.current
  val shouldAnimate = remember(diffs) { !alreadyPlayed && systemAnimate }
  LaunchedEffect(diffs, shouldAnimate) { if (shouldAnimate) onPlayed() }
  key(diffs) {
    var turn = 0
    FlowRow(
      modifier = modifier.clearAndSetSemantics { contentDescription = fallback },
      horizontalArrangement = Arrangement.spacedBy(5.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      diffs.forEach { item ->
        when {
          item.correctedText == "\n" && item.type != DiffType.DELETED ->
            Spacer(Modifier.fillMaxWidth().height(0.dp))
          item.type == DiffType.DELETED && item.originalText == "\n" -> Unit
          item.type == DiffType.UNCHANGED ->
            Text(item.correctedText, style = MaterialTheme.typography.bodyLarge)
          item.type == DiffType.INSERTED -> WordChip(item.correctedText, added = true)
          item.type == DiffType.DELETED -> WordChip(item.originalText, added = false)
          item.type == DiffType.REPLACED -> {
            val delayMillis =
              MORPH_LEAD_IN_MILLIS + MORPH_STAGGER_MILLIS * turn.coerceAtMost(MORPH_STAGGER_STEPS)
            turn++
            MorphedWord(item, animate = shouldAnimate, delayMillis = delayMillis)
          }
        }
      }
    }
  }
}

/** A word the model added or took out, drawn as the chip the plain diff uses. */
@Composable
private fun WordChip(text: String, added: Boolean, modifier: Modifier = Modifier) {
  val colors = MaterialTheme.colorScheme
  Text(
    text = text,
    style = MaterialTheme.typography.bodyLarge,
    color = if (added) colors.onPrimaryContainer else colors.onErrorContainer,
    fontWeight = if (added) FontWeight.SemiBold else null,
    textDecoration = if (added) null else TextDecoration.LineThrough,
    modifier =
      modifier
        .background(
          if (added) colors.primaryContainer.copy(alpha = 0.78f)
          else colors.errorContainer.copy(alpha = 0.5f),
          WordShape,
        )
        .padding(horizontal = 4.dp),
  )
}

/** One replaced word: the wrong one turns into the right one in the same chip. */
@Composable
private fun MorphedWord(item: DiffItem, animate: Boolean, delayMillis: Long) {
  var turned by remember(item) { mutableStateOf(!animate) }
  LaunchedEffect(item, animate) {
    if (animate) {
      delay(delayMillis)
      turned = true
    } else {
      turned = true
    }
  }
  val colors = MaterialTheme.colorScheme
  val container by
    animateColorAsState(
      if (turned) colors.primaryContainer.copy(alpha = 0.78f)
      else colors.errorContainer.copy(alpha = 0.5f),
      animationSpec = AppMotion.effects(),
      label = "morphContainer",
    )
  val content by
    animateColorAsState(
      if (turned) colors.onPrimaryContainer else colors.onErrorContainer,
      animationSpec = AppMotion.effects(),
      label = "morphContent",
    )
  val struckAlpha by
    animateFloatAsState(
      targetValue = if (turned) 1f else 0f,
      animationSpec = AppMotion.effects(),
      label = "morphStruckAlpha",
    )
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(5.dp),
    verticalArrangement = Arrangement.spacedBy(5.dp),
    itemVerticalAlignment = Alignment.CenterVertically,
  ) {
    // Laid out at final size from the start; only alpha animates so neighbours never reflow.
    WordChip(
      text = item.originalText,
      added = false,
      modifier = Modifier.graphicsLayer { alpha = if (animate) struckAlpha else 1f },
    )
    if (!animate) {
      WordChip(text = item.correctedText, added = true)
    } else {
      AnimatedContent(
        targetState = turned,
        transitionSpec = { wordSwap() },
        modifier = Modifier.background(container, WordShape).padding(horizontal = 4.dp),
        label = "morphWord",
      ) { done ->
        Text(
          text = if (done) item.correctedText else item.originalText,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = if (done) FontWeight.SemiBold else null,
          color = content,
        )
      }
    }
  }
}

/** The word leaves upward and the right one rises into its place; the chip resizes with it. */
private fun AnimatedContentTransitionScope<Boolean>.wordSwap(): ContentTransform =
  (slideInVertically(AppMotion.spatial(fast = true)) { it / 2 } +
    fadeIn(AppMotion.effects())) togetherWith
    (slideOutVertically(AppMotion.spatial(fast = true)) { -it / 2 } +
      fadeOut(AppMotion.effects(fast = true))) using
    SizeTransform(clip = false) { _, _ -> AppMotion.spatial() }

private val WordShape = RoundedCornerShape(6.dp)

private const val PREVIEW_ORIGINAL = "We was going to teh office yesterday and forget the report."
private const val PREVIEW_CORRECTED = "We were going to the office yesterday and forgot the report."

@Preview(name = "Word morph dark", showBackground = true, widthDp = 380)
@Composable
private fun MorphingDiffTextDarkPreview() {
  AppTheme(darkTheme = true) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
      Column(Modifier.padding(16.dp)) {
        MorphingDiffText(
          diffs = GrammarDiffAnalyzer.computeDiff(PREVIEW_ORIGINAL, PREVIEW_CORRECTED),
          fallback = PREVIEW_CORRECTED,
        )
      }
    }
  }
}

@Preview(name = "Word morph light", showBackground = true, widthDp = 380)
@Composable
private fun MorphingDiffTextLightPreview() {
  AppTheme(darkTheme = false) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
      Column(Modifier.padding(16.dp)) {
        MorphingDiffText(
          diffs = GrammarDiffAnalyzer.computeDiff(PREVIEW_ORIGINAL, PREVIEW_CORRECTED),
          fallback = PREVIEW_CORRECTED,
        )
      }
    }
  }
}
