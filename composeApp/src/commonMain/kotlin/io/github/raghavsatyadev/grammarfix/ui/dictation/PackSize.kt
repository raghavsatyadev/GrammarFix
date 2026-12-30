package io.github.raghavsatyadev.grammarfix.ui.dictation

import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrLanguagePack

/** Download size of the pack's speech model, rounded for display. */
internal fun TinyAsrLanguagePack.approximateMegabytes(): Int =
  ((file.downloadBytes + 500_000) / 1_000_000).toInt()
