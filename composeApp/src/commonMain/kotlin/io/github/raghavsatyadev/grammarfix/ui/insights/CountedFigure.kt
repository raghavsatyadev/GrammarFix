package io.github.raghavsatyadev.grammarfix.ui.insights

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalInspectionMode
import io.github.raghavsatyadev.appkit.motion.animateCountUp
import kotlin.math.roundToInt

/**
 * A real figure from the database, rolling up to its value with AppKit's `CountUp` the first time
 * the tab shows it and rolling from the figure on screen when a refresh changes it. It always ends
 * on [target], never past it, and shows [target] at once when animations are off (the app's reduce
 * motion switch or the device's own) and in previews, where nothing may start from zero.
 */
@Composable
internal fun countedFigure(target: Int): Int {
  if (LocalInspectionMode.current) return target
  return animateCountUp(target).value.roundToInt()
}
