package io.github.raghavsatyadev.grammarfix

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.ui.UpdateDialog
import io.github.raghavsatyadev.grammarfix.data.AppSettingsRepository
import io.github.raghavsatyadev.grammarfix.library.support.theme.AppTheme
import io.github.raghavsatyadev.grammarfix.service.FloatingWidgetService
import io.github.raghavsatyadev.grammarfix.ui.GrammarFixApp
import io.github.raghavsatyadev.grammarfix.ui.setup.AssistantSetup
import io.github.raghavsatyadev.grammarfix.update.rememberUpdateStrings
import io.github.raghavsatyadev.grammarfix.utils.PermissionUtils
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

  private val settings: AppSettingsRepository by inject()

  // A no-op in the Play build (src/Prod), the AppKit GitHub updater in Dev and Git builds.
  private val updates: AppUpdates
    get() = (application as CoreApp).appUpdates

  override fun onCreate(savedInstanceState: Bundle?) {
    val splashScreen = installSplashScreen()
    // Hold the splash until the stored settings load (the repository starts reading them as soon
    // as it is created and always resolves, even on a read error), so the first frame is the
    // real screen in the chosen theme instead of a blank surface.
    splashScreen.setKeepOnScreenCondition { settings.onboardingDone.value == null }
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)

    setContent {
      val context = LocalContext.current
      // Status and navigation bar icons follow the app's colours, not the phone's.
      val themeMode by settings.themeMode.collectAsStateWithLifecycle()
      val dark = themeMode.isDark
      LaunchedEffect(dark) {
        val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
      }
      // The first frame is a blank surface until the settings load; once they have, the real first
      // screen (onboarding or the tabs) is composed, which is what reportFullyDrawn should mark.
      val onboardingDone by settings.onboardingDone.collectAsStateWithLifecycle()
      val firstContentLoaded = onboardingDone != null
      ReportDrawnWhen { firstContentLoaded }
      var hasOverlayPermission by remember {
        mutableStateOf(PermissionUtils.hasOverlayPermission(context))
      }
      var isAccessibilityEnabled by remember {
        mutableStateOf(PermissionUtils.isAccessibilityServiceEnabled(context))
      }
      var isAssistantRunning by remember { mutableStateOf(FloatingWidgetService.isRunning()) }

      // Permissions are granted in system Settings, so re-read them whenever the user comes back.
      LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasOverlayPermission = PermissionUtils.hasOverlayPermission(context)
        isAccessibilityEnabled = PermissionUtils.isAccessibilityServiceEnabled(context)
        isAssistantRunning = FloatingWidgetService.isRunning()
      }

      GrammarFixApp(
        // The Playground is a developer tool, so it ships only in debug builds.
        showDeveloperTools = BuildConfig.DEBUG,
        assistantSetup =
          AssistantSetup(
            hasOverlayPermission = hasOverlayPermission,
            isAccessibilityEnabled = isAccessibilityEnabled,
            isAssistantRunning = isAssistantRunning,
            onOpenOverlaySettings = { PermissionUtils.openOverlayPermissionSettings(context) },
            onOpenAccessibilitySettings = { PermissionUtils.openAccessibilitySettings(context) },
            onStartAssistant = {
              if (PermissionUtils.hasOverlayPermission(context)) {
                startAssistant(context)
                isAssistantRunning = FloatingWidgetService.isRunning()
              } else {
                PermissionUtils.openOverlayPermissionSettings(context)
              }
            },
            onStopAssistant = {
              context.stopService(Intent(context, FloatingWidgetService::class.java))
              isAssistantRunning = false
            },
            onCheckForUpdates = if (updates.isEnabled) ({ updates.check(manual = true) }) else null,
          ),
      )

      if (updates.isEnabled) {
        // Not over onboarding: a new user finishes that first. At most once a day.
        LaunchedEffect(onboardingDone) { if (onboardingDone == true) updates.check(manual = false) }
        AppTheme(darkTheme = dark) { UpdateDialog(updates, strings = rememberUpdateStrings()) }
      }
    }
  }

  private fun startAssistant(context: Context) {
    val intent = Intent(context, FloatingWidgetService::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.startForegroundService(intent)
    } else {
      context.startService(intent)
    }
  }
}
