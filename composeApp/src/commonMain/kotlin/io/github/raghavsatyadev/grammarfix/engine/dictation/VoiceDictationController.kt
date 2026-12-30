package io.github.raghavsatyadev.grammarfix.engine.dictation

import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.dictation_error_download
import grammarfix.composeapp.generated.resources.dictation_error_microphone
import grammarfix.composeapp.generated.resources.dictation_error_model
import grammarfix.composeapp.generated.resources.dictation_error_permission
import io.github.raghavsatyadev.appkit.tinyasr.MicAudioCapturer
import io.github.raghavsatyadev.appkit.tinyasr.ModelDownloadState
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguage
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguagePack
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrModel
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrModelStore
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrPlatform
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrSession
import io.github.raghavsatyadev.appkit.tinyasr.createMicAudioCapturer
import io.github.raghavsatyadev.grammarfix.data.AppSettingsRepository
import io.github.raghavsatyadev.grammarfix.engine.resString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Offline dictation: speech model downloads and one live recognition at a time.
 *
 * One per process, so the Fix and Model tabs see the same packs and a download survives tab
 * switches. Text callbacks arrive on the main thread; recognition runs off it.
 */
class VoiceDictationController(
  private val settings: AppSettingsRepository,
  private val store: TinyAsrModelStore? = createVoiceModelStore(),
  private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {
  private val _state =
    MutableStateFlow(
      VoiceDictationState(isSupported = store != null && TinyAsrPlatform.isSupported)
    )
  val state: StateFlow<VoiceDictationState> = _state.asStateFlow()

  private var sessionJob: Job? = null
  private var stopSignal: CompletableDeferred<Unit>? = null
  private var downloadJob: Job? = null

  init {
    if (_state.value.isSupported) {
      // Off the main dispatcher: this runs while the DI graph is being built.
      CoroutineScope(Dispatchers.Default).launch {
        settings.awaitLoaded()
        val language = dictationLanguage(settings.dictationLanguage.value)
        _state.update { it.copy(selectedLanguage = language) }
        refreshInstalled()
      }
    }
  }

  fun selectLanguage(lang: TinyAsrLanguage) {
    if (_state.value.isBusy) return
    _state.update { it.copy(selectedLanguage = lang, errorMessage = null, readyToSpeak = false) }
    scope.launch { settings.setDictationLanguage(lang.code) }
  }

  fun downloadPack(pack: TinyAsrLanguagePack) = download(pack, fromMic = false)

  fun cancelDownload() {
    downloadJob?.cancel()
    downloadJob = null
    _state.update { it.copy(downloadingPackId = null, downloadState = ModelDownloadState.Idle) }
  }

  fun deletePack(pack: TinyAsrLanguagePack) {
    val store = store ?: return
    scope.launch {
      stopDictation()
      sessionJob?.join()
      store.deletePack(pack)
      _state.update { it.copy(readyToSpeak = false) }
      refreshInstalled()
    }
  }

  fun onPermissionDenied() {
    scope.launch {
      val message =
        resString(Res.string.dictation_error_permission, "Microphone permission was denied.")
      _state.update { it.copy(errorMessage = message, readyToSpeak = false) }
    }
  }

  /**
   * Stops a running dictation, or starts one. A missing language pack is downloaded instead.
   *
   * [onTextUpdated] gets [currentDraft] plus the words so far, [onDictationFinished] the final
   * text. Returns true when recording is starting.
   */
  fun toggleDictation(
    currentDraft: String,
    onTextUpdated: (String) -> Unit,
    onDictationFinished: (String) -> Unit,
  ): Boolean {
    val current = _state.value
    val store = store
    if (store == null || !current.isSupported) return false
    if (current.isBusy) {
      stopDictation()
      return false
    }
    val pack =
      dictationPackFor(current.selectedLanguage.code, current.installedPackIds) ?: return false
    if (pack.id !in current.installedPackIds) {
      download(pack, fromMic = true)
      return false
    }
    val stop = CompletableDeferred<Unit>()
    stopSignal = stop
    _state.update {
      it.copy(phase = DictationPhase.STARTING, errorMessage = null, readyToSpeak = false)
    }
    sessionJob = scope.launch {
      runSession(
        store,
        pack,
        current.selectedLanguage.code,
        DictationTranscript(currentDraft),
        stop,
        onTextUpdated,
        onDictationFinished,
      )
    }
    // A job cancelled before its first dispatch never reaches its own cleanup.
    sessionJob?.invokeOnCompletion { cause ->
      if (cause != null) {
        _state.update { it.copy(phase = DictationPhase.IDLE, partialText = "") }
      }
    }
    return true
  }

  /** Ends the running dictation; its last words are still recognized and delivered. */
  fun stopDictation() {
    stopSignal?.complete(Unit)
  }

  /** Drops any dictation and frees the microphone and model. The controller stays usable. */
  fun close() {
    sessionJob?.cancel()
  }

  private suspend fun runSession(
    store: TinyAsrModelStore,
    pack: TinyAsrLanguagePack,
    language: String,
    transcript: DictationTranscript,
    stop: CompletableDeferred<Unit>,
    onTextUpdated: (String) -> Unit,
    onDictationFinished: (String) -> Unit,
  ) {
    var model: TinyAsrModel? = null
    var session: TinyAsrSession? = null
    var mic: MicAudioCapturer? = null
    var failure = Res.string.dictation_error_model to "Could not load the voice model."
    var error: String? = null
    try {
      // Not cancellable: a model loaded and then discarded would never be closed.
      withContext(Dispatchers.IO + NonCancellable) {
        val loaded = store.loadModel(pack)
        model = loaded
        session = loaded.openSession(language)
      }
      val recognizer = session
      if (stop.isCompleted || recognizer == null) {
        onDictationFinished(transcript.text)
        return
      }
      failure = Res.string.dictation_error_microphone to "The microphone is not available."
      val chunks = Channel<FloatArray>(Channel.UNLIMITED)
      withContext(Dispatchers.IO) {
        val capturer = createMicAudioCapturer()
        mic = capturer
        capturer.start { pcm, count -> chunks.trySend(pcm.copyOf(count)) }
      }
      failure = Res.string.dictation_error_model to "Speech recognition failed."
      _state.update { it.copy(phase = DictationPhase.LISTENING) }
      var micLost = false
      coroutineScope {
        launch(Dispatchers.IO) {
          while (!stop.isCompleted && mic?.isCapturing == true) {
            withTimeoutOrNull(MIC_CHECK_MS) { stop.await() }
          }
          micLost = !stop.isCompleted
          _state.update { it.copy(phase = DictationPhase.FINISHING) }
          mic?.stop()
          chunks.close()
        }
        for (pcm in chunks) {
          val events = withContext(Dispatchers.IO) { recognizer.push(pcm) }
          if (transcript.apply(events)) onTextUpdated(transcript.text)
          _state.update { it.copy(partialText = transcript.partial) }
        }
      }
      transcript.apply(withContext(Dispatchers.IO) { recognizer.finish() })
      if (micLost) {
        error = resString(Res.string.dictation_error_microphone, "The microphone is not available.")
      }
      onDictationFinished(transcript.text)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      e.printStackTrace()
      error = resString(failure.first, failure.second)
      onDictationFinished(transcript.text)
    } finally {
      withContext(NonCancellable) {
        withContext(Dispatchers.IO) {
          runCatching { mic?.stop() }
          session?.close()
          model?.close()
        }
        _state.update {
          it.copy(
            phase = DictationPhase.IDLE,
            partialText = "",
            errorMessage = error ?: it.errorMessage,
          )
        }
      }
    }
  }

  private fun download(pack: TinyAsrLanguagePack, fromMic: Boolean) {
    val store = store ?: return
    if (downloadJob?.isActive == true) return
    _state.update {
      it.copy(
        downloadingPackId = pack.id,
        downloadState =
          ModelDownloadState.Downloading(0, pack.file.downloadBytes, pack.file.fileName),
        errorMessage = null,
        readyToSpeak = false,
      )
    }
    downloadJob = scope.launch {
      store.downloadPack(pack).collect { progress ->
        when (progress) {
          ModelDownloadState.Ready -> {
            refreshInstalled()
            _state.update {
              it.copy(downloadingPackId = null, downloadState = progress, readyToSpeak = fromMic)
            }
          }
          is ModelDownloadState.Error -> {
            val message =
              resString(
                Res.string.dictation_error_download,
                "Voice model download failed: ${progress.message}",
                progress.message,
              )
            _state.update {
              it.copy(downloadingPackId = null, downloadState = progress, errorMessage = message)
            }
          }
          else -> _state.update { it.copy(downloadState = progress) }
        }
      }
    }
  }

  private suspend fun refreshInstalled() {
    val store = store ?: return
    val ids = withContext(Dispatchers.IO) { store.installedPacks().map { it.id }.toSet() }
    _state.update { it.copy(installedPackIds = ids) }
  }

  private companion object {
    const val MIC_CHECK_MS = 500L
  }
}
