package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.download.DownloadQueueManager
import com.example.data.download.MediaDownloader
import com.example.data.local.AppDatabase
import com.example.data.local.BrowsingHistoryEntity
import com.example.data.local.DownloadRecordEntity
import com.example.data.model.DownloadFormat
import com.example.data.model.DownloadStreamState
import com.example.data.model.TikTokMediaMetadata
import com.example.data.model.TrendingVideoItem
import com.example.data.network.TikTokResolverService
import com.example.data.network.UniversalMediaResolver
import com.example.data.repository.DownloadRepository
import com.example.data.settings.AppSettingsRepository
import com.example.data.settings.DefaultResolution
import com.example.data.settings.DownloadLocation
import com.example.data.settings.UserAppSettings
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

  data class Error(val message: String, val sourceUrl: String = "") : AnalysisUiState
}

enum class HistoryFilter(val label: String) {
  ALL("All"),
  VIDEO("Video"),
  AUDIO("Audio"),
}

data class DownloaderUiState(
  val urlInput: String = "",
  val preferWatermarkFree: Boolean = true,
  val analysisState: AnalysisUiState = AnalysisUiState.Idle,
  val selectedFormat: DownloadFormat = DownloadFormat.MP4_1080P,
  val downloadState: DownloadStreamState = DownloadStreamState.Idle,
  val isPreviewPlaying: Boolean = false,
  val activePreviewMediaUri: String? = null,
  val activePreviewTitle: String? = null,
  val activePreviewIsAudio: Boolean = false,
  val activePreviewCoverUrl: String? = null,
  val activePreviewFormatLabel: String = "Media",
  val activePreviewMimeType: String = "video/mp4",
  val trendingVideos: List<TrendingVideoItem> = emptyList(),
  val isTrendingLoading: Boolean = false,
  val trendingError: String? = null,
  val searchResults: List<TrendingVideoItem> = emptyList(),
  val isSearching: Boolean = false,
  val searchQueryActive: Boolean = false,
  val browserTargetUrl: String? = null,
)

class DownloaderViewModel(application: Application) : AndroidViewModel(application) {

  private val db = AppDatabase.getInstance(application)
  private val settingsRepo = AppSettingsRepository(application)

  private val repository: DownloadRepository by lazy {
    DownloadRepository(
      context = application.applicationContext,
      resolver = UniversalMediaResolver(TikTokResolverService()),
      downloader = MediaDownloader(application.applicationContext),
      historyDao = db.downloadHistoryDao(),
      browsingHistoryDao = db.browsingHistoryDao(),
    )
  }

  val appSettings: StateFlow<UserAppSettings> =
    settingsRepo.settings.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = UserAppSettings(),
    )

  val browsingHistory: StateFlow<List<BrowsingHistoryEntity>> =
    repository.browsingHistory.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  private val _uiState = MutableStateFlow(DownloaderUiState())
  val uiState: StateFlow<DownloaderUiState> = _uiState.asStateFlow()

  private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
  val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

  val filteredHistory: StateFlow<List<DownloadRecordEntity>> =
    combine(repository.history, _historyFilter) { items, filter ->
        when (filter) {
          HistoryFilter.ALL -> items
          HistoryFilter.VIDEO ->
            items.filter {
              it.format != DownloadFormat.MP3_AUDIO.name &&
                it.format != DownloadFormat.M4A_AUDIO.name
            }
          HistoryFilter.AUDIO ->
            items.filter {
              it.format == DownloadFormat.MP3_AUDIO.name ||
                it.format == DownloadFormat.M4A_AUDIO.name
            }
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
  private var searchJob: Job? = null

  init {
    loadTrending()
  }

  fun loadTrending() {
    viewModelScope.launch {
      _uiState.update { it.copy(isTrendingLoading = true, trendingError = null) }
      repository
        .fetchTrending()
        .onSuccess { items ->
          _uiState.update {
            it.copy(trendingVideos = items, isTrendingLoading = false, trendingError = null)
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isTrendingLoading = false,
              trendingError = err.message ?: "Unable to fetch trending videos.",
            )
          }
        }
    }
  }

  fun onUrlChanged(newValue: String) {
    _uiState.update {
      if (newValue.isBlank()) {
        it.copy(urlInput = "", searchQueryActive = false, searchResults = emptyList())
      } else {
        it.copy(urlInput = newValue)
      }
    }
  }

  fun clearUrl() {
    analyzeJob?.cancel()
    searchJob?.cancel()
    _uiState.update {
      it.copy(
        urlInput = "",
        searchQueryActive = false,
        searchResults = emptyList(),
        isSearching = false,
      )
    }
  }

  fun submitSearchOrLink() {
    val raw = _uiState.value.urlInput.trim()
    if (raw.isBlank()) return
    val extractedUrl = repository.extractAnyUrl(raw)
    if (extractedUrl != null) {
      analyzeLink(rawInputOverride = extractedUrl, autoDownloadBestHd = false)
    } else {
      performVideoSearch(raw)
    }
  }

  private fun performVideoSearch(query: String) {
    searchJob?.cancel()
    searchJob =
      viewModelScope.launch {
        _uiState.update { it.copy(isSearching = true, searchQueryActive = true) }
        repository
          .searchVideos(query)
          .onSuccess { items ->
            _uiState.update { it.copy(isSearching = false, searchResults = items) }
          }
          .onFailure {
            _uiState.update { it.copy(isSearching = false, searchResults = emptyList()) }
          }
      }
  }

  fun onSharedTextReceived(sharedText: String) {
    val extracted = repository.extractAnyUrl(sharedText) ?: sharedText.trim()
    if (extracted.isNotBlank()) {
      _uiState.update { it.copy(urlInput = extracted) }
      analyzeLink(rawInputOverride = extracted, autoDownloadBestHd = false)
    }
  }

  fun openInBrowser(url: String) {
    _uiState.update { it.copy(browserTargetUrl = url) }
  }

  fun consumeBrowserTargetUrl() {
    _uiState.update { it.copy(browserTargetUrl = null) }
  }

  fun dismissDownloadSheet() {
    if (_uiState.value.downloadState !is DownloadStreamState.Downloading) {
      analyzeJob?.cancel()
      _uiState.update {
        it.copy(
          analysisState = AnalysisUiState.Idle,
          isPreviewPlaying = false,
          downloadState = DownloadStreamState.Idle,
        )
      }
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

  fun analyzeLink(rawInputOverride: String? = null, autoDownloadBestHd: Boolean = false) {
    val raw = (rawInputOverride ?: _uiState.value.urlInput).trim()
    if (raw.isBlank()) {
      _uiState.update {
        it.copy(analysisState = AnalysisUiState.Error("Paste a video link to continue."))
      }
      return
    }

    analyzeJob?.cancel()
    analyzeJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            urlInput = raw,
            analysisState = AnalysisUiState.Loading,
            isPreviewPlaying = false,
            downloadState = DownloadStreamState.Idle,
          )
        }

        val result = repository.analyzeLink(raw)
        result
          .onSuccess { metadata ->
            val preferNoWm = _uiState.value.preferWatermarkFree
            val preferredFormat =
              pickDefaultFormat(metadata, preferNoWm, appSettings.value.defaultResolution)

            _uiState.update {
              it.copy(
                urlInput = metadata.sourceUrl,
                analysisState = AnalysisUiState.Ready(metadata),
                selectedFormat = preferredFormat,
              )
            }

            if (autoDownloadBestHd) {
              startDownload(preferredFormat)
            }
          }
          .onFailure { error ->
            _uiState.update {
              it.copy(
                analysisState =
                  AnalysisUiState.Error(
                    message = error.message ?: "Could not resolve video. Try opening in Browser.",
                    sourceUrl = raw,
                  )
              )
            }
          }
      }
  }

  fun analyzeBrowserDetectedStreams(pageUrl: String, pageTitle: String, detectedUrls: List<String>) {
    val isYouTubeVideo = UniversalMediaResolver.extractYouTubeVideoId(pageUrl) != null
    if (detectedUrls.isEmpty() || isYouTubeVideo) {
      analyzeJob?.cancel()
      analyzeJob =
        viewModelScope.launch {
          _uiState.update {
            it.copy(
              urlInput = pageUrl,
              analysisState = AnalysisUiState.Loading,
              isPreviewPlaying = false,
              downloadState = DownloadStreamState.Idle,
            )
          }
          val directResult = repository.analyzeLink(pageUrl)
          val meta =
            directResult.getOrNull()
              ?: if (detectedUrls.isNotEmpty()) {
                val cleaned =
                  detectedUrls.map { url ->
                    if (url.contains("googlevideo.com") && url.contains("range=")) {
                      url.replace(Regex("""[?&]range=[^&]*"""), "")
                    } else url
                  }
                repository.buildFromBrowserStreams(pageUrl, pageTitle, cleaned)
              } else null

          if (meta != null) {
            val best =
              pickDefaultFormat(
                meta,
                _uiState.value.preferWatermarkFree,
                appSettings.value.defaultResolution,
              )
            _uiState.update {
              it.copy(
                analysisState = AnalysisUiState.Ready(meta),
                selectedFormat = best,
              )
            }
          } else {
            val errMsg =
              directResult.exceptionOrNull()?.message
                ?: "Could not detect playable stream on this page. Press play on the video and try again."
            _uiState.update {
              it.copy(
                analysisState = AnalysisUiState.Error(message = errMsg, sourceUrl = pageUrl)
              )
            }
          }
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
        val meta = repository.buildFromBrowserStreams(pageUrl, pageTitle, detectedUrls)
        val best = pickDefaultFormat(meta, _uiState.value.preferWatermarkFree, appSettings.value.defaultResolution)
        _uiState.update {
          it.copy(
            analysisState = AnalysisUiState.Ready(meta),
            selectedFormat = best,
          )
        }
      }
  }

  private fun pickDefaultFormat(
    metadata: TikTokMediaMetadata,
    preferNoWm: Boolean,
    defaultRes: DefaultResolution,
  ): DownloadFormat {
    val available = metadata.availableFormats(preferNoWm)
    val preferred =
      when (defaultRes) {
        DefaultResolution.BEST -> available.firstOrNull { !it.isAudio }
        DefaultResolution.UHD_4K -> available.firstOrNull { it == DownloadFormat.MP4_4K }
        DefaultResolution.QHD_2K -> available.firstOrNull { it == DownloadFormat.MP4_2K }
        DefaultResolution.FHD_1080P -> available.firstOrNull { it == DownloadFormat.MP4_1080P }
        DefaultResolution.HD_720P -> available.firstOrNull { it == DownloadFormat.MP4_HD }
        DefaultResolution.SD_480P -> available.firstOrNull { it == DownloadFormat.MP4_480P }
        DefaultResolution.SD_360P -> available.firstOrNull { it == DownloadFormat.MP4_SD }
      }
    return preferred ?: available.firstOrNull() ?: DownloadFormat.MP4_HD
  }

  fun startDownload(formatOverride: DownloadFormat? = null) {
    val readyState = _uiState.value.analysisState as? AnalysisUiState.Ready ?: return
    val metadata = readyState.metadata
    val format = formatOverride ?: _uiState.value.selectedFormat
    val preferNoWm = _uiState.value.preferWatermarkFree
    val threads = DownloadQueueManager.getInstance(getApplication()).effectiveThreadCount()
    val downloadLoc = appSettings.value.downloadLocation

    downloadJob?.cancel()
    downloadJob =
      viewModelScope.launch {
        _uiState.update { it.copy(selectedFormat = format, isPreviewPlaying = false) }
        repository
          .download(
            metadata = metadata,
            format = format,
            preferWatermarkFree = preferNoWm,
            maxThreads = threads,
            downloadLocation = downloadLoc,
          )
          .collect { streamState ->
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

  fun addToDownloadQueue(onResult: (Boolean) -> Unit) {
    val readyState = _uiState.value.analysisState as? AnalysisUiState.Ready ?: return
    val metadata = readyState.metadata
    val format = _uiState.value.selectedFormat
    val preferNoWm = _uiState.value.preferWatermarkFree
    viewModelScope.launch {
      val added =
        DownloadQueueManager.getInstance(getApplication())
          .enqueueResolvedMetadata(metadata, format, preferNoWm)
      onResult(added)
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
    val fmt = DownloadFormat.entries.firstOrNull { it.name == record.format } ?: DownloadFormat.MP4_HD
    _uiState.update {
      it.copy(
        activePreviewMediaUri = record.mediaUri,
        activePreviewTitle = record.title,
        activePreviewIsAudio = fmt.isAudio,
        activePreviewCoverUrl = record.coverUrl,
        activePreviewFormatLabel = fmt.shortTag,
        activePreviewMimeType = fmt.mimeType,
      )
    }
  }

  fun openBuiltInPlayer(
    mediaUri: String,
    title: String,
    format: DownloadFormat,
    coverUrl: String? = null,
  ) {
    _uiState.update {
      it.copy(
        activePreviewMediaUri = mediaUri,
        activePreviewTitle = title,
        activePreviewIsAudio = format.isAudio,
        activePreviewCoverUrl = coverUrl,
        activePreviewFormatLabel = format.shortTag,
        activePreviewMimeType = format.mimeType,
      )
    }
  }

  fun closeVaultPlayer() {
    _uiState.update {
      it.copy(
        activePreviewMediaUri = null,
        activePreviewTitle = null,
        activePreviewIsAudio = false,
        activePreviewCoverUrl = null,
        activePreviewFormatLabel = "Media",
        activePreviewMimeType = "video/mp4",
      )
    }
  }

  fun recordBrowserVisit(url: String, title: String) {
    viewModelScope.launch { repository.recordBrowserVisit(url, title) }
  }

  fun deleteBrowsingEntry(id: Long) {
    viewModelScope.launch { repository.deleteBrowsingEntry(id) }
  }

  fun clearBrowsingHistory() {
    viewModelScope.launch { repository.clearBrowsingHistory() }
  }

  fun setDarkTheme(isDark: Boolean) {
    viewModelScope.launch { settingsRepo.setDarkTheme(isDark) }
  }

  fun setDownloadLocation(location: DownloadLocation) {
    viewModelScope.launch { settingsRepo.setDownloadLocation(location) }
  }

  fun setDefaultResolution(resolution: DefaultResolution) {
    viewModelScope.launch { settingsRepo.setDefaultResolution(resolution) }
  }

  fun setWifiOnly(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setWifiOnly(enabled) }
  }

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setNotificationsEnabled(enabled) }
  }
}
