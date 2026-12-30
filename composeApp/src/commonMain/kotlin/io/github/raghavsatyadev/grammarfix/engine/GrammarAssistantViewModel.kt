package io.github.raghavsatyadev.grammarfix.engine

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.raghavsatyadev.grammarfix.engine.dictation.VoiceDictationController
import io.github.raghavsatyadev.grammarfix.engine.dictation.VoiceDictationState
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Drives the Model and Playground tabs: model download, live correction and dictation. */
@OptIn(FlowPreview::class)
class GrammarAssistantViewModel(
  private val inferenceEngine: InferenceEngine,
  private val modelDownloader: ModelDownloader,
  private val tonePresetRepository: TonePresetRepository,
  private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
  val voice: VoiceDictationController? = null,
) : ViewModel() {

  private val grammarEngine = GrammarEngine(inferenceEngine, source = CorrectionSource.PLAYGROUND)

  private val _inputText = MutableStateFlow(savedStateHandle.get<String>(KEY_DRAFT).orEmpty())
  val inputText: StateFlow<String> = _inputText.asStateFlow()

  private val _undoDraft = MutableStateFlow<String?>(null)
  val canUndoDraft: StateFlow<Boolean> =
    _undoDraft.map { it != null }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

  private val _modelUrlInput = MutableStateFlow(modelDownloader.defaultModelUrl)
  val modelUrlInput: StateFlow<String> = _modelUrlInput.asStateFlow()

  val tonePresets: StateFlow<List<TonePreset>> = tonePresetRepository.presets
  val selectedTone: StateFlow<TonePreset> = tonePresetRepository.selected

  private val _isNonThinkingMode = MutableStateFlow(true)
  val isNonThinkingMode: StateFlow<Boolean> = _isNonThinkingMode.asStateFlow()

  private val _correctionResult = MutableStateFlow<CorrectionResult?>(null)
  val correctionResult: StateFlow<CorrectionResult?> = _correctionResult.asStateFlow()

  val analysis: StateFlow<TextAnalysis?> =
    _correctionResult
      .map { result -> result?.let { grammarEngine.analysisOf(it.originalText, it) } }
      .stateIn(viewModelScope, SharingStarted.Eagerly, null)

  private val _isAnalyzing = MutableStateFlow(false)
  val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

  private val _onboardingTryResult = MutableStateFlow<CorrectionResult?>(null)
  val onboardingTryResult: StateFlow<CorrectionResult?> = _onboardingTryResult.asStateFlow()

  private val _isOnboardingTrying = MutableStateFlow(false)
  val isOnboardingTrying: StateFlow<Boolean> = _isOnboardingTrying.asStateFlow()

  private val _benchmarkProgress = MutableStateFlow<Int?>(null)
  val benchmarkProgress: StateFlow<Int?> = _benchmarkProgress.asStateFlow()

  private val _ramUsageHistory = MutableStateFlow<List<Float>>(emptyList())
  val ramUsageHistory: StateFlow<List<Float>> = _ramUsageHistory.asStateFlow()

  private val _currentRamUsageMb = MutableStateFlow(0f)
  val currentRamUsageMb: StateFlow<Float> = _currentRamUsageMb.asStateFlow()

  val downloadProgress: StateFlow<DownloadProgress> = modelDownloader.progressState

  val voiceState: StateFlow<VoiceDictationState> =
    voice?.state ?: MutableStateFlow(VoiceDictationState())

  private val isDictating: Boolean
    get() = voiceState.value.isBusy

  private var analysisJob: Job? = null
  private var onboardingTryJob: Job? = null
  private var ramMonitorJob: Job? = null

  private var requestedText: String? = null
  private var lastOnboardingTryText: String? = null
  private var externalStartDownload: ((String) -> Unit)? = null
  private var externalPauseDownload: (() -> Unit)? = null

  init {
    viewModelScope.launch {
      combine(
          _inputText.debounce(DEBOUNCE_MS),
          downloadProgress.map { it.status == DownloadStatus.COMPLETED }.distinctUntilChanged(),
        ) { text, ready ->
          text to ready
        }
        .collect { (text, ready) ->
          // Dictation streams words into the draft; it gets one check, when it ends.
          if (ready && text.isNotBlank() && !isDictating) {
            requestCorrection(text)
          }
        }
    }
  }

  /** Polls RAM usage only while developer tools are visible. */
  fun setRamMonitoringEnabled(enabled: Boolean) {
    if (!enabled) {
      ramMonitorJob?.cancel()
      ramMonitorJob = null
      return
    }
    if (ramMonitorJob?.isActive == true) return
    ramMonitorJob = viewModelScope.launch {
      while (true) {
        val ram = getCurrentRamUsageMb()
        _currentRamUsageMb.value = ram
        _ramUsageHistory.value = (_ramUsageHistory.value + ram).takeLast(RAM_HISTORY_SIZE)
        delay(1000L)
      }
    }
  }

  fun onInputTextChanged(newText: String) {
    if (newText != _inputText.value) _undoDraft.value = null
    setDraft(newText)
    if (newText.isBlank()) clearCorrection()
  }

  fun clearInput() {
    val previous = _inputText.value
    if (previous.isNotBlank()) _undoDraft.value = previous
    setDraft("")
    clearCorrection()
  }

  fun undoDraftRestore() {
    val previous = _undoDraft.value ?: return
    _undoDraft.value = null
    setDraft(previous)
    if (downloadProgress.value.status == DownloadStatus.COMPLETED) {
      requestCorrection(previous)
    }
  }

  fun onModelUrlChanged(newUrl: String) {
    _modelUrlInput.value = newUrl
  }

  fun selectTone(id: String) {
    if (tonePresetRepository.selected.value.id == id) return
    viewModelScope.launch {
      tonePresetRepository.select(id)
      // Dictation gets its one check when it ends.
      if (!isDictating) requestCorrection(_inputText.value, force = true)
      if (_onboardingTryResult.value != null) {
        lastOnboardingTryText?.let { checkOnboardingTryText(it) }
      }
    }
  }

  /** Replaces the editor's text with the model's rewrite, whole. */
  fun applyRewrite() {
    val current = _correctionResult.value ?: return
    if (!current.isSuccess || current.correctedText == _inputText.value) return
    if (_inputText.value != current.originalText) {
      checkNow()
      return
    }
    showRemainingFixes(current.correctedText)
  }

  fun toggleNonThinkingMode() {
    _isNonThinkingMode.value = !_isNonThinkingMode.value
    requestCorrection(_inputText.value, force = true)
  }

  fun checkNow() {
    requestCorrection(_inputText.value, force = true)
  }

  /** Starts or stops voice dictation into the draft. */
  fun toggleDictation() {
    val controller = voice ?: return
    if (!isDictating && _benchmarkProgress.value != null) return
    val starting =
      controller.toggleDictation(_inputText.value, ::onInputTextChanged, ::onDictationFinished)
    // A shown result must not be applied over the words about to arrive.
    if (starting) clearCorrection()
  }

  private fun onDictationFinished(text: String) {
    onInputTextChanged(text)
    if (downloadProgress.value.status == DownloadStatus.COMPLETED && text.isNotBlank()) checkNow()
  }

  fun acceptSuggestion(index: Int) {
    val current = analysis.value ?: return
    if (_inputText.value != current.analyzedText) {
      checkNow()
      return
    }
    val suggestion = current.suggestions.getOrNull(index) ?: return
    val updated = grammarEngine.applySuggestionAt(_inputText.value, suggestion) ?: return checkNow()
    showRemainingFixes(updated)
  }

  fun acceptAllSuggestions() {
    val current = analysis.value ?: return
    if (current.suggestions.isEmpty()) return
    if (_inputText.value != current.analyzedText) {
      checkNow()
      return
    }
    showRemainingFixes(current.correctedText)
  }

  fun loadSample(sentence: String) {
    if (isDictating) return
    val previous = _inputText.value
    if (previous.isNotBlank() && previous != sentence && _benchmarkProgress.value == null) {
      _undoDraft.value = previous
    }
    setDraft(sentence)
    requestCorrection(sentence)
  }

  fun runBenchmark() {
    if (_benchmarkProgress.value != null || isDictating) return
    val savedDraft = _inputText.value
    viewModelScope.launch {
      try {
        for ((index, sentence) in BenchmarkSentences.all.withIndex()) {
          _benchmarkProgress.value = index + 1
          _inputText.value = sentence
          requestCorrection(sentence)?.join()
        }
      } finally {
        _benchmarkProgress.value = null
        setDraft(savedDraft)
        if (savedDraft.isBlank()) clearCorrection()
      }
    }
  }

  /** Registers platform foreground-service hooks for starting and pausing model downloads. */
  fun setDownloadController(start: ((String) -> Unit)?, pause: (() -> Unit)?) {
    externalStartDownload = start
    externalPauseDownload = pause
  }

  fun startModelDownload() {
    val url = _modelUrlInput.value
    val external = externalStartDownload
    if (external != null) external(url)
    else viewModelScope.launch { modelDownloader.startDownload(url) }
  }

  fun pauseModelDownload() {
    val external = externalPauseDownload
    if (external != null) external() else modelDownloader.pauseDownload()
  }

  fun deleteModel() {
    analysisJob?.cancel()
    onboardingTryJob?.cancel()
    _isAnalyzing.value = false
    _isOnboardingTrying.value = false
    viewModelScope.launch {
      inferenceEngine.unloadModelSafely()
      modelDownloader.deleteModel()
    }
  }

  fun checkOnboardingTryText(text: String) {
    if (text.isBlank()) {
      clearOnboardingTry()
      return
    }
    lastOnboardingTryText = text
    onboardingTryJob?.cancel()
    onboardingTryJob = viewModelScope.launch {
      _isOnboardingTrying.value = true
      try {
        _onboardingTryResult.value =
          inferenceEngine.generateCorrection(
            text = text,
            enforceNoThink = _isNonThinkingMode.value,
            engineMode = LlmRuntime.engineMode.value,
            tone = tonePresetRepository.selected.value,
            source = CorrectionSource.PLAYGROUND,
          )
      } finally {
        _isOnboardingTrying.value = false
      }
    }
  }

  fun clearOnboardingTry() {
    onboardingTryJob?.cancel()
    lastOnboardingTryText = null
    _onboardingTryResult.value = null
    _isOnboardingTrying.value = false
  }

  override fun onCleared() {
    voice?.close()
  }

  private fun setDraft(text: String) {
    _inputText.value = text
    savedStateHandle[KEY_DRAFT] = text.take(MAX_SAVED_DRAFT_CHARS)
  }

  private fun showRemainingFixes(updatedText: String) {
    val result = _correctionResult.value ?: return
    analysisJob?.cancel()
    _isAnalyzing.value = false
    requestedText = updatedText
    setDraft(updatedText)
    _correctionResult.value =
      result.copy(
        originalText = updatedText,
        diffs = GrammarDiffAnalyzer.computeDiff(updatedText, result.correctedText),
      )
  }

  private fun clearCorrection() {
    analysisJob?.cancel()
    requestedText = null
    _correctionResult.value = null
    _isAnalyzing.value = false
  }

  private fun requestCorrection(text: String, force: Boolean = false): Job? {
    if (text.isBlank()) {
      clearCorrection()
      return null
    }
    if (!force && text == requestedText) return analysisJob

    analysisJob?.cancel()
    requestedText = text
    analysisJob = viewModelScope.launch {
      _isAnalyzing.value = true
      try {
        _correctionResult.value =
          inferenceEngine.generateCorrection(
            text = text,
            enforceNoThink = _isNonThinkingMode.value,
            engineMode = LlmRuntime.engineMode.value,
            tone = tonePresetRepository.selected.value,
            source = CorrectionSource.PLAYGROUND,
          )
      } finally {
        _isAnalyzing.value = false
      }
    }
    return analysisJob
  }

  private companion object {
    const val DEBOUNCE_MS = 300L
    const val RAM_HISTORY_SIZE = 20
    const val KEY_DRAFT = "playground_draft"
    const val MAX_SAVED_DRAFT_CHARS = 10_000
  }
}
