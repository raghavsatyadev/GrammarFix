package io.github.raghavsatyadev.grammarfix.engine.dictation

import io.github.raghavsatyadev.appkit.tinyasr.TINY_ASR_SAMPLE_RATE
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguagePack
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrModel
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrModelStore
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrSession

/** One dictation on a loaded engine. */
internal interface DictationRecognizer {
  /** The draft followed by every final word. */
  val text: String

  /** Words heard but not final yet. */
  val partial: String

  /** Returns true when [text] changed. */
  fun push(pcm: FloatArray): Boolean

  /** Recognizes what is left; call once, after the last [push]. */
  fun finish()

  fun close()
}

/** Streaming recognition: words arrive while the user speaks. */
internal class TinyAsrRecognizer
private constructor(
  private val model: TinyAsrModel,
  private val session: TinyAsrSession,
  draft: String,
) : DictationRecognizer {
  private val transcript = DictationTranscript(draft)

  override val text: String
    get() = transcript.text

  override val partial: String
    get() = transcript.partial

  override fun push(pcm: FloatArray): Boolean = transcript.apply(session.push(pcm))

  override fun finish() {
    transcript.apply(session.finish())
  }

  override fun close() {
    session.close()
    model.close()
  }

  companion object {
    suspend fun open(
      store: TinyAsrModelStore,
      pack: TinyAsrLanguagePack,
      language: String,
      draft: String,
    ): TinyAsrRecognizer {
      val model = store.loadModel(pack)
      return try {
        TinyAsrRecognizer(model, model.openSession(language), draft)
      } catch (e: Exception) {
        model.close()
        throw e
      }
    }
  }
}

/** Whole-utterance recognition: the audio is kept and transcribed once, on [finish]. */
internal class KirinkiRecognizer(
  private val transcriber: KirinkiTranscriber,
  private val draft: String,
) : DictationRecognizer {
  private val chunks = mutableListOf<FloatArray>()

  override var text: String = draft
    private set

  override val partial: String = ""

  override fun push(pcm: FloatArray): Boolean {
    chunks += pcm
    return false
  }

  override fun finish() {
    val size = chunks.sumOf { it.size }
    if (size < MIN_SAMPLES) return
    val samples = FloatArray(size)
    var offset = 0
    for (chunk in chunks) {
      chunk.copyInto(samples, offset)
      offset += chunk.size
    }
    chunks.clear()
    val heard = transcriber.transcribe(samples).trim()
    if (heard.isNotEmpty()) text = appendToDraft(draft, heard)
  }

  override fun close() = transcriber.close()

  private companion object {
    /** A tap shorter than a tenth of a second holds no words. */
    const val MIN_SAMPLES = TINY_ASR_SAMPLE_RATE / 10
  }
}
