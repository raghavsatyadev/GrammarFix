package io.github.raghavsatyadev.grammarfix.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyBar
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue

/** Determinate Borealis energy progress bar replacing Material wavy progress. */
@Composable
internal fun MotionWavyProgress(progress: () -> Float, modifier: Modifier = Modifier) {
  EnergyBar(
    progress = { progress().coerceIn(0f, 1f) },
    hue = LocalAppEnergyHue.current,
    modifier = modifier,
    thickness = 8.dp,
  )
}
