package io.github.raghavsatyadev.grammarfix.engine

import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import java.io.File
import java.io.FileOutputStream

actual fun modelStorageDir(): String {
  val dir = File(System.getProperty("user.home") ?: ".", ".grammarfix")
  if (!dir.exists()) dir.mkdirs()
  return dir.absolutePath
}

actual fun getModelFileSize(path: String): Long {
  val file = File(path)
  return if (file.exists()) file.length() else 0L
}

actual fun appendModelFileChunk(path: String, bytes: ByteArray, length: Int): Boolean {
  return try {
    val file = File(path)
    file.parentFile?.mkdirs()
    FileOutputStream(file, true).use { fos -> fos.write(bytes, 0, length) }
    true
  } catch (e: Exception) {
    e.printStackTrace()
    false
  }
}

actual fun truncateModelFile(path: String) {
  try {
    val file = File(path)
    file.parentFile?.mkdirs()
    FileOutputStream(file, false).use { /* opening without append empties the file */ }
  } catch (e: Exception) {
    e.printStackTrace()
  }
}

actual fun removeModelFile(path: String) {
  try {
    val file = File(path)
    if (file.exists()) {
      file.delete()
    }
  } catch (e: Exception) {
    e.printStackTrace()
  }
}

actual fun readSidecarText(path: String): String? =
  try {
    val file = File(path)
    if (file.exists()) file.readText() else null
  } catch (_: Exception) {
    null
  }

actual fun writeSidecarText(path: String, text: String) {
  try {
    val file = File(path)
    file.parentFile?.mkdirs()
    file.writeText(text)
  } catch (e: Exception) {
    DiagnosticsManager.recordNonFatal("ModelFileStorage", "Failed to write sidecar metadata", e)
  }
}

actual fun availableModelStorageBytes(): Long? {
  return try {
    val dir = File(modelStorageDir()).apply { mkdirs() }
    dir.usableSpace.takeIf { it > 0L }
  } catch (_: Exception) {
    null
  }
}
