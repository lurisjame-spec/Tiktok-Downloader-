package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.download.MediaDownloader
import com.example.data.local.BrowsingHistoryDao
import com.example.data.local.BrowsingHistoryEntity
import com.example.data.local.DownloadHistoryDao
import com.example.data.local.DownloadRecordEntity
import com.example.data.model.DownloadFormat
import com.example.data.model.DownloadStreamState
import com.example.data.model.MediaPlatform
import com.example.data.model.MediaStreamOption
import com.example.data.model.TikTokMediaMetadata
import com.example.data.network.TikTokResolverService
import com.example.data.settings.DownloadLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class DownloadRepository(
  private val context: Context,
  private val tikTokResolver: TikTokResolverService,
  private val downloader: MediaDownloader,
  private val historyDao: DownloadHistoryDao,
  private val browsingHistoryDao: BrowsingHistoryDao,
) {
  val history: Flow<List<DownloadRecordEntity>> = historyDao.observeAll()
  val browsingHistory: Flow<List<BrowsingHistoryEntity>> = browsingHistoryDao.observeRecent()

  fun extractTikTokUrl(input: String): String? = tikTokResolver.extractTikTokUrl(input)

  suspend fun analyzeLink(rawInput: String): Result<TikTokMediaMetadata> =
    tikTokResolver.resolve(rawInput)

  fun buildFromBrowserDetectedStreams(
    pageUrl: String,
    pageTitle: String,
    detectedUrls: List<String>,
  ): TikTokMediaMetadata {
    val cleanUrls =
      detectedUrls
        .map { it.trim() }
        .filter { it.startsWith("http") }
        .distinct()
    val videoUrl =
      cleanUrls.firstOrNull {
        val l = it.lowercase()
        !l.contains(".mp3") && !l.contains(".m4a")
      } ?: cleanUrls.firstOrNull()
    val audioUrl =
      cleanUrls.firstOrNull {
        val l = it.lowercase()
        l.contains(".mp3") || l.contains(".m4a")
      }
    val options = mutableListOf<MediaStreamOption>()
    if (!videoUrl.isNullOrBlank()) {
      options +=
        MediaStreamOption(
          format = DownloadFormat.MP4_HD,
          resolutionTag = "720p",
          codecInfo = "MP4",
          url = videoUrl,
          isWatermarkFree = true,
          isMuxed = true,
        )
    }
    if (!audioUrl.isNullOrBlank()) {
      options +=
        MediaStreamOption(
          format = DownloadFormat.MP3_AUDIO,
          resolutionTag = "Audio",
          codecInfo = "MP3",
          url = audioUrl,
          isWatermarkFree = true,
          isMuxed = true,
        )
    }
    val id =
      Regex("""/video/(\d+)""").find(pageUrl)?.groupValues?.getOrNull(1)
        ?: System.currentTimeMillis().toString()
    return TikTokMediaMetadata(
      videoId = id,
      sourceUrl = pageUrl,
      title = pageTitle.ifBlank { "TikTok Video" }.trim(),
      authorName = "TikTok Creator",
      authorHandle = "",
      authorAvatarUrl = null,
      coverUrl = null,
      durationSeconds = 0,
      hdVideoUrl = videoUrl,
      sdVideoUrl = videoUrl,
      watermarkedVideoUrl = null,
      audioUrl = audioUrl,
      hdSizeBytes = 0L,
      sdSizeBytes = 0L,
      audioSizeBytes = 0L,
      musicTitle = null,
      musicAuthor = null,
      platform = MediaPlatform.TIKTOK,
      streamOptions = options,
    )
  }

  fun download(
    metadata: TikTokMediaMetadata,
    format: DownloadFormat,
    preferWatermarkFree: Boolean,
    maxThreads: Int = 4,
    streamUrlOverride: String? = null,
    downloadLocation: DownloadLocation = DownloadLocation.MOVIES_MUSIC,
    enhance4kAuto: Boolean = false,
  ): Flow<DownloadStreamState> =
    downloader.downloadMedia(
      metadata = metadata,
      format = format,
      preferWatermarkFree = preferWatermarkFree,
      maxThreads = maxThreads,
      streamUrlOverride = streamUrlOverride,
      downloadLocation = downloadLocation,
      enhance4kAuto = enhance4kAuto,
    )

  fun downloadImageBatch(
    metadata: TikTokMediaMetadata,
    imageUrls: List<String>,
    downloadLocation: DownloadLocation = DownloadLocation.MOVIES_MUSIC,
    enhance4kAuto: Boolean = true,
  ): Flow<DownloadStreamState> =
    downloader.downloadImageBatch(
      metadata = metadata,
      imageUrls = imageUrls,
      downloadLocation = downloadLocation,
      enhance4kAuto = enhance4kAuto,
    )

  suspend fun saveToHistory(
    metadata: TikTokMediaMetadata,
    format: DownloadFormat,
    isWatermarkFree: Boolean,
    mediaUri: String,
    fileName: String,
    fileSizeBytes: Long,
  ) {
    historyDao.insert(
      DownloadRecordEntity(
        videoId = metadata.videoId,
        sourceUrl = metadata.sourceUrl,
        title = metadata.title,
        authorName = metadata.authorName,
        authorHandle = metadata.authorHandle,
        coverUrl = metadata.coverUrl,
        format = format.name,
        isWatermarkFree = isWatermarkFree,
        fileSizeBytes = fileSizeBytes,
        durationSeconds = metadata.durationSeconds,
        mediaUri = mediaUri,
        fileName = fileName,
      )
    )
  }

  suspend fun deleteHistoryItem(record: DownloadRecordEntity, deleteMediaFile: Boolean = false) {
    if (deleteMediaFile) {
      withContext(Dispatchers.IO) {
        try {
          val uri = Uri.parse(record.mediaUri)
          if (uri.scheme == "content") {
            context.contentResolver.delete(uri, null, null)
          }
        } catch (_: Exception) {
          // Ignore if already removed by user
        }
      }
    }
    historyDao.deleteById(record.id)
  }

  suspend fun clearHistory() {
    historyDao.clearAll()
  }

  suspend fun recordBrowserVisit(url: String, title: String) {
    if (!url.startsWith("http")) return
    val domain =
      runCatching { java.net.URI(url).host ?: "" }.getOrDefault("").removePrefix("www.")
    browsingHistoryDao.upsert(
      BrowsingHistoryEntity(
        url = url,
        title = title.ifBlank { domain.ifBlank { url } },
        domain = domain.ifBlank { "tiktok.com" },
        visitedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deleteBrowsingEntry(id: Long) {
    browsingHistoryDao.deleteById(id)
  }

  suspend fun clearBrowsingHistory() {
    browsingHistoryDao.clearAll()
  }
}
