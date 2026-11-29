package com.raghavsatyadev.grammarfix.ui.onboarding

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.raghavsatyadev.grammarfix.library.support.theme.AppTheme

@Composable
private fun OnboardingPreviewHost(
  hasAssistantSetup: Boolean,
  initialPage: Int,
  darkTheme: Boolean,
) {
  val pageCount = onboardingPageCount(hasAssistantSetup)
  val pagerState = rememberPagerState(initialPage = initialPage) { pageCount }
  AppTheme(darkTheme = darkTheme) {
    OnboardingScreenContent(
      hasAssistantSetup = hasAssistantSetup,
      pagerState = pagerState,
      onNext = {},
      onDone = {},
    )
  }
}

@Preview(showBackground = true)
@Composable
fun OnboardingScreenWelcomeDarkPreview() {
  OnboardingPreviewHost(hasAssistantSetup = true, initialPage = 0, darkTheme = true)
}

@Preview(showBackground = true)
@Composable
fun OnboardingScreenWelcomeLightPreview() {
  OnboardingPreviewHost(hasAssistantSetup = true, initialPage = 0, darkTheme = false)
}

@Preview(showBackground = true)
@Composable
fun OnboardingScreenFinalAndroidDarkPreview() {
  OnboardingPreviewHost(hasAssistantSetup = true, initialPage = 3, darkTheme = true)
}

@Preview(showBackground = true)
@Composable
fun OnboardingScreenFinalSharedLightPreview() {
  OnboardingPreviewHost(hasAssistantSetup = false, initialPage = 2, darkTheme = false)
}
