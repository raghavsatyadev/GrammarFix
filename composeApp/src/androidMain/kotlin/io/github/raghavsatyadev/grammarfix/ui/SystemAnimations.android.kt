package io.github.raghavsatyadev.grammarfix.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

@Composable
actual fun rememberSystemAnimationsEnabled(): Boolean {
  val context = LocalContext.current
  var enabled by remember(context) { mutableStateOf(readSystemAnimationsEnabled(context)) }
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    enabled = readSystemAnimationsEnabled(context)
  }
  return enabled
}

private fun readSystemAnimationsEnabled(context: Context): Boolean = runCatching {
  Settings.Global.getFloat(
    context.contentResolver,
    Settings.Global.ANIMATOR_DURATION_SCALE,
    1f,
  ) > 0f
}
  .getOrDefault(true)
