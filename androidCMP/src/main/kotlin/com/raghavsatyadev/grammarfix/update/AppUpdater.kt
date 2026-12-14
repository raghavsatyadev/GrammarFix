package com.raghavsatyadev.grammarfix.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.raghavsatyadev.grammarfix.BuildConfig
import java.io.File
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the update dialog shows. */
sealed interface UpdateState {
  data object Hidden : UpdateState

  data object Checking : UpdateState

  data object UpToDate : UpdateState

  data object CheckFailed : UpdateState

  data class Available(val update: AppUpdate) : UpdateState

  data class Downloading(val update: AppUpdate, val progress: Float) : UpdateState

  data class DownloadFailed(val update: AppUpdate) : UpdateState

  data class ReadyToInstall(val update: AppUpdate, val needsPermission: Boolean) : UpdateState
}

/**
 * Updates the app from GitHub releases. It lives as long as the process, so a download survives the
 * activity being recreated. Only builds with `BuildConfig.SELF_UPDATE_ENABLED` create it.
 */
class AppUpdater(private val context: Context, private val scope: CoroutineScope) {

  private val _state = MutableStateFlow<UpdateState>(UpdateState.Hidden)
  val state: StateFlow<UpdateState> = _state.asStateFlow()

  private val preferences by lazy { context.getSharedPreferences("updates", Context.MODE_PRIVATE) }
  private val apk by lazy { File(context.cacheDir, "updates/GrammarFix-update.apk") }
  private var job: Job? = null
  private var autoChecked = false

  /** The silent startup check: once per process and at most once a day. */
  fun autoCheck() {
    if (autoChecked) return
    autoChecked = true
    if (job?.isActive == true || _state.value != UpdateState.Hidden) return
    val age = System.currentTimeMillis() - preferences.getLong(LAST_CHECK, 0)
    if (age in 0 until 1.days.inWholeMilliseconds) return
    check(manual = false)
  }

  /** The "Check for updates" button: always asks GitHub and always shows the outcome. */
  fun checkNow() {
    check(manual = true)
  }

  private fun check(manual: Boolean) {
    job?.cancel()
    if (manual) _state.value = UpdateState.Checking
    job = scope.launch {
      try {
        val latest = GitHubReleases.latest()
        preferences.edit().putLong(LAST_CHECK, System.currentTimeMillis()).apply()
        if (latest != null && GitHubReleases.isNewer(latest.version, BuildConfig.VERSION_NAME)) {
          _state.value = UpdateState.Available(latest)
        } else if (manual) {
          _state.value = UpdateState.UpToDate
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Update check failed", e)
        if (manual) _state.value = UpdateState.CheckFailed
      }
    }
  }

  fun download(update: AppUpdate) {
    job?.cancel()
    _state.value = UpdateState.Downloading(update, 0f)
    job = scope.launch {
      try {
        GitHubReleases.download(update, apk) { progress ->
          // Only while still downloading: a late report must not reopen a cancelled dialog.
          _state.update {
            if (it is UpdateState.Downloading) it.copy(progress = progress) else it
          }
        }
        _state.value = UpdateState.ReadyToInstall(update, needsPermission = !canInstall())
        if (canInstall()) launchInstaller()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Update download failed", e)
        _state.value = UpdateState.DownloadFailed(update)
      }
    }
  }

  /** Opens the package installer, or first the setting that lets this app use it. */
  fun install() {
    val ready = _state.value as? UpdateState.ReadyToInstall ?: return
    if (canInstall()) {
      _state.value = ready.copy(needsPermission = false)
      launchInstaller()
    } else {
      _state.value = ready.copy(needsPermission = true)
      start(
        Intent(
          Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
          Uri.parse("package:${context.packageName}"),
        )
      )
    }
  }

  /** Finishes the install when the user comes back after allowing it. */
  fun onResume() {
    val ready = _state.value as? UpdateState.ReadyToInstall ?: return
    if (ready.needsPermission && canInstall()) install()
  }

  fun dismiss() {
    job?.cancel()
    _state.value = UpdateState.Hidden
  }

  private fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

  private fun launchInstaller() {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
    start(
      Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    )
  }

  private fun start(intent: Intent) {
    runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
      .onFailure { Log.w(TAG, "Couldn't open ${intent.action}", it) }
  }

  private companion object {
    const val TAG = "AppUpdater"
    const val LAST_CHECK = "lastCheck"
  }
}
