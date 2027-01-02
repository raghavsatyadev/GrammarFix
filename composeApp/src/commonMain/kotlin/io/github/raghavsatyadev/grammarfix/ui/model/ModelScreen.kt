package io.github.raghavsatyadev.grammarfix.ui.model

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.action_cancel
import grammarfix.composeapp.generated.resources.action_delete_model
import grammarfix.composeapp.generated.resources.action_download_model
import grammarfix.composeapp.generated.resources.action_pause
import grammarfix.composeapp.generated.resources.action_resume
import grammarfix.composeapp.generated.resources.delete_model_message
import grammarfix.composeapp.generated.resources.delete_model_title
import grammarfix.composeapp.generated.resources.download_progress
import grammarfix.composeapp.generated.resources.download_speed
import grammarfix.composeapp.generated.resources.download_status_downloading
import grammarfix.composeapp.generated.resources.download_status_error
import grammarfix.composeapp.generated.resources.download_status_not_downloaded
import grammarfix.composeapp.generated.resources.download_status_paused
import grammarfix.composeapp.generated.resources.download_status_ready
import grammarfix.composeapp.generated.resources.download_title
import grammarfix.composeapp.generated.resources.download_url_label
import grammarfix.composeapp.generated.resources.ic_bolt_filled
import grammarfix.composeapp.generated.resources.ic_cloud_download_filled
import grammarfix.composeapp.generated.resources.ic_delete_outline_filled
import grammarfix.composeapp.generated.resources.ic_download_filled
import grammarfix.composeapp.generated.resources.ic_pause_filled
import grammarfix.composeapp.generated.resources.last_latency
import grammarfix.composeapp.generated.resources.thinking_off
import grammarfix.composeapp.generated.resources.thinking_on
import grammarfix.composeapp.generated.resources.thinking_title
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyDialog
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergySecondaryButton
import io.github.raghavsatyadev.appkit.energy.EnergySwitch
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.grammarfix.engine.DownloadProgress
import io.github.raghavsatyadev.grammarfix.engine.DownloadStatus
import io.github.raghavsatyadev.grammarfix.engine.GrammarAssistantViewModel
import io.github.raghavsatyadev.grammarfix.engine.QWEN3_MODEL_BYTES
import io.github.raghavsatyadev.grammarfix.engine.dictation.VoiceDictationState
import io.github.raghavsatyadev.grammarfix.ui.components.MotionWavyProgress
import io.github.raghavsatyadev.grammarfix.ui.components.PREVIEW_MODEL_URL
import io.github.raghavsatyadev.grammarfix.ui.components.PreviewContentPadding
import io.github.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface
import io.github.raghavsatyadev.grammarfix.ui.components.SectionCard
import io.github.raghavsatyadev.grammarfix.ui.components.StatusPill
import io.github.raghavsatyadev.grammarfix.ui.components.StatusTone
import io.github.raghavsatyadev.grammarfix.ui.components.oneDecimal
import io.github.raghavsatyadev.grammarfix.ui.components.previewReadyModelState
import io.github.raghavsatyadev.grammarfix.ui.dictation.VoiceModelActions
import io.github.raghavsatyadev.grammarfix.ui.dictation.rememberVoiceModelActions
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel

/** Pure UI state for [ModelScreenContent]. */
@Immutable
data class ModelUiState(
  val modelUrl: String = "",
  val downloadProgress: DownloadProgress = DownloadProgress(),
  val isFastMode: Boolean = true,
  val lastLatencyMs: Long? = null,
  val voice: VoiceDictationState = VoiceDictationState(),
)

/** Model tab: getting the offline model onto the device. */
@Composable
fun ModelScreen(
  viewModel: GrammarAssistantViewModel = koinViewModel(),
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
) {
  val modelUrl by viewModel.modelUrlInput.collectAsStateWithLifecycle()
  val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
  val isFastMode by viewModel.isNonThinkingMode.collectAsStateWithLifecycle()
  val lastResult by viewModel.correctionResult.collectAsStateWithLifecycle()
  val voice by viewModel.voiceState.collectAsStateWithLifecycle()

  ModelScreenContent(
    state =
      ModelUiState(
        modelUrl = modelUrl,
        downloadProgress = downloadProgress,
        isFastMode = isFastMode,
        lastLatencyMs = lastResult?.takeIf { it.isSuccess }?.latencyMs,
        voice = voice,
      ),
    voiceActions = rememberVoiceModelActions(viewModel),
    onUrlChanged = viewModel::onModelUrlChanged,
    onStartDownload = viewModel::startModelDownload,
    onPauseDownload = viewModel::pauseModelDownload,
    onDeleteModel = viewModel::deleteModel,
    onToggleFastMode = viewModel::toggleNonThinkingMode,
    contentPadding = contentPadding,
    modifier = modifier,
  )
}

/** Stateless body of [ModelScreen], decoupled from ViewModels and Koin for Compose previews. */
@Composable
fun ModelScreenContent(
  state: ModelUiState,
  onUrlChanged: (String) -> Unit,
  onStartDownload: () -> Unit,
  onPauseDownload: () -> Unit,
  onDeleteModel: () -> Unit,
  onToggleFastMode: () -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
  voiceActions: VoiceModelActions = VoiceModelActions(),
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 680.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(contentPadding),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      ModelDownloadCard(
        modelUrl = state.modelUrl,
        progress = state.downloadProgress,
        onUrlChanged = onUrlChanged,
        onStart = onStartDownload,
        onPause = onPauseDownload,
        onDelete = onDeleteModel,
      )

      FastModeCard(
        enabled = state.isFastMode,
        lastLatencyMs = state.lastLatencyMs,
        onToggle = onToggleFastMode,
      )

      if (state.voice.isSupported) {
        VoiceModelsCard(state.voice, voiceActions)
      }
    }
  }
}

@Composable
private fun ModelScreenPreviewHost(state: ModelUiState, darkTheme: Boolean) {
  ScreenPreviewSurface(darkTheme = darkTheme) {
    ModelScreenContent(
      state = state,
      onUrlChanged = {},
      onStartDownload = {},
      onPauseDownload = {},
      onDeleteModel = {},
      onToggleFastMode = {},
      contentPadding = PreviewContentPadding,
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun ModelScreenNotDownloadedDarkPreview() {
  ModelScreenPreviewHost(
    state =
      ModelUiState(
        modelUrl = PREVIEW_MODEL_URL,
        downloadProgress = DownloadProgress(status = DownloadStatus.NOT_DOWNLOADED),
        isFastMode = true,
      ),
    darkTheme = true,
  )
}

@Preview(showBackground = true)
@Composable
private fun ModelScreenDownloadingDarkPreview() {
  ModelScreenPreviewHost(
    state =
      ModelUiState(
        modelUrl = PREVIEW_MODEL_URL,
        downloadProgress =
          DownloadProgress(
            status = DownloadStatus.DOWNLOADING,
            downloadedBytes = (QWEN3_MODEL_BYTES * 0.48).toLong(),
            totalBytes = QWEN3_MODEL_BYTES,
            progressPercentage = 48.2f,
            speedKbps = 12_697.6f,
          ),
        isFastMode = true,
      ),
    darkTheme = true,
  )
}

@Preview(showBackground = true)
@Composable
private fun ModelScreenPausedLightPreview() {
  ModelScreenPreviewHost(
    state =
      ModelUiState(
        modelUrl = PREVIEW_MODEL_URL,
        downloadProgress =
          DownloadProgress(
            status = DownloadStatus.PAUSED,
            downloadedBytes = (QWEN3_MODEL_BYTES * 0.64).toLong(),
            totalBytes = QWEN3_MODEL_BYTES,
            progressPercentage = 64.0f,
          ),
        isFastMode = true,
      ),
    darkTheme = false,
  )
}

@Preview(showBackground = true)
@Composable
private fun ModelScreenReadyDarkPreview() {
  ModelScreenPreviewHost(state = previewReadyModelState, darkTheme = true)
}

@Preview(showBackground = true)
@Composable
private fun ModelScreenReadyLightPreview() {
  ModelScreenPreviewHost(
    state = previewReadyModelState.copy(isFastMode = false, lastLatencyMs = 1180L),
    darkTheme = false,
  )
}

@Preview(showBackground = true)
@Composable
private fun ModelScreenErrorDarkPreview() {
  ModelScreenPreviewHost(
    state =
      ModelUiState(
        modelUrl = PREVIEW_MODEL_URL,
        downloadProgress =
          DownloadProgress(
            status = DownloadStatus.ERROR,
            errorMessage = "Connection timed out after 30 s. Check your network and try again.",
          ),
        isFastMode = true,
      ),
    darkTheme = true,
  )
}

@Composable
private fun ModelDownloadCard(
  modelUrl: String,
  progress: DownloadProgress,
  onUrlChanged: (String) -> Unit,
  onStart: () -> Unit,
  onPause: () -> Unit,
  onDelete: () -> Unit,
) {
  val (statusText, tone) =
    when (progress.status) {
      DownloadStatus.NOT_DOWNLOADED ->
        stringResource(Res.string.download_status_not_downloaded) to StatusTone.NEUTRAL
      DownloadStatus.DOWNLOADING ->
        stringResource(Res.string.download_status_downloading) to StatusTone.ACTIVE
      DownloadStatus.PAUSED ->
        stringResource(Res.string.download_status_paused) to StatusTone.ACTIVE
      DownloadStatus.COMPLETED ->
        stringResource(Res.string.download_status_ready) to StatusTone.POSITIVE
      DownloadStatus.ERROR ->
        stringResource(Res.string.download_status_error) to StatusTone.NEGATIVE
    }

  var showDeleteConfirm by remember { mutableStateOf(false) }
  if (showDeleteConfirm) {
    EnergyDialog(
      onDismissRequest = { showDeleteConfirm = false },
      hue = EnergyHue.Coral,
      title = { Text(stringResource(Res.string.delete_model_title)) },
      text = { Text(stringResource(Res.string.delete_model_message)) },
      confirmButton = {
        EnergyButton(
          onClick = {
            showDeleteConfirm = false
            onDelete()
          },
          hue = EnergyHue.Coral,
        ) {
          Text(stringResource(Res.string.action_delete_model))
        }
      },
      dismissButton = {
        EnergyGhostButton(onClick = { showDeleteConfirm = false }) {
          Text(stringResource(Res.string.action_cancel))
        }
      },
    )
  }

  SectionCard(
    title = stringResource(Res.string.download_title),
    icon = vectorResource(Res.drawable.ic_cloud_download_filled),
    trailing = { StatusPill(statusText, tone) },
  ) {
    val focusManager = LocalFocusManager.current
    EnergyTextField(
      value = modelUrl,
      onValueChange = { onUrlChanged(it.replace("\n", "").replace("\r", "")) },
      label = stringResource(Res.string.download_url_label),
      singleLine = false,
      minLines = 4,
      maxLines = 4,
      enabled = progress.status != DownloadStatus.DOWNLOADING,
      textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
      keyboardOptions =
        KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
      keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
      modifier = Modifier.fillMaxWidth(),
    )

    if (
      progress.status == DownloadStatus.DOWNLOADING ||
        progress.status == DownloadStatus.PAUSED ||
        (progress.status == DownloadStatus.ERROR && progress.downloadedBytes > 0L)
    ) {
      DownloadProgressRow(progress)
    }

    progress.errorMessage
      ?.takeIf { progress.status == DownloadStatus.ERROR }
      ?.let { message ->
        Text(
          message,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
      when (progress.status) {
        DownloadStatus.NOT_DOWNLOADED,
        DownloadStatus.ERROR ->
          EnergyButton(onClick = onStart) {
            Icon(vectorResource(Res.drawable.ic_download_filled), contentDescription = null)
            Text(stringResource(Res.string.action_download_model), Modifier.padding(start = 8.dp))
          }
        DownloadStatus.DOWNLOADING ->
          EnergySecondaryButton(onClick = onPause) {
            Icon(vectorResource(Res.drawable.ic_pause_filled), contentDescription = null)
            Text(stringResource(Res.string.action_pause), Modifier.padding(start = 8.dp))
          }
        DownloadStatus.PAUSED ->
          EnergyButton(onClick = onStart) {
            Icon(vectorResource(Res.drawable.ic_download_filled), contentDescription = null)
            Text(stringResource(Res.string.action_resume), Modifier.padding(start = 8.dp))
          }
        DownloadStatus.COMPLETED ->
          EnergySecondaryButton(
            onClick = { showDeleteConfirm = true },
            hue = EnergyHue.Coral,
          ) {
            Icon(vectorResource(Res.drawable.ic_delete_outline_filled), contentDescription = null)
            Text(stringResource(Res.string.action_delete_model), Modifier.padding(start = 8.dp))
          }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DownloadProgressRow(progress: DownloadProgress) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    MotionWavyProgress(
      progress = { progress.progressPercentage / 100f },
      modifier = Modifier.fillMaxWidth(),
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(
        text =
          stringResource(
            Res.string.download_progress,
            (progress.downloadedBytes / MB).toString(),
            (progress.totalBytes / MB).toString(),
            "${progress.progressPercentage.toDouble().oneDecimal()}%",
          ),
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (progress.status == DownloadStatus.DOWNLOADING) {
        Text(
          text =
            stringResource(Res.string.download_speed, (progress.speedKbps / 1024.0).oneDecimal()),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun FastModeCard(enabled: Boolean, lastLatencyMs: Long?, onToggle: () -> Unit) {
  val title = stringResource(Res.string.thinking_title)
  SectionCard(
    title = title,
    icon = vectorResource(Res.drawable.ic_bolt_filled),
    trailing = {
      EnergySwitch(
        checked = enabled,
        onCheckedChange = { onToggle() },
        // The card title is a separate node, so TalkBack would otherwise announce a bare switch.
        modifier = Modifier.semantics { contentDescription = title },
      )
    },
  ) {
    Text(
      text = stringResource(if (enabled) Res.string.thinking_on else Res.string.thinking_off),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    lastLatencyMs?.let { latency ->
      StatusPill(
        text = stringResource(Res.string.last_latency, latency.toString()),
        tone = StatusTone.POSITIVE,
      )
    }
  }
}

private const val MB = 1024 * 1024
