package com.example.data.model

enum class DownloadFormat(
  val label: String,
  val shortTag: String,
  val extension: String,
  val mimeType: String,
  val isAudio: Boolean,
) {
  MP4_HD("HD Video", "HD MP4", "mp4", "video/mp4", false),
  MP4_SD("Standard Video", "SD MP4", "mp4", "video/mp4", false),
  MP4_WATERMARK("Original MP4", "WM MP4", "mp4", "video/mp4", false),
  MP3_AUDIO("Audio Track", "MP3", "mp3", "audio/mpeg", true),
}

data class TikTokMediaMetadata(
  val videoId: String,
  val sourceUrl: String,
  val title: String,
  val authorName: String,
  val authorHandle: String,
  val authorAvatarUrl: String?,
  val coverUrl: String?,
  val durationSeconds: Int,
  val hdVideoUrl: String?,
  val sdVideoUrl: String?,
  val watermarkedVideoUrl: String?,
  val audioUrl: String?,
  val hdSizeBytes: Long,
  val sdSizeBytes: Long,
  val audioSizeBytes: Long,
  val musicTitle: String?,
  val musicAuthor: String?,
) {
  val isWatermarkFreeAvailable: Boolean
    get() = !hdVideoUrl.isNullOrBlank() || !sdVideoUrl.isNullOrBlank()

  val previewStreamUrl: String?
    get() = sdVideoUrl?.takeIf { it.isNotBlank() }
      ?: hdVideoUrl?.takeIf { it.isNotBlank() }
      ?: watermarkedVideoUrl?.takeIf { it.isNotBlank() }

  fun urlFor(format: DownloadFormat): String? =
    when (format) {
      DownloadFormat.MP4_HD -> hdVideoUrl ?: sdVideoUrl ?: watermarkedVideoUrl
      DownloadFormat.MP4_SD -> sdVideoUrl ?: hdVideoUrl ?: watermarkedVideoUrl
      DownloadFormat.MP4_WATERMARK -> watermarkedVideoUrl ?: sdVideoUrl ?: hdVideoUrl
      DownloadFormat.MP3_AUDIO -> audioUrl
    }

  fun estimatedSizeFor(format: DownloadFormat): Long =
    when (format) {
      DownloadFormat.MP4_HD -> if (hdSizeBytes > 0) hdSizeBytes else sdSizeBytes
      DownloadFormat.MP4_SD -> sdSizeBytes
      DownloadFormat.MP4_WATERMARK -> sdSizeBytes
      DownloadFormat.MP3_AUDIO -> audioSizeBytes
    }

  fun availableFormats(preferWatermarkFree: Boolean): List<DownloadFormat> {
    val list = mutableListOf<DownloadFormat>()
    if (preferWatermarkFree) {
      if (!hdVideoUrl.isNullOrBlank()) list += DownloadFormat.MP4_HD
      if (!sdVideoUrl.isNullOrBlank() && sdVideoUrl != hdVideoUrl) list += DownloadFormat.MP4_SD
      if (list.isEmpty() && !watermarkedVideoUrl.isNullOrBlank()) {
        list += DownloadFormat.MP4_WATERMARK
      }
    } else {
      if (!watermarkedVideoUrl.isNullOrBlank()) list += DownloadFormat.MP4_WATERMARK
      if (!hdVideoUrl.isNullOrBlank()) list += DownloadFormat.MP4_HD
      if (!sdVideoUrl.isNullOrBlank()) list += DownloadFormat.MP4_SD
    }
    if (!audioUrl.isNullOrBlank()) list += DownloadFormat.MP3_AUDIO
    return list.distinct()
  }
}

sealed interface DownloadStreamState {
  data object Idle : DownloadStreamState

  data class Downloading(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
    val progress: Float,
    val format: DownloadFormat,
    val threadsUsed: Int = 1,
  ) : DownloadStreamState

  data class Saving(val format: DownloadFormat) : DownloadStreamState

  data class Completed(
    val mediaUri: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val format: DownloadFormat,
  ) : DownloadStreamState

  data class Failed(val message: String, val format: DownloadFormat) : DownloadStreamState
}
