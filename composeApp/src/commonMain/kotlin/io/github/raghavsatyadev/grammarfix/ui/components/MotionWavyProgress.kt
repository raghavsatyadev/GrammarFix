@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.animationsEnabled

/** Determinate wavy progress that lies flat and still when the system turns animations off. */
@Composable
internal fun MotionWavyProgress(progress: () -> Float, modifier: Modifier = Modifier) {
  val motion = animationsEnabled()
  LinearWavyProgressIndicator(
    progress = { progress().coerceIn(0f, 1f) },
    modifier = modifier,
    amplitude = if (motion) WavyProgressIndicatorDefaults.indicatorAmplitude else { _ -> 0f },
    waveSpeed = if (motion) WavyProgressIndicatorDefaults.LinearDeterminateWavelength else 0.dp,
  )
}
