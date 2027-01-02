package io.github.raghavsatyadev.grammarfix.ui

import kotlinx.serialization.Serializable

/** Type-safe top-level tab routes shared across Android, Desktop JVM, and iOS. */
@Serializable
sealed interface TabRoute {
  val tab: AppTab

  @Serializable
  data object Fix : TabRoute {
    override val tab: AppTab = AppTab.PLAYGROUND
  }

  @Serializable
  data object Tones : TabRoute {
    override val tab: AppTab = AppTab.TONES
  }

  @Serializable
  data object Insights : TabRoute {
    override val tab: AppTab = AppTab.INSIGHTS
  }

  @Serializable
  data object Model : TabRoute {
    override val tab: AppTab = AppTab.MODEL
  }

  @Serializable
  data object Setup : TabRoute {
    override val tab: AppTab = AppTab.SETUP
  }
}

fun AppTab.toRoute(): TabRoute =
  when (this) {
    AppTab.PLAYGROUND -> TabRoute.Fix
    AppTab.TONES -> TabRoute.Tones
    AppTab.INSIGHTS -> TabRoute.Insights
    AppTab.MODEL -> TabRoute.Model
    AppTab.SETUP -> TabRoute.Setup
  }
