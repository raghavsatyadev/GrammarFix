@file:OptIn(
  ExperimentalMaterial3Api::class,
  ExperimentalMaterial3ExpressiveApi::class,
)

package io.github.raghavsatyadev.grammarfix.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.app_name
import grammarfix.composeapp.generated.resources.app_subtitle
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsHost
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.appkit.energy.energyTopBarColors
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
import org.koin.compose.viewmodel.koinViewModel

/**
 * The whole app, shared by Android, Desktop JVM, and iOS.
 *
 * [assistantSetup] is the Android floating assistant's state; without it (iOS / Desktop) the Setup
 * tab is left out. [showDeveloperTools] gates developer-only benchmark and RAM tools inside Fix.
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
    var savedTab by rememberSaveable { mutableStateOf(startTab) }
    val navigator = remember { TabNavigator(savedTab) }
    LaunchedEffect(navigator.currentTab) { savedTab = navigator.currentTab }
    val select: (AppTab) -> Unit = { tab -> if (tab in tabs) navigator.select(tab) }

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
    val isOnboardingVisible = onboardingDone == false || isReplayingOnboarding
    val themeMode by settings.themeMode.collectAsStateWithLifecycle()
    val freeStorageBytes by
      produceState<Long?>(
        initialValue = null,
        key1 = isOnboardingVisible,
        key2 = downloadProgress.status,
      ) {
        if (isOnboardingVisible) {
          value = withContext(Dispatchers.Default) { availableModelStorageBytes() }
        }
      }
    val scope = rememberCoroutineScope()
    val current = if (navigator.currentTab in tabs) navigator.currentTab else startTab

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
      onboardingDone = onboardingDone,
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
        TabNavHost(navigator = navigator, startTab = startTab)
      }
    }
    DiagnosticsHost()
  }
}

/**
 * Stateless application shell for [GrammarFixApp]: renders onboarding before first launch or the
 * adaptive navigation rail / floating tab bar around [bodyContent] without DI or ViewModels.
 *
 * When [isReplayingOnboarding] is true, [TabShell] remains mounted underneath the replay overlay so
 * `SetupScreen` preserves its scroll offset across cancel or completion.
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
        Box(Modifier.fillMaxSize()) {
          Box(
            Modifier.fillMaxSize().semantics {
              if (isReplayingOnboarding) hideFromAccessibility()
            }
          ) {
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
          if (LocalNavigationEventDispatcherOwner.current != null) {
            NavigationBackHandler(
              state = rememberNavigationEventState(NavigationEventInfo.None),
              isBackEnabled = isReplayingOnboarding,
              onBackCompleted = onCancelReplay,
            )
          }
          AnimatedVisibility(
            visible = isReplayingOnboarding,
            enter = fadeIn(enter),
            exit = fadeOut(exit),
          ) {
            Box(
              Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).pointerInput(
                Unit
              ) {}
            ) {
              OnboardingScreen(state = onboardingState, actions = onboardingActions)
            }
          }
        }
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
  val current = if (selectedTab in tabs) selectedTab else tabs.first()
  val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
  val windowWidth =
    with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
  val wide = windowWidth >= WideLayoutMinWidth

  val appHue = LocalAppEnergyHue.current
  val tabHue =
    when (current) {
      AppTab.PLAYGROUND -> appHue
      AppTab.TONES -> EnergyHue.Violet
      AppTab.MODEL -> EnergyHue.Aqua
      AppTab.INSIGHTS -> EnergyHue.Emerald
      AppTab.SETUP -> EnergyHue.Gold
    }

  Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    if (wide) TabRail(tabs = tabs, selected = current, onSelect = onSelectTab)
    EnergyScaffold(
      modifier =
        Modifier.weight(1f).fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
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
              themeMode = themeMode,
              onThemeModeChange = onThemeModeChange,
              onReplayOnboarding = onReplayOnboarding,
            )
          },
          scrollBehavior = scrollBehavior,
          colors = energyTopBarColors(),
        )
      },
      bottomBar = {
        if (!wide) {
          FloatingTabBar(
            tabs = tabs,
            selected = current,
            onSelect = onSelectTab,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
    ) { innerPadding ->
      StageLight(hue = { tabHue }, gain = { 0.36f })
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
