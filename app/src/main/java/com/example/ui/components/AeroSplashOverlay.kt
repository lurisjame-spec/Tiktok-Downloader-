package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AeroAqua
import com.example.ui.theme.AeroIce
import com.example.ui.theme.AeroSapphire
import com.example.ui.theme.YodaTheme
import kotlinx.coroutines.delay

/**
 * Classic Aero Glass animated opening logo screen. Plays quickly (~1.35s) and can be tapped
 * anytime to jump straight into the app.
 */
@Composable
fun AeroSplashOverlay(
  visible: Boolean,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = YodaTheme.glass

  val logoScale = remember { Animatable(0.55f) }
  val logoAlpha = remember { Animatable(0f) }
  val textOffsetY = remember { Animatable(24f) }
  val textAlpha = remember { Animatable(0f) }
  val sheenProgress = remember { Animatable(-0.6f) }

  val infinite = rememberInfiniteTransition(label = "aero_splash_ring")
  val ringRotation by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
      label = "ring_spin",
    )

  LaunchedEffect(visible) {
    if (!visible) return@LaunchedEffect
    logoAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
    logoScale.animateTo(
      1f,
      spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
    )
    sheenProgress.animateTo(1.6f, tween(650, easing = FastOutSlowInEasing))
  }

  LaunchedEffect(visible) {
    if (!visible) return@LaunchedEffect
    delay(220)
    textAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
  }

  LaunchedEffect(visible) {
    if (!visible) return@LaunchedEffect
    delay(220)
    textOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessLow))
  }

  LaunchedEffect(visible) {
    if (!visible) return@LaunchedEffect
    delay(1350)
    onFinished()
  }

  AnimatedVisibility(
    visible = visible,
    exit = fadeOut(tween(380)) + scaleOut(targetScale = 1.06f, animationSpec = tween(380)),
    modifier = modifier,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(tokens.backdropTop, tokens.backdropMid, tokens.backdropBottom)
            )
          )
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onFinished,
          ),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(32.dp),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(168.dp)) {
          // Luminous halo & rotating crystal ring
          Canvas(modifier = Modifier.fillMaxSize().alpha(logoAlpha.value)) {
            drawCircle(
              brush =
                Brush.radialGradient(
                  listOf(tokens.accentPrimary.copy(alpha = if (tokens.isDark) 0.42f else 0.5f), Color.Transparent)
                ),
              radius = size.minDimension * 0.56f,
            )
            rotate(ringRotation) {
              val stroke = 4.dp.toPx()
              val inset = 10.dp.toPx()
              drawArc(
                brush =
                  Brush.sweepGradient(
                    listOf(
                      Color.Transparent,
                      tokens.accentPrimary,
                      Color.White,
                      tokens.accentSecondary,
                      Color.Transparent,
                    )
                  ),
                startAngle = 0f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
              )
            }
          }

          // Glass-beveled YodaSave Logo with diagonal sheen sweep
          val shape = RoundedCornerShape(28.dp)
          Box(
            modifier =
              Modifier.size(108.dp)
                .scale(logoScale.value)
                .alpha(logoAlpha.value)
                .clip(shape)
                .border(
                  width = 1.6.dp,
                  brush =
                    Brush.verticalGradient(
                      listOf(
                        Color.White.copy(alpha = 0.92f),
                        tokens.accentPrimary.copy(alpha = 0.78f),
                        tokens.accentSecondary,
                      )
                    ),
                  shape = shape,
                )
                .drawWithContent {
                  drawContent()
                  val sweepX = size.width * sheenProgress.value
                  drawRect(
                    brush =
                      Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.48f), Color.Transparent),
                        start = Offset(sweepX - 48f, 0f),
                        end = Offset(sweepX + 48f, size.height),
                      )
                  )
                }
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_yodasave_cyberpunk_1798686272926),
              contentDescription = "YodaSave logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier =
            Modifier.alpha(textAlpha.value)
              .padding(top = textOffsetY.value.dp.coerceAtLeast(0.dp)),
        ) {
          Text(
            text = "YodaSave",
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp),
            color = tokens.textPrimary,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "TikTok HD Saver · Built-in Media Player",
            style = MaterialTheme.typography.labelMedium,
            color = if (tokens.isDark) tokens.accentPrimary else tokens.accentSecondary,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }
  }
}
