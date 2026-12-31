package com.example.data.model

enum class MediaPlatform(val displayName: String, val homeUrl: String) {
  YOUTUBE("YouTube", "https://m.youtube.com"),
  TIKTOK("TikTok", "https://www.tiktok.com"),
  FACEBOOK("Facebook", "https://m.facebook.com"),
  INSTAGRAM("Instagram", "https://www.instagram.com"),
  CHROME_WEB("Web Video", "https://www.google.com"),
  DIRECT_MEDIA("Direct Media", "https://www.google.com");

  companion object {
    fun detectFromUrl(url: String): MediaPlatform {
      val lower = url.lowercase()
      return when {
        lower.contains("youtube.com") || lower.contains("youtu.be") -> YOUTUBE
        lower.contains("tiktok.com") -> TIKTOK
        lower.contains("facebook.com") || lower.contains("fb.watch") || lower.contains("fb.com") ->
          FACEBOOK
        lower.contains("instagram.com") || lower.contains("instagr.am") -> INSTAGRAM
        lower.endsWith(".mp4") ||
          lower.endsWith(".webm") ||
          lower.endsWith(".mkv") ||
          lower.endsWith(".mov") ||
          lower.endsWith(".mp3") ||
          lower.endsWith(".m4a") ||
          lower.contains(".mp4?") ||
          lower.contains(".m3u8") -> DIRECT_MEDIA
        else -> CHROME_WEB
      }
    }
  }
}

enum class DownloadFormat(
  val label: String,
  val shortTag: String,
  val resolutionLabel: String,
  val extension: String,
  val mimeType: String,
  val isAudio: Boolean,
  val isImage: Boolean = false,
) {
  MP4_4K("4K Auto Ultra HD", "4K", "2160p", "mp4", "video/mp4", false),
  MP4_2K("2K Quad HD", "2K", "1440p", "mp4", "video/mp4", false),
  MP4_1080P("Full HD 1080p", "1080p", "1080p", "mp4", "video/mp4", false),
  MP4_HD("HD Video", "720p", "720p", "mp4", "video/mp4", false),
  MP4_480P("Standard 480p", "480p", "480p", "mp4", "video/mp4", false),
  MP4_SD("Data Saver 360p", "360p", "360p", "mp4", "video/mp4", false),
  MP4_WATERMARK("Original MP4", "WM MP4", "Original", "mp4", "video/mp4", false),
  MP3_AUDIO("MP3 Audio", "MP3", "Audio", "mp3", "audio/mpeg", true),
  M4A_AUDIO("M4A Audio", "M4A", "Audio", "m4a", "audio/mp4", true),
  IMAGE_HD_ORIGINAL("HD Original Image", "HD IMG", "Original", "jpg", "image/jpeg", false, isImage = true),
}

data class MediaStreamOption(
  val format: DownloadFormat,
  val resolutionTag: String,
  val codecInfo: String = "MP4",
  val url: String,
  val sizeBytes: Long = 0L,
  val isWatermarkFree: Boolean = true,
  val isMuxed: Boolean = true,
  val userAgent: String? = null,
)

data class TrendingVideoItem(
  val id: String,
  val title: String,
  val author: String,
  val thumbnailUrl: String?,
  val durationSeconds: Int,
  val sourceUrl: String,
  val platform: MediaPlatform,
  val viewsLabel: String = "",
)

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
  val platform: MediaPlatform = MediaPlatform.TIKTOK,
  val streamOptions: List<MediaStreamOption> = emptyList(),
  val streamUserAgent: String? = null,
  val streamHeaders: Map<String, String> = emptyMap(),
  val imageUrls: List<String> = emptyList(),
  val isPhotoPost: Boolean = false,
  val originalResolutionLabel: String = "",
) {
  val primaryHdImageUrl: String?
    get() = imageUrls.firstOrNull { it.isNotBlank() } ?: coverUrl?.takeIf { it.isNotBlank() }

  val isWatermarkFreeAvailable: Boolean
    get() =
      !hdVideoUrl.isNullOrBlank() ||
        !sdVideoUrl.isNullOrBlank() ||
        imageUrls.isNotEmpty() ||
        streamOptions.any { !it.format.isAudio && !it.format.isImage && it.isWatermarkFree }

  val previewStreamUrl: String?
    get() =
      streamOptions.firstOrNull { !it.format.isAudio && !it.format.isImage && it.isMuxed && it.url.isNotBlank() }?.url
        ?: sdVideoUrl?.takeIf { it.isNotBlank() }
        ?: hdVideoUrl?.takeIf { it.isNotBlank() }
        ?: streamOptions.firstOrNull { !it.format.isAudio && !it.format.isImage && it.url.isNotBlank() }?.url
        ?: watermarkedVideoUrl?.takeIf { it.isNotBlank() }

  fun userAgentFor(targetUrl: String?): String? {
    if (!targetUrl.isNullOrBlank()) {
      streamOptions.firstOrNull { it.url == targetUrl && !it.userAgent.isNullOrBlank() }?.let {
        return it.userAgent
      }
    }
    return streamUserAgent?.takeIf { it.isNotBlank() }
  }

  fun urlFor(format: DownloadFormat): String? {
    val optionMatch = streamOptions.firstOrNull { it.format == format && it.url.isNotBlank() }
    if (optionMatch != null) return optionMatch.url
    return when (format) {
      DownloadFormat.IMAGE_HD_ORIGINAL -> primaryHdImageUrl
      DownloadFormat.MP4_4K,
      DownloadFormat.MP4_2K,
      DownloadFormat.MP4_1080P,
      DownloadFormat.MP4_HD ->
        hdVideoUrl
          ?: streamOptions.firstOrNull { !it.format.isAudio && !it.format.isImage }?.url
          ?: sdVideoUrl
          ?: watermarkedVideoUrl
      DownloadFormat.MP4_480P,
      DownloadFormat.MP4_SD ->
        sdVideoUrl
          ?: streamOptions.lastOrNull { !it.format.isAudio && !it.format.isImage }?.url
          ?: hdVideoUrl
          ?: watermarkedVideoUrl
      DownloadFormat.MP4_WATERMARK -> watermarkedVideoUrl ?: sdVideoUrl ?: hdVideoUrl
      DownloadFormat.MP3_AUDIO,
      DownloadFormat.M4A_AUDIO ->
        audioUrl ?: streamOptions.firstOrNull { it.format.isAudio }?.url
    }
  }

  fun estimatedSizeFor(format: DownloadFormat): Long {
    val optionMatch = streamOptions.firstOrNull { it.format == format }
    if (optionMatch != null && optionMatch.sizeBytes > 0L) return optionMatch.sizeBytes
    return when (format) {
      DownloadFormat.IMAGE_HD_ORIGINAL -> 0L
      DownloadFormat.MP4_4K,
      DownloadFormat.MP4_2K,
      DownloadFormat.MP4_1080P,
      DownloadFormat.MP4_HD -> if (hdSizeBytes > 0) hdSizeBytes else sdSizeBytes
      DownloadFormat.MP4_480P,
      DownloadFormat.MP4_SD,
      DownloadFormat.MP4_WATERMARK -> sdSizeBytes
      DownloadFormat.MP3_AUDIO,
      DownloadFormat.M4A_AUDIO -> audioSizeBytes
    }
  }

  fun resolvedStreamOptions(preferWatermarkFree: Boolean): List<MediaStreamOption> {
    if (streamOptions.isNotEmpty()) {
      val filtered =
        if (preferWatermarkFree) {
          val noWm = streamOptions.filter { it.isWatermarkFree || it.format.isAudio || it.format.isImage }
          noWm.ifEmpty { streamOptions }
        } else {
          streamOptions
        }
      return if (filtered.none { it.format.isImage } && !primaryHdImageUrl.isNullOrBlank()) {
        filtered +
          MediaStreamOption(
            format = DownloadFormat.IMAGE_HD_ORIGINAL,
            resolutionTag = "Original HD",
            codecInfo = if (imageUrls.size > 1) "${imageUrls.size} Photos" else "HD Photo",
            url = primaryHdImageUrl!!,
            sizeBytes = 0L,
            isWatermarkFree = true,
          )
      } else {
        filtered
      }
    }
    return availableFormats(preferWatermarkFree).mapNotNull { fmt ->
      val url = urlFor(fmt) ?: return@mapNotNull null
      MediaStreamOption(
        format = fmt,
        resolutionTag = if (fmt.isImage) "Original HD" else fmt.resolutionLabel,
        codecInfo =
          when {
            fmt.isImage -> if (imageUrls.size > 1) "${imageUrls.size} Photos" else "HD Photo"
            fmt.isAudio -> fmt.shortTag
            else -> "MP4"
          },
        url = url,
        sizeBytes = estimatedSizeFor(fmt),
        isWatermarkFree = fmt != DownloadFormat.MP4_WATERMARK,
      )
    }
  }

  fun availableFormats(preferWatermarkFree: Boolean): List<DownloadFormat> {
    if (streamOptions.isNotEmpty()) {
      val list =
        streamOptions
          .filter { if (preferWatermarkFree) it.isWatermarkFree || it.format.isAudio || it.format.isImage else true }
          .map { it.format }
          .toMutableList()
      if (!primaryHdImageUrl.isNullOrBlank() && DownloadFormat.IMAGE_HD_ORIGINAL !in list) {
        list += DownloadFormat.IMAGE_HD_ORIGINAL
      }
      if (list.isNotEmpty()) return list.distinct()
    }
    val list = mutableListOf<DownloadFormat>()
    if (isPhotoPost && !primaryHdImageUrl.isNullOrBlank()) {
      list += DownloadFormat.IMAGE_HD_ORIGINAL
    }
    if (preferWatermarkFree) {
      if (!hdVideoUrl.isNullOrBlank()) list += DownloadFormat.MP4_HD
      if (!sdVideoUrl.isNullOrBlank() && sdVideoUrl != hdVideoUrl) list += DownloadFormat.MP4_SD
      if (list.none { !it.isAudio && !it.isImage } && !watermarkedVideoUrl.isNullOrBlank()) {
        list += DownloadFormat.MP4_WATERMARK
      }
    } else {
      if (!watermarkedVideoUrl.isNullOrBlank()) list += DownloadFormat.MP4_WATERMARK
      if (!hdVideoUrl.isNullOrBlank()) list += DownloadFormat.MP4_HD
      if (!sdVideoUrl.isNullOrBlank()) list += DownloadFormat.MP4_SD
    }
    if (!audioUrl.isNullOrBlank()) list += DownloadFormat.MP3_AUDIO
    if (!primaryHdImageUrl.isNullOrBlank() && DownloadFormat.IMAGE_HD_ORIGINAL !in list) {
      list += DownloadFormat.IMAGE_HD_ORIGINAL
    }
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
