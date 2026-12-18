@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.onboarding

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.theme_switch_to_dark
import grammarfix.composeapp.generated.resources.theme_switch_to_light
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowLabels
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowScaffold
import io.github.raghavsatyadev.appkit.onboarding.rememberOnboardingFlowState
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveThemeToggleButton
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.engine.DownloadProgress
import io.github.raghavsatyadev.grammarfix.engine.DownloadStatus
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Persisted workflow IDs chosen during adaptive onboarding. */
object OnboardingWorkflow {
  const val ANY_APP = "any_app"
  const val PASTE_POLISH = "paste_polish"
  const val OFFLINE_PRIVATE = "offline_private"
}

/** Pure UI state for [OnboardingScreenContent]. */
@Immutable
data class OnboardingUiState(
  val hasAssistantSetup: Boolean = true,
  val downloadProgress: DownloadProgress = DownloadProgress(),
  val isFastMode: Boolean = true,
  val selectedToneId: String = DefaultTonePresets.POLISH_ID,
  val hasOverlayPermission: Boolean = false,
  val isAccessibilityEnabled: Boolean = false,
  val isAssistantRunning: Boolean = false,
  val themeMode: AppThemeMode = AppThemeMode.DARK,
  val initialWorkflowId: String? = null,
)

/** Callbacks for in-flow onboarding actions and completion. */
@Immutable
data class OnboardingActions(
  val onStartDownload: () -> Unit = {},
  val onPauseDownload: () -> Unit = {},
  val onToggleFastMode: () -> Unit = {},
  val onSelectTone: (String) -> Unit = {},
  val onOpenOverlaySettings: () -> Unit = {},
  val onOpenAccessibilitySettings: () -> Unit = {},
  val onStartAssistant: () -> Unit = {},
  val onThemeModeChange: (AppThemeMode) -> Unit = {},
  val onComplete: (workflowId: String, selectedToneId: String) -> Unit = { _, _ -> },
  val onSkip: () -> Unit = {},
)

/**
 * Adaptive branching onboarding journey for GrammarFix.
 *
 * Step 1 adapts downstream setup: "Any app" opens live Overlay + Accessibility + floating assistant
 * setup; "Paste & polish" opens default tone selection with a live diff preview; "Offline private"
 * highlights local llama.cpp privacy and fast-mode tuning. Local AI model download runs in-flow.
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
  val defaultWorkflow =
    state.initialWorkflowId
      ?: if (state.hasAssistantSetup) OnboardingWorkflow.ANY_APP
      else OnboardingWorkflow.PASTE_POLISH

  val flowState =
    rememberOnboardingFlowState(
      initialAnswers =
        OnboardingAnswers()
          .withOption(STEP_WORKFLOW, defaultWorkflow)
          .withOption(STEP_TONE, state.selectedToneId),
      onComplete = { answers ->
        val workflow = answers.selectedOption(STEP_WORKFLOW) ?: defaultWorkflow
        val tone = answers.selectedOption(STEP_TONE) ?: state.selectedToneId
        actions.onComplete(workflow, tone)
      },
    ) { answers ->
      buildGrammarFixSteps(
        answers = answers,
        state = state,
        actions = actions,
        icons = icons,
      )
    }

  OnboardingFlowScaffold(
    state = flowState,
    modifier = modifier,
    labels = OnboardingFlowLabels(done = "Start writing"),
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
      state = OnboardingUiState(hasAssistantSetup = true, themeMode = AppThemeMode.DARK),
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
      state = OnboardingUiState(hasAssistantSetup = true, themeMode = AppThemeMode.DARK),
      actions = OnboardingActions(),
    )
  }
}
