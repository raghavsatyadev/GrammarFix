package io.github.raghavsatyadev.grammarfix.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import io.github.raghavsatyadev.grammarfix.MainActivity
import io.github.raghavsatyadev.grammarfix.R
import io.github.raghavsatyadev.grammarfix.engine.DownloadStatus
import io.github.raghavsatyadev.grammarfix.engine.ModelDownloader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class ModelDownloadForegroundService : Service() {

  private val modelDownloader: ModelDownloader by inject()
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
  private var startJob: Job? = null
  private var observerJob: Job? = null
  private var lastNotifyPct = -1
  private var lastNotifyMs = 0L

  override fun onCreate() {
    super.onCreate()
    createNotificationChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val action = intent?.action
    val url = intent?.getStringExtra(EXTRA_URL) ?: modelDownloader.defaultModelUrl

    when (action) {
      ACTION_START -> {
        startForeground(
          NOTIFICATION_ID,
          buildNotification(0, getString(R.string.notification_model_download_starting)),
        )
        startJob?.cancel()
        observerJob?.cancel()
        startJob = scope.launch {
          modelDownloader.startDownload(url)
          observeProgress()
        }
      }

      ACTION_PAUSE -> {
        startJob?.cancel()
        observerJob?.cancel()
        modelDownloader.pauseDownload()
        val pct = modelDownloader.progressState.value.progressPercentage.toInt().coerceIn(0, 100)
        notifyPausedAndStop(pct)
      }

      ACTION_STOP -> {
        startJob?.cancel()
        observerJob?.cancel()
        modelDownloader.cancelDownload()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
      }
    }

    return START_NOT_STICKY
  }

  override fun onTimeout(startId: Int, fgsType: Int) {
    startJob?.cancel()
    observerJob?.cancel()
    modelDownloader.pauseDownload()
    val pct = modelDownloader.progressState.value.progressPercentage.toInt().coerceIn(0, 100)
    notifyPausedAndStop(pct)
  }

  private fun notifyPausedAndStop(pct: Int) {
    val notification =
      buildNotification(
        pct,
        getString(R.string.notification_model_download_paused),
        ongoing = false,
      )
    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.notify(NOTIFICATION_ID, notification)
    stopForeground(STOP_FOREGROUND_DETACH)
    stopSelf()
  }

  private fun observeProgress() {
    observerJob?.cancel()
    observerJob = scope.launch {
      modelDownloader.progressState.collect { progress ->
        when (progress.status) {
          DownloadStatus.DOWNLOADING -> {
            val pct = progress.progressPercentage.toInt().coerceIn(0, 100)
            val nowMs = System.currentTimeMillis()
            if (pct == lastNotifyPct && nowMs - lastNotifyMs < 1_000L) return@collect
            if (pct != 100 && nowMs - lastNotifyMs < 500L) return@collect
            lastNotifyPct = pct
            lastNotifyMs = nowMs
            val speed = progress.speedKbps / 1024f
            val text = getString(R.string.notification_model_download_progress, pct, speed)
            val notification = buildNotification(pct, text)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, notification)
          }

          DownloadStatus.PAUSED -> {
            val pct = progress.progressPercentage.toInt().coerceIn(0, 100)
            notifyPausedAndStop(pct)
          }

          DownloadStatus.COMPLETED -> {
            val notification =
              buildNotification(
                100,
                getString(R.string.notification_model_download_completed),
                ongoing = false,
              )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, notification)
            stopForeground(STOP_FOREGROUND_DETACH)
            stopSelf()
          }

          DownloadStatus.ERROR -> {
            val errorDetail =
              progress.errorMessage ?: getString(R.string.notification_unknown_error)
            val notification =
              buildNotification(
                0,
                getString(R.string.notification_model_download_error, errorDetail),
                ongoing = false,
              )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, notification)
            stopForeground(STOP_FOREGROUND_DETACH)
            stopSelf()
          }

          else -> {}
        }
      }
    }
  }

  private fun buildNotification(
    progress: Int,
    title: String,
    ongoing: Boolean = true,
  ): Notification {
    val openAppIntent =
      Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    val openPendingIntent =
      PendingIntent.getActivity(
        this,
        2,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setContentTitle(getString(R.string.notification_model_download_title))
      .setContentText(title)
      .setSmallIcon(R.drawable.ic_stat_grammarfix)
      .setProgress(100, progress, false)
      .setOngoing(ongoing)
      .setAutoCancel(!ongoing)
      .setContentIntent(openPendingIntent)
      .build()
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          getString(R.string.channel_model_download_name),
          NotificationManager.IMPORTANCE_LOW,
        )
      val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      manager.createNotificationChannel(channel)
    }
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onDestroy() {
    startJob?.cancel()
    observerJob?.cancel()
    scope.cancel()
    super.onDestroy()
  }

  companion object {
    const val CHANNEL_ID = "model_download_channel"
    const val NOTIFICATION_ID = 1002
    const val ACTION_START = "ACTION_START_MODEL_DOWNLOAD"
    const val ACTION_PAUSE = "ACTION_PAUSE_MODEL_DOWNLOAD"
    const val ACTION_STOP = "ACTION_STOP_MODEL_DOWNLOAD"
    const val EXTRA_URL = "EXTRA_MODEL_URL"

    fun startDownload(context: Context, url: String) {
      val intent =
        Intent(context, ModelDownloadForegroundService::class.java).apply {
          action = ACTION_START
          putExtra(EXTRA_URL, url)
        }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun pauseDownload(context: Context) {
      val intent =
        Intent(context, ModelDownloadForegroundService::class.java).apply {
          action = ACTION_PAUSE
        }
      context.startService(intent)
    }
  }
}
