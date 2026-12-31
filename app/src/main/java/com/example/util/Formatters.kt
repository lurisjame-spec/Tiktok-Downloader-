package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
  fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
      gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
      mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
      kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
      else -> "$bytes B"
    }
  }

  fun formatSpeed(bytesPerSec: Long): String {
    if (bytesPerSec <= 0L) return "0 KB/s"
    val kb = bytesPerSec / 1024.0
    val mb = kb / 1024.0
    return when {
      mb >= 1.0 -> String.format(Locale.US, "%.1f MB/s", mb)
      else -> String.format(Locale.US, "%.0f KB/s", kb)
    }
  }

  fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return "0:00"
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
  }

  fun formatTimestamp(epochMs: Long): String {
    val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    return sdf.format(Date(epochMs))
  }

  private val URL_STRIP_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
  private val HASHTAG_STRIP_REGEX = Regex("""#[^\s#]+""")
  private val MULTI_SPACE_REGEX = Regex("""\s+""")

  /**
   * Cleans noisy TikTok full captions by removing URLs, trailing hashtag dumps,
   * and excessive whitespace so titles remain short and readable.
   */
  fun cleanMediaTitle(rawTitle: String?, fallback: String = "TikTok Media"): String {
    val raw = rawTitle?.trim().orEmpty()
    if (raw.isEmpty()) return fallback
    val withoutUrls = URL_STRIP_REGEX.replace(raw, " ")
    val withoutTags = HASHTAG_STRIP_REGEX.replace(withoutUrls, " ")
    val collapsed = MULTI_SPACE_REGEX.replace(withoutTags, " ").trim(' ', '-', '·', '|', ',', ';')
    val candidate = collapsed.ifBlank { fallback }
    return if (candidate.length > 56) candidate.take(55).trimEnd() + "…" else candidate
  }
}
