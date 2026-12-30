package io.github.raghavsatyadev.grammarfix.engine.dictation

/** One loaded Kirinki model. */
interface KirinkiTranscriber {
  /** Clean transcript (no fillers) of 16 kHz mono samples. Blocks while the model runs. */
  fun transcribe(samples: FloatArray): String

  fun close()
}

/** The platform side of the Kirinki engines: model files and inference. */
interface KirinkiVoiceBackend {
  /** Engines whose model is on this device. Reads the disk. */
  fun installedEngines(): Set<VoiceDictationEngine>

  /** Downloads and unpacks the model, or returns at once when it is already there. */
  suspend fun download(
    engine: VoiceDictationEngine,
    onProgress: (bytesRead: Long, totalBytes: Long) -> Unit,
  )

  fun delete(engine: VoiceDictationEngine)

  fun load(engine: VoiceDictationEngine, language: String): KirinkiTranscriber
}

/** Null where Kirinki cannot run: desktop, iOS, 32-bit Android or a host with no app context. */
expect fun createKirinkiBackend(): KirinkiVoiceBackend?
