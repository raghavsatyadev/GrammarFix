package io.github.raghavsatyadev.grammarfix

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.util.Log
import io.github.raghavsatyadev.appkit.diagnostics.AndroidDiagnosticsPlatform
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsConfig
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.settings.AgentSettingsDrop
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.grammarfix.data.settings.SettingsTransfer
import io.github.raghavsatyadev.grammarfix.engine.LlmRuntime
import io.github.raghavsatyadev.grammarfix.library.support.di.initKoin
import io.github.raghavsatyadev.grammarfix.service.IdleModelUnloader
import io.github.raghavsatyadev.grammarfix.service.MODEL_IDLE_TIMEOUT
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

class CoreApp : Application() {

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  /**
   * Frees the model when nothing can use it. The floating assistant reports itself; activities are
   * counted here.
   */
  val modelUnloader =
    IdleModelUnloader(appScope) {
      // Freeing ~1.4 GB of native memory stays off the main thread.
      val freed = withContext(Dispatchers.Default) { LlmRuntime.engine.releaseIfIdle() }
      if (freed) Log.i(TAG, "Unloaded the model after $MODEL_IDLE_TIMEOUT with no app or assistant")
    }

  /**
   * AppKit's GitHub self-updater in Dev/Git builds; a no-op in the Play build (per-flavor factory).
   */
  val appUpdates: AppUpdates by lazy { createAppUpdates(this) }

  override fun onCreate() {
    super.onCreate()
    // Opt-in only: nothing is written until the user agrees.
    DiagnosticsManager.initialize(
      DiagnosticsConfig(
        appName = "GrammarFix",
        appVersion = BuildConfig.VERSION_NAME,
        githubRepo = "raghavsatyadev/GrammarFix",
      ),
      AndroidDiagnosticsPlatform(this),
    )
    initKoin {
      androidLogger()
      androidContext(this@CoreApp)
    }
    registerActivityLifecycleCallbacks(StartedActivities(modelUnloader::onAppVisible))
    val transfer = get<SettingsTransfer>()
    registerActivityLifecycleCallbacks(
      AgentSettingsDrop(this, appScope, transfer::exportJson) {
        transfer.resultJson(transfer.importJson(it))
      }
    )
    appScope.launch { LlmRuntime.engine.activity.collect(modelUnloader::onInferenceActivity) }
  }

  /** Reports whether any of the app's activities is started, i.e. its UI is on screen. */
  private class StartedActivities(private val onVisible: (Boolean) -> Unit) :
    ActivityLifecycleCallbacks {
    private var started = 0

    override fun onActivityStarted(activity: Activity) {
      if (started++ == 0) onVisible(true)
    }

    override fun onActivityStopped(activity: Activity) {
      if (--started == 0) onVisible(false)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

    override fun onActivityResumed(activity: Activity) {}

    override fun onActivityPaused(activity: Activity) {}

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    override fun onActivityDestroyed(activity: Activity) {}
  }

  private companion object {
    const val TAG = "CoreApp"
  }
}
