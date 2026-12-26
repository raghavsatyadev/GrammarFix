package io.github.raghavsatyadev.grammarfix.engine

data class TextSuggestion(
  val original: String,
  val replacement: String,
  val startIndex: Int = 0,
  val endIndex: Int = 0,
)

/**
 * One correction pass over [analyzedText]: the model's full output and each change located in it.
 */
data class TextAnalysis(
  val analyzedText: String,
  val correctedText: String,
  val suggestions: List<TextSuggestion>,
  /** Set when inference failed (for example, the model is not downloaded yet). */
  val errorMessage: String? = null,
  /**
   * True when the field moved on while the model was running, so [analyzedText] is no longer what
   * the user is looking at. Nothing here may be shown or applied — the fix would land in text it
   * was never computed for. See [CorrectionResult.wasDelivered].
   */
  val isStale: Boolean = false,
)

class GrammarEngine(
  private val inferenceEngine: InferenceEngine = LlmRuntime.engine,
  /** Which model to correct with; follows the user's choice in the app by default. */
  private val engineMode: () -> EngineMode = { LlmRuntime.engineMode.value },
  /**
   * What analytics records these corrections as. [defaultEngine] — the floating assistant's engine
   * — is the only caller that runs inference through [analyze], so the overlay is the default.
   */
  private val source: CorrectionSource = CorrectionSource.OVERLAY,
) {

  suspend fun analyzeText(text: String): List<TextSuggestion> = analyze(text).suggestions

  /**
   * Runs one correction pass and returns every suggestion with its character range in [text].
   *
   * The ranges let a caller apply a single fix with [applySuggestionAt] instead of replacing the
   * whole text with the model's full output.
   *
   * [isStillWanted] is asked when the model finishes, seconds later; a caller whose text can change
   * in the meantime passes its own check and reads the verdict back off [TextAnalysis.isStale].
   */
  suspend fun analyze(
    text: String,
    isStillWanted: suspend () -> Boolean = { true },
  ): TextAnalysis {
    if (text.isBlank()) return TextAnalysis(text, text, emptyList())

    val result =
      inferenceEngine.generateCorrection(
        text,
        enforceNoThink = true,
        engineMode = engineMode(),
        source = source,
        isStillWanted = isStillWanted,
      )
    return analysisOf(text, result)
  }

  /**
   * Turns one model [result] for [text] into located suggestions, without running inference.
   * Callers that already hold a [CorrectionResult] (the playground keeps its timing figures) use
   * this instead of [analyze].
   */
  fun analysisOf(text: String, result: CorrectionResult): TextAnalysis {
    val isStale = !result.wasDelivered
    if (!result.isSuccess)
      return TextAnalysis(text, text, emptyList(), result.errorMessage, isStale = isStale)

    return TextAnalysis(
      analyzedText = text,
      correctedText = result.correctedText,
      suggestions = locateSuggestions(text, result.diffs),
      isStale = isStale,
    )
  }

  /**
   * Maps word-level diffs onto character offsets in [text].
   *
   * [GrammarDiffAnalyzer] aligns the whitespace-separated words of [text] in order, so walking the
   * diff alongside the word spans of [text] gives each change an exact position.
   */
  private fun locateSuggestions(text: String, diffs: List<DiffItem>): List<TextSuggestion> {
    val spans = WORD.findAll(text).map { it.range }.toList()
    val suggestions = mutableListOf<TextSuggestion>()
    var k = 0
    var lineEnded = false

    for (diff in diffs) {
      if (diff.originalText == "\n") lineEnded = true
      if (diff.originalText == "\n" || diff.correctedText == "\n") continue
      if (diff.type != DiffType.INSERTED) lineEnded = false
      when (diff.type) {
        DiffType.UNCHANGED -> k++

        DiffType.REPLACED -> {
          // A joined word covers several words of the text, with the user's own spacing between.
          val first = spans.getOrNull(k) ?: break
          k += WORD.findAll(diff.originalText).count()
          val end = (spans.getOrNull(k - 1) ?: break).last + 1
          suggestions +=
            TextSuggestion(
              text.substring(first.first, end),
              diff.correctedText,
              first.first,
              end,
            )
        }

        DiffType.DELETED -> {
          val span = spans.getOrNull(k++) ?: break
          // Remove at most one adjacent space so paragraph breaks are preserved.
          val afterWord = span.last + 1
          val end =
            if (afterWord < text.length && text[afterWord] == ' ') afterWord + 1 else afterWord
          suggestions += TextSuggestion(diff.originalText, "", span.first, end)
        }

        DiffType.INSERTED -> {
          val next = spans.getOrNull(k)?.first ?: text.length
          val lineEnd = spans.getOrNull(k - 1)?.let { it.last + 1 } ?: next
          // A word added at the end of a line goes there, not onto the line below.
          val at = if (!lineEnded && '\n' in text.substring(lineEnd, next)) lineEnd else next
          val last = suggestions.lastOrNull()
          if (last != null && last.original.isEmpty() && last.startIndex == at) {
            // Words added side by side are one fix: apart, they could be accepted out of order.
            suggestions[suggestions.lastIndex] =
              last.copy(replacement = "${last.replacement} ${diff.correctedText}")
          } else {
            suggestions += TextSuggestion("", diff.correctedText, at, at)
          }
        }
      }
    }
    return suggestions
  }

  /**
   * Applies exactly one [suggestion] to [text], leaving every other character untouched.
   *
   * Returns null when [text] no longer matches what was analysed at that position, so a stale
   * suggestion can never overwrite the wrong words.
   */
  fun applySuggestionAt(text: String, suggestion: TextSuggestion): String? {
    val (original, replacement, start, end) = suggestion
    if (start < 0 || end < start || end > text.length) return null

    if (original.isEmpty()) {
      // Insertion: separate the new word from its neighbour with a single space.
      // Appending goes after the last word, so the user's trailing whitespace (spaces, newlines)
      // stays at the end of the text.
      if (start >= text.length) {
        val core = text.trimEnd()
        val tail = text.substring(core.length)
        return if (core.isEmpty()) replacement + tail else "$core $replacement$tail"
      }
      val added = if (text[start].isWhitespace()) " $replacement" else "$replacement "
      return text.substring(0, start) + added + text.substring(start)
    }

    if (!text.regionMatches(start, original, 0, original.length)) return null
    return text.substring(0, start) + replacement + text.substring(end)
  }

  companion object {
    val defaultEngine = GrammarEngine()

    /** Same word boundaries [GrammarDiffAnalyzer] splits on. */
    private val WORD = Regex("\\S+")
  }
}
