package io.github.raghavsatyadev.grammarfix.engine.dictation

import ai.feanorlabs.kirinki.Core12Language
import ai.feanorlabs.kirinki.Kirinki110MTranscriber
import ai.feanorlabs.kirinki.KirinkiGlobalTranscriber
import ai.feanorlabs.kirinki.KirinkiModel
import ai.feanorlabs.kirinki.KirinkiModelDownloader
import ai.feanorlabs.kirinki.TranscriptMode
import android.content.Context
import android.os.Build
import android.os.Process
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform

/** The ABIs `:kirinkiAndroid` builds its native library for. */
private val kirinkiAbis = setOf("arm64-v8a", "x86_64")

actual fun createKirinkiBackend(): KirinkiVoiceBackend? = runCatching {
  if (!Process.is64Bit() || Build.SUPPORTED_64_BIT_ABIS.none { it in kirinkiAbis }) return null
  val context = KoinPlatform.getKoin().get<Context>()
  // Like the TinyASR packs, models are re-downloadable and never reach backups.
  AndroidKirinkiBackend(File(context.noBackupFilesDir, "kirinki"))
}
  .getOrNull()

private class AndroidKirinkiBackend(private val root: File) : KirinkiVoiceBackend {
  /** A cancelled download keeps running until its next read; a retry waits for it. */
  private val downloads = Mutex()

  override fun installedEngines(): Set<VoiceDictationEngine> =
    VoiceDictationEngine.entries.filter { it.isKirinki && kbinFile(it) != null }.toSet()

  override suspend fun download(
    engine: VoiceDictationEngine,
    onProgress: (bytesRead: Long, totalBytes: Long) -> Unit,
  ) {
    val model = engine.model
    downloads.withLock {
      withContext(Dispatchers.IO) {
        val job = coroutineContext
        var reported = -1L
        try {
          KirinkiModelDownloader()
            .ensureDownloaded(
              model = model,
              cacheRoot = root,
              progressListener = { read, total ->
                job.ensureActive()
                val size = if (total > 0) total else model.expectedArchiveBytes
                val percent = read * 100 / size
                if (percent != reported) {
                  reported = percent
                  onProgress(read, size)
                }
              },
            )
        } finally {
          File(modelDir(engine), "${model.key}.download.tmp").delete()
        }
      }
    }
  }

  override fun delete(engine: VoiceDictationEngine) {
    if (!modelDir(engine).deleteRecursively()) throw IOException("Could not delete ${engine.label}")
  }

  override fun load(engine: VoiceDictationEngine, language: String): KirinkiTranscriber {
    val file = kbinFile(engine) ?: throw IOException("${engine.label} is not downloaded")
    return try {
      if (engine == VoiceDictationEngine.KIRINKI_110M) english(file) else global(file, language)
    } catch (e: LinkageError) {
      // The controller reports exceptions; a missing native library must not end the app.
      throw IllegalStateException("Kirinki cannot run on this device", e)
    }
  }

  private fun english(file: File): KirinkiTranscriber {
    val model = Kirinki110MTranscriber(file)
    return object : KirinkiTranscriber {
      override fun transcribe(samples: FloatArray): String =
        model.transcribe(samples, mode = TranscriptMode.CLEAN).text

      override fun close() = model.close()
    }
  }

  private fun global(file: File, language: String): KirinkiTranscriber {
    val model = KirinkiGlobalTranscriber(file)
    val spoken = Core12Language.fromCode(language)
    return object : KirinkiTranscriber {
      override fun transcribe(samples: FloatArray): String =
        model.transcribe(samples, language = spoken, mode = TranscriptMode.CLEAN).text

      override fun close() = model.close()
    }
  }

  private val VoiceDictationEngine.model: KirinkiModel
    get() =
      when (this) {
        VoiceDictationEngine.KIRINKI_110M -> KirinkiModel.EN_110M
        VoiceDictationEngine.KIRINKI_GLOBAL -> KirinkiModel.GLOBAL
        VoiceDictationEngine.TINY_ASR -> error("TinyASR is not a Kirinki model")
      }

  private fun modelDir(engine: VoiceDictationEngine) = File(root, engine.model.key)

  /** The verified weights, or null. Mirrors the layout [KirinkiModelDownloader] writes. */
  private fun kbinFile(engine: VoiceDictationEngine): File? {
    val dir = modelDir(engine)
    val marker = File(dir, ".verified_sha256")
    if (!marker.isFile || marker.readText().trim() != engine.model.portableArchiveSha256) {
      return null
    }
    return File(dir, "bundle").walkTopDown().maxDepth(3).firstOrNull {
      it.isFile && it.name == engine.model.kbinFileName
    }
  }
}
