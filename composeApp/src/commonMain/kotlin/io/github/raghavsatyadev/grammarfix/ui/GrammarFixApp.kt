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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.app_name
import grammarfix.composeapp.generated.resources.app_subtitle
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
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.navigation3.koinEntryProvider
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.annotation.KoinExperimentalAPI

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
  onStartModelDownload: ((String) -> Unit)? = null,
  onPauseModelDownload: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  viewModel: GrammarAssistantViewModel = koinViewModel(),
  settings: AppSettingsRepository = koinInject(),
) {
  DisposableEffect(onStartModelDownload, onPauseModelDownload) {
    viewModel.setDownloadController(onStartModelDownload, onPauseModelDownload)
    onDispose { viewModel.setDownloadController(null, null) }
  }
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
    var isReplayingOnboarding by rememberSaveable { mutableStateOf(false) }
    var insightsHasCounted by rememberSaveable { mutableStateOf(false) }
    val playedMorphKeys =
      rememberSaveable(saver = listSaver({ it.toList() }, { it.toMutableSet() })) {
        mutableSetOf<String>()
      }
    val showOnboarding =
      when {
        onboardingDone == null -> null
        onboardingDone == false || isReplayingOnboarding -> false
        else -> true
      }
    val themeMode by settings.themeMode.collectAsStateWithLifecycle()
    val freeStorageBytes by
      produceState<Long?>(
        initialValue = null,
        key1 = showOnboarding,
        key2 = downloadProgress.status,
      ) {
        if (showOnboarding == false) {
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
          val wasReplay = isReplayingOnboarding
          isReplayingOnboarding = false
          if (!wasReplay) select(AppTab.PLAYGROUND)
          scope.launch { settings.setOnboardingDone(true) }
        },
        onSkip = {
          viewModel.clearOnboardingTry()
          val wasReplay = isReplayingOnboarding
          isReplayingOnboarding = false
          if (!wasReplay) select(AppTab.PLAYGROUND)
          scope.launch { settings.setOnboardingDone(true) }
        },
      )

    val replayOnboarding: () -> Unit = { isReplayingOnboarding = true }
    val cancelReplay: () -> Unit = {
      viewModel.clearOnboardingTry()
      isReplayingOnboarding = false
      scope.launch { settings.setOnboardingDone(true) }
    }

    GrammarFixAppContent(
      onboardingDone = showOnboarding,
      isReplayingOnboarding = isReplayingOnboarding,
      onCancelReplay = cancelReplay,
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
          isModelDownloading = downloadProgress.status == DownloadStatus.DOWNLOADING,
          showDeveloperTools = showDeveloperTools,
          insightsHasCounted = insightsHasCounted,
          onInsightsCounted = { insightsHasCounted = true },
          hasPlayedMorph = { it.hashCode().toString() in playedMorphKeys },
          onMorphPlayed = { playedMorphKeys += it.hashCode().toString() },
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
  isReplayingOnboarding: Boolean = false,
  onCancelReplay: () -> Unit = onFinishOnboarding,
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
      false -> {
        if (isReplayingOnboarding && LocalNavigationEventDispatcherOwner.current != null) {
          NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            isBackEnabled = true,
            onBackCompleted = onCancelReplay,
          )
        }
        OnboardingScreen(state = onboardingState, actions = onboardingActions)
      }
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
          val surface = MaterialTheme.colorScheme.surface
          Box(
            Modifier.fillMaxWidth()
              .background(
                Brush.verticalGradient(
                  0f to Color.Transparent,
                  0.35f to surface.copy(alpha = 0.85f),
                  0.65f to surface,
                  1f to surface,
                )
              )
              .windowInsetsPadding(WindowInsets.navigationBars)
              .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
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
          bottom = innerPadding.calculateBottomPadding() + if (wide) 16.dp else 8.dp,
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
