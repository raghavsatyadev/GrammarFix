package io.github.raghavsatyadev.grammarfix.engine

import grammarfix.composeapp.generated.resources.Res
import grammarfix.composeapp.generated.resources.error_download_failed
import grammarfix.composeapp.generated.resources.error_download_hint_not_found
import grammarfix.composeapp.generated.resources.error_download_hint_private
import grammarfix.composeapp.generated.resources.error_download_hint_range
import grammarfix.composeapp.generated.resources.error_download_http
import grammarfix.composeapp.generated.resources.error_download_incomplete
import grammarfix.composeapp.generated.resources.error_download_storage
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ModelDownloaderImpl(
  private val client: HttpClient = HttpClient {
    followRedirects = true
    install(HttpTimeout) {
      requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
      socketTimeoutMillis = SOCKET_TIMEOUT_MS
      connectTimeoutMillis = CONNECT_TIMEOUT_MS
    }
  }
) : ModelDownloader {

  @Serializable
  private data class DownloadMeta(
    val url: String,
    val etag: String? = null,
    val totalBytes: Long = 0L,
    val complete: Boolean = false,
  )

  private companion object {
    const val FALLBACK_TOTAL_BYTES = QWEN3_MODEL_BYTES
    const val READ_CHUNK_BYTES = 64 * 1024
    const val FLUSH_THRESHOLD_BYTES = 4 * 1024 * 1024
    const val SOCKET_TIMEOUT_MS = 60_000L
    const val CONNECT_TIMEOUT_MS = 30_000L
    const val SPEED_SAMPLE_SECONDS = 0.5f
    const val PROGRESS_EMIT_INTERVAL_MS = 125L

    val metaJson = Json { ignoreUnknownKeys = true }

    /** Extracts `<total>` from a `Content-Range: bytes .../<total>` header. */
    fun parseContentRangeTotal(header: String?): Long? {
      if (header.isNullOrBlank()) return null
      val slash = header.lastIndexOf('/')
      if (slash < 0 || slash + 1 >= header.length) return null
      return header.substring(slash + 1).trim().toLongOrNull()
    }
  }

  private val scope = CoroutineScope(Dispatchers.Default)
  private var downloadJob: Job? = null

  private val modelFilePath: String by lazy { defaultModelPath() }
  private val metaFilePath: String by lazy { "$modelFilePath.meta.json" }

  private val _progressState = MutableStateFlow(DownloadProgress())
  override val progressState: StateFlow<DownloadProgress> = _progressState.asStateFlow()

  private var currentPath: String? = null
  private var pendingRemoval: Job? = null
  private val startLock = Mutex()

  init {
    checkExistingModel()
  }

  private fun readMeta(): DownloadMeta? =
    readSidecarText(metaFilePath)?.let { raw ->
      runCatching { metaJson.decodeFromString<DownloadMeta>(raw) }.getOrNull()
    }

  private fun writeMeta(meta: DownloadMeta) {
    writeSidecarText(metaFilePath, metaJson.encodeToString(meta))
  }

  private fun checkExistingModel() {
    val size = getModelFileSize(modelFilePath)
    val meta = readMeta()
    val markedComplete =
      size > 0 && meta?.complete == true && (meta.totalBytes <= 0L || size == meta.totalBytes)
    when {
      // Complete custom models carry a sidecar marker; existing default models without a sidecar
      // stay recognized by size so they never require re-downloading.
      markedComplete || (meta == null && size >= QWEN3_MODEL_BYTES) -> {
        currentPath = modelFilePath
        _progressState.value =
          DownloadProgress(
            status = DownloadStatus.COMPLETED,
            downloadedBytes = size,
            totalBytes = size,
            progressPercentage = 100f,
            modelPath = currentPath,
          )
      }

      size > 0 -> {
        val total = meta?.totalBytes?.takeIf { it > 0L } ?: FALLBACK_TOTAL_BYTES
        _progressState.value =
          DownloadProgress(
            status = DownloadStatus.PAUSED,
            downloadedBytes = size,
            totalBytes = total,
            progressPercentage = (size.toFloat() / total.toFloat() * 100f).coerceIn(0f, 99f),
          )
      }
    }
  }

  override suspend fun startDownload(url: String) {
    startLock.withLock {
      if (_progressState.value.status == DownloadStatus.DOWNLOADING) return

      downloadJob?.cancelAndJoin()
      pendingRemoval?.join()

      val targetUrl = url.ifBlank { defaultModelUrl }

      _progressState.value =
        _progressState.value.copy(status = DownloadStatus.DOWNLOADING, errorMessage = null)

      downloadJob = scope.launch { runDownload(targetUrl) }
    }
  }

  private suspend fun runDownload(targetUrl: String) {
    var meta = readMeta()
    var resumeFrom = getModelFileSize(modelFilePath)
    if (resumeFrom > 0 && meta != null && meta.url != targetUrl) {
      // URL changed: never append bytes from a different URL onto an old partial file.
      truncateModelFile(modelFilePath)
      removeModelFile(metaFilePath)
      resumeFrom = 0L
      meta = null
    }

    try {
      client
        .prepareGet(targetUrl) {
          if (resumeFrom > 0) {
            header("Range", "bytes=$resumeFrom-")
            meta?.etag?.takeIf { it.isNotBlank() }?.let { header("If-Range", it) }
          }
        }
        .execute { response ->
          if (resumeFrom > 0 && response.status == HttpStatusCode.RequestedRangeNotSatisfiable) {
            val serverTotal = parseContentRangeTotal(response.headers["Content-Range"])
            val urlMatches = meta == null || meta.url == targetUrl
            if (serverTotal != null && serverTotal == resumeFrom && urlMatches) {
              writeMeta(
                DownloadMeta(
                  url = targetUrl,
                  etag = meta?.etag,
                  totalBytes = resumeFrom,
                  complete = true,
                )
              )
              currentPath = modelFilePath
              _progressState.value =
                _progressState.value.copy(
                  status = DownloadStatus.COMPLETED,
                  progressPercentage = 100f,
                  downloadedBytes = resumeFrom,
                  totalBytes = resumeFrom,
                  modelPath = currentPath,
                  errorMessage = null,
                )
            } else {
              // Local partial file does not match the server's file length; drop it so retry starts
              // cleanly instead of marking a corrupt file complete.
              truncateModelFile(modelFilePath)
              removeModelFile(metaFilePath)
              val base =
                resString(
                  Res.string.error_download_http,
                  "Download failed (HTTP ${response.status.value}).",
                  response.status.value,
                )
              failWith(base + explainStatus(response.status))
            }
            return@execute
          }
          if (!response.status.isSuccess()) {
            val base =
              resString(
                Res.string.error_download_http,
                "Download failed (HTTP ${response.status.value}).",
                response.status.value,
              )
            failWith(base + explainStatus(response.status))
            return@execute
          }

          val isPartial = response.status == HttpStatusCode.PartialContent
          val startAt =
            if (resumeFrom > 0 && !isPartial) {
              truncateModelFile(modelFilePath)
              0L
            } else {
              resumeFrom
            }

          val etag = response.headers["ETag"] ?: meta?.etag
          val bodyLength = response.contentLength() ?: 0L
          val totalBytes =
            if (bodyLength > 0) bodyLength + startAt
            else (meta?.totalBytes?.takeIf { it > 0L } ?: _progressState.value.totalBytes)

          writeMeta(
            DownloadMeta(url = targetUrl, etag = etag, totalBytes = totalBytes, complete = false)
          )
          streamToDisk(response.bodyAsChannel(), startAt, totalBytes, targetUrl, etag)
        }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      failWith(e.message ?: resString(Res.string.error_download_failed, "Download failed."))
    }
  }

  private suspend fun streamToDisk(
    channel: ByteReadChannel,
    startAt: Long,
    totalBytes: Long,
    targetUrl: String,
    etag: String?,
  ) {
    val readBuffer = ByteArray(READ_CHUNK_BYTES)
    val flushBuffer = ByteArray(FLUSH_THRESHOLD_BYTES)
    var pending = 0
    var writeFailed = false

    var downloaded = startAt
    val timeSource = kotlin.time.TimeSource.Monotonic
    var lastMark = timeSource.markNow()
    var lastBytes = startAt
    var lastEmit = timeSource.markNow()
    var speedKbps = _progressState.value.speedKbps

    fun flush() {
      if (pending > 0) {
        if (!appendModelFileChunk(modelFilePath, flushBuffer, pending)) writeFailed = true
        pending = 0
      }
    }

    try {
      while (!channel.isClosedForRead) {
        if (_progressState.value.status != DownloadStatus.DOWNLOADING) break

        val read = channel.readAvailable(readBuffer, 0, readBuffer.size)
        if (read <= 0) break

        if (pending + read > flushBuffer.size) flush()
        if (writeFailed) break
        readBuffer.copyInto(flushBuffer, pending, 0, read)
        pending += read
        downloaded += read

        val elapsedSec = lastMark.elapsedNow().inWholeMilliseconds / 1000f
        if (elapsedSec >= SPEED_SAMPLE_SECONDS) {
          speedKbps = ((downloaded - lastBytes).toFloat() / elapsedSec) / 1024f
          lastMark = timeSource.markNow()
          lastBytes = downloaded
        }

        if (lastEmit.elapsedNow().inWholeMilliseconds >= PROGRESS_EMIT_INTERVAL_MS) {
          lastEmit = timeSource.markNow()
          publishProgress(downloaded, totalBytes, speedKbps)
        }
      }
    } finally {
      flush()
      publishProgress(downloaded, totalBytes, speedKbps = 0f)
    }

    if (writeFailed) {
      failWith(
        resString(
          Res.string.error_download_storage,
          "Could not save the model file. Free up storage, then tap to resume.",
        )
      )
      return
    }

    if (downloaded >= totalBytes && totalBytes > 0) {
      writeMeta(
        DownloadMeta(url = targetUrl, etag = etag, totalBytes = downloaded, complete = true)
      )
      currentPath = modelFilePath
      _progressState.value =
        _progressState.value.copy(
          status = DownloadStatus.COMPLETED,
          progressPercentage = 100f,
          downloadedBytes = downloaded,
          totalBytes = totalBytes,
          modelPath = currentPath,
          errorMessage = null,
        )
    } else if (_progressState.value.status == DownloadStatus.DOWNLOADING) {
      failWith(
        resString(Res.string.error_download_incomplete, "Download stopped before finishing.")
      )
    }
  }

  private fun publishProgress(downloaded: Long, totalBytes: Long, speedKbps: Float) {
    _progressState.value =
      _progressState.value.copy(
        downloadedBytes = downloaded,
        totalBytes = totalBytes,
        progressPercentage =
          if (totalBytes > 0)
            (downloaded.toFloat() / totalBytes.toFloat() * 100f).coerceIn(0f, 100f)
          else 0f,
        speedKbps = speedKbps,
      )
  }

  private suspend fun explainStatus(status: HttpStatusCode): String =
    when (status.value) {
      401,
      403 ->
        " - " +
          resString(
            Res.string.error_download_hint_private,
            "The model repository is private, gated, or does not exist. Check the URL.",
          )
      404 ->
        " - " +
          resString(
            Res.string.error_download_hint_not_found,
            "No file at that URL. Check the repository and file name.",
          )
      416 ->
        " - " +
          resString(
            Res.string.error_download_hint_range,
            "The cached partial file no longer matches the server. Delete it and retry.",
          )
      else -> ""
    }

  private fun failWith(message: String) {
    _progressState.value =
      _progressState.value.copy(
        status = DownloadStatus.ERROR,
        errorMessage = message,
        speedKbps = 0f,
      )
  }

  override fun pauseDownload() {
    _progressState.value = _progressState.value.copy(status = DownloadStatus.PAUSED, speedKbps = 0f)
    downloadJob?.cancel()
  }

  override fun cancelDownload() {
    _progressState.value = _progressState.value.copy(status = DownloadStatus.NOT_DOWNLOADED)
    val job = downloadJob
    if (job == null || job.isCompleted) {
      removeModelFile(modelFilePath)
      removeModelFile(metaFilePath)
    } else {
      job.cancel()
      pendingRemoval = scope.launch {
        job.join()
        removeModelFile(modelFilePath)
        removeModelFile(metaFilePath)
      }
    }
    _progressState.value =
      DownloadProgress(
        status = DownloadStatus.NOT_DOWNLOADED,
        downloadedBytes = 0L,
        progressPercentage = 0f,
      )
  }

  override fun deleteModel() {
    cancelDownload()
    currentPath = null
  }

  override fun getModelPath(): String? = currentPath
}
