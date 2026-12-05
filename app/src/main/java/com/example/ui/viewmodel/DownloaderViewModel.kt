package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.download.MediaDownloader
import com.example.data.local.AppDatabase
import com.example.data.local.DownloadRecordEntity
import com.example.data.model.DownloadFormat
import com.example.data.model.DownloadStreamState
import com.example.data.model.TikTokMediaMetadata
import com.example.data.network.TikTokResolverService
import com.example.data.repository.DownloadRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AnalysisUiState {
  data object Idle : AnalysisUiState

  data object Loading : AnalysisUiState

  data class Ready(val metadata: TikTokMediaMetadata) : AnalysisUiState

  data class Error(val message: String) : AnalysisUiState
}

enum class HistoryFilter(val label: String) {
  ALL("All"),
  VIDEO("MP4 Video"),
  AUDIO("MP3 Audio"),
}

data class DownloaderUiState(
  val urlInput: String = "",
  val preferWatermarkFree: Boolean = true,
  val analysisState: AnalysisUiState = AnalysisUiState.Idle,
  val selectedFormat: DownloadFormat = DownloadFormat.MP4_HD,
  val downloadState: DownloadStreamState = DownloadStreamState.Idle,
  val isPreviewPlaying: Boolean = false,
  val activePreviewMediaUri: String? = null,
  val activePreviewTitle: String? = null,
  val activePreviewIsAudio: Boolean = false,
)

class DownloaderViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: DownloadRepository by lazy {
    val db = AppDatabase.getInstance(application)
    DownloadRepository(
      context = application.applicationContext,
      resolver = TikTokResolverService(),
      downloader = MediaDownloader(application.applicationContext),
      historyDao = db.downloadHistoryDao(),
    )
  }

  private val _uiState = MutableStateFlow(DownloaderUiState())
  val uiState: StateFlow<DownloaderUiState> = _uiState.asStateFlow()

  private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
  val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

  val filteredHistory: StateFlow<List<DownloadRecordEntity>> =
    combine(repository.history, _historyFilter) { items, filter ->
        when (filter) {
          HistoryFilter.ALL -> items
          HistoryFilter.VIDEO -> items.filter { it.format != DownloadFormat.MP3_AUDIO.name }
          HistoryFilter.AUDIO -> items.filter { it.format == DownloadFormat.MP3_AUDIO.name }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val totalSavedCount: StateFlow<Int> =
    repository.history
      .combine(MutableStateFlow(Unit)) { list, _ -> list.size }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

  private var analyzeJob: Job? = null
  private var downloadJob: Job? = null

  fun onUrlChanged(newValue: String) {
    _uiState.update { it.copy(urlInput = newValue) }
  }

  fun clearUrl() {
    analyzeJob?.cancel()
    _uiState.update {
      it.copy(
        urlInput = "",
        analysisState = AnalysisUiState.Idle,
        isPreviewPlaying = false,
        downloadState = DownloadStreamState.Idle,
      )
    }
  }

  fun onSharedTextReceived(sharedText: String) {
    val extracted = repository.extractTikTokUrl(sharedText) ?: sharedText.trim()
    if (extracted.isNotBlank()) {
      _uiState.update { it.copy(urlInput = extracted) }
      analyzeLink(autoDownloadBestHd = false)
    }
  }

  fun toggleWatermarkPreference() {
    _uiState.update { current ->
      val nextPrefer = !current.preferWatermarkFree
      val metadata = (current.analysisState as? AnalysisUiState.Ready)?.metadata
      val updatedFormat =
        if (metadata != null) {
          val available = metadata.availableFormats(nextPrefer)
          if (current.selectedFormat in available) current.selectedFormat
          else available.firstOrNull() ?: DownloadFormat.MP4_HD
        } else {
          current.selectedFormat
        }
      current.copy(preferWatermarkFree = nextPrefer, selectedFormat = updatedFormat)
    }
  }

  fun selectFormat(format: DownloadFormat) {
    _uiState.update { it.copy(selectedFormat = format) }
  }

  fun toggleInlinePreview(enable: Boolean) {
    _uiState.update { it.copy(isPreviewPlaying = enable) }
  }

  fun analyzeLink(autoDownloadBestHd: Boolean = false) {
    val raw = _uiState.value.urlInput.trim()
    if (raw.isBlank()) {
      _uiState.update {
        it.copy(analysisState = AnalysisUiState.Error("Paste a TikTok link to continue."))
      }
      return
    }

    analyzeJob?.cancel()
    analyzeJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            analysisState = AnalysisUiState.Loading,
            isPreviewPlaying = false,
            downloadState = DownloadStreamState.Idle,
          )
        }

        val result = repository.analyzeLink(raw)
        result
          .onSuccess { metadata ->
            val preferNoWm = _uiState.value.preferWatermarkFree
            val available = metadata.availableFormats(preferNoWm)
            val bestFormat = available.firstOrNull() ?: DownloadFormat.MP4_HD

            _uiState.update {
              it.copy(
                urlInput = metadata.sourceUrl,
                analysisState = AnalysisUiState.Ready(metadata),
                selectedFormat = bestFormat,
              )
            }

            if (autoDownloadBestHd) {
              startDownload(bestFormat)
            }
          }
          .onFailure { error ->
            _uiState.update {
              it.copy(
                analysisState =
                  AnalysisUiState.Error(
                    error.message ?: "Could not resolve video. Please verify the link."
                  )
              )
            }
          }
      }
  }

  fun startDownload(formatOverride: DownloadFormat? = null) {
    val readyState = _uiState.value.analysisState as? AnalysisUiState.Ready ?: return
    val metadata = readyState.metadata
    val format = formatOverride ?: _uiState.value.selectedFormat
    val preferNoWm = _uiState.value.preferWatermarkFree
    val threads =
      com.example.data.download.DownloadQueueManager.getInstance(getApplication())
        .effectiveThreadCount()

    downloadJob?.cancel()
    downloadJob =
      viewModelScope.launch {
        _uiState.update { it.copy(selectedFormat = format, isPreviewPlaying = false) }
        repository.download(metadata, format, preferNoWm, threads).collect { streamState ->
          _uiState.update { it.copy(downloadState = streamState) }
          if (streamState is DownloadStreamState.Completed) {
            val isWmFree =
              !format.isAudio &&
                preferNoWm &&
                format != DownloadFormat.MP4_WATERMARK &&
                metadata.isWatermarkFreeAvailable
            repository.saveToHistory(
              metadata = metadata,
              format = format,
              isWatermarkFree = isWmFree,
              mediaUri = streamState.mediaUri,
              fileName = streamState.fileName,
              fileSizeBytes = streamState.fileSizeBytes,
            )
          }
        }
      }
  }

  fun cancelDownload() {
    downloadJob?.cancel()
    _uiState.update { it.copy(downloadState = DownloadStreamState.Idle) }
  }

  fun resetDownloadState() {
    _uiState.update { it.copy(downloadState = DownloadStreamState.Idle) }
  }

  fun retryDownload() {
    startDownload(_uiState.value.selectedFormat)
  }

  fun setHistoryFilter(filter: HistoryFilter) {
    _historyFilter.value = filter
  }

  fun deleteHistoryItem(record: DownloadRecordEntity, deleteFromDevice: Boolean = false) {
    viewModelScope.launch { repository.deleteHistoryItem(record, deleteFromDevice) }
  }

  fun clearHistory() {
    viewModelScope.launch { repository.clearHistory() }
  }

  fun openVaultPlayer(record: DownloadRecordEntity) {
    _uiState.update {
      it.copy(
        activePreviewMediaUri = record.mediaUri,
        activePreviewTitle = record.title,
        activePreviewIsAudio = record.format == DownloadFormat.MP3_AUDIO.name,
      )
    }
  }

  fun closeVaultPlayer() {
    _uiState.update {
      it.copy(
        activePreviewMediaUri = null,
        activePreviewTitle = null,
        activePreviewIsAudio = false,
      )
    }
  }
}
