package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.runtime.Composable

/** Whether system transition animations are enabled (animator duration scale > 0 on Android). */
@Composable expect fun rememberSystemAnimationsEnabled(): Boolean
