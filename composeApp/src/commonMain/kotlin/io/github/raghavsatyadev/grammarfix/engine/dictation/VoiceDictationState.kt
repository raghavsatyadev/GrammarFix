package io.github.raghavsatyadev.grammarfix.engine.dictation

import androidx.compose.runtime.Immutable
import io.github.raghavsatyadev.appkit.tinyasr.ModelDownloadState
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrCatalog
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguage
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguagePack

/** Where one dictation is: loading the model, hearing, or writing out the last words. */
enum class DictationPhase {
  IDLE,
  STARTING,
  LISTENING,
  FINISHING,
}

val DefaultDictationLanguage = TinyAsrLanguage(code = "en", name = "English")

/** The catalog language for [code], or English when the code is unknown. */
fun dictationLanguage(code: String?): TinyAsrLanguage =
  TinyAsrCatalog.allLanguages.firstOrNull { it.code == code } ?: DefaultDictationLanguage

/** An installed pack with [code] wins (English is in two), else the catalog's preferred one. */
fun dictationPackFor(code: String, installedPackIds: Set<String>): TinyAsrLanguagePack? =
  TinyAsrCatalog.packs.firstOrNull { pack ->
    pack.id in installedPackIds && pack.languages.any { it.code == code }
  } ?: TinyAsrCatalog.findPackForLanguage(code)

@Immutable
data class VoiceDictationState(
  val isSupported: Boolean = false,
  val selectedLanguage: TinyAsrLanguage = DefaultDictationLanguage,
  val installedPackIds: Set<String> = emptySet(),
  /** The pack [downloadState] is about; kept after a failure so its row can show the error. */
  val downloadingPackId: String? = null,
  val downloadState: ModelDownloadState = ModelDownloadState.Idle,
  val phase: DictationPhase = DictationPhase.IDLE,
  /** Words heard but not final yet; never written to the editor. */
  val partialText: String = "",
  val errorMessage: String? = null,
  /** A download the mic button started has finished: the next tap records. */
  val readyToSpeak: Boolean = false,
) {
  val isListening: Boolean
    get() = phase == DictationPhase.LISTENING

  val isBusy: Boolean
    get() = phase != DictationPhase.IDLE

  val isDownloading: Boolean
    get() =
      downloadState is ModelDownloadState.Downloading ||
        downloadState is ModelDownloadState.Extracting

  /** `0..1` of the running download. */
  val downloadFraction: Float
    get() =
      when (val download = downloadState) {
        is ModelDownloadState.Downloading ->
          if (download.totalBytes > 0) download.bytesRead.toFloat() / download.totalBytes else 0f
        is ModelDownloadState.Extracting,
        ModelDownloadState.Ready -> 1f
        else -> 0f
      }
}
