package io.github.raghavsatyadev.grammarfix.engine.dictation

import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrCatalog
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguage

/**
 * The speech engines dictation can use. Persisted by name, so entries keep their names.
 *
 * [TINY_ASR] writes words as they are heard. The Kirinki engines (Android only) write the whole
 * text, with fillers and self-corrections removed, when the user stops.
 */
enum class VoiceDictationEngine(
  /** Name of the model on screen; a product name, so it is not translated. */
  val label: String,
  /** Download size of the engine's own model; TinyASR sizes are per language pack. */
  val downloadBytes: Long,
) {
  TINY_ASR("TinyASR", 0),
  KIRINKI_110M("Kirinki-110M", 75_768_395),
  KIRINKI_GLOBAL("Kirinki-Global", 133_233_274);

  val isKirinki: Boolean
    get() = this != TINY_ASR

  val languages: List<TinyAsrLanguage>
    get() =
      when (this) {
        TINY_ASR -> TinyAsrCatalog.allLanguages
        KIRINKI_110M -> listOf(DefaultDictationLanguage)
        KIRINKI_GLOBAL -> kirinkiGlobalLanguages
      }

  /** Marks this engine's download in [VoiceDictationState.downloadingPackId]. */
  val downloadId: String
    get() = "kirinki:$name"

  companion object {
    fun fromStorage(value: String?): VoiceDictationEngine =
      entries.firstOrNull { it.name == value } ?: TINY_ASR
  }
}

private val kirinkiGlobalLanguages =
  listOf(
    DefaultDictationLanguage,
    TinyAsrLanguage(code = "es", name = "Spanish"),
    TinyAsrLanguage(code = "fr", name = "French"),
    TinyAsrLanguage(code = "de", name = "German"),
    TinyAsrLanguage(code = "it", name = "Italian"),
    TinyAsrLanguage(code = "pt", name = "Portuguese"),
    TinyAsrLanguage(code = "pl", name = "Polish"),
    TinyAsrLanguage(code = "zh", name = "Chinese"),
    TinyAsrLanguage(code = "ja", name = "Japanese"),
    TinyAsrLanguage(code = "ko", name = "Korean"),
    TinyAsrLanguage(code = "ar", name = "Arabic"),
    TinyAsrLanguage(code = "vi", name = "Vietnamese"),
  )
