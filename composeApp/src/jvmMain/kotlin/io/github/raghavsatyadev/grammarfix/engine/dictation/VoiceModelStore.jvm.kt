package io.github.raghavsatyadev.grammarfix.engine.dictation

import io.github.raghavsatyadev.appkit.tinyasr.JvmTinyAsrModelStore
import io.github.raghavsatyadev.appkit.tinyasr.TinyAsrModelStore
import io.github.raghavsatyadev.grammarfix.engine.modelStorageDir
import java.io.File

actual fun createVoiceModelStore(): TinyAsrModelStore? =
  JvmTinyAsrModelStore(File(modelStorageDir(), "tinyasr"))
