package io.github.raghavsatyadev.grammarfix.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme

internal val PreviewContentPadding = PaddingValues(16.dp)

/**
 * Wraps a screen preview in [AppTheme] and the app's surface colour so dark and light previews
 * render against the same background the tab scaffold uses.
 */
@Composable
internal fun ScreenPreviewSurface(darkTheme: Boolean = true, content: @Composable () -> Unit) {
  AppTheme(darkTheme = darkTheme) {
    Surface(color = MaterialTheme.colorScheme.surface, content = content)
  }
}
