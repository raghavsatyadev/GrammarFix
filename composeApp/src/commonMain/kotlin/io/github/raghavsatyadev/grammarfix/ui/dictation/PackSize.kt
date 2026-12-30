package io.github.raghavsatyadev.grammarfix.ui.dictation

import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguagePack
import io.github.raghavsatyadev.grammarfix.engine.dictation.VoiceDictationEngine

/** Download size of the pack's speech model, rounded for display. */
internal fun TinyAsrLanguagePack.approximateMegabytes(): Int = megabytes(file.downloadBytes)

/** Download size of a Kirinki model, rounded for display. */
internal fun VoiceDictationEngine.approximateMegabytes(): Int = megabytes(downloadBytes)

private fun megabytes(bytes: Long): Int = ((bytes + 500_000) / 1_000_000).toInt()
