package com.example.data.network

import com.example.data.model.TikTokMediaMetadata
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class TikTokResolverService(
  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
) {

  companion object {
    private val URL_REGEX =
      Regex("""https?://[^\s"'<>]+tiktok\.com[^\s"'<>]*""", RegexOption.IGNORE_CASE)
    private const val TIKWM_ENDPOINT = "https://www.tikwm.com/api/"
    private const val USER_AGENT =
      "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
  }

  fun extractTikTokUrl(rawInput: String): String? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null
    val match = URL_REGEX.find(trimmed)?.value ?: return null
    return match.trimEnd('.', ',', ')', ']', '"', '\'')
  }

  suspend fun resolve(rawInput: String): Result<TikTokMediaMetadata> =
    withContext(Dispatchers.IO) {
      val cleanUrl =
        extractTikTokUrl(rawInput)
          ?: return@withContext Result.failure(
            IllegalArgumentException("Please paste a valid TikTok video URL.")
          )

      try {
        val canonicalUrl = resolveRedirectsIfShortLink(cleanUrl)
        val body = FormBody.Builder().add("url", canonicalUrl).add("hd", "1").build()

        val request =
          Request.Builder()
            .url(TIKWM_ENDPOINT)
            .post(body)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            return@withContext Result.failure(
              IOException("Resolver returned HTTP ${response.code}. Please try again.")
            )
          }

          val rawJson =
            response.body?.string()
              ?: return@withContext Result.failure(IOException("Empty response from server."))

          val root = JSONObject(rawJson)
          val code = root.optInt("code", -1)
          if (code != 0) {
            val msg = root.optString("msg").ifBlank { "Unable to fetch this TikTok video." }
            return@withContext Result.failure(IllegalStateException(msg))
          }

          val data =
            root.optJSONObject("data")
              ?: return@withContext Result.failure(
                IllegalStateException("Video metadata unavailable. It may be private or removed.")
              )

          val author = data.optJSONObject("author")
          val musicInfo = data.optJSONObject("music_info")

          val hdPlay = normalizeMediaUrl(data.optString("hdplay"))
          val play = normalizeMediaUrl(data.optString("play"))
          val wmPlay = normalizeMediaUrl(data.optString("wmplay"))
          val music = normalizeMediaUrl(data.optString("music"))
          val originCover = normalizeMediaUrl(data.optString("origin_cover"))
          val cover = normalizeMediaUrl(data.optString("cover"))
          val bestCover = originCover ?: cover

          val imageList = mutableListOf<String>()
          val imagesArray = data.optJSONArray("images")
          if (imagesArray != null) {
            for (i in 0 until imagesArray.length()) {
              val imgUrl = normalizeMediaUrl(imagesArray.optString(i))
              if (imgUrl != null) imageList += imgUrl
            }
          }
          val isPhotoPost = imageList.isNotEmpty()

          if (hdPlay == null && play == null && wmPlay == null && music == null && imageList.isEmpty()) {
            return@withContext Result.failure(
              IllegalStateException("No downloadable media found for this TikTok link.")
            )
          }

          val hdSize = data.optLong("hd_size", 0L)
          val sdSize = data.optLong("size", 0L)
          val streamOpts = mutableListOf<com.example.data.model.MediaStreamOption>()

          val bestVideoUrl = hdPlay ?: play
          if (!isPhotoPost && bestVideoUrl != null) {
            streamOpts +=
              com.example.data.model.MediaStreamOption(
                format = com.example.data.model.DownloadFormat.MP4_4K,
                resolutionTag = "4K Auto",
                codecInfo = "Enhanced Best",
                url = bestVideoUrl,
                sizeBytes = if (hdSize > 0L) hdSize else sdSize,
                isWatermarkFree = true,
                isMuxed = true,
              )
          }
          if (!isPhotoPost && hdPlay != null) {
            streamOpts +=
              com.example.data.model.MediaStreamOption(
                format = com.example.data.model.DownloadFormat.MP4_1080P,
                resolutionTag = "1080p HD",
                codecInfo = "No WM",
                url = hdPlay,
                sizeBytes = hdSize,
                isWatermarkFree = true,
                isMuxed = true,
              )
            streamOpts +=
              com.example.data.model.MediaStreamOption(
                format = com.example.data.model.DownloadFormat.MP4_HD,
                resolutionTag = "720p HD",
                codecInfo = "No WM",
                url = hdPlay,
                sizeBytes = hdSize,
                isWatermarkFree = true,
                isMuxed = true,
              )
          }
          if (!isPhotoPost && play != null && play != hdPlay) {
            streamOpts +=
              com.example.data.model.MediaStreamOption(
                format = com.example.data.model.DownloadFormat.MP4_SD,
                resolutionTag = "Standard",
                codecInfo = "MP4",
                url = play,
                sizeBytes = sdSize,
                isWatermarkFree = true,
                isMuxed = true,
              )
          }
          if (!isPhotoPost && wmPlay != null) {
            streamOpts +=
              com.example.data.model.MediaStreamOption(
                format = com.example.data.model.DownloadFormat.MP4_WATERMARK,
                resolutionTag = "Original WM",
                codecInfo = "MP4",
                url = wmPlay,
                sizeBytes = sdSize,
                isWatermarkFree = false,
                isMuxed = true,
              )
          }
          if (music != null) {
            streamOpts +=
              com.example.data.model.MediaStreamOption(
                format = com.example.data.model.DownloadFormat.MP3_AUDIO,
                resolutionTag = "MP3",
                codecInfo = "Audio",
                url = music,
                sizeBytes = 0L,
                isWatermarkFree = true,
                isMuxed = true,
              )
          }
          val primaryImage = imageList.firstOrNull() ?: bestCover
          if (primaryImage != null) {
            streamOpts +=
              com.example.data.model.MediaStreamOption(
                format = com.example.data.model.DownloadFormat.IMAGE_HD_ORIGINAL,
                resolutionTag = "Original HD",
                codecInfo = if (imageList.size > 1) "${imageList.size} Photos" else "HD Photo",
                url = primaryImage,
                sizeBytes = 0L,
                isWatermarkFree = true,
                isMuxed = true,
              )
          }

          val cleanedTitle =
            com.example.util.Formatters.cleanMediaTitle(
              data.optString("title"),
              fallback = if (isPhotoPost) "TikTok Photo" else "TikTok Video",
            )

          val resolutionTag =
            when {
              isPhotoPost && imageList.size > 1 -> "${imageList.size} HD Photos"
              isPhotoPost -> "Original HD Photo"
              hdPlay != null -> "Original HD · 4K Auto"
              else -> "Original MP4"
            }

          val metadata =
            TikTokMediaMetadata(
              videoId = data.optString("id").ifBlank { System.currentTimeMillis().toString() },
              sourceUrl = canonicalUrl,
              title = cleanedTitle,
              authorName = author?.optString("nickname")?.ifBlank { "Creator" } ?: "Creator",
              authorHandle =
                author?.optString("unique_id")?.let { if (it.isNotBlank()) "@$it" else "" } ?: "",
              authorAvatarUrl = normalizeMediaUrl(author?.optString("avatar")),
              coverUrl = primaryImage,
              durationSeconds = data.optInt("duration", 0),
              hdVideoUrl = if (isPhotoPost) null else (hdPlay ?: play),
              sdVideoUrl = if (isPhotoPost) null else play,
              watermarkedVideoUrl = if (isPhotoPost) null else wmPlay,
              audioUrl = music,
              hdSizeBytes = hdSize,
              sdSizeBytes = sdSize,
              audioSizeBytes = 0L,
              musicTitle = musicInfo?.optString("title")?.takeIf { it.isNotBlank() },
              musicAuthor = musicInfo?.optString("author")?.takeIf { it.isNotBlank() },
              streamOptions = streamOpts,
              imageUrls = imageList,
              isPhotoPost = isPhotoPost,
              originalResolutionLabel = resolutionTag,
            )

          Result.success(metadata)
        }
      } catch (e: IOException) {
        Result.failure(
          IOException("Network error while analyzing link. Check your connection.", e)
        )
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(e.message ?: "Unexpected error resolving TikTok video.", e)
        )
      }
    }

  private fun resolveRedirectsIfShortLink(url: String): String {
    val isShort =
      url.contains("vm.tiktok.com", ignoreCase = true) ||
        url.contains("vt.tiktok.com", ignoreCase = true) ||
        url.contains("tiktok.com/t/", ignoreCase = true)
    if (!isShort) return url

    return try {
      val req = Request.Builder().url(url).head().header("User-Agent", USER_AGENT).build()
      client.newCall(req).execute().use { resp ->
        resp.request.url.toString().substringBefore("?").ifBlank { url }
      }
    } catch (_: Exception) {
      url
    }
  }

  private fun normalizeMediaUrl(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty() || trimmed == "null") return null
    return when {
      trimmed.startsWith("https://") -> trimmed
      trimmed.startsWith("http://") -> "https://" + trimmed.removePrefix("http://")
      trimmed.startsWith("/") -> "https://www.tikwm.com$trimmed"
      else -> trimmed
    }
  }
}
