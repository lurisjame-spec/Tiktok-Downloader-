package com.example.data.download

import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.AppDatabase
import com.example.data.local.DownloadRecordEntity
import com.example.data.local.DownloadTaskEntity
import com.example.data.model.BulkImportReport
import com.example.data.model.DownloadFormat
import com.example.data.model.DownloadStreamState
import com.example.data.model.QueueMetrics
import com.example.data.model.QueueTaskStatus
import com.example.data.network.NetworkMonitor
import com.example.data.network.NetworkSnapshot
import com.example.data.network.UniversalMediaResolver
import com.example.data.settings.AppSettingsRepository
import com.example.data.settings.DownloadLocation
import com.example.service.DownloadQueueService
import com.example.util.BulkUrlParser
import com.example.util.ParsedBulkUrls
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class QueueSettings(
  val autoOptimizeNetwork: Boolean = true,
  val manualMaxConcurrency: Int = 3,
  val speedBoostThreads: Int = 4,
  val wifiOnly: Boolean = false,
  val autoRetryFailed: Boolean = true,
  val notificationsEnabled: Boolean = true,
  val downloadLocation: DownloadLocation = DownloadLocation.MOVIES_MUSIC,
)

class DownloadQueueManager private constructor(private val appContext: Context) {

  companion object {
    @Volatile private var instance: DownloadQueueManager? = null

    fun getInstance(context: Context): DownloadQueueManager {
      return instance
        ?: synchronized(this) {
          instance ?: DownloadQueueManager(context.applicationContext).also { instance = it }
        }
    }
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val db = AppDatabase.getInstance(appContext)
  private val taskDao = db.downloadTaskDao()
  private val historyDao = db.downloadHistoryDao()
  private val resolver = UniversalMediaResolver()
  private val downloader = MediaDownloader(appContext)
  private val settingsRepo = AppSettingsRepository(appContext)
  val networkMonitor = NetworkMonitor(appContext)

  private val _settings = MutableStateFlow(QueueSettings())
  val settings: StateFlow<QueueSettings> = _settings.asStateFlow()

  private val _isQueueRunning = MutableStateFlow(false)
  val isQueueRunning: StateFlow<Boolean> = _isQueueRunning.asStateFlow()

  val queueTasks: Flow<List<DownloadTaskEntity>> = taskDao.observeAll()

  val networkState: StateFlow<NetworkSnapshot> = networkMonitor.networkState

  val queueMetrics: StateFlow<QueueMetrics> =
    combine(taskDao.observeAll(), _isQueueRunning) { tasks, running ->
        if (tasks.isEmpty()) {
          QueueMetrics(isRunning = running)
        } else {
          var queued = 0
          var active = 0
          var paused = 0
          var completed = 0
          var failed = 0
          var speedSum = 0L
          var progressSum = 0f

          for (t in tasks) {
            when (t.statusEnum) {
              QueueTaskStatus.QUEUED -> queued++
              QueueTaskStatus.RESOLVING,
              QueueTaskStatus.DOWNLOADING,
              QueueTaskStatus.SAVING -> {
                active++
                speedSum += t.speedBytesPerSec
                progressSum += t.progress
              }
              QueueTaskStatus.PAUSED -> {
                paused++
                progressSum += t.progress
              }
              QueueTaskStatus.COMPLETED -> {
                completed++
                progressSum += 1f
              }
              QueueTaskStatus.FAILED -> failed++
              QueueTaskStatus.CANCELLED -> Unit
            }
          }

          val countable = tasks.count { it.statusEnum != QueueTaskStatus.CANCELLED }.coerceAtLeast(1)
          QueueMetrics(
            totalCount = tasks.size,
            queuedCount = queued,
            activeCount = active,
            pausedCount = paused,
            completedCount = completed,
            failedCount = failed,
            combinedSpeedBytesPerSec = speedSum,
            overallProgress = (progressSum / countable.toFloat()).coerceIn(0f, 1f),
            isRunning = running || active > 0,
          )
        }
      }
      .stateIn(scope, SharingStarted.WhileSubscribed(5000), QueueMetrics())

  private val activeJobs = ConcurrentHashMap<Long, Job>()
  private val preResolvedMetadata = ConcurrentHashMap<Long, com.example.data.model.TikTokMediaMetadata>()
  private val pausedByUser = ConcurrentHashMap.newKeySet<Long>()
  private val cancelledByUser = ConcurrentHashMap.newKeySet<Long>()
  private val dispatchMutex = Mutex()
  private var dispatcherJob: Job? = null

  init {
    scope.launch {
      // Recover gracefully if process was killed mid-download
      runCatching { taskDao.requeueInterruptedTasks() }
    }
    scope.launch {
      settingsRepo.settings.collect { appSet ->
        _settings.value =
          QueueSettings(
            autoOptimizeNetwork = appSet.autoOptimizeNetwork,
            manualMaxConcurrency = appSet.manualConcurrency,
            speedBoostThreads = appSet.speedBoostThreads,
            wifiOnly = appSet.wifiOnly,
            autoRetryFailed = appSet.autoRetryFailed,
            notificationsEnabled = appSet.notificationsEnabled,
            downloadLocation = appSet.downloadLocation,
          )
        if (_isQueueRunning.value) {
          scheduleWorkers()
        }
      }
    }
    scope.launch {
      networkMonitor.networkState.collect { snap ->
        if (_isQueueRunning.value && snap.isConnected) {
          scheduleWorkers()
        }
      }
    }
  }

  fun updateSettings(transform: (QueueSettings) -> QueueSettings) {
    _settings.update(transform)
    if (_isQueueRunning.value) {
      scheduleWorkers()
    }
  }

  fun effectiveConcurrency(): Int {
    val currentSettings = _settings.value
    val net = networkMonitor.refresh()
    if (!net.isConnected) return 0
    if (currentSettings.wifiOnly && net.isMetered) return 0
    return if (currentSettings.autoOptimizeNetwork) {
      net.recommendedParallelDownloads.coerceIn(1, 6)
    } else {
      currentSettings.manualMaxConcurrency.coerceIn(1, 6)
    }
  }

  fun effectiveThreadCount(): Int {
    val currentSettings = _settings.value
    val net = networkMonitor.networkState.value
    return if (currentSettings.autoOptimizeNetwork) {
      net.recommendedThreadsPerDownload.coerceIn(1, 4)
    } else {
      currentSettings.speedBoostThreads.coerceIn(1, 4)
    }
  }

  suspend fun enqueueBulk(
    parsed: ParsedBulkUrls,
    format: DownloadFormat,
    preferWatermarkFree: Boolean,
    autoStart: Boolean = true,
  ): BulkImportReport {
    val existingQueueKeys = taskDao.getAllCanonicalKeys().toHashSet()
    val existingHistory = historyDao.observeAll().first()
    val existingHistoryKeys =
      existingHistory.map { "${"tt_${it.videoId}"}__${it.format}" }.toHashSet()

    val newEntities = ArrayList<DownloadTaskEntity>(parsed.validUrls.size)
    var duplicateCount = parsed.duplicateInBatchCount
    val now = System.currentTimeMillis()

    parsed.validUrls.forEachIndexed { index, (key, url) ->
      if (existingQueueKeys.contains(key) || existingHistoryKeys.contains(key)) {
        duplicateCount++
      } else {
        existingQueueKeys.add(key)
        newEntities.add(
          DownloadTaskEntity(
            canonicalKey = key,
            sourceUrl = url,
            title = "Queued Link #${index + 1}",
            format = format.name,
            preferWatermarkFree = preferWatermarkFree,
            status = QueueTaskStatus.QUEUED.name,
            createdAt = now + index,
            updatedAt = now,
          )
        )
      }
    }

    var insertedCount = 0
    // Insert in chunks of 100 to avoid SQLite bind-parameter limits on 500+ links
    for (chunk in newEntities.chunked(100)) {
      val rowIds = taskDao.insertIgnore(chunk)
      insertedCount += rowIds.count { it != -1L }
    }

    if (autoStart && insertedCount > 0) {
      startQueue()
    }

    return BulkImportReport(
      totalScanned = parsed.totalTokensScanned,
      validFound = parsed.validUrls.size,
      addedCount = insertedCount,
      duplicateSkipped = duplicateCount,
      invalidSkipped = parsed.invalidCount,
    )
  }

  suspend fun enqueueSingleIfNotDuplicate(
    url: String,
    format: DownloadFormat,
    preferWatermarkFree: Boolean,
  ): Boolean {
    val cleanUrl = BulkUrlParser.normalizeUrl(url)
    val key = BulkUrlParser.canonicalKeyFor(cleanUrl, format.name)
    val insertedId =
      taskDao.insertIgnoreSingle(
        DownloadTaskEntity(
          canonicalKey = key,
          sourceUrl = cleanUrl,
          title = "Queued Download",
          format = format.name,
          preferWatermarkFree = preferWatermarkFree,
          status = QueueTaskStatus.QUEUED.name,
        )
      )
    if (insertedId != -1L) {
      startQueue()
      return true
    }
    return false
  }

  suspend fun enqueueResolvedMetadata(
    metadata: com.example.data.model.TikTokMediaMetadata,
    format: DownloadFormat,
    preferWatermarkFree: Boolean,
  ): Boolean {
    val key = "${metadata.platform.name.lowercase()}_${metadata.videoId}__${format.name}__${System.currentTimeMillis() / 60000}"
    val insertedId =
      taskDao.insertIgnoreSingle(
        DownloadTaskEntity(
          canonicalKey = key,
          sourceUrl = metadata.sourceUrl,
          title = metadata.title,
          authorHandle = metadata.authorHandle,
          coverUrl = metadata.coverUrl,
          format = format.name,
          preferWatermarkFree = preferWatermarkFree,
          totalBytes = metadata.estimatedSizeFor(format),
          status = QueueTaskStatus.QUEUED.name,
        )
      )
    if (insertedId != -1L) {
      preResolvedMetadata[insertedId] = metadata
      startQueue()
      return true
    }
    return false
  }

  fun startQueue() {
    scope.launch {
      taskDao.resumeAllPaused()
      _isQueueRunning.value = true
      ensureForegroundServiceStarted()
      scheduleWorkers()
    }
  }

  fun pauseAll() {
    _isQueueRunning.value = false
    scope.launch {
      val runningIds = activeJobs.keys.toList()
      pausedByUser.addAll(runningIds)
      activeJobs.values.forEach { it.cancel() }
      activeJobs.clear()
      taskDao.pauseAllActiveAndQueued()
      stopForegroundServiceIfIdle()
    }
  }

  fun pauseTask(taskId: Long) {
    scope.launch {
      pausedByUser.add(taskId)
      activeJobs.remove(taskId)?.cancel()
      taskDao.updateStatus(taskId, QueueTaskStatus.PAUSED.name)
      checkQueueCompletion()
    }
  }

  fun resumeTask(taskId: Long) {
    scope.launch {
      pausedByUser.remove(taskId)
      cancelledByUser.remove(taskId)
      taskDao.updateStatus(taskId, QueueTaskStatus.QUEUED.name, errorMessage = null)
      _isQueueRunning.value = true
      ensureForegroundServiceStarted()
      scheduleWorkers()
    }
  }

  fun retryTask(taskId: Long) {
    scope.launch {
      pausedByUser.remove(taskId)
      cancelledByUser.remove(taskId)
      taskDao.markRetryOrFailed(
        id = taskId,
        status = QueueTaskStatus.QUEUED.name,
        retryCount = 0,
        errorMessage = null,
      )
      _isQueueRunning.value = true
      ensureForegroundServiceStarted()
      scheduleWorkers()
    }
  }

  fun retryAllFailed() {
    scope.launch {
      taskDao.retryAllFailed()
      _isQueueRunning.value = true
      ensureForegroundServiceStarted()
      scheduleWorkers()
    }
  }

  fun cancelTask(taskId: Long) {
    scope.launch {
      cancelledByUser.add(taskId)
      activeJobs.remove(taskId)?.cancel()
      val existing = taskDao.getById(taskId)
      existing?.tempFilePath?.let { path ->
        runCatching { File(path).delete() }
      }
      taskDao.deleteById(taskId)
      checkQueueCompletion()
    }
  }

  fun clearFinished() {
    scope.launch { taskDao.clearFinished() }
  }

  fun clearAll() {
    _isQueueRunning.value = false
    scope.launch {
      val ids = activeJobs.keys.toList()
      cancelledByUser.addAll(ids)
      activeJobs.values.forEach { it.cancel() }
      activeJobs.clear()
      taskDao.clearAll()
      stopForegroundServiceIfIdle()
    }
  }

  private fun scheduleWorkers() {
    dispatcherJob?.cancel()
    dispatcherJob =
      scope.launch {
        dispatchMutex.withLock {
          if (!_isQueueRunning.value) return@withLock

          val limit = effectiveConcurrency()
          if (limit <= 0) {
            return@withLock
          }

          val openSlots = (limit - activeJobs.size).coerceAtLeast(0)
          if (openSlots > 0) {
            val batch = taskDao.getNextQueuedBatch(openSlots)
            for (task in batch) {
              if (activeJobs.containsKey(task.id)) continue
              pausedByUser.remove(task.id)
              cancelledByUser.remove(task.id)
              val job = launchTaskWorker(task)
              activeJobs[task.id] = job
            }
          }

          checkQueueCompletion()
        }
      }
  }

  private fun launchTaskWorker(task: DownloadTaskEntity): Job {
    return scope.launch {
      try {
        taskDao.updateStatus(task.id, QueueTaskStatus.RESOLVING.name, errorMessage = null)

        val cachedMeta = preResolvedMetadata.remove(task.id)
        val metadata =
          if (cachedMeta != null) {
            cachedMeta
          } else {
            val metaResult = resolver.resolve(task.sourceUrl)
            metaResult.getOrElse { err ->
              handleTaskFailure(task, err.message ?: "Unable to resolve media link.")
              return@launch
            }
          }

        val format = task.formatEnum
        val estSize = metadata.estimatedSizeFor(format)
        taskDao.updateResolvedMetadata(
          id = task.id,
          title = metadata.title,
          authorHandle = metadata.authorHandle,
          coverUrl = metadata.coverUrl,
          totalBytes = estSize,
        )

        val partPath =
          task.tempFilePath
            ?: downloader.partFilePathFor(metadata.videoId, format)
        val threads = effectiveThreadCount()

        downloader
          .downloadMedia(
            metadata = metadata,
            format = format,
            preferWatermarkFree = task.preferWatermarkFree,
            maxThreads = threads,
            resumeTempPath = partPath,
            preservePartOnCancel = true,
            downloadLocation = _settings.value.downloadLocation,
          )
          .collect { streamState ->
            when (streamState) {
              is DownloadStreamState.Downloading -> {
                taskDao.updateProgress(
                  id = task.id,
                  status = QueueTaskStatus.DOWNLOADING.name,
                  downloadedBytes = streamState.downloadedBytes,
                  totalBytes = streamState.totalBytes,
                  speedBytesPerSec = streamState.speedBytesPerSec,
                  progress = streamState.progress,
                  threadsUsed = streamState.threadsUsed,
                  tempFilePath = partPath,
                )
              }

              is DownloadStreamState.Saving -> {
                taskDao.updateStatus(task.id, QueueTaskStatus.SAVING.name)
              }

              is DownloadStreamState.Completed -> {
                taskDao.markCompleted(
                  id = task.id,
                  mediaUri = streamState.mediaUri,
                  fileName = streamState.fileName,
                  fileSizeBytes = streamState.fileSizeBytes,
                )
                val isWmFree =
                  !format.isAudio &&
                    task.preferWatermarkFree &&
                    format != DownloadFormat.MP4_WATERMARK &&
                    metadata.isWatermarkFreeAvailable
                historyDao.insert(
                  DownloadRecordEntity(
                    videoId = metadata.videoId,
                    sourceUrl = metadata.sourceUrl,
                    title = metadata.title,
                    authorName = metadata.authorName,
                    authorHandle = metadata.authorHandle,
                    coverUrl = metadata.coverUrl,
                    format = format.name,
                    isWatermarkFree = isWmFree,
                    fileSizeBytes = streamState.fileSizeBytes,
                    durationSeconds = metadata.durationSeconds,
                    mediaUri = streamState.mediaUri,
                    fileName = streamState.fileName,
                  )
                )
              }

              is DownloadStreamState.Failed -> {
                handleTaskFailure(task, streamState.message)
              }

              DownloadStreamState.Idle -> Unit
            }
          }
      } catch (_: CancellationException) {
        if (pausedByUser.remove(task.id)) {
          taskDao.updateStatus(task.id, QueueTaskStatus.PAUSED.name)
        } else if (cancelledByUser.remove(task.id)) {
          runCatching { task.tempFilePath?.let { File(it).delete() } }
        }
      } catch (e: Exception) {
        handleTaskFailure(task, e.message ?: "Unexpected download error.")
      } finally {
        activeJobs.remove(task.id)
        if (_isQueueRunning.value) {
          scheduleWorkers()
        }
      }
    }
  }

  private suspend fun handleTaskFailure(task: DownloadTaskEntity, reason: String) {
    val autoRetry = _settings.value.autoRetryFailed
    val latest = taskDao.getById(task.id) ?: return
    val nextRetry = latest.retryCount + 1

    if (autoRetry && nextRetry <= latest.maxRetries) {
      taskDao.markRetryOrFailed(
        id = latest.id,
        status = QueueTaskStatus.QUEUED.name,
        retryCount = nextRetry,
        errorMessage = "Retrying ($nextRetry/${latest.maxRetries}): $reason",
      )
      delay(1500L * (1 shl (nextRetry - 1)).coerceAtMost(4))
    } else {
      taskDao.markRetryOrFailed(
        id = latest.id,
        status = QueueTaskStatus.FAILED.name,
        retryCount = latest.retryCount,
        errorMessage = reason,
      )
    }
  }

  private suspend fun checkQueueCompletion() {
    val remaining = taskDao.getNextQueuedBatch(1)
    if (remaining.isEmpty() && activeJobs.isEmpty()) {
      _isQueueRunning.value = false
      stopForegroundServiceIfIdle()
    }
  }

  private fun ensureForegroundServiceStarted() {
    if (!_settings.value.notificationsEnabled) return
    try {
      val intent = Intent(appContext, DownloadQueueService::class.java).apply {
        action = DownloadQueueService.ACTION_START
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        appContext.startForegroundService(intent)
      } else {
        appContext.startService(intent)
      }
    } catch (_: Exception) {
      // In-process queue continues safely if FGS start is deferred by OS
    }
  }

  private fun stopForegroundServiceIfIdle() {
    try {
      val intent = Intent(appContext, DownloadQueueService::class.java).apply {
        action = DownloadQueueService.ACTION_STOP
      }
      appContext.startService(intent)
    } catch (_: Exception) {
      // Ignore if service is not running
    }
  }
}
