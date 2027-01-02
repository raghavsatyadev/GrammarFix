@file:OptIn(ExperimentalForeignApi::class)

package io.github.raghavsatyadev.grammarfix.engine

import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileHandle
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSFileSystemFreeSize
import platform.Foundation.NSNumber
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.closeFile
import platform.Foundation.create
import platform.Foundation.fileHandleForWritingAtPath
import platform.Foundation.seekToEndOfFile
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeData
import platform.Foundation.writeToFile

actual fun modelStorageDir(): String {
  val paths = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
  return (paths.firstOrNull() as? String) ?: NSTemporaryDirectory()
}

actual fun getModelFileSize(path: String): Long {
  val fileManager = NSFileManager.defaultManager
  if (!fileManager.fileExistsAtPath(path)) return 0L
  val attributes = fileManager.attributesOfItemAtPath(path, error = null) ?: return 0L
  // NSFileSize arrives as an NSNumber, not a Kotlin Long.
  return (attributes[NSFileSize] as? NSNumber)?.longLongValue ?: 0L
}

actual fun appendModelFileChunk(path: String, bytes: ByteArray, length: Int): Boolean {
  if (length <= 0) return true
  val fileManager = NSFileManager.defaultManager
  if (!fileManager.fileExistsAtPath(path)) {
    fileManager.createFileAtPath(path, contents = null, attributes = null)
  }
  val handle = NSFileHandle.fileHandleForWritingAtPath(path) ?: return false
  try {
    handle.seekToEndOfFile()
    bytes.usePinned { pinned ->
      handle.writeData(NSData.create(bytes = pinned.addressOf(0), length = length.toULong()))
    }
  } finally {
    handle.closeFile()
  }
  return true
}

actual fun truncateModelFile(path: String) {
  val fileManager = NSFileManager.defaultManager
  if (fileManager.fileExistsAtPath(path)) {
    fileManager.removeItemAtPath(path, error = null)
  }
  fileManager.createFileAtPath(path, contents = null, attributes = null)
}

actual fun removeModelFile(path: String) {
  NSFileManager.defaultManager.removeItemAtPath(path, error = null)
}

actual fun readSidecarText(path: String): String? =
  if (NSFileManager.defaultManager.fileExistsAtPath(path)) {
    NSString.stringWithContentsOfFile(path, encoding = NSUTF8StringEncoding, error = null)
  } else {
    null
  }

actual fun writeSidecarText(path: String, text: String) {
  @Suppress("CAST_NEVER_SUCCEEDS")
  val ok =
    (text as NSString).writeToFile(
      path,
      atomically = true,
      encoding = NSUTF8StringEncoding,
      error = null,
    )
  if (!ok) {
    DiagnosticsManager.recordNonFatal(
      "ModelFileStorage",
      "Failed to write sidecar metadata on iOS",
    )
  }
}

actual fun availableModelStorageBytes(): Long? {
  val attrs =
    NSFileManager.defaultManager.attributesOfFileSystemForPath(modelStorageDir(), error = null)
      ?: return null
  return (attrs[NSFileSystemFreeSize] as? NSNumber)?.longLongValue?.takeIf { it > 0L }
}
