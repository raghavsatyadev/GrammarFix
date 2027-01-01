package io.github.raghavsatyadev.grammarfix

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import io.github.raghavsatyadev.grammarfix.ui.insights.Insights
import io.github.raghavsatyadev.grammarfix.ui.insights.InsightsScreen
import io.github.raghavsatyadev.grammarfix.ui.insights.InsightsUiState
import io.github.raghavsatyadev.grammarfix.ui.insights.Metric

/**
 * A month of invented but fixed figures for the Insights tab.
 *
 * Fixed, because goldens drawn from real rows would flap every time the device was used: the chart
 * would be a different shape on every run and the diff would say nothing about the code.
 */
private val sampleInsights =
  Insights(
    wordsPolished = Metric(value = 1284, previous = 990),
    fixesApplied = Metric(value = 96, previous = 120),
    cleanPercent = 92,
    previousCleanPercent = 88,
    // Varied enough to show the chart's shape, and the same on every run.
    wordsPerDay = List(30) { (it * 37 % 13) * 14 },
    fixesPerDay = List(30) { (it * 17 % 7) * 3 },
    replaced = 61,
    inserted = 22,
    deleted = 13,
    corrections = 42,
  )

/** The Insights tab with a month behind it (#20). */
@PreviewTest
@Preview(showBackground = true)
@Composable
fun InsightsScreen_ScreenshotTest() {
  AppTheme {
    InsightsScreen(
      state = InsightsUiState(isLoading = false, insights = sampleInsights),
      contentPadding = PaddingValues(16.dp),
    )
  }
}

/**
 * A fresh install opens this tab with nothing in the database, and "no data yet" has to look
 * deliberate rather than broken.
 */
@PreviewTest
@Preview(showBackground = true)
@Composable
fun InsightsScreen_Empty_ScreenshotTest() {
  AppTheme {
    InsightsScreen(
      state =
        InsightsUiState(
          isLoading = false,
          insights =
            sampleInsights.copy(
              corrections = 0,
              wordsPolished = Metric(0, 0),
              fixesApplied = Metric(0, 0),
              cleanPercent = null,
              previousCleanPercent = null,
              wordsPerDay = List(30) { 0 },
              fixesPerDay = List(30) { 0 },
              replaced = 0,
              inserted = 0,
              deleted = 0,
            ),
        ),
      contentPadding = PaddingValues(16.dp),
    )
  }
}
