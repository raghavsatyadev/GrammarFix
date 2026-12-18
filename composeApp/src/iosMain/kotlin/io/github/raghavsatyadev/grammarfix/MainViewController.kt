package io.github.raghavsatyadev.grammarfix

import androidx.compose.ui.window.ComposeUIViewController
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsConfig
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.diagnostics.IosDiagnosticsPlatform
import io.github.raghavsatyadev.grammarfix.library.support.di.initKoin
import io.github.raghavsatyadev.grammarfix.ui.GrammarFixApp
import platform.Foundation.NSBundle
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
  val version =
    NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String
  // Opt-in only: nothing is written until the user agrees.
  DiagnosticsManager.initialize(
    DiagnosticsConfig(
      appName = "GrammarFix",
      appVersion = version.orEmpty(),
      githubRepo = "raghavsatyadev/GrammarFix",
    ),
    IosDiagnosticsPlatform(),
  )
  return ComposeUIViewController { GrammarFixApp() }
}

fun InitKoin() = initKoin {}
