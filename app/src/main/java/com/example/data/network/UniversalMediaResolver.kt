package com.example.data.network

import com.example.data.model.DownloadFormat
import com.example.data.model.MediaPlatform
import com.example.data.model.MediaStreamOption
import com.example.data.model.TikTokMediaMetadata
import com.example.data.model.TrendingVideoItem
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

class UniversalMediaResolver(
  private val tikTokResolver: TikTokResolverService = TikTokResolverService(),
  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build(),
) {

  companion object {
    private const val MOBILE_UA =
      "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    private const val DESKTOP_UA =
      "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private val ANY_HTTP_URL = Regex("""https?://[^\s"'<>\]\)]+""", RegexOption.IGNORE_CASE)
    private val YT_ID_REGEX =
      Regex("""(?:v=|/shorts/|youtu\.be/|/embed/|/live/)([A-Za-z0-9_-]{11})""")
    private val PIPED_HOSTS =
      listOf("https://pipedapi.kavin.rocks", "https://pipedapi.adminforge.de")
    private val INVIDIOUS_HOSTS =
      listOf("https://inv.nadeko.net", "https://iv.datura.network")
  }

  fun extractAnyUrl(rawInput: String): String? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null
    val match = ANY_HTTP_URL.find(trimmed)?.value ?: return null
    return match.trimEnd('.', ',', ';', ')', ']', '"', '\'')
  }

  suspend fun resolve(rawInput: String): Result<TikTokMediaMetadata> =
    withContext(Dispatchers.IO) {
      val cleanUrl =
        extractAnyUrl(rawInput)
          ?: return@withContext Result.failure(
            IllegalArgumentException(
              "Paste a valid YouTube, TikTok, Facebook, Instagram, or video website link."
            )
          )

      when (MediaPlatform.detectFromUrl(cleanUrl)) {
        MediaPlatform.TIKTOK -> tikTokResolver.resolve(cleanUrl)
        MediaPlatform.YOUTUBE -> resolveYouTube(cleanUrl)
        MediaPlatform.FACEBOOK -> resolveFacebook(cleanUrl)
        MediaPlatform.INSTAGRAM -> resolveInstagram(cleanUrl)
        MediaPlatform.DIRECT_MEDIA -> resolveDirectMediaUrl(cleanUrl, cleanUrl)
        MediaPlatform.CHROME_WEB -> resolveWebsiteVideo(cleanUrl)
      }
    }

  suspend fun buildFromBrowserDetectedStreams(
    pageUrl: String,
    pageTitle: String,
    detectedUrls: List<String>,
  ): TikTokMediaMetadata =
    withContext(Dispatchers.IO) {
      val platform = MediaPlatform.detectFromUrl(pageUrl)
      val cleanUrls = detectedUrls.distinct().take(12)
      val options = mutableListOf<MediaStreamOption>()

      cleanUrls.forEachIndexed { idx, mediaUrl ->
        val size = probeContentLength(mediaUrl)
        val lower = mediaUrl.lowercase()
        val isAudio =
          lower.contains(".mp3") || lower.contains(".m4a") || lower.contains("mime=audio")
        val format =
          when {
            isAudio && lower.contains(".m4a") -> DownloadFormat.M4A_AUDIO
            isAudio -> DownloadFormat.MP3_AUDIO
            lower.contains("2160") || lower.contains("4k") -> DownloadFormat.MP4_4K
            lower.contains("1440") || lower.contains("2k") -> DownloadFormat.MP4_2K
            lower.contains("1080") -> DownloadFormat.MP4_1080P
            lower.contains("720") || idx == 0 -> DownloadFormat.MP4_HD
            lower.contains("480") -> DownloadFormat.MP4_480P
            else -> DownloadFormat.MP4_SD
          }
        options +=
          MediaStreamOption(
            format = format,
            resolutionTag = format.resolutionLabel,
            codecInfo = if (lower.contains(".m3u8")) "HLS" else if (isAudio) format.shortTag else "MP4",
            url = mediaUrl,
            sizeBytes = size,
            isWatermarkFree = true,
          )
      }

      val distinctOptions = options.distinctBy { it.url }
      val firstVideo = distinctOptions.firstOrNull { !it.format.isAudio }
      val firstAudio = distinctOptions.firstOrNull { it.format.isAudio }
      val host = runCatching { URI(pageUrl).host ?: "Web" }.getOrDefault("Web").removePrefix("www.")

      TikTokMediaMetadata(
        videoId = "web_${pageUrl.hashCode().toUInt()}",
        sourceUrl = pageUrl,
        title = pageTitle.ifBlank { "Detected Video ($host)" },
        authorName = host,
        authorHandle = host,
        authorAvatarUrl = null,
        coverUrl = null,
        durationSeconds = 0,
        hdVideoUrl = firstVideo?.url,
        sdVideoUrl = distinctOptions.lastOrNull { !it.format.isAudio }?.url,
        watermarkedVideoUrl = null,
        audioUrl = firstAudio?.url,
        hdSizeBytes = firstVideo?.sizeBytes ?: 0L,
        sdSizeBytes = 0L,
        audioSizeBytes = firstAudio?.sizeBytes ?: 0L,
        musicTitle = null,
        musicAuthor = null,
        platform = platform,
        streamOptions = distinctOptions,
      )
    }

  suspend fun fetchTrendingVideos(): Result<List<TrendingVideoItem>> =
    withContext(Dispatchers.IO) {
      for (host in PIPED_HOSTS) {
        try {
          val req =
            Request.Builder()
              .url("$host/trending?region=US")
              .header("User-Agent", MOBILE_UA)
              .build()
          client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) continue
            val body = resp.body?.string() ?: continue
            val arr = JSONArray(body)
            val list = parsePipedVideoArray(arr)
            if (list.isNotEmpty()) return@withContext Result.success(list)
          }
        } catch (_: Exception) {
          // Try next endpoint
        }
      }

      for (host in INVIDIOUS_HOSTS) {
        try {
          val req =
            Request.Builder()
              .url("$host/api/v1/trending?region=US")
              .header("User-Agent", MOBILE_UA)
              .build()
          client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) continue
            val body = resp.body?.string() ?: continue
            val arr = JSONArray(body)
            val list = parseInvidiousVideoArray(arr)
            if (list.isNotEmpty()) return@withContext Result.success(list)
          }
        } catch (_: Exception) {
          // Try next endpoint
        }
      }

      Result.failure(IOException("Unable to load trending feed right now."))
    }

  suspend fun searchVideos(query: String): Result<List<TrendingVideoItem>> =
    withContext(Dispatchers.IO) {
      val encoded = URLEncoder.encode(query.trim(), "UTF-8")
      for (host in PIPED_HOSTS) {
        try {
          val req =
            Request.Builder()
              .url("$host/search?q=$encoded&filter=videos")
              .header("User-Agent", MOBILE_UA)
              .build()
          client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) continue
            val body = resp.body?.string() ?: continue
            val root = JSONObject(body)
            val arr = root.optJSONArray("items") ?: continue
            val list = parsePipedVideoArray(arr)
            if (list.isNotEmpty()) return@withContext Result.success(list)
          }
        } catch (_: Exception) {
          // Try next host
        }
      }

      for (host in INVIDIOUS_HOSTS) {
        try {
          val req =
            Request.Builder()
              .url("$host/api/v1/search?q=$encoded&type=video")
              .header("User-Agent", MOBILE_UA)
              .build()
          client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) continue
            val body = resp.body?.string() ?: continue
            val arr = JSONArray(body)
            val list = parseInvidiousVideoArray(arr)
            if (list.isNotEmpty()) return@withContext Result.success(list)
          }
        } catch (_: Exception) {
          // Try next host
        }
      }

      Result.failure(IOException("Search unavailable right now. Try the Browser tab."))
    }

  private fun parsePipedVideoArray(arr: JSONArray): List<TrendingVideoItem> {
    val result = mutableListOf<TrendingVideoItem>()
    for (i in 0 until arr.length().coerceAtMost(24)) {
      val obj = arr.optJSONObject(i) ?: continue
      val relUrl = obj.optString("url")
      val videoId = relUrl.substringAfter("v=").substringBefore("&").ifBlank { continue }
      val title = obj.optString("title").ifBlank { continue }
      val author = obj.optString("uploaderName").ifBlank { "Creator" }
      val thumb = obj.optString("thumbnail").takeIf { it.startsWith("http") }
      val duration = obj.optInt("duration", 0)
      val views = obj.optLong("views", -1L)
      val viewsLabel = if (views > 0L) formatCompactViews(views) else ""
      result +=
        TrendingVideoItem(
          id = videoId,
          title = title,
          author = author,
          thumbnailUrl = thumb,
          durationSeconds = duration,
          sourceUrl = "https://www.youtube.com/watch?v=$videoId",
          platform = MediaPlatform.YOUTUBE,
          viewsLabel = viewsLabel,
        )
    }
    return result
  }

  private fun parseInvidiousVideoArray(arr: JSONArray): List<TrendingVideoItem> {
    val result = mutableListOf<TrendingVideoItem>()
    for (i in 0 until arr.length().coerceAtMost(24)) {
      val obj = arr.optJSONObject(i) ?: continue
      val videoId = obj.optString("videoId").ifBlank { continue }
      val title = obj.optString("title").ifBlank { continue }
      val author = obj.optString("author").ifBlank { "Creator" }
      val thumbs = obj.optJSONArray("videoThumbnails")
      val thumb =
        thumbs?.optJSONObject(0)?.optString("url")?.takeIf { it.startsWith("http") }
          ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
      val duration = obj.optInt("lengthSeconds", 0)
      val views = obj.optLong("viewCount", -1L)
      result +=
        TrendingVideoItem(
          id = videoId,
          title = title,
          author = author,
          thumbnailUrl = thumb,
          durationSeconds = duration,
          sourceUrl = "https://www.youtube.com/watch?v=$videoId",
          platform = MediaPlatform.YOUTUBE,
          viewsLabel = if (views > 0L) formatCompactViews(views) else "",
        )
    }
    return result
  }

  private fun formatCompactViews(views: Long): String {
    return when {
      views >= 1_000_000 -> String.format("%.1fM views", views / 1_000_000f)
      views >= 1_000 -> String.format("%.1fK views", views / 1_000f)
      else -> "$views views"
    }
  }

  private fun resolveYouTube(url: String): Result<TikTokMediaMetadata> {
    val videoId =
      YT_ID_REGEX.find(url)?.groupValues?.getOrNull(1)
        ?: return Result.failure(IllegalArgumentException("Invalid YouTube video URL."))

    val canonical = "https://www.youtube.com/watch?v=$videoId"
    var title = "YouTube Video"
    var author = "YouTube Creator"
    var coverUrl: String? = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
    var duration = 0
    val streamOptions = mutableListOf<MediaStreamOption>()

    // 1. Try Piped streams endpoint (gives full muxed/adaptive quality URLs + sizes)
    for (host in PIPED_HOSTS) {
      try {
        val req =
          Request.Builder().url("$host/streams/$videoId").header("User-Agent", MOBILE_UA).build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) continue
          val raw = resp.body?.string() ?: continue
          val root = JSONObject(raw)
          if (root.has("error")) continue

          title = root.optString("title").ifBlank { title }
          author = root.optString("uploader").ifBlank { author }
          coverUrl = root.optString("thumbnailUrl").takeIf { it.startsWith("http") } ?: coverUrl
          duration = root.optInt("duration", duration)

          val videoStreams = root.optJSONArray("videoStreams")
          if (videoStreams != null) {
            for (i in 0 until videoStreams.length()) {
              val s = videoStreams.optJSONObject(i) ?: continue
              val streamUrl = s.optString("url").takeIf { it.startsWith("http") } ?: continue
              val quality = s.optString("quality").lowercase()
              val videoOnly = s.optBoolean("videoOnly", false)
              val mime = s.optString("mimeType").lowercase()
              if (videoOnly && mime.contains("webm")) continue
              val format = mapQualityToFormat(quality) ?: continue
              val size = s.optLong("contentLength", 0L).let { if (it > 0) it else 0L }
              if (streamOptions.none { it.format == format } || !videoOnly) {
                streamOptions.removeAll { it.format == format && videoOnly }
                streamOptions +=
                  MediaStreamOption(
                    format = format,
                    resolutionTag = format.resolutionLabel,
                    codecInfo = if (videoOnly) "MP4 Video" else "MP4",
                    url = streamUrl,
                    sizeBytes = size,
                    isWatermarkFree = true,
                  )
              }
            }
          }

          val audioStreams = root.optJSONArray("audioStreams")
          if (audioStreams != null) {
            for (i in 0 until audioStreams.length()) {
              val a = audioStreams.optJSONObject(i) ?: continue
              val streamUrl = a.optString("url").takeIf { it.startsWith("http") } ?: continue
              val mime = a.optString("mimeType").lowercase()
              val size = a.optLong("contentLength", 0L).let { if (it > 0) it else 0L }
              val fmt = if (mime.contains("mp4") || mime.contains("m4a")) DownloadFormat.M4A_AUDIO else DownloadFormat.MP3_AUDIO
              if (streamOptions.none { it.format.isAudio }) {
                streamOptions +=
                  MediaStreamOption(
                    format = fmt,
                    resolutionTag = fmt.shortTag,
                    codecInfo = fmt.shortTag,
                    url = streamUrl,
                    sizeBytes = size,
                    isWatermarkFree = true,
                  )
              }
            }
          }
          if (streamOptions.isNotEmpty()) break
        }
      } catch (_: Exception) {
        // Fallback to next host
      }
    }

    // 2. Fallback to Invidious API if Piped failed
    if (streamOptions.isEmpty()) {
      for (host in INVIDIOUS_HOSTS) {
        try {
          val req =
            Request.Builder()
              .url("$host/api/v1/videos/$videoId")
              .header("User-Agent", MOBILE_UA)
              .build()
          client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) continue
            val raw = resp.body?.string() ?: continue
            val root = JSONObject(raw)
            title = root.optString("title").ifBlank { title }
            author = root.optString("author").ifBlank { author }
            duration = root.optInt("lengthSeconds", duration)

            val formatStreams = root.optJSONArray("formatStreams")
            if (formatStreams != null) {
              for (i in 0 until formatStreams.length()) {
                val f = formatStreams.optJSONObject(i) ?: continue
                val streamUrl = f.optString("url").takeIf { it.startsWith("http") } ?: continue
                val quality = f.optString("qualityLabel").lowercase()
                val fmt = mapQualityToFormat(quality) ?: DownloadFormat.MP4_HD
                val size = f.optString("clen").toLongOrNull() ?: 0L
                streamOptions +=
                  MediaStreamOption(
                    format = fmt,
                    resolutionTag = fmt.resolutionLabel,
                    codecInfo = "MP4",
                    url = streamUrl,
                    sizeBytes = size,
                  )
              }
            }
            if (streamOptions.isNotEmpty()) break
          }
        } catch (_: Exception) {
          // Try next
        }
      }
    }

    if (streamOptions.isEmpty()) {
      return Result.failure(
        IllegalStateException(
          "YouTube stream blocked by server protection. Open the video in the Browser tab and press play to capture its stream."
        )
      )
    }

    val sorted = streamOptions.distinctBy { it.format }.sortedBy { it.format.ordinal }
    val bestVideo = sorted.firstOrNull { !it.format.isAudio }
    val sdVideo = sorted.lastOrNull { !it.format.isAudio }
    val audio = sorted.firstOrNull { it.format.isAudio }

    return Result.success(
      TikTokMediaMetadata(
        videoId = videoId,
        sourceUrl = canonical,
        title = title,
        authorName = author,
        authorHandle = author,
        authorAvatarUrl = null,
        coverUrl = coverUrl,
        durationSeconds = duration,
        hdVideoUrl = bestVideo?.url,
        sdVideoUrl = sdVideo?.url,
        watermarkedVideoUrl = null,
        audioUrl = audio?.url,
        hdSizeBytes = bestVideo?.sizeBytes ?: 0L,
        sdSizeBytes = sdVideo?.sizeBytes ?: 0L,
        audioSizeBytes = audio?.sizeBytes ?: 0L,
        musicTitle = null,
        musicAuthor = null,
        platform = MediaPlatform.YOUTUBE,
        streamOptions = sorted,
      )
    )
  }

  private fun resolveFacebook(url: String): Result<TikTokMediaMetadata> {
    val html =
      fetchPageHtml(url, DESKTOP_UA) ?: fetchPageHtml(url, MOBILE_UA)
        ?: return Result.failure(
          IOException("Unable to load Facebook post. Open it in the Browser tab to capture the video.")
        )

    val hdUrl =
      extractFirstMatch(
        html,
        listOf(
          Regex(""""browser_native_hd_url"\s*:\s*"([^"]+)""""),
          Regex(""""playable_url_quality_hd"\s*:\s*"([^"]+)""""),
          Regex("""hd_src\s*:\s*"([^"]+)""""),
        ),
      )
    val sdUrl =
      extractFirstMatch(
        html,
        listOf(
          Regex(""""browser_native_sd_url"\s*:\s*"([^"]+)""""),
          Regex(""""playable_url"\s*:\s*"([^"]+)""""),
          Regex("""sd_src\s*:\s*"([^"]+)""""),
          Regex("""<meta[^>]+property=["']og:video(?::secure_url)?["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
        ),
      )

    val options = mutableListOf<MediaStreamOption>()
    if (!hdUrl.isNullOrBlank()) {
      val cleanHd = unescapeHtmlJsonUrl(hdUrl)
      options +=
        MediaStreamOption(
          format = DownloadFormat.MP4_1080P,
          resolutionTag = "1080p",
          codecInfo = "MP4 HD",
          url = cleanHd,
          sizeBytes = probeContentLength(cleanHd),
        )
    }
    if (!sdUrl.isNullOrBlank()) {
      val cleanSd = unescapeHtmlJsonUrl(sdUrl)
      if (options.none { it.url == cleanSd }) {
        options +=
          MediaStreamOption(
            format = DownloadFormat.MP4_HD,
            resolutionTag = "720p",
            codecInfo = "MP4",
            url = cleanSd,
            sizeBytes = probeContentLength(cleanSd),
          )
      }
    }

    if (options.isEmpty()) {
      return Result.failure(
        IllegalStateException(
          "Facebook video is private or login-gated. Open it in the Browser tab and tap play."
        )
      )
    }

    val title = extractMetaTag(html, "og:title") ?: extractHtmlTitle(html) ?: "Facebook Video"
    val cover = extractMetaTag(html, "og:image")?.let { unescapeHtmlJsonUrl(it) }

    return Result.success(
      TikTokMediaMetadata(
        videoId = "fb_${url.hashCode().toUInt()}",
        sourceUrl = url,
        title = title,
        authorName = "Facebook",
        authorHandle = "Facebook Video",
        authorAvatarUrl = null,
        coverUrl = cover,
        durationSeconds = 0,
        hdVideoUrl = options.first().url,
        sdVideoUrl = options.last().url,
        watermarkedVideoUrl = null,
        audioUrl = null,
        hdSizeBytes = options.first().sizeBytes,
        sdSizeBytes = options.last().sizeBytes,
        audioSizeBytes = 0L,
        musicTitle = null,
        musicAuthor = null,
        platform = MediaPlatform.FACEBOOK,
        streamOptions = options,
      )
    )
  }

  private fun resolveInstagram(url: String): Result<TikTokMediaMetadata> {
    val cleanBase = url.substringBefore("?").trimEnd('/')
    val embedUrl = "$cleanBase/embed/captioned/"
    val html =
      fetchPageHtml(embedUrl, MOBILE_UA) ?: fetchPageHtml(url, MOBILE_UA)
        ?: return Result.failure(
          IOException("Unable to load Instagram link. Open it in the Browser tab to capture the video.")
        )

    val videoUrl =
      extractFirstMatch(
        html,
        listOf(
          Regex(""""video_url"\s*:\s*"([^"]+)""""),
          Regex("""<meta[^>]+property=["']og:video(?::secure_url)?["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
          Regex("""<video[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
          Regex("""https?:\\?/\\?/[^"'\s]+\.mp4[^"'\s]*"""),
        ),
      )?.let { unescapeHtmlJsonUrl(it) }

    if (videoUrl.isNullOrBlank()) {
      return Result.failure(
        IllegalStateException(
          "Instagram post requires login or has no public video stream. Open it in the Browser tab."
        )
      )
    }

    val size = probeContentLength(videoUrl)
    val option =
      MediaStreamOption(
        format = DownloadFormat.MP4_1080P,
        resolutionTag = "1080p",
        codecInfo = "MP4 HD",
        url = videoUrl,
        sizeBytes = size,
      )
    val title = extractMetaTag(html, "og:title") ?: extractHtmlTitle(html) ?: "Instagram Reel"
    val cover = extractMetaTag(html, "og:image")?.let { unescapeHtmlJsonUrl(it) }

    return Result.success(
      TikTokMediaMetadata(
        videoId = "ig_${cleanBase.hashCode().toUInt()}",
        sourceUrl = url,
        title = title,
        authorName = "Instagram",
        authorHandle = "Instagram Reel",
        authorAvatarUrl = null,
        coverUrl = cover,
        durationSeconds = 0,
        hdVideoUrl = videoUrl,
        sdVideoUrl = videoUrl,
        watermarkedVideoUrl = null,
        audioUrl = null,
        hdSizeBytes = size,
        sdSizeBytes = size,
        audioSizeBytes = 0L,
        musicTitle = null,
        musicAuthor = null,
        platform = MediaPlatform.INSTAGRAM,
        streamOptions = listOf(option),
      )
    )
  }

  private fun resolveDirectMediaUrl(url: String, sourcePage: String): Result<TikTokMediaMetadata> {
    val size = probeContentLength(url)
    val lower = url.lowercase()
    val isAudio = lower.contains(".mp3") || lower.contains(".m4a")
    val format =
      when {
        lower.contains(".m4a") -> DownloadFormat.M4A_AUDIO
        isAudio -> DownloadFormat.MP3_AUDIO
        else -> DownloadFormat.MP4_HD
      }
    val fileNameHint =
      runCatching { URI(url).path.substringAfterLast('/').substringBefore('?') }
        .getOrDefault("")
        .ifBlank { "Web Video" }

    val option =
      MediaStreamOption(
        format = format,
        resolutionTag = format.resolutionLabel,
        codecInfo = format.extension.uppercase(),
        url = url,
        sizeBytes = size,
      )
    return Result.success(
      TikTokMediaMetadata(
        videoId = "dir_${url.hashCode().toUInt()}",
        sourceUrl = sourcePage,
        title = fileNameHint,
        authorName = runCatching { URI(url).host ?: "Web" }.getOrDefault("Web"),
        authorHandle = "Direct Download",
        authorAvatarUrl = null,
        coverUrl = null,
        durationSeconds = 0,
        hdVideoUrl = if (!isAudio) url else null,
        sdVideoUrl = null,
        watermarkedVideoUrl = null,
        audioUrl = if (isAudio) url else null,
        hdSizeBytes = if (!isAudio) size else 0L,
        sdSizeBytes = 0L,
        audioSizeBytes = if (isAudio) size else 0L,
        musicTitle = null,
        musicAuthor = null,
        platform = MediaPlatform.DIRECT_MEDIA,
        streamOptions = listOf(option),
      )
    )
  }

  private fun resolveWebsiteVideo(url: String): Result<TikTokMediaMetadata> {
    // Check if the URL itself returns video/audio content-type directly
    try {
      val headReq = Request.Builder().url(url).head().header("User-Agent", MOBILE_UA).build()
      client.newCall(headReq).execute().use { resp ->
        val ct = resp.header("Content-Type")?.lowercase().orEmpty()
        if (ct.startsWith("video/") || ct.startsWith("audio/")) {
          return resolveDirectMediaUrl(url, url)
        }
      }
    } catch (_: Exception) {
      // Proceed to HTML scrape
    }

    val html =
      fetchPageHtml(url, MOBILE_UA)
        ?: return Result.failure(
          IOException("Could not reach website. Try opening it inside the Browser tab.")
        )

    val foundUrls = mutableListOf<String>()
    val regexCandidates =
      listOf(
        Regex("""<meta[^>]+property=["']og:video(?::secure_url)?["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
        Regex("""<meta[^>]+name=["']twitter:player:stream["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
        Regex(""""contentUrl"\s*:\s*"([^"]+)""""),
        Regex("""<(?:video|source)[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
        Regex("""https?://[^\s"'<>\\]+\.(?:mp4|webm|m4v|mov|mp3|m4a)(?:\?[^\s"'<>\\]*)?""", RegexOption.IGNORE_CASE),
      )
    for (regex in regexCandidates) {
      regex.findAll(html).forEach { match ->
        val rawCandidate = match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() } ?: match.value
        val resolved = resolveRelativeUrl(url, unescapeHtmlJsonUrl(rawCandidate))
        if (resolved.startsWith("http") && !resolved.endsWith(".js") && !resolved.endsWith(".css")) {
          foundUrls += resolved
        }
      }
    }

    val uniqueStreams = foundUrls.distinct().take(6)
    if (uniqueStreams.isEmpty()) {
      return Result.failure(
        IllegalStateException(
          "No embedded video found in static HTML. Open this link in the Browser tab and press play so YodaSave can detect the video stream."
        )
      )
    }

    val options =
      uniqueStreams.mapIndexed { idx, stream ->
        val isAudio = stream.lowercase().let { it.contains(".mp3") || it.contains(".m4a") }
        val fmt =
          when {
            stream.lowercase().contains(".m4a") -> DownloadFormat.M4A_AUDIO
            isAudio -> DownloadFormat.MP3_AUDIO
            idx == 0 -> DownloadFormat.MP4_HD
            else -> DownloadFormat.MP4_SD
          }
        MediaStreamOption(
          format = fmt,
          resolutionTag = fmt.resolutionLabel,
          codecInfo = fmt.extension.uppercase(),
          url = stream,
          sizeBytes = probeContentLength(stream),
        )
      }

    val title = extractMetaTag(html, "og:title") ?: extractHtmlTitle(html) ?: "Web Video"
    val cover = extractMetaTag(html, "og:image")?.let { resolveRelativeUrl(url, it) }
    val host = runCatching { URI(url).host ?: "Web" }.getOrDefault("Web").removePrefix("www.")

    return Result.success(
      TikTokMediaMetadata(
        videoId = "web_${url.hashCode().toUInt()}",
        sourceUrl = url,
        title = title,
        authorName = host,
        authorHandle = host,
        authorAvatarUrl = null,
        coverUrl = cover,
        durationSeconds = 0,
        hdVideoUrl = options.firstOrNull { !it.format.isAudio }?.url,
        sdVideoUrl = options.lastOrNull { !it.format.isAudio }?.url,
        watermarkedVideoUrl = null,
        audioUrl = options.firstOrNull { it.format.isAudio }?.url,
        hdSizeBytes = options.firstOrNull { !it.format.isAudio }?.sizeBytes ?: 0L,
        sdSizeBytes = 0L,
        audioSizeBytes = options.firstOrNull { it.format.isAudio }?.sizeBytes ?: 0L,
        musicTitle = null,
        musicAuthor = null,
        platform = MediaPlatform.CHROME_WEB,
        streamOptions = options,
      )
    )
  }

  private fun mapQualityToFormat(qualityLabel: String): DownloadFormat? {
    return when {
      qualityLabel.contains("2160") || qualityLabel.contains("4k") -> DownloadFormat.MP4_4K
      qualityLabel.contains("1440") || qualityLabel.contains("2k") -> DownloadFormat.MP4_2K
      qualityLabel.contains("1080") -> DownloadFormat.MP4_1080P
      qualityLabel.contains("720") -> DownloadFormat.MP4_HD
      qualityLabel.contains("480") -> DownloadFormat.MP4_480P
      qualityLabel.contains("360") -> DownloadFormat.MP4_SD
      else -> null
    }
  }

  private fun fetchPageHtml(url: String, userAgent: String): String? {
    return try {
      val req =
        Request.Builder()
          .url(url)
          .header("User-Agent", userAgent)
          .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
          .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return null
        resp.body?.string()?.take(650_000)
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun probeContentLength(url: String): Long {
    return try {
      val req = Request.Builder().url(url).head().header("User-Agent", MOBILE_UA).build()
      client.newCall(req).execute().use { resp ->
        resp.header("Content-Length")?.toLongOrNull() ?: 0L
      }
    } catch (_: Exception) {
      0L
    }
  }

  private fun extractFirstMatch(text: String, regexes: List<Regex>): String? {
    for (r in regexes) {
      val found = r.find(text)?.groupValues?.getOrNull(1)
      if (!found.isNullOrBlank()) return found
    }
    return null
  }

  private fun extractMetaTag(html: String, propertyName: String): String? {
    val p1 =
      Regex(
        """<meta[^>]+(?:property|name)=["']$propertyName["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE,
      )
    val p2 =
      Regex(
        """<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']$propertyName["']""",
        RegexOption.IGNORE_CASE,
      )
    return p1.find(html)?.groupValues?.getOrNull(1)?.trim()
      ?: p2.find(html)?.groupValues?.getOrNull(1)?.trim()
  }

  private fun extractHtmlTitle(html: String): String? {
    val m = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(html)
    return m?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
  }

  private fun unescapeHtmlJsonUrl(raw: String): String {
    return raw
      .replace("\\u002F", "/")
      .replace("\\u0026", "&")
      .replace("\\u003D", "=")
      .replace("\\/", "/")
      .replace("&amp;", "&")
      .trim()
  }

  private fun resolveRelativeUrl(baseUrl: String, candidate: String): String {
    if (candidate.startsWith("http://") || candidate.startsWith("https://")) return candidate
    if (candidate.startsWith("//")) return "https:$candidate"
    return try {
      URI(baseUrl).resolve(candidate).toString()
    } catch (_: Exception) {
      candidate
    }
  }
}
