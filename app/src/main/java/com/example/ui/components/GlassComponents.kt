package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GlassBorderHighlight
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassFillBottom
import com.example.ui.theme.GlassFillElevated
import com.example.ui.theme.GlassFillTop
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PrismCoral
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismViolet
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PrismAtmosphericBackdrop(modifier: Modifier = Modifier) {
  val transition = rememberInfiniteTransition(label = "ios_glass_backdrop")
  val drift by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 22000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "mist_drift",
    )

  Canvas(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF0A0F1E), ObsidianBg, Color(0xFF070A12))
          )
        )
  ) {
    val w = size.width
    val h = size.height

    val topMist = Offset(w * (0.24f + 0.06f * cos(drift)), h * (0.14f + 0.04f * sin(drift)))
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(PrismCoral.copy(alpha = 0.16f), Color.Transparent),
          center = topMist,
          radius = w * 0.85f,
        ),
      center = topMist,
      radius = w * 0.85f,
    )

    val iceMist =
      Offset(w * (0.78f + 0.05f * sin(drift * 0.7f)), h * (0.34f + 0.04f * cos(drift * 0.7f)))
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(PrismCyan.copy(alpha = 0.12f), Color.Transparent),
          center = iceMist,
          radius = w * 0.72f,
        ),
      center = iceMist,
      radius = w * 0.72f,
    )

    val bottomMist =
      Offset(w * (0.45f + 0.06f * cos(drift * 0.5f)), h * (0.82f + 0.04f * sin(drift * 0.5f)))
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(PrismViolet.copy(alpha = 0.11f), Color.Transparent),
          center = bottomMist,
          radius = w * 0.82f,
        ),
      center = bottomMist,
      radius = w * 0.82f,
    )
  }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 26.dp,
  elevated: Boolean = false,
  borderColors: List<Color> = listOf(GlassBorderHighlight, GlassBorderSubtle),
  contentPadding: PaddingValues = PaddingValues(18.dp),
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  val fillBrush =
    if (elevated) {
      Brush.verticalGradient(listOf(GlassFillElevated, GlassFillTop))
    } else {
      Brush.verticalGradient(listOf(GlassFillTop, GlassFillBottom))
    }
  val borderBrush = Brush.verticalGradient(colors = borderColors)

  val interactionModifier =
    if (onClick != null) {
      Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(color = Color.White.copy(alpha = 0.25f)),
        onClick = onClick,
      )
    } else {
      Modifier
    }

  Box(
    modifier =
      modifier
        .clip(shape)
        .background(fillBrush)
        .border(width = 0.85.dp, brush = borderBrush, shape = shape)
        .then(interactionModifier)
        .padding(contentPadding),
    content = content,
  )
}

@Composable
fun PrismPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed && enabled) 0.97f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "ios_btn_scale",
    )

  val shape = RoundedCornerShape(999.dp)
  val bgColor = if (enabled) Color.White else Color.White.copy(alpha = 0.14f)

  Box(
    modifier =
      modifier
        .scale(scale)
        .heightIn(min = 50.dp)
        .clip(shape)
        .background(bgColor)
        .clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = ripple(color = ObsidianBg.copy(alpha = 0.2f)),
          onClick = onClick,
        )
        .padding(horizontal = 20.dp, vertical = 13.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (leadingIcon != null) {
        leadingIcon()
        Spacer(modifier = Modifier.width(8.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (enabled) ObsidianBg else TextMuted,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun GlassActionChip(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  selected: Boolean = false,
  accentColor: Color = Color.White,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val shape = RoundedCornerShape(999.dp)
  val bg =
    if (selected) {
      Color.White.copy(alpha = 0.22f)
    } else {
      Color.White.copy(alpha = 0.08f)
    }
  val border =
    if (selected) {
      Color.White.copy(alpha = 0.45f)
    } else {
      GlassBorderSubtle
    }

  Row(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(shape)
        .background(bg)
        .border(0.85.dp, border, shape)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(color = Color.White.copy(alpha = 0.25f)),
          onClick = onClick,
        )
        .padding(horizontal = 16.dp, vertical = 10.dp),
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
      color = if (selected) TextPrimary else TextSecondary,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
    )
  }
}

@Composable
fun GlassBadge(
  text: String,
  accentColor: Color = TextPrimary,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = Color.White.copy(alpha = 0.10f),
    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = accentColor,
      fontWeight = FontWeight.Medium,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

enum class RingVisualState {
  DOWNLOADING,
  SAVING,
  SUCCESS,
  ERROR,
}

@Composable
fun AnimatedDownloadRing(
  progress: Float,
  percentage: Int,
  speedLabel: String,
  sizeLabel: String,
  state: RingVisualState,
  statusMessage: String,
  modifier: Modifier = Modifier,
) {
  val animatedProgress by
    animateFloatAsState(
      targetValue = progress.coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
      label = "ios_download_arc",
    )

  val errorShake = remember { Animatable(0f) }
  LaunchedEffect(state) {
    if (state == RingVisualState.ERROR) {
      val offsets = listOf(-12f, 12f, -8f, 8f, -4f, 4f, 0f)
      for (target in offsets) {
        errorShake.animateTo(target, tween(45))
      }
    } else {
      errorShake.snapTo(0f)
    }
  }

  Column(
    modifier = modifier.fillMaxWidth().graphicsLayer { translationX = errorShake.value },
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier.size(180.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokePx = 10.dp.toPx()
        val inset = strokePx / 2f + 8.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val topLeft = Offset(inset, inset)

        drawArc(
          color = Color.White.copy(alpha = 0.12f),
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )

        when (state) {
          RingVisualState.DOWNLOADING,
          RingVisualState.SAVING -> {
            val sweep =
              if (state == RingVisualState.SAVING) 360f
              else (animatedProgress * 360f).coerceAtLeast(10f)

            drawArc(
              brush = Brush.sweepGradient(listOf(Color.White, PrismCyan, Color.White)),
              startAngle = -90f,
              sweepAngle = sweep,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            val tipAngleRad = ((-90f + sweep) * PI / 180.0).toFloat()
            val radius = arcSize.width / 2f
            val tipOffset =
              Offset(
                x = center.x + radius * cos(tipAngleRad),
                y = center.y + radius * sin(tipAngleRad),
              )
            drawCircle(color = Color.White, radius = strokePx * 0.45f, center = tipOffset)
          }

          RingVisualState.SUCCESS -> {
            drawArc(
              color = SuccessEmerald,
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
          }

          RingVisualState.ERROR -> {
            drawArc(
              color = ErrorCrimson,
              startAngle = -90f,
              sweepAngle = (animatedProgress * 360f).coerceAtLeast(60f),
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
          }
        }
      }

      AnimatedContent(
        targetState = state,
        transitionSpec = {
          (fadeIn(tween(200)) + scaleIn(initialScale = 0.88f, animationSpec = spring()))
            .togetherWith(fadeOut(tween(150)))
        },
        label = "ios_ring_center",
      ) { currentState ->
        when (currentState) {
          RingVisualState.DOWNLOADING,
          RingVisualState.SAVING -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = if (currentState == RingVisualState.SAVING) "100%" else "$percentage%",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
                color = TextPrimary,
              )
              if (speedLabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = speedLabel,
                  style = MaterialTheme.typography.labelMedium,
                  color = PrismCyan,
                )
              }
            }
          }

          RingVisualState.SUCCESS -> {
            Box(
              modifier =
                Modifier.size(64.dp)
                  .clip(CircleShape)
                  .background(SuccessEmerald.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Complete",
                tint = SuccessEmerald,
                modifier = Modifier.size(34.dp),
              )
            }
          }

          RingVisualState.ERROR -> {
            Box(
              modifier =
                Modifier.size(64.dp)
                  .clip(CircleShape)
                  .background(ErrorCrimson.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Failed",
                tint = ErrorCrimson,
                modifier = Modifier.size(34.dp),
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Text(
      text = statusMessage,
      style = MaterialTheme.typography.titleMedium,
      color =
        when (state) {
          RingVisualState.SUCCESS -> SuccessEmerald
          RingVisualState.ERROR -> ErrorCrimson
          else -> TextPrimary
        },
      textAlign = TextAlign.Center,
    )

    if (sizeLabel.isNotBlank()) {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = sizeLabel,
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
        textAlign = TextAlign.Center,
      )
    }
  }
}
