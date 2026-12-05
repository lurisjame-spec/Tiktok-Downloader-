package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.download.MediaDownloader
import com.example.data.local.DownloadHistoryDao
import com.example.data.local.DownloadRecordEntity
import com.example.data.model.DownloadFormat
import com.example.data.model.DownloadStreamState
import com.example.data.model.TikTokMediaMetadata
import com.example.data.network.TikTokResolverService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class DownloadRepository(
  private val context: Context,
  private val resolver: TikTokResolverService,
  private val downloader: MediaDownloader,
  private val historyDao: DownloadHistoryDao,
) {
  val history: Flow<List<DownloadRecordEntity>> = historyDao.observeAll()

  fun extractTikTokUrl(input: String): String? = resolver.extractTikTokUrl(input)

  suspend fun analyzeLink(rawInput: String): Result<TikTokMediaMetadata> = resolver.resolve(rawInput)

  fun download(
    metadata: TikTokMediaMetadata,
    format: DownloadFormat,
    preferWatermarkFree: Boolean,
    maxThreads: Int = 4,
  ): Flow<DownloadStreamState> =
    downloader.downloadMedia(
      metadata = metadata,
      format = format,
      preferWatermarkFree = preferWatermarkFree,
      maxThreads = maxThreads,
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
          // Ignore if already removed by user from Gallery
        }
      }
    }
    historyDao.deleteById(record.id)
  }

  suspend fun clearHistory() {
    historyDao.clearAll()
  }
}
