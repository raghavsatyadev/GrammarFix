package io.github.raghavsatyadev.grammarfix.ui.onboarding

import io.github.raghavsatyadev.appkit.onboarding.OnboardingAnswers
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFeature
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSummaryHighlight
import io.github.raghavsatyadev.appkit.onboarding.OnboardingTask
import io.github.raghavsatyadev.grammarfix.engine.DefaultTonePresets
import io.github.raghavsatyadev.grammarfix.engine.DownloadProgress
import io.github.raghavsatyadev.grammarfix.engine.DownloadStatus
import io.github.raghavsatyadev.grammarfix.engine.QWEN3_MODEL_BYTES
import io.github.raghavsatyadev.grammarfix.engine.TonePreset
import io.github.raghavsatyadev.grammarfix.ui.components.oneDecimal

internal const val STEP_FEATURES = "features"
internal const val STEP_MODEL = "model_setup"
internal const val STEP_OVERLAY = "overlay_permission"
internal const val STEP_ACCESSIBILITY = "accessibility_permission"
internal const val STEP_TRY_IT = "try_it"
internal const val STEP_TONE = "default_tone"
internal const val STEP_READY = "ready"

private const val BYTES_PER_MB = 1024L * 1024L
private const val BYTES_PER_GB = 1024.0 * 1024.0 * 1024.0

internal fun buildGrammarFixSteps(
  answers: OnboardingAnswers,
  state: OnboardingUiState,
  actions: OnboardingActions,
  icons: GrammarFixOnboardingIcons,
  strings: GrammarFixOnboardingStrings,
): List<OnboardingStep> {
  val chosenToneId = answers.selectedOption(STEP_TONE) ?: state.selectedToneId

  return buildList {
    add(featuresStep(state.hasAssistantSetup, icons, strings))
    add(modelTaskStep(state, actions, strings))
    if (state.hasAssistantSetup) {
      add(overlayPermissionStep(state, actions, icons, strings))
      add(accessibilityPermissionStep(state, actions, icons, strings))
    }
    add(tryItStep(chosenToneId, state, actions, strings))
    add(readyStep(chosenToneId, state, icons, strings))
  }
}

private fun featuresStep(
  hasAssistantSetup: Boolean,
  icons: GrammarFixOnboardingIcons,
  strings: GrammarFixOnboardingStrings,
): OnboardingStep.WalkthroughStep =
  OnboardingStep.WalkthroughStep(
    id = STEP_FEATURES,
    title = if (hasAssistantSetup) strings.featuresTitleAssistant else strings.featuresTitleInApp,
    subtitle = strings.featuresSubtitle,
    media = null,
    features =
      listOf(
        if (hasAssistantSetup) {
          OnboardingFeature(
            title = strings.featureAppsTitle,
            description = strings.featureAppsDesc,
            icon = icons.spellcheck,
          )
        } else {
          OnboardingFeature(
            title = strings.featureInAppTitle,
            description = strings.featureInAppDesc,
            icon = icons.spellcheck,
          )
        },
        OnboardingFeature(
          title = strings.featureToneTitle,
          description = strings.featureToneDesc,
          icon = icons.palette,
        ),
        OnboardingFeature(
          title = strings.featurePrivateTitle,
          description = strings.featurePrivateDesc,
          icon = icons.lock,
        ),
      ),
  )

private fun modelTaskStep(
  state: OnboardingUiState,
  actions: OnboardingActions,
  strings: GrammarFixOnboardingStrings,
): OnboardingStep.TaskStep {
  val progress = state.downloadProgress
  return OnboardingStep.TaskStep(
    id = STEP_MODEL,
    title = strings.modelTitle,
    subtitle = strings.modelSubtitle,
    media = null,
    required = false,
    completedTitle = strings.modelCompletedTitle,
    completedMessage = strings.modelCompletedMessage,
    tasks =
      listOf(
        freeSpaceTask(progress, state.freeStorageBytes, strings),
        modelDownloadTask(progress, actions, strings),
      ),
  )
}

private fun freeSpaceTask(
  progress: DownloadProgress,
  freeStorageBytes: Long?,
  strings: GrammarFixOnboardingStrings,
): OnboardingTask {
  if (progress.status == DownloadStatus.COMPLETED) {
    return OnboardingTask(
      id = "free_space",
      title = strings.spaceTitle,
      detail = strings.spaceSaved,
      status = OnboardingSetupStatus.Completed,
    )
  }
  val neededBytes =
    (QWEN3_MODEL_BYTES - progress.downloadedBytes).coerceAtLeast(0L) + 250L * 1024L * 1024L
  val detailAndStatus =
    when {
      freeStorageBytes == null ->
        strings.spaceUnknown(formatStorage(neededBytes)) to OnboardingSetupStatus.Pending
      freeStorageBytes >= neededBytes ->
        strings.spaceOk(formatStorage(freeStorageBytes), formatStorage(neededBytes)) to
          OnboardingSetupStatus.Completed
      else -> {
        val msg = strings.spaceLow(formatStorage(freeStorageBytes), formatStorage(neededBytes))
        msg to OnboardingSetupStatus.NeedsAttention(msg)
      }
    }
  return OnboardingTask(
    id = "free_space",
    title = strings.spaceTitle,
    detail = detailAndStatus.first,
    status = detailAndStatus.second,
  )
}

private fun modelDownloadTask(
  progress: DownloadProgress,
  actions: OnboardingActions,
  strings: GrammarFixOnboardingStrings,
): OnboardingTask {
  val downloaded = formatStorage(progress.downloadedBytes)
  val total = formatStorage(progress.totalBytes.takeIf { it > 0L } ?: QWEN3_MODEL_BYTES)
  val pct = "${progress.progressPercentage.toDouble().oneDecimal()}%"
  val speedMb = (progress.speedKbps / 1024.0).oneDecimal()

  return when (progress.status) {
    DownloadStatus.NOT_DOWNLOADED ->
      OnboardingTask(
        id = "model_download",
        title = strings.downloadTitle,
        detail = strings.downloadPending(total),
        status = OnboardingSetupStatus.Pending,
        actionLabel = strings.downloadStartAction,
        onAction = actions.onStartDownload,
      )
    DownloadStatus.DOWNLOADING ->
      OnboardingTask(
        id = "model_download",
        title = strings.downloadTitle,
        detail = strings.downloadProgress(downloaded, total, pct, speedMb),
        status = OnboardingSetupStatus.InProgress,
        progress = (progress.progressPercentage / 100f).coerceIn(0f, 1f),
      )
    DownloadStatus.PAUSED ->
      OnboardingTask(
        id = "model_download",
        title = strings.downloadTitle,
        detail = strings.downloadPaused(downloaded, total, pct),
        status = OnboardingSetupStatus.Pending,
        actionLabel = strings.downloadResumeAction,
        onAction = actions.onStartDownload,
      )
    DownloadStatus.COMPLETED ->
      OnboardingTask(
        id = "model_download",
        title = strings.downloadTitle,
        detail = strings.downloadDone(total),
        status = OnboardingSetupStatus.Completed,
      )
    DownloadStatus.ERROR ->
      OnboardingTask(
        id = "model_download",
        title = strings.downloadTitle,
        status =
          OnboardingSetupStatus.NeedsAttention(
            progress.errorMessage ?: strings.downloadErrorDefault
          ),
        actionLabel = strings.downloadRetryAction,
        onAction = actions.onStartDownload,
      )
  }
}

private fun overlayPermissionStep(
  state: OnboardingUiState,
  actions: OnboardingActions,
  icons: GrammarFixOnboardingIcons,
  strings: GrammarFixOnboardingStrings,
): OnboardingStep.PermissionStep =
  OnboardingStep.PermissionStep(
    id = STEP_OVERLAY,
    title = strings.overlayTitle,
    subtitle = strings.overlaySubtitle,
    granted = state.hasOverlayPermission,
    actionLabel = strings.overlayAction,
    onRequest = actions.onOpenOverlaySettings,
    required = false,
    grantedLabel = strings.permAllowed,
    notNowLabel = strings.permNotNow,
    media = null,
    reasons =
      listOf(
        OnboardingFeature(
          title = strings.overlayReason1Title,
          description = strings.overlayReason1Desc,
          icon = icons.layers,
        ),
        OnboardingFeature(
          title = strings.overlayReason2Title,
          description = strings.overlayReason2Desc,
          icon = icons.widgets,
        ),
      ),
  )

private fun accessibilityPermissionStep(
  state: OnboardingUiState,
  actions: OnboardingActions,
  icons: GrammarFixOnboardingIcons,
  strings: GrammarFixOnboardingStrings,
): OnboardingStep.PermissionStep =
  OnboardingStep.PermissionStep(
    id = STEP_ACCESSIBILITY,
    title = strings.a11yTitle,
    subtitle = strings.a11ySubtitle,
    granted = state.isAccessibilityEnabled,
    actionLabel = strings.a11yAction,
    onRequest = actions.onOpenAccessibilitySettings,
    required = false,
    grantedLabel = strings.permAllowed,
    notNowLabel = strings.permNotNow,
    media = null,
    reasons =
      listOf(
        OnboardingFeature(
          title = strings.a11yReason1Title,
          description = strings.a11yReason1Desc,
          icon = icons.accessibility,
        ),
        OnboardingFeature(
          title = strings.a11yReason2Title,
          description = strings.a11yReason2Desc,
          icon = icons.check,
        ),
      ),
  )

private fun tryItStep(
  chosenToneId: String,
  state: OnboardingUiState,
  actions: OnboardingActions,
  strings: GrammarFixOnboardingStrings,
): OnboardingStep.CustomStep {
  val isModelReady = state.downloadProgress.status == DownloadStatus.COMPLETED
  return OnboardingStep.CustomStep(
    id = STEP_TRY_IT,
    title = strings.tryItTitle,
    subtitle = if (isModelReady) strings.tryItSubtitleReady else strings.tryItSubtitleDemo,
    media = null,
  ) {
    val currentText = answers.text(STEP_TRY_IT) ?: strings.tryItDefaultSentence
    OnboardingTryItCard(
      text = currentText,
      onTextChange = { updated -> updateAnswers { it.withText(STEP_TRY_IT, updated) } },
      tones = state.tones,
      selectedToneId = chosenToneId,
      onSelectTone = { toneId ->
        updateAnswers { it.withOption(STEP_TONE, toneId) }
        actions.onSelectTone(toneId)
      },
      isModelReady = isModelReady,
      isTrying = state.isTryingCorrection,
      tryResult = state.tryCorrectionResult,
      onCheckNow = { actions.onCheckTryText(currentText) },
    )
  }
}

private fun readyStep(
  chosenToneId: String,
  state: OnboardingUiState,
  icons: GrammarFixOnboardingIcons,
  strings: GrammarFixOnboardingStrings,
): OnboardingStep.ReadyStep =
  OnboardingStep.ReadyStep(
    id = STEP_READY,
    title =
      when (state.downloadProgress.status) {
        DownloadStatus.COMPLETED -> strings.readyTitle
        DownloadStatus.DOWNLOADING -> strings.readyTitleDownloading
        else -> strings.readyTitleNoModel
      },
    subtitle =
      when {
        state.downloadProgress.status == DownloadStatus.DOWNLOADING ->
          strings.readySubtitleDownloading
        state.downloadProgress.status != DownloadStatus.COMPLETED -> strings.readySubtitleNoModel
        !state.hasAssistantSetup -> strings.readySubtitleInApp
        state.isAssistantRunning -> strings.readySubtitleRunning
        state.canStartAssistant -> strings.readySubtitleCanStart
        else -> strings.readySubtitleAssistant
      },
    media = null,
    summaryItems =
      buildList {
        add(
          OnboardingSummaryHighlight(
            strings.summaryModel,
            modelSummaryLabel(state.downloadProgress, strings),
            icons.download,
          )
        )
        add(
          OnboardingSummaryHighlight(
            strings.summaryTone,
            toneLabel(chosenToneId, state.tones, strings),
            icons.polish,
          )
        )
        if (state.hasAssistantSetup) {
          val assistantValue =
            when {
              state.isAssistantRunning -> strings.summaryAssistantRunning
              state.hasOverlayPermission && state.isAccessibilityEnabled ->
                strings.summaryAssistantReady
              else -> strings.summaryAssistantPending
            }
          add(OnboardingSummaryHighlight(strings.summaryAssistant, assistantValue, icons.widgets))
        }
      },
    primaryActionLabel =
      if (state.canStartAssistant) strings.startAssistantLabel else strings.primaryDoneLabel,
  )

private fun modelSummaryLabel(
  progress: DownloadProgress,
  strings: GrammarFixOnboardingStrings,
): String {
  val pct = "${progress.progressPercentage.toDouble().oneDecimal()}%"
  return when (progress.status) {
    DownloadStatus.COMPLETED -> strings.summaryModelReady
    DownloadStatus.DOWNLOADING -> strings.summaryModelDownloading(pct)
    DownloadStatus.PAUSED -> strings.summaryModelPaused(pct)
    DownloadStatus.ERROR -> strings.summaryModelError
    DownloadStatus.NOT_DOWNLOADED -> strings.summaryModelPending
  }
}

private fun toneLabel(
  toneId: String,
  tones: List<TonePreset>,
  strings: GrammarFixOnboardingStrings,
): String =
  when (toneId) {
    DefaultTonePresets.POLISH_ID -> strings.tonePolish
    DefaultTonePresets.REPHRASE_ID -> strings.toneRephrase
    DefaultTonePresets.SHORTEN_ID -> strings.toneShorten
    DefaultTonePresets.FRIENDLY_ID -> strings.toneFriendly
    DefaultTonePresets.FORMAL_ID -> strings.toneFormal
    DefaultTonePresets.ELABORATE_ID -> strings.toneElaborate
    else -> tones.firstOrNull { it.id == toneId }?.name ?: strings.tonePolish
  }

// oneDecimal() cuts off the rest, so 0.05 rounds to the nearest tenth.
private fun formatStorage(bytes: Long): String =
  if (bytes >= BYTES_PER_MB * 1024L) "${(bytes / BYTES_PER_GB + 0.05).oneDecimal()} GB"
  else "${bytes / BYTES_PER_MB} MB"
