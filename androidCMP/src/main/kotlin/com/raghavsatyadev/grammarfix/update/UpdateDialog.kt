package com.raghavsatyadev.grammarfix.update

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raghavsatyadev.grammarfix.BuildConfig
import com.raghavsatyadev.grammarfix.R
import com.raghavsatyadev.grammarfix.library.support.theme.AppTheme

/** The self-updater's dialog, driven by [updater]. Shows nothing while there is nothing to say. */
@Composable
fun UpdateDialog(updater: AppUpdater) {
  val state by updater.state.collectAsStateWithLifecycle()
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { updater.onResume() }
  UpdateDialogContent(
    state = state,
    versionName = BuildConfig.VERSION_NAME,
    onDownload = updater::download,
    onInstall = updater::install,
    onRetryCheck = updater::checkNow,
    onDismiss = updater::dismiss,
  )
}

@Composable
private fun UpdateDialogContent(
  state: UpdateState,
  versionName: String,
  onDownload: (AppUpdate) -> Unit,
  onInstall: () -> Unit,
  onRetryCheck: () -> Unit,
  onDismiss: () -> Unit,
) {
  val cancel = R.string.update_action_cancel
  val later = R.string.update_action_later
  when (state) {
    UpdateState.Hidden -> Unit
    UpdateState.Checking ->
      Dialog(
        title = stringResource(R.string.update_checking),
        dismissLabel = cancel,
        onDismiss = onDismiss,
      ) {
        LinearProgressIndicator()
      }
    UpdateState.UpToDate ->
      Dialog(
        title = stringResource(R.string.update_up_to_date_title),
        dismissLabel = R.string.update_action_ok,
        onDismiss = onDismiss,
      ) {
        Text(stringResource(R.string.update_up_to_date_body, versionName))
      }
    UpdateState.CheckFailed ->
      Dialog(
        title = stringResource(R.string.update_check_failed_title),
        dismissLabel = later,
        onDismiss = onDismiss,
        confirmLabel = R.string.update_action_retry,
        onConfirm = onRetryCheck,
      ) {
        Text(stringResource(R.string.update_check_failed_body))
      }
    is UpdateState.Available ->
      Dialog(
        title = stringResource(R.string.update_available_title),
        dismissLabel = later,
        onDismiss = onDismiss,
        confirmLabel = R.string.update_action_update,
        onConfirm = { onDownload(state.update) },
      ) {
        Text(stringResource(R.string.update_available_body, state.update.version))
      }
    is UpdateState.Downloading ->
      Dialog(
        title = stringResource(R.string.update_downloading_title, state.update.version),
        dismissLabel = cancel,
        onDismiss = onDismiss,
      ) {
        LinearProgressIndicator(progress = { state.progress })
      }
    is UpdateState.DownloadFailed ->
      Dialog(
        title = stringResource(R.string.update_download_failed_title),
        dismissLabel = later,
        onDismiss = onDismiss,
        confirmLabel = R.string.update_action_retry,
        onConfirm = { onDownload(state.update) },
      ) {
        Text(stringResource(R.string.update_download_failed_body))
      }
    is UpdateState.ReadyToInstall ->
      Dialog(
        title = stringResource(R.string.update_ready_title),
        dismissLabel = later,
        onDismiss = onDismiss,
        confirmLabel =
          if (state.needsPermission) R.string.update_action_allow
          else R.string.update_action_install,
        onConfirm = onInstall,
      ) {
        Text(
          if (state.needsPermission) stringResource(R.string.update_permission_body)
          else stringResource(R.string.update_ready_body, state.update.version)
        )
      }
  }
}

/** Closes only from its buttons, so a stray tap outside can't cancel a download. */
@Composable
private fun Dialog(
  title: String,
  dismissLabel: Int,
  onDismiss: () -> Unit,
  confirmLabel: Int? = null,
  onConfirm: () -> Unit = {},
  body: @Composable () -> Unit,
) {
  AlertDialog(
    onDismissRequest = {},
    title = { Text(title) },
    text = body,
    confirmButton = {
      if (confirmLabel != null) {
        TextButton(onClick = onConfirm) { Text(stringResource(confirmLabel)) }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(dismissLabel)) } },
  )
}

private val previewUpdate = AppUpdate(version = "0.0.5", apkUrl = "", sizeBytes = 0)

@Composable
private fun UpdatePreview(state: UpdateState, darkTheme: Boolean) {
  AppTheme(darkTheme = darkTheme) {
    UpdateDialogContent(
      state = state,
      versionName = "0.0.4",
      onDownload = {},
      onInstall = {},
      onRetryCheck = {},
      onDismiss = {},
    )
  }
}

@Preview
@Composable
private fun UpdateAvailableDarkPreview() {
  UpdatePreview(UpdateState.Available(previewUpdate), darkTheme = true)
}

@Preview
@Composable
private fun UpdateDownloadingLightPreview() {
  UpdatePreview(UpdateState.Downloading(previewUpdate, progress = 0.4f), darkTheme = false)
}
