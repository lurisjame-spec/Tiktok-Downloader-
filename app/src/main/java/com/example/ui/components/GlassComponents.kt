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
import androidx.compose.ui.graphics.drawscope.rotate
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
  val transition = rememberInfiniteTransition(label = "prism_backdrop")
  val drift by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 16000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "orb_drift",
    )

  Canvas(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
    val w = size.width
    val h = size.height

    val cyanCenter =
      Offset(
        x = w * (0.18f + 0.08f * cos(drift)),
        y = h * (0.16f + 0.05f * sin(drift)),
      )
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(PrismCyan.copy(alpha = 0.22f), Color.Transparent),
          center = cyanCenter,
          radius = w * 0.72f,
        ),
      center = cyanCenter,
      radius = w * 0.72f,
    )

    val coralCenter =
      Offset(
        x = w * (0.85f + 0.07f * sin(drift * 0.8f)),
        y = h * (0.28f + 0.06f * cos(drift * 0.8f)),
      )
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(PrismCoral.copy(alpha = 0.19f), Color.Transparent),
          center = coralCenter,
          radius = w * 0.68f,
        ),
      center = coralCenter,
      radius = w * 0.68f,
    )

    val violetCenter =
      Offset(
        x = w * (0.48f + 0.10f * cos(drift * 0.6f + 1.4f)),
        y = h * (0.78f + 0.06f * sin(drift * 0.6f + 1.4f)),
      )
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(PrismViolet.copy(alpha = 0.20f), Color.Transparent),
          center = violetCenter,
          radius = w * 0.78f,
        ),
      center = violetCenter,
      radius = w * 0.78f,
    )
  }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 24.dp,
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
  val borderBrush = Brush.linearGradient(colors = borderColors)

  val interactionModifier =
    if (onClick != null) {
      Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(color = PrismCyan.copy(alpha = 0.35f)),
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
        .border(width = 1.dp, brush = borderBrush, shape = shape)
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
      label = "btn_scale",
    )

  val shape = RoundedCornerShape(18.dp)
  val brush =
    if (enabled) {
      Brush.horizontalGradient(listOf(PrismCyan, PrismViolet, PrismCoral))
    } else {
      Brush.horizontalGradient(listOf(Color(0x33FFFFFF), Color(0x22FFFFFF)))
    }

  Box(
    modifier =
      modifier
        .scale(scale)
        .heightIn(min = 52.dp)
        .clip(shape)
        .background(brush)
        .border(
          width = 1.dp,
          color = if (enabled) Color.White.copy(alpha = 0.45f) else GlassBorderSubtle,
          shape = shape,
        )
        .clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = ripple(color = Color.White),
          onClick = onClick,
        )
        .padding(horizontal = 20.dp, vertical = 14.dp),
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
        fontWeight = FontWeight.Bold,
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
  accentColor: Color = PrismCyan,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val shape = RoundedCornerShape(16.dp)
  val bg =
    if (selected) {
      accentColor.copy(alpha = 0.18f)
    } else {
      Color.White.copy(alpha = 0.08f)
    }
  val border =
    if (selected) {
      accentColor.copy(alpha = 0.7f)
    } else {
      GlassBorderSubtle
    }

  Row(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(shape)
        .background(bg)
        .border(1.dp, border, shape)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(color = accentColor.copy(alpha = 0.35f)),
          onClick = onClick,
        )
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
      color = if (selected) accentColor else TextPrimary,
    )
  }
}

@Composable
fun GlassBadge(
  text: String,
  accentColor: Color = PrismCyan,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = accentColor.copy(alpha = 0.16f),
    border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = accentColor,
      fontWeight = FontWeight.SemiBold,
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
      label = "download_arc",
    )

  val infinite = rememberInfiniteTransition(label = "ring_spin")
  val orbitAngle by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2400, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "orbit_angle",
    )

  val pulseScale by
    infinite.animateFloat(
      initialValue = 0.96f,
      targetValue = 1.08f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pulse_scale",
    )

  val errorShake = remember { Animatable(0f) }
  LaunchedEffect(state) {
    if (state == RingVisualState.ERROR) {
      val offsets = listOf(-14f, 14f, -10f, 10f, -6f, 6f, 0f)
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
      modifier = Modifier.size(204.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokePx = 14.dp.toPx()
        val inset = strokePx / 2f + 10.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val topLeft = Offset(inset, inset)

        if (state == RingVisualState.SUCCESS) {
          drawCircle(
            color = SuccessEmerald.copy(alpha = 0.14f),
            radius = (size.minDimension / 2f) * pulseScale,
            center = center,
          )
        } else if (state == RingVisualState.DOWNLOADING || state == RingVisualState.SAVING) {
          drawCircle(
            brush =
              Brush.radialGradient(
                listOf(PrismCyan.copy(alpha = 0.12f), Color.Transparent),
                center = center,
                radius = size.minDimension * 0.52f,
              ),
            radius = size.minDimension * 0.52f,
            center = center,
          )
        }

        // Background glass track
        drawArc(
          color = Color.White.copy(alpha = 0.10f),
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
            // Subtle rotating prism halo arc
            rotate(degrees = orbitAngle) {
              drawArc(
                brush =
                  Brush.sweepGradient(
                    listOf(
                      Color.Transparent,
                      PrismCyan.copy(alpha = 0.45f),
                      PrismCoral.copy(alpha = 0.45f),
                      Color.Transparent,
                    ),
                  ),
                startAngle = 0f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx * 0.45f, cap = StrokeCap.Round),
              )
            }

            val sweep =
              if (state == RingVisualState.SAVING) 360f
              else (animatedProgress * 360f).coerceAtLeast(8f)

            drawArc(
              brush =
                Brush.sweepGradient(
                  listOf(PrismCyan, PrismViolet, PrismCoral, PrismCyan),
                ),
              startAngle = -90f,
              sweepAngle = sweep,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Glowing tip indicator
            val tipAngleRad = ((-90f + sweep) * PI / 180.0).toFloat()
            val radius = arcSize.width / 2f
            val tipOffset =
              Offset(
                x = center.x + radius * cos(tipAngleRad),
                y = center.y + radius * sin(tipAngleRad),
              )
            drawCircle(
              color = Color.White,
              radius = strokePx * 0.34f,
              center = tipOffset,
            )
          }

          RingVisualState.SUCCESS -> {
            drawArc(
              brush = Brush.sweepGradient(listOf(SuccessEmerald, PrismCyan, SuccessEmerald)),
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
          (fadeIn(tween(220)) + scaleIn(initialScale = 0.85f, animationSpec = spring()))
            .togetherWith(fadeOut(tween(150)))
        },
        label = "ring_center",
      ) { currentState ->
        when (currentState) {
          RingVisualState.DOWNLOADING,
          RingVisualState.SAVING -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = if (currentState == RingVisualState.SAVING) "100%" else "$percentage%",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                color = TextPrimary,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = speedLabel,
                style = MaterialTheme.typography.labelMedium,
                color = PrismCyan,
              )
            }
          }

          RingVisualState.SUCCESS -> {
            Box(
              modifier =
                Modifier.size(72.dp)
                  .clip(CircleShape)
                  .background(SuccessEmerald.copy(alpha = 0.2f))
                  .border(1.5.dp, SuccessEmerald, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Download complete",
                tint = SuccessEmerald,
                modifier = Modifier.size(38.dp),
              )
            }
          }

          RingVisualState.ERROR -> {
            Box(
              modifier =
                Modifier.size(72.dp)
                  .clip(CircleShape)
                  .background(ErrorCrimson.copy(alpha = 0.2f))
                  .border(1.5.dp, ErrorCrimson, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Download failed",
                tint = ErrorCrimson,
                modifier = Modifier.size(38.dp),
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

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
