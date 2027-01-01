package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Pulsing status dot shown in the live player top toolbar. */
@Composable
internal fun LivePulseDot(
  isActive: Boolean,
  color: Color,
  modifier: Modifier = Modifier,
) {
  val inf = rememberInfiniteTransition(label = "live_dot_pulse")
  val pulse by
    inf.animateFloat(
      initialValue = 0.5f,
      targetValue = 1.0f,
      animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "live_dot_alpha",
    )
  val scale by
    inf.animateFloat(
      initialValue = 0.85f,
      targetValue = 1.25f,
      animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "live_dot_scale",
    )
  Box(
    modifier = modifier.size(10.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (isActive) {
      Box(
        modifier =
          Modifier.size(10.dp)
            .graphicsLayer {
              scaleX = scale
              scaleY = scale
              alpha = (1.15f - pulse).coerceIn(0.15f, 0.55f)
            }
            .clip(CircleShape)
            .background(color),
      )
    }
    Box(
      modifier =
        Modifier.size(6.dp)
          .graphicsLayer { alpha = if (isActive) pulse else 0.45f }
          .clip(CircleShape)
          .background(color),
    )
  }
}

/**
 * Live animated equalizer bars used both as a mini waveform strip in the bottom toolbar
 * and as a larger hero visualizer inside audio playback mode.
 */
@Composable
internal fun LiveAnimatedEqualizer(
  isPlaying: Boolean,
  primaryColor: Color,
  secondaryColor: Color,
  barCount: Int = 22,
  modifier: Modifier = Modifier,
) {
  val inf = rememberInfiniteTransition(label = "live_eq")
  val phase by
    inf.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
      label = "live_eq_phase",
    )

  Canvas(modifier = modifier) {
    val totalW = size.width
    val totalH = size.height
    if (totalW <= 0f || totalH <= 0f || barCount <= 0) return@Canvas

    val gap = (totalW / (barCount * 2.4f)).coerceAtLeast(2f)
    val barW = ((totalW - gap * (barCount - 1)) / barCount).coerceAtLeast(2.5f)
    val radius = CornerRadius(barW / 2f, barW / 2f)
    val brush = Brush.verticalGradient(listOf(primaryColor, secondaryColor))

    for (i in 0 until barCount) {
      val norm = i.toFloat() / (barCount - 1).coerceAtLeast(1)
      val waveA = abs(sin(phase * 1.4f + i * 0.55f))
      val waveB = abs(sin(phase * 0.85f - i * 0.37f))
      val envelope = 0.45f + 0.55f * sin(norm * PI.toFloat()).coerceAtLeast(0.1f)
      val fraction =
        if (isPlaying) {
          (0.18f + 0.82f * ((waveA * 0.6f + waveB * 0.4f) * envelope)).coerceIn(0.14f, 1f)
        } else {
          (0.16f + 0.16f * sin(norm * PI.toFloat())).coerceIn(0.14f, 0.36f)
        }
      val barH = (totalH * fraction).coerceAtLeast(barW)
      val left = i * (barW + gap)
      val top = (totalH - barH) / 2f
      drawRoundRect(
        brush = brush,
        topLeft = Offset(left, top),
        size = Size(barW, barH),
        cornerRadius = radius,
        alpha = if (isPlaying) 0.92f else 0.42f,
      )
    }
  }
}

/**
 * Interactive HD Image viewer with pinch-to-zoom, bounded pan, double-tap zoom toggle,
 * and single-tap toolbar visibility toggle.
 */
@Composable
internal fun ZoomableHdImageViewer(
  imageUrl: String,
  title: String,
  accentColor: Color,
  onSingleTap: () -> Unit,
  onZoomChanged: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  var scale by remember(imageUrl) { mutableFloatStateOf(1f) }
  var offsetX by remember(imageUrl) { mutableFloatStateOf(0f) }
  var offsetY by remember(imageUrl) { mutableFloatStateOf(0f) }
  var isLoadError by remember(imageUrl) { mutableStateOf(false) }

  val resetZoom = {
    scale = 1f
    offsetX = 0f
    offsetY = 0f
    onZoomChanged(1f)
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .pointerInput(imageUrl) {
          detectTapGestures(
            onTap = { onSingleTap() },
            onDoubleTap = {
              if (scale > 1.25f) {
                resetZoom()
              } else {
                scale = 2.5f
                onZoomChanged(2.5f)
              }
            },
          )
        }
        .pointerInput(imageUrl) {
          detectTransformGestures { _, pan, zoom, _ ->
            val newScale = (scale * zoom).coerceIn(1f, 5f)
            scale = newScale
            onZoomChanged(newScale)
            if (newScale > 1.02f) {
              val maxX = (size.width * (newScale - 1f)) / 2f
              val maxY = (size.height * (newScale - 1f)) / 2f
              offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
              offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
            } else {
              offsetX = 0f
              offsetY = 0f
            }
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    AsyncImage(
      model = imageUrl,
      contentDescription = title,
      contentScale = ContentScale.Fit,
      onError = { isLoadError = true },
      onSuccess = { isLoadError = false },
      modifier =
        Modifier.fillMaxSize().graphicsLayer {
          scaleX = scale
          scaleY = scale
          translationX = offsetX
          translationY = offsetY
        },
    )

    if (isLoadError) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(24.dp),
      ) {
        Text(
          text = "Unable to load image",
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    if (scale > 1.08f) {
      Row(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(top = 86.dp, end = 16.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
            .clickable(onClick = resetZoom)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("image_reset_zoom_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = "Reset zoom",
          tint = accentColor,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "${"%.1f".format(scale)}× · Reset",
          fontFamily = JetBrainsMonoFamily,
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

/**
 * Ultra-slim gallery-style seek bar with tap & drag scrubbing, thin rounded rail,
 * and a crisp glowing thumb that never inflates toolbar height.
 */
@Composable
internal fun SlimLiveSeekBar(
  fraction: Float,
  enabled: Boolean,
  activeColor: Color,
  inactiveColor: Color = Color.White.copy(alpha = 0.28f),
  thumbColor: Color = Color.White,
  onSeekFractionChange: (Float) -> Unit,
  onSeekFinished: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val clamped = fraction.coerceIn(0f, 1f)
  var isDragging by remember { mutableStateOf(false) }

  Box(
    modifier =
      modifier
        .height(32.dp)
        .pointerInput(enabled) {
          if (!enabled) return@pointerInput
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull() ?: continue
              if (change.pressed) {
                isDragging = true
                val w = size.width.toFloat().coerceAtLeast(1f)
                val target = (change.position.x / w).coerceIn(0f, 1f)
                onSeekFractionChange(target)
                change.consume()
              } else if (isDragging) {
                isDragging = false
                val w = size.width.toFloat().coerceAtLeast(1f)
                val target = (change.position.x / w).coerceIn(0f, 1f)
                onSeekFinished(target)
              }
            }
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
      val trackHeight = if (isDragging) 5.dp.toPx() else 3.5.dp.toPx()
      val centerY = size.height / 2f
      val width = size.width
      val radius = CornerRadius(trackHeight / 2f, trackHeight / 2f)

      // Inactive rail
      drawRoundRect(
        color = inactiveColor,
        topLeft = Offset(0f, centerY - trackHeight / 2f),
        size = Size(width, trackHeight),
        cornerRadius = radius,
      )

      // Active rail
      val activeW = (width * clamped).coerceIn(0f, width)
      if (activeW > 0f) {
        drawRoundRect(
          color = activeColor,
          topLeft = Offset(0f, centerY - trackHeight / 2f),
          size = Size(activeW, trackHeight),
          cornerRadius = radius,
        )
      }

      // Crisp circular thumb
      val thumbR = if (isDragging) 7.dp.toPx() else 5.dp.toPx()
      val thumbX = activeW.coerceIn(thumbR, (width - thumbR).coerceAtLeast(thumbR))
      if (isDragging) {
        drawCircle(
          color = activeColor.copy(alpha = 0.35f),
          radius = thumbR * 1.7f,
          center = Offset(thumbX, centerY),
        )
      }
      drawCircle(
        color = if (enabled) thumbColor else thumbColor.copy(alpha = 0.5f),
        radius = thumbR,
        center = Offset(thumbX, centerY),
      )
    }
  }
}

/** Compact frosted pill button for dark floating full-screen player toolbars. */
@Composable
internal fun PlayerToolbarPill(
  text: String,
  backgroundColor: Color,
  contentColor: Color,
  borderColor: Color = Color.White.copy(alpha = 0.25f),
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  Row(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(backgroundColor)
        .border(1.dp, borderColor, RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    if (leadingIcon != null) {
      leadingIcon()
      Spacer(modifier = Modifier.width(5.dp))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color = contentColor,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
    )
  }
}

/** Floating circular icon button with a guaranteed 48dp touch target on dark player bars. */
@Composable
internal fun PlayerOverlayIconPill(
  onClick: () -> Unit,
  enabled: Boolean = true,
  tint: Color = Color.White,
  containerColor: Color = Color.White.copy(alpha = 0.12f),
  borderColor: Color = Color.White.copy(alpha = 0.2f),
  sizeDp: Int = 44,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(sizeDp.dp)
        .clip(CircleShape)
        .background(if (enabled) containerColor else Color.White.copy(alpha = 0.05f))
        .border(
          1.dp,
          if (enabled) borderColor else Color.White.copy(alpha = 0.08f),
          CircleShape,
        )
        .clickable(enabled = enabled, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}
