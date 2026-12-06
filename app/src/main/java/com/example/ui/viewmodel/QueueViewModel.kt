package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.download.DownloadQueueManager
import com.example.data.download.QueueSettings
import com.example.data.local.DownloadTaskEntity
import com.example.data.model.BulkImportReport
import com.example.data.model.DownloadFormat
import com.example.data.model.QueueFilter
import com.example.data.model.QueueMetrics
import com.example.data.model.QueueTaskStatus
import com.example.data.network.NetworkSnapshot
import com.example.data.settings.AppSettingsRepository
import com.example.util.BulkUrlParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QueueUiExtras(
  val selectedFilter: QueueFilter = QueueFilter.ALL,
  val bulkInputText: String = "",
  val bulkFormat: DownloadFormat = DownloadFormat.MP4_1080P,
  val preferWatermarkFree: Boolean = true,
  val isImporting: Boolean = false,
  val lastImportReport: BulkImportReport? = null,
  val importError: String? = null,
)

class QueueViewModel(application: Application) : AndroidViewModel(application) {
  private val queueManager = DownloadQueueManager.getInstance(application)
  private val settingsRepo = AppSettingsRepository(application)

  private val _extras = MutableStateFlow(QueueUiExtras())
  val extras: StateFlow<QueueUiExtras> = _extras.asStateFlow()

  val settings: StateFlow<QueueSettings> = queueManager.settings
  val metrics: StateFlow<QueueMetrics> = queueManager.queueMetrics
  val networkState: StateFlow<NetworkSnapshot> = queueManager.networkState

  val filteredTasks: StateFlow<List<DownloadTaskEntity>> =
    combine(queueManager.queueTasks, _extras) { tasks, ex ->
        when (ex.selectedFilter) {
          QueueFilter.ALL -> tasks
          QueueFilter.ACTIVE ->
            tasks.filter {
              it.statusEnum == QueueTaskStatus.QUEUED ||
                it.statusEnum == QueueTaskStatus.RESOLVING ||
                it.statusEnum == QueueTaskStatus.DOWNLOADING ||
                it.statusEnum == QueueTaskStatus.SAVING
            }
          QueueFilter.PAUSED -> tasks.filter { it.statusEnum == QueueTaskStatus.PAUSED }
          QueueFilter.COMPLETED -> tasks.filter { it.statusEnum == QueueTaskStatus.COMPLETED }
          QueueFilter.FAILED -> tasks.filter { it.statusEnum == QueueTaskStatus.FAILED }
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  fun selectFilter(filter: QueueFilter) {
    _extras.update { it.copy(selectedFilter = filter) }
  }

  fun updateBulkInputText(text: String) {
    _extras.update { it.copy(bulkInputText = text, importError = null) }
  }

  fun selectBulkFormat(format: DownloadFormat) {
    _extras.update { it.copy(bulkFormat = format) }
  }

  fun toggleBulkWatermarkFree() {
    _extras.update { it.copy(preferWatermarkFree = !it.preferWatermarkFree) }
  }

  fun clearImportFeedback() {
    _extras.update { it.copy(lastImportReport = null, importError = null) }
  }

  fun enqueueFromBulkText(autoStart: Boolean = true, onComplete: () -> Unit = {}) {
    val current = _extras.value
    if (current.bulkInputText.isBlank()) {
      _extras.update { it.copy(importError = "Paste one or more video URLs first.") }
      return
    }
    viewModelScope.launch {
      _extras.update { it.copy(isImporting = true, importError = null) }
      val parsed =
        withContext(Dispatchers.Default) {
          BulkUrlParser.parseFromText(current.bulkInputText, current.bulkFormat.name)
        }
      if (parsed.validUrls.isEmpty()) {
        _extras.update {
          it.copy(
            isImporting = false,
            importError = "No valid video URLs detected in pasted text.",
          )
        }
        return@launch
      }
      val report =
        queueManager.enqueueBulk(
          parsed = parsed,
          format = current.bulkFormat,
          preferWatermarkFree = current.preferWatermarkFree,
          autoStart = autoStart,
        )
      _extras.update {
        it.copy(
          isImporting = false,
          bulkInputText = "",
          lastImportReport = report,
          importError = null,
        )
      }
      onComplete()
    }
  }

  fun importFromTxtFile(uri: Uri, autoStart: Boolean = true, onComplete: () -> Unit = {}) {
    val current = _extras.value
    viewModelScope.launch {
      _extras.update { it.copy(isImporting = true, importError = null) }
      val parsedResult =
        withContext(Dispatchers.IO) {
          runCatching {
            val stream =
              getApplication<Application>().contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Unable to read selected TXT file.")
            stream.use { BulkUrlParser.parseFromStream(it, current.bulkFormat.name) }
          }
        }

      parsedResult
        .onSuccess { parsed ->
          if (parsed.validUrls.isEmpty()) {
            _extras.update {
              it.copy(
                isImporting = false,
                importError = "No valid video URLs found in the selected TXT file.",
              )
            }
            return@onSuccess
          }
          val report =
            queueManager.enqueueBulk(
              parsed = parsed,
              format = current.bulkFormat,
              preferWatermarkFree = current.preferWatermarkFree,
              autoStart = autoStart,
            )
          _extras.update {
            it.copy(isImporting = false, lastImportReport = report, importError = null)
          }
          onComplete()
        }
        .onFailure { err ->
          _extras.update {
            it.copy(
              isImporting = false,
              importError = err.message ?: "Failed to import TXT file.",
            )
          }
        }
    }
  }

  fun startOrResumeQueue() = queueManager.startQueue()

  fun pauseAll() = queueManager.pauseAll()

  fun pauseTask(taskId: Long) = queueManager.pauseTask(taskId)

  fun resumeTask(taskId: Long) = queueManager.resumeTask(taskId)

  fun retryTask(taskId: Long) = queueManager.retryTask(taskId)

  fun retryAllFailed() = queueManager.retryAllFailed()

  fun cancelTask(taskId: Long) = queueManager.cancelTask(taskId)

  fun clearFinished() = queueManager.clearFinished()

  fun clearAll() = queueManager.clearAll()

  fun setAutoOptimizeNetwork(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setAutoOptimizeNetwork(enabled) }
  }

  fun setManualConcurrency(limit: Int) {
    viewModelScope.launch { settingsRepo.setManualConcurrency(limit) }
  }

  fun setSpeedBoostThreads(threads: Int) {
    viewModelScope.launch { settingsRepo.setSpeedBoostThreads(threads) }
  }

  fun setWifiOnly(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setWifiOnly(enabled) }
  }

  fun setAutoRetry(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setAutoRetryFailed(enabled) }
  }
}
