package io.github.raghavsatyadev.grammarfix.ui.components

import io.github.raghavsatyadev.grammarfix.engine.DownloadProgress
import io.github.raghavsatyadev.grammarfix.engine.DownloadStatus
import io.github.raghavsatyadev.grammarfix.engine.QWEN3_MODEL_BYTES
import io.github.raghavsatyadev.grammarfix.engine.ToneReading
import io.github.raghavsatyadev.grammarfix.ui.insights.ACTIVITY_DAYS
import io.github.raghavsatyadev.grammarfix.ui.insights.Insights
import io.github.raghavsatyadev.grammarfix.ui.insights.Metric
import io.github.raghavsatyadev.grammarfix.ui.model.ModelUiState

internal const val PREVIEW_MODEL_URL =
  "https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf"

internal val previewReadyModelState =
  ModelUiState(
    modelUrl = PREVIEW_MODEL_URL,
    downloadProgress =
      DownloadProgress(
        status = DownloadStatus.COMPLETED,
        downloadedBytes = QWEN3_MODEL_BYTES,
        totalBytes = QWEN3_MODEL_BYTES,
        progressPercentage = 100f,
        modelPath = "/data/user/0/io.github.raghavsatyadev.grammarfix/files/qwen3.gguf",
      ),
    isFastMode = true,
    lastLatencyMs = 420L,
  )

internal val previewInsights =
  Insights(
    wordsPolished = Metric(value = 1284, previous = 990),
    fixesApplied = Metric(value = 96, previous = 120),
    cleanPercent = 92,
    previousCleanPercent = 88,
    wordsPerDay = List(ACTIVITY_DAYS) { (it * 37 % 13) * 14 },
    fixesPerDay = List(ACTIVITY_DAYS) { (it * 17 % 7) * 3 },
    replaced = 61,
    inserted = 22,
    deleted = 13,
    corrections = 42,
  )

internal val previewEmptyInsights =
  Insights(
    wordsPolished = Metric(0, 0),
    fixesApplied = Metric(0, 0),
    cleanPercent = null,
    previousCleanPercent = null,
    wordsPerDay = List(ACTIVITY_DAYS) { 0 },
    fixesPerDay = List(ACTIVITY_DAYS) { 0 },
    replaced = 0,
    inserted = 0,
    deleted = 0,
    corrections = 0,
  )

internal val previewToneReading =
  ToneReading(
    labels = listOf("casual", "urgent"),
    summary = "A relaxed but pressing request for a file.",
  )
