package io.github.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
) {
  if (diffs.isEmpty() || diffs.size > MORPH_WORD_LIMIT) {
    Text(
      text = buildInlineDiffAnnotatedString(diffs = diffs, fallback = fallback),
      style = MaterialTheme.typography.bodyLarge,
      modifier = modifier,
    )
    return
  }
  val animate = animationsEnabled() && !LocalInspectionMode.current
  var turn = 0
  FlowRow(
    modifier = modifier.clearAndSetSemantics { contentDescription = fallback },
    horizontalArrangement = Arrangement.spacedBy(5.dp),
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    diffs.forEach { item ->
      when (item.type) {
        DiffType.UNCHANGED -> Text(item.correctedText, style = MaterialTheme.typography.bodyLarge)
        DiffType.INSERTED -> WordChip(item.correctedText, added = true)
        DiffType.DELETED -> WordChip(item.originalText, added = false)
        DiffType.REPLACED -> {
          val delayMillis =
            MORPH_LEAD_IN_MILLIS + MORPH_STAGGER_MILLIS * turn.coerceAtMost(MORPH_STAGGER_STEPS)
          turn++
          MorphedWord(item, animate = animate, delayMillis = delayMillis)
        }
      }
    }
  }
}

/** A word the model added or took out, drawn as the chip the plain diff uses. */
@Composable
private fun WordChip(text: String, added: Boolean) {
  val colors = MaterialTheme.colorScheme
  Text(
    text = text,
    style = MaterialTheme.typography.bodyLarge,
    color = if (added) colors.onPrimaryContainer else colors.onErrorContainer,
    fontWeight = if (added) FontWeight.SemiBold else null,
    textDecoration = if (added) null else TextDecoration.LineThrough,
    modifier =
      Modifier.background(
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
  Row(verticalAlignment = Alignment.CenterVertically) {
    AnimatedVisibility(
      visible = turned && animate,
      enter = fadeIn(AppMotion.effects()) + expandHorizontally(AppMotion.spatial()),
      exit = fadeOut(AppMotion.effects(fast = true)) + shrinkHorizontally(AppMotion.spatial()),
    ) {
      Text(
        text = item.originalText,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.onErrorContainer.copy(alpha = 0.8f),
        textDecoration = TextDecoration.LineThrough,
        modifier = Modifier.padding(end = 5.dp),
      )
    }
    if (!animate) {
      // Animations off: the finished diff, original struck beside the fix, as the plain card shows.
      Text(
        text = item.originalText,
        style = MaterialTheme.typography.bodyLarge,
        color = colors.onErrorContainer,
        textDecoration = TextDecoration.LineThrough,
        modifier =
          Modifier.background(colors.errorContainer.copy(alpha = 0.5f), WordShape)
            .padding(horizontal = 4.dp),
      )
      Text(
        text = item.correctedText,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = colors.onPrimaryContainer,
        modifier =
          Modifier.padding(start = 5.dp)
            .background(colors.primaryContainer.copy(alpha = 0.78f), WordShape)
            .padding(horizontal = 4.dp),
      )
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
