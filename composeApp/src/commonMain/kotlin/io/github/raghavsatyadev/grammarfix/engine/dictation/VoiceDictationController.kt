package io.github.raghavsatyadev.grammarfix.engine.dictation

import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.dictation_error_delete
import grammarfix.composeapp.generated.resources.dictation_error_download
import grammarfix.composeapp.generated.resources.dictation_error_microphone
import grammarfix.composeapp.generated.resources.dictation_error_model
import grammarfix.composeapp.generated.resources.dictation_error_permission
import io.github.raghavsatyadev.appkit.tinyasr.MicAudioCapturer
import io.github.raghavsatyadev.appkit.tinyasr.ModelDownloadState
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguage
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguagePack
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrModelStore
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrPlatform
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
  private val kirinki: KirinkiVoiceBackend? = createKirinkiBackend(),
) {
  private val _state =
    MutableStateFlow(
      (store != null && TinyAsrPlatform.isSupported).let { supported ->
        VoiceDictationState(
          isSupported = supported,
          isKirinkiSupported = supported && kirinki != null,
        )
      }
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
        val engine =
          if (kirinki == null) VoiceDictationEngine.TINY_ASR else settings.dictationEngine.value
        _state.update { it.copy(selectedLanguage = language, engine = engine) }
        refreshInstalled()
      }
    }
  }

  fun selectLanguage(lang: TinyAsrLanguage) {
    if (_state.value.isBusy) return
    _state.update { it.copy(selectedLanguage = lang, errorMessage = null, readyToSpeak = false) }
    scope.launch { settings.setDictationLanguage(lang.code) }
  }

  fun selectEngine(engine: VoiceDictationEngine) {
    if (_state.value.isBusy || (engine.isKirinki && kirinki == null)) return
    _state.update { it.copy(engine = engine, errorMessage = null, readyToSpeak = false) }
    scope.launch { settings.setDictationEngine(engine) }
  }

  fun downloadPack(pack: TinyAsrLanguagePack) = download(pack, fromMic = false)

  fun downloadModel(engine: VoiceDictationEngine) = downloadKirinki(engine, fromMic = false)

  fun deleteModel(engine: VoiceDictationEngine) {
    val backend = kirinki ?: return
    scope.launch {
      stopDictation()
      sessionJob?.join()
      val error =
        try {
          withContext(Dispatchers.IO) { backend.delete(engine) }
          null
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          e.printStackTrace()
          resString(Res.string.dictation_error_delete, "Could not delete the voice model.")
        }
      _state.update { it.copy(readyToSpeak = false, errorMessage = error) }
      refreshInstalled()
    }
  }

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
   * Stops a running dictation, or starts one. A missing speech model is downloaded instead.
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
    val engine = current.engine
    val language = current.activeLanguage.code
    val open: suspend () -> DictationRecognizer
    if (engine.isKirinki) {
      val backend = kirinki ?: return false
      if (engine !in current.installedKirinkiEngines) {
        downloadKirinki(engine, fromMic = true)
        return false
      }
      open = { KirinkiRecognizer(backend.load(engine, language), currentDraft) }
    } else {
      val pack = dictationPackFor(language, current.installedPackIds) ?: return false
      if (pack.id !in current.installedPackIds) {
        download(pack, fromMic = true)
        return false
      }
      open = { TinyAsrRecognizer.open(store, pack, language, currentDraft) }
    }
    val stop = CompletableDeferred<Unit>()
    stopSignal = stop
    _state.update {
      it.copy(phase = DictationPhase.STARTING, errorMessage = null, readyToSpeak = false)
    }
    sessionJob = scope.launch {
      runSession(open, currentDraft, stop, onTextUpdated, onDictationFinished)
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
    open: suspend () -> DictationRecognizer,
    draft: String,
    stop: CompletableDeferred<Unit>,
    onTextUpdated: (String) -> Unit,
    onDictationFinished: (String) -> Unit,
  ) {
    var session: DictationRecognizer? = null
    var mic: MicAudioCapturer? = null
    var failure = Res.string.dictation_error_model to "Could not load the voice model."
    var error: String? = null
    try {
      // Not cancellable: a model loaded and then discarded would never be closed.
      withContext(Dispatchers.IO + NonCancellable) { session = open() }
      val recognizer = session
      if (stop.isCompleted || recognizer == null) {
        onDictationFinished(draft)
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
          if (withContext(Dispatchers.IO) { recognizer.push(pcm) }) {
            onTextUpdated(recognizer.text)
          }
          _state.update { it.copy(partialText = recognizer.partial) }
        }
      }
      withContext(Dispatchers.IO) { recognizer.finish() }
      if (micLost) {
        error = resString(Res.string.dictation_error_microphone, "The microphone is not available.")
      }
      onDictationFinished(recognizer.text)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      e.printStackTrace()
      error = resString(failure.first, failure.second)
      onDictationFinished(session?.text ?: draft)
    } finally {
      withContext(NonCancellable) {
        withContext(Dispatchers.IO) {
          runCatching { mic?.stop() }
          session?.close()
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
            val message = downloadError(progress.message)
            _state.update {
              it.copy(downloadingPackId = null, downloadState = progress, errorMessage = message)
            }
          }
          else -> _state.update { it.copy(downloadState = progress) }
        }
      }
    }
  }

  private fun downloadKirinki(engine: VoiceDictationEngine, fromMic: Boolean) {
    val backend = kirinki ?: return
    if (downloadJob?.isActive == true) return
    val id = engine.downloadId
    _state.update {
      it.copy(
        downloadingPackId = id,
        downloadState = ModelDownloadState.Downloading(0, engine.downloadBytes, id),
        errorMessage = null,
        readyToSpeak = false,
      )
    }
    downloadJob = scope.launch {
      try {
        backend.download(engine) { read, total ->
          val progress =
            if (read < total) ModelDownloadState.Downloading(read, total, id)
            else ModelDownloadState.Extracting(id)
          _state.update {
            if (it.downloadingPackId == id) it.copy(downloadState = progress) else it
          }
        }
        refreshInstalled()
        _state.update {
          it.copy(
            downloadingPackId = null,
            downloadState = ModelDownloadState.Ready,
            readyToSpeak = fromMic,
          )
        }
      } catch (e: CancellationException) {
        // A cancel that lands while unpacking still leaves the model installed.
        withContext(NonCancellable) { refreshInstalled() }
        throw e
      } catch (e: Exception) {
        e.printStackTrace()
        // The SDK's message lists every URL; its cause says what went wrong.
        val reason = e.cause?.message ?: e.message.orEmpty()
        val message = downloadError(reason)
        // The id stays, so the model's row shows the error.
        _state.update {
          it.copy(downloadState = ModelDownloadState.Error(reason), errorMessage = message)
        }
      }
    }
  }

  private suspend fun downloadError(reason: String): String =
    resString(
      Res.string.dictation_error_download,
      "Voice model download failed: $reason",
      reason,
    )

  private suspend fun refreshInstalled() {
    val store = store ?: return
    val ids = withContext(Dispatchers.IO) { store.installedPacks().map { it.id }.toSet() }
    val engines = withContext(Dispatchers.IO) { kirinki?.installedEngines().orEmpty() }
    _state.update { it.copy(installedPackIds = ids, installedKirinkiEngines = engines) }
  }

  private companion object {
    const val MIC_CHECK_MS = 500L
  }
}
