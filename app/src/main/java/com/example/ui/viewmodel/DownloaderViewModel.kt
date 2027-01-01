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
import com.example.data.network.TikTokResolverService
import com.example.data.repository.DownloadRepository
import com.example.data.settings.AppSettingsRepository
import com.example.data.settings.AppThemeStyle
import com.example.data.settings.CustomThemePalette
import com.example.data.settings.DefaultResolution
import com.example.data.settings.DownloadLocation
import com.example.data.settings.UserAppSettings
import com.example.util.Formatters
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
  IMAGES("Images"),
  AUDIO("Audio"),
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
  val activePreviewIsImage: Boolean = false,
  val activePreviewCoverUrl: String? = null,
  val activePreviewFormatLabel: String = "Media",
  val activePreviewMimeType: String = "video/mp4",
  val duplicateRecord: DownloadRecordEntity? = null,
  val browserTargetUrl: String? = null,
)

class DownloaderViewModel(application: Application) : AndroidViewModel(application) {

  private val db = AppDatabase.getInstance(application)
  private val settingsRepo = AppSettingsRepository(application)

  private val repository: DownloadRepository by lazy {
    DownloadRepository(
      context = application.applicationContext,
      tikTokResolver = TikTokResolverService(),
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

  val recentSavedHistory: StateFlow<List<DownloadRecordEntity>> =
    repository.history.stateIn(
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
                it.format != DownloadFormat.M4A_AUDIO.name &&
                it.format != DownloadFormat.IMAGE_HD_ORIGINAL.name
            }
          HistoryFilter.IMAGES ->
            items.filter { it.format == DownloadFormat.IMAGE_HD_ORIGINAL.name }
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

  private fun normalizeUrlKey(raw: String): String {
    return raw.trim()
      .substringBefore("?")
      .substringBefore("#")
      .trimEnd('/')
      .lowercase()
  }

  private fun extractTikTokId(raw: String): String? {
    return Regex("""/(?:video|photo)/(\d{8,})""").find(raw)?.groupValues?.getOrNull(1)
  }

  private fun findExistingRecord(
    rawUrl: String,
    explicitVideoId: String? = null,
    history: List<DownloadRecordEntity> = recentSavedHistory.value,
  ): DownloadRecordEntity? {
    val cleanId = explicitVideoId?.takeIf { it.length >= 6 } ?: extractTikTokId(rawUrl)
    val cleanUrl = normalizeUrlKey(rawUrl)
    if (cleanId == null && cleanUrl.length < 15) return null
    return history.firstOrNull { record ->
      val sameId = cleanId != null && record.videoId == cleanId
      val sameUrl =
        cleanUrl.startsWith("http") && normalizeUrlKey(record.sourceUrl) == cleanUrl
      sameId || sameUrl
    }
  }

  fun onUrlChanged(newValue: String) {
    val match =
      if (newValue.isNotBlank() && repository.extractTikTokUrl(newValue) != null) {
        findExistingRecord(newValue)
      } else null
    _uiState.update { it.copy(urlInput = newValue, duplicateRecord = match) }
  }

  fun clearUrl() {
    analyzeJob?.cancel()
    _uiState.update { it.copy(urlInput = "", duplicateRecord = null) }
  }

  fun submitTikTokLink() {
    val raw = _uiState.value.urlInput.trim()
    if (raw.isBlank()) return
    analyzeLink(rawInputOverride = raw, autoDownloadBestHd = false)
  }

  fun onSharedTextReceived(sharedText: String) {
    val extracted = repository.extractTikTokUrl(sharedText) ?: sharedText.trim()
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
          duplicateRecord = null,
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
        it.copy(analysisState = AnalysisUiState.Error("Paste a TikTok video link to continue."))
      }
      return
    }
    if (repository.extractTikTokUrl(raw) == null) {
      _uiState.update {
        it.copy(
          urlInput = raw,
          analysisState =
            AnalysisUiState.Error(
              message = "Only TikTok links are supported. Paste a TikTok link (tiktok.com or vm.tiktok.com).",
              sourceUrl = "https://www.tiktok.com",
            ),
        )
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

            val existing = findExistingRecord(metadata.sourceUrl, metadata.videoId)
            _uiState.update {
              it.copy(
                urlInput = metadata.sourceUrl,
                analysisState = AnalysisUiState.Ready(metadata),
                selectedFormat = preferredFormat,
                duplicateRecord = existing,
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
                    message = error.message ?: "Could not fetch this TikTok media. Check the link and try again.",
                    sourceUrl = raw,
                  )
              )
            }
          }
      }
  }

  fun analyzeBrowserDetectedStreams(pageUrl: String, pageTitle: String, detectedUrls: List<String>) {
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

        val tikTokDirect =
          if (repository.extractTikTokUrl(pageUrl) != null) repository.analyzeLink(pageUrl)
          else null

        val meta =
          tikTokDirect?.getOrNull()
            ?: if (detectedUrls.isNotEmpty()) {
              repository.buildFromBrowserDetectedStreams(pageUrl, pageTitle, detectedUrls)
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
            tikTokDirect?.exceptionOrNull()?.message
              ?: "Open a TikTok video page or press play, then tap Download."
          _uiState.update {
            it.copy(
              analysisState = AnalysisUiState.Error(message = errMsg, sourceUrl = pageUrl)
            )
          }
        }
      }
  }

  private fun pickDefaultFormat(
    metadata: TikTokMediaMetadata,
    preferNoWm: Boolean,
    defaultRes: DefaultResolution,
  ): DownloadFormat {
    val available = metadata.availableFormats(preferNoWm)
    val auto4k = appSettings.value.enhanced4kAutoMode
    if (metadata.isPhotoPost && DownloadFormat.IMAGE_HD_ORIGINAL in available) {
      return DownloadFormat.IMAGE_HD_ORIGINAL
    }
    if (auto4k) {
      available.firstOrNull { it == DownloadFormat.MP4_4K }?.let { return it }
      available.firstOrNull { it == DownloadFormat.MP4_2K }?.let { return it }
      available.firstOrNull { it == DownloadFormat.MP4_1080P }?.let { return it }
    }
    val preferred =
      when (defaultRes) {
        DefaultResolution.BEST -> available.firstOrNull { !it.isAudio && !it.isImage }
        DefaultResolution.UHD_4K -> available.firstOrNull { it == DownloadFormat.MP4_4K }
        DefaultResolution.QHD_2K -> available.firstOrNull { it == DownloadFormat.MP4_2K }
        DefaultResolution.FHD_1080P -> available.firstOrNull { it == DownloadFormat.MP4_1080P }
        DefaultResolution.HD_720P -> available.firstOrNull { it == DownloadFormat.MP4_HD }
        DefaultResolution.SD_480P -> available.firstOrNull { it == DownloadFormat.MP4_480P }
        DefaultResolution.SD_360P -> available.firstOrNull { it == DownloadFormat.MP4_SD }
      }
    return preferred ?: available.firstOrNull() ?: DownloadFormat.MP4_HD
  }

  fun startDownload(formatOverride: DownloadFormat? = null, streamUrlOverride: String? = null) {
    val readyState = _uiState.value.analysisState as? AnalysisUiState.Ready ?: return
    val metadata = readyState.metadata
    val format = formatOverride ?: _uiState.value.selectedFormat
    val preferNoWm = _uiState.value.preferWatermarkFree
    val threads = DownloadQueueManager.getInstance(getApplication()).effectiveThreadCount()
    val downloadLoc = appSettings.value.downloadLocation
    val enhance4k = appSettings.value.enhanced4kAutoMode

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
            streamUrlOverride = streamUrlOverride,
            downloadLocation = downloadLoc,
            enhance4kAuto = enhance4k,
          )
          .collect { streamState ->
            if (streamState is DownloadStreamState.Completed) {
              // Auto-remove input link when download finishes
              _uiState.update {
                it.copy(downloadState = streamState, urlInput = "", duplicateRecord = null)
              }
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
            } else {
              _uiState.update { it.copy(downloadState = streamState) }
            }
          }
      }
  }

  fun downloadAllImages() {
    val readyState = _uiState.value.analysisState as? AnalysisUiState.Ready ?: return
    val metadata = readyState.metadata
    val urls = metadata.imageUrls.ifEmpty { listOfNotNull(metadata.primaryHdImageUrl) }
    if (urls.isEmpty()) return
    val downloadLoc = appSettings.value.downloadLocation
    val enhance4k = appSettings.value.enhanced4kAutoMode

    downloadJob?.cancel()
    downloadJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(selectedFormat = DownloadFormat.IMAGE_HD_ORIGINAL, isPreviewPlaying = false)
        }
        repository
          .downloadImageBatch(
            metadata = metadata,
            imageUrls = urls,
            downloadLocation = downloadLoc,
            enhance4kAuto = enhance4k,
          )
          .collect { streamState ->
            if (streamState is DownloadStreamState.Completed) {
              _uiState.update {
                it.copy(downloadState = streamState, urlInput = "", duplicateRecord = null)
              }
              repository.saveToHistory(
                metadata = metadata,
                format = DownloadFormat.IMAGE_HD_ORIGINAL,
                isWatermarkFree = true,
                mediaUri = streamState.mediaUri,
                fileName = streamState.fileName,
                fileSizeBytes = streamState.fileSizeBytes,
              )
            } else {
              _uiState.update { it.copy(downloadState = streamState) }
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
        activePreviewTitle = Formatters.cleanMediaTitle(record.title, "Saved Media"),
        activePreviewIsAudio = fmt.isAudio,
        activePreviewIsImage = fmt.isImage,
        activePreviewCoverUrl = record.coverUrl,
        activePreviewFormatLabel = fmt.shortTag,
        activePreviewMimeType = fmt.mimeType,
      )
    }
  }

  fun playAdjacentSavedMedia(delta: Int): Boolean {
    val items = recentSavedHistory.value
    if (items.size < 2) return false
    val currentUri = _uiState.value.activePreviewMediaUri ?: return false
    val currentIndex = items.indexOfFirst { it.mediaUri == currentUri }
    if (currentIndex == -1) return false
    val targetIndex = (currentIndex + delta).coerceIn(0, items.lastIndex)
    if (targetIndex == currentIndex) return false
    openVaultPlayer(items[targetIndex])
    return true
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
        activePreviewTitle = Formatters.cleanMediaTitle(title, "Saved Media"),
        activePreviewIsAudio = format.isAudio,
        activePreviewIsImage = format.isImage,
        activePreviewCoverUrl = coverUrl,
        activePreviewFormatLabel = format.shortTag,
        activePreviewMimeType = format.mimeType,
      )
    }
  }

  fun openDeviceMedia(
    mediaUri: String,
    title: String,
    isAudio: Boolean,
    isImage: Boolean = false,
    mimeType: String,
  ) {
    val defaultName =
      when {
        isImage -> "Device Image"
        isAudio -> "Device Audio"
        else -> "Device Video"
      }
    _uiState.update {
      it.copy(
        activePreviewMediaUri = mediaUri,
        activePreviewTitle = Formatters.cleanMediaTitle(title, defaultName),
        activePreviewIsAudio = isAudio,
        activePreviewIsImage = isImage,
        activePreviewCoverUrl = null,
        activePreviewFormatLabel = if (isImage) "HD IMG" else if (isAudio) "Audio" else "Video",
        activePreviewMimeType = mimeType,
      )
    }
  }

  fun closeVaultPlayer() {
    _uiState.update {
      it.copy(
        activePreviewMediaUri = null,
        activePreviewTitle = null,
        activePreviewIsAudio = false,
        activePreviewIsImage = false,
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

  fun setThemeStyle(style: AppThemeStyle) {
    viewModelScope.launch { settingsRepo.setThemeStyle(style) }
  }

  fun setCustomThemePalette(palette: CustomThemePalette) {
    viewModelScope.launch { settingsRepo.setCustomThemePalette(palette) }
  }

  fun setEnhanced4kAutoMode(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setEnhanced4kAutoMode(enabled) }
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
