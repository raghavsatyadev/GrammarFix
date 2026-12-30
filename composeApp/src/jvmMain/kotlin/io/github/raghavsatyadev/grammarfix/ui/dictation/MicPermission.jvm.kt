package io.github.raghavsatyadev.grammarfix.ui.dictation

import androidx.compose.runtime.Composable

/** Desktop has no runtime microphone permission. */
@Composable
actual fun rememberMicPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit = {
  onResult(true)
}
