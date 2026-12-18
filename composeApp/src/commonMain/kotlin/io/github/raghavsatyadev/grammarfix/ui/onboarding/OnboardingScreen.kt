@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.onboarding

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.onboarding_back
import grammarfix.composeapp.generated.resources.onboarding_done
import grammarfix.composeapp.generated.resources.onboarding_next
import grammarfix.composeapp.generated.resources.onboarding_skip
import grammarfix.composeapp.generated.resources.onboarding_step_of
import grammarfix.composeapp.generated.resources.theme_switch_to_dark
import grammarfix.composeapp.generated.resources.theme_switch_to_light
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowLabels
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowScaffold
import io.github.raghavsatyadev.appkit.onboarding.rememberOnboardingFlowState
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveThemeToggleButton
import io.github.raghavsatyadev.grammarfix.engine.CorrectionResult
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.engine.DownloadProgress
import io.github.raghavsatyadev.grammarfix.engine.DownloadStatus
import io.github.raghavsatyadev.grammarfix.engine.TonePreset
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Pure UI state for [OnboardingScreenContent]. */
@Immutable
data class OnboardingUiState(
  val hasAssistantSetup: Boolean = true,
  val downloadProgress: DownloadProgress = DownloadProgress(),
  val freeStorageBytes: Long? = null,
  val selectedToneId: String = DefaultTonePresets.POLISH_ID,
  val tones: List<TonePreset> = DefaultTonePresets.all,
  val hasOverlayPermission: Boolean = false,
  val isAccessibilityEnabled: Boolean = false,
  val isAssistantRunning: Boolean = false,
  val isTryingCorrection: Boolean = false,
  val tryCorrectionResult: CorrectionResult? = null,
  val themeMode: AppThemeMode = AppThemeMode.DARK,
) {
  /** Everything the floating assistant needs is in place, so the last step can start it. */
  val canStartAssistant: Boolean
    get() =
      hasAssistantSetup &&
        !isAssistantRunning &&
        hasOverlayPermission &&
        isAccessibilityEnabled &&
        downloadProgress.status == DownloadStatus.COMPLETED
}

/** Callbacks for in-flow onboarding actions and completion. */
@Immutable
data class OnboardingActions(
  val onStartDownload: () -> Unit = {},
  val onPauseDownload: () -> Unit = {},
  val onSelectTone: (String) -> Unit = {},
  val onCheckTryText: (String) -> Unit = {},
  val onOpenOverlaySettings: () -> Unit = {},
  val onOpenAccessibilitySettings: () -> Unit = {},
  val onStartAssistant: () -> Unit = {},
  val onThemeModeChange: (AppThemeMode) -> Unit = {},
  val onComplete: (selectedToneId: String) -> Unit = {},
  val onSkip: () -> Unit = {},
)

/**
 * Setup guide for GrammarFix: what the app does, the offline model, floating assistant permissions
 * (on Android), a live or sample try-it step with default tone, and how to open the assistant.
 */
@Composable
fun OnboardingScreen(
  state: OnboardingUiState,
  actions: OnboardingActions,
  modifier: Modifier = Modifier,
) {
  OnboardingScreenContent(state = state, actions = actions, modifier = modifier)
}

/** Stateless adaptive onboarding content, free of ViewModels and DI for previews. */
@Composable
fun OnboardingScreenContent(
  state: OnboardingUiState,
  actions: OnboardingActions,
  modifier: Modifier = Modifier,
) {
  val icons = rememberOnboardingIcons()
  val doneLabel = stringResource(Res.string.onboarding_done)
  val strings = rememberOnboardingStrings(doneLabel)
  val stepOfFormat = stringResource(Res.string.onboarding_step_of, "%1\$d", "%2\$d")
  val labels =
    OnboardingFlowLabels(
      back = stringResource(Res.string.onboarding_back),
      next = stringResource(Res.string.onboarding_next),
      skip = stringResource(Res.string.onboarding_skip),
      done = doneLabel,
      stepOf = { current, count ->
        stepOfFormat.replace("%1\$d", current.toString()).replace("%2\$d", count.toString())
      },
    )

  val flowState =
    rememberOnboardingFlowState(
      initialAnswers = OnboardingAnswers().withOption(STEP_TONE, state.selectedToneId),
      onComplete = { answers ->
        if (state.canStartAssistant) actions.onStartAssistant()
        actions.onComplete(answers.selectedOption(STEP_TONE) ?: state.selectedToneId)
      },
    ) { answers ->
      buildGrammarFixSteps(
        answers = answers,
        state = state,
        actions = actions,
        icons = icons,
        strings = strings,
      )
    }

  OnboardingFlowScaffold(
    state = flowState,
    modifier = modifier,
    labels = labels,
    onSkip = actions.onSkip,
    topBarTrailing = {
      ExpressiveThemeToggleButton(
        mode = state.themeMode,
        onModeChange = actions.onThemeModeChange,
        toLightLabel = stringResource(Res.string.theme_switch_to_light),
        toDarkLabel = stringResource(Res.string.theme_switch_to_dark),
      )
    },
  )
}

@Preview(name = "Onboarding phone dark", showBackground = true, widthDp = 412, heightDp = 840)
@Composable
private fun OnboardingScreenPhoneDarkPreview() {
  AppTheme(darkTheme = true) {
    OnboardingScreenContent(
      state =
        OnboardingUiState(
          hasAssistantSetup = true,
          freeStorageBytes = 8L * 1024L * 1024L * 1024L,
          themeMode = AppThemeMode.DARK,
        ),
      actions = OnboardingActions(),
    )
  }
}

@Preview(name = "Onboarding phone light", showBackground = true, widthDp = 412, heightDp = 840)
@Composable
private fun OnboardingScreenPhoneLightPreview() {
  AppTheme(darkTheme = false) {
    OnboardingScreenContent(
      state =
        OnboardingUiState(
          hasAssistantSetup = false,
          themeMode = AppThemeMode.LIGHT,
          downloadProgress = DownloadProgress(status = DownloadStatus.COMPLETED),
        ),
      actions = OnboardingActions(),
    )
  }
}

@Preview(name = "Onboarding wide dark", showBackground = true, widthDp = 900, heightDp = 640)
@Composable
private fun OnboardingScreenWideDarkPreview() {
  AppTheme(darkTheme = true) {
    OnboardingScreenContent(
      state =
        OnboardingUiState(
          hasAssistantSetup = true,
          freeStorageBytes = 8L * 1024L * 1024L * 1024L,
          themeMode = AppThemeMode.DARK,
        ),
      actions = OnboardingActions(),
    )
  }
}
