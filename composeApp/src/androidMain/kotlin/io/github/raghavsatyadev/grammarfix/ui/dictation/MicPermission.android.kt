package io.github.raghavsatyadev.grammarfix.ui.dictation

import android.Manifest
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable

@Composable
actual fun rememberMicPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit {
  // Previews, screenshot tests and overlay windows have no activity to ask from.
  if (LocalActivityResultRegistryOwner.current == null) return { onResult(false) }
  val launcher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onResult)
  // Answers at once, without a dialog, when the permission is already held.
  return { launcher.launch(Manifest.permission.RECORD_AUDIO) }
}
