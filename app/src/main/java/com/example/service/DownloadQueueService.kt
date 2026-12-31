package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.download.DownloadQueueManager
import com.example.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class DownloadQueueService : Service() {

  companion object {
    const val ACTION_START = "com.example.action.START_QUEUE"
    const val ACTION_PAUSE = "com.example.action.PAUSE_QUEUE"
    const val ACTION_STOP = "com.example.action.STOP_QUEUE"
    private const val CHANNEL_ID = "yodasave_downloads"
    private const val NOTIFICATION_ID = 6031
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var observerJob: Job? = null
  private var queueManager: DownloadQueueManager? = null
  private var isInForeground = false

  override fun onCreate() {
    super.onCreate()
    queueManager = runCatching { DownloadQueueManager.getInstance(applicationContext) }.getOrNull()
    createNotificationChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_PAUSE -> {
        queueManager?.pauseAll()
        stopSelfSafely()
      }
      ACTION_STOP -> {
        stopSelfSafely()
      }
      else -> {
        val started =
          startForegroundSafely(
            buildNotification(completed = 0, total = 0, active = 0, speed = 0L, progress = 0)
          )
        if (started) {
          observeQueueProgress()
        } else {
          // HyperOS / Android background restriction prevented FGS promotion; exit cleanly while in-process downloads continue.
          stopSelf()
        }
      }
    }
    return START_NOT_STICKY
  }

  override fun onTimeout(startId: Int) {
    queueManager?.pauseAll()
    stopSelfSafely()
  }

  override fun onTimeout(startId: Int, fgsType: Int) {
    // Android 15+/HyperOS 4 dataSync FGS timeout compliance: pause cleanly and stop immediately
    queueManager?.pauseAll()
    stopSelfSafely()
  }

  override fun onDestroy() {
    observerJob?.cancel()
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun observeQueueProgress() {
    if (observerJob?.isActive == true) return
    val manager = queueManager ?: return
    observerJob =
      serviceScope.launch {
        val notificationManager =
          runCatching { getSystemService(NOTIFICATION_SERVICE) as? NotificationManager }.getOrNull()
        while (true) {
          val metrics = manager.queueMetrics.value
          if (!metrics.isRunning && metrics.activeCount == 0 && metrics.queuedCount == 0) {
            stopSelfSafely()
            break
          }
          val pct = (metrics.overallProgress * 100).toInt().coerceIn(0, 100)
          val notif =
            buildNotification(
              completed = metrics.completedCount,
              total = metrics.totalCount,
              active = metrics.activeCount,
              speed = metrics.combinedSpeedBytesPerSec,
              progress = pct,
            )
          runCatching { notificationManager?.notify(NOTIFICATION_ID, notif) }
          delay(1000L)
        }
      }
  }

  private fun startForegroundSafely(notification: Notification): Boolean {
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        startForeground(
          NOTIFICATION_ID,
          notification,
          ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
      } else {
        startForeground(NOTIFICATION_ID, notification)
      }
      isInForeground = true
      true
    } catch (_: SecurityException) {
      isInForeground = false
      false
    } catch (_: IllegalStateException) {
      // Covers ForegroundServiceStartNotAllowedException on API 31+ / HyperOS 4
      isInForeground = false
      false
    } catch (_: Throwable) {
      isInForeground = false
      false
    }
  }

  private fun stopSelfSafely() {
    if (isInForeground) {
      runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
          stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
          @Suppress("DEPRECATION")
          stopForeground(true)
        }
      }
      isInForeground = false
    }
    runCatching { stopSelf() }
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      runCatching {
        val channel =
          NotificationChannel(
              CHANNEL_ID,
              "YodaSave Background Downloads",
              NotificationManager.IMPORTANCE_LOW,
            )
            .apply {
              description = "Shows real-time progress for active media downloads"
              setShowBadge(false)
            }
        val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
        nm?.createNotificationChannel(channel)
      }
    }
  }

  private fun buildNotification(
    completed: Int,
    total: Int,
    active: Int,
    speed: Long,
    progress: Int,
  ): Notification {
    val openIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val pauseIntent =
      PendingIntent.getService(
        this,
        1,
        Intent(this, DownloadQueueService::class.java).apply { action = ACTION_PAUSE },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val speedText = Formatters.formatSpeed(speed)
    val contentText =
      if (total > 0) "$completed/$total done · $active active · $speedText"
      else "Preparing download queue…"

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_download)
      .setContentTitle("YodaSave Downloads")
      .setContentText(contentText)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setProgress(100, progress, total == 0)
      .setContentIntent(openIntent)
      .addAction(0, "Pause All", pauseIntent)
      .build()
  }
}
