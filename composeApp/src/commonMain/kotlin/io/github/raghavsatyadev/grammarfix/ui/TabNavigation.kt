package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.raghavsatyadev.grammarfix.engine.GrammarAssistantViewModel
import io.github.raghavsatyadev.grammarfix.ui.insights.InsightsScreen
import io.github.raghavsatyadev.grammarfix.ui.insights.LocalInsightsHasCounted
import io.github.raghavsatyadev.grammarfix.ui.model.ModelScreen
import io.github.raghavsatyadev.grammarfix.ui.playground.PlaygroundScreen
import io.github.raghavsatyadev.grammarfix.ui.setup.AssistantSetup
import io.github.raghavsatyadev.grammarfix.ui.setup.SetupScreen
import io.github.raghavsatyadev.grammarfix.ui.tone.ToneScreen

/** What the tab screens need from [GrammarFixApp]; it provides this around [TabNavHost]. */
@Immutable
class TabHost(
  val viewModel: GrammarAssistantViewModel,
  val contentPadding: PaddingValues,
  val tabs: List<AppTab>,
  val startTab: AppTab,
  val assistantSetup: AssistantSetup?,
  val isModelReady: Boolean,
  val isModelDownloading: Boolean,
  val showDeveloperTools: Boolean,
  val insightsHasCounted: Boolean,
  val onInsightsCounted: () -> Unit,
  val hasPlayedMorph: (String) -> Boolean,
  val onMorphPlayed: (String) -> Unit,
  val onReplayOnboarding: () -> Unit,
  val select: (AppTab) -> Unit,
)

val LocalTabHost = staticCompositionLocalOf<TabHost> { error("No TabHost") }

/**
 * Coordinates top-level tab selection between [GrammarFixApp] (dock / rail / CTAs) and the
 * platform's native `NavHost` controller without exposing platform navigation types in
 * `commonMain`.
 */
@Stable
class TabNavigator(initialTab: AppTab) {
  var currentTab by mutableStateOf(initialTab)
    internal set

  internal var navigateToTab: ((AppTab) -> Unit)? = null

  fun select(tab: AppTab) {
    val handler = navigateToTab
    if (handler != null) {
      handler(tab)
    } else {
      currentTab = tab
    }
  }
}

@Composable
internal fun TabContent(route: TabRoute) {
  val host = LocalTabHost.current
  // A restored route can name a tab this build does not have; show the start tab instead.
  when (if (route.tab in host.tabs) route.tab else host.startTab) {
    AppTab.PLAYGROUND ->
      PlaygroundScreen(
        viewModel = host.viewModel,
        contentPadding = host.contentPadding,
        showDeveloperTools = host.showDeveloperTools,
        onOpenModelTab = { host.select(AppTab.MODEL) },
        hasPlayedMorph = host.hasPlayedMorph,
        onMorphPlayed = host.onMorphPlayed,
      )
    AppTab.MODEL -> ModelScreen(host.viewModel, host.contentPadding)
    AppTab.INSIGHTS ->
      CompositionLocalProvider(LocalInsightsHasCounted provides host.insightsHasCounted) {
        InsightsScreen(host.contentPadding, onCounted = host.onInsightsCounted)
      }
    AppTab.TONES -> ToneScreen(host.contentPadding)
    AppTab.SETUP ->
      host.assistantSetup?.let {
        SetupScreen(
          setup = it,
          isModelReady = host.isModelReady,
          isModelDownloading = host.isModelDownloading,
          onOpenModelTab = { host.select(AppTab.MODEL) },
          onReplayOnboarding = host.onReplayOnboarding,
          contentPadding = host.contentPadding,
        )
      }
  }
}

/**
 * Platform-native `NavHost` rendering the 5 top-level tabs (`androidMain` = pure Google
 * `androidx.navigation:navigation-compose:2.10.2` with `SeekableTransitionState` predictive back;
 * `jvmMain` & `iosMain` = `org.jetbrains.androidx.navigation:navigation-compose:2.10.0`).
 */
@Composable internal expect fun TabNavHost(navigator: TabNavigator, startTab: AppTab)
