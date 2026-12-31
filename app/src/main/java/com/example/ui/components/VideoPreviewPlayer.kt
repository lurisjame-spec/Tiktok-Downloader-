package com.example.ui.components

import android.net.Uri
import android.view.Gravity
import android.view.TextureView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import coil.compose.AsyncImage
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.YodaTheme
import com.example.util.Formatters
import kotlinx.coroutines.delay

/**
 * Clean inline Media3 preview player using a standalone [AspectRatioFrameLayout] + [TextureView]
 * (no PlayerView surface collision) with decoder fallback, Retry, and Cancel pill.
 */
@OptIn(UnstableApi::class)
@Composable
fun Media3PreviewPlayer(
  mediaUrl: String,
  modifier: Modifier = Modifier,
  autoPlay: Boolean = true,
  userAgent: String? = null,
  httpHeaders: Map<String, String> = emptyMap(),
  onCancel: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val tokens = YodaTheme.glass
  var isBuffering by remember { mutableStateOf(true) }
  var isPlaying by remember { mutableStateOf(autoPlay) }
  var videoAspect by remember { mutableFloatStateOf(16f / 9f) }
  var errorText by remember { mutableStateOf<String?>(null) }
  var retryTrigger by remember { mutableLongStateOf(0L) }

  val exoPlayer =
    remember(context, userAgent, httpHeaders) {
      runCatching {
        buildRobustExoPlayer(context, isAudio = false, userAgent = userAgent, httpHeaders = httpHeaders)
          .apply { repeatMode = Player.REPEAT_MODE_ONE }
      }.getOrNull()
    }

  val cancelPreview: () -> Unit = {
    stopExoPlayerSafe(exoPlayer)
    onCancel?.invoke()
  }

  LaunchedEffect(mediaUrl, exoPlayer, retryTrigger) {
    val player = exoPlayer ?: return@LaunchedEffect
    isBuffering = true
    errorText = null
    runCatching {
      player.setMediaItem(buildMediaItemWithMime(mediaUrl, null))
      player.prepare()
      player.playWhenReady = autoPlay
    }.onFailure { err ->
      isBuffering = false
      errorText = err.message ?: "Unable to open preview stream."
    }
  }

  DisposableEffect(exoPlayer) {
    val player = exoPlayer ?: return@DisposableEffect onDispose {}
    val listener =
      object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          isBuffering = playbackState == Player.STATE_BUFFERING
        }

        override fun onIsPlayingChanged(playing: Boolean) {
          isPlaying = playing
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
          if (videoSize.width > 0 && videoSize.height > 0) {
            val ratio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
            if (ratio.isFinite() && ratio in 0.2f..5f) {
              videoAspect = ratio
            }
          }
        }

        override fun onPlayerError(error: PlaybackException) {
          isBuffering = false
          val cause = error.cause
          errorText =
            when (cause) {
              is HttpDataSource.InvalidResponseCodeException ->
                "Stream blocked or expired (HTTP ${cause.responseCode}). Try downloading or re-analyzing."
              else -> "Preview unavailable (${error.errorCodeName}). Tap Retry."
            }
        }
      }
    player.addListener(listener)

    val lifecycleObserver = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_PAUSE) {
        runCatching { player.pause() }
      }
    }
    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
      runCatching {
        player.removeListener(listener)
        player.release()
      }
    }
  }

  Box(
    modifier =
      modifier
        .background(ObsidianBg)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          enabled = exoPlayer != null && errorText == null,
        ) {
          exoPlayer?.let { p ->
            runCatching { if (p.isPlaying) p.pause() else p.play() }
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    if (exoPlayer == null || errorText != null) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(16.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.ErrorOutline,
          contentDescription = "Playback error",
          tint = ErrorCrimson,
          modifier = Modifier.size(30.dp),
        )
        Text(
          text = errorText ?: "Media engine unavailable on this device.",
          style = MaterialTheme.typography.bodySmall,
          color = Color.White,
          textAlign = TextAlign.Center,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (exoPlayer != null) {
            PlayerSolidPillButton(
              text = "Retry",
              backgroundColor = tokens.accentPrimary,
              contentColor = if (tokens.isDark) Color.Black else Color.White,
              onClick = { retryTrigger++ },
            )
          }
          if (onCancel != null) {
            PlayerSolidPillButton(
              text = "Cancel",
              backgroundColor = ErrorCrimson,
              contentColor = Color.White,
              onClick = cancelPreview,
            )
          }
        }
      }
    } else {
      PureExoTextureView(
        exoPlayer = exoPlayer,
        aspectRatio = videoAspect,
        keepScreenOn = isPlaying,
        modifier = Modifier.fillMaxSize(),
      )

      if (isBuffering) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CircularProgressIndicator(
            color = tokens.accentPrimary,
            strokeWidth = 3.dp,
            modifier = Modifier.size(36.dp),
          )
          if (onCancel != null) {
            PlayerSolidPillButton(
              text = "Cancel",
              backgroundColor = ErrorCrimson,
              contentColor = Color.White,
              onClick = cancelPreview,
            )
          }
        }
      } else if (!isPlaying) {
        Box(
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.62f))
              .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = "Resume preview",
            tint = Color.White,
            modifier = Modifier.size(28.dp),
          )
        }
      }
    }

    if (onCancel != null && errorText == null) {
      Row(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(6.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.74f))
            .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
            .clickable(onClick = cancelPreview)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("inline_preview_cancel_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "Cancel preview",
          tint = Color.White,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "Cancel",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

@OptIn(UnstableApi::class)
@Composable
private fun PureExoTextureView(
  exoPlayer: ExoPlayer,
  aspectRatio: Float,
  keepScreenOn: Boolean,
  modifier: Modifier = Modifier,
) {
  AndroidView(
    factory = { ctx ->
      val frame =
        AspectRatioFrameLayout(ctx).apply {
          layoutParams =
            ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            )
          resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
          setAspectRatio(aspectRatio.coerceIn(0.25f, 4f))
        }
      val textureView =
        TextureView(ctx).apply {
          layoutParams =
            FrameLayout.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
              Gravity.CENTER,
            )
          this.keepScreenOn = keepScreenOn
        }
      frame.addView(textureView)
      exoPlayer.setVideoTextureView(textureView)
      frame
    },
    update = { frame ->
      frame.setAspectRatio(aspectRatio.coerceIn(0.25f, 4f))
      val tv = frame.getChildAt(0) as? TextureView
      tv?.keepScreenOn = keepScreenOn
      if (tv != null) {
        runCatching { exoPlayer.setVideoTextureView(tv) }
      }
    },
    onRelease = { frame ->
      val tv = frame.getChildAt(0) as? TextureView
      if (tv != null) {
        runCatching { exoPlayer.clearVideoTextureView(tv) }
      }
    },
    modifier = modifier,
  )
}

/**
 * Full-featured Dual-Engine Built-In Media Player Dialog:
 * - Primary: Media3 ExoPlayer with clean TextureView + decoder fallback + real aspect ratio
 * - Automatic Fallback: Native Android MediaPlayer for device/vendor codecs (HEVC/ByteVC1/MIUI)
 * - Controls: Play/Pause (also tap video), Prev/Next, ±10s seek, Speed (0.5×–2×), Mute, Loop,
 *   Fullscreen, Share, External App, Retry, and high-contrast Cancel button.
 */
@OptIn(UnstableApi::class)
@Composable
fun BuiltInMediaPlayerDialog(
  mediaUri: String,
  title: String,
  isAudio: Boolean,
  coverUrl: String?,
  formatLabel: String,
  mimeTypeHint: String = if (isAudio) "audio/*" else "video/mp4",
  playlistBadge: String? = null,
  onPrevious: (() -> Unit)? = null,
  onNext: (() -> Unit)? = null,
  onClose: () -> Unit,
  onOpenExternal: () -> Unit,
  onShare: () -> Unit,
  userAgent: String? = null,
  httpHeaders: Map<String, String> = emptyMap(),
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val tokens = YodaTheme.glass

  var isFullscreen by remember { mutableStateOf(false) }
  var isBuffering by remember(mediaUri) { mutableStateOf(true) }
  var isPlaying by remember(mediaUri) { mutableStateOf(false) }
  var isMuted by remember { mutableStateOf(false) }
  var repeatOne by remember { mutableStateOf(false) }
  var speedIndex by remember { mutableIntStateOf(2) } // 1.0x default
  val playbackSpeed = PLAYBACK_SPEEDS[speedIndex]

  var currentPosMs by remember(mediaUri) { mutableLongStateOf(0L) }
  var durationMs by remember(mediaUri) { mutableLongStateOf(0L) }
  var isUserScrubbing by remember { mutableStateOf(false) }
  var scrubFraction by remember { mutableFloatStateOf(0f) }

  var videoAspect by remember(mediaUri) { mutableFloatStateOf(if (isAudio) 16f / 10f else 9f / 16f) }
  var useNativeEngine by remember(mediaUri) { mutableStateOf(false) }
  var nativePlayRequested by remember(mediaUri) { mutableStateOf(true) }
  var nativeSeekRequestMs by remember(mediaUri) { mutableStateOf<Long?>(null) }

  var playbackError by remember(mediaUri) { mutableStateOf<String?>(null) }
  var retryCounter by remember(mediaUri) { mutableLongStateOf(0L) }
  var showTapBadge by remember { mutableStateOf(false) }

  val effectiveMime =
    remember(mediaUri, mimeTypeHint) {
      resolveEffectiveMimeType(context, mediaUri, mimeTypeHint)
    }

  val exoPlayer =
    remember(context, isAudio, userAgent, httpHeaders, retryCounter) {
      runCatching {
        buildRobustExoPlayer(context, isAudio = isAudio, userAgent = userAgent, httpHeaders = httpHeaders)
      }.getOrNull()
    }

  val cancelAndClose: () -> Unit = {
    stopExoPlayerSafe(exoPlayer)
    nativePlayRequested = false
    onClose()
  }

  val togglePlayPause: () -> Unit = {
    if (useNativeEngine) {
      nativePlayRequested = !nativePlayRequested
      showTapBadge = true
    } else {
      exoPlayer?.let { player ->
        runCatching {
          if (player.isPlaying) {
            player.pause()
          } else {
            if (player.playbackState == Player.STATE_ENDED) {
              player.seekTo(0L)
            }
            player.play()
          }
          showTapBadge = true
        }
      }
    }
  }

  val seekToMs: (Long) -> Unit = { targetMs ->
    val clamped = if (durationMs > 0L) targetMs.coerceIn(0L, durationMs) else targetMs.coerceAtLeast(0L)
    currentPosMs = clamped
    if (useNativeEngine) {
      nativeSeekRequestMs = clamped
    } else {
      runCatching { exoPlayer?.seekTo(clamped) }
    }
  }

  // Brief play/pause overlay indicator after tapping viewport
  LaunchedEffect(showTapBadge, isPlaying) {
    if (showTapBadge) {
      delay(650L)
      showTapBadge = false
    }
  }

  // Prepare Media3 ExoPlayer when active
  LaunchedEffect(mediaUri, exoPlayer, useNativeEngine, retryCounter) {
    if (useNativeEngine) {
      stopExoPlayerSafe(exoPlayer)
      return@LaunchedEffect
    }
    val player = exoPlayer ?: run {
      if (isLocalMediaUri(mediaUri)) {
        useNativeEngine = true
      } else {
        playbackError = "Media engine unavailable on this device."
        isBuffering = false
      }
      return@LaunchedEffect
    }

    isBuffering = true
    playbackError = null
    runCatching {
      val item = buildMediaItemWithMime(mediaUri, effectiveMime)
      player.setMediaItem(item)
      player.volume = if (isMuted) 0f else 1f
      player.playbackParameters = PlaybackParameters(playbackSpeed)
      player.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
      player.prepare()
      player.playWhenReady = true
    }.onFailure { err ->
      if (isLocalMediaUri(mediaUri) && doesLocalUriExist(context, mediaUri)) {
        useNativeEngine = true
      } else {
        isBuffering = false
        playbackError =
          if (!doesLocalUriExist(context, mediaUri)) {
            "File not found on device. It may have been moved or deleted."
          } else {
            err.message ?: "Unable to open media file."
          }
      }
    }
  }

  // Sync ExoPlayer controls
  LaunchedEffect(repeatOne, exoPlayer) {
    exoPlayer?.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
  }

  LaunchedEffect(isMuted, exoPlayer) {
    exoPlayer?.volume = if (isMuted) 0f else 1f
  }

  LaunchedEffect(playbackSpeed, exoPlayer) {
    runCatching { exoPlayer?.playbackParameters = PlaybackParameters(playbackSpeed) }
  }

  // Poll ExoPlayer progress
  LaunchedEffect(exoPlayer, useNativeEngine) {
    if (useNativeEngine) return@LaunchedEffect
    val player = exoPlayer ?: return@LaunchedEffect
    while (true) {
      runCatching {
        if (!isUserScrubbing) {
          currentPosMs = player.currentPosition.coerceAtLeast(0L)
        }
        durationMs = player.duration.takeIf { it > 0L } ?: 0L
        isPlaying = player.isPlaying
      }
      delay(200L)
    }
  }

  // ExoPlayer listener + lifecycle cleanup
  DisposableEffect(exoPlayer) {
    val player = exoPlayer ?: return@DisposableEffect onDispose {}
    val listener =
      object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          if (!useNativeEngine) {
            isBuffering = playbackState == Player.STATE_BUFFERING
            if (playbackState == Player.STATE_ENDED && !repeatOne) {
              isPlaying = false
            }
          }
        }

        override fun onIsPlayingChanged(playing: Boolean) {
          if (!useNativeEngine) {
            isPlaying = playing
          }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
          if (!useNativeEngine && videoSize.width > 0 && videoSize.height > 0) {
            val ratio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
            if (ratio.isFinite() && ratio in 0.35f..3.0f) {
              videoAspect = ratio
            }
          }
        }

        override fun onPlayerError(error: PlaybackException) {
          if (useNativeEngine) return
          // Auto-fallback to native Android MediaPlayer for local files (MIUI/HyperOS/HEVC codecs)
          if (isLocalMediaUri(mediaUri) && doesLocalUriExist(context, mediaUri)) {
            stopExoPlayerSafe(player)
            playbackError = null
            nativePlayRequested = true
            useNativeEngine = true
          } else {
            isBuffering = false
            playbackError =
              if (isLocalMediaUri(mediaUri) && !doesLocalUriExist(context, mediaUri)) {
                "File not found on device. It may have been moved or deleted."
              } else {
                "Playback error (${error.errorCodeName}). Tap Retry or open in an external app."
              }
          }
        }
      }
    player.addListener(listener)

    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_PAUSE) {
        if (useNativeEngine) {
          nativePlayRequested = false
        } else {
          runCatching { player.pause() }
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      runCatching {
        player.removeListener(listener)
        player.release()
      }
    }
  }

  val pulseScale =
    if (isAudio && isPlaying) {
      val inf = rememberInfiniteTransition(label = "audio_pulse")
      val p by
        inf.animateFloat(
          initialValue = 1f,
          targetValue = 1.07f,
          animationSpec =
            infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
          label = "audio_pulse_scale",
        )
      p
    } else 1f

  Dialog(
    onDismissRequest = cancelAndClose,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    val cardModifier =
      if (isFullscreen) Modifier.fillMaxSize()
      else Modifier.fillMaxWidth(0.95f).widthIn(max = 600.dp)

    GlassCard(
      frostedModal = true,
      cornerRadius = if (isFullscreen) 0.dp else 22.dp,
      contentPadding = PaddingValues(14.dp),
      modifier = cardModifier.testTag("builtin_media_player_dialog"),
    ) {
      Column(
        modifier = if (isFullscreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Header bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              color = tokens.textPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              val engineTag = if (useNativeEngine) "Native Engine" else "HD Engine"
              val meta =
                listOfNotNull(
                  formatLabel,
                  engineTag,
                  playlistBadge,
                ).joinToString(" · ")
              Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.accentPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (!isAudio) {
              IconButton(
                onClick = { isFullscreen = !isFullscreen },
                modifier = Modifier.testTag("player_fullscreen_toggle"),
              ) {
                Icon(
                  imageVector =
                    if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                  contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                  tint = tokens.textPrimary,
                )
              }
            }
            IconButton(
              onClick = cancelAndClose,
              modifier = Modifier.testTag("player_close_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Cancel and close built-in player",
                tint = tokens.textPrimary,
              )
            }
          }
        }

        // Video / Audio Viewport — adapts smoothly to portrait TikTok (9:16) & landscape (16:9)
        val viewportModifier =
          if (isFullscreen) {
            Modifier.fillMaxWidth().weight(1f)
          } else if (isAudio) {
            Modifier.fillMaxWidth().height(210.dp)
          } else {
            val isPortrait = videoAspect < 0.95f
            Modifier.fillMaxWidth().heightIn(min = 210.dp, max = if (isPortrait) 380.dp else 250.dp)
          }

        Box(
          modifier =
            viewportModifier
              .clip(RoundedCornerShape(16.dp))
              .background(
                if (isAudio) {
                  Brush.verticalGradient(listOf(tokens.backdropMid, tokens.backdropBottom))
                } else {
                  Brush.verticalGradient(listOf(Color.Black, Color.Black))
                }
              )
              .border(1.dp, tokens.borderSubtle, RoundedCornerShape(16.dp))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = playbackError == null && !isAudio,
                onClick = togglePlayPause,
              ),
          contentAlignment = Alignment.Center,
        ) {
          when {
            playbackError != null -> {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(20.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ErrorOutline,
                  contentDescription = "Playback error",
                  tint = ErrorCrimson,
                  modifier = Modifier.size(36.dp),
                )
                Text(
                  text = playbackError.orEmpty(),
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White,
                  textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  PlayerSolidPillButton(
                    text = "Retry",
                    backgroundColor = tokens.accentPrimary,
                    contentColor = if (tokens.isDark) Color.Black else Color.White,
                    onClick = {
                      playbackError = null
                      useNativeEngine = false
                      retryCounter++
                    },
                  )
                  PlayerSolidPillButton(
                    text = "Cancel",
                    backgroundColor = ErrorCrimson,
                    contentColor = Color.White,
                    onClick = cancelAndClose,
                  )
                }
              }
            }

            isAudio -> {
              if (useNativeEngine) {
                NativeMediaPlayerSurface(
                  mediaUri = mediaUri,
                  isAudio = true,
                  isPlayingRequested = nativePlayRequested,
                  isMuted = isMuted,
                  repeatOne = repeatOne,
                  playbackSpeed = playbackSpeed,
                  seekRequestMs = nativeSeekRequestMs,
                  onSeekConsumed = { nativeSeekRequestMs = null },
                  onProgressUpdate = { pos, dur, playing ->
                    if (!isUserScrubbing) currentPosMs = pos
                    durationMs = dur
                    isPlaying = playing
                  },
                  onBufferingChanged = { isBuffering = it },
                  onVideoSizeChanged = { _, _ -> },
                  onPlaybackEnded = {
                    isPlaying = false
                    nativePlayRequested = false
                  },
                  onError = { msg ->
                    playbackError = "Unable to play audio: $msg"
                  },
                )
              }
              Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                if (!coverUrl.isNullOrBlank()) {
                  AsyncImage(
                    model = coverUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = 0.28f,
                  )
                }
                Box(
                  modifier =
                    Modifier.size(100.dp)
                      .scale(pulseScale)
                      .clip(CircleShape)
                      .background(tokens.brandGradientBrush)
                      .border(2.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = "Audio playback",
                    tint = Color.White,
                    modifier = Modifier.size(46.dp),
                  )
                }
              }
            }

            useNativeEngine -> {
              val aspectModifier =
                Modifier.aspectRatio(videoAspect.coerceIn(0.45f, 2.4f), matchHeightConstraintsFirst = true)
              Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
              ) {
                NativeMediaPlayerSurface(
                  mediaUri = mediaUri,
                  isAudio = false,
                  isPlayingRequested = nativePlayRequested,
                  isMuted = isMuted,
                  repeatOne = repeatOne,
                  playbackSpeed = playbackSpeed,
                  seekRequestMs = nativeSeekRequestMs,
                  onSeekConsumed = { nativeSeekRequestMs = null },
                  onProgressUpdate = { pos, dur, playing ->
                    if (!isUserScrubbing) currentPosMs = pos
                    durationMs = dur
                    isPlaying = playing
                  },
                  onBufferingChanged = { isBuffering = it },
                  onVideoSizeChanged = { w, h ->
                    val r = w.toFloat() / h.toFloat()
                    if (r.isFinite() && r in 0.35f..3.0f) {
                      videoAspect = r
                    }
                  },
                  onPlaybackEnded = {
                    isPlaying = false
                    nativePlayRequested = false
                  },
                  onError = { msg ->
                    playbackError = "Unable to play video ($msg). Try External App."
                  },
                  modifier = aspectModifier,
                )
              }
            }

            exoPlayer != null -> {
              PureExoTextureView(
                exoPlayer = exoPlayer,
                aspectRatio = videoAspect,
                keepScreenOn = isPlaying,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }

          // Tap-to-pause visual feedback
          androidx.compose.animation.AnimatedVisibility(
            visible = showTapBadge && playbackError == null && !isBuffering && !isAudio,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(220)),
          ) {
            Box(
              modifier =
                Modifier.size(62.dp)
                  .clip(CircleShape)
                  .background(Color.Black.copy(alpha = 0.62f))
                  .border(1.2.dp, Color.White.copy(alpha = 0.7f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (isPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp),
              )
            }
          }

          if (isBuffering && playbackError == null) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator(
                color = tokens.accentPrimary,
                strokeWidth = 3.dp,
                modifier = Modifier.size(36.dp),
              )
              PlayerSolidPillButton(
                text = "Cancel Loading",
                backgroundColor = ErrorCrimson,
                contentColor = Color.White,
                onClick = cancelAndClose,
                modifier = Modifier.testTag("player_buffering_cancel_button"),
              )
            }
          }
        }

        // Utility Strip: Speed + Mute + Loop + Share
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier =
              Modifier.heightIn(min = 40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.accentPrimary.copy(alpha = if (tokens.isDark) 0.22f else 0.14f))
                .border(1.dp, tokens.accentPrimary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .clickable { speedIndex = (speedIndex + 1) % PLAYBACK_SPEEDS.size }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("player_speed_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Speed,
              contentDescription = "Playback speed",
              tint = if (tokens.isDark) tokens.accentPrimary else tokens.accentSecondary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = formatSpeedLabel(playbackSpeed),
              style = MaterialTheme.typography.labelMedium,
              color = tokens.textPrimary,
              fontWeight = FontWeight.Bold,
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { isMuted = !isMuted },
              modifier = Modifier.testTag("player_mute_button"),
            ) {
              Icon(
                imageVector =
                  if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                  else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = if (isMuted) "Unmute" else "Mute",
                tint = if (isMuted) ErrorCrimson else tokens.textPrimary,
              )
            }
            IconButton(
              onClick = { repeatOne = !repeatOne },
              modifier = Modifier.testTag("player_repeat_button"),
            ) {
              Icon(
                imageVector = if (repeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = "Toggle repeat",
                tint = if (repeatOne) tokens.accentPrimary else tokens.textMuted,
              )
            }
            IconButton(
              onClick = {
                playbackError = null
                useNativeEngine = !useNativeEngine
                if (!useNativeEngine) retryCounter++
              },
              modifier = Modifier.testTag("player_switch_engine_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Switch playback engine",
                tint = tokens.textSecondary,
              )
            }
            IconButton(onClick = onShare, modifier = Modifier.testTag("player_share_button")) {
              Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = "Share media",
                tint = tokens.accentPrimary,
              )
            }
          }
        }

        // High-Contrast Seek Bar (crisp on both dark & Arctic Frost light theme!)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          val safeDuration = durationMs.coerceAtLeast(1L).toFloat()
          val displayFraction =
            if (isUserScrubbing) scrubFraction
            else if (durationMs > 0L) (currentPosMs.toFloat() / safeDuration).coerceIn(0f, 1f)
            else 0f
          val sliderThumbColor = if (tokens.isDark) Color.White else tokens.accentPrimary
          val sliderTrackInactive =
            if (tokens.isDark) Color.White.copy(alpha = 0.25f)
            else tokens.accentPrimary.copy(alpha = 0.22f)

          Slider(
            value = displayFraction,
            onValueChange = { fraction ->
              if (durationMs > 0L) {
                isUserScrubbing = true
                scrubFraction = fraction
                currentPosMs = (fraction * durationMs).toLong()
              }
            },
            onValueChangeFinished = {
              if (durationMs > 0L && isUserScrubbing) {
                seekToMs((scrubFraction * durationMs).toLong())
              }
              isUserScrubbing = false
            },
            enabled = durationMs > 0L,
            colors =
              SliderDefaults.colors(
                thumbColor = sliderThumbColor,
                activeTrackColor = tokens.accentPrimary,
                inactiveTrackColor = sliderTrackInactive,
                disabledThumbColor = tokens.textMuted.copy(alpha = 0.5f),
                disabledActiveTrackColor = tokens.textMuted.copy(alpha = 0.35f),
                disabledInactiveTrackColor = sliderTrackInactive,
              ),
            modifier = Modifier.fillMaxWidth().testTag("player_seek_slider"),
          )
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = Formatters.formatDuration((currentPosMs / 1000L).toInt()),
              fontFamily = JetBrainsMonoFamily,
              style = MaterialTheme.typography.labelSmall,
              color = tokens.textSecondary,
            )
            Text(
              text = Formatters.formatDuration((durationMs / 1000L).toInt()),
              fontFamily = JetBrainsMonoFamily,
              style = MaterialTheme.typography.labelSmall,
              color = tokens.textSecondary,
            )
          }
        }

        // Transport Controls: Prev | -10s | Play/Pause | +10s | Next
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = { onPrevious?.invoke() },
            enabled = onPrevious != null,
            modifier = Modifier.testTag("player_prev_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SkipPrevious,
              contentDescription = "Previous video",
              tint = if (onPrevious != null) tokens.textPrimary else tokens.textMuted.copy(alpha = 0.35f),
              modifier = Modifier.size(28.dp),
            )
          }
          IconButton(
            onClick = { seekToMs(currentPosMs - 10_000L) },
            modifier = Modifier.testTag("player_rewind_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Replay10,
              contentDescription = "Rewind 10 seconds",
              tint = tokens.textPrimary,
              modifier = Modifier.size(28.dp),
            )
          }

          IconButton(
            onClick = togglePlayPause,
            modifier =
              Modifier.size(58.dp)
                .clip(CircleShape)
                .background(tokens.brandGradientBrush)
                .border(1.2.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                .testTag("player_play_pause_button"),
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = if (isPlaying) "Pause" else "Play",
              tint = Color.White,
              modifier = Modifier.size(32.dp),
            )
          }

          IconButton(
            onClick = { seekToMs(currentPosMs + 10_000L) },
            modifier = Modifier.testTag("player_forward_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Forward10,
              contentDescription = "Forward 10 seconds",
              tint = tokens.textPrimary,
              modifier = Modifier.size(28.dp),
            )
          }
          IconButton(
            onClick = { onNext?.invoke() },
            enabled = onNext != null,
            modifier = Modifier.testTag("player_next_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SkipNext,
              contentDescription = "Next video",
              tint = if (onNext != null) tokens.textPrimary else tokens.textMuted.copy(alpha = 0.35f),
              modifier = Modifier.size(28.dp),
            )
          }
        }

        // High-Contrast Bottom Actions: External App + Solid Crimson Cancel
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          GlassActionChip(
            text = "External App",
            onClick = onOpenExternal,
            accentColor = tokens.accentSecondary,
            modifier = Modifier.weight(1f),
            leadingIcon = {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = tokens.textPrimary,
                modifier = Modifier.size(16.dp),
              )
            },
          )
          PlayerSolidActionButton(
            text = "Cancel",
            backgroundColor = ErrorCrimson,
            contentColor = Color.White,
            onClick = cancelAndClose,
            modifier = Modifier.weight(1f).testTag("player_cancel_button"),
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Cancel,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
            },
          )
        }
      }
    }
  }
}

@Composable
private fun PlayerSolidPillButton(
  text: String,
  backgroundColor: Color,
  contentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(999.dp))
        .background(backgroundColor)
        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge,
      color = contentColor,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
    )
  }
}

@Composable
private fun PlayerSolidActionButton(
  text: String,
  backgroundColor: Color,
  contentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  Row(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(backgroundColor)
        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    if (leadingIcon != null) {
      leadingIcon()
      Spacer(modifier = Modifier.width(6.dp))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge,
      color = contentColor,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
