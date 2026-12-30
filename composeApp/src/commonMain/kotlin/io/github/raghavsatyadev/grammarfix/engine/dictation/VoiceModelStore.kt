package io.github.raghavsatyadev.grammarfix.engine.dictation

import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrModelStore

/**
 * The app-private speech model store, or null where there is none (iOS, or a host run with no
 * Android context, such as screenshot tests).
 */
expect fun createVoiceModelStore(): TinyAsrModelStore?
