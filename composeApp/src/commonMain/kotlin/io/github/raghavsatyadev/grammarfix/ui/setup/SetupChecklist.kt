@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.setup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.action_grant
import grammarfix.composeapp.generated.resources.action_manage
import grammarfix.composeapp.generated.resources.ic_accessibility_filled
import grammarfix.composeapp.generated.resources.ic_check_filled
import grammarfix.composeapp.generated.resources.ic_cloud_download_filled
import grammarfix.composeapp.generated.resources.ic_layers_filled
import grammarfix.composeapp.generated.resources.perm_granted
import grammarfix.composeapp.generated.resources.perm_needed
import grammarfix.composeapp.generated.resources.setup_action_for
import grammarfix.composeapp.generated.resources.setup_intro
import grammarfix.composeapp.generated.resources.setup_progress_title
import grammarfix.composeapp.generated.resources.setup_ready_title
import io.github.raghavsatyadev.appkit.energy.AuroraShape
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.OnEnergy
import io.github.raghavsatyadev.appkit.energy.aurora
import io.github.raghavsatyadev.appkit.energy.fill
import io.github.raghavsatyadev.appkit.energy.isDarkEnergy
import io.github.raghavsatyadev.appkit.energy.rememberEnergyTime
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import io.github.raghavsatyadev.grammarfix.ui.components.MotionWavyProgress
import io.github.raghavsatyadev.grammarfix.ui.components.StatusPill
import io.github.raghavsatyadev.grammarfix.ui.components.StatusTone
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** One thing the assistant needs before it can start: the model or a system permission. */
@Immutable
internal data class Prerequisite(
  val title: String,
  val description: String,
  val icon: ImageVector,
  val done: Boolean,
  val onClick: () -> Unit,
  /** Replaces "Grant" for steps done somewhere other than system settings. */
  val actionLabel: String? = null,
  /** Replaces "Granted" on the status pill. */
  val doneLabel: String? = null,
  /** Set while the step is already under way, so the pill does not say "Needed". */
  val inProgressLabel: String? = null,
)

/** How far setup is: "2 of 3 steps done", or "Ready to go" once every step is done. */
@Composable
internal fun SetupReadinessHero(done: Int, total: Int, modifier: Modifier = Modifier) {
  val ready = done >= total
  val progress by
    animateFloatAsState(
      targetValue = if (total == 0) 1f else done / total.toFloat(),
      animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
      label = "setup progress",
    )
  val heroHue = if (ready) EnergyHue.Emerald else LocalAppEnergyHue.current
  val heroTime = rememberEnergyTime(done)
  GlassPanel(
    shape = MaterialTheme.shapes.extraLarge,
    hue = heroHue,
    glow = { if (ready) 0.85f else 0.65f },
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      Modifier.fillMaxWidth()
        .aurora(hue = { heroHue }, shape = AuroraShape.HORIZON, time = heroTime, gain = { 0.44f })
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      val swap = rememberSwapSpecs()
      AnimatedContent(
        targetState = if (ready) null else (done to total),
        transitionSpec = {
          (fadeIn(swap.fadeIn) + scaleIn(swap.scale, initialScale = 0.92f)) togetherWith
            fadeOut(swap.fadeOut)
        },
        contentKey = { it == null },
        label = "setup headline",
      ) { count ->
        Text(
          text =
            if (count == null) stringResource(Res.string.setup_ready_title)
            else stringResource(Res.string.setup_progress_title, count.first, count.second),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.SemiBold,
        )
      }
      Text(
        text = stringResource(Res.string.setup_intro),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      MotionWavyProgress(progress = { progress }, modifier = Modifier.fillMaxWidth())
    }
  }
}

@Preview
@Composable
private fun SetupReadinessHeroInProgressLightPreview() {
  AppTheme(darkTheme = false) { SetupReadinessHero(done = 2, total = 3) }
}

@Preview
@Composable
private fun SetupReadinessHeroInProgressDarkPreview() {
  AppTheme(darkTheme = true) { SetupReadinessHero(done = 2, total = 3) }
}

@Preview
@Composable
private fun SetupReadinessHeroReadyLightPreview() {
  AppTheme(darkTheme = false) { SetupReadinessHero(done = 3, total = 3) }
}

@Preview
@Composable
private fun SetupReadinessHeroReadyDarkPreview() {
  AppTheme(darkTheme = true) { SetupReadinessHero(done = 3, total = 3) }
}

/** The prerequisites as one segmented group: rows share the outer corners, a hairline apart. */
@Composable
internal fun PrerequisiteChecklist(items: List<Prerequisite>, modifier: Modifier = Modifier) {
  Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SEGMENT_GAP)) {
    items.forEachIndexed { index, item ->
      PrerequisiteRow(item = item, shape = segmentedShape(index, items.size))
    }
  }
}

/** Fake steps for the previews: the model pending, one permission granted, one still needed. */
@Composable
private fun previewPrerequisites(): List<Prerequisite> =
  listOf(
    Prerequisite(
      title = "Offline model",
      description = "Download the grammar model once; it runs on your phone after that.",
      icon = vectorResource(Res.drawable.ic_cloud_download_filled),
      done = false,
      onClick = {},
      actionLabel = "Open Model tab",
      doneLabel = "Ready",
    ),
    Prerequisite(
      title = "Display over other apps",
      description = "Lets the fix button float over the app you are typing in.",
      icon = vectorResource(Res.drawable.ic_layers_filled),
      done = true,
      onClick = {},
    ),
    Prerequisite(
      title = "Accessibility service",
      description = "Reads the text field you are typing in so it can be corrected.",
      icon = vectorResource(Res.drawable.ic_accessibility_filled),
      done = false,
      onClick = {},
    ),
  )

@Preview
@Composable
private fun PrerequisiteChecklistLightPreview() {
  AppTheme(darkTheme = false) { PrerequisiteChecklist(items = previewPrerequisites()) }
}

@Preview
@Composable
private fun PrerequisiteChecklistDarkPreview() {
  AppTheme(darkTheme = true) { PrerequisiteChecklist(items = previewPrerequisites()) }
}

@Composable
private fun PrerequisiteRow(item: Prerequisite, shape: RoundedCornerShape) {
  val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
  GlassPanel(
    shape = shape,
    hue = if (item.done) EnergyHue.Emerald else null,
    glow = { if (item.done) 0.45f else 0f },
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(Modifier.padding(20.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        StepBadge(icon = item.icon, done = item.done)
        Spacer(Modifier.width(12.dp))
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        StatusPill(
          text =
            if (item.done) item.doneLabel ?: stringResource(Res.string.perm_granted)
            else item.inProgressLabel ?: stringResource(Res.string.perm_needed),
          tone =
            when {
              item.done -> StatusTone.POSITIVE
              item.inProgressLabel != null -> StatusTone.ACTIVE
              else -> StatusTone.NEGATIVE
            },
        )
      }
      // A done step folds down to its title; the why is only needed while it is pending.
      AnimatedVisibility(
        visible = !item.done,
        enter = fadeIn(effects) + expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
        exit = fadeOut(effects) + shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
      ) {
        Text(
          text = item.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 12.dp),
        )
      }
      StepAction(item, modifier = Modifier.padding(top = 12.dp))
    }
  }
}

/** The step's icon, swapped for a check once it is done. */
@Composable
private fun StepBadge(icon: ImageVector, done: Boolean) {
  val hue = if (done) EnergyHue.Emerald else LocalAppEnergyHue.current
  val dark = isDarkEnergy
  val tint = if (done) OnEnergy else if (dark) hue.darkInk else hue.ink
  Box(
    modifier =
      Modifier.size(36.dp)
        .then(
          if (done)
            Modifier.background(
              androidx.compose.ui.graphics.Brush.linearGradient(hue.fill()),
              CircleShape,
            )
          else
            Modifier.background(hue.core.copy(alpha = if (dark) 0.16f else 0.12f), CircleShape)
              .border(1.dp, tint.copy(alpha = 0.35f), CircleShape)
        ),
    contentAlignment = Alignment.Center,
  ) {
    val swap = rememberSwapSpecs()
    AnimatedContent(
      targetState = done,
      transitionSpec = {
        (fadeIn(swap.fadeIn) + scaleIn(swap.scale, initialScale = 0.5f)) togetherWith
          fadeOut(swap.fadeOut)
      },
      contentAlignment = Alignment.Center,
      label = "step badge",
    ) { isDone ->
      Icon(
        imageVector = if (isDone) vectorResource(Res.drawable.ic_check_filled) else icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

/**
 * "Grant" while pending, "Manage" once done. Each button names its step for screen readers ("Grant
 * Display over other apps"), since every row has the same visible label.
 */
@Composable
private fun StepAction(item: Prerequisite, modifier: Modifier = Modifier) {
  val swap = rememberSwapSpecs()
  val resize = MaterialTheme.motionScheme.fastSpatialSpec<IntSize>()
  Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
    AnimatedContent(
      targetState = item.done,
      transitionSpec = {
        fadeIn(swap.fadeIn) togetherWith
          fadeOut(swap.fadeOut) using
          SizeTransform(sizeAnimationSpec = { _, _ -> resize })
      },
      label = "step action",
    ) { isDone ->
      val label =
        if (isDone) stringResource(Res.string.action_manage)
        else item.actionLabel ?: stringResource(Res.string.action_grant)
      // A custom label ("Open Model tab") already says what it does; wrapping it would read
      // "Open Model tab Offline model". Only the generic Grant/Manage need the step's name.
      val spoken =
        if (!isDone && item.actionLabel != null) null
        else stringResource(Res.string.setup_action_for, label, item.title)
      val described =
        if (spoken == null) Modifier else Modifier.semantics { contentDescription = spoken }
      if (isDone) {
        EnergyGhostButton(onClick = item.onClick, modifier = described) {
          Text(label)
        }
      } else {
        EnergyButton(onClick = item.onClick, modifier = described) {
          Text(label)
        }
      }
    }
  }
}

/** M3E springs for swapping one piece of content for another, read once from the theme. */
private class SwapSpecs(
  val fadeIn: FiniteAnimationSpec<Float>,
  val fadeOut: FiniteAnimationSpec<Float>,
  val scale: FiniteAnimationSpec<Float>,
)

@Composable
private fun rememberSwapSpecs(): SwapSpecs {
  val motion = MaterialTheme.motionScheme
  return remember(motion) {
    SwapSpecs(
      fadeIn = motion.defaultEffectsSpec(),
      fadeOut = motion.fastEffectsSpec(),
      scale = motion.fastSpatialSpec(),
    )
  }
}

private val SEGMENT_GAP: Dp = 2.dp
private val SEGMENT_OUTER: Dp = 28.dp
private val SEGMENT_INNER: Dp = 8.dp

/** Row [index] of [count]: outer corners on the group's ends, small ones where rows meet. */
private fun segmentedShape(index: Int, count: Int): RoundedCornerShape {
  if (count <= 1) return RoundedCornerShape(SEGMENT_OUTER)
  val top = if (index == 0) SEGMENT_OUTER else SEGMENT_INNER
  val bottom = if (index == count - 1) SEGMENT_OUTER else SEGMENT_INNER
  return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}
