@file:OptIn(
  ExperimentalMaterial3Api::class,
  ExperimentalMaterial3ExpressiveApi::class,
  KoinExperimentalAPI::class,
)

package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.app_name
import grammarfix.composeapp.generated.resources.app_subtitle
import grammarfix.composeapp.generated.resources.ic_edit_note
import grammarfix.composeapp.generated.resources.ic_edit_note_filled
import grammarfix.composeapp.generated.resources.ic_insights
import grammarfix.composeapp.generated.resources.ic_insights_filled
import grammarfix.composeapp.generated.resources.ic_memory
import grammarfix.composeapp.generated.resources.ic_memory_filled
import grammarfix.composeapp.generated.resources.ic_palette
import grammarfix.composeapp.generated.resources.ic_palette_filled
import grammarfix.composeapp.generated.resources.ic_tune
import grammarfix.composeapp.generated.resources.ic_tune_filled
import grammarfix.composeapp.generated.resources.tab_insights
import grammarfix.composeapp.generated.resources.tab_model
import grammarfix.composeapp.generated.resources.tab_playground
import grammarfix.composeapp.generated.resources.tab_setup
import grammarfix.composeapp.generated.resources.tab_tones
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsHost
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.grammarfix.data.AppSettingsRepository
import io.github.raghavsatyadev.grammarfix.engine.DownloadStatus
import io.github.raghavsatyadev.grammarfix.engine.GrammarAssistantViewModel
import io.github.raghavsatyadev.grammarfix.engine.availableModelStorageBytes
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppThemeWithReveal
import io.github.raghavsatyadev.grammarfix.ui.components.previewInsights
import io.github.raghavsatyadev.grammarfix.ui.components.previewReadyModelState
import io.github.raghavsatyadev.grammarfix.ui.insights.InsightsScreenContent
import io.github.raghavsatyadev.grammarfix.ui.insights.InsightsUiState
import io.github.raghavsatyadev.grammarfix.ui.model.ModelScreenContent
import io.github.raghavsatyadev.grammarfix.ui.onboarding.OnboardingActions
import io.github.raghavsatyadev.grammarfix.ui.onboarding.OnboardingScreen
import io.github.raghavsatyadev.grammarfix.ui.onboarding.OnboardingUiState
import io.github.raghavsatyadev.grammarfix.ui.setup.AssistantSetup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.navigation3.koinEntryProvider
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI

enum class AppTab(
  val title: StringResource,
  val selectedIcon: DrawableResource,
  val icon: DrawableResource,
) {
  PLAYGROUND(
    Res.string.tab_playground,
    Res.drawable.ic_edit_note_filled,
    Res.drawable.ic_edit_note,
  ),
  TONES(Res.string.tab_tones, Res.drawable.ic_palette_filled, Res.drawable.ic_palette),
  INSIGHTS(Res.string.tab_insights, Res.drawable.ic_insights_filled, Res.drawable.ic_insights),
  MODEL(Res.string.tab_model, Res.drawable.ic_memory_filled, Res.drawable.ic_memory),
  SETUP(Res.string.tab_setup, Res.drawable.ic_tune_filled, Res.drawable.ic_tune),
}

/**
 * The tabs a build should show.
 *
 * The hero Fix tab ([AppTab.PLAYGROUND]) is always first in every build; [showDeveloperTools] gates
 * developer-only benchmark and RAM tools inside it rather than hiding the editor.
 * [hasAssistantSetup] adds the Android-only floating assistant Setup tab.
 */
fun visibleAppTabs(hasAssistantSetup: Boolean, showDeveloperTools: Boolean = false): List<AppTab> =
  AppTab.entries.filter { it != AppTab.SETUP || hasAssistantSetup }

/** The tab the app opens on: always the focused Hero Fix tab. */
fun defaultAppTab(showDeveloperTools: Boolean = false): AppTab = AppTab.PLAYGROUND

/**
 * The whole app, shared by Android and iOS.
 *
 * [assistantSetup] is the Android floating assistant's state; without it (iOS) the Setup tab is
 * left out. [showDeveloperTools] gates the Playground, a developer tool: the Android host passes
 * `BuildConfig.DEBUG`, so a release build never shows it.
 */
@Composable
fun GrammarFixApp(
  assistantSetup: AssistantSetup? = null,
  showDeveloperTools: Boolean = false,
  modifier: Modifier = Modifier,
  viewModel: GrammarAssistantViewModel = koinViewModel(),
  settings: AppSettingsRepository = koinInject(),
) {
  AppThemeWithReveal(settings) {
    val tabs = visibleAppTabs(assistantSetup != null, showDeveloperTools)
    val startTab = defaultAppTab(showDeveloperTools)
    val backStack = rememberNavBackStack(TabNavConfig, TabRoute(startTab))
    // The start tab sits at the bottom; any other tab goes on top of it, so Back returns to it.
    val select: (AppTab) -> Unit = { tab ->
      val target = TabRoute(tab)
      if (backStack.last() != target) {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        if (backStack.first() != target) backStack.add(target)
      }
    }
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val tonePresets by viewModel.tonePresets.collectAsStateWithLifecycle()
    val selectedTone by viewModel.selectedTone.collectAsStateWithLifecycle()
    val isTryingCorrection by viewModel.isOnboardingTrying.collectAsStateWithLifecycle()
    val tryCorrectionResult by viewModel.onboardingTryResult.collectAsStateWithLifecycle()
    val isModelReady = downloadProgress.status == DownloadStatus.COMPLETED
    val onboardingDone by settings.onboardingDone.collectAsStateWithLifecycle()
    val themeMode by settings.themeMode.collectAsStateWithLifecycle()
    val freeStorageBytes by
      produceState<Long?>(
        initialValue = null,
        key1 = onboardingDone,
        key2 = downloadProgress.status,
      ) {
        if (onboardingDone == false) {
          value = withContext(Dispatchers.Default) { availableModelStorageBytes() }
        }
      }
    val scope = rememberCoroutineScope()
    val entries = koinEntryProvider<NavKey>()

    val selected = (backStack.last() as TabRoute).tab
    val current = if (selected in tabs) selected else startTab

    val onboardingState =
      OnboardingUiState(
        hasAssistantSetup = assistantSetup != null,
        downloadProgress = downloadProgress,
        freeStorageBytes = freeStorageBytes,
        selectedToneId = selectedTone.id,
        tones = tonePresets,
        hasOverlayPermission = assistantSetup?.hasOverlayPermission == true,
        isAccessibilityEnabled = assistantSetup?.isAccessibilityEnabled == true,
        isAssistantRunning = assistantSetup?.isAssistantRunning == true,
        isTryingCorrection = isTryingCorrection,
        tryCorrectionResult = tryCorrectionResult,
        themeMode = themeMode,
      )
    val onboardingActions =
      OnboardingActions(
        onStartDownload = viewModel::startModelDownload,
        onPauseDownload = viewModel::pauseModelDownload,
        onSelectTone = viewModel::selectTone,
        onCheckTryText = viewModel::checkOnboardingTryText,
        onOpenOverlaySettings = { assistantSetup?.onOpenOverlaySettings?.invoke() },
        onOpenAccessibilitySettings = { assistantSetup?.onOpenAccessibilitySettings?.invoke() },
        onStartAssistant = { assistantSetup?.onStartAssistant?.invoke() },
        onThemeModeChange = { scope.launch { settings.setThemeMode(it) } },
        onComplete = { toneId ->
          viewModel.selectTone(toneId)
          viewModel.clearOnboardingTry()
          select(AppTab.PLAYGROUND)
          scope.launch { settings.setOnboardingDone(true) }
        },
        onSkip = {
          viewModel.clearOnboardingTry()
          select(AppTab.PLAYGROUND)
          scope.launch { settings.setOnboardingDone(true) }
        },
      )

    val replayOnboarding: () -> Unit = { scope.launch { settings.resetOnboarding() } }

    GrammarFixAppContent(
      onboardingDone = onboardingDone,
      hasAssistantSetup = assistantSetup != null,
      tabs = tabs,
      selectedTab = current,
      onSelectTab = select,
      onFinishOnboarding = onboardingActions.onSkip,
      modifier = modifier,
      themeMode = themeMode,
      onThemeModeChange = { scope.launch { settings.setThemeMode(it) } },
      onReplayOnboarding = replayOnboarding,
      onboardingState = onboardingState,
      onboardingActions = onboardingActions,
    ) { contentPadding ->
      val host =
        TabHost(
          viewModel = viewModel,
          contentPadding = contentPadding,
          tabs = tabs,
          startTab = startTab,
          assistantSetup = assistantSetup,
          isModelReady = isModelReady,
          showDeveloperTools = showDeveloperTools,
          onReplayOnboarding = replayOnboarding,
          select = select,
        )
      CompositionLocalProvider(LocalTabHost provides host) {
        TabNavDisplay(backStack = backStack, entries = entries)
      }
    }
    DiagnosticsHost()
  }
}

/**
 * Stateless application shell for [GrammarFixApp]: renders onboarding before first launch or the
 * adaptive navigation rail / floating tab bar around [bodyContent] without DI or ViewModels.
 */
@Composable
fun GrammarFixAppContent(
  onboardingDone: Boolean?,
  hasAssistantSetup: Boolean,
  tabs: List<AppTab>,
  selectedTab: AppTab,
  onSelectTab: (AppTab) -> Unit,
  onFinishOnboarding: () -> Unit,
  modifier: Modifier = Modifier,
  themeMode: AppThemeMode = AppThemeMode.DARK,
  onThemeModeChange: (AppThemeMode) -> Unit = {},
  onReplayOnboarding: () -> Unit = {},
  onboardingState: OnboardingUiState =
    OnboardingUiState(hasAssistantSetup = hasAssistantSetup, themeMode = themeMode),
  onboardingActions: OnboardingActions =
    OnboardingActions(
      onThemeModeChange = onThemeModeChange,
      onComplete = { onFinishOnboarding() },
      onSkip = onFinishOnboarding,
    ),
  bodyContent: @Composable (PaddingValues) -> Unit,
) {
  val enter = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
  val exit = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
  // Splash, first-run onboarding and the app itself fade into each other.
  AnimatedContent(
    targetState = onboardingDone,
    modifier = modifier,
    transitionSpec = { fadeIn(enter) togetherWith fadeOut(exit) },
    label = "onboarding",
  ) { done ->
    when (done) {
      null -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
      false -> OnboardingScreen(state = onboardingState, actions = onboardingActions)
      true ->
        TabShell(
          tabs = tabs,
          selectedTab = selectedTab,
          onSelectTab = onSelectTab,
          themeMode = themeMode,
          onThemeModeChange = onThemeModeChange,
          onReplayOnboarding = onReplayOnboarding,
          bodyContent = bodyContent,
        )
    }
  }
}

/** The app after onboarding: top bar, side rail or floating tab bar, and the tab body. */
@Composable
private fun TabShell(
  tabs: List<AppTab>,
  selectedTab: AppTab,
  onSelectTab: (AppTab) -> Unit,
  themeMode: AppThemeMode,
  onThemeModeChange: (AppThemeMode) -> Unit,
  onReplayOnboarding: () -> Unit,
  bodyContent: @Composable (PaddingValues) -> Unit,
) {
  // A restored selection can name a tab this build does not have; fall back rather than render
  // an empty body with nothing highlighted in the bar.
  val current = if (selectedTab in tabs) selectedTab else tabs.first()
  val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
  // Wide windows (tablets, unfolded foldables, desktop) get a side rail; phones the floating bar.
  val windowWidth =
    with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
  val wide = windowWidth >= WideLayoutMinWidth

  Row(Modifier.fillMaxSize()) {
    if (wide) TabRail(tabs = tabs, selected = current, onSelect = onSelectTab)
    Scaffold(
      modifier =
        Modifier.weight(1f).fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
      containerColor = MaterialTheme.colorScheme.surface,
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = stringResource(Res.string.app_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          actions = {
            AppTopBarActions(
              hasSetupTab = AppTab.SETUP in tabs,
              isSetupSelected = current == AppTab.SETUP,
              themeMode = themeMode,
              onThemeModeChange = onThemeModeChange,
              onOpenSetup = { onSelectTab(AppTab.SETUP) },
              onReplayOnboarding = onReplayOnboarding,
            )
          },
          scrollBehavior = scrollBehavior,
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
              scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )
      },
      bottomBar = {
        if (!wide) {
          Box(
            Modifier.fillMaxWidth()
              .windowInsetsPadding(WindowInsets.navigationBars)
              .padding(bottom = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            FloatingTabBar(tabs = tabs, selected = current, onSelect = onSelectTab)
          }
        }
      },
    ) { innerPadding ->
      val layoutDirection = LocalLayoutDirection.current
      val contentPadding =
        PaddingValues(
          start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
          end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
          top = innerPadding.calculateTopPadding() + 8.dp,
          bottom = innerPadding.calculateBottomPadding() + 16.dp,
        )
      bodyContent(contentPadding)
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun GrammarFixAppDarkPreview() {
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
private fun GrammarFixAppLightPreview() {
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
        state = InsightsUiState(isLoading = false, insights = previewInsights),
        contentPadding = contentPadding,
      )
    }
  }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 640)
@Composable
private fun GrammarFixAppWideTabletDarkPreview() {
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
private fun GrammarFixAppOnboardingLightPreview() {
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
