package com.example.ui.components

import android.content.Context
import android.graphics.SurfaceTexture
import android.media.AudioAttributes as AndroidAudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.TextureView
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import java.io.File
import kotlinx.coroutines.delay

internal val PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

internal fun formatSpeedLabel(speed: Float): String =
  when (speed) {
    0.5f -> "0.5×"
    0.75f -> "0.75×"
    1.0f -> "1×"
    1.25f -> "1.25×"
    1.5f -> "1.5×"
    2.0f -> "2×"
    else -> "${speed}×"
  }

internal fun isLocalMediaUri(uriString: String): Boolean {
  val lower = uriString.lowercase()
  return lower.startsWith("content://") || lower.startsWith("file://")
}

internal fun resolveEffectiveMimeType(
  context: Context,
  uriString: String,
  fallbackMime: String,
): String {
  val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return fallbackMime
  val probed =
    if (uri.scheme == "content") {
      runCatching { context.contentResolver.getType(uri) }.getOrNull()
    } else null
  return when {
    !probed.isNullOrBlank() && probed != "*/*" && probed != "application/octet-stream" -> probed
    fallbackMime.isNotBlank() && fallbackMime != "*/*" -> fallbackMime
    else -> "video/mp4"
  }
}

internal fun doesLocalUriExist(context: Context, uriString: String): Boolean {
  val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
  return when (uri.scheme?.lowercase()) {
    "file" -> uri.path?.let { File(it).let { f -> f.exists() && f.length() > 0L } } ?: false
    "content" ->
      runCatching {
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
      }.getOrDefault(false)
    else -> true
  }
}

@OptIn(UnstableApi::class)
internal fun buildRobustExoPlayer(
  context: Context,
  isAudio: Boolean,
  userAgent: String? = null,
  httpHeaders: Map<String, String> = emptyMap(),
): ExoPlayer {
  val effectiveUa =
    userAgent?.takeIf { it.isNotBlank() }
      ?: "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
  val cleanedHeaders = httpHeaders.filterKeys { !it.equals("User-Agent", ignoreCase = true) }

  val httpFactory =
    DefaultHttpDataSource.Factory()
      .setUserAgent(effectiveUa)
      .setAllowCrossProtocolRedirects(true)
      .setConnectTimeoutMs(15_000)
      .setReadTimeoutMs(25_000)
      .apply {
        if (cleanedHeaders.isNotEmpty()) {
          setDefaultRequestProperties(cleanedHeaders)
        }
      }

  val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
  val extractorsFactory =
    DefaultExtractorsFactory()
      .setConstantBitrateSeekingEnabled(true)
      .setConstantBitrateSeekingAlwaysEnabled(true)

  val renderersFactory =
    DefaultRenderersFactory(context)
      .setEnableDecoderFallback(true)

  val audioAttributes =
    AudioAttributes.Builder()
      .setUsage(C.USAGE_MEDIA)
      .setContentType(if (isAudio) C.AUDIO_CONTENT_TYPE_MUSIC else C.AUDIO_CONTENT_TYPE_MOVIE)
      .build()

  return ExoPlayer.Builder(context, renderersFactory)
    .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory))
    .setAudioAttributes(audioAttributes, true)
    .setHandleAudioBecomingNoisy(true)
    .build()
}

internal fun buildMediaItemWithMime(
  uriString: String,
  mimeType: String?,
): MediaItem {
  val builder = MediaItem.Builder().setUri(Uri.parse(uriString))
  if (!mimeType.isNullOrBlank() && !mimeType.endsWith("/*") && mimeType != "*/*") {
    builder.setMimeType(mimeType)
  }
  return builder.build()
}

internal fun stopExoPlayerSafe(player: ExoPlayer?) {
  if (player == null) return
  runCatching {
    player.playWhenReady = false
    player.stop()
    player.clearMediaItems()
  }
}

/**
 * Fallback engine backed by Android's native [MediaPlayer] bound directly to a [TextureView].
 * Handles vendor-specific decoders (e.g. ByteVC1/HEVC/MIUI codecs) that ExoPlayer may reject.
 */
@Composable
internal fun NativeMediaPlayerSurface(
  mediaUri: String,
  isAudio: Boolean,
  isPlayingRequested: Boolean,
  isMuted: Boolean,
  repeatOne: Boolean,
  playbackSpeed: Float,
  seekRequestMs: Long?,
  onSeekConsumed: () -> Unit,
  onProgressUpdate: (posMs: Long, durMs: Long, isPlaying: Boolean) -> Unit,
  onBufferingChanged: (Boolean) -> Unit,
  onVideoSizeChanged: (width: Int, height: Int) -> Unit,
  onPlaybackEnded: () -> Unit,
  onError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = androidx.compose.ui.platform.LocalContext.current
  val mediaPlayerRef = remember { mutableStateOf<MediaPlayer?>(null) }
  var isPrepared by remember(mediaUri) { mutableStateOf(false) }
  var pendingSurface by remember { mutableStateOf<Surface?>(null) }

  // Helper to safely prepare native MediaPlayer for current URI
  fun initAndPrepare(surface: Surface?) {
    runCatching {
      mediaPlayerRef.value?.reset()
      mediaPlayerRef.value?.release()
    }
    mediaPlayerRef.value = null
    isPrepared = false
    onBufferingChanged(true)

    val mp = MediaPlayer()
    mediaPlayerRef.value = mp
    runCatching {
      mp.setAudioAttributes(
        AndroidAudioAttributes.Builder()
          .setUsage(AndroidAudioAttributes.USAGE_MEDIA)
          .setContentType(
            if (isAudio) AndroidAudioAttributes.CONTENT_TYPE_MUSIC
            else AndroidAudioAttributes.CONTENT_TYPE_MOVIE
          )
          .build()
      )
      if (!isAudio && surface != null) {
        mp.setSurface(surface)
      }
      mp.setDataSource(context, Uri.parse(mediaUri))
      mp.isLooping = repeatOne
      val vol = if (isMuted) 0f else 1f
      mp.setVolume(vol, vol)
      mp.setOnVideoSizeChangedListener { _, w, h ->
        if (w > 0 && h > 0) onVideoSizeChanged(w, h)
      }
      mp.setOnPreparedListener { prepared ->
        isPrepared = true
        onBufferingChanged(false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && playbackSpeed != 1.0f) {
          runCatching {
            prepared.playbackParams = PlaybackParams().setSpeed(playbackSpeed)
          }
        }
        val volNow = if (isMuted) 0f else 1f
        prepared.setVolume(volNow, volNow)
        prepared.isLooping = repeatOne
        if (isPlayingRequested) {
          runCatching { prepared.start() }
        }
        onProgressUpdate(0L, prepared.duration.coerceAtLeast(0).toLong(), prepared.isPlaying)
      }
      mp.setOnCompletionListener {
        if (!repeatOne) {
          onProgressUpdate(
            mp.duration.coerceAtLeast(0).toLong(),
            mp.duration.coerceAtLeast(0).toLong(),
            false,
          )
          onPlaybackEnded()
        }
      }
      mp.setOnErrorListener { _, what, extra ->
        isPrepared = false
        onBufferingChanged(false)
        onError("Native player error ($what / $extra).")
        true
      }
      mp.prepareAsync()
    }.onFailure { err ->
      isPrepared = false
      onBufferingChanged(false)
      onError(err.message ?: "Native player failed to open this media.")
    }
  }

  // Re-prepare when URI changes
  LaunchedEffect(mediaUri) {
    if (isAudio) {
      initAndPrepare(null)
    } else if (pendingSurface != null) {
      initAndPrepare(pendingSurface)
    }
  }

  // Sync play/pause
  LaunchedEffect(isPlayingRequested, isPrepared) {
    val mp = mediaPlayerRef.value ?: return@LaunchedEffect
    if (!isPrepared) return@LaunchedEffect
    runCatching {
      if (isPlayingRequested && !mp.isPlaying) {
        mp.start()
      } else if (!isPlayingRequested && mp.isPlaying) {
        mp.pause()
      }
    }
  }

  // Sync mute
  LaunchedEffect(isMuted, isPrepared) {
    val mp = mediaPlayerRef.value ?: return@LaunchedEffect
    runCatching {
      val v = if (isMuted) 0f else 1f
      mp.setVolume(v, v)
    }
  }

  // Sync repeat
  LaunchedEffect(repeatOne, isPrepared) {
    runCatching { mediaPlayerRef.value?.isLooping = repeatOne }
  }

  // Sync playback speed
  LaunchedEffect(playbackSpeed, isPrepared) {
    val mp = mediaPlayerRef.value ?: return@LaunchedEffect
    if (!isPrepared) return@LaunchedEffect
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      runCatching {
        val wasPlaying = mp.isPlaying
        mp.playbackParams = PlaybackParams().setSpeed(playbackSpeed)
        if (!wasPlaying && !isPlayingRequested) {
          mp.pause()
        }
      }
    }
  }

  // Handle seek requests
  LaunchedEffect(seekRequestMs, isPrepared) {
    val target = seekRequestMs ?: return@LaunchedEffect
    val mp = mediaPlayerRef.value
    if (mp != null && isPrepared) {
      runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          mp.seekTo(target, MediaPlayer.SEEK_CLOSEST_SYNC)
        } else {
          mp.seekTo(target.toInt())
        }
      }
      onSeekConsumed()
    }
  }

  // Poll progress
  LaunchedEffect(isPrepared, mediaUri) {
    while (true) {
      val mp = mediaPlayerRef.value
      if (mp != null && isPrepared) {
        runCatching {
          onProgressUpdate(
            mp.currentPosition.coerceAtLeast(0).toLong(),
            mp.duration.coerceAtLeast(0).toLong(),
            mp.isPlaying,
          )
        }
      }
      delay(220L)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      runCatching {
        mediaPlayerRef.value?.stop()
        mediaPlayerRef.value?.release()
      }
      mediaPlayerRef.value = null
      pendingSurface?.release()
      pendingSurface = null
    }
  }

  if (!isAudio) {
    AndroidView(
      factory = { ctx ->
        TextureView(ctx).apply {
          layoutParams =
            ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            )
          keepScreenOn = true
          surfaceTextureListener =
            object : TextureView.SurfaceTextureListener {
              override fun onSurfaceTextureAvailable(
                surface: SurfaceTexture,
                width: Int,
                height: Int,
              ) {
                val s = Surface(surface)
                pendingSurface = s
                initAndPrepare(s)
              }

              override fun onSurfaceTextureSizeChanged(
                surface: SurfaceTexture,
                width: Int,
                height: Int,
              ) = Unit

              override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                runCatching {
                  mediaPlayerRef.value?.setSurface(null)
                }
                pendingSurface?.release()
                pendingSurface = null
                return true
              }

              override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
            }
        }
      },
      update = { tv ->
        tv.keepScreenOn = isPlayingRequested
      },
      modifier = modifier,
    )
  }
}
