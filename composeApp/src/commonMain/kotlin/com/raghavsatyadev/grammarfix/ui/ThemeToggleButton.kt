package com.raghavsatyadev.grammarfix.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.raghavsatyadev.grammarfix.data.ThemeMode
import com.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import com.raghavsatyadev.grammarfix.library.support.theme.rememberThemeRevealTrigger
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.ic_dark_mode_filled
import grammarfix.composeapp.generated.resources.ic_light_mode_filled
import grammarfix.composeapp.generated.resources.theme_switch_to_dark
import grammarfix.composeapp.generated.resources.theme_switch_to_light
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * A top-bar sun/moon button: shows the sun in dark colours and the moon in light ones, and one tap
 * switches to the other. The new colours are uncovered by a circle growing from the button.
 */
@Composable
fun ThemeToggleButton(
  mode: ThemeMode,
  onPick: (ThemeMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val dark = mode.isDark(isSystemInDarkTheme())
  val reveal = rememberThemeRevealTrigger()
  val label =
    stringResource(if (dark) Res.string.theme_switch_to_light else Res.string.theme_switch_to_dark)
  IconTooltip(label) {
    IconButton(
      onClick = {
        val next = if (dark) ThemeMode.LIGHT else ThemeMode.DARK
        reveal.run(!dark) { onPick(next) }
      },
      modifier = modifier.then(reveal.modifier),
    ) {
      Icon(
        imageVector =
          vectorResource(
            if (dark) Res.drawable.ic_light_mode_filled else Res.drawable.ic_dark_mode_filled
          ),
        contentDescription = label,
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun ThemeToggleButtonLightPreview() {
  AppTheme(darkTheme = false) { ThemeToggleButton(ThemeMode.LIGHT, {}) }
}

@Preview(showBackground = true)
@Composable
private fun ThemeToggleButtonDarkPreview() {
  AppTheme(darkTheme = true) { ThemeToggleButton(ThemeMode.DARK, {}) }
}
