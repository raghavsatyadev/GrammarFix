package io.github.raghavsatyadev.grammarfix.ui.setup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.ic_contrast_filled
import grammarfix.composeapp.generated.resources.theme_dark
import grammarfix.composeapp.generated.resources.theme_dark_title
import grammarfix.composeapp.generated.resources.theme_light
import grammarfix.composeapp.generated.resources.theme_title
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveThemeSwitchRow
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import io.github.raghavsatyadev.grammarfix.ui.components.SectionCard
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Dark or light, one switch. Flipping it uncovers the new colours with a circle from the switch
 * (AppKit `:theme-ui`).
 */
@Composable
fun ThemeCard(
  selected: AppThemeMode,
  onPick: (AppThemeMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  SectionCard(
    title = stringResource(Res.string.theme_title),
    icon = vectorResource(Res.drawable.ic_contrast_filled),
    modifier = modifier,
  ) {
    ExpressiveThemeSwitchRow(
      mode = selected,
      onModeChange = onPick,
      title = stringResource(Res.string.theme_dark_title),
      lightLabel = stringResource(Res.string.theme_light),
      darkLabel = stringResource(Res.string.theme_dark),
    )
  }
}

@Preview
@Composable
private fun ThemeCardDarkPreview() {
  AppTheme(darkTheme = true) {
    var mode by remember { mutableStateOf(AppThemeMode.DARK) }
    ThemeCard(selected = mode, onPick = { mode = it })
  }
}

@Preview
@Composable
private fun ThemeCardLightPreview() {
  AppTheme(darkTheme = false) {
    var mode by remember { mutableStateOf(AppThemeMode.LIGHT) }
    ThemeCard(selected = mode, onPick = { mode = it })
  }
}
