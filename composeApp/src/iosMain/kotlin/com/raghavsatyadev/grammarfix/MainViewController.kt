package com.raghavsatyadev.grammarfix

import androidx.compose.ui.window.ComposeUIViewController
import com.raghavsatyadev.grammarfix.library.support.di.initKoin
import com.raghavsatyadev.grammarfix.ui.GrammarFixApp
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsConfig
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.diagnostics.IosDiagnosticsPlatform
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
