package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val MatrixBgDeep = Color(0xFF030A04)
private val MatrixPanelDark = Color(0xFF061308)
private val MatrixGreen = Color(0xFF00FF41)
private val MatrixGreenBright = Color(0xFFB9F6CA)
private val MatrixGreenMid = Color(0xFF00C853)
private val MatrixGreenDim = Color(0xFF0B3D16)
private val MatrixSuccess = Color(0xFF00FF9C)
private val MatrixError = Color(0xFFFF2A54)

/**
 * Hacker / Green Matrix style circular download HUD with rotating radar rings,
 * falling digital-rain streaks inside the gauge, live speed telemetry, and scanline bar.
 */
@Composable
fun MatrixDownloadHud(
  progress: Float,
  percentage: Int,
  speedLabel: String,
  sizeLabel: String,
  etaLabel: String,
  threadsUsed: Int,
  state: RingVisualState,
  statusMessage: String,
  modifier: Modifier = Modifier,
) {
  val accentColor =
    when (state) {
      RingVisualState.SUCCESS -> MatrixSuccess
      RingVisualState.ERROR -> MatrixError
      else -> MatrixGreen
    }
  val dimTrackColor =
    when (state) {
      RingVisualState.ERROR -> Color(0xFF3A0D18)
      else -> MatrixGreenDim
    }

  val animatedProgress by
    animateFloatAsState(
      targetValue = progress.coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
      label = "matrix_progress",
    )

  val inf = rememberInfiniteTransition(label = "matrix_hud_anim")
  val outerRotation by
    inf.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
      label = "matrix_outer_rot",
    )
  val innerRotation by
    inf.animateFloat(
      initialValue = 360f,
      targetValue = 0f,
      animationSpec = infiniteRepeatable(tween(6800, easing = LinearEasing), RepeatMode.Restart),
      label = "matrix_inner_rot",
    )
  val rainPhase by
    inf.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
      label = "matrix_rain_phase",
    )
  val pulseAlpha by
    inf.animateFloat(
      initialValue = 0.45f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
      label = "matrix_pulse",
    )
  val scanPosition by
    inf.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
      label = "matrix_scan",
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

  val isActive = state == RingVisualState.DOWNLOADING || state == RingVisualState.SAVING

  val rainColumns = remember {
    listOf(
      Pair(0.14f, 0.25f),
      Pair(0.24f, 0.65f),
      Pair(0.35f, 0.08f),
      Pair(0.46f, 0.48f),
      Pair(0.56f, 0.82f),
      Pair(0.67f, 0.33f),
      Pair(0.77f, 0.71f),
      Pair(0.86f, 0.19f),
    )
  }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .graphicsLayer { translationX = errorShake.value }
        .clip(RoundedCornerShape(18.dp))
        .background(
          Brush.verticalGradient(listOf(MatrixBgDeep, MatrixPanelDark, MatrixBgDeep))
        )
        .border(
          width = 1.2.dp,
          brush =
            Brush.verticalGradient(
              listOf(
                accentColor.copy(alpha = 0.72f),
                accentColor.copy(alpha = 0.28f),
                accentColor.copy(alpha = 0.65f),
              )
            ),
          shape = RoundedCornerShape(18.dp),
        )
        .padding(horizontal = 14.dp, vertical = 14.dp)
        .testTag("matrix_download_hud"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Top Hacker Terminal Status Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier =
            Modifier.size(8.dp)
              .graphicsLayer { alpha = if (isActive) pulseAlpha else 1f }
              .clip(CircleShape)
              .background(accentColor)
        )
        Text(
          text =
            when (state) {
              RingVisualState.DOWNLOADING -> "SYS::DL_STREAM"
              RingVisualState.SAVING -> "SYS::FS_WRITE"
              RingVisualState.SUCCESS -> "SYS::COMPLETE"
              RingVisualState.ERROR -> "SYS::ABORTED"
            },
          fontFamily = JetBrainsMonoFamily,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = accentColor,
          letterSpacing = 0.8.sp,
        )
      }
      Box(
        modifier =
          Modifier.clip(RoundedCornerShape(6.dp))
            .background(accentColor.copy(alpha = 0.14f))
            .border(0.8.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
      ) {
        Text(
          text =
            when (state) {
              RingVisualState.DOWNLOADING -> "CH:${threadsUsed.coerceAtLeast(1)}"
              RingVisualState.SAVING -> "IO::SYNC"
              RingVisualState.SUCCESS -> "OK 200"
              RingVisualState.ERROR -> "ERR"
            },
          fontFamily = JetBrainsMonoFamily,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = accentColor,
        )
      }
    }

    // Center Circular Matrix Radar Gauge
    Box(modifier = Modifier.size(196.dp), contentAlignment = Alignment.Center) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val minDim = size.minDimension

        // Inner falling Matrix digital-rain backdrop clipped to circle
        val innerClipRadius = minDim * 0.36f
        val clipCircle = Path().apply {
          addOval(
            androidx.compose.ui.geometry.Rect(
              left = cx - innerClipRadius,
              top = cy - innerClipRadius,
              right = cx + innerClipRadius,
              bottom = cy + innerClipRadius,
            )
          )
        }
        clipPath(clipCircle) {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.16f), MatrixBgDeep),
                center = Offset(cx, cy),
                radius = innerClipRadius,
              ),
            radius = innerClipRadius,
            center = Offset(cx, cy),
          )
          // Subtle horizontal CRT scanlines
          val scanStep = 6.dp.toPx()
          var y = cy - innerClipRadius
          while (y < cy + innerClipRadius) {
            drawLine(
              color = accentColor.copy(alpha = 0.06f),
              start = Offset(cx - innerClipRadius, y),
              end = Offset(cx + innerClipRadius, y),
              strokeWidth = 1f,
            )
            y += scanStep
          }
          // Falling digital rain streaks
          if (state != RingVisualState.ERROR) {
            rainColumns.forEachIndexed { idx, (xNorm, phaseOffset) ->
              val colX = cx - innerClipRadius + xNorm * (innerClipRadius * 2f)
              val speedMult = if (idx % 2 == 0) 1f else 1.45f
              val p = ((rainPhase * speedMult + phaseOffset) % 1f)
              val headY = (cy - innerClipRadius - 18f) + p * (innerClipRadius * 2f + 46f)
              val trailLen = 28.dp.toPx()
              drawLine(
                brush =
                  Brush.verticalGradient(
                    colors = listOf(Color.Transparent, accentColor.copy(alpha = if (isActive) 0.55f else 0.25f)),
                    startY = headY - trailLen,
                    endY = headY,
                  ),
                start = Offset(colX, headY - trailLen),
                end = Offset(colX, headY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
              )
              if (isActive) {
                drawCircle(
                  color = MatrixGreenBright.copy(alpha = 0.72f),
                  radius = 1.6.dp.toPx(),
                  center = Offset(colX, headY),
                )
              }
            }
          }
        }

        // Outer rotating dashed radar ring
        val outerRadius = minDim / 2f - 4.dp.toPx()
        val outerArcSize = Size(outerRadius * 2f, outerRadius * 2f)
        val outerTopLeft = Offset(cx - outerRadius, cy - outerRadius)
        rotate(degrees = if (isActive) outerRotation else 0f, pivot = Offset(cx, cy)) {
          drawArc(
            color = accentColor.copy(alpha = if (isActive) 0.55f else 0.3f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = outerTopLeft,
            size = outerArcSize,
            style =
              Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
              ),
          )
        }

        // 24 cyber tick marks around inner ring
        val tickOuterR = minDim / 2f - 12.dp.toPx()
        val tickInnerR = tickOuterR - 6.dp.toPx()
        val tickCount = 24
        val litTicks =
          if (state == RingVisualState.SAVING || state == RingVisualState.SUCCESS) tickCount
          else (animatedProgress * tickCount).toInt().coerceIn(0, tickCount)
        rotate(degrees = if (state == RingVisualState.SAVING) innerRotation else 0f, pivot = Offset(cx, cy)) {
          for (i in 0 until tickCount) {
            val angleRad = ((-90f + i * (360f / tickCount)) * PI / 180.0).toFloat()
            val start = Offset(cx + tickInnerR * cos(angleRad), cy + tickInnerR * sin(angleRad))
            val end = Offset(cx + tickOuterR * cos(angleRad), cy + tickOuterR * sin(angleRad))
            val isLit = i < litTicks
            drawLine(
              color = if (isLit) accentColor else dimTrackColor.copy(alpha = 0.7f),
              start = start,
              end = end,
              strokeWidth = if (isLit) 2.2.dp.toPx() else 1.2.dp.toPx(),
              cap = StrokeCap.Round,
            )
          }
        }

        // Main circular progress track & glowing sweep arc
        val mainStroke = 9.dp.toPx()
        val mainRadius = minDim / 2f - 26.dp.toPx()
        val mainArcSize = Size(mainRadius * 2f, mainRadius * 2f)
        val mainTopLeft = Offset(cx - mainRadius, cy - mainRadius)

        drawArc(
          color = dimTrackColor,
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          topLeft = mainTopLeft,
          size = mainArcSize,
          style = Stroke(width = mainStroke, cap = StrokeCap.Round),
        )

        val sweep =
          when (state) {
            RingVisualState.SAVING -> 285f
            RingVisualState.SUCCESS -> 360f
            RingVisualState.ERROR -> (animatedProgress * 360f).coerceAtLeast(55f)
            RingVisualState.DOWNLOADING -> (animatedProgress * 360f).coerceAtLeast(10f)
          }
        val startAngle = if (state == RingVisualState.SAVING) outerRotation - 90f else -90f

        when (state) {
          RingVisualState.DOWNLOADING,
          RingVisualState.SAVING -> {
            // Soft outer glow under active arc
            drawArc(
              color = accentColor.copy(alpha = 0.25f),
              startAngle = startAngle,
              sweepAngle = sweep,
              useCenter = false,
              topLeft = mainTopLeft,
              size = mainArcSize,
              style = Stroke(width = mainStroke + 8.dp.toPx(), cap = StrokeCap.Round),
            )
            // Primary neon gradient arc
            drawArc(
              brush =
                Brush.sweepGradient(
                  colors = listOf(MatrixGreenMid, MatrixGreen, MatrixGreenBright, MatrixGreenMid),
                  center = Offset(cx, cy),
                ),
              startAngle = startAngle,
              sweepAngle = sweep,
              useCenter = false,
              topLeft = mainTopLeft,
              size = mainArcSize,
              style = Stroke(width = mainStroke, cap = StrokeCap.Round),
            )
            // Glowing head node
            val tipRad = ((startAngle + sweep) * PI / 180.0).toFloat()
            val tip = Offset(cx + mainRadius * cos(tipRad), cy + mainRadius * sin(tipRad))
            drawCircle(
              color = MatrixGreen.copy(alpha = 0.45f),
              radius = mainStroke * 1.15f,
              center = tip,
            )
            drawCircle(
              color = MatrixGreenBright,
              radius = mainStroke * 0.46f,
              center = tip,
            )
          }

          RingVisualState.SUCCESS,
          RingVisualState.ERROR -> {
            drawArc(
              color = accentColor.copy(alpha = 0.26f),
              startAngle = -90f,
              sweepAngle = sweep,
              useCenter = false,
              topLeft = mainTopLeft,
              size = mainArcSize,
              style = Stroke(width = mainStroke + 7.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
              color = accentColor,
              startAngle = -90f,
              sweepAngle = sweep,
              useCenter = false,
              topLeft = mainTopLeft,
              size = mainArcSize,
              style = Stroke(width = mainStroke, cap = StrokeCap.Round),
            )
          }
        }
      }

      // Center Monospace Readout
      AnimatedContent(
        targetState = state,
        transitionSpec = {
          (fadeIn(tween(180)) + scaleIn(initialScale = 0.88f, animationSpec = spring()))
            .togetherWith(fadeOut(tween(140)))
        },
        label = "matrix_center_state",
      ) { currentState ->
        when (currentState) {
          RingVisualState.DOWNLOADING,
          RingVisualState.SAVING -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = if (currentState == RingVisualState.SAVING) "100%" else "$percentage%",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 31.sp,
                color = MatrixGreenBright,
              )
              if (speedLabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                  modifier =
                    Modifier.clip(RoundedCornerShape(6.dp))
                      .background(MatrixGreen.copy(alpha = 0.16f))
                      .border(0.7.dp, MatrixGreen.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                      .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                  Text(
                    text = speedLabel,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MatrixGreen,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          RingVisualState.SUCCESS -> {
            Box(
              modifier =
                Modifier.size(64.dp)
                  .clip(CircleShape)
                  .background(MatrixSuccess.copy(alpha = 0.18f))
                  .border(1.4.dp, MatrixSuccess, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Download complete",
                tint = MatrixSuccess,
                modifier = Modifier.size(36.dp),
              )
            }
          }

          RingVisualState.ERROR -> {
            Box(
              modifier =
                Modifier.size(64.dp)
                  .clip(CircleShape)
                  .background(MatrixError.copy(alpha = 0.18f))
                  .border(1.4.dp, MatrixError, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Download failed",
                tint = MatrixError,
                modifier = Modifier.size(36.dp),
              )
            }
          }
        }
      }
    }

    // Animated Matrix Linear Scanline Bar
    Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
      val barH = size.height
      val corner = CornerRadius(barH / 2f, barH / 2f)
      drawRoundRect(color = dimTrackColor, size = size, cornerRadius = corner)

      val fillFrac =
        when (state) {
          RingVisualState.SAVING,
          RingVisualState.SUCCESS -> 1f
          else -> animatedProgress.coerceIn(0f, 1f)
        }
      val fillW = (size.width * fillFrac).coerceAtLeast(if (isActive) 8.dp.toPx() else 0f)
      if (fillW > 0f) {
        drawRoundRect(
          brush =
            Brush.horizontalGradient(
              listOf(accentColor.copy(alpha = 0.55f), accentColor, MatrixGreenBright)
            ),
          size = Size(fillW, barH),
          cornerRadius = corner,
        )
        if (isActive) {
          val sheenW = 34.dp.toPx()
          val sheenX = (scanPosition * (fillW + sheenW)) - sheenW
          drawRoundRect(
            brush =
              Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.65f), Color.Transparent),
                startX = sheenX,
                endX = sheenX + sheenW,
              ),
            topLeft = Offset(sheenX.coerceIn(0f, fillW), 0f),
            size = Size(sheenW.coerceAtMost((fillW - sheenX.coerceAtLeast(0f)).coerceAtLeast(0f)), barH),
            cornerRadius = corner,
          )
        }
      }
    }

    // Terminal Status & Live Telemetry Readout
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = "> $statusMessage",
        fontFamily = JetBrainsMonoFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = accentColor,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (sizeLabel.isNotBlank()) {
        Text(
          text = sizeLabel,
          fontFamily = JetBrainsMonoFamily,
          fontSize = 11.sp,
          color = if (state == RingVisualState.ERROR) Color(0xFFFFB4C2) else MatrixGreenBright.copy(alpha = 0.85f),
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (etaLabel.isNotBlank() && state == RingVisualState.DOWNLOADING) {
        Text(
          text = "ETA :: $etaLabel",
          fontFamily = JetBrainsMonoFamily,
          fontSize = 10.sp,
          color = MatrixGreen.copy(alpha = 0.78f),
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}
