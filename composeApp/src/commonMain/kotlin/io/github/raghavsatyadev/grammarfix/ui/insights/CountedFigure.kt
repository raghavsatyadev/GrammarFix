package io.github.raghavsatyadev.grammarfix.ui.insights

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalInspectionMode
import io.github.raghavsatyadev.appkit.motion.COUNT_UP_STIFFNESS
import io.github.raghavsatyadev.appkit.motion.animateCountUp
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import kotlin.math.roundToInt

/**
 * Whether Insights has already played its opening count-up in this session, hoisted above
 * `NavDisplay` so revisiting the tab shows the real figure at once instead of restarting from 0.
 */
@Suppress("CompositionLocalAllowlist")
internal val LocalInsightsHasCounted = compositionLocalOf { false }

/**
 * A real figure from the database, rolling up to its value with AppKit's `CountUp` the first time
 * the tab shows it and rolling from the figure on screen when a refresh changes it. It always ends
 * on [target], never past it, and shows [target] at once when animations are off (the app's reduce
 * motion switch or the device's own), after the tab has already counted once, and in previews.
 */
@Composable
internal fun countedFigure(target: Int): Int {
  if (LocalInspectionMode.current) return target
  val alreadyCounted = LocalInsightsHasCounted.current
  val latchedAlreadyCounted = remember { alreadyCounted }
  if (latchedAlreadyCounted) {
    val enabled = animationsEnabled()
    val anim = remember { Animatable(target.toFloat()) }
    LaunchedEffect(target, enabled) {
      if (!enabled) {
        anim.snapTo(target.toFloat())
      } else {
        anim.animateTo(
          target.toFloat(),
          spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = COUNT_UP_STIFFNESS,
            visibilityThreshold = 0.5f,
          ),
        )
      }
    }
    return anim.value.roundToInt()
  }
  return animateCountUp(target).value.roundToInt()
}
