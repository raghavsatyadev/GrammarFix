package io.github.raghavsatyadev.grammarfix.update

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.raghavsatyadev.appkit.updater.ui.UpdateStrings
import io.github.raghavsatyadev.grammarfix.R

/** AppKit's update dialog in GrammarFix's own words (`res/values/strings.xml`). */
@Composable
fun rememberUpdateStrings(): UpdateStrings {
  val res = LocalContext.current.resources
  return UpdateStrings(
    checkingTitle = stringResource(R.string.update_checking),
    upToDateTitle = stringResource(R.string.update_up_to_date_title),
    upToDateBody = { res.getString(R.string.update_up_to_date_body, it) },
    availableTitle = { res.getString(R.string.update_available_title, it) },
    releaseNotesLabel = stringResource(R.string.update_release_notes),
    downloadingTitle = { res.getString(R.string.update_downloading_title, it) },
    permissionTitle = stringResource(R.string.update_permission_title),
    permissionBody = stringResource(R.string.update_permission_body),
    failedTitle = stringResource(R.string.update_failed_title),
    failedBody = stringResource(R.string.update_failed_body),
    install = stringResource(R.string.update_action_install),
    retry = stringResource(R.string.update_action_retry),
    later = stringResource(R.string.update_action_later),
    close = stringResource(R.string.update_action_ok),
    cancel = stringResource(R.string.update_action_cancel),
  )
}
