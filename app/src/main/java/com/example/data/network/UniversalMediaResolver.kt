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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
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

  private data class InnerTubeClientProfile(
    val clientName: String,
    val clientNameId: String,
    val clientVersion: String,
    val userAgent: String,
    val extraClientFields: Map<String, Any> = emptyMap(),
    val thirdPartyEmbedUrl: String? = null,
    val sendWebOrigin: Boolean = false,
  )

  @Volatile private var cachedVisitorData: String? = null
  @Volatile private var cachedVisitorDataAtMs: Long = 0L

  companion object {
    private const val MOBILE_UA =
      "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    private const val DESKTOP_UA =
      "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val ANY_HTTP_URL = Regex("""https?://[^\s"'<>\]\)]+""", RegexOption.IGNORE_CASE)
    private val YT_ID_REGEX =
      Regex("""(?:[?&]v=|/shorts/|youtu\.be/|/embed/|/live/|/v/)([A-Za-z0-9_-]{11})""")

    private val PIPED_HOSTS =
      listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.adminforge.de",
        "https://api.piped.private.coffee",
        "https://pipedapi.drgns.space",
      )
    private val INVIDIOUS_HOSTS =
      listOf(
        "https://inv.nadeko.net",
        "https://yewtu.be",
        "https://invidious.nerdvpn.de",
        "https://iv.datura.network",
      )
    private val YT_PUBLIC_FEED_URLS =
      listOf(
        "https://www.youtube.com/feeds/videos.xml?channel_id=UC-9-kyTW8ZkZNDHQJ6FgpwQ",
        "https://www.youtube.com/feeds/videos.xml?channel_id=UCOpNcN46UbXVtpKMrmU4Abg",
        "https://www.youtube.com/feeds/videos.xml?channel_id=UC4R8DWoMoI7CAwX8_LjQHig",
      )

    private val INNERTUBE_PLAYER_PROFILES =
      listOf(
        InnerTubeClientProfile(
          clientName = "ANDROID_VR",
          clientNameId = "28",
          clientVersion = "1.61.48",
          userAgent =
            "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 14; en_US; Quest 3; Build/UP1A.231005.007.A1) gzip",
          extraClientFields =
            mapOf(
              "deviceMake" to "Oculus",
              "deviceModel" to "Quest 3",
              "osName" to "Android",
              "osVersion" to "14",
              "androidSdkVersion" to 34,
            ),
        ),
        InnerTubeClientProfile(
          clientName = "IOS",
          clientNameId = "5",
          clientVersion = "20.10.4",
          userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X)",
          extraClientFields =
            mapOf(
              "deviceMake" to "Apple",
              "deviceModel" to "iPhone16,2",
              "osName" to "iPhone",
              "osVersion" to "18.3.2.22D82",
            ),
        ),
        InnerTubeClientProfile(
          clientName = "ANDROID",
          clientNameId = "3",
          clientVersion = "20.10.38",
          userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
          extraClientFields =
            mapOf(
              "deviceMake" to "Google",
              "deviceModel" to "Pixel 8",
              "osName" to "Android",
              "osVersion" to "14",
              "androidSdkVersion" to 34,
            ),
        ),
        InnerTubeClientProfile(
          clientName = "ANDROID_TESTSUITE",
          clientNameId = "30",
          clientVersion = "1.9",
          userAgent = "com.google.android.youtube/19.29.37 (Linux; U; Android 14) gzip",
          extraClientFields = mapOf("osName" to "Android", "osVersion" to "14", "androidSdkVersion" to 34),
        ),
        InnerTubeClientProfile(
          clientName = "MWEB",
          clientNameId = "2",
          clientVersion = "2.20250214.01.00",
          userAgent = MOBILE_UA,
          extraClientFields = mapOf("platform" to "MOBILE"),
          sendWebOrigin = true,
        ),
        InnerTubeClientProfile(
          clientName = "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
          clientNameId = "85",
          clientVersion = "2.0",
          userAgent = DESKTOP_UA,
          thirdPartyEmbedUrl = "https://www.youtube.com",
          sendWebOrigin = true,
        ),
      )

    internal fun extractYouTubeVideoId(url: String): String? =
      YT_ID_REGEX.find(url)?.groupValues?.getOrNull(1)

    internal fun parseDurationToSeconds(raw: String?): Int {
      val clean = raw?.trim().orEmpty()
      if (clean.isEmpty()) return 0
      val parts = clean.split(":").mapNotNull { it.trim().toIntOrNull() }
      return when (parts.size) {
        3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
        2 -> parts[0] * 60 + parts[1]
        1 -> parts[0]
        else -> 0
      }
    }

    internal fun extractBalancedJsonString(source: String, anchorRegex: Regex): String? {
      val match = anchorRegex.find(source) ?: return null
      val startBrace = source.indexOf('{', match.range.last)
      if (startBrace < 0) return null

      var depth = 0
      var inString = false
      var escaped = false
      for (i in startBrace until source.length) {
        val ch = source[i]
        if (escaped) {
          escaped = false
          continue
        }
        if (ch == '\\' && inString) {
          escaped = true
          continue
        }
        if (ch == '"') {
          inString = !inString
          continue
        }
        if (!inString) {
          if (ch == '{') depth++
          else if (ch == '}') {
            depth--
            if (depth == 0) {
              return source.substring(startBrace, i + 1)
            }
          }
        }
      }
      return null
    }

    internal fun extractBalancedJsonObject(source: String, anchorRegex: Regex): JSONObject? {
      val slice = extractBalancedJsonString(source, anchorRegex) ?: return null
      return runCatching { JSONObject(slice) }.getOrNull()
    }

    internal fun parseYouTubeAtomFeed(xml: String): List<TrendingVideoItem> {
      val entries = Regex("<entry>(.*?)</entry>", setOf(RegexOption.DOT_MATCHES_ALL)).findAll(xml)
      val out = mutableListOf<TrendingVideoItem>()
      for (entry in entries) {
        val block = entry.groupValues[1]
        val videoId =
          Regex("<yt:videoId>([^<]+)</yt:videoId>").find(block)?.groupValues?.getOrNull(1)?.trim()
            ?: continue
        val rawTitle =
          Regex("<title>([^<]+)</title>").find(block)?.groupValues?.getOrNull(1)?.trim()
            ?: continue
        val author =
          Regex("<author>\\s*<name>([^<]+)</name>", setOf(RegexOption.DOT_MATCHES_ALL))
            .find(block)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?: "YouTube"
        val thumb =
          Regex("""<media:thumbnail[^>]+url=["']([^"']+)["']""")
            .find(block)
            ?.groupValues
            ?.getOrNull(1)
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        val views =
          Regex("""<media:statistics[^>]+views=["'](\d+)["']""")
            .find(block)
            ?.groupValues
            ?.getOrNull(1)
            ?.toLongOrNull()
            ?: -1L

        out +=
          TrendingVideoItem(
            id = videoId,
            title = decodeXmlEntities(rawTitle),
            author = decodeXmlEntities(author),
            thumbnailUrl = thumb,
            durationSeconds = 0,
            sourceUrl = "https://www.youtube.com/watch?v=$videoId",
            platform = MediaPlatform.YOUTUBE,
            viewsLabel = if (views > 0L) formatCompactViewsStatic(views) else "",
          )
      }
      return out
    }

    private fun decodeXmlEntities(text: String): String =
      text
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")

    private fun formatCompactViewsStatic(views: Long): String {
      return when {
        views >= 1_000_000 -> String.format("%.1fM views", views / 1_000_000f)
        views >= 1_000 -> String.format("%.1fK views", views / 1_000f)
        else -> "$views views"
      }
    }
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
      // 1. Direct YouTube InnerTube Browse (FEtrending)
      fetchYouTubeInnerTubeBrowse("FEtrending")?.takeIf { it.isNotEmpty() }?.let {
        return@withContext Result.success(it)
      }

      // 2. Direct YouTube Trending HTML scrape (ytInitialData)
      fetchPageHtml("https://www.youtube.com/feed/trending?gl=US&hl=en&persist_gl=1&persist_hl=1", DESKTOP_UA)
        ?.let { html ->
          extractBalancedJsonObject(html, Regex("""(?:var\s+)?ytInitialData\s*="""))?.let { data ->
            val items = collectYouTubeVideoRenderers(data)
            if (items.isNotEmpty()) return@withContext Result.success(items)
          }
        }

      // 3. Piped APIs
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
            val list = parsePipedVideoArray(JSONArray(body))
            if (list.isNotEmpty()) return@withContext Result.success(list)
          }
        } catch (_: Exception) {
          // Try next endpoint
        }
      }

      // 4. Invidious APIs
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
            val list = parseInvidiousVideoArray(JSONArray(body))
            if (list.isNotEmpty()) return@withContext Result.success(list)
          }
        } catch (_: Exception) {
          // Try next endpoint
        }
      }

      // 5. YouTube Public Atom XML Feeds (zero bot-gate fallback)
      val feedItems = mutableListOf<TrendingVideoItem>()
      for (feedUrl in YT_PUBLIC_FEED_URLS) {
        try {
          val req = Request.Builder().url(feedUrl).header("User-Agent", MOBILE_UA).build()
          client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use
            val xml = resp.body?.string() ?: return@use
            feedItems += parseYouTubeAtomFeed(xml).take(6)
          }
        } catch (_: Exception) {
          // Continue
        }
      }
      val distinctFeed = feedItems.distinctBy { it.id }
      if (distinctFeed.isNotEmpty()) {
        return@withContext Result.success(distinctFeed)
      }

      Result.failure(IOException("Unable to load trending feed right now."))
    }

  suspend fun searchVideos(query: String): Result<List<TrendingVideoItem>> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      if (trimmed.isEmpty()) return@withContext Result.success(emptyList())

      // 1. Direct YouTube InnerTube Search
      fetchYouTubeInnerTubeSearch(trimmed)?.takeIf { it.isNotEmpty() }?.let {
        return@withContext Result.success(it)
      }

      val encoded = URLEncoder.encode(trimmed, "UTF-8")

      // 2. Direct YouTube Search HTML (ytInitialData)
      fetchPageHtml("https://www.youtube.com/results?search_query=$encoded&hl=en&gl=US", DESKTOP_UA)
        ?.let { html ->
          extractBalancedJsonObject(html, Regex("""(?:var\s+)?ytInitialData\s*="""))?.let { data ->
            val items = collectYouTubeVideoRenderers(data)
            if (items.isNotEmpty()) return@withContext Result.success(items)
          }
        }

      // 3. Piped Search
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
            val arr = JSONObject(body).optJSONArray("items") ?: continue
            val list = parsePipedVideoArray(arr)
            if (list.isNotEmpty()) return@withContext Result.success(list)
          }
        } catch (_: Exception) {
          // Try next host
        }
      }

      // 4. Invidious Search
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
            val list = parseInvidiousVideoArray(JSONArray(body))
            if (list.isNotEmpty()) return@withContext Result.success(list)
          }
        } catch (_: Exception) {
          // Try next host
        }
      }

      Result.failure(IOException("Search unavailable right now. Try the Browser tab."))
    }

  private fun fetchYouTubeInnerTubeBrowse(browseId: String): List<TrendingVideoItem>? {
    val payload =
      JSONObject()
        .put(
          "context",
          JSONObject()
            .put(
              "client",
              JSONObject()
                .put("clientName", "WEB")
                .put("clientVersion", "2.20250101.00.00")
                .put("hl", "en")
                .put("gl", "US"),
            ),
        )
        .put("browseId", browseId)
        .toString()

    return postYouTubeInnerTubeJson("https://www.youtube.com/youtubei/v1/browse?prettyPrint=false", payload, DESKTOP_UA)
      ?.let { collectYouTubeVideoRenderers(it) }
  }

  private fun fetchYouTubeInnerTubeSearch(query: String): List<TrendingVideoItem>? {
    val payload =
      JSONObject()
        .put(
          "context",
          JSONObject()
            .put(
              "client",
              JSONObject()
                .put("clientName", "WEB")
                .put("clientVersion", "2.20250101.00.00")
                .put("hl", "en")
                .put("gl", "US"),
            ),
        )
        .put("query", query)
        .toString()

    return postYouTubeInnerTubeJson("https://www.youtube.com/youtubei/v1/search?prettyPrint=false", payload, DESKTOP_UA)
      ?.let { collectYouTubeVideoRenderers(it) }
  }

  private fun fetchVisitorData(): String? {
    val now = System.currentTimeMillis()
    val cached = cachedVisitorData
    if (!cached.isNullOrBlank() && now - cachedVisitorDataAtMs < 30 * 60_000L) {
      return cached
    }
    val extracted =
      try {
        val req =
          Request.Builder()
            .url("https://www.youtube.com/sw.js_data")
            .header("User-Agent", DESKTOP_UA)
            .header("Accept", "*/*")
            .build()
        client.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) return@use null
          val raw = resp.body?.string().orEmpty()
          // Look for the visitorData token (base64url string typically starting with Cgt)
          Regex(""""(Cgt[A-Za-z0-9_%-]{20,})"""").find(raw)?.groupValues?.getOrNull(1)
        }
      } catch (_: Exception) {
        null
      }
    if (!extracted.isNullOrBlank()) {
      cachedVisitorData = extracted
      cachedVisitorDataAtMs = now
    }
    return extracted ?: cached
  }

  private fun postYouTubeInnerTubeJson(
    endpoint: String,
    jsonPayload: String,
    userAgent: String,
    extraHeaders: Map<String, String> = emptyMap(),
    sendWebOrigin: Boolean = true,
  ): JSONObject? {
    return try {
      val builder =
        Request.Builder()
          .url(endpoint)
          .post(jsonPayload.toRequestBody(JSON_MEDIA_TYPE))
          .header("User-Agent", userAgent)
          .header("Content-Type", "application/json")
      if (sendWebOrigin) {
        builder.header("Origin", "https://www.youtube.com")
        builder.header("Referer", "https://www.youtube.com/")
      }
      extraHeaders.forEach { (k, v) -> builder.header(k, v) }
      client.newCall(builder.build()).execute().use { resp ->
        if (!resp.isSuccessful) return null
        val body = resp.body?.string() ?: return null
        JSONObject(body)
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun collectYouTubeVideoRenderers(root: JSONObject): List<TrendingVideoItem> {
    val results = mutableListOf<TrendingVideoItem>()
    val seen = HashSet<String>()

    fun walk(node: Any?) {
      if (results.size >= 24) return
      when (node) {
        is JSONObject -> {
          val renderer =
            node.optJSONObject("videoRenderer")
              ?: node.optJSONObject("gridVideoRenderer")
              ?: node.optJSONObject("compactVideoRenderer")
              ?: node.optJSONObject("videoWithContextRenderer")

          if (renderer != null) {
            val videoId = renderer.optString("videoId").trim()
            if (videoId.length == 11 && seen.add(videoId)) {
              val title =
                extractYtText(renderer.optJSONObject("title"))
                  ?: extractYtText(renderer.optJSONObject("headline"))
              if (!title.isNullOrBlank()) {
                val author =
                  extractYtText(renderer.optJSONObject("ownerText"))
                    ?: extractYtText(renderer.optJSONObject("shortBylineText"))
                    ?: extractYtText(renderer.optJSONObject("longBylineText"))
                    ?: "YouTube"
                val durationStr = extractYtText(renderer.optJSONObject("lengthText"))
                val viewsStr =
                  extractYtText(renderer.optJSONObject("shortViewCountText"))
                    ?: extractYtText(renderer.optJSONObject("viewCountText"))
                    ?: ""
                val thumbs = renderer.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                val thumbUrl =
                  thumbs
                    ?.optJSONObject((thumbs.length() - 1).coerceAtLeast(0))
                    ?.optString("url")
                    ?.takeIf { it.startsWith("http") }
                    ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

                results +=
                  TrendingVideoItem(
                    id = videoId,
                    title = title,
                    author = author,
                    thumbnailUrl = thumbUrl,
                    durationSeconds = parseDurationToSeconds(durationStr),
                    sourceUrl = "https://www.youtube.com/watch?v=$videoId",
                    platform = MediaPlatform.YOUTUBE,
                    viewsLabel = viewsStr,
                  )
              }
            }
          }

          val keys = node.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            if (k != "videoRenderer" && k != "gridVideoRenderer" && k != "compactVideoRenderer") {
              walk(node.opt(k))
            }
          }
        }
        is JSONArray -> {
          for (i in 0 until node.length()) {
            walk(node.opt(i))
          }
        }
      }
    }

    walk(root)
    return results
  }

  private fun extractYtText(obj: JSONObject?): String? {
    if (obj == null) return null
    val simple = obj.optString("simpleText").trim()
    if (simple.isNotEmpty()) return simple
    val runs = obj.optJSONArray("runs") ?: return null
    val sb = StringBuilder()
    for (i in 0 until runs.length()) {
      sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
    }
    return sb.toString().trim().takeIf { it.isNotEmpty() }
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
      val viewsLabel = if (views > 0L) formatCompactViewsStatic(views) else ""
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
          viewsLabel = if (views > 0L) formatCompactViewsStatic(views) else "",
        )
    }
    return result
  }

  private fun resolveYouTube(url: String): Result<TikTokMediaMetadata> {
    val videoId =
      extractYouTubeVideoId(url)
        ?: return Result.failure(
          IllegalArgumentException(
            "Paste a specific YouTube video or Shorts link (for example youtube.com/watch?v=...)."
          )
        )

    val canonical = "https://www.youtube.com/watch?v=$videoId"
    var title = "YouTube Video"
    var author = "YouTube Creator"
    var coverUrl: String? = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
    var duration = 0
    val streamOptions = mutableListOf<MediaStreamOption>()

    val visitorData = fetchVisitorData()
    var lastPlayabilityReason: String? = null
    var hlsFallback: TikTokMediaMetadata? = null

    // 1. Direct YouTube InnerTube Player API (ANDROID_VR, IOS, ANDROID, ANDROID_TESTSUITE, MWEB, TVHTML5)
    for (profile in INNERTUBE_PLAYER_PROFILES) {
      val clientJson =
        JSONObject()
          .put("clientName", profile.clientName)
          .put("clientVersion", profile.clientVersion)
          .put("hl", "en")
          .put("gl", "US")
      if (!visitorData.isNullOrBlank()) {
        clientJson.put("visitorData", visitorData)
      }
      profile.extraClientFields.forEach { (k, v) -> clientJson.put(k, v) }

      val contextJson = JSONObject().put("client", clientJson)
      if (!profile.thirdPartyEmbedUrl.isNullOrBlank()) {
        contextJson.put("thirdParty", JSONObject().put("embedUrl", profile.thirdPartyEmbedUrl))
      }

      val payload =
        JSONObject()
          .put("context", contextJson)
          .put("videoId", videoId)
          .put("contentCheckOk", true)
          .put("racyCheckOk", true)
          .toString()

      val extraHeaders = buildMap {
        put("X-YouTube-Client-Name", profile.clientNameId)
        put("X-YouTube-Client-Version", profile.clientVersion)
        if (!visitorData.isNullOrBlank()) {
          put("X-Goog-Visitor-Id", visitorData)
        }
      }

      val playerRoot =
        postYouTubeInnerTubeJson(
          endpoint = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
          jsonPayload = payload,
          userAgent = profile.userAgent,
          extraHeaders = extraHeaders,
          sendWebOrigin = profile.sendWebOrigin,
        ) ?: continue

      val playability = playerRoot.optJSONObject("playabilityStatus")
      val playStatus = playability?.optString("status").orEmpty()
      if (playStatus.isNotEmpty() && playStatus != "OK") {
        val reason = playability?.optString("reason")?.takeIf { it.isNotBlank() }
        if (reason != null && lastPlayabilityReason == null) {
          lastPlayabilityReason = reason
        }
      }

      val streamHeaders = buildMap {
        put("Accept-Encoding", "identity")
        if (profile.sendWebOrigin) {
          put("Origin", "https://www.youtube.com")
          put("Referer", "https://www.youtube.com/")
        }
      }

      val parsed =
        parseInnerTubePlayerResponse(
          root = playerRoot,
          videoId = videoId,
          canonicalUrl = canonical,
          streamUserAgent = profile.userAgent,
          streamHeaders = streamHeaders,
        )
      if (parsed != null) {
        val testUrl =
          parsed.streamOptions.firstOrNull { !it.format.isAudio && it.isMuxed && !it.url.contains(".m3u8") }?.url
            ?: parsed.streamOptions.firstOrNull { !it.url.contains(".m3u8") }?.url
        val hasDirectMp4 = testUrl != null
        val reachable =
          if (testUrl != null) isStreamReachable(testUrl, profile.userAgent, streamHeaders)
          else false
        val hasMuxed = parsed.streamOptions.any { !it.format.isAudio && it.isMuxed }
        if (reachable && (hasMuxed || (hasDirectMp4 && profile.clientName == "ANDROID_VR"))) {
          return Result.success(parsed)
        }
        if (reachable && hasDirectMp4) {
          if (hlsFallback == null || parsed.streamOptions.size > hlsFallback.streamOptions.size) {
            hlsFallback = parsed
          }
        } else if (!hasDirectMp4 && hlsFallback == null && parsed.streamOptions.isNotEmpty()) {
          hlsFallback = parsed
        }
        title = parsed.title
        author = parsed.authorName
        coverUrl = parsed.coverUrl ?: coverUrl
        duration = parsed.durationSeconds
      }
    }

    // Prefer returning any verified direct MP4 or HLS stream before falling back to HTML/third-party hosts
    hlsFallback?.let { return Result.success(it) }

    // 2. Direct YouTube Watch Page HTML (ytInitialPlayerResponse)
    fetchPageHtml("https://www.youtube.com/watch?v=$videoId&hl=en&bpctr=9999999999&has_verified=1", DESKTOP_UA)
      ?.let { html ->
        extractBalancedJsonObject(html, Regex("""(?:var\s+)?ytInitialPlayerResponse\s*="""))
          ?.let { playerRoot ->
            val parsed =
              parseInnerTubePlayerResponse(
                root = playerRoot,
                videoId = videoId,
                canonicalUrl = canonical,
                streamUserAgent = DESKTOP_UA,
                streamHeaders =
                  mapOf(
                    "Accept-Encoding" to "identity",
                    "Origin" to "https://www.youtube.com",
                    "Referer" to "https://www.youtube.com/",
                  ),
              )
            if (parsed != null && parsed.streamOptions.isNotEmpty()) {
              return Result.success(parsed)
            }
          }
      }

    // 3. Fallback to Piped instances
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
              val format = mapQualityToFormat(quality, 0) ?: continue
              val size = s.optLong("contentLength", 0L).let { if (it > 0) it else 0L }
              if (streamOptions.none { it.format == format } || !videoOnly) {
                streamOptions.removeAll { it.format == format && videoOnly }
                streamOptions +=
                  MediaStreamOption(
                    format = format,
                    resolutionTag = format.resolutionLabel,
                    codecInfo = if (videoOnly) "Video Only" else "MP4 + Audio",
                    url = streamUrl,
                    sizeBytes = size,
                    isWatermarkFree = true,
                    isMuxed = !videoOnly,
                    userAgent = MOBILE_UA,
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
              val fmt =
                if (mime.contains("mp4") || mime.contains("m4a")) DownloadFormat.M4A_AUDIO
                else DownloadFormat.MP3_AUDIO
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
        // Try next host
      }
    }

    // 4. Fallback to Invidious instances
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
                val fmt = mapQualityToFormat(quality, 0) ?: DownloadFormat.MP4_HD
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
      val detail = lastPlayabilityReason?.let { " ($it)" }.orEmpty()
      return Result.failure(
        IllegalStateException(
          "YouTube stream blocked by server protection$detail. Open the video in the Browser tab and press play to capture its stream."
        )
      )
    }

    val sorted = streamOptions.distinctBy { it.format }.sortedBy { it.format.ordinal }
    val bestMuxed = sorted.firstOrNull { !it.format.isAudio && it.isMuxed }
    val bestVideo = sorted.firstOrNull { !it.format.isAudio }
    val sdVideo = bestMuxed ?: sorted.lastOrNull { !it.format.isAudio }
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
        streamUserAgent = MOBILE_UA,
        streamHeaders = mapOf("Accept-Encoding" to "identity"),
      )
    )
  }

  private fun parseInnerTubePlayerResponse(
    root: JSONObject,
    videoId: String,
    canonicalUrl: String,
    streamUserAgent: String,
    streamHeaders: Map<String, String>,
  ): TikTokMediaMetadata? {
    val videoDetails = root.optJSONObject("videoDetails")
    val title = videoDetails?.optString("title")?.takeIf { it.isNotBlank() } ?: "YouTube Video"
    val author = videoDetails?.optString("author")?.takeIf { it.isNotBlank() } ?: "YouTube Creator"
    val duration = videoDetails?.optString("lengthSeconds")?.toIntOrNull() ?: 0
    val thumbs = videoDetails?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
    val coverUrl =
      thumbs
        ?.optJSONObject((thumbs.length() - 1).coerceAtLeast(0))
        ?.optString("url")
        ?.takeIf { it.startsWith("http") }
        ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    val streamingData = root.optJSONObject("streamingData") ?: return null
    val byFormat = linkedMapOf<DownloadFormat, MediaStreamOption>()
    val isMuxedFormat = HashSet<DownloadFormat>()
    val isAvcFormat = HashSet<DownloadFormat>()

    fun ingestList(arr: JSONArray?, muxed: Boolean) {
      if (arr == null) return
      for (i in 0 until arr.length()) {
        val item = arr.optJSONObject(i) ?: continue
        val streamUrl = item.optString("url").takeIf { it.startsWith("http") } ?: continue
        val mime = item.optString("mimeType").lowercase()
        val contentLength =
          item.optString("contentLength").toLongOrNull()
            ?: item.optLong("contentLength", 0L).let { if (it > 0L) it else 0L }

        if (mime.startsWith("audio/")) {
          val isMp4Audio = mime.contains("mp4") || mime.contains("m4a")
          if (!isMp4Audio && byFormat.containsKey(DownloadFormat.M4A_AUDIO)) continue
          val fmt = if (isMp4Audio) DownloadFormat.M4A_AUDIO else DownloadFormat.MP3_AUDIO
          val current = byFormat[fmt]
          if (current == null || contentLength > current.sizeBytes) {
            byFormat[fmt] =
              MediaStreamOption(
                format = fmt,
                resolutionTag = fmt.shortTag,
                codecInfo = fmt.shortTag,
                url = streamUrl,
                sizeBytes = contentLength,
                isWatermarkFree = true,
                isMuxed = true,
                userAgent = streamUserAgent,
              )
          }
          continue
        }

        if (!mime.startsWith("video/mp4") && !muxed) continue
        val qualityLabel = item.optString("qualityLabel").lowercase()
        val height = item.optInt("height", 0)
        val fmt = mapQualityToFormat(qualityLabel, height) ?: continue
        val isAvc = mime.contains("avc1")

        val shouldReplace =
          when {
            !byFormat.containsKey(fmt) -> true
            muxed && !isMuxedFormat.contains(fmt) -> true
            !muxed && isMuxedFormat.contains(fmt) -> false
            isAvc && !isAvcFormat.contains(fmt) -> true
            else -> false
          }

        if (shouldReplace) {
          byFormat[fmt] =
            MediaStreamOption(
              format = fmt,
              resolutionTag = fmt.resolutionLabel,
              codecInfo = if (muxed) "MP4 + Audio" else if (isAvc) "Video Only · H.264" else "Video Only",
              url = streamUrl,
              sizeBytes = contentLength,
              isWatermarkFree = true,
              isMuxed = muxed,
              userAgent = streamUserAgent,
            )
          if (muxed) isMuxedFormat += fmt
          if (isAvc) isAvcFormat += fmt
        }
      }
    }

    ingestList(streamingData.optJSONArray("formats"), muxed = true)
    ingestList(streamingData.optJSONArray("adaptiveFormats"), muxed = false)

    // Fallback to HLS master manifest (common for iOS client & live streams; contains audio+video)
    val hlsUrl = streamingData.optString("hlsManifestUrl").takeIf { it.startsWith("http") }
    if (hlsUrl != null && byFormat.values.none { !it.format.isAudio && it.isMuxed }) {
      byFormat[DownloadFormat.MP4_HD] =
        MediaStreamOption(
          format = DownloadFormat.MP4_HD,
          resolutionTag = "Auto HLS",
          codecInfo = "HLS + Audio",
          url = hlsUrl,
          sizeBytes = 0L,
          isWatermarkFree = true,
          isMuxed = true,
          userAgent = streamUserAgent,
        )
    }

    val sorted = byFormat.values.sortedBy { it.format.ordinal }
    if (sorted.isEmpty()) return null

    val bestMuxed = sorted.firstOrNull { !it.format.isAudio && it.isMuxed }
    val bestVideo = sorted.firstOrNull { !it.format.isAudio }
    val sdVideo = bestMuxed ?: sorted.lastOrNull { !it.format.isAudio }
    val audio = sorted.firstOrNull { it.format.isAudio }

    return TikTokMediaMetadata(
      videoId = videoId,
      sourceUrl = canonicalUrl,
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
      streamUserAgent = streamUserAgent,
      streamHeaders = streamHeaders,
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

  private fun mapQualityToFormat(qualityLabel: String, height: Int): DownloadFormat? {
    return when {
      height >= 2160 || qualityLabel.contains("2160") || qualityLabel.contains("4k") -> DownloadFormat.MP4_4K
      height >= 1440 || qualityLabel.contains("1440") || qualityLabel.contains("2k") -> DownloadFormat.MP4_2K
      height >= 1080 || qualityLabel.contains("1080") -> DownloadFormat.MP4_1080P
      height >= 720 || qualityLabel.contains("720") -> DownloadFormat.MP4_HD
      height >= 480 || qualityLabel.contains("480") -> DownloadFormat.MP4_480P
      height >= 360 || qualityLabel.contains("360") -> DownloadFormat.MP4_SD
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
          .header("Accept-Language", "en-US,en;q=0.9")
          .build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return null
        resp.body?.string()?.take(900_000)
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

  private fun isStreamReachable(
    url: String,
    userAgent: String,
    extraHeaders: Map<String, String>,
  ): Boolean {
    return try {
      val probeClient =
        client.newBuilder()
          .connectTimeout(5, TimeUnit.SECONDS)
          .readTimeout(5, TimeUnit.SECONDS)
          .build()
      val builder =
        Request.Builder()
          .url(url)
          .get()
          .header("User-Agent", userAgent)
          .header("Range", "bytes=0-0")
      extraHeaders.forEach { (k, v) ->
        if (!k.equals("User-Agent", ignoreCase = true)) builder.header(k, v)
      }
      probeClient.newCall(builder.build()).execute().use { resp ->
        resp.code in 200..206 || resp.code == 302 || resp.code == 303
      }
    } catch (_: Exception) {
      false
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
