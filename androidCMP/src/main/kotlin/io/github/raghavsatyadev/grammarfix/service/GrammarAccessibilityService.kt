package io.github.raghavsatyadev.grammarfix.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import io.github.raghavsatyadev.grammarfix.data.AppSettingsRepository
import io.github.raghavsatyadev.grammarfix.engine.AcceptedFixRecorder
import io.github.raghavsatyadev.grammarfix.engine.GrammarEngine
import io.github.raghavsatyadev.grammarfix.engine.SuggestionKey
import io.github.raghavsatyadev.grammarfix.engine.TextAnalysis
import io.github.raghavsatyadev.grammarfix.engine.TextSuggestion
import io.github.raghavsatyadev.grammarfix.engine.ToneDetector
import io.github.raghavsatyadev.grammarfix.engine.afterApplying
import io.github.raghavsatyadev.grammarfix.engine.isWithin
import io.github.raghavsatyadev.grammarfix.engine.key
import io.github.raghavsatyadev.grammarfix.engine.shiftedBy
import io.github.raghavsatyadev.grammarfix.engine.withoutDismissed
import io.github.raghavsatyadev.grammarfix.engine.wordScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

class GrammarAccessibilityService : AccessibilityService() {

  enum class ApplyResult {
    APPLIED,
    /** The field changed since it was analysed; a fresh analysis has been started. */
    STALE,
    NO_FIELD,
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
  private val keyboard by lazy {
    AccessibilityKeyboardController(this, serviceScope, ::focusedEditable)
  }
  private var analysisJob: Job? = null

  /** The last analysis whose text still matched the field when it finished. */
  private var currentAnalysis: TextAnalysis? = null

  /** Fixes the user dismissed; kept out of later analyses until the field is cleared. */
  private val dismissed = mutableSetOf<SuggestionKey>()

  /**
   * The text [analysisJob] is running for, so an event repeating it does not start a second run.
   */
  private var pendingText: String? = null

  /** The field the rewrite panel was opened over (#31). */
  private var rewriteTarget: AccessibilityNodeInfo? = null
  private var rewriteRange: IntRange? = null
  private var rewriteField: String? = null

  /**
   * The text the user selected when the review sheet opened, widened to whole words. The sheet
   * offers only the fixes inside it, and Accept all touches nothing outside it.
   */
  private var reviewScope: IntRange? = null

  /** The field before each change the overlay made, newest last, for Undo. */
  private val undoStack = ArrayDeque<UndoEntry>()

  private val toneDetector: ToneDetector? by lazy {
    runCatching { KoinPlatform.getKoin().get<ToneDetector>() }.getOrNull()
  }
  private val settings: AppSettingsRepository? by lazy {
    runCatching { KoinPlatform.getKoin().get<AppSettingsRepository>() }.getOrNull()
  }
  private val acceptedFixes: AcceptedFixRecorder? by lazy {
    runCatching { KoinPlatform.getKoin().get<AcceptedFixRecorder>() }.getOrNull()
  }

  override fun onServiceConnected() {
    super.onServiceConnected()
    instance = this
    FloatingWidgetService.onAccessibilityChanged(on = true)
    Log.d(TAG, "GrammarAccessibilityService connected")
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return

    if (!FloatingWidgetService.isRunning()) {
      if (hasActiveState()) dropSuggestions()
      return
    }

    if (
      event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED ||
        event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
    ) {
      frontAppPackage()?.let {
        FloatingWidgetService.onOwnAppInFront(isOurOwnField(it, packageName))
      }
    }

    if (event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
      keyboard.recordCurrentHeight()
      FloatingWidgetService.onKeyboardMoved()
      return
    }

    val eventType = event.eventType
    if (
      eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED ||
        eventType == AccessibilityEvent.TYPE_VIEW_FOCUSED ||
        eventType == AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED ||
        eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
    ) {
      val inputFocus = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
      if (inputFocus?.isPassword == true || event.source?.isPassword == true) {
        dropSuggestions()
        return
      }
      val focusedNode =
        focusedEditable() ?: event.source?.takeIf { it.isEditable && !it.isPassword }
      if (focusedNode == null) {
        val activeWindowIsOurs = isOurOwnField(rootInActiveWindow?.packageName, packageName)
        if (leftTheField(eventType, hasFocusedField = false, activeWindowIsOurs)) dropSuggestions()
        return
      }
      if (isOurOwnField(focusedNode.packageName, packageName)) return
      scheduleAnalysis(focusedNode)
    }
  }

  private fun hasActiveState(): Boolean =
    analysisJob != null ||
      currentAnalysis != null ||
      pendingText != null ||
      undoStack.isNotEmpty() ||
      reviewScope != null

  private fun frontAppPackage(): CharSequence? =
    windows
      .firstOrNull { it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isFocused }
      ?.root
      ?.packageName

  /** Forgets the field the user left and puts the overlay back to its idle bubble. */
  fun dropSuggestions() {
    analysisJob?.cancel()
    analysisJob = null
    pendingText = null
    currentAnalysis = null
    reviewScope = null
    clearUndo()
    toneDetector?.onTextChanged("")
    FloatingWidgetService.onWordCleared()
  }

  private fun focusedEditable(): AccessibilityNodeInfo? =
    rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf {
      it.isEditable && !it.isPassword
    }

  private fun AccessibilityNodeInfo.realText(): String =
    typedText(text, hintText, isShowingHintText)

  private fun scheduleAnalysis(
    node: AccessibilityNodeInfo,
    delayMs: Long = DEBOUNCE_MS,
    textOverride: String? = null,
  ) {
    if (node.isPassword) {
      dropSuggestions()
      return
    }
    val text = textOverride ?: node.realText()
    val bounds = Rect().also { node.getBoundsInScreen(it) }

    val running = analysisJob?.isActive == true
    if (!needsAnalysis(text, currentAnalysis?.analyzedText, pendingText, running)) return

    if (undoStack.lastOrNull()?.after != text) clearUndo()
    reviewScope = null
    toneDetector?.onTextChanged(text)
    analysisJob?.cancel()
    if (text.isBlank()) {
      pendingText = null
      currentAnalysis = null
      dismissed.clear()
      FloatingWidgetService.onWordCleared()
      return
    }
    pendingText = text
    FloatingWidgetService.onTyping()
    analysisJob = serviceScope.launch {
      delay(delayMs)
      if (!FloatingWidgetService.isRunning()) return@launch
      FloatingWidgetService.onChecking(text)

      val analysis =
        GrammarEngine.defaultEngine
          .analyze(text) { stillHolds(node, text) }
          .withoutDismissed(dismissed, GrammarEngine.defaultEngine)

      if (analysis.isStale || !FloatingWidgetService.isRunning()) {
        Log.d(TAG, "Dropping stale analysis (len=${text.length})")
        return@launch
      }

      currentAnalysis = analysis
      val error = analysis.errorMessage
      if (error != null) {
        Log.w(TAG, "Inference failed: $error")
        FloatingWidgetService.onError(error)
      } else {
        Log.d(TAG, "${analysis.suggestions.size} suggestion(s) for text (len=${text.length})")
        FloatingWidgetService.onSuggestions(text, analysis.suggestions, bounds, reviewScope)
        toneDetector?.onGrammarChecked(text, settings?.detectToneWhileTyping?.value == true)
      }
    }
  }

  /** Whether the field still holds the [text] an analysis was started for. */
  private fun stillHolds(node: AccessibilityNodeInfo, text: String): Boolean {
    val liveNode = (focusedEditable() ?: node).apply { refresh() }
    if (liveNode.isPassword) return false
    val live = liveNode.realText()
    if (live != text) Log.d(TAG, "Field moved on: len ${text.length} -> ${live.length}")
    return live == text
  }

  fun dismissSuggestion(index: Int) {
    val analysis = currentAnalysis ?: return
    val suggestion = analysis.suggestions.getOrNull(index) ?: return
    dismissed += suggestion.key
    val remaining = analysis.withoutDismissed(dismissed, GrammarEngine.defaultEngine)
    currentAnalysis = remaining
    FloatingWidgetService.onSuggestions(
      remaining.analyzedText,
      remaining.suggestions,
      bounds = null,
      scope = reviewScope,
    )
  }

  fun beginReview(): IntRange? {
    val node = focusedEditable()
    val text = node?.realText().orEmpty()
    reviewScope =
      node
        ?.let { wordScope(text, it.textSelectionStart, it.textSelectionEnd) }
        ?.takeIf { text == currentAnalysis?.analyzedText }
    return reviewScope
  }

  fun endReview() {
    reviewScope = null
  }

  /** The focused field's text, or null when no editable field of another app is focused. */
  fun fieldText(): String? =
    focusedEditable()
      ?.takeUnless { it.isPassword || isOurOwnField(it.packageName, packageName) }
      ?.realText()

  private fun clearUndo() {
    undoStack.clear()
    _canUndo.value = false
  }

  fun undo(): ApplyResult {
    val entry = undoStack.lastOrNull() ?: return ApplyResult.STALE
    val node = focusedEditable() ?: return ApplyResult.NO_FIELD
    if (node.realText() != entry.after) {
      clearUndo()
      return ApplyResult.STALE
    }
    undoStack.removeLast()
    _canUndo.value = undoStack.isNotEmpty()
    analysisJob?.cancel()
    pendingText = null
    if (!writeNodeText(node, entry.before, entry.scope, TAG)) return ApplyResult.NO_FIELD
    acceptedFixes?.let { recorder ->
      serviceScope.launch { recorder.unrecord(entry.acceptedFixes) }
    }
    reviewScope = entry.scope
    publish(entry.analysis, entry.before)
    return ApplyResult.APPLIED
  }

  private fun publish(analysis: TextAnalysis?, text: String) {
    currentAnalysis = analysis
    if (analysis == null) {
      focusedEditable()?.let {
        it.refresh()
        scheduleAnalysis(it, delayMs = 0L, textOverride = text)
      }
      return
    }
    FloatingWidgetService.onSuggestions(text, analysis.suggestions, bounds = null, reviewScope)
  }

  override fun onInterrupt() {
    Log.d(TAG, "GrammarAccessibilityService interrupted")
  }

  override fun onDestroy() {
    analysisJob?.cancel()
    serviceScope.cancel()
    _canUndo.value = false
    super.onDestroy()
    if (instance == this) {
      instance = null
      FloatingWidgetService.onAccessibilityChanged(on = false)
    }
  }

  fun applySuggestion(index: Int): ApplyResult = applyFixes { analysis ->
    listOfNotNull(analysis.suggestions.getOrNull(index))
  }

  fun applyAll(): ApplyResult = applyFixes { analysis ->
    analysis.suggestions.filter { it.isWithin(reviewScope) }
  }

  private fun applyFixes(pick: (TextAnalysis) -> List<TextSuggestion>): ApplyResult {
    val node = focusedEditable() ?: return ApplyResult.NO_FIELD
    val current = node.realText()
    val analysis = analysisOf(current)
    val fixes = analysis?.let(pick).orEmpty()
    val applied =
      analysis?.takeIf { fixes.isNotEmpty() }?.afterApplying(fixes, GrammarEngine.defaultEngine)
    if (applied == null) return applyToField(node) { null }

    analysisJob?.cancel()
    pendingText = null
    val newText = applied.analysis.analyzedText
    val scope = reviewScope
    val newScope = scope?.shiftedBy(applied.edits)
    if (!writeNodeText(node, newText, selection = newScope, TAG)) return ApplyResult.NO_FIELD
    pushUndo(
      UndoEntry(
        before = current,
        analysis = analysis,
        scope = scope,
        after = newText,
        acceptedFixes = fixes.size,
      )
    )
    acceptedFixes?.let { recorder -> serviceScope.launch { recorder.record(fixes) } }
    reviewScope = newScope
    publish(applied.analysis, newText)
    return ApplyResult.APPLIED
  }

  private fun pushUndo(entry: UndoEntry) {
    undoStack.addLast(entry)
    if (undoStack.size > MAX_UNDO) undoStack.removeFirst()
    _canUndo.value = true
  }

  private fun analysisOf(current: String): TextAnalysis? = currentAnalysis?.takeIf {
    it.analyzedText == current
  }

  fun beginRewrite(): String? {
    val node = focusedEditable() ?: return null
    if (node.isPassword || isOurOwnField(node.packageName, packageName)) return null
    val text = node.realText()
    rewriteTarget = node
    rewriteField = text
    rewriteRange =
      reviewScope?.takeIf { text == currentAnalysis?.analyzedText }
        ?: wordScope(text, node.textSelectionStart, node.textSelectionEnd)
    return rewriteRange?.let { text.substring(it) } ?: text
  }

  fun applyRewrite(original: String, rewritten: String): ApplyResult {
    val target = rewriteTarget?.takeIf { it.refresh() && !it.isPassword }
    val range = rewriteRange
    val field = rewriteField
    rewriteTarget = null
    rewriteRange = null
    rewriteField = null
    return applyToField(target ?: focusedEditable(), selection = range) { current ->
      when {
        range == null -> rewritten.takeIf { current == original }
        current != field || current.substring(range) != original -> null
        else -> current.replaceRange(range, rewritten)
      }
    }
  }

  private fun applyToField(
    node: AccessibilityNodeInfo? = focusedEditable(),
    selection: IntRange? = null,
    edit: (current: String) -> String?,
  ): ApplyResult {
    if (node == null || node.isPassword) {
      Log.w(TAG, "Cannot apply: no editable field is focused")
      return ApplyResult.NO_FIELD
    }

    analysisJob?.cancel()
    pendingText = null

    val current = node.realText()
    val newText = edit(current)
    if (newText == null) {
      Log.w(TAG, "Suggestion is stale (len=${current.length}); re-analysing")
      currentAnalysis = null
      scheduleAnalysis(node, delayMs = 0L)
      return ApplyResult.STALE
    }

    val newSelection = selection?.let {
      it.first until (it.last + 1 + newText.length - current.length)
    }
    if (!writeNodeText(node, newText, newSelection, TAG)) return ApplyResult.NO_FIELD
    pushUndo(
      UndoEntry(before = current, analysis = analysisOf(current), scope = null, after = newText)
    )

    // Refresh the node and pass the new text so scheduleAnalysis sees the written text rather than
    // a stale cache, keeping the undo entry intact.
    node.refresh()
    currentAnalysis = null
    scheduleAnalysis(node, textOverride = newText)
    return ApplyResult.APPLIED
  }

  companion object {
    private const val TAG = "GrammarAccessService"
    private const val DEBOUNCE_MS = 500L
    private const val MAX_UNDO = 20

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    @Volatile
    var instance: GrammarAccessibilityService? = null
      private set

    fun isServiceRunning(): Boolean = instance != null

    fun onAssistantStopped() {
      instance?.dropSuggestions()
    }

    fun clearLastKeyboardHeight() {
      instance?.keyboard?.clearLastHeight()
    }

    fun applySuggestion(index: Int): ApplyResult =
      instance?.applySuggestion(index) ?: ApplyResult.NO_FIELD

    fun applyAll(): ApplyResult = instance?.applyAll() ?: ApplyResult.NO_FIELD

    fun beginRewrite(): String? = instance?.beginRewrite()

    fun applyRewrite(original: String, rewritten: String): ApplyResult =
      instance?.applyRewrite(original, rewritten) ?: ApplyResult.NO_FIELD

    fun dismissSuggestion(index: Int) {
      instance?.dismissSuggestion(index)
    }

    fun undo(): ApplyResult = instance?.undo() ?: ApplyResult.NO_FIELD

    fun beginReview(): IntRange? = instance?.beginReview()

    fun endReview() {
      instance?.endReview()
    }

    fun fieldText(): String? = instance?.fieldText()

    fun hideKeyboard() {
      instance?.keyboard?.hide()
    }

    fun restoreKeyboard() {
      instance?.keyboard?.restore()
    }

    fun allowKeyboard(allowed: Boolean) {
      instance?.keyboard?.allow(allowed)
    }

    fun keyboardHeight(): Int = instance?.keyboard?.imeHeight() ?: 0

    fun keyboardHeld(): Boolean = instance?.keyboard?.isKeyboardHeld ?: false

    fun lastKeyboardHeight(): Int = instance?.keyboard?.lastKeyboardHeight ?: 0
  }
}
