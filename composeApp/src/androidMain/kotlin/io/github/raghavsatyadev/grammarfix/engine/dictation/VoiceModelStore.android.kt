package io.github.raghavsatyadev.grammarfix.engine.dictation

import android.content.Context
import io.github.raghavsatyadev.appkit.tinyasr.AndroidTinyAsrModelStore
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrModelStore
import org.koin.mp.KoinPlatform

/** Models live in `noBackupFilesDir/tinyasr`, chosen by AppKit so they never reach backups. */
actual fun createVoiceModelStore(): TinyAsrModelStore? = runCatching {
  AndroidTinyAsrModelStore(KoinPlatform.getKoin().get<Context>())
}
  .getOrNull()
