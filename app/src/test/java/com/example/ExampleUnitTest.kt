package com.example

import com.example.data.model.DownloadFormat
import com.example.data.model.MediaPlatform
import com.example.data.model.TikTokMediaMetadata
import com.example.data.network.TikTokResolverService
import com.example.data.network.UniversalMediaResolver
import com.example.util.BulkUrlParser
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  private val tikTokResolver = TikTokResolverService()
  private val universalResolver = UniversalMediaResolver(tikTokResolver)

  @Test
  fun extractTikTokUrl_extractsFromSharedCaptionText() {
    val raw = "Check out this cool video! https://vm.tiktok.com/ZM8abc123/ #fyp"
    assertEquals("https://vm.tiktok.com/ZM8abc123/", tikTokResolver.extractTikTokUrl(raw))
  }

  @Test
  fun extractTikTokUrl_rejectsNonTikTokUrl() {
    assertNull(tikTokResolver.extractTikTokUrl("https://example.com/video/123"))
    assertNull(tikTokResolver.extractTikTokUrl("   "))
  }

  @Test
  fun platformDetection_recognizesAllSupportedPlatformsAndDirectVideo() {
    assertEquals(MediaPlatform.YOUTUBE, MediaPlatform.detectFromUrl("https://youtu.be/dQw4w9WgXcQ"))
    assertEquals(MediaPlatform.FACEBOOK, MediaPlatform.detectFromUrl("https://fb.watch/abc123/"))
    assertEquals(MediaPlatform.INSTAGRAM, MediaPlatform.detectFromUrl("https://www.instagram.com/reel/XYZ/"))
    assertEquals(MediaPlatform.TIKTOK, MediaPlatform.detectFromUrl("https://vm.tiktok.com/ZM8abc123/"))
    assertEquals(MediaPlatform.DIRECT_MEDIA, MediaPlatform.detectFromUrl("https://cdn.site.com/clip.mp4"))
    assertEquals(MediaPlatform.CHROME_WEB, MediaPlatform.detectFromUrl("https://news.example.com/watch"))
  }

  @Test
  fun universalExtractor_extractsAnyHttpLink() {
    val shared = "Watch this: https://www.youtube.com/watch?v=dQw4w9WgXcQ via Chrome"
    assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", universalResolver.extractAnyUrl(shared))
  }

  @Test
  fun formatters_formatBytesAndSpeedAccurately() {
    assertEquals("1.5 MB", Formatters.formatBytes(1_572_864L))
    assertEquals("2.0 MB/s", Formatters.formatSpeed(2_097_152L))
    assertEquals("1:05", Formatters.formatDuration(65))
  }

  @Test
  fun availableFormats_prioritizesHdNoWatermarkAndIncludesMp3() {
    val meta =
      TikTokMediaMetadata(
        videoId = "123",
        sourceUrl = "https://www.tiktok.com/@yoda/video/123",
        title = "Sample",
        authorName = "Yoda",
        authorHandle = "@603yoda",
        authorAvatarUrl = null,
        coverUrl = null,
        durationSeconds = 18,
        hdVideoUrl = "https://cdn.example.com/hd.mp4",
        sdVideoUrl = "https://cdn.example.com/sd.mp4",
        watermarkedVideoUrl = "https://cdn.example.com/wm.mp4",
        audioUrl = "https://cdn.example.com/audio.mp3",
        hdSizeBytes = 10_000_000L,
        sdSizeBytes = 4_000_000L,
        audioSizeBytes = 800_000L,
        musicTitle = "Prism Beat",
        musicAuthor = "603",
      )
    val formats = meta.availableFormats(preferWatermarkFree = true)
    assertEquals(DownloadFormat.MP4_HD, formats.first())
    assertTrue(formats.contains(DownloadFormat.MP3_AUDIO))
  }

  @Test
  fun bulkUrlParser_handlesMultiPlatformAnd500PlusLinks() {
    val lines = buildString {
      for (i in 1..505) {
        appendLine("https://www.tiktok.com/@creator/video/${1000000000L + i}?_t=abc")
      }
      appendLine("https://www.tiktok.com/@creator/video/1000000001?_r=1")
      appendLine("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
      appendLine("https://www.instagram.com/reel/C123456789/")
      appendLine("https://fb.watch/xyz987/")
      appendLine("https://cdn.example.org/video/sample.mp4")
      appendLine("# comment line")
      appendLine("https://not-media.example.com/about-us")
    }
    val parsed = BulkUrlParser.parseFromText(lines, DownloadFormat.MP4_1080P.name)
    assertEquals(509, parsed.validUrls.size)
    assertEquals(1, parsed.duplicateInBatchCount)
    assertEquals(1, parsed.invalidCount)

    val streamParsed =
      BulkUrlParser.parseFromStream(
        lines.byteInputStream(),
        DownloadFormat.MP3_AUDIO.name,
      )
    assertEquals(509, streamParsed.validUrls.size)
  }

  @Test
  fun youtubeHelpers_extractIdsDurationsAndAtomFeed() {
    assertEquals(
      "dQw4w9WgXcQ",
      UniversalMediaResolver.extractYouTubeVideoId("https://www.youtube.com/watch?app=desktop&v=dQw4w9WgXcQ&t=12s"),
    )
    assertEquals(
      "abcDEF12345",
      UniversalMediaResolver.extractYouTubeVideoId("https://youtube.com/shorts/abcDEF12345?feature=share"),
    )
    assertEquals(
      "dQw4w9WgXcQ",
      UniversalMediaResolver.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ?si=xyz"),
    )
    assertNull(UniversalMediaResolver.extractYouTubeVideoId("https://www.youtube.com/"))

    assertEquals(225, UniversalMediaResolver.parseDurationToSeconds("3:45"))
    assertEquals(3725, UniversalMediaResolver.parseDurationToSeconds("1:02:05"))

    val html = """<script>var ytInitialData = {"contents":{"label":"a}b"},"ok":true};</script>"""
    val jsonSlice =
      UniversalMediaResolver.extractBalancedJsonString(html, Regex("""(?:var\s+)?ytInitialData\s*="""))
    assertEquals("""{"contents":{"label":"a}b"},"ok":true}""", jsonSlice)

    val xml =
      """
      <feed>
        <entry>
          <yt:videoId>dQw4w9WgXcQ</yt:videoId>
          <title>Sample &amp; Clip</title>
          <author><name>Test Channel</name></author>
          <media:thumbnail url="https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg" />
          <media:statistics views="1250000" />
        </entry>
      </feed>
      """.trimIndent()
    val feedItems = UniversalMediaResolver.parseYouTubeAtomFeed(xml)
    assertEquals(1, feedItems.size)
    assertEquals("Sample & Clip", feedItems.first().title)
    assertEquals("Test Channel", feedItems.first().author)
    assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", feedItems.first().sourceUrl)
  }

  @Test
  fun muxedPreviewAndUserAgent_selectionWorksProperly() {
    val videoOnly =
      com.example.data.model.MediaStreamOption(
        format = DownloadFormat.MP4_1080P,
        resolutionTag = "1080p",
        codecInfo = "Video Only · H.264",
        url = "https://rr1.googlevideo.com/videoonly",
        isMuxed = false,
        userAgent = "UA-VideoOnly",
      )
    val muxed =
      com.example.data.model.MediaStreamOption(
        format = DownloadFormat.MP4_HD,
        resolutionTag = "720p",
        codecInfo = "MP4 + Audio",
        url = "https://rr1.googlevideo.com/muxed",
        isMuxed = true,
        userAgent = "UA-Muxed",
      )
    val meta =
      TikTokMediaMetadata(
        videoId = "yt1",
        sourceUrl = "https://www.youtube.com/watch?v=yt1",
        title = "YT",
        authorName = "Creator",
        authorHandle = "Creator",
        authorAvatarUrl = null,
        coverUrl = null,
        durationSeconds = 120,
        hdVideoUrl = videoOnly.url,
        sdVideoUrl = muxed.url,
        watermarkedVideoUrl = null,
        audioUrl = null,
        hdSizeBytes = 0L,
        sdSizeBytes = 0L,
        audioSizeBytes = 0L,
        musicTitle = null,
        musicAuthor = null,
        platform = MediaPlatform.YOUTUBE,
        streamOptions = listOf(videoOnly, muxed),
        streamUserAgent = "UA-Default",
      )

    assertEquals(muxed.url, meta.previewStreamUrl)
    assertEquals("UA-Muxed", meta.userAgentFor(muxed.url))
    assertEquals("UA-VideoOnly", meta.userAgentFor(videoOnly.url))
    assertEquals("UA-Default", meta.userAgentFor("https://other.example/file"))
  }
}
