package com.raghavsatyadev.grammarfix.update

import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** A GitHub release that ships an APK. */
data class AppUpdate(val version: String, val apkUrl: String, val sizeBytes: Long)

/** The GitHub side of the self-updater: the latest release and its APK. */
internal object GitHubReleases {
  private const val LATEST_URL =
    "https://api.github.com/repos/raghavsatyadev/GrammarFix/releases/latest"
  private const val CONNECT_TIMEOUT_MS = 15_000
  private const val READ_TIMEOUT_MS = 30_000

  /** The latest published release, or null when it has no APK. Throws when it can't be read. */
  suspend fun latest(): AppUpdate? =
    withContext(Dispatchers.IO) {
      get(LATEST_URL) { connection ->
        parse(connection.inputStream.bufferedReader().use { it.readText() })
      }
    }

  private fun parse(body: String): AppUpdate? {
    val release = JSONObject(body)
    val assets = release.getJSONArray("assets")
    val apk =
      (0 until assets.length()).map(assets::getJSONObject).firstOrNull {
        it.getString("name").endsWith(".apk", ignoreCase = true)
      } ?: return null
    return AppUpdate(
      version = release.getString("tag_name").removePrefix("v"),
      apkUrl = apk.getString("browser_download_url"),
      sizeBytes = apk.getLong("size"),
    )
  }

  /** Compares dotted versions number by number, ignoring a "v" prefix and any "-suffix". */
  fun isNewer(candidate: String, current: String): Boolean {
    fun numbers(version: String) =
      version.removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
    val new = numbers(candidate)
    val old = numbers(current)
    for (i in 0 until maxOf(new.size, old.size)) {
      val a = new.getOrElse(i) { 0 }
      val b = old.getOrElse(i) { 0 }
      if (a != b) return a > b
    }
    return false
  }

  /** Downloads [update] to [target], which only appears once the whole file has arrived. */
  suspend fun download(update: AppUpdate, target: File, onProgress: (Float) -> Unit) =
    withContext(Dispatchers.IO) {
      target.parentFile?.mkdirs()
      target.delete()
      val part = File(target.path + ".part")
      get(update.apkUrl) { connection ->
        connection.inputStream.use { input ->
          part.outputStream().use { output ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0L
            var percent = 0L
            while (true) {
              val read = input.read(buffer)
              ensureActive()
              if (read < 0) break
              output.write(buffer, 0, read)
              total += read
              val now = if (update.sizeBytes > 0) total * 100 / update.sizeBytes else 0
              if (now != percent) {
                percent = now
                onProgress(now / 100f)
              }
            }
          }
        }
      }
      check(part.length() == update.sizeBytes) { "Incomplete download" }
      check(part.renameTo(target)) { "Couldn't save the download" }
    }

  private fun <T> get(url: String, read: (HttpURLConnection) -> T): T {
    require(url.startsWith("https://")) { "Not an https URL" }
    val connection = URI(url).toURL().openConnection() as HttpURLConnection
    try {
      connection.connectTimeout = CONNECT_TIMEOUT_MS
      connection.readTimeout = READ_TIMEOUT_MS
      connection.setRequestProperty("User-Agent", "GrammarFix")
      val code = connection.responseCode
      check(code == HttpURLConnection.HTTP_OK) { "HTTP $code" }
      return read(connection)
    } finally {
      connection.disconnect()
    }
  }
}
