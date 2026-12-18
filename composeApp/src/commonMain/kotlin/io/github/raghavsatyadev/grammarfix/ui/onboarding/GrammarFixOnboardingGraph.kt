package io.github.raghavsatyadev.grammarfix.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.ic_accessibility_filled
import grammarfix.composeapp.generated.resources.ic_auto_fix_high_filled
import grammarfix.composeapp.generated.resources.ic_bolt_filled
import grammarfix.composeapp.generated.resources.ic_business_center_filled
import grammarfix.composeapp.generated.resources.ic_cloud_download_filled
import grammarfix.composeapp.generated.resources.ic_edit_note_filled
import grammarfix.composeapp.generated.resources.ic_layers_filled
import grammarfix.composeapp.generated.resources.ic_lock_filled
import grammarfix.composeapp.generated.resources.ic_sentiment_satisfied_filled
import grammarfix.composeapp.generated.resources.ic_short_text_filled
import grammarfix.composeapp.generated.resources.ic_spellcheck_filled
import grammarfix.composeapp.generated.resources.ic_widgets_filled
import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.appkit.onboarding.OnboardingMedia
import io.github.raghavsatyadev.appkit.onboarding.OnboardingOption
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupItem
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSummaryHighlight
import io.github.raghavsatyadev.appkit.onboarding.OnboardingVideoSource
import io.github.raghavsatyadev.appkit.onboarding.SparkFocusGraphic
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.engine.DownloadProgress
import io.github.raghavsatyadev.grammarfix.engine.DownloadStatus
import io.github.raghavsatyadev.grammarfix.engine.QWEN3_MODEL_BYTES
import io.github.raghavsatyadev.grammarfix.ui.components.oneDecimal
import org.jetbrains.compose.resources.vectorResource

internal const val STEP_WORKFLOW = "workflow"
internal const val STEP_MODEL = "model_setup"
internal const val STEP_ASSISTANT = "assistant_permissions"
internal const val STEP_TONE = "default_tone"
internal const val STEP_OFFLINE_DEMO = "offline_walkthrough"
internal const val STEP_READY = "ready"
private const val BYTES_PER_MB = 1024L * 1024L

internal data class GrammarFixOnboardingIcons(
  val widgets: ImageVector,
  val editNote: ImageVector,
  val lock: ImageVector,
  val download: ImageVector,
  val bolt: ImageVector,
  val layers: ImageVector,
  val accessibility: ImageVector,
  val polish: ImageVector,
  val formal: ImageVector,
  val friendly: ImageVector,
  val shorten: ImageVector,
  val spellcheck: ImageVector,
)

@Composable
internal fun rememberOnboardingIcons(): GrammarFixOnboardingIcons =
  GrammarFixOnboardingIcons(
    widgets = vectorResource(Res.drawable.ic_widgets_filled),
    editNote = vectorResource(Res.drawable.ic_edit_note_filled),
    lock = vectorResource(Res.drawable.ic_lock_filled),
    download = vectorResource(Res.drawable.ic_cloud_download_filled),
    bolt = vectorResource(Res.drawable.ic_bolt_filled),
    layers = vectorResource(Res.drawable.ic_layers_filled),
    accessibility = vectorResource(Res.drawable.ic_accessibility_filled),
    polish = vectorResource(Res.drawable.ic_auto_fix_high_filled),
    formal = vectorResource(Res.drawable.ic_business_center_filled),
    friendly = vectorResource(Res.drawable.ic_sentiment_satisfied_filled),
    shorten = vectorResource(Res.drawable.ic_short_text_filled),
    spellcheck = vectorResource(Res.drawable.ic_spellcheck_filled),
  )

internal fun buildGrammarFixSteps(
  answers: OnboardingAnswers,
  state: OnboardingUiState,
  actions: OnboardingActions,
  icons: GrammarFixOnboardingIcons,
): List<OnboardingStep> {
  val workflow =
    answers.selectedOption(STEP_WORKFLOW)
      ?: if (state.hasAssistantSetup) OnboardingWorkflow.ANY_APP
      else OnboardingWorkflow.PASTE_POLISH
  val chosenToneId = answers.selectedOption(STEP_TONE) ?: state.selectedToneId

  return buildList {
    add(workflowChoiceStep(state.hasAssistantSetup, icons))
    add(modelSetupStep(state, actions, icons))
    add(
      when {
        workflow == OnboardingWorkflow.ANY_APP && state.hasAssistantSetup ->
          assistantSetupStep(state, actions, icons)
        workflow == OnboardingWorkflow.OFFLINE_PRIVATE ->
          offlineWalkthroughStep(state.selectedToneId, actions)
        else -> toneChoiceStep(chosenToneId, actions, icons)
      }
    )
    add(readyStep(workflow, chosenToneId, state, icons))
  }
}

private fun workflowChoiceStep(
  hasAssistantSetup: Boolean,
  icons: GrammarFixOnboardingIcons,
): OnboardingStep.ChoiceStep =
  OnboardingStep.ChoiceStep(
    id = STEP_WORKFLOW,
    eyebrow = "Welcome to GrammarFix",
    title = "How do you want to fix text?",
    subtitle = "Pick your main workflow. We'll set up only what you need right here.",
    media = OnboardingMedia.Graphic { BeforeAfterDiffGraphic(it) },
    options =
      buildList {
        if (hasAssistantSetup) {
          add(
            OnboardingOption(
              id = OnboardingWorkflow.ANY_APP,
              title = "Fix text in any app",
              subtitle = "Floating bubble checks grammar & tone in WhatsApp, Gmail, and Chrome.",
              icon = icons.widgets,
              badge = "Recommended",
            )
          )
        }
        add(
          OnboardingOption(
            id = OnboardingWorkflow.PASTE_POLISH,
            title = "Paste & polish inside GrammarFix",
            subtitle = "Clean editor with instant diffs, tone pills, and 1-tap copy.",
            icon = icons.editNote,
            badge = if (!hasAssistantSetup) "Recommended" else null,
          )
        )
        add(
          OnboardingOption(
            id = OnboardingWorkflow.OFFLINE_PRIVATE,
            title = "100% offline local AI",
            subtitle = "Zero servers, zero accounts. Every fix runs on-device via llama.cpp.",
            icon = icons.lock,
            badge = "Private",
          )
        )
      },
  )

private fun modelSetupStep(
  state: OnboardingUiState,
  actions: OnboardingActions,
  icons: GrammarFixOnboardingIcons,
): OnboardingStep.SetupStep =
  OnboardingStep.SetupStep(
    id = STEP_MODEL,
    eyebrow = "Local AI engine",
    title = "Get the offline model ready",
    subtitle = "Qwen3 1.7B (~1.2 GB) downloads once over Wi-Fi and powers every rewrite offline.",
    media = OnboardingMedia.Graphic { OfflineModelVaultGraphic(it) },
    allowSkipOptional = true,
    items =
      listOf(modelDownloadSetupItem(state.downloadProgress, actions, icons)) +
        reasoningModeItems(state.isFastMode, actions.onToggleFastMode, icons),
  )

/**
 * One row per mode: AppKit hides the button of a Completed item, so the active mode reads "Done"
 * and the other one carries the switch.
 */
private fun reasoningModeItems(
  isFastMode: Boolean,
  onToggle: () -> Unit,
  icons: GrammarFixOnboardingIcons,
): List<OnboardingSetupItem> =
  listOf(
    OnboardingSetupItem(
      id = "fast_mode",
      title = "Fast mode (2–5 s replies)",
      subtitle =
        if (isFastMode) "Enabled — skips reasoning for snappy grammar fixes."
        else "Off — answers without the reasoning step.",
      actionLabel = "Enable Fast",
      status = if (isFastMode) OnboardingSetupStatus.Completed else OnboardingSetupStatus.Skipped,
      required = false,
      icon = icons.bolt,
      onAction = onToggle,
    ),
    OnboardingSetupItem(
      id = "deep_mode",
      title = "Deep reasoning",
      subtitle =
        if (isFastMode) "Slower, steadier on complex rewrites."
        else "Reasoning mode — slower, steadier on complex rewrites.",
      actionLabel = "Switch to Deep",
      status = if (isFastMode) OnboardingSetupStatus.Skipped else OnboardingSetupStatus.Completed,
      required = false,
      icon = icons.spellcheck,
      onAction = onToggle,
    ),
  )

private fun assistantSetupStep(
  state: OnboardingUiState,
  actions: OnboardingActions,
  icons: GrammarFixOnboardingIcons,
): OnboardingStep.SetupStep =
  OnboardingStep.SetupStep(
    id = STEP_ASSISTANT,
    eyebrow = "System integration",
    title = "Enable the floating assistant",
    subtitle = "Highlight or type in any app, tap the GrammarFix bubble, and apply fixes in place.",
    media =
      OnboardingMedia.Video(
        source =
          OnboardingVideoSource(
            uri = "",
            title = "Fix text in any app",
            subtitle = "Tap the floating bubble to review diffs or switch tone",
            durationLabel = "0:12",
          ),
        caption = "Works in WhatsApp, Gmail, Chrome & more",
        fallbackGraphic = { FloatingAssistantWalkthroughGraphic(it) },
      ),
    allowSkipOptional = true,
    items =
      listOf(
        OnboardingSetupItem(
          id = "overlay_perm",
          title = "Display over other apps",
          subtitle = "Lets the suggestion bubble float beside your text field.",
          actionLabel = if (state.hasOverlayPermission) "Granted" else "Allow",
          status =
            if (state.hasOverlayPermission) OnboardingSetupStatus.Completed
            else OnboardingSetupStatus.Pending,
          required = false,
          icon = icons.layers,
          onAction = actions.onOpenOverlaySettings,
        ),
        OnboardingSetupItem(
          id = "a11y_perm",
          title = "Accessibility service",
          subtitle = "Reads the active field and applies only the fixes you accept.",
          actionLabel = if (state.isAccessibilityEnabled) "Enabled" else "Turn on",
          status =
            if (state.isAccessibilityEnabled) OnboardingSetupStatus.Completed
            else OnboardingSetupStatus.Pending,
          required = false,
          icon = icons.accessibility,
          onAction = actions.onOpenAccessibilitySettings,
        ),
        OnboardingSetupItem(
          id = "start_assistant",
          title = "Start floating assistant",
          subtitle =
            if (state.hasOverlayPermission && state.isAccessibilityEnabled) {
              "Permissions are ready — turn on the assistant now."
            } else {
              "Grant both permissions above to start the assistant."
            },
          actionLabel = if (state.isAssistantRunning) "Running" else "Start",
          status =
            when {
              state.isAssistantRunning -> OnboardingSetupStatus.Completed
              !state.hasOverlayPermission || !state.isAccessibilityEnabled ->
                OnboardingSetupStatus.NeedsAttention("Grant permissions above first")
              else -> OnboardingSetupStatus.Pending
            },
          required = false,
          icon = icons.widgets,
          onAction = {
            if (state.hasOverlayPermission && state.isAccessibilityEnabled) {
              actions.onStartAssistant()
            }
          },
        ),
      ),
  )

private fun offlineWalkthroughStep(
  selectedToneId: String,
  actions: OnboardingActions,
): OnboardingStep.WalkthroughStep =
  OnboardingStep.WalkthroughStep(
    id = STEP_OFFLINE_DEMO,
    eyebrow = "Private by design",
    title = "Every word stays on your device",
    subtitle = "No cloud APIs, no telemetry, and no account required.",
    media =
      OnboardingMedia.Video(
        source =
          OnboardingVideoSource(
            uri = "",
            title = "Instant offline diff & rewrite",
            subtitle = "Powered by Qwen3 1.7B GGUF running locally via llama.cpp",
            durationLabel = "0:10",
          ),
        caption = "Zero network calls during grammar checks",
        fallbackGraphic = { BeforeAfterDiffGraphic(it) },
      ),
    highlights =
      listOf(
        "Runs 100% locally with llama.cpp on CPU",
        "Switch between Polish, Formal, Friendly, and Shorten anytime",
        "Correction stats stay in your local on-device database",
      ),
    interactiveDemo = { demoMod ->
      InteractiveToneDemoCard(
        selectedToneId = selectedToneId,
        onSelectTone = actions.onSelectTone,
        modifier = demoMod,
      )
    },
  )

private fun toneChoiceStep(
  chosenToneId: String,
  actions: OnboardingActions,
  icons: GrammarFixOnboardingIcons,
): OnboardingStep.ChoiceStep =
  OnboardingStep.ChoiceStep(
    id = STEP_TONE,
    eyebrow = "Personalize tone",
    title = "Pick your default writing tone",
    subtitle = "Tap any tone below to preview how your text transforms.",
    media =
      OnboardingMedia.Interactive { demoMod ->
        InteractiveToneDemoCard(
          selectedToneId = chosenToneId,
          onSelectTone = actions.onSelectTone,
          modifier = demoMod,
        )
      },
    options =
      listOf(
        OnboardingOption(
          id = DefaultTonePresets.POLISH_ID,
          title = "Polish (Grammar only)",
          subtitle = "Fixes grammar, spelling, and punctuation while keeping your voice.",
          icon = icons.polish,
          badge = "Default",
        ),
        OnboardingOption(
          id = DefaultTonePresets.FORMAL_ID,
          title = "Formal",
          subtitle = "Clear, professional wording for work emails and reports.",
          icon = icons.formal,
        ),
        OnboardingOption(
          id = DefaultTonePresets.FRIENDLY_ID,
          title = "Friendly",
          subtitle = "Warm, approachable phrasing for chats and messages.",
          icon = icons.friendly,
        ),
        OnboardingOption(
          id = DefaultTonePresets.SHORTEN_ID,
          title = "Shorten (Concise)",
          subtitle = "Trims filler and tightens sentences to the core point.",
          icon = icons.shorten,
        ),
      ),
  )

private fun readyStep(
  workflow: String,
  chosenToneId: String,
  state: OnboardingUiState,
  icons: GrammarFixOnboardingIcons,
): OnboardingStep.ReadyStep =
  OnboardingStep.ReadyStep(
    id = STEP_READY,
    eyebrow = "All set",
    title = "Ready for cleaner writing",
    subtitle = "Your workspace is tuned and ready. Re-run this guide anytime in Setup.",
    media = OnboardingMedia.Graphic { SparkFocusGraphic(it) },
    summaryItems =
      buildList {
        add(
          OnboardingSummaryHighlight("Primary workflow", workflowLabel(workflow), icons.spellcheck)
        )
        add(
          OnboardingSummaryHighlight(
            "Offline AI model",
            modelSummaryLabel(state.downloadProgress),
            icons.download,
          )
        )
        add(OnboardingSummaryHighlight("Default tone", toneLabel(chosenToneId), icons.polish))
        if (state.hasAssistantSetup && workflow == OnboardingWorkflow.ANY_APP) {
          val assistantValue =
            when {
              state.isAssistantRunning -> "Running in any app"
              state.hasOverlayPermission && state.isAccessibilityEnabled -> "Permissions ready"
              else -> "Finish anytime in Setup tab"
            }
          add(OnboardingSummaryHighlight("Floating assistant", assistantValue, icons.widgets))
        }
      },
    primaryActionLabel = "Start writing",
  )

private fun modelDownloadSetupItem(
  progress: DownloadProgress,
  actions: OnboardingActions,
  icons: GrammarFixOnboardingIcons,
): OnboardingSetupItem {
  val downloadedMb = progress.downloadedBytes / BYTES_PER_MB
  val totalMb = (progress.totalBytes.takeIf { it > 0L } ?: QWEN3_MODEL_BYTES) / BYTES_PER_MB
  val pct = "${progress.progressPercentage.toDouble().oneDecimal()}%"

  val (subtitle, actionLabel, status, onAction) =
    when (progress.status) {
      DownloadStatus.NOT_DOWNLOADED ->
        Quad(
          "Qwen3 1.7B Q4_K_M (~1.2 GB). Downloads once for 100% offline use.",
          "Download",
          OnboardingSetupStatus.Pending,
          actions.onStartDownload,
        )
      DownloadStatus.DOWNLOADING -> {
        val speed = (progress.speedKbps / 1024.0).oneDecimal()
        Quad(
          "$downloadedMb of $totalMb MB · $pct ($speed MB/s)",
          "Pause",
          OnboardingSetupStatus.InProgress,
          actions.onPauseDownload,
        )
      }
      DownloadStatus.PAUSED ->
        Quad(
          "Paused at $downloadedMb of $totalMb MB ($pct).",
          "Resume",
          OnboardingSetupStatus.NeedsAttention("Download paused ($pct)"),
          actions.onStartDownload,
        )
      DownloadStatus.COMPLETED ->
        Quad(
          "Downloaded & verified on device (~1.2 GB).",
          "Ready",
          OnboardingSetupStatus.Completed,
          {},
        )
      DownloadStatus.ERROR ->
        Quad(
          progress.errorMessage ?: "Download interrupted. Check Wi-Fi and retry.",
          "Retry",
          OnboardingSetupStatus.NeedsAttention("Download failed"),
          actions.onStartDownload,
        )
    }

  return OnboardingSetupItem(
    id = "qwen_model",
    title = "Offline AI model (Qwen3 1.7B)",
    subtitle = subtitle,
    actionLabel = actionLabel,
    status = status,
    required = false,
    helperHint = "You can continue while the model downloads in the background.",
    icon = icons.download,
    onAction = onAction,
  )
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun workflowLabel(workflowId: String): String =
  when (workflowId) {
    OnboardingWorkflow.ANY_APP -> "Floating assistant (any app)"
    OnboardingWorkflow.OFFLINE_PRIVATE -> "100% offline local AI"
    else -> "Paste & polish editor"
  }

private fun modelSummaryLabel(progress: DownloadProgress): String =
  when (progress.status) {
    DownloadStatus.COMPLETED -> "Qwen3 1.7B ready"
    DownloadStatus.DOWNLOADING ->
      "Downloading (${progress.progressPercentage.toDouble().oneDecimal()}%)"
    DownloadStatus.PAUSED -> "Paused (${progress.progressPercentage.toDouble().oneDecimal()}%)"
    DownloadStatus.ERROR -> "Retry anytime in Model tab"
    DownloadStatus.NOT_DOWNLOADED -> "Download anytime in Model tab"
  }

private fun toneLabel(toneId: String): String =
  when (toneId) {
    DefaultTonePresets.FORMAL_ID -> "Formal"
    DefaultTonePresets.FRIENDLY_ID -> "Friendly"
    DefaultTonePresets.SHORTEN_ID -> "Shorten"
    DefaultTonePresets.REPHRASE_ID -> "Rephrase"
    DefaultTonePresets.ELABORATE_ID -> "Elaborate"
    else -> "Polish (Grammar only)"
  }
