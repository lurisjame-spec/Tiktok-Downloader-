package com.example.ui.components

import android.view.Gravity
import android.view.TextureView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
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
import androidx.compose.ui.input.pointer.pointerInput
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
  resizeMode: Int = AspectRatioFrameLayout.RESIZE_MODE_FIT,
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
          this.resizeMode = resizeMode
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
      frame.resizeMode = resizeMode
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
 * Full-Screen Cinematic Built-In Media Player & HD Image Viewer:
 * - Opens full-screen edge-to-edge by default with floating glass toolbars & live animations
 * - Auto-hiding animated Top & Bottom toolbars (tap to toggle, double-tap to play/pause or zoom)
 * - Live animated Canvas equalizer strip + pulsing live status indicator + animated Play/Pause halo
 * - Dual-engine playback (Media3 ExoPlayer + automatic Native MediaPlayer fallback)
 * - Interactive pinch-to-zoom HD image viewer when [isImage] is true
 */
@OptIn(UnstableApi::class)
@Composable
fun BuiltInMediaPlayerDialog(
  mediaUri: String,
  title: String,
  isAudio: Boolean,
  isImage: Boolean = false,
  coverUrl: String?,
  formatLabel: String,
  mimeTypeHint: String = if (isImage) "image/*" else if (isAudio) "audio/*" else "video/mp4",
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

  var isFullscreen by remember { mutableStateOf(true) }
  var controlsVisible by remember(mediaUri) { mutableStateOf(true) }
  var interactionTick by remember { mutableIntStateOf(0) }
  var fillCropMode by remember { mutableStateOf(false) }
  var imageZoom by remember(mediaUri) { mutableFloatStateOf(1f) }

  var isBuffering by remember(mediaUri) { mutableStateOf(!isImage) }
  var isPlaying by remember(mediaUri) { mutableStateOf(false) }
  var isMuted by remember { mutableStateOf(false) }
  var repeatOne by remember { mutableStateOf(false) }
  var speedIndex by remember { mutableIntStateOf(2) } // 1.0x
  val playbackSpeed = PLAYBACK_SPEEDS[speedIndex]

  var currentPosMs by remember(mediaUri) { mutableLongStateOf(0L) }
  var durationMs by remember(mediaUri) { mutableLongStateOf(0L) }
  var isUserScrubbing by remember { mutableStateOf(false) }
  var scrubFraction by remember { mutableFloatStateOf(0f) }

  var videoAspect by remember(mediaUri) { mutableFloatStateOf(if (isAudio) 16f / 10f else 9f / 16f) }
  var useNativeEngine by remember(mediaUri) { mutableStateOf(false) }
  var nativePlayRequested by remember(mediaUri) { mutableStateOf(!isImage) }
  var nativeSeekRequestMs by remember(mediaUri) { mutableStateOf<Long?>(null) }

  var playbackError by remember(mediaUri) { mutableStateOf<String?>(null) }
  var retryCounter by remember(mediaUri) { mutableLongStateOf(0L) }
  var showTapBadge by remember { mutableStateOf(false) }

  val effectiveMime =
    remember(mediaUri, mimeTypeHint) {
      resolveEffectiveMimeType(context, mediaUri, mimeTypeHint)
    }

  val exoPlayer =
    remember(context, isAudio, isImage, userAgent, httpHeaders, retryCounter) {
      if (isImage) null
      else
        runCatching {
          buildRobustExoPlayer(context, isAudio = isAudio, userAgent = userAgent, httpHeaders = httpHeaders)
        }.getOrNull()
    }

  val touchControls: () -> Unit = {
    controlsVisible = true
    interactionTick++
  }

  val cancelAndClose: () -> Unit = {
    stopExoPlayerSafe(exoPlayer)
    nativePlayRequested = false
    onClose()
  }

  val togglePlayPause: () -> Unit = {
    if (!isImage) {
      touchControls()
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
  }

  val seekToMs: (Long) -> Unit = { targetMs ->
    touchControls()
    val clamped = if (durationMs > 0L) targetMs.coerceIn(0L, durationMs) else targetMs.coerceAtLeast(0L)
    currentPosMs = clamped
    if (useNativeEngine) {
      nativeSeekRequestMs = clamped
    } else {
      runCatching { exoPlayer?.seekTo(clamped) }
    }
  }

  // Auto-hide toolbars while video is actively playing in fullscreen
  LaunchedEffect(controlsVisible, isPlaying, isUserScrubbing, isBuffering, playbackError, isAudio, isImage, isFullscreen, interactionTick) {
    if (
      controlsVisible &&
      isFullscreen &&
      !isImage &&
      !isAudio &&
      isPlaying &&
      !isUserScrubbing &&
      !isBuffering &&
      playbackError == null
    ) {
      delay(3800L)
      controlsVisible = false
    }
  }

  LaunchedEffect(showTapBadge, isPlaying) {
    if (showTapBadge) {
      delay(650L)
      showTapBadge = false
    }
  }

  // Prepare Media3 ExoPlayer when active (skip for image viewer)
  LaunchedEffect(mediaUri, exoPlayer, useNativeEngine, retryCounter, isImage) {
    if (isImage) {
      isBuffering = false
      playbackError = null
      return@LaunchedEffect
    }
    if (useNativeEngine) {
      stopExoPlayerSafe(exoPlayer)
      return@LaunchedEffect
    }
    val player =
      exoPlayer ?: run {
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

  LaunchedEffect(repeatOne, exoPlayer) {
    exoPlayer?.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
  }

  LaunchedEffect(isMuted, exoPlayer) {
    exoPlayer?.volume = if (isMuted) 0f else 1f
  }

  LaunchedEffect(playbackSpeed, exoPlayer) {
    runCatching { exoPlayer?.playbackParameters = PlaybackParameters(playbackSpeed) }
  }

  LaunchedEffect(exoPlayer, useNativeEngine, isImage) {
    if (isImage || useNativeEngine) return@LaunchedEffect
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

  DisposableEffect(exoPlayer) {
    val player = exoPlayer ?: return@DisposableEffect onDispose {}
    val listener =
      object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          if (!useNativeEngine) {
            isBuffering = playbackState == Player.STATE_BUFFERING
            if (playbackState == Player.STATE_ENDED && !repeatOne) {
              isPlaying = false
              controlsVisible = true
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
          if (isLocalMediaUri(mediaUri) && doesLocalUriExist(context, mediaUri)) {
            stopExoPlayerSafe(player)
            playbackError = null
            nativePlayRequested = true
            useNativeEngine = true
          } else {
            isBuffering = false
            controlsVisible = true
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

  val pulseInf = rememberInfiniteTransition(label = "player_halo_pulse")
  val haloScale by
    pulseInf.animateFloat(
      initialValue = 1f,
      targetValue = 1.09f,
      animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "player_halo_scale",
    )
  val playBtnScale by
    animateFloatAsState(
      targetValue = if (isPlaying) 1.04f else 1f,
      animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
      label = "play_btn_scale",
    )

  Dialog(
    onDismissRequest = cancelAndClose,
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    val rootModifier =
      if (isFullscreen) {
        Modifier.fillMaxSize().background(Color(0xFF04060A))
      } else {
        Modifier.fillMaxWidth(0.95f)
          .widthIn(max = 620.dp)
          .heightIn(min = 420.dp, max = 560.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(Color(0xFF070A10))
          .border(1.dp, tokens.accentPrimary.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
      }

    Box(
      modifier = rootModifier.testTag("builtin_media_player_dialog"),
      contentAlignment = Alignment.Center,
    ) {
      // Layer 1: Edge-to-edge media canvas (video / audio / zoomable HD image)
      Box(
        modifier =
          Modifier.fillMaxSize()
            .pointerInput(isImage, playbackError) {
              if (!isImage && playbackError == null) {
                detectTapGestures(
                  onTap = {
                    controlsVisible = !controlsVisible
                    if (controlsVisible) interactionTick++
                  },
                  onDoubleTap = {
                    if (!isAudio) togglePlayPause()
                  },
                )
              }
            },
        contentAlignment = Alignment.Center,
      ) {
        when {
          isImage -> {
            ZoomableHdImageViewer(
              imageUrl = mediaUri,
              title = title,
              accentColor = tokens.accentPrimary,
              onSingleTap = {
                controlsVisible = !controlsVisible
                if (controlsVisible) interactionTick++
              },
              onZoomChanged = { z -> imageZoom = z },
              modifier = Modifier.fillMaxSize(),
            )
          }

          playbackError != null -> {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.padding(24.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Playback error",
                tint = ErrorCrimson,
                modifier = Modifier.size(44.dp),
              )
              Text(
                text = playbackError.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                onError = { msg -> playbackError = "Unable to play audio: $msg" },
              )
            }
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(
                        tokens.accentPrimary.copy(alpha = 0.24f),
                        Color(0xFF06090F),
                        tokens.accentSecondary.copy(alpha = 0.22f),
                      )
                    )
                  ),
              contentAlignment = Alignment.Center,
            ) {
              if (!coverUrl.isNullOrBlank()) {
                AsyncImage(
                  model = coverUrl,
                  contentDescription = title,
                  contentScale = ContentScale.Crop,
                  alpha = 0.22f,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp),
                modifier = Modifier.padding(bottom = 140.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  // Outer animated glow ring
                  Box(
                    modifier =
                      Modifier.size(152.dp)
                        .scale(if (isPlaying) haloScale else 1f)
                        .clip(CircleShape)
                        .background(tokens.accentPrimary.copy(alpha = if (isPlaying) 0.24f else 0.1f))
                        .border(1.5.dp, tokens.accentPrimary.copy(alpha = 0.45f), CircleShape),
                  )
                  Box(
                    modifier =
                      Modifier.size(116.dp)
                        .clip(CircleShape)
                        .background(tokens.brandGradientBrush)
                        .border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.MusicNote,
                      contentDescription = "Audio playback",
                      tint = Color.White,
                      modifier = Modifier.size(54.dp),
                    )
                  }
                }
                LiveAnimatedEqualizer(
                  isPlaying = isPlaying,
                  primaryColor = tokens.accentPrimary,
                  secondaryColor = tokens.accentSecondary,
                  barCount = 15,
                  modifier = Modifier.width(200.dp).height(44.dp),
                )
              }
            }
          }

          useNativeEngine -> {
            val aspectModifier =
              if (fillCropMode) Modifier.fillMaxSize()
              else Modifier.aspectRatio(videoAspect.coerceIn(0.45f, 2.4f), matchHeightConstraintsFirst = true)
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
                  if (r.isFinite() && r in 0.35f..3.0f) videoAspect = r
                },
                onPlaybackEnded = {
                  isPlaying = false
                  nativePlayRequested = false
                  controlsVisible = true
                },
                onError = { msg -> playbackError = "Unable to play video ($msg). Try External App." },
                modifier = aspectModifier,
              )
            }
          }

          exoPlayer != null -> {
            PureExoTextureView(
              exoPlayer = exoPlayer,
              aspectRatio = videoAspect,
              keepScreenOn = isPlaying,
              resizeMode =
                if (fillCropMode) AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                else AspectRatioFrameLayout.RESIZE_MODE_FIT,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }

        // Layer 1b: Subtle ambient dark vignettes so floating toolbars stay ultra-crisp
        androidx.compose.animation.AnimatedVisibility(
          visible = controlsVisible,
          enter = fadeIn(tween(220)),
          exit = fadeOut(tween(260)),
          modifier = Modifier.fillMaxSize(),
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(140.dp)
                  .align(Alignment.TopCenter)
                  .background(
                    Brush.verticalGradient(
                      listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                    )
                  ),
            )
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(260.dp)
                  .align(Alignment.BottomCenter)
                  .background(
                    Brush.verticalGradient(
                      listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                    )
                  ),
            )
          }
        }

        // Double-tap visual pulse badge
        androidx.compose.animation.AnimatedVisibility(
          visible = showTapBadge && playbackError == null && !isBuffering && !isAudio && !isImage,
          enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.8f),
          exit = fadeOut(tween(220)) + scaleOut(targetScale = 1.15f),
        ) {
          Box(
            modifier =
              Modifier.size(72.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.65f))
                .border(1.5.dp, tokens.accentPrimary.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(38.dp),
            )
          }
        }

        // Buffering spinner with cancel button
        if (isBuffering && playbackError == null && !isImage) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator(
              color = tokens.accentPrimary,
              strokeWidth = 3.5.dp,
              modifier = Modifier.size(44.dp),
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

      // Layer 2: Live Animated Top Glass Toolbar
      androidx.compose.animation.AnimatedVisibility(
        visible = controlsVisible,
        enter =
          slideInVertically(
            animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            initialOffsetY = { -it },
          ) + fadeIn(tween(200)),
        exit = slideOutVertically(tween(220), targetOffsetY = { -it }) + fadeOut(tween(180)),
        modifier =
          Modifier.align(Alignment.TopCenter)
            .fillMaxWidth()
            .then(if (isFullscreen) Modifier.statusBarsPadding() else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(20.dp))
              .background(Color.Black.copy(alpha = 0.56f))
              .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
              .padding(horizontal = 6.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          IconButton(
            onClick = cancelAndClose,
            modifier = Modifier.testTag("player_close_button"),
          ) {
            Icon(
              imageVector = if (isFullscreen) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Close,
              contentDescription = "Close player",
              tint = Color.White,
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleSmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              LivePulseDot(
                isActive = isImage || isPlaying || isBuffering,
                color = if (playbackError != null) ErrorCrimson else tokens.accentPrimary,
              )
              val badgeText =
                when {
                  isImage ->
                    listOfNotNull(
                      formatLabel,
                      if (imageZoom > 1.05f) "${"%.1f".format(imageZoom)}×" else "Pinch Zoom",
                      playlistBadge,
                    ).joinToString(" · ")
                  else ->
                    listOfNotNull(
                      formatLabel,
                      if (useNativeEngine) "Native" else "HD Engine",
                      playlistBadge,
                    ).joinToString(" · ")
                }
              Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.accentPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          if (!isAudio && !isImage) {
            IconButton(
              onClick = {
                touchControls()
                fillCropMode = !fillCropMode
              },
              modifier = Modifier.testTag("player_aspect_toggle"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AspectRatio,
                contentDescription = if (fillCropMode) "Fit video" else "Fill screen",
                tint = if (fillCropMode) tokens.accentPrimary else Color.White,
              )
            }
          }

          IconButton(
            onClick = {
              touchControls()
              isFullscreen = !isFullscreen
            },
            modifier = Modifier.testTag("player_fullscreen_toggle"),
          ) {
            Icon(
              imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
              contentDescription = if (isFullscreen) "Compact view" else "Full screen",
              tint = Color.White,
            )
          }
        }
      }

      // Layer 3: Live Animated Bottom Full Toolbar
      androidx.compose.animation.AnimatedVisibility(
        visible = controlsVisible,
        enter =
          slideInVertically(
            animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            initialOffsetY = { it },
          ) + fadeIn(tween(220)),
        exit = slideOutVertically(tween(220), targetOffsetY = { it }) + fadeOut(tween(180)),
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 12.dp, vertical = 12.dp),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(24.dp))
              .background(Color.Black.copy(alpha = 0.62f))
              .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
              .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (isImage) {
            // Image Viewer Full Toolbar
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              PlayerOverlayIconPill(
                onClick = { onPrevious?.invoke() },
                enabled = onPrevious != null,
                modifier = Modifier.testTag("player_prev_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.SkipPrevious,
                  contentDescription = "Previous image",
                  tint = if (onPrevious != null) Color.White else Color.White.copy(alpha = 0.35f),
                )
              }

              PlayerToolbarPill(
                text = "Share",
                backgroundColor = tokens.accentPrimary.copy(alpha = 0.24f),
                contentColor = Color.White,
                borderColor = tokens.accentPrimary.copy(alpha = 0.65f),
                onClick = onShare,
                modifier = Modifier.testTag("player_share_button"),
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    tint = tokens.accentPrimary,
                    modifier = Modifier.size(16.dp),
                  )
                },
              )

              PlayerToolbarPill(
                text = "External",
                backgroundColor = Color.White.copy(alpha = 0.12f),
                contentColor = Color.White,
                onClick = onOpenExternal,
                leadingIcon = {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                },
              )

              PlayerToolbarPill(
                text = "Close",
                backgroundColor = ErrorCrimson,
                contentColor = Color.White,
                borderColor = Color.White.copy(alpha = 0.3f),
                onClick = cancelAndClose,
                modifier = Modifier.testTag("player_cancel_button"),
              )

              PlayerOverlayIconPill(
                onClick = { onNext?.invoke() },
                enabled = onNext != null,
                modifier = Modifier.testTag("player_next_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.SkipNext,
                  contentDescription = "Next image",
                  tint = if (onNext != null) Color.White else Color.White.copy(alpha = 0.35f),
                )
              }
            }
          } else {
            // Live Equalizer + Playback Status Strip
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              LivePulseDot(
                isActive = isPlaying,
                color = if (isPlaying) tokens.accentPrimary else Color.White.copy(alpha = 0.45f),
              )
              Text(
                text =
                  when {
                    isBuffering -> "BUFFERING"
                    isPlaying -> "LIVE"
                    else -> "PAUSED"
                  },
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = if (isPlaying) tokens.accentPrimary else Color.White.copy(alpha = 0.7f),
                fontWeight = FontWeight.Bold,
              )
              LiveAnimatedEqualizer(
                isPlaying = isPlaying,
                primaryColor = tokens.accentPrimary,
                secondaryColor = tokens.accentSecondary,
                barCount = 24,
                modifier = Modifier.weight(1f).height(20.dp),
              )
              Text(
                text = formatSpeedLabel(playbackSpeed),
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
              )
            }

            // High-Contrast Glowing Seek Bar
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
              val safeDuration = durationMs.coerceAtLeast(1L).toFloat()
              val displayFraction =
                if (isUserScrubbing) scrubFraction
                else if (durationMs > 0L) (currentPosMs.toFloat() / safeDuration).coerceIn(0f, 1f)
                else 0f

              Slider(
                value = displayFraction,
                onValueChange = { fraction ->
                  if (durationMs > 0L) {
                    touchControls()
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
                    thumbColor = Color.White,
                    activeTrackColor = tokens.accentPrimary,
                    inactiveTrackColor = Color.White.copy(alpha = 0.24f),
                    disabledThumbColor = Color.White.copy(alpha = 0.4f),
                    disabledActiveTrackColor = Color.White.copy(alpha = 0.2f),
                    disabledInactiveTrackColor = Color.White.copy(alpha = 0.14f),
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
                  color = Color.White.copy(alpha = 0.85f),
                )
                Text(
                  text = Formatters.formatDuration((durationMs / 1000L).toInt()),
                  fontFamily = JetBrainsMonoFamily,
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.85f),
                )
              }
            }

            // Primary Transport Cluster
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
                  contentDescription = "Previous",
                  tint = if (onPrevious != null) Color.White else Color.White.copy(alpha = 0.35f),
                  modifier = Modifier.size(30.dp),
                )
              }
              IconButton(
                onClick = { seekToMs(currentPosMs - 10_000L) },
                modifier = Modifier.testTag("player_rewind_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Replay10,
                  contentDescription = "Rewind 10 seconds",
                  tint = Color.White,
                  modifier = Modifier.size(30.dp),
                )
              }

              Box(
                modifier =
                  Modifier.size(62.dp)
                    .scale(playBtnScale)
                    .clip(CircleShape)
                    .background(tokens.brandGradientBrush)
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    .clickable(onClick = togglePlayPause)
                    .testTag("player_play_pause_button"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                  contentDescription = if (isPlaying) "Pause" else "Play",
                  tint = Color.White,
                  modifier = Modifier.size(34.dp),
                )
              }

              IconButton(
                onClick = { seekToMs(currentPosMs + 10_000L) },
                modifier = Modifier.testTag("player_forward_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Forward10,
                  contentDescription = "Forward 10 seconds",
                  tint = Color.White,
                  modifier = Modifier.size(30.dp),
                )
              }
              IconButton(
                onClick = { onNext?.invoke() },
                enabled = onNext != null,
                modifier = Modifier.testTag("player_next_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.SkipNext,
                  contentDescription = "Next",
                  tint = if (onNext != null) Color.White else Color.White.copy(alpha = 0.35f),
                  modifier = Modifier.size(30.dp),
                )
              }
            }

            // Full Scrollable Live Action Toolbar
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              PlayerToolbarPill(
                text = formatSpeedLabel(playbackSpeed),
                backgroundColor = tokens.accentPrimary.copy(alpha = 0.24f),
                contentColor = Color.White,
                borderColor = tokens.accentPrimary.copy(alpha = 0.65f),
                onClick = {
                  touchControls()
                  speedIndex = (speedIndex + 1) % PLAYBACK_SPEEDS.size
                },
                modifier = Modifier.testTag("player_speed_button"),
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = "Speed",
                    tint = tokens.accentPrimary,
                    modifier = Modifier.size(16.dp),
                  )
                },
              )

              PlayerOverlayIconPill(
                onClick = {
                  touchControls()
                  isMuted = !isMuted
                },
                containerColor = if (isMuted) ErrorCrimson.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.12f),
                borderColor = if (isMuted) ErrorCrimson.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.2f),
                modifier = Modifier.testTag("player_mute_button"),
              ) {
                Icon(
                  imageVector =
                    if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                    else Icons.AutoMirrored.Rounded.VolumeUp,
                  contentDescription = if (isMuted) "Unmute" else "Mute",
                  tint = if (isMuted) Color(0xFFFFB4B4) else Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }

              PlayerOverlayIconPill(
                onClick = {
                  touchControls()
                  repeatOne = !repeatOne
                },
                containerColor =
                  if (repeatOne) tokens.accentPrimary.copy(alpha = 0.26f)
                  else Color.White.copy(alpha = 0.12f),
                borderColor =
                  if (repeatOne) tokens.accentPrimary.copy(alpha = 0.7f)
                  else Color.White.copy(alpha = 0.2f),
                modifier = Modifier.testTag("player_repeat_button"),
              ) {
                Icon(
                  imageVector = if (repeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                  contentDescription = "Repeat",
                  tint = if (repeatOne) tokens.accentPrimary else Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }

              PlayerOverlayIconPill(
                onClick = {
                  touchControls()
                  playbackError = null
                  useNativeEngine = !useNativeEngine
                  if (!useNativeEngine) retryCounter++
                },
                modifier = Modifier.testTag("player_switch_engine_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Refresh,
                  contentDescription = "Switch engine",
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }

              PlayerOverlayIconPill(
                onClick = {
                  touchControls()
                  onShare()
                },
                modifier = Modifier.testTag("player_share_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Share,
                  contentDescription = "Share",
                  tint = tokens.accentPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }

              PlayerToolbarPill(
                text = "External",
                backgroundColor = Color.White.copy(alpha = 0.12f),
                contentColor = Color.White,
                onClick = onOpenExternal,
                leadingIcon = {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                },
              )

              PlayerToolbarPill(
                text = "Cancel",
                backgroundColor = ErrorCrimson,
                contentColor = Color.White,
                borderColor = Color.White.copy(alpha = 0.3f),
                onClick = cancelAndClose,
                modifier = Modifier.testTag("player_cancel_button"),
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Cancel,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                },
              )
            }
          }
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
