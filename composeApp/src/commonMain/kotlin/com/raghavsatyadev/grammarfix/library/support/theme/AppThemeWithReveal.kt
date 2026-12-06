package com.raghavsatyadev.grammarfix.library.support.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raghavsatyadev.grammarfix.data.AppSettingsRepository

/**
 * [AppTheme] in the colours the user picked, inside a [ThemeRevealHost] so a change of colours is
 * uncovered with a circle from the control that made it.
 */
@Composable
fun AppThemeWithReveal(settings: AppSettingsRepository, content: @Composable () -> Unit) {
  val mode by settings.themeMode.collectAsStateWithLifecycle()
  val dark = mode.isDark(isSystemInDarkTheme())
  ThemeRevealHost(themeKey = dark) { AppTheme(darkTheme = dark, content = content) }
}
