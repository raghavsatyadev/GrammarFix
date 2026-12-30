package io.github.raghavsatyadev.grammarfix.ui.dictation

import androidx.compose.runtime.Composable

/** Dictation is not available on iOS. */
@Composable
actual fun rememberMicPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit = {
  onResult(false)
}
