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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AeroAqua
import com.example.ui.theme.AeroDeepBlue
import com.example.ui.theme.AeroIce
import com.example.ui.theme.AeroSapphire
import com.example.ui.theme.BrandGradientBrush
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.YodaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Classic Aero Glass atmospheric backdrop featuring deep sapphire or glacial sky gradients
 * with gently drifting aurora light ribbons reminiscent of classic Windows Aero glass.
 */
@Composable
fun PrismAtmosphericBackdrop(modifier: Modifier = Modifier) {
  val tokens = YodaTheme.glass
  val transition = rememberInfiniteTransition(label = "aero_glass_backdrop")
  val drift by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 24000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "aero_drift",
    )

  val glowAlpha = if (tokens.isDark) 0.24f else 0.34f
  val ribbonAlpha = if (tokens.isDark) 0.09f else 0.22f

  Canvas(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(tokens.backdropTop, tokens.backdropMid, tokens.backdropBottom)
          )
        )
  ) {
    val w = size.width
    val h = size.height

    // Luminous top-left accent orb
    val topOrb = Offset(w * (0.20f + 0.05f * cos(drift)), h * (0.10f + 0.03f * sin(drift)))
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(tokens.backdropOrbA.copy(alpha = glowAlpha), Color.Transparent),
          center = topOrb,
          radius = w * 0.92f,
        ),
      center = topOrb,
      radius = w * 0.92f,
    )

    // Secondary bottom-right atmospheric glow
    val bottomOrb =
      Offset(w * (0.82f + 0.04f * sin(drift * 0.8f)), h * (0.78f + 0.04f * cos(drift * 0.8f)))
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(tokens.backdropOrbB.copy(alpha = glowAlpha * 0.95f), Color.Transparent),
          center = bottomOrb,
          radius = w * 0.95f,
        ),
      center = bottomOrb,
      radius = w * 0.95f,
    )

    // Sweeping diagonal light ribbon
    val shift = sin(drift * 0.6f) * h * 0.03f
    val ribbon =
      Path().apply {
        moveTo(-w * 0.1f, h * 0.34f + shift)
        cubicTo(
          w * 0.25f,
          h * 0.18f - shift,
          w * 0.65f,
          h * 0.44f + shift,
          w * 1.1f,
          h * 0.24f - shift,
        )
        lineTo(w * 1.1f, h * 0.42f - shift)
        cubicTo(
          w * 0.68f,
          h * 0.60f + shift,
          w * 0.28f,
          h * 0.34f - shift,
          -w * 0.1f,
          h * 0.50f + shift,
        )
        close()
      }
    drawPath(
      path = ribbon,
      brush =
        Brush.horizontalGradient(
          colors =
            listOf(
              Color.Transparent,
              tokens.accentTertiary.copy(alpha = ribbonAlpha),
              Color.White.copy(alpha = ribbonAlpha * 0.85f),
              tokens.accentPrimary.copy(alpha = ribbonAlpha * 0.7f),
              Color.Transparent,
            )
        ),
    )

    // Secondary soft crystal arc near bottom
    val ribbon2 =
      Path().apply {
        moveTo(-w * 0.1f, h * 0.74f - shift)
        cubicTo(
          w * 0.30f,
          h * 0.62f + shift,
          w * 0.70f,
          h * 0.84f - shift,
          w * 1.1f,
          h * 0.68f + shift,
        )
        lineTo(w * 1.1f, h * 0.76f + shift)
        cubicTo(
          w * 0.70f,
          h * 0.90f - shift,
          w * 0.30f,
          h * 0.70f + shift,
          -w * 0.1f,
          h * 0.81f - shift,
        )
        close()
      }
    drawPath(
      path = ribbon2,
      brush =
        Brush.horizontalGradient(
          colors =
            listOf(
              Color.Transparent,
              Color.White.copy(alpha = ribbonAlpha * 0.6f),
              tokens.accentSecondary.copy(alpha = ribbonAlpha * 0.55f),
              Color.Transparent,
            )
        ),
    )
  }
}

/**
 * Classic Aero Glass Card with two-tone specular top gloss sheen and dual-rim bevel border.
 */
@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 18.dp,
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
      elevated ->
        Brush.verticalGradient(
          0.0f to tokens.glassElevated,
          0.45f to tokens.glassTop,
          1.0f to tokens.glassBottom,
        )
      else -> Brush.verticalGradient(listOf(tokens.glassTop, tokens.glassBottom))
    }
  val resolvedInnerBorders =
    borderColors ?: listOf(tokens.borderHighlight, tokens.borderSubtle, tokens.borderHighlight.copy(alpha = 0.25f))

  val interactionModifier =
    if (onClick != null) {
      Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(color = tokens.accentPrimary.copy(alpha = 0.25f)),
        onClick = onClick,
      )
    } else {
      Modifier
    }

  Box(
    modifier =
      modifier
        .drawBehind {
          if (!frostedModal) {
            drawRoundRect(
              color = tokens.borderOuter,
              topLeft = Offset(0f, 1.5.dp.toPx()),
              size = size,
              cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
            )
          }
        }
        .clip(shape)
        .background(fillBrush)
        .drawWithContent {
          // Classic Aero upper-half glossy specular highlight band
          drawRect(
            brush =
              Brush.verticalGradient(
                0f to tokens.sheenTop,
                0.42f to tokens.sheenMid,
                0.43f to Color.Transparent,
              ),
            size = Size(size.width, size.height * 0.45f),
          )
          drawContent()
        }
        .border(width = 1.dp, brush = Brush.verticalGradient(resolvedInnerBorders), shape = shape)
        .then(interactionModifier)
        .padding(contentPadding),
    content = content,
  )
}

/**
 * Classic Aero Glossy Sapphire-Aqua Button with signature top-half crystal sheen and inner highlight.
 */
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
      targetValue = if (isPressed && enabled) 0.965f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "aero_btn_scale",
    )

  val pulseScale =
    if (pulse && enabled) {
      val inf = rememberInfiniteTransition(label = "aero_cta_pulse")
      val anim by
        inf.animateFloat(
          initialValue = 1f,
          targetValue = 1.018f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(1400, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Reverse,
            ),
          label = "aero_cta_pulse_scale",
        )
      anim
    } else 1f

  val shape = RoundedCornerShape(14.dp)
  val bgBrush =
    if (enabled) tokens.brandGradientBrush
    else Brush.verticalGradient(listOf(tokens.trackColor, tokens.trackColor))

  Box(
    modifier =
      modifier
        .scale(pressScale * pulseScale)
        .heightIn(min = 48.dp)
        .clip(shape)
        .background(bgBrush)
        .drawWithContent {
          if (enabled) {
            // Iconic glossy top sheen band
            drawRect(
              brush =
                Brush.verticalGradient(
                  colors = listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.10f))
                ),
              size = Size(size.width, size.height * 0.48f),
            )
          }
          drawContent()
        }
        .border(
          width = 1.dp,
          brush =
            Brush.verticalGradient(
              if (enabled) {
                listOf(Color.White.copy(alpha = 0.85f), tokens.brandBottom.copy(alpha = 0.65f))
              } else {
                listOf(tokens.borderSubtle, tokens.borderSubtle)
              }
            ),
          shape = shape,
        )
        .clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = ripple(color = Color.White.copy(alpha = 0.35f)),
          onClick = onClick,
        )
        .padding(horizontal = 18.dp, vertical = 12.dp),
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
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Classic Aero frosted action chip / tab pill with subtle top gloss highlight.
 */
@Composable
fun GlassActionChip(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  selected: Boolean = false,
  accentColor: Color = YodaTheme.glass.accentPrimary,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val tokens = YodaTheme.glass
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.96f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "aero_chip_scale",
    )

  val shape = RoundedCornerShape(12.dp)
  val bgBrush =
    if (selected) {
      Brush.verticalGradient(
        listOf(accentColor.copy(alpha = 0.44f), tokens.brandBottom.copy(alpha = 0.34f))
      )
    } else {
      Brush.verticalGradient(listOf(tokens.glassTop, tokens.glassBottom))
    }
  val borderBrush =
    Brush.verticalGradient(
      if (selected) listOf(Color.White.copy(alpha = 0.78f), accentColor.copy(alpha = 0.75f))
      else listOf(tokens.borderHighlight.copy(alpha = 0.7f), tokens.borderSubtle)
    )

  Row(
    modifier =
      modifier
        .scale(scale)
        .heightIn(min = 48.dp)
        .clip(shape)
        .background(bgBrush)
        .drawWithContent {
          drawRect(
            brush =
              Brush.verticalGradient(
                listOf(Color.White.copy(alpha = if (selected) 0.28f else 0.16f), Color.Transparent)
              ),
            size = Size(size.width, size.height * 0.45f),
          )
          drawContent()
        }
        .border(1.dp, borderBrush, shape)
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(color = accentColor.copy(alpha = 0.28f)),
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
      color = if (selected) Color.White.takeIf { tokens.isDark } ?: tokens.textPrimary else tokens.textSecondary,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun GlassBadge(
  text: String,
  accentColor: Color = YodaTheme.glass.accentPrimary,
  modifier: Modifier = Modifier,
) {
  val tokens = YodaTheme.glass
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = accentColor.copy(alpha = if (tokens.isDark) 0.24f else 0.15f),
    border = BorderStroke(0.85.dp, accentColor.copy(alpha = 0.62f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = if (tokens.isDark) Color.White else accentColor,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
    )
  }
}

@Composable
fun CircularTaskProgressRing(
  progress: Float,
  percentageText: String,
  accentColor: Color = YodaTheme.glass.accentPrimary,
  modifier: Modifier = Modifier,
) {
  val tokens = YodaTheme.glass
  val animatedProgress by
    animateFloatAsState(
      targetValue = progress.coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
      label = "task_ring_anim",
    )

  Box(modifier = modifier.size(54.dp), contentAlignment = Alignment.Center) {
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
        brush =
          Brush.sweepGradient(
            listOf(tokens.accentSecondary, accentColor, tokens.accentTertiary, tokens.accentSecondary)
          ),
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
      label = "aero_download_arc",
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
              brush =
                Brush.sweepGradient(
                  listOf(tokens.accentSecondary, tokens.accentPrimary, tokens.accentTertiary, tokens.accentSecondary)
                ),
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
            drawCircle(color = Color.White, radius = strokePx * 0.48f, center = tipOffset)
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
                  color = tokens.accentPrimary,
                )
              }
            }
          }

          RingVisualState.SUCCESS -> {
            Box(
              modifier =
                Modifier.size(62.dp)
                  .clip(CircleShape)
                  .background(SuccessEmerald.copy(alpha = 0.22f))
                  .border(1.dp, SuccessEmerald.copy(alpha = 0.7f), CircleShape),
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
                Modifier.size(62.dp)
                  .clip(CircleShape)
                  .background(ErrorCrimson.copy(alpha = 0.22f))
                  .border(1.dp, ErrorCrimson.copy(alpha = 0.7f), CircleShape),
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
