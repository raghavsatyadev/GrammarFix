package com.raghavsatyadev.grammarfix

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.util.Log
import com.raghavsatyadev.grammarfix.data.settings.SettingsTransfer
import com.raghavsatyadev.grammarfix.engine.LlmRuntime
import com.raghavsatyadev.grammarfix.library.support.di.initKoin
import com.raghavsatyadev.grammarfix.service.IdleModelUnloader
import com.raghavsatyadev.grammarfix.service.MODEL_IDLE_TIMEOUT
import com.raghavsatyadev.grammarfix.update.AppUpdater
import io.github.raghavsatyadev.diagnostics.AndroidDiagnosticsPlatform
import io.github.raghavsatyadev.diagnostics.DiagnosticsConfig
import io.github.raghavsatyadev.diagnostics.DiagnosticsManager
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

  /** The GitHub self-updater; null in the Play build, where the constant flag lets R8 drop it. */
  val appUpdater: AppUpdater? by lazy {
    if (BuildConfig.SELF_UPDATE_ENABLED) AppUpdater(this, appScope) else null
  }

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
