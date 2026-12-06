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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandGradientBrush
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SnapOrange
import com.example.ui.theme.SnapPurple
import com.example.ui.theme.SnapRed
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.YodaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PrismAtmosphericBackdrop(modifier: Modifier = Modifier) {
  val tokens = YodaTheme.glass
  val transition = rememberInfiniteTransition(label = "snaptube_glass_backdrop")
  val drift by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 20000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "aura_drift",
    )

  val orbAlpha = if (tokens.isDark) 0.17f else 0.11f

  Canvas(
    modifier =
      modifier
        .fillMaxSize()
        .background(Brush.verticalGradient(listOf(tokens.bgTop, tokens.bgBottom)))
  ) {
    val w = size.width
    val h = size.height

    val redOrb = Offset(w * (0.18f + 0.06f * cos(drift)), h * (0.12f + 0.04f * sin(drift)))
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(SnapRed.copy(alpha = orbAlpha), Color.Transparent),
          center = redOrb,
          radius = w * 0.85f,
        ),
      center = redOrb,
      radius = w * 0.85f,
    )

    val orangeOrb =
      Offset(w * (0.85f + 0.05f * sin(drift * 0.7f)), h * (0.28f + 0.05f * cos(drift * 0.7f)))
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(SnapOrange.copy(alpha = orbAlpha * 0.85f), Color.Transparent),
          center = orangeOrb,
          radius = w * 0.72f,
        ),
      center = orangeOrb,
      radius = w * 0.72f,
    )

    val purpleOrb =
      Offset(w * (0.45f + 0.07f * cos(drift * 0.5f)), h * (0.82f + 0.05f * sin(drift * 0.5f)))
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(SnapPurple.copy(alpha = orbAlpha * 0.9f), Color.Transparent),
          center = purpleOrb,
          radius = w * 0.9f,
        ),
      center = purpleOrb,
      radius = w * 0.9f,
    )
  }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 24.dp,
  elevated: Boolean = false,
  frostedModal: Boolean = false,
  borderColors: List<Color>? = null,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val tokens = YodaTheme.glass
  val shape = RoundedCornerShape(cornerRadius)
  val fillBrush =
    when {
      frostedModal -> Brush.verticalGradient(listOf(tokens.modalTop, tokens.modalBottom))
      elevated -> Brush.verticalGradient(listOf(tokens.glassElevated, tokens.glassTop))
      else -> Brush.verticalGradient(listOf(tokens.glassTop, tokens.glassBottom))
    }
  val resolvedBorders = borderColors ?: listOf(tokens.borderHighlight, tokens.borderSubtle)
  val borderBrush = Brush.verticalGradient(colors = resolvedBorders)

  val interactionModifier =
    if (onClick != null) {
      Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(color = SnapOrange.copy(alpha = 0.25f)),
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
  pulse: Boolean = false,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val tokens = YodaTheme.glass
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressScale by
    animateFloatAsState(
      targetValue = if (isPressed && enabled) 0.96f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "gradient_btn_scale",
    )

  val pulseScale =
    if (pulse && enabled) {
      val inf = rememberInfiniteTransition(label = "cta_pulse")
      val anim by
        inf.animateFloat(
          initialValue = 1f,
          targetValue = 1.022f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(1200, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Reverse,
            ),
          label = "cta_pulse_scale",
        )
      anim
    } else 1f

  val shape = RoundedCornerShape(999.dp)
  val bgBrush =
    if (enabled) BrandGradientBrush
    else Brush.linearGradient(listOf(tokens.trackColor, tokens.trackColor))

  Box(
    modifier =
      modifier
        .scale(pressScale * pulseScale)
        .heightIn(min = 50.dp)
        .clip(shape)
        .background(bgBrush)
        .clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = ripple(color = Color.White.copy(alpha = 0.28f)),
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
        color = if (enabled) Color.White else tokens.textMuted,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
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
  accentColor: Color = SnapRed,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val tokens = YodaTheme.glass
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.96f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "chip_scale",
    )

  val shape = RoundedCornerShape(999.dp)
  val bgBrush =
    if (selected) {
      Brush.linearGradient(
        listOf(accentColor.copy(alpha = 0.28f), SnapPurple.copy(alpha = 0.20f))
      )
    } else {
      Brush.linearGradient(listOf(tokens.glassTop, tokens.glassBottom))
    }
  val borderColor =
    if (selected) accentColor.copy(alpha = 0.72f) else tokens.borderSubtle

  Row(
    modifier =
      modifier
        .scale(scale)
        .heightIn(min = 48.dp)
        .clip(shape)
        .background(bgBrush)
        .border(0.9.dp, borderColor, shape)
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = accentColor.copy(alpha = 0.25f)),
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
      color = if (selected) tokens.textPrimary else tokens.textSecondary,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun GlassBadge(
  text: String,
  accentColor: Color = SnapOrange,
  modifier: Modifier = Modifier,
) {
  val tokens = YodaTheme.glass
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = accentColor.copy(alpha = if (tokens.isDark) 0.16f else 0.12f),
    border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.45f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = if (tokens.isDark) Color.White else accentColor,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun CircularTaskProgressRing(
  progress: Float,
  percentageText: String,
  accentColor: Color = SnapOrange,
  modifier: Modifier = Modifier,
) {
  val tokens = YodaTheme.glass
  val animatedProgress by
    animateFloatAsState(
      targetValue = progress.coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
      label = "task_ring_anim",
    )

  Box(modifier = modifier.size(52.dp), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val stroke = 4.5.dp.toPx()
      val inset = stroke / 2f
      val arcSize = Size(size.width - stroke, size.height - stroke)
      drawArc(
        color = tokens.trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = stroke, cap = StrokeCap.Round),
      )
      drawArc(
        brush = Brush.sweepGradient(listOf(SnapRed, accentColor, SnapPurple, SnapRed)),
        startAngle = -90f,
        sweepAngle = (animatedProgress * 360f).coerceAtLeast(10f),
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = stroke, cap = StrokeCap.Round),
      )
    }
    Text(
      text = percentageText,
      fontFamily = JetBrainsMonoFamily,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      color = tokens.textPrimary,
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
  val tokens = YodaTheme.glass
  val animatedProgress by
    animateFloatAsState(
      targetValue = progress.coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
      label = "snaptube_download_arc",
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
    Box(modifier = Modifier.size(168.dp), contentAlignment = Alignment.Center) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokePx = 10.dp.toPx()
        val inset = strokePx / 2f + 8.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val topLeft = Offset(inset, inset)

        drawArc(
          color = tokens.trackColor,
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
              brush = Brush.sweepGradient(listOf(SnapRed, SnapOrange, SnapPurple, SnapRed)),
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
        label = "ring_center_state",
      ) { currentState ->
        when (currentState) {
          RingVisualState.DOWNLOADING,
          RingVisualState.SAVING -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = if (currentState == RingVisualState.SAVING) "100%" else "$percentage%",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                color = tokens.textPrimary,
              )
              if (speedLabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = speedLabel,
                  style = MaterialTheme.typography.labelMedium,
                  color = SnapOrange,
                )
              }
            }
          }

          RingVisualState.SUCCESS -> {
            Box(
              modifier =
                Modifier.size(60.dp)
                  .clip(CircleShape)
                  .background(SuccessEmerald.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Complete",
                tint = SuccessEmerald,
                modifier = Modifier.size(32.dp),
              )
            }
          }

          RingVisualState.ERROR -> {
            Box(
              modifier =
                Modifier.size(60.dp)
                  .clip(CircleShape)
                  .background(ErrorCrimson.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Failed",
                tint = ErrorCrimson,
                modifier = Modifier.size(32.dp),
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
          else -> tokens.textPrimary
        },
      textAlign = TextAlign.Center,
    )

    if (sizeLabel.isNotBlank()) {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = sizeLabel,
        style = MaterialTheme.typography.labelMedium,
        color = tokens.textSecondary,
        textAlign = TextAlign.Center,
      )
    }
  }
}
