package com.raghavsatyadev.grammarfix.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates the profiles `:androidCMP` ships. Run through `:androidCMP:generateBaselineProfile`
 * (see .github/workflows/baseline-profile.yml); never in a normal build.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

  @get:Rule val rule = BaselineProfileRule()

  /** Cold start only: this is what goes into the startup profile (DEX layout optimisation). */
  @Test
  fun generateStartupProfile() =
    rule.collect(
      packageName = targetPackageName(),
      includeInStartupProfile = true,
      maxIterations = 5,
      stableIterations = 3,
    ) {
      pressHome()
      startActivityAndWait()
      skipOnboarding()
      settle()
    }

  /** Startup plus the three journeys users hit most: Model, Insights and Tones. */
  @Test
  fun generateBaselineProfile() =
    rule.collect(
      packageName = targetPackageName(),
      includeInStartupProfile = false,
      maxIterations = 5,
      stableIterations = 3,
    ) {
      pressHome()
      startActivityAndWait()
      skipOnboarding()
      settle()

      // CUJ 1: Model tab (the landing screen), scroll the model list.
      openTab("Model")
      scrollDownAndUp()

      // CUJ 2: Insights tab.
      openTab("Insights")
      scrollDownAndUp()

      // CUJ 3: Tones tab.
      openTab("Tones")
      scrollDownAndUp()
    }
}
