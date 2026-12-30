package io.github.raghavsatyadev.grammarfix.ui.dictation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguage
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguagePack
import io.github.raghavsatyadev.grammarfix.engine.GrammarAssistantViewModel
import io.github.raghavsatyadev.grammarfix.engine.dictation.VoiceDictationEngine

/** What the writing canvas can ask of dictation. */
@Immutable
data class VoiceDictationActions(
  val onToggle: () -> Unit = {},
  val onSelectLanguage: (TinyAsrLanguage) -> Unit = {},
)

/** What the Model tab can ask of the speech engines and their models. */
@Immutable
data class VoiceModelActions(
  val onDownload: (TinyAsrLanguagePack) -> Unit = {},
  val onCancelDownload: () -> Unit = {},
  val onDelete: (TinyAsrLanguagePack) -> Unit = {},
  val onSelectEngine: (VoiceDictationEngine) -> Unit = {},
  val onDownloadModel: (VoiceDictationEngine) -> Unit = {},
  val onDeleteModel: (VoiceDictationEngine) -> Unit = {},
)

/** Canvas actions for [viewModel]; asks for the microphone before starting, never to stop. */
@Composable
internal fun rememberVoiceDictationActions(
  viewModel: GrammarAssistantViewModel
): VoiceDictationActions {
  val requestMic = rememberMicPermissionRequester { granted ->
    if (granted) viewModel.toggleDictation() else viewModel.voice?.onPermissionDenied()
  }
  return VoiceDictationActions(
    onToggle = {
      if (viewModel.voiceState.value.isBusy) viewModel.toggleDictation() else requestMic()
    },
    onSelectLanguage = { viewModel.voice?.selectLanguage(it) },
  )
}

@Composable
internal fun rememberVoiceModelActions(viewModel: GrammarAssistantViewModel): VoiceModelActions =
  remember(viewModel) {
    VoiceModelActions(
      onDownload = { viewModel.voice?.downloadPack(it) },
      onCancelDownload = { viewModel.voice?.cancelDownload() },
      onDelete = { viewModel.voice?.deletePack(it) },
      onSelectEngine = { viewModel.voice?.selectEngine(it) },
      onDownloadModel = { viewModel.voice?.downloadModel(it) },
      onDeleteModel = { viewModel.voice?.deleteModel(it) },
    )
  }

/** The microphone never stays on once its button is off screen or the app is in the background. */
@Composable
internal fun StopDictationWhenHidden(viewModel: GrammarAssistantViewModel) {
  LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.voice?.stopDictation() }
  DisposableEffect(viewModel) { onDispose { viewModel.voice?.stopDictation() } }
}
