package io.github.raghavsatyadev.grammarfix.ui.playground

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyCometPill
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme

/** Target-anchored Borealis comet pill replacing a generic spinner during active reasoning. */
@Composable
internal fun ReasoningStatePill(
  label: String,
  animationsEnabled: Boolean = true,
  modifier: Modifier = Modifier,
) {
  EnergyCometPill(
    text = label,
    active = animationsEnabled,
    hue = LocalAppEnergyHue.current,
    modifier = modifier,
  )
}

@Preview(showBackground = true)
@Composable
private fun ReasoningStatePillDarkPreview() {
  AppTheme(darkTheme = true) {
    Surface { Box(Modifier.padding(16.dp)) { ReasoningStatePill(label = "Listening…") } }
  }
}

@Preview(showBackground = true)
@Composable
private fun ReasoningStatePillLightPreview() {
  AppTheme(darkTheme = false) {
    Surface { Box(Modifier.padding(16.dp)) { ReasoningStatePill(label = "Listening…") } }
  }
}
