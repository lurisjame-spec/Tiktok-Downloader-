package com.example.ui.components

import android.net.Uri
import android.view.TextureView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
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
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.YodaTheme
import com.example.util.Formatters
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
private fun buildConfiguredExoPlayer(
  context: android.content.Context,
  userAgent: String?,
  httpHeaders: Map<String, String>,
): ExoPlayer {
  val effectiveUa =
    userAgent?.takeIf { it.isNotBlank() }
      ?: "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
  val cleanedHeaders =
    httpHeaders.filterKeys { !it.equals("User-Agent", ignoreCase = true) }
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
  return ExoPlayer.Builder(context)
    .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
    .build()
}

private fun stopAndReleaseSafe(player: ExoPlayer?) {
  if (player == null) return
  runCatching {
    player.playWhenReady = false
    player.stop()
    player.clearMediaItems()
  }
}

/**
 * Safe inline Media3 player using a TextureView-backed PlayerView with explicit Cancel button
 * so users can stop streaming immediately.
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
  var errorText by remember { mutableStateOf<String?>(null) }
  var retryTrigger by remember { mutableLongStateOf(0L) }

  val exoPlayer =
    remember(context, userAgent, httpHeaders) {
      runCatching {
        buildConfiguredExoPlayer(context, userAgent, httpHeaders).apply {
          repeatMode = Player.REPEAT_MODE_ONE
        }
      }.getOrNull()
    }

  val cancelPreview: () -> Unit = {
    stopAndReleaseSafe(exoPlayer)
    onCancel?.invoke()
  }

  LaunchedEffect(mediaUrl, exoPlayer, retryTrigger) {
    val player = exoPlayer ?: return@LaunchedEffect
    isBuffering = true
    errorText = null
    runCatching {
      val mediaItem = MediaItem.fromUri(Uri.parse(mediaUrl))
      player.setMediaItem(mediaItem)
      player.prepare()
      player.playWhenReady = autoPlay
    }.onFailure { err ->
      isBuffering = false
      errorText = err.message ?: "Unable to open media stream."
    }
  }

  DisposableEffect(exoPlayer) {
    val player = exoPlayer ?: return@DisposableEffect onDispose {}
    val listener =
      object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          isBuffering = playbackState == Player.STATE_BUFFERING
        }

        override fun onPlayerError(error: PlaybackException) {
          isBuffering = false
          val cause = error.cause
          errorText =
            when (cause) {
              is HttpDataSource.InvalidResponseCodeException ->
                if (cause.responseCode == 403 || cause.responseCode == 410) {
                  "Stream link expired or blocked (HTTP ${cause.responseCode}). Try downloading or re-analyzing."
                } else {
                  "Stream server error (HTTP ${cause.responseCode})."
                }
              else -> "Playback unavailable (${error.errorCodeName}). Tap Retry to reconnect."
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

  Box(modifier = modifier.background(ObsidianBg), contentAlignment = Alignment.Center) {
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
            GlassActionChip(
              text = "Retry",
              onClick = { retryTrigger++ },
              accentColor = tokens.accentPrimary,
            )
          }
          if (onCancel != null) {
            GlassActionChip(
              text = "Cancel",
              onClick = cancelPreview,
              accentColor = ErrorCrimson,
            )
          }
        }
      }
    } else {
      AndroidView(
        factory = { ctx ->
          val container = FrameLayout(ctx).apply {
            layoutParams =
              ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
              )
          }
          val playerView =
            PlayerView(ctx).apply {
              player = exoPlayer
              useController = true
              resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
              setShowNextButton(false)
              setShowPreviousButton(false)
              setShutterBackgroundColor(android.graphics.Color.BLACK)
              layoutParams =
                FrameLayout.LayoutParams(
                  ViewGroup.LayoutParams.MATCH_PARENT,
                  ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
          runCatching {
            val tv = TextureView(ctx)
            tv.layoutParams =
              FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
              )
            exoPlayer.setVideoTextureView(tv)
            playerView.videoSurfaceView?.let { surface ->
              if (surface !== tv) {
                playerView
                  .findViewById<FrameLayout>(androidx.media3.ui.R.id.exo_content_frame)
                  ?.apply {
                    removeAllViews()
                    addView(tv)
                  }
              }
            }
          }
          container.addView(playerView)
          container
        },
        update = { container ->
          val pv = container.getChildAt(0) as? PlayerView
          pv?.player = exoPlayer
        },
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
            GlassActionChip(
              text = "Cancel",
              onClick = cancelPreview,
              accentColor = ErrorCrimson,
            )
          }
        }
      }
    }

    // Persistent top-right Cancel pill for inline preview
    if (onCancel != null && errorText == null) {
      Row(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(6.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.68f))
            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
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

/**
 * Full-featured Built-In Media Player Dialog for opening downloaded TikTok videos/audio or
 * device storage media picked via SAF, with an explicit Cancel / Stop & Close action.
 */
@OptIn(UnstableApi::class)
@Composable
fun BuiltInMediaPlayerDialog(
  mediaUri: String,
  title: String,
  isAudio: Boolean,
  coverUrl: String?,
  formatLabel: String,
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
  var isBuffering by remember { mutableStateOf(true) }
  var isPlaying by remember { mutableStateOf(false) }
  var repeatOne by remember { mutableStateOf(false) }
  var currentPosMs by remember { mutableLongStateOf(0L) }
  var durationMs by remember { mutableLongStateOf(0L) }
  var playbackError by remember { mutableStateOf<String?>(null) }

  val exoPlayer =
    remember(context, userAgent, httpHeaders) {
      runCatching {
        buildConfiguredExoPlayer(context, userAgent, httpHeaders)
      }.getOrNull()
    }

  val cancelAndClose: () -> Unit = {
    stopAndReleaseSafe(exoPlayer)
    onClose()
  }

  LaunchedEffect(mediaUri, exoPlayer) {
    val player = exoPlayer ?: return@LaunchedEffect
    isBuffering = true
    playbackError = null
    runCatching {
      player.setMediaItem(MediaItem.fromUri(Uri.parse(mediaUri)))
      player.prepare()
      player.playWhenReady = true
    }.onFailure { err ->
      isBuffering = false
      playbackError = err.message ?: "Unable to open this file."
    }
  }

  LaunchedEffect(repeatOne, exoPlayer) {
    exoPlayer?.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
  }

  LaunchedEffect(exoPlayer) {
    val player = exoPlayer ?: return@LaunchedEffect
    while (true) {
      runCatching {
        currentPosMs = player.currentPosition.coerceAtLeast(0L)
        durationMs = player.duration.takeIf { it > 0L } ?: 0L
        isPlaying = player.isPlaying
      }
      delay(250L)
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

        override fun onPlayerError(error: PlaybackException) {
          isBuffering = false
          playbackError = "This media file could not be played. It may have been moved or deleted."
        }
      }
    player.addListener(listener)

    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_PAUSE) {
        runCatching { player.pause() }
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Header bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              color = tokens.textPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Built-in Player · $formatLabel",
              style = MaterialTheme.typography.labelSmall,
              color = tokens.accentPrimary,
            )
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

        // Viewport (Video or Audio Art)
        val viewportModifier =
          if (isFullscreen) Modifier.fillMaxWidth().weight(1f)
          else Modifier.fillMaxWidth().aspectRatio(16f / 10f)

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
              .border(1.dp, tokens.borderSubtle, RoundedCornerShape(16.dp)),
          contentAlignment = Alignment.Center,
        ) {
          when {
            exoPlayer == null || playbackError != null -> {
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
                  text = playbackError ?: "Built-in media engine is unavailable.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White,
                  textAlign = TextAlign.Center,
                )
                GlassActionChip(
                  text = "Cancel",
                  onClick = cancelAndClose,
                  accentColor = ErrorCrimson,
                )
              }
            }

            isAudio -> {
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
                    Modifier.size(104.dp)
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
                    modifier = Modifier.size(48.dp),
                  )
                }
              }
            }

            else -> {
              AndroidView(
                factory = { ctx ->
                  val container = FrameLayout(ctx).apply {
                    layoutParams =
                      ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                      )
                  }
                  val playerView =
                    PlayerView(ctx).apply {
                      player = exoPlayer
                      useController = false
                      resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                      setShutterBackgroundColor(android.graphics.Color.BLACK)
                      layoutParams =
                        FrameLayout.LayoutParams(
                          ViewGroup.LayoutParams.MATCH_PARENT,
                          ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    }
                  runCatching {
                    val tv = TextureView(ctx)
                    tv.layoutParams =
                      FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                      )
                    exoPlayer.setVideoTextureView(tv)
                    playerView
                      .findViewById<FrameLayout>(androidx.media3.ui.R.id.exo_content_frame)
                      ?.apply {
                        removeAllViews()
                        addView(tv)
                      }
                  }
                  container.addView(playerView)
                  container
                },
                update = { container ->
                  val pv = container.getChildAt(0) as? PlayerView
                  pv?.player = exoPlayer
                },
                modifier = Modifier.fillMaxSize(),
              )
            }
          }

          if (isBuffering && playbackError == null && exoPlayer != null) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator(
                color = tokens.accentPrimary,
                strokeWidth = 3.dp,
                modifier = Modifier.size(36.dp),
              )
              GlassActionChip(
                text = "Cancel Loading",
                onClick = cancelAndClose,
                accentColor = ErrorCrimson,
                modifier = Modifier.testTag("player_buffering_cancel_button"),
              )
            }
          }
        }

        // Seek bar & timestamps
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          val safeDuration = durationMs.coerceAtLeast(1L).toFloat()
          val progress = (currentPosMs.toFloat() / safeDuration).coerceIn(0f, 1f)
          Slider(
            value = if (durationMs > 0L) progress else 0f,
            onValueChange = { fraction ->
              if (durationMs > 0L) {
                val target = (fraction * durationMs).toLong()
                runCatching { exoPlayer?.seekTo(target) }
                currentPosMs = target
              }
            },
            colors =
              SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = tokens.accentPrimary,
                inactiveTrackColor = tokens.trackColor,
              ),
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

        // Playback Transport Controls
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = { repeatOne = !repeatOne }) {
            Icon(
              imageVector = if (repeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
              contentDescription = "Toggle repeat",
              tint = if (repeatOne) tokens.accentPrimary else tokens.textMuted,
            )
          }
          IconButton(
            onClick = {
              val target = (currentPosMs - 10_000L).coerceAtLeast(0L)
              runCatching { exoPlayer?.seekTo(target) }
            }
          ) {
            Icon(
              imageVector = Icons.Rounded.Replay10,
              contentDescription = "Rewind 10 seconds",
              tint = tokens.textPrimary,
              modifier = Modifier.size(28.dp),
            )
          }

          IconButton(
            onClick = {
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
                }
              }
            },
            modifier =
              Modifier.size(58.dp)
                .clip(CircleShape)
                .background(tokens.brandGradientBrush)
                .border(1.2.dp, Color.White.copy(alpha = 0.75f), CircleShape)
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
            onClick = {
              val cap = if (durationMs > 0L) durationMs else currentPosMs + 10_000L
              val target = (currentPosMs + 10_000L).coerceAtMost(cap)
              runCatching { exoPlayer?.seekTo(target) }
            }
          ) {
            Icon(
              imageVector = Icons.Rounded.Forward10,
              contentDescription = "Forward 10 seconds",
              tint = tokens.textPrimary,
              modifier = Modifier.size(28.dp),
            )
          }

          IconButton(onClick = onShare) {
            Icon(
              imageVector = Icons.Rounded.Share,
              contentDescription = "Share media",
              tint = tokens.accentPrimary,
            )
          }
        }

        // Bottom Actions: External App + Cancel (stops & releases playback immediately)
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
          GlassActionChip(
            text = "Cancel",
            onClick = cancelAndClose,
            selected = true,
            accentColor = ErrorCrimson,
            modifier = Modifier.weight(1f).testTag("player_cancel_button"),
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Cancel,
                contentDescription = null,
                tint = if (tokens.isDark) Color.White else ErrorCrimson,
                modifier = Modifier.size(18.dp),
              )
            },
          )
        }
      }
    }
  }
}
