package com.example.data.download

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.data.model.DownloadFormat
import com.example.data.model.DownloadStreamState
import com.example.data.model.TikTokMediaMetadata
import com.example.data.settings.DownloadLocation
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request

class MediaDownloader(
  private val context: Context,
  private val client: OkHttpClient = createOptimizedClient(),
) {

  companion object {
    private const val USER_AGENT =
      "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36"
    private const val MIN_MULTITHREAD_BYTES = 1_500_000L // 1.5 MB threshold
    private const val BUFFER_SIZE = 64 * 1024 // 64 KB fast I/O buffer

    fun createOptimizedClient(): OkHttpClient {
      val dispatcher =
        Dispatcher().apply {
          maxRequests = 40
          maxRequestsPerHost = 12
        }
      return OkHttpClient.Builder()
        .dispatcher(dispatcher)
        .connectionPool(ConnectionPool(24, 5, TimeUnit.MINUTES))
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()
    }
  }

  private data class ProbeInfo(
    val contentLength: Long,
    val supportsByteRanges: Boolean,
  )

  fun downloadMedia(
    metadata: TikTokMediaMetadata,
    format: DownloadFormat,
    preferWatermarkFree: Boolean,
    maxThreads: Int = 4,
    resumeTempPath: String? = null,
    preservePartOnCancel: Boolean = false,
    streamUrlOverride: String? = null,
    downloadLocation: DownloadLocation = DownloadLocation.MOVIES_MUSIC,
  ): Flow<DownloadStreamState> =
    flow {
      val targetUrl =
        when {
          !streamUrlOverride.isNullOrBlank() -> streamUrlOverride
          !format.isAudio && !preferWatermarkFree && metadata.watermarkedVideoUrl != null ->
            metadata.watermarkedVideoUrl
          else -> metadata.urlFor(format)
        }

      if (targetUrl.isNullOrBlank()) {
        emit(
          DownloadStreamState.Failed(
            message = "Selected format (${format.shortTag}) is unavailable for this video.",
            format = format,
          )
        )
        return@flow
      }

      if (targetUrl.contains(".m3u8", ignoreCase = true)) {
        emit(
          DownloadStreamState.Failed(
            message = "This video is available as an HLS stream only. Use the built-in preview player to stream it directly.",
            format = format,
          )
        )
        return@flow
      }

      val safeAuthor =
        metadata.authorHandle
          .removePrefix("@")
          .replace(Regex("[^a-zA-Z0-9_-]"), "")
          .take(24)
          .ifBlank { "media" }
      val fileName = "YodaSave_${safeAuthor}_${metadata.videoId}_${format.shortTag.replace(" ", "")}.${format.extension}"
      val tempFile =
        if (!resumeTempPath.isNullOrBlank()) File(resumeTempPath)
        else File(context.cacheDir, "part_${metadata.videoId}_${format.name}.${format.extension}")

      val requestUserAgent = metadata.userAgentFor(targetUrl) ?: USER_AGENT
      val extraHeaders = metadata.streamHeaders

      var wasCancelled = false
      try {
        val probe = probeRemoteMedia(targetUrl, requestUserAgent, extraHeaders)
        val expectedTotal =
          probe.contentLength.takeIf { it > 0L } ?: metadata.estimatedSizeFor(format)

        val clampedThreads = maxThreads.coerceIn(1, 4)
        val canMultiThread =
          clampedThreads > 1 &&
            probe.supportsByteRanges &&
            probe.contentLength >= MIN_MULTITHREAD_BYTES &&
            !tempFile.exists()

        if (canMultiThread) {
          downloadSegmentedParallel(
            url = targetUrl,
            destFile = tempFile,
            totalLength = probe.contentLength,
            threadCount = clampedThreads,
            format = format,
            userAgent = requestUserAgent,
            extraHeaders = extraHeaders,
            onProgress = { dl, total, speed, progress ->
              emit(
                DownloadStreamState.Downloading(
                  downloadedBytes = dl,
                  totalBytes = total,
                  speedBytesPerSec = speed,
                  progress = progress,
                  format = format,
                  threadsUsed = clampedThreads,
                )
              )
            },
          )
        } else {
          downloadSingleStreamWithResume(
            url = targetUrl,
            destFile = tempFile,
            expectedTotal = expectedTotal,
            supportsRanges = probe.supportsByteRanges,
            format = format,
            userAgent = requestUserAgent,
            extraHeaders = extraHeaders,
            onProgress = { dl, total, speed, progress ->
              emit(
                DownloadStreamState.Downloading(
                  downloadedBytes = dl,
                  totalBytes = total,
                  speedBytesPerSec = speed,
                  progress = progress,
                  format = format,
                  threadsUsed = 1,
                )
              )
            },
          )
        }

        val finalSize = tempFile.length().coerceAtLeast(1L)
        emit(
          DownloadStreamState.Downloading(
            downloadedBytes = finalSize,
            totalBytes = finalSize,
            speedBytesPerSec = 0L,
            progress = 1f,
            format = format,
            threadsUsed = if (canMultiThread) clampedThreads else 1,
          )
        )

        emit(DownloadStreamState.Saving(format))
        val savedUri = persistToMediaStore(tempFile, fileName, format, downloadLocation)
        emit(
          DownloadStreamState.Completed(
            mediaUri = savedUri.toString(),
            fileName = fileName,
            fileSizeBytes = finalSize,
            format = format,
          )
        )
      } catch (e: CancellationException) {
        wasCancelled = true
        if (!preservePartOnCancel && tempFile.exists()) {
          tempFile.delete()
        }
        throw e
      } catch (e: IOException) {
        if (!preservePartOnCancel && tempFile.exists()) {
          tempFile.delete()
        }
        emit(
          DownloadStreamState.Failed(
            message = e.message ?: "Connection interrupted during download.",
            format = format,
          )
        )
      } catch (e: Exception) {
        if (!preservePartOnCancel && tempFile.exists()) {
          tempFile.delete()
        }
        emit(
          DownloadStreamState.Failed(
            message = e.message ?: "Unable to save downloaded media.",
            format = format,
          )
        )
      } finally {
        if (!wasCancelled && tempFile.exists()) {
          tempFile.delete()
        }
      }
    }
      .flowOn(Dispatchers.IO)

  fun partFilePathFor(videoIdOrKey: String, format: DownloadFormat): String {
    val safeKey = videoIdOrKey.replace(Regex("[^a-zA-Z0-9_-]"), "").take(36)
    return File(context.cacheDir, "part_${safeKey}_${format.name}.${format.extension}").absolutePath
  }

  private fun probeRemoteMedia(
    url: String,
    userAgent: String,
    extraHeaders: Map<String, String>,
  ): ProbeInfo {
    return try {
      val builder = Request.Builder().url(url).head().header("User-Agent", userAgent)
      extraHeaders.forEach { (k, v) -> if (!k.equals("User-Agent", ignoreCase = true)) builder.header(k, v) }
      client.newCall(builder.build()).execute().use { resp ->
        if (!resp.isSuccessful) {
          return ProbeInfo(contentLength = 0L, supportsByteRanges = false)
        }
        val len = resp.header("Content-Length")?.toLongOrNull() ?: 0L
        val acceptRanges = resp.header("Accept-Ranges")?.equals("bytes", ignoreCase = true) == true
        ProbeInfo(contentLength = len, supportsByteRanges = acceptRanges && len > 0L)
      }
    } catch (_: Exception) {
      ProbeInfo(contentLength = 0L, supportsByteRanges = false)
    }
  }

  private suspend fun downloadSegmentedParallel(
    url: String,
    destFile: File,
    totalLength: Long,
    threadCount: Int,
    format: DownloadFormat,
    userAgent: String,
    extraHeaders: Map<String, String>,
    onProgress: suspend (Long, Long, Long, Float) -> Unit,
  ) {
    val segmentFiles = Array(threadCount) { idx ->
      File(destFile.parentFile, "${destFile.name}.seg$idx")
    }
    val downloadedCounter = AtomicLong(0L)

    onProgress(0L, totalLength, 0L, 0f)

    try {
      coroutineScope {
        val segmentSize = totalLength / threadCount
        val workers =
          (0 until threadCount).map { idx ->
            val start = idx * segmentSize
            val end = if (idx == threadCount - 1) totalLength - 1 else ((idx + 1) * segmentSize) - 1
            async(Dispatchers.IO) {
              val segFile = segmentFiles[idx]
              val reqBuilder =
                Request.Builder()
                  .url(url)
                  .header("User-Agent", userAgent)
                  .header("Range", "bytes=$start-$end")
              extraHeaders.forEach { (k, v) ->
                if (!k.equals("User-Agent", ignoreCase = true)) reqBuilder.header(k, v)
              }
              val req = reqBuilder.build()

              client.newCall(req).execute().use { response ->
                if (!response.isSuccessful && response.code != 206) {
                  throw IOException("Segment $idx failed (HTTP ${response.code}).")
                }
                val body = response.body ?: throw IOException("Empty segment body.")
                val buf = ByteArray(BUFFER_SIZE)
                body.byteStream().use { input ->
                  BufferedOutputStream(FileOutputStream(segFile), BUFFER_SIZE).use { out ->
                    while (true) {
                      currentCoroutineContext().ensureActive()
                      val read = input.read(buf)
                      if (read == -1) break
                      out.write(buf, 0, read)
                      downloadedCounter.addAndGet(read.toLong())
                    }
                    out.flush()
                  }
                }
              }
            }
          }

        val monitorJob =
          async(Dispatchers.IO) {
            var lastBytes = 0L
            var lastTime = System.currentTimeMillis()
            var smoothedSpeed = 0L
            while (workers.any { !it.isCompleted }) {
              delay(150L)
              val currentBytes = downloadedCounter.get()
              val now = System.currentTimeMillis()
              val dt = (now - lastTime).coerceAtLeast(1L)
              val delta = (currentBytes - lastBytes).coerceAtLeast(0L)
              val instantSpeed = (delta * 1000L) / dt
              smoothedSpeed =
                if (smoothedSpeed == 0L) instantSpeed
                else ((smoothedSpeed * 6L + instantSpeed * 4L) / 10L)
              val pct = (currentBytes.toFloat() / totalLength.toFloat()).coerceIn(0f, 0.99f)
              onProgress(currentBytes, totalLength, smoothedSpeed, pct)
              lastBytes = currentBytes
              lastTime = now
            }
          }

        workers.awaitAll()
        monitorJob.cancel()
      }

      // Merge segments cleanly into destFile
      val mergeBuf = ByteArray(BUFFER_SIZE)
      BufferedOutputStream(FileOutputStream(destFile), BUFFER_SIZE).use { out ->
        for (seg in segmentFiles) {
          FileInputStream(seg).use { input ->
            while (true) {
              val read = input.read(mergeBuf)
              if (read == -1) break
              out.write(mergeBuf, 0, read)
            }
          }
        }
        out.flush()
      }
    } finally {
      segmentFiles.forEach { if (it.exists()) it.delete() }
    }
  }

  private suspend fun downloadSingleStreamWithResume(
    url: String,
    destFile: File,
    expectedTotal: Long,
    supportsRanges: Boolean,
    format: DownloadFormat,
    userAgent: String,
    extraHeaders: Map<String, String>,
    onProgress: suspend (Long, Long, Long, Float) -> Unit,
  ) {
    val existingBytes = if (supportsRanges && destFile.exists()) destFile.length() else 0L
    if (existingBytes > 0L && expectedTotal > 0L && existingBytes >= expectedTotal) {
      return
    }

    val requestBuilder = Request.Builder().url(url).header("User-Agent", userAgent)
    extraHeaders.forEach { (k, v) ->
      if (!k.equals("User-Agent", ignoreCase = true)) requestBuilder.header(k, v)
    }
    if (existingBytes > 0L && supportsRanges) {
      requestBuilder.header("Range", "bytes=$existingBytes-")
    } else if (destFile.exists()) {
      destFile.delete()
    }

    client.newCall(requestBuilder.build()).execute().use { response ->
      if (!response.isSuccessful && response.code != 206) {
        throw IOException("Download failed (HTTP ${response.code}).")
      }

      val isPartialResume = response.code == 206 && existingBytes > 0L
      val body = response.body ?: throw IOException("Empty media stream received.")
      val remainingLen = body.contentLength().takeIf { it > 0L } ?: 0L
      val totalLength =
        when {
          isPartialResume && remainingLen > 0L -> existingBytes + remainingLen
          remainingLen > 0L -> remainingLen
          else -> expectedTotal
        }

      var downloaded = if (isPartialResume) existingBytes else 0L
      var lastEmitTime = System.currentTimeMillis()
      var bytesSinceLastEmit = 0L
      var smoothedSpeed = 0L

      val initialProgress =
        if (totalLength > 0L) (downloaded.toFloat() / totalLength.toFloat()).coerceIn(0f, 0.99f)
        else 0f
      onProgress(downloaded, totalLength, 0L, initialProgress)

      val buf = ByteArray(BUFFER_SIZE)
      body.byteStream().use { input ->
        BufferedOutputStream(FileOutputStream(destFile, isPartialResume), BUFFER_SIZE).use { out ->
          while (true) {
            currentCoroutineContext().ensureActive()
            val read = input.read(buf)
            if (read == -1) break
            out.write(buf, 0, read)
            downloaded += read
            bytesSinceLastEmit += read

            val now = System.currentTimeMillis()
            val elapsedMs = now - lastEmitTime
            if (elapsedMs >= 140L) {
              val instantSpeed = (bytesSinceLastEmit * 1000L) / elapsedMs.coerceAtLeast(1L)
              smoothedSpeed =
                if (smoothedSpeed == 0L) instantSpeed
                else ((smoothedSpeed * 6L + instantSpeed * 4L) / 10L)
              val totalForProgress =
                if (totalLength > 0L) totalLength.coerceAtLeast(downloaded) else 0L
              val progress =
                if (totalForProgress > 0L) {
                  (downloaded.toFloat() / totalForProgress.toFloat()).coerceIn(0f, 0.99f)
                } else {
                  0.45f
                }
              onProgress(downloaded, totalForProgress, smoothedSpeed, progress)
              lastEmitTime = now
              bytesSinceLastEmit = 0L
            }
          }
          out.flush()
        }
      }
    }
  }

  private fun persistToMediaStore(
    sourceFile: File,
    fileName: String,
    format: DownloadFormat,
    downloadLocation: DownloadLocation = DownloadLocation.MOVIES_MUSIC,
  ): Uri {
    val resolver = context.contentResolver

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val collectionUri =
        when {
          downloadLocation == DownloadLocation.DOWNLOADS ->
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
          format.isAudio ->
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
          else ->
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }

      val relativeFolder =
        when {
          downloadLocation == DownloadLocation.DOWNLOADS ->
            "${Environment.DIRECTORY_DOWNLOADS}/YodaSave"
          format.isAudio -> "${Environment.DIRECTORY_MUSIC}/YodaSave"
          else -> "${Environment.DIRECTORY_MOVIES}/YodaSave"
        }

      val values =
        ContentValues().apply {
          put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
          put(MediaStore.MediaColumns.MIME_TYPE, format.mimeType)
          put(MediaStore.MediaColumns.RELATIVE_PATH, relativeFolder)
          put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

      val itemUri =
        resolver.insert(collectionUri, values)
          ?: throw IOException("Failed to create MediaStore entry.")

      try {
        resolver.openOutputStream(itemUri)?.use { out ->
          FileInputStream(sourceFile).use { input -> input.copyTo(out, BUFFER_SIZE) }
        } ?: throw IOException("Failed to open destination output stream.")

        val publishValues = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        resolver.update(itemUri, publishValues, null, null)
        return itemUri
      } catch (e: Exception) {
        resolver.delete(itemUri, null, null)
        throw e
      }
    } else {
      val baseType =
        when {
          downloadLocation == DownloadLocation.DOWNLOADS -> Environment.DIRECTORY_DOWNLOADS
          format.isAudio -> Environment.DIRECTORY_MUSIC
          else -> Environment.DIRECTORY_MOVIES
        }
      val dir = context.getExternalFilesDir(baseType) ?: context.filesDir
      val folder = File(dir, "YodaSave").apply { mkdirs() }
      val destFile = File(folder, fileName)
      sourceFile.copyTo(destFile, overwrite = true)
      MediaScannerConnection.scanFile(
        context,
        arrayOf(destFile.absolutePath),
        arrayOf(format.mimeType),
        null,
      )
      return Uri.fromFile(destFile)
    }
  }
}
