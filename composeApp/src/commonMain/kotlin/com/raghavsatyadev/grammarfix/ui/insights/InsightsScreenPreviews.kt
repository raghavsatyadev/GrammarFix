package com.raghavsatyadev.grammarfix.ui.insights

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.raghavsatyadev.grammarfix.ui.components.PreviewContentPadding
import com.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface

private val previewInsights =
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

private val previewEmptyInsights =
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

@Preview(showBackground = true)
@Composable
fun InsightsScreenDarkPreview() {
  ScreenPreviewSurface(darkTheme = true) {
    InsightsScreenContent(
      state = InsightsUiState(isLoading = false, insights = previewInsights),
      contentPadding = PreviewContentPadding,
    )
  }
}

@Preview(showBackground = true)
@Composable
fun InsightsScreenLightPreview() {
  ScreenPreviewSurface(darkTheme = false) {
    InsightsScreenContent(
      state = InsightsUiState(isLoading = false, insights = previewInsights),
      contentPadding = PreviewContentPadding,
    )
  }
}

@Preview(showBackground = true)
@Composable
fun InsightsScreenEmptyDarkPreview() {
  ScreenPreviewSurface(darkTheme = true) {
    InsightsScreenContent(
      state = InsightsUiState(isLoading = false, insights = previewEmptyInsights),
      contentPadding = PreviewContentPadding,
    )
  }
}

@Preview(showBackground = true)
@Composable
fun InsightsScreenEmptyLightPreview() {
  ScreenPreviewSurface(darkTheme = false) {
    InsightsScreenContent(
      state = InsightsUiState(isLoading = false, insights = previewEmptyInsights),
      contentPadding = PreviewContentPadding,
    )
  }
}
