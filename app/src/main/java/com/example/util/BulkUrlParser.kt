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
  private val TIKTOK_URL_REGEX =
    Regex("""https?://(?:[\w-]+\.)?tiktok\.com/[^\s,"'<>\]\)]+""", RegexOption.IGNORE_CASE)
  private val VIDEO_ID_REGEX = Regex("""/(?:video|photo)/(\d{8,25})""", RegexOption.IGNORE_CASE)
  private val GENERIC_URL_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)

  fun canonicalKeyFor(url: String, formatName: String = "MP4_HD"): String {
    val clean = normalizeUrl(url)
    val videoId = VIDEO_ID_REGEX.find(clean)?.groupValues?.getOrNull(1)
    val base = if (!videoId.isNullOrBlank()) "tt_$videoId" else clean.lowercase()
    return "${base}__$formatName"
  }

  fun normalizeUrl(rawUrl: String): String {
    return rawUrl
      .trim()
      .trimEnd('.', ',', ';', ')', ']', '"', '\'')
      .substringBefore("?")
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

      val matches = TIKTOK_URL_REGEX.findAll(trimmed).toList()
      if (matches.isNotEmpty()) {
        for (match in matches) {
          totalTokens++
          val clean = normalizeUrl(match.value)
          val key = canonicalKeyFor(clean, formatName)
          if (seen.containsKey(key)) {
            duplicates++
          } else {
            seen[key] = clean
          }
        }
      } else if (GENERIC_URL_REGEX.containsMatchIn(trimmed) || !trimmed.startsWith("#")) {
        // Count non-comment non-empty invalid lines/URLs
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

        val matches = TIKTOK_URL_REGEX.findAll(trimmed).toList()
        if (matches.isNotEmpty()) {
          for (match in matches) {
            totalTokens++
            val clean = normalizeUrl(match.value)
            val key = canonicalKeyFor(clean, formatName)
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
