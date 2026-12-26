package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.NavigationBackHandler
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import io.github.raghavsatyadev.grammarfix.engine.GrammarAssistantViewModel
import io.github.raghavsatyadev.grammarfix.ui.insights.InsightsScreen
import io.github.raghavsatyadev.grammarfix.ui.insights.LocalInsightsHasCounted
import io.github.raghavsatyadev.grammarfix.ui.model.ModelScreen
import io.github.raghavsatyadev.grammarfix.ui.playground.PlaygroundScreen
import io.github.raghavsatyadev.grammarfix.ui.setup.AssistantSetup
import io.github.raghavsatyadev.grammarfix.ui.setup.SetupScreen
import io.github.raghavsatyadev.grammarfix.ui.tone.ToneScreen
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

/** What the tab screens need from [GrammarFixApp]; it provides this around its NavDisplay. */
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

@Composable
private fun TabContent(route: TabRoute) {
  val host = LocalTabHost.current
  // A restored key can name a tab this build does not have; show the start tab instead.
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

/** The tab screens as a Koin `navigation` entry; [GrammarFixApp] shows them. */
@OptIn(KoinExperimentalAPI::class)
val tabNavigationModule = module { navigation<TabRoute> { route -> TabContent(route) } }

/**
 * The tab screens. Choosing a tab cross-fades; Back (button, key or edge swipe) settles the tab
 * underneath up from 94% while the closing one fades out first, so the two never blend. The tab bar
 * follows [backStack], so it already shows the tab underneath once a back completes.
 */
@Composable
internal fun TabNavDisplay(
  backStack: MutableList<NavKey>,
  entries: (NavKey) -> NavEntry<NavKey>,
) {
  val animationsEnabled = rememberSystemAnimationsEnabled()
  val noTransition = EnterTransition.None togetherWith ExitTransition.None
  val onBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
  SharedTransitionLayout {
    val decoratedEntries =
      rememberDecoratedNavEntries(
        backStack = backStack,
        entryDecorators =
          listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
          ),
        entryProvider = entries,
      )
    val sceneState =
      rememberSceneState(
        entries = decoratedEntries,
        sceneStrategies = listOf(SinglePaneSceneStrategy()),
        sharedTransitionScope = this,
        onBack = onBack,
      )
    // One state object for every back (edge swipe, back key, in-app button):
    // swapping it mid-gesture stops the screen following the finger.
    val backEventState = rememberNavigationEventState(sceneState)
    NavigationBackHandler(sceneState, backEventState, onBackCompleted = onBack)
    NavDisplay(
      sceneState = sceneState,
      navigationEventState = backEventState,
      transitionSpec = { if (animationsEnabled) ForwardTransition else noTransition },
      popTransitionSpec = { if (animationsEnabled) PopTransition else noTransition },
      predictivePopTransitionSpec = { if (animationsEnabled) PopTransition else noTransition },
    )
  }
}

// Fixed-duration tweens, not springs: predictive back seeks them by duration.
private const val POP_MILLIS = 300
private const val POP_FADE_IN_DELAY_MILLIS = 90
private const val POP_FADE_OUT_MILLIS = 90
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private val ForwardTransition: ContentTransform
  get() = fadeIn(tween(220)) togetherWith fadeOut(tween(120))

/** Fade-through: the closing tab fades out fast, then the one underneath scales up into place. */
private val PopTransition: ContentTransform
  get() {
    val enter =
      scaleIn(tween(POP_MILLIS, easing = Emphasized), initialScale = 0.94f) +
        fadeIn(tween(POP_MILLIS - POP_FADE_IN_DELAY_MILLIS, delayMillis = POP_FADE_IN_DELAY_MILLIS))
    return enter togetherWith fadeOut(tween(POP_FADE_OUT_MILLIS))
  }
