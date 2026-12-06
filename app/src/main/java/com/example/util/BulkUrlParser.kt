package com.example.util

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

data class ParsedBulkUrls(
  val totalTokensScanned: Int,
  val validUrls: List<Pair<String, String>>, // (canonicalKey, cleanUrl)
  val duplicateInBatchCount: Int,
  val invalidCount: Int,
)

object BulkUrlParser {
  private val SUPPORTED_URL_REGEX =
    Regex(
      """https?://(?:[\w-]+\.)?(?:tiktok\.com|youtube\.com|youtu\.be|facebook\.com|fb\.watch|instagram\.com|instagr\.am|vimeo\.com|dailymotion\.com|x\.com|twitter\.com)/[^\s,"'<>\]\)]+|https?://[^\s,"'<>\]\)]+\.(?:mp4|webm|mkv|mov|mp3|m4a|m3u8)(?:\?[^\s,"'<>\]\)]*)?""",
      RegexOption.IGNORE_CASE,
    )
  private val VIDEO_ID_REGEX = Regex("""/(?:video|photo)/(\d{8,25})""", RegexOption.IGNORE_CASE)
  private val YT_ID_REGEX = Regex("""(?:v=|/shorts/|youtu\.be/)([A-Za-z0-9_-]{11})""")
  private val GENERIC_URL_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)

  fun canonicalKeyFor(url: String, formatName: String = "MP4_HD"): String {
    val clean = normalizeUrl(url)
    val ttId = VIDEO_ID_REGEX.find(clean)?.groupValues?.getOrNull(1)
    val ytId = YT_ID_REGEX.find(url)?.groupValues?.getOrNull(1)
    val base =
      when {
        !ttId.isNullOrBlank() -> "tt_$ttId"
        !ytId.isNullOrBlank() -> "yt_$ytId"
        else -> clean.lowercase()
      }
    return "${base}__$formatName"
  }

  fun normalizeUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim().trimEnd('.', ',', ';', ')', ']', '"', '\'')
    return if (trimmed.contains("youtube.com/watch", ignoreCase = true)) {
      val id = YT_ID_REGEX.find(trimmed)?.groupValues?.getOrNull(1)
      if (!id.isNullOrBlank()) "https://www.youtube.com/watch?v=$id" else trimmed
    } else {
      trimmed.substringBefore("?")
    }
  }

  fun parseFromText(rawText: String, formatName: String = "MP4_HD"): ParsedBulkUrls {
    var totalTokens = 0
    var duplicates = 0
    var invalid = 0
    val seen = LinkedHashMap<String, String>()

    val lines = rawText.lineSequence()
    for (line in lines) {
      val trimmed = line.trim()
      if (trimmed.isEmpty()) continue

      val matches = SUPPORTED_URL_REGEX.findAll(trimmed).toList()
      if (matches.isNotEmpty()) {
        for (match in matches) {
          totalTokens++
          val rawVal = match.value.trimEnd('.', ',', ';', ')', ']', '"', '\'')
          val clean =
            if (rawVal.contains("youtube.com", ignoreCase = true) || rawVal.contains("youtu.be", ignoreCase = true)) {
              normalizeUrl(rawVal)
            } else {
              normalizeUrl(rawVal)
            }
          val key = canonicalKeyFor(rawVal, formatName)
          if (seen.containsKey(key)) {
            duplicates++
          } else {
            seen[key] = clean
          }
        }
      } else if (GENERIC_URL_REGEX.containsMatchIn(trimmed) || !trimmed.startsWith("#")) {
        val parts = trimmed.split(Regex("""[\s,;]+""")).filter { it.isNotBlank() }
        totalTokens += parts.size.coerceAtLeast(1)
        invalid += parts.size.coerceAtLeast(1)
      }
    }

    return ParsedBulkUrls(
      totalTokensScanned = totalTokens,
      validUrls = seen.entries.map { it.key to it.value },
      duplicateInBatchCount = duplicates,
      invalidCount = invalid,
    )
  }

  fun parseFromStream(inputStream: InputStream, formatName: String = "MP4_HD"): ParsedBulkUrls {
    var totalTokens = 0
    var duplicates = 0
    var invalid = 0
    val seen = LinkedHashMap<String, String>()

    BufferedReader(InputStreamReader(inputStream)).use { reader ->
      reader.lineSequence().forEach { line ->
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return@forEach

        val matches = SUPPORTED_URL_REGEX.findAll(trimmed).toList()
        if (matches.isNotEmpty()) {
          for (match in matches) {
            totalTokens++
            val rawVal = match.value.trimEnd('.', ',', ';', ')', ']', '"', '\'')
            val clean = normalizeUrl(rawVal)
            val key = canonicalKeyFor(rawVal, formatName)
            if (seen.containsKey(key)) {
              duplicates++
            } else {
              seen[key] = clean
            }
          }
        } else if (!trimmed.startsWith("#")) {
          val parts = trimmed.split(Regex("""[\s,;]+""")).filter { it.isNotBlank() }
          totalTokens += parts.size.coerceAtLeast(1)
          invalid += parts.size.coerceAtLeast(1)
        }
      }
    }

    return ParsedBulkUrls(
      totalTokensScanned = totalTokens,
      validUrls = seen.entries.map { it.key to it.value },
      duplicateInBatchCount = duplicates,
      invalidCount = invalid,
    )
  }
}
