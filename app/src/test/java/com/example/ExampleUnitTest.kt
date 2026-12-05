package com.example

import com.example.data.model.DownloadFormat
import com.example.data.model.TikTokMediaMetadata
import com.example.data.network.TikTokResolverService
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  private val resolver = TikTokResolverService()

  @Test
  fun extractTikTokUrl_extractsFromSharedCaptionText() {
    val raw = "Check out this cool video! https://vm.tiktok.com/ZM8abc123/ #fyp"
    assertEquals("https://vm.tiktok.com/ZM8abc123/", resolver.extractTikTokUrl(raw))
  }

  @Test
  fun extractTikTokUrl_rejectsNonTikTokUrl() {
    assertNull(resolver.extractTikTokUrl("https://example.com/video/123"))
    assertNull(resolver.extractTikTokUrl("   "))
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
  fun bulkUrlParser_handles500PlusLinksWithDeduplicationAndValidation() {
    val lines = buildString {
      for (i in 1..510) {
        appendLine("https://www.tiktok.com/@creator/video/${1000000000L + i}?_t=abc")
      }
      // Duplicate by video ID with different query params
      appendLine("https://www.tiktok.com/@creator/video/1000000001?_r=1")
      // Short link
      appendLine("https://vm.tiktok.com/ZM999test/")
      // Invalid URL and comment
      appendLine("# comment line")
      appendLine("https://not-tiktok.example.com/123")
    }
    val parsed = com.example.util.BulkUrlParser.parseFromText(lines, DownloadFormat.MP4_HD.name)
    assertEquals(511, parsed.validUrls.size)
    assertEquals(1, parsed.duplicateInBatchCount)
    assertEquals(1, parsed.invalidCount)

    val streamParsed =
      com.example.util.BulkUrlParser.parseFromStream(
        lines.byteInputStream(),
        DownloadFormat.MP3_AUDIO.name,
      )
    assertEquals(511, streamParsed.validUrls.size)
  }
}
