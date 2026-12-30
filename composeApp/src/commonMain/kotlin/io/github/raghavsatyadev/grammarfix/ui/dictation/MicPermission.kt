package io.github.raghavsatyadev.grammarfix.ui.dictation

import androidx.compose.runtime.Composable

/** Returns a function that asks for the microphone and reports the answer to [onResult]. */
@Composable expect fun rememberMicPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit
