package io.github.raghavsatyadev.grammarfix.engine

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.raghavsatyadev.grammarfix.llama.LlamaNative
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prompt-lookup drafting on vs off (LlamaNative.lookupDraftTokens). Proofreads the same texts with
 * each draft size, logs latency per call and whether the output matches plain decoding. Native
 * decode tok/s and accepted drafts are logged per call under tag GrammarFixLlama ("complete:").
 *
 * Run with `am instrument` (connectedAndroidTest uninstalls the app and its model):
 * ```
 * adb shell am instrument -w -e class io.github.raghavsatyadev.grammarfix.engine.DeviceLookupBenchmarkTest \
 *   -e drafts 2,4,6 -e reps 2 io.github.raghavsatyadev.grammarfix.test/androidx.test.runner.AndroidJUnitRunner
 * adb logcat -d -s GRAMMARFIX_LOOKUP_BENCHMARK GrammarFixLlama
 * ```
 */
@RunWith(AndroidJUnit4::class)
class DeviceLookupBenchmarkTest {

  private val tag = "GRAMMARFIX_LOOKUP_BENCHMARK"

  /** A few mistakes in longer text: closer to what people type than the ten heavy cases. */
  private val lightTexts =
    listOf(
      "Thanks for sending the report yesterday. I have went through it and most of the numbers " +
        "look right, but the totals in the second table doesnt add up. Could you check them " +
        "before friday so we can send it to the client?",
      "We are planning a small get together on saturday at our place. Their will be food and " +
        "games for the kids, and you are welcome to bring a friend. Let me know if you can make " +
        "it so I know how much food to order.",
      "The new update fixes the login issue that alot of users reported last week. It also " +
        "improves battery life and makes the app start faster on older phones. Please update " +
        "and tell us if you see any problems.",
    )

  @After
  fun reset() {
    LlamaNative.lookupDraftTokens = 0
  }

  /**
   * Calls the proofreading completion directly (no tone read, no result cache) and interleaves the
   * modes per text, off and on in alternating order, so thermal drift hits both equally.
   */
  @Test
  fun compareLookupDraftSizes() = runBlocking {
    val args = InstrumentationRegistry.getArguments()
    val drafts = (args.getString("drafts") ?: "4").split(',').map { it.trim().toInt() }
    val reps = args.getString("reps")?.toInt() ?: 2
    val texts = BenchmarkSentences.all + lightTexts
    val engine: InferenceEngine = InferenceEngineImpl()
    assertTrue("model failed to load; is it downloaded?", engine.initialize(null))

    fun run(draft: Int, prompt: CorrectionPrompt): Pair<String, Long> {
      LlamaNative.lookupDraftTokens = draft
      // The app's own engine frees the model when it thinks it is idle; these calls bypass it.
      LlamaNative.load(defaultModelPath())
      val start = System.currentTimeMillis()
      val out = LlamaNative.complete(QwenPromptBuilder.buildPrompt(prompt), prompt.maxOutputTokens)
      return out to System.currentTimeMillis() - start
    }

    // Warm-up, so the first measured call does not pay page-in of the weights.
    run(0, CorrectionPrompt.forText(texts[0]))

    for (draft in drafts) {
      var offMs = 0L
      var onMs = 0L
      var differ = 0
      texts.forEachIndexed { i, text ->
        val prompt = CorrectionPrompt.forText(text)
        repeat(reps) { r ->
          val order = if ((i + r) % 2 == 0) listOf(0, draft) else listOf(draft, 0)
          val results = order.associateWith { run(it, prompt) }
          val (off, offTime) = results.getValue(0)
          val (on, onTime) = results.getValue(draft)
          offMs += offTime
          onMs += onTime
          Log.i(tag, "draft=$draft text=${i + 1} rep=$r off_ms=$offTime on_ms=$onTime")
          if (off != on) {
            differ++
            Log.i(tag, "draft=$draft text=${i + 1} rep=$r DIFFERS\n  off: $off\n  on:  $on")
          }
        }
      }
      Log.i(
        tag,
        "SUMMARY draft=$draft calls=${texts.size * reps} off_ms=$offMs on_ms=$onMs differ=$differ",
      )
    }
  }
}
