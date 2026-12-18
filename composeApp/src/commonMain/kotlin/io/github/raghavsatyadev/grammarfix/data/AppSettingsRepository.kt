package io.github.raghavsatyadev.grammarfix.data

import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** `app_setting` key for [AppSettingsRepository.detectToneWhileTyping]; "1" means on. */
const val DETECT_TONE_WHILE_TYPING_SETTING = "detect_tone_while_typing"

/** `app_setting` key for [AppSettingsRepository.onboardingDone]; "1" once the user finished it. */
const val ONBOARDING_DONE_SETTING = "onboarding_done"

/** `app_setting` key for [AppSettingsRepository.onboardingWorkflow]; chosen primary workflow ID. */
const val ONBOARDING_WORKFLOW_SETTING = "onboarding_workflow"

/** `app_setting` key for [AppSettingsRepository.themeMode]; an [AppThemeMode.toStorage] value. */
const val THEME_MODE_SETTING = "theme_mode"

/**
 * The user's app-wide switches, kept in `app_setting` like the selected tone.
 *
 * Readable synchronously through [StateFlow]s, because the accessibility service asks on every
 * settled edit and must not wait on the database to do it. Until the first read lands every switch
 * is at its default, which for each of them is the cautious one.
 */
class AppSettingsRepository(
  private val dao: AppSettingDao,
  scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {

  private val _detectToneWhileTyping = MutableStateFlow(false)

  /**
   * Read the tone of the text once typing settles, after each grammar check (#32). Off by default:
   * it runs the model on every pause, which costs battery and can warm the phone.
   */
  val detectToneWhileTyping: StateFlow<Boolean> = _detectToneWhileTyping.asStateFlow()

  private val _onboardingDone = MutableStateFlow<Boolean?>(null)

  /**
   * Whether the first-launch onboarding was finished or skipped. Null until the stored value is
   * read, so a returning user never sees the onboarding flash before it is known.
   */
  val onboardingDone: StateFlow<Boolean?> = _onboardingDone.asStateFlow()

  private val _onboardingWorkflow = MutableStateFlow<String?>(null)

  /**
   * Primary workflow chosen during adaptive onboarding (e.g. "any_app", "paste_polish",
   * "offline_private").
   */
  val onboardingWorkflow: StateFlow<String?> = _onboardingWorkflow.asStateFlow()

  private val _themeMode = MutableStateFlow(AppThemeMode.DARK)

  /** The app's colours. Dark by default: the app shipped dark only before the choice existed. */
  val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

  private val initialLoad = scope.launch {
    try {
      dao.get(THEME_MODE_SETTING)?.let { stored ->
        // A legacy "SYSTEM" (follow phone) reads as the dark default.
        _themeMode.value = AppThemeMode.fromStorage(stored)
      }
    } catch (e: Exception) {
      // An unreadable choice keeps the dark default.
      e.printStackTrace()
    }
    try {
      dao.get(DETECT_TONE_WHILE_TYPING_SETTING)?.let { _detectToneWhileTyping.value = it == "1" }
    } catch (e: Exception) {
      // An unreadable setting leaves the switch at its default rather than breaking the app.
      e.printStackTrace()
    }
    try {
      dao.get(ONBOARDING_WORKFLOW_SETTING)?.let { _onboardingWorkflow.value = it }
    } catch (e: Exception) {
      e.printStackTrace()
    }
    _onboardingDone.value =
      try {
        dao.get(ONBOARDING_DONE_SETTING) == "1"
      } catch (e: Exception) {
        // Showing the onboarding again is better than never showing it.
        e.printStackTrace()
        false
      }
  }

  /** Suspends until the stored values have replaced the defaults. */
  suspend fun awaitLoaded() = initialLoad.join()

  suspend fun setOnboardingDone(done: Boolean = true) {
    initialLoad.join()
    _onboardingDone.value = done
    dao.put(AppSettingEntity(ONBOARDING_DONE_SETTING, if (done) "1" else "0"))
  }

  suspend fun setOnboardingWorkflow(workflow: String) {
    initialLoad.join()
    _onboardingWorkflow.value = workflow
    dao.put(AppSettingEntity(ONBOARDING_WORKFLOW_SETTING, workflow))
  }

  suspend fun resetOnboarding() {
    setOnboardingDone(false)
  }

  suspend fun setDetectToneWhileTyping(enabled: Boolean) {
    initialLoad.join()
    _detectToneWhileTyping.value = enabled
    dao.put(AppSettingEntity(DETECT_TONE_WHILE_TYPING_SETTING, if (enabled) "1" else "0"))
  }

  suspend fun setThemeMode(mode: AppThemeMode) {
    initialLoad.join()
    _themeMode.value = mode
    dao.put(AppSettingEntity(THEME_MODE_SETTING, mode.toStorage()))
  }
}
