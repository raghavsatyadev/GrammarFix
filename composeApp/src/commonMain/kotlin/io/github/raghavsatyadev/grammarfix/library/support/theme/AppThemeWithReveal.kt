package io.github.raghavsatyadev.grammarfix.library.support.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.theme.ThemeRevealHost
import io.github.raghavsatyadev.grammarfix.data.AppSettingsRepository

/**
 * [AppTheme] in the colours the user picked, inside AppKit's [ThemeRevealHost] so a change of
 * colours is uncovered with a circle from the control that made it.
 */
@Composable
fun AppThemeWithReveal(settings: AppSettingsRepository, content: @Composable () -> Unit) {
  val mode by settings.themeMode.collectAsStateWithLifecycle()
  ThemeRevealHost(themeKey = mode) { AppTheme(darkTheme = mode.isDark, content = content) }
}
