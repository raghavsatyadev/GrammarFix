package io.github.raghavsatyadev.grammarfix.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.ic_accessibility_filled
import grammarfix.composeapp.generated.resources.ic_auto_fix_high_filled
import grammarfix.composeapp.generated.resources.ic_check_filled
import grammarfix.composeapp.generated.resources.ic_cloud_download_filled
import grammarfix.composeapp.generated.resources.ic_layers_filled
import grammarfix.composeapp.generated.resources.ic_lock_filled
import grammarfix.composeapp.generated.resources.ic_palette_filled
import grammarfix.composeapp.generated.resources.ic_spellcheck_filled
import grammarfix.composeapp.generated.resources.ic_widgets_filled
import grammarfix.composeapp.generated.resources.onboarding_feature_apps_desc
import grammarfix.composeapp.generated.resources.onboarding_feature_apps_title
import grammarfix.composeapp.generated.resources.onboarding_feature_in_app_desc
import grammarfix.composeapp.generated.resources.onboarding_feature_in_app_title
import grammarfix.composeapp.generated.resources.onboarding_feature_private_desc
import grammarfix.composeapp.generated.resources.onboarding_feature_private_title
import grammarfix.composeapp.generated.resources.onboarding_feature_tone_desc
import grammarfix.composeapp.generated.resources.onboarding_feature_tone_title
import grammarfix.composeapp.generated.resources.onboarding_features_subtitle
import grammarfix.composeapp.generated.resources.onboarding_features_title_assistant
import grammarfix.composeapp.generated.resources.onboarding_features_title_in_app
import grammarfix.composeapp.generated.resources.onboarding_model_completed_message
import grammarfix.composeapp.generated.resources.onboarding_model_completed_title
import grammarfix.composeapp.generated.resources.onboarding_model_subtitle
import grammarfix.composeapp.generated.resources.onboarding_model_title
import grammarfix.composeapp.generated.resources.onboarding_perm_a11y_action
import grammarfix.composeapp.generated.resources.onboarding_perm_a11y_reason1_desc
import grammarfix.composeapp.generated.resources.onboarding_perm_a11y_reason1_title
import grammarfix.composeapp.generated.resources.onboarding_perm_a11y_reason2_desc
import grammarfix.composeapp.generated.resources.onboarding_perm_a11y_reason2_title
import grammarfix.composeapp.generated.resources.onboarding_perm_a11y_subtitle
import grammarfix.composeapp.generated.resources.onboarding_perm_a11y_title
import grammarfix.composeapp.generated.resources.onboarding_perm_allowed
import grammarfix.composeapp.generated.resources.onboarding_perm_not_now
import grammarfix.composeapp.generated.resources.onboarding_perm_overlay_action
import grammarfix.composeapp.generated.resources.onboarding_perm_overlay_reason1_desc
import grammarfix.composeapp.generated.resources.onboarding_perm_overlay_reason1_title
import grammarfix.composeapp.generated.resources.onboarding_perm_overlay_reason2_desc
import grammarfix.composeapp.generated.resources.onboarding_perm_overlay_reason2_title
import grammarfix.composeapp.generated.resources.onboarding_perm_overlay_subtitle
import grammarfix.composeapp.generated.resources.onboarding_perm_overlay_title
import grammarfix.composeapp.generated.resources.onboarding_ready_start_assistant
import grammarfix.composeapp.generated.resources.onboarding_ready_subtitle_assistant
import grammarfix.composeapp.generated.resources.onboarding_ready_subtitle_can_start
import grammarfix.composeapp.generated.resources.onboarding_ready_subtitle_downloading
import grammarfix.composeapp.generated.resources.onboarding_ready_subtitle_in_app
import grammarfix.composeapp.generated.resources.onboarding_ready_subtitle_no_model
import grammarfix.composeapp.generated.resources.onboarding_ready_subtitle_running
import grammarfix.composeapp.generated.resources.onboarding_ready_title
import grammarfix.composeapp.generated.resources.onboarding_ready_title_downloading
import grammarfix.composeapp.generated.resources.onboarding_ready_title_no_model
import grammarfix.composeapp.generated.resources.onboarding_summary_assistant
import grammarfix.composeapp.generated.resources.onboarding_summary_assistant_pending
import grammarfix.composeapp.generated.resources.onboarding_summary_assistant_ready
import grammarfix.composeapp.generated.resources.onboarding_summary_assistant_running
import grammarfix.composeapp.generated.resources.onboarding_summary_model
import grammarfix.composeapp.generated.resources.onboarding_summary_model_downloading
import grammarfix.composeapp.generated.resources.onboarding_summary_model_error
import grammarfix.composeapp.generated.resources.onboarding_summary_model_paused
import grammarfix.composeapp.generated.resources.onboarding_summary_model_pending
import grammarfix.composeapp.generated.resources.onboarding_summary_model_ready
import grammarfix.composeapp.generated.resources.onboarding_summary_tone
import grammarfix.composeapp.generated.resources.onboarding_task_download_action_resume
import grammarfix.composeapp.generated.resources.onboarding_task_download_action_retry
import grammarfix.composeapp.generated.resources.onboarding_task_download_action_start
import grammarfix.composeapp.generated.resources.onboarding_task_download_done
import grammarfix.composeapp.generated.resources.onboarding_task_download_error
import grammarfix.composeapp.generated.resources.onboarding_task_download_paused
import grammarfix.composeapp.generated.resources.onboarding_task_download_pending
import grammarfix.composeapp.generated.resources.onboarding_task_download_progress
import grammarfix.composeapp.generated.resources.onboarding_task_download_title
import grammarfix.composeapp.generated.resources.onboarding_task_space_low
import grammarfix.composeapp.generated.resources.onboarding_task_space_ok
import grammarfix.composeapp.generated.resources.onboarding_task_space_saved
import grammarfix.composeapp.generated.resources.onboarding_task_space_title
import grammarfix.composeapp.generated.resources.onboarding_task_space_unknown
import grammarfix.composeapp.generated.resources.onboarding_try_default_sentence
import grammarfix.composeapp.generated.resources.onboarding_try_subtitle_demo
import grammarfix.composeapp.generated.resources.onboarding_try_subtitle_ready
import grammarfix.composeapp.generated.resources.onboarding_try_title
import grammarfix.composeapp.generated.resources.tone_elaborate
import grammarfix.composeapp.generated.resources.tone_formal
import grammarfix.composeapp.generated.resources.tone_friendly
import grammarfix.composeapp.generated.resources.tone_polish
import grammarfix.composeapp.generated.resources.tone_rephrase
import grammarfix.composeapp.generated.resources.tone_shorten
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

internal data class GrammarFixOnboardingIcons(
  val widgets: ImageVector,
  val download: ImageVector,
  val layers: ImageVector,
  val accessibility: ImageVector,
  val polish: ImageVector,
  val palette: ImageVector,
  val lock: ImageVector,
  val check: ImageVector,
  val spellcheck: ImageVector,
)

@Immutable
internal data class GrammarFixOnboardingStrings(
  val featuresTitleAssistant: String,
  val featuresTitleInApp: String,
  val featuresSubtitle: String,
  val featureAppsTitle: String,
  val featureAppsDesc: String,
  val featureInAppTitle: String,
  val featureInAppDesc: String,
  val featureToneTitle: String,
  val featureToneDesc: String,
  val featurePrivateTitle: String,
  val featurePrivateDesc: String,
  val modelTitle: String,
  val modelSubtitle: String,
  val modelCompletedTitle: String,
  val modelCompletedMessage: String,
  val spaceTitle: String,
  val spaceSaved: String,
  val spaceUnknown: (needed: String) -> String,
  val spaceOk: (free: String, needed: String) -> String,
  val spaceLow: (free: String, needed: String) -> String,
  val downloadTitle: String,
  val downloadPending: (total: String) -> String,
  val downloadProgress: (downloaded: String, total: String, pct: String, speedMb: String) -> String,
  val downloadPaused: (downloaded: String, total: String, pct: String) -> String,
  val downloadErrorDefault: String,
  val downloadDone: (total: String) -> String,
  val downloadStartAction: String,
  val downloadResumeAction: String,
  val downloadRetryAction: String,
  val permAllowed: String,
  val permNotNow: String,
  val overlayTitle: String,
  val overlaySubtitle: String,
  val overlayAction: String,
  val overlayReason1Title: String,
  val overlayReason1Desc: String,
  val overlayReason2Title: String,
  val overlayReason2Desc: String,
  val a11yTitle: String,
  val a11ySubtitle: String,
  val a11yAction: String,
  val a11yReason1Title: String,
  val a11yReason1Desc: String,
  val a11yReason2Title: String,
  val a11yReason2Desc: String,
  val tryItTitle: String,
  val tryItSubtitleReady: String,
  val tryItSubtitleDemo: String,
  val tryItDefaultSentence: String,
  val readyTitle: String,
  val readyTitleDownloading: String,
  val readyTitleNoModel: String,
  val readySubtitleDownloading: String,
  val readySubtitleNoModel: String,
  val readySubtitleRunning: String,
  val readySubtitleAssistant: String,
  val readySubtitleCanStart: String,
  val startAssistantLabel: String,
  val readySubtitleInApp: String,
  val summaryModel: String,
  val summaryModelReady: String,
  val summaryModelDownloading: (pct: String) -> String,
  val summaryModelPaused: (pct: String) -> String,
  val summaryModelError: String,
  val summaryModelPending: String,
  val summaryTone: String,
  val summaryAssistant: String,
  val summaryAssistantRunning: String,
  val summaryAssistantReady: String,
  val summaryAssistantPending: String,
  val tonePolish: String,
  val toneRephrase: String,
  val toneShorten: String,
  val toneFriendly: String,
  val toneFormal: String,
  val toneElaborate: String,
  val primaryDoneLabel: String,
)

@Composable
internal fun rememberOnboardingIcons(): GrammarFixOnboardingIcons =
  GrammarFixOnboardingIcons(
    widgets = vectorResource(Res.drawable.ic_widgets_filled),
    download = vectorResource(Res.drawable.ic_cloud_download_filled),
    layers = vectorResource(Res.drawable.ic_layers_filled),
    accessibility = vectorResource(Res.drawable.ic_accessibility_filled),
    polish = vectorResource(Res.drawable.ic_auto_fix_high_filled),
    palette = vectorResource(Res.drawable.ic_palette_filled),
    lock = vectorResource(Res.drawable.ic_lock_filled),
    check = vectorResource(Res.drawable.ic_check_filled),
    spellcheck = vectorResource(Res.drawable.ic_spellcheck_filled),
  )

@Composable
internal fun rememberOnboardingStrings(doneLabel: String): GrammarFixOnboardingStrings {
  val spaceUnknownFmt = stringResource(Res.string.onboarding_task_space_unknown, "%1\$s")
  val spaceOkFmt = stringResource(Res.string.onboarding_task_space_ok, "%1\$s", "%2\$s")
  val spaceLowFmt = stringResource(Res.string.onboarding_task_space_low, "%1\$s", "%2\$s")
  val dlPendingFmt = stringResource(Res.string.onboarding_task_download_pending, "%1\$s")
  val dlProgressFmt =
    stringResource(
      Res.string.onboarding_task_download_progress,
      "%1\$s",
      "%2\$s",
      "%3\$s",
      "%4\$s",
    )
  val dlPausedFmt =
    stringResource(Res.string.onboarding_task_download_paused, "%1\$s", "%2\$s", "%3\$s")
  val dlDoneFmt = stringResource(Res.string.onboarding_task_download_done, "%1\$s")
  val sumDlFmt = stringResource(Res.string.onboarding_summary_model_downloading, "%1\$s")
  val sumPausedFmt = stringResource(Res.string.onboarding_summary_model_paused, "%1\$s")

  return GrammarFixOnboardingStrings(
    featuresTitleAssistant = stringResource(Res.string.onboarding_features_title_assistant),
    featuresTitleInApp = stringResource(Res.string.onboarding_features_title_in_app),
    featuresSubtitle = stringResource(Res.string.onboarding_features_subtitle),
    featureAppsTitle = stringResource(Res.string.onboarding_feature_apps_title),
    featureAppsDesc = stringResource(Res.string.onboarding_feature_apps_desc),
    featureInAppTitle = stringResource(Res.string.onboarding_feature_in_app_title),
    featureInAppDesc = stringResource(Res.string.onboarding_feature_in_app_desc),
    featureToneTitle = stringResource(Res.string.onboarding_feature_tone_title),
    featureToneDesc = stringResource(Res.string.onboarding_feature_tone_desc),
    featurePrivateTitle = stringResource(Res.string.onboarding_feature_private_title),
    featurePrivateDesc = stringResource(Res.string.onboarding_feature_private_desc),
    modelTitle = stringResource(Res.string.onboarding_model_title),
    modelSubtitle = stringResource(Res.string.onboarding_model_subtitle),
    modelCompletedTitle = stringResource(Res.string.onboarding_model_completed_title),
    modelCompletedMessage = stringResource(Res.string.onboarding_model_completed_message),
    spaceTitle = stringResource(Res.string.onboarding_task_space_title),
    spaceSaved = stringResource(Res.string.onboarding_task_space_saved),
    spaceUnknown = { needed -> spaceUnknownFmt.replace("%1\$s", needed) },
    spaceOk = { free, needed -> spaceOkFmt.replace("%1\$s", free).replace("%2\$s", needed) },
    spaceLow = { free, needed -> spaceLowFmt.replace("%1\$s", free).replace("%2\$s", needed) },
    downloadTitle = stringResource(Res.string.onboarding_task_download_title),
    downloadPending = { total -> dlPendingFmt.replace("%1\$s", total) },
    downloadProgress = { down, total, pct, speed ->
      dlProgressFmt
        .replace("%1\$s", down)
        .replace("%2\$s", total)
        .replace("%3\$s", pct)
        .replace("%4\$s", speed)
    },
    downloadPaused = { down, total, pct ->
      dlPausedFmt.replace("%1\$s", down).replace("%2\$s", total).replace("%3\$s", pct)
    },
    downloadErrorDefault = stringResource(Res.string.onboarding_task_download_error),
    downloadDone = { total -> dlDoneFmt.replace("%1\$s", total) },
    downloadStartAction = stringResource(Res.string.onboarding_task_download_action_start),
    downloadResumeAction = stringResource(Res.string.onboarding_task_download_action_resume),
    downloadRetryAction = stringResource(Res.string.onboarding_task_download_action_retry),
    permAllowed = stringResource(Res.string.onboarding_perm_allowed),
    permNotNow = stringResource(Res.string.onboarding_perm_not_now),
    overlayTitle = stringResource(Res.string.onboarding_perm_overlay_title),
    overlaySubtitle = stringResource(Res.string.onboarding_perm_overlay_subtitle),
    overlayAction = stringResource(Res.string.onboarding_perm_overlay_action),
    overlayReason1Title = stringResource(Res.string.onboarding_perm_overlay_reason1_title),
    overlayReason1Desc = stringResource(Res.string.onboarding_perm_overlay_reason1_desc),
    overlayReason2Title = stringResource(Res.string.onboarding_perm_overlay_reason2_title),
    overlayReason2Desc = stringResource(Res.string.onboarding_perm_overlay_reason2_desc),
    a11yTitle = stringResource(Res.string.onboarding_perm_a11y_title),
    a11ySubtitle = stringResource(Res.string.onboarding_perm_a11y_subtitle),
    a11yAction = stringResource(Res.string.onboarding_perm_a11y_action),
    a11yReason1Title = stringResource(Res.string.onboarding_perm_a11y_reason1_title),
    a11yReason1Desc = stringResource(Res.string.onboarding_perm_a11y_reason1_desc),
    a11yReason2Title = stringResource(Res.string.onboarding_perm_a11y_reason2_title),
    a11yReason2Desc = stringResource(Res.string.onboarding_perm_a11y_reason2_desc),
    tryItTitle = stringResource(Res.string.onboarding_try_title),
    tryItSubtitleReady = stringResource(Res.string.onboarding_try_subtitle_ready),
    tryItSubtitleDemo = stringResource(Res.string.onboarding_try_subtitle_demo),
    tryItDefaultSentence = stringResource(Res.string.onboarding_try_default_sentence),
    readyTitle = stringResource(Res.string.onboarding_ready_title),
    readyTitleDownloading = stringResource(Res.string.onboarding_ready_title_downloading),
    readyTitleNoModel = stringResource(Res.string.onboarding_ready_title_no_model),
    readySubtitleDownloading = stringResource(Res.string.onboarding_ready_subtitle_downloading),
    readySubtitleNoModel = stringResource(Res.string.onboarding_ready_subtitle_no_model),
    readySubtitleRunning = stringResource(Res.string.onboarding_ready_subtitle_running),
    readySubtitleAssistant = stringResource(Res.string.onboarding_ready_subtitle_assistant),
    readySubtitleCanStart = stringResource(Res.string.onboarding_ready_subtitle_can_start),
    startAssistantLabel = stringResource(Res.string.onboarding_ready_start_assistant),
    readySubtitleInApp = stringResource(Res.string.onboarding_ready_subtitle_in_app),
    summaryModel = stringResource(Res.string.onboarding_summary_model),
    summaryModelReady = stringResource(Res.string.onboarding_summary_model_ready),
    summaryModelDownloading = { pct -> sumDlFmt.replace("%1\$s", pct) },
    summaryModelPaused = { pct -> sumPausedFmt.replace("%1\$s", pct) },
    summaryModelError = stringResource(Res.string.onboarding_summary_model_error),
    summaryModelPending = stringResource(Res.string.onboarding_summary_model_pending),
    summaryTone = stringResource(Res.string.onboarding_summary_tone),
    summaryAssistant = stringResource(Res.string.onboarding_summary_assistant),
    summaryAssistantRunning = stringResource(Res.string.onboarding_summary_assistant_running),
    summaryAssistantReady = stringResource(Res.string.onboarding_summary_assistant_ready),
    summaryAssistantPending = stringResource(Res.string.onboarding_summary_assistant_pending),
    tonePolish = stringResource(Res.string.tone_polish),
    toneRephrase = stringResource(Res.string.tone_rephrase),
    toneShorten = stringResource(Res.string.tone_shorten),
    toneFriendly = stringResource(Res.string.tone_friendly),
    toneFormal = stringResource(Res.string.tone_formal),
    toneElaborate = stringResource(Res.string.tone_elaborate),
    primaryDoneLabel = doneLabel,
  )
}
