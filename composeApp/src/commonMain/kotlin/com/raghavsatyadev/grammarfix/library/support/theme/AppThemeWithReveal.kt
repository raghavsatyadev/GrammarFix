package com.raghavsatyadev.grammarfix.library.support.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raghavsatyadev.grammarfix.data.AppSettingsRepository
import io.github.raghavsatyadev.appkit.theme.ThemeRevealHost

/**
 * [AppTheme] in the colours the user picked, inside AppKit's [ThemeRevealHost] so a change of
 * colours is uncovered with a circle from the control that made it.
 */
@Composable
fun AppThemeWithReveal(settings: AppSettingsRepository, content: @Composable () -> Unit) {
  val mode by settings.themeMode.collectAsStateWithLifecycle()
  ThemeRevealHost(themeKey = mode) { AppTheme(darkTheme = mode.isDark, content = content) }
}
