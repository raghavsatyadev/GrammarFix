package io.github.raghavsatyadev.grammarfix.engine.dictation

import io.github.raghavsatyadev.appkit.tinyasr.LrcFormatter
import io.github.raghavsatyadev.appkit.tinyasr.TimedWord
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrEvent

/** One dictation's words, appended to the [baseDraft] that was in the editor when it began. */
internal class DictationTranscript(private val baseDraft: String) {
  private val committed = mutableListOf<TimedWord>()

  var partial: String = ""
    private set

  /** The draft followed by every final word. */
  var text: String = baseDraft
    private set

  /** Returns true when [text] changed. */
  fun apply(events: List<TinyAsrEvent>): Boolean {
    var changed = false
    for (event in events) {
      when (event) {
        is TinyAsrEvent.Commit -> {
          committed += event.words
          partial = ""
          changed = true
        }
        is TinyAsrEvent.Partial ->
          partial = LrcFormatter.formatWordsToPlainText(event.open + event.tail)
        is TinyAsrEvent.Replace -> {
          committed.clear()
          committed += event.words
          partial = ""
          changed = true
        }
        is TinyAsrEvent.EndOfUtterance -> Unit
      }
    }
    if (!changed) return false
    val updated = join()
    if (updated == text) return false
    text = updated
    return true
  }

  private fun join(): String {
    val heard = LrcFormatter.formatWordsToPlainText(committed)
    if (heard.isEmpty()) return baseDraft
    val glued =
      baseDraft.isEmpty() ||
        baseDraft.last().isWhitespace() ||
        committed.firstOrNull()?.join == true
    return if (glued) baseDraft + heard else "$baseDraft $heard"
  }
}
