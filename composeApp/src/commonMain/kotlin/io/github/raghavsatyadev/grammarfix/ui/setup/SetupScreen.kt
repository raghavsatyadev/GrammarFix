@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.grammarfix.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.action_check_updates
import grammarfix.composeapp.generated.resources.action_not_now
import grammarfix.composeapp.generated.resources.action_open_model
import grammarfix.composeapp.generated.resources.action_rerun_setup_guide
import grammarfix.composeapp.generated.resources.action_start_assistant
import grammarfix.composeapp.generated.resources.action_stop_assistant
import grammarfix.composeapp.generated.resources.assistant_desc
import grammarfix.composeapp.generated.resources.assistant_running
import grammarfix.composeapp.generated.resources.assistant_stopped
import grammarfix.composeapp.generated.resources.assistant_title
import grammarfix.composeapp.generated.resources.download_status_downloading
import grammarfix.composeapp.generated.resources.download_status_ready
import grammarfix.composeapp.generated.resources.ic_accessibility_filled
import grammarfix.composeapp.generated.resources.ic_auto_awesome_filled
import grammarfix.composeapp.generated.resources.ic_cloud_download_filled
import grammarfix.composeapp.generated.resources.ic_layers_filled
import grammarfix.composeapp.generated.resources.ic_play_arrow_filled
import grammarfix.composeapp.generated.resources.ic_stop_filled
import grammarfix.composeapp.generated.resources.ic_widgets_filled
import grammarfix.composeapp.generated.resources.model_card_desc
import grammarfix.composeapp.generated.resources.model_card_desc_downloading
import grammarfix.composeapp.generated.resources.model_card_title
import grammarfix.composeapp.generated.resources.model_required_body
import grammarfix.composeapp.generated.resources.model_required_title
import grammarfix.composeapp.generated.resources.perm_a11y_desc
import grammarfix.composeapp.generated.resources.perm_a11y_title
import grammarfix.composeapp.generated.resources.perm_overlay_desc
import grammarfix.composeapp.generated.resources.perm_overlay_title
import grammarfix.composeapp.generated.resources.setup_replay_onboarding_desc
import grammarfix.composeapp.generated.resources.setup_replay_onboarding_title
import grammarfix.composeapp.generated.resources.updates_desc
import grammarfix.composeapp.generated.resources.updates_title
import io.github.raghavsatyadev.appkit.components.EcosystemApps
import io.github.raghavsatyadev.appkit.components.RelatedAppsSection
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsSettingsSection
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.grammarfix.data.AppSettingsRepository
import io.github.raghavsatyadev.grammarfix.ui.components.PreviewContentPadding
import io.github.raghavsatyadev.grammarfix.ui.components.ScreenPreviewSurface
import io.github.raghavsatyadev.grammarfix.ui.components.SectionCard
import io.github.raghavsatyadev.grammarfix.ui.components.StatusPill
import io.github.raghavsatyadev.grammarfix.ui.components.StatusTone
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.koinInject

/**
 * The floating assistant's permissions and on/off switch. Only Android has an assistant, so only
 * the Android host supplies this; other platforms leave the Setup tab out.
 */
@Immutable
data class AssistantSetup(
  val hasOverlayPermission: Boolean,
  val isAccessibilityEnabled: Boolean,
  val isAssistantRunning: Boolean,
  val onOpenOverlaySettings: () -> Unit,
  val onOpenAccessibilitySettings: () -> Unit,
  val onStartAssistant: () -> Unit,
  val onStopAssistant: () -> Unit,
  /** Set only by builds that update themselves from GitHub; null hides the update card. */
  val onCheckForUpdates: (() -> Unit)? = null,
)

/**
 * [isModelReady] says whether the offline model is fully downloaded. The assistant corrects text
 * with that model only, so it does not start without it: the user is sent to the Model tab through
 * [onOpenModelTab] instead.
 */
@Composable
fun SetupScreen(
  setup: AssistantSetup,
  isModelReady: Boolean,
  onOpenModelTab: () -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
  onReplayOnboarding: () -> Unit = {},
  settings: AppSettingsRepository = koinInject(),
  isModelDownloading: Boolean = false,
) {
  var showModelRequired by remember { mutableStateOf(false) }
  val themeMode by settings.themeMode.collectAsStateWithLifecycle()
  val scope = rememberCoroutineScope()

  SetupScreenContent(
    setup = setup,
    isModelReady = isModelReady,
    showModelRequired = showModelRequired,
    onStartClick = {
      // Checked on every tap, not only when the screen opened: the model can be deleted
      // in the Model tab between the two.
      if (isModelReady) setup.onStartAssistant() else showModelRequired = true
    },
    onDismissModelRequired = { showModelRequired = false },
    onOpenModelTab = {
      showModelRequired = false
      onOpenModelTab()
    },
    contentPadding = contentPadding,
    modifier = modifier,
    themeMode = themeMode,
    onThemeModeChange = { scope.launch { settings.setThemeMode(it) } },
    onReplayOnboarding = onReplayOnboarding,
    isModelDownloading = isModelDownloading,
  )
}

/** Stateless body of [SetupScreen], decoupled from internal dialog state for Compose previews. */
@Composable
fun SetupScreenContent(
  setup: AssistantSetup,
  isModelReady: Boolean,
  showModelRequired: Boolean,
  onStartClick: () -> Unit,
  onDismissModelRequired: () -> Unit,
  onOpenModelTab: () -> Unit,
  contentPadding: PaddingValues,
  modifier: Modifier = Modifier,
  themeMode: AppThemeMode = AppThemeMode.DARK,
  onThemeModeChange: (AppThemeMode) -> Unit = {},
  onReplayOnboarding: () -> Unit = {},
  isModelDownloading: Boolean = false,
) {
  if (showModelRequired) {
    ModelRequiredDialog(onOpenModelTab = onOpenModelTab, onDismiss = onDismissModelRequired)
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 680.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(contentPadding),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      val steps =
        listOf(
          Prerequisite(
            title = stringResource(Res.string.model_card_title),
            description =
              stringResource(
                if (isModelDownloading) Res.string.model_card_desc_downloading
                else Res.string.model_card_desc
              ),
            icon = vectorResource(Res.drawable.ic_cloud_download_filled),
            done = isModelReady,
            onClick = onOpenModelTab,
            actionLabel = stringResource(Res.string.action_open_model),
            doneLabel = stringResource(Res.string.download_status_ready),
            inProgressLabel =
              if (isModelDownloading) stringResource(Res.string.download_status_downloading)
              else null,
          ),
          Prerequisite(
            title = stringResource(Res.string.perm_overlay_title),
            description = stringResource(Res.string.perm_overlay_desc),
            icon = vectorResource(Res.drawable.ic_layers_filled),
            done = setup.hasOverlayPermission,
            onClick = setup.onOpenOverlaySettings,
          ),
          Prerequisite(
            title = stringResource(Res.string.perm_a11y_title),
            description = stringResource(Res.string.perm_a11y_desc),
            icon = vectorResource(Res.drawable.ic_accessibility_filled),
            done = setup.isAccessibilityEnabled,
            onClick = setup.onOpenAccessibilitySettings,
          ),
        )
      SetupReadinessHero(done = steps.count { it.done }, total = steps.size)
      PrerequisiteChecklist(items = steps)

      SectionCard(
        title = stringResource(Res.string.assistant_title),
        icon = vectorResource(Res.drawable.ic_widgets_filled),
        trailing = {
          StatusPill(
            text =
              stringResource(
                if (setup.isAssistantRunning) Res.string.assistant_running
                else Res.string.assistant_stopped
              ),
            tone = if (setup.isAssistantRunning) StatusTone.POSITIVE else StatusTone.NEUTRAL,
          )
        },
      ) {
        Text(
          text = stringResource(Res.string.assistant_desc),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          if (setup.isAssistantRunning) {
            OutlinedButton(shapes = ButtonDefaults.shapes(), onClick = setup.onStopAssistant) {
              Icon(vectorResource(Res.drawable.ic_stop_filled), contentDescription = null)
              Text(stringResource(Res.string.action_stop_assistant), Modifier.padding(start = 8.dp))
            }
          } else {
            Button(
              shapes = ButtonDefaults.shapes(),
              onClick = onStartClick,
              enabled = setup.hasOverlayPermission && setup.isAccessibilityEnabled,
            ) {
              Icon(vectorResource(Res.drawable.ic_play_arrow_filled), contentDescription = null)
              Text(
                stringResource(Res.string.action_start_assistant),
                Modifier.padding(start = 8.dp),
              )
            }
          }
        }
      }

      setup.onCheckForUpdates?.let { UpdatesCard(onCheck = it) }
      ThemeCard(selected = themeMode, onPick = onThemeModeChange)
      ReplayOnboardingCard(onReplay = onReplayOnboarding)
      DiagnosticsSettingsSection()
      RelatedAppsSection(
        apps =
          listOfNotNull(
            EcosystemApps.JobFinder,
            EcosystemApps.ReleaseDeck.takeIf { setup.onCheckForUpdates != null },
          )
      )
    }
  }
}

@Composable
private fun ReplayOnboardingCard(onReplay: () -> Unit) {
  SectionCard(
    title = stringResource(Res.string.setup_replay_onboarding_title),
    icon = vectorResource(Res.drawable.ic_auto_awesome_filled),
  ) {
    Text(
      text = stringResource(Res.string.setup_replay_onboarding_desc),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
      OutlinedButton(shapes = ButtonDefaults.shapes(), onClick = onReplay) {
        Text(stringResource(Res.string.action_rerun_setup_guide))
      }
    }
  }
}

@Composable
private fun UpdatesCard(onCheck: () -> Unit) {
  SectionCard(
    title = stringResource(Res.string.updates_title),
    icon = vectorResource(Res.drawable.ic_cloud_download_filled),
  ) {
    Text(
      text = stringResource(Res.string.updates_desc),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
      OutlinedButton(shapes = ButtonDefaults.shapes(), onClick = onCheck) {
        Text(stringResource(Res.string.action_check_updates))
      }
    }
  }
}

private fun previewSetup(
  hasOverlayPermission: Boolean,
  isAccessibilityEnabled: Boolean,
  isAssistantRunning: Boolean,
  onCheckForUpdates: (() -> Unit)? = null,
): AssistantSetup =
  AssistantSetup(
    hasOverlayPermission = hasOverlayPermission,
    isAccessibilityEnabled = isAccessibilityEnabled,
    isAssistantRunning = isAssistantRunning,
    onOpenOverlaySettings = {},
    onOpenAccessibilitySettings = {},
    onStartAssistant = {},
    onStopAssistant = {},
    onCheckForUpdates = onCheckForUpdates,
  )

@Composable
private fun SetupPreviewHost(
  setup: AssistantSetup,
  isModelReady: Boolean,
  showModelRequired: Boolean,
  darkTheme: Boolean,
) {
  ScreenPreviewSurface(darkTheme = darkTheme) {
    SetupScreenContent(
      setup = setup,
      isModelReady = isModelReady,
      showModelRequired = showModelRequired,
      onStartClick = {},
      onDismissModelRequired = {},
      onOpenModelTab = {},
      contentPadding = PreviewContentPadding,
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun SetupScreenRunningDarkPreview() {
  SetupPreviewHost(
    setup =
      previewSetup(
        hasOverlayPermission = true,
        isAccessibilityEnabled = true,
        isAssistantRunning = true,
      ),
    isModelReady = true,
    showModelRequired = false,
    darkTheme = true,
  )
}

@Preview(showBackground = true)
@Composable
private fun SetupScreenRunningLightPreview() {
  SetupPreviewHost(
    setup =
      previewSetup(
        hasOverlayPermission = true,
        isAccessibilityEnabled = true,
        isAssistantRunning = true,
        onCheckForUpdates = {},
      ),
    isModelReady = true,
    showModelRequired = false,
    darkTheme = false,
  )
}

@Preview(showBackground = true)
@Composable
private fun SetupScreenMissingPermissionsDarkPreview() {
  SetupPreviewHost(
    setup =
      previewSetup(
        hasOverlayPermission = false,
        isAccessibilityEnabled = false,
        isAssistantRunning = false,
      ),
    isModelReady = false,
    showModelRequired = false,
    darkTheme = true,
  )
}

@Preview(showBackground = true)
@Composable
private fun SetupScreenModelRequiredDialogLightPreview() {
  SetupPreviewHost(
    setup =
      previewSetup(
        hasOverlayPermission = true,
        isAccessibilityEnabled = true,
        isAssistantRunning = false,
      ),
    isModelReady = false,
    showModelRequired = true,
    darkTheme = false,
  )
}

@Composable
private fun ModelRequiredDialog(onOpenModelTab: () -> Unit, onDismiss: () -> Unit) {
  AlertDialog(
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    properties = DialogProperties(usePlatformDefaultWidth = false),
    onDismissRequest = onDismiss,
    icon = {
      Icon(vectorResource(Res.drawable.ic_cloud_download_filled), contentDescription = null)
    },
    title = { Text(stringResource(Res.string.model_required_title)) },
    text = { Text(stringResource(Res.string.model_required_body)) },
    confirmButton = {
      Button(shapes = ButtonDefaults.shapes(), onClick = onOpenModelTab) {
        Text(stringResource(Res.string.action_open_model))
      }
    },
    dismissButton = {
      TextButton(shapes = ButtonDefaults.shapes(), onClick = onDismiss) {
        Text(stringResource(Res.string.action_not_now))
      }
    },
  )
}
