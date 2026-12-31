package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.download.DownloadQueueManager
import com.example.data.download.QueueSettings
import com.example.data.local.DownloadTaskEntity
import com.example.data.model.QueueFilter
import com.example.data.model.QueueMetrics
import com.example.data.model.QueueTaskStatus
import com.example.data.network.NetworkSnapshot
import com.example.data.settings.AppSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class QueueViewModel(application: Application) : AndroidViewModel(application) {
  private val queueManager = DownloadQueueManager.getInstance(application)
  private val settingsRepo = AppSettingsRepository(application)

  private val _selectedFilter = MutableStateFlow(QueueFilter.ALL)
  val selectedFilter: StateFlow<QueueFilter> = _selectedFilter.asStateFlow()

  val settings: StateFlow<QueueSettings> = queueManager.settings
  val metrics: StateFlow<QueueMetrics> = queueManager.queueMetrics
  val networkState: StateFlow<NetworkSnapshot> = queueManager.networkState

  val filteredTasks: StateFlow<List<DownloadTaskEntity>> =
    combine(queueManager.queueTasks, _selectedFilter) { tasks, filter ->
        when (filter) {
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
    _selectedFilter.update { filter }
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
