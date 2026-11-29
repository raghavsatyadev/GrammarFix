package com.raghavsatyadev.grammarfix.ui.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.raghavsatyadev.grammarfix.engine.DownloadProgress
import com.raghavsatyadev.grammarfix.engine.DownloadStatus
import com.raghavsatyadev.grammarfix.engine.QWEN3_MODEL_BYTES
import com.raghavsatyadev.grammarfix.ui.components.PreviewContentPadding
import com.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface

private const val PREVIEW_MODEL_URL =
  "https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf"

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
fun ModelScreenNotDownloadedDarkPreview() {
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
fun ModelScreenDownloadingDarkPreview() {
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
fun ModelScreenPausedLightPreview() {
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
fun ModelScreenReadyDarkPreview() {
  ModelScreenPreviewHost(
    state =
      ModelUiState(
        modelUrl = PREVIEW_MODEL_URL,
        downloadProgress =
          DownloadProgress(
            status = DownloadStatus.COMPLETED,
            downloadedBytes = QWEN3_MODEL_BYTES,
            totalBytes = QWEN3_MODEL_BYTES,
            progressPercentage = 100f,
            modelPath = "/data/user/0/com.raghavsatyadev.grammarfix/files/qwen3.gguf",
          ),
        isFastMode = true,
        lastLatencyMs = 420L,
      ),
    darkTheme = true,
  )
}

@Preview(showBackground = true)
@Composable
fun ModelScreenReadyLightPreview() {
  ModelScreenPreviewHost(
    state =
      ModelUiState(
        modelUrl = PREVIEW_MODEL_URL,
        downloadProgress =
          DownloadProgress(
            status = DownloadStatus.COMPLETED,
            downloadedBytes = QWEN3_MODEL_BYTES,
            totalBytes = QWEN3_MODEL_BYTES,
            progressPercentage = 100f,
          ),
        isFastMode = false,
        lastLatencyMs = 1180L,
      ),
    darkTheme = false,
  )
}

@Preview(showBackground = true)
@Composable
fun ModelScreenErrorDarkPreview() {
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
