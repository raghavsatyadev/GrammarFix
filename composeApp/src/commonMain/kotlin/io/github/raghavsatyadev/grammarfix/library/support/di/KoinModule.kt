package io.github.raghavsatyadev.grammarfix.library.support.di

import androidx.lifecycle.SavedStateHandle
import io.github.raghavsatyadev.grammarfix.data.AppSettingsRepository
import io.github.raghavsatyadev.grammarfix.data.GrammarFixDatabase
import io.github.raghavsatyadev.grammarfix.data.openGrammarFixDatabase
import io.github.raghavsatyadev.grammarfix.data.settings.SettingsTransfer
import io.github.raghavsatyadev.grammarfix.engine.AcceptedFixRecorder
import io.github.raghavsatyadev.grammarfix.engine.CorrectionRecorder
import io.github.raghavsatyadev.grammarfix.engine.GrammarAssistantViewModel
import io.github.raghavsatyadev.grammarfix.engine.InferenceEngine
import io.github.raghavsatyadev.grammarfix.engine.LlmRuntime
import io.github.raghavsatyadev.grammarfix.engine.ModelDownloader
import io.github.raghavsatyadev.grammarfix.engine.ModelDownloaderImpl
import io.github.raghavsatyadev.grammarfix.engine.RoomCorrectionRecorder
import io.github.raghavsatyadev.grammarfix.engine.RoomTonePresetStore
import io.github.raghavsatyadev.grammarfix.engine.RoomToneRecorder
import io.github.raghavsatyadev.grammarfix.engine.ToneDetector
import io.github.raghavsatyadev.grammarfix.engine.TonePresetRepository
import io.github.raghavsatyadev.grammarfix.engine.TonePresetStore
import io.github.raghavsatyadev.grammarfix.engine.ToneRecorder
import io.github.raghavsatyadev.grammarfix.engine.dictation.VoiceDictationController
import io.github.raghavsatyadev.grammarfix.ui.insights.InsightsViewModel
import io.github.raghavsatyadev.grammarfix.ui.tabNavigationModule
import io.github.raghavsatyadev.grammarfix.ui.tone.ToneViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

val appModule = module {
  // The tab screens' nav entries: anything that shows GrammarFixApp (the app, screenshot tests)
  // needs them, or koinEntryProvider throws "Unknown screen TabRoute(...)".
  includes(tabNavigationModule)
  single<InferenceEngine> { LlmRuntime.engine }
  single<ModelDownloader> { ModelDownloaderImpl() }
  // One database per process; opening it twice would take two write locks on the same file.
  single { openGrammarFixDatabase() }
  // The Insights tab reads the analytics table directly; there is nothing to repository over.
  single { get<GrammarFixDatabase>().correctionEventDao() }
  single { get<GrammarFixDatabase>().acceptedFixDao() }
  // Fixes the user accepted in the overlay: what "Fixes applied" counts.
  single { AcceptedFixRecorder(get()) }
  single<TonePresetStore> { RoomTonePresetStore(get()) }
  // Correction statistics, written to the same database and never sent anywhere.
  single<CorrectionRecorder> { RoomCorrectionRecorder(get()) }
  // One repository per process: the Playground picker and the Tones tab edit the same tones.
  single { TonePresetRepository(get()) }
  single { AppSettingsRepository(get<GrammarFixDatabase>().appSettingDao()) }
  single { SettingsTransfer(get(), get()) }
  // Tone readings (#32): labels only reach the database, never the text or the summary.
  single<ToneRecorder> { RoomToneRecorder(get<GrammarFixDatabase>().toneEventDao()) }
  // One detector per process: the overlay starts reads, the Tones tab shows the latest one.
  single {
    ToneDetector(
      engine = get(),
      scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
      recorder = get(),
    )
  }
  // One per process: the Fix and Model tabs share its packs and downloads.
  single { VoiceDictationController(settings = get()) }
  viewModel {
    GrammarAssistantViewModel(
      inferenceEngine = get(),
      modelDownloader = get(),
      tonePresetRepository = get(),
      savedStateHandle =
        runCatching { getOrNull<SavedStateHandle>() }.getOrNull() ?: SavedStateHandle(),
      voice = get(),
    )
  }
  viewModel {
    ToneViewModel(
      repository = get(),
      settings = get(),
      detector = get(),
      recorder = get(),
      savedStateHandle =
        runCatching { getOrNull<SavedStateHandle>() }.getOrNull() ?: SavedStateHandle(),
    )
  }
  // Not `viewModelOf`: the clock is a constructor default a test replaces, and the reflective
  // builder would try to resolve it from the graph.
  viewModel { InsightsViewModel(get(), get()) }
}

fun initKoin(appDeclaration: KoinAppDeclaration = {}) {
  startKoin {
    appDeclaration()
    modules(appModule)
  }
}
