package com.raghavsatyadev.grammarfix.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.raghavsatyadev.grammarfix.engine.DownloadProgress
import com.raghavsatyadev.grammarfix.engine.DownloadStatus
import com.raghavsatyadev.grammarfix.engine.QWEN3_MODEL_BYTES
import com.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import com.raghavsatyadev.grammarfix.ui.insights.ACTIVITY_DAYS
import com.raghavsatyadev.grammarfix.ui.insights.Insights
import com.raghavsatyadev.grammarfix.ui.insights.InsightsScreenContent
import com.raghavsatyadev.grammarfix.ui.insights.InsightsUiState
import com.raghavsatyadev.grammarfix.ui.insights.Metric
import com.raghavsatyadev.grammarfix.ui.model.ModelScreenContent
import com.raghavsatyadev.grammarfix.ui.model.ModelUiState

private val previewReadyModelState =
  ModelUiState(
    modelUrl =
      "https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf",
    downloadProgress =
      DownloadProgress(
        status = DownloadStatus.COMPLETED,
        downloadedBytes = QWEN3_MODEL_BYTES,
        totalBytes = QWEN3_MODEL_BYTES,
        progressPercentage = 100f,
      ),
    isFastMode = true,
    lastLatencyMs = 420L,
  )

private val previewAppInsights =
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

@Preview(showBackground = true)
@Composable
fun GrammarFixAppDarkPreview() {
  AppTheme(darkTheme = true) {
    GrammarFixAppContent(
      onboardingDone = true,
      hasAssistantSetup = true,
      tabs = visibleAppTabs(hasAssistantSetup = true, showDeveloperTools = false),
      selectedTab = AppTab.MODEL,
      onSelectTab = {},
      onFinishOnboarding = {},
    ) { contentPadding ->
      ModelScreenContent(
        state = previewReadyModelState,
        onUrlChanged = {},
        onStartDownload = {},
        onPauseDownload = {},
        onDeleteModel = {},
        onToggleFastMode = {},
        contentPadding = contentPadding,
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
fun GrammarFixAppLightPreview() {
  AppTheme(darkTheme = false) {
    GrammarFixAppContent(
      onboardingDone = true,
      hasAssistantSetup = true,
      tabs = visibleAppTabs(hasAssistantSetup = true, showDeveloperTools = false),
      selectedTab = AppTab.INSIGHTS,
      onSelectTab = {},
      onFinishOnboarding = {},
    ) { contentPadding ->
      InsightsScreenContent(
        state = InsightsUiState(isLoading = false, insights = previewAppInsights),
        contentPadding = contentPadding,
      )
    }
  }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 640)
@Composable
fun GrammarFixAppWideTabletDarkPreview() {
  AppTheme(darkTheme = true) {
    GrammarFixAppContent(
      onboardingDone = true,
      hasAssistantSetup = true,
      tabs = visibleAppTabs(hasAssistantSetup = true, showDeveloperTools = true),
      selectedTab = AppTab.MODEL,
      onSelectTab = {},
      onFinishOnboarding = {},
    ) { contentPadding ->
      ModelScreenContent(
        state = previewReadyModelState,
        onUrlChanged = {},
        onStartDownload = {},
        onPauseDownload = {},
        onDeleteModel = {},
        onToggleFastMode = {},
        contentPadding = contentPadding,
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
fun GrammarFixAppOnboardingLightPreview() {
  AppTheme(darkTheme = false) {
    GrammarFixAppContent(
      onboardingDone = false,
      hasAssistantSetup = true,
      tabs = visibleAppTabs(hasAssistantSetup = true, showDeveloperTools = false),
      selectedTab = AppTab.MODEL,
      onSelectTab = {},
      onFinishOnboarding = {},
    ) {}
  }
}
