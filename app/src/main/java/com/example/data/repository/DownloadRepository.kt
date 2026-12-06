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
import com.example.data.model.TikTokMediaMetadata
import com.example.data.model.TrendingVideoItem
import com.example.data.network.UniversalMediaResolver
import com.example.data.settings.DownloadLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class DownloadRepository(
  private val context: Context,
  private val resolver: UniversalMediaResolver,
  private val downloader: MediaDownloader,
  private val historyDao: DownloadHistoryDao,
  private val browsingHistoryDao: BrowsingHistoryDao,
) {
  val history: Flow<List<DownloadRecordEntity>> = historyDao.observeAll()
  val browsingHistory: Flow<List<BrowsingHistoryEntity>> = browsingHistoryDao.observeRecent()

  fun extractAnyUrl(input: String): String? = resolver.extractAnyUrl(input)

  suspend fun analyzeLink(rawInput: String): Result<TikTokMediaMetadata> = resolver.resolve(rawInput)

  suspend fun buildFromBrowserStreams(
    pageUrl: String,
    pageTitle: String,
    detectedUrls: List<String>,
  ): TikTokMediaMetadata =
    resolver.buildFromBrowserDetectedStreams(pageUrl, pageTitle, detectedUrls)

  suspend fun fetchTrending(): Result<List<TrendingVideoItem>> = resolver.fetchTrendingVideos()

  suspend fun searchVideos(query: String): Result<List<TrendingVideoItem>> =
    resolver.searchVideos(query)

  fun download(
    metadata: TikTokMediaMetadata,
    format: DownloadFormat,
    preferWatermarkFree: Boolean,
    maxThreads: Int = 4,
    streamUrlOverride: String? = null,
    downloadLocation: DownloadLocation = DownloadLocation.MOVIES_MUSIC,
  ): Flow<DownloadStreamState> =
    downloader.downloadMedia(
      metadata = metadata,
      format = format,
      preferWatermarkFree = preferWatermarkFree,
      maxThreads = maxThreads,
      streamUrlOverride = streamUrlOverride,
      downloadLocation = downloadLocation,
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
        domain = domain.ifBlank { "web" },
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
