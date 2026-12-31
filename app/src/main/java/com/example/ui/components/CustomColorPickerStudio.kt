package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.settings.CustomThemePalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.YodaTheme
import java.util.Locale

private enum class ColorTargetRole(val label: String) {
  PRIMARY("Primary"),
  SECONDARY("Accent"),
  BACKGROUND("Base"),
}

private val SWATCH_PRESETS =
  listOf(
    0xFF00E5FF.toInt(), // Electric Cyan
    0xFFFF2E93.toInt(), // Hot Neon Pink
    0xFF7C3AED.toInt(), // Electric Violet
    0xFF10B981.toInt(), // Neon Emerald
    0xFF84CC16.toInt(), // Cyber Lime
    0xFFFFB703.toInt(), // Solar Gold
    0xFFFF5A1F.toInt(), // Lava Orange
    0xFFEF4444.toInt(), // Crimson Red
    0xFF3B82F6.toInt(), // Vivid Blue
    0xFF0D0F24.toInt(), // Midnight Indigo
    0xFF0A0A0F.toInt(), // Obsidian Black
    0xFFF0F6FF.toInt(), // Crystal White
  )

@Composable
fun CustomColorPickerStudio(
  palette: CustomThemePalette,
  onPaletteChanged: (CustomThemePalette) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = YodaTheme.glass
  var activeRole by remember { mutableStateOf(ColorTargetRole.PRIMARY) }

  val activeArgb =
    when (activeRole) {
      ColorTargetRole.PRIMARY -> palette.primaryArgb
      ColorTargetRole.SECONDARY -> palette.secondaryArgb
      ColorTargetRole.BACKGROUND -> palette.backgroundArgb
    }

  var hue by remember { mutableFloatStateOf(0f) }
  var sat by remember { mutableFloatStateOf(1f) }
  var value by remember { mutableFloatStateOf(1f) }
  var hexText by remember { mutableStateOf(argbToHex(activeArgb)) }

  LaunchedEffect(activeRole, activeArgb) {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(activeArgb, hsv)
    hue = hsv[0]
    sat = hsv[1]
    value = hsv[2]
    hexText = argbToHex(activeArgb)
  }

  val emitArgb: (Int) -> Unit = { newArgb ->
    val updated =
      when (activeRole) {
        ColorTargetRole.PRIMARY -> palette.copy(primaryArgb = newArgb)
        ColorTargetRole.SECONDARY -> palette.copy(secondaryArgb = newArgb)
        ColorTargetRole.BACKGROUND -> palette.copy(backgroundArgb = newArgb)
      }
    onPaletteChanged(updated)
  }

  val emitHsv: (Float, Float, Float) -> Unit = { h, s, v ->
    hue = h.coerceIn(0f, 360f)
    sat = s.coerceIn(0f, 1f)
    value = v.coerceIn(0f, 1f)
    val argb = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
    hexText = argbToHex(argb)
    emitArgb(argb)
  }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(tokens.glassBottom)
        .border(1.dp, tokens.borderHighlight.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
        .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Role chips + Dark/Light base toggle
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ColorTargetRole.entries.forEach { role ->
        val selected = activeRole == role
        val roleColor =
          Color(
            when (role) {
              ColorTargetRole.PRIMARY -> palette.primaryArgb
              ColorTargetRole.SECONDARY -> palette.secondaryArgb
              ColorTargetRole.BACKGROUND -> palette.backgroundArgb
            }
          )
        Row(
          modifier =
            Modifier.weight(1f)
              .heightIn(min = 40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(
                if (selected) tokens.accentPrimary.copy(alpha = 0.25f)
                else tokens.glassTop.copy(alpha = if (tokens.isDark) 0.14f else 0.7f)
              )
              .border(
                if (selected) 1.4.dp else 0.8.dp,
                if (selected) tokens.accentPrimary else tokens.borderSubtle,
                RoundedCornerShape(12.dp),
              )
              .clickable { activeRole = role }
              .padding(horizontal = 8.dp, vertical = 6.dp)
              .testTag("custom_color_role_${role.name}"),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.size(14.dp)
                .clip(CircleShape)
                .background(roleColor)
                .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = role.label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textPrimary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
          )
        }
      }
    }

    // 2D HSV Saturation x Value Spectrum Pad
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(152.dp)
          .clip(RoundedCornerShape(14.dp))
          .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
          .pointerInput(activeRole, hue) {
            detectTapGestures { offset ->
              val s = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
              val v = (1f - offset.y / size.height.toFloat()).coerceIn(0f, 1f)
              emitHsv(hue, s, v)
            }
          }
          .pointerInput(activeRole, hue) {
            detectDragGestures { change, _ ->
              change.consume()
              val s = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
              val v = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
              emitHsv(hue, s, v)
            }
          }
          .testTag("custom_color_sv_pad")
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val pureHue = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
        drawRect(
          brush = Brush.horizontalGradient(listOf(Color.White, pureHue))
        )
        drawRect(
          brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black))
        )

        val cx = sat * size.width
        val cy = (1f - value) * size.height
        drawCircle(
          color = Color.Black.copy(alpha = 0.55f),
          radius = 11.dp.toPx(),
          center = Offset(cx, cy),
          style = Stroke(width = 3.dp.toPx()),
        )
        drawCircle(
          color = Color.White,
          radius = 9.dp.toPx(),
          center = Offset(cx, cy),
          style = Stroke(width = 2.4.dp.toPx()),
        )
      }
    }

    // Rainbow Hue Spectrum Slider
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(28.dp)
          .clip(RoundedCornerShape(999.dp))
          .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
          .pointerInput(activeRole, sat, value) {
            detectTapGestures { offset ->
              val h = (offset.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f
              emitHsv(h, sat, value)
            }
          }
          .pointerInput(activeRole, sat, value) {
            detectDragGestures { change, _ ->
              change.consume()
              val h = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f
              emitHsv(h, sat, value)
            }
          }
          .testTag("custom_color_hue_slider")
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val rainbow =
          listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000),
          )
        drawRect(brush = Brush.horizontalGradient(rainbow))
        val tx = (hue / 360f).coerceIn(0f, 1f) * size.width
        drawCircle(
          color = Color.White,
          radius = 11.dp.toPx(),
          center = Offset(tx, size.height / 2f),
          style = Stroke(width = 3.dp.toPx()),
        )
        drawCircle(
          color = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f))),
          radius = 8.dp.toPx(),
          center = Offset(tx, size.height / 2f),
        )
      }
    }

    // Swatches Row
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      SWATCH_PRESETS.forEach { swatchArgb ->
        val isPicked = (swatchArgb and 0xFFFFFF) == (activeArgb and 0xFFFFFF)
        Box(
          modifier =
            Modifier.size(30.dp)
              .clip(CircleShape)
              .background(Color(swatchArgb))
              .border(
                if (isPicked) 2.5.dp else 1.dp,
                if (isPicked) Color.White else Color.White.copy(alpha = 0.35f),
                CircleShape,
              )
              .clickable { emitArgb(swatchArgb) }
        )
      }
    }

    // Hex Field + Dark/Light Mode + Reset
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = hexText,
        onValueChange = { raw ->
          val cleaned = raw.uppercase(Locale.US).filter { it in "0123456789ABCDEF#" }.take(7)
          hexText = cleaned
          val hexDigits = cleaned.removePrefix("#")
          if (hexDigits.length == 6) {
            runCatching {
              val parsed = AndroidColor.parseColor("#$hexDigits")
              emitArgb(parsed)
            }
          }
        },
        singleLine = true,
        textStyle =
          MaterialTheme.typography.bodyMedium.copy(
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
          ),
        label = { Text("Hex") },
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = tokens.accentPrimary,
            unfocusedBorderColor = tokens.borderSubtle,
            focusedTextColor = tokens.textPrimary,
            unfocusedTextColor = tokens.textPrimary,
            cursorColor = tokens.accentPrimary,
          ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f).testTag("custom_color_hex_input"),
      )

      // Dark / Light base toggle
      Row(
        modifier =
          Modifier.heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.glassTop.copy(alpha = if (tokens.isDark) 0.16f else 0.72f))
            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(12.dp))
            .clickable {
              val nextDark = !palette.isDark
              val suggestedBg =
                if (nextDark && isLightArgb(palette.backgroundArgb)) 0xFF0D0F24.toInt()
                else if (!nextDark && !isLightArgb(palette.backgroundArgb)) 0xFFEAF3FF.toInt()
                else palette.backgroundArgb
              onPaletteChanged(palette.copy(isDark = nextDark, backgroundArgb = suggestedBg))
            }
            .padding(horizontal = 12.dp)
            .testTag("custom_color_mode_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = if (palette.isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
          contentDescription = "Toggle dark or light base",
          tint = tokens.accentPrimary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = if (palette.isDark) "Dark" else "Light",
          style = MaterialTheme.typography.labelMedium,
          color = tokens.textPrimary,
          fontWeight = FontWeight.SemiBold,
        )
      }

      // Reset
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.glassTop.copy(alpha = if (tokens.isDark) 0.16f else 0.72f))
            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(12.dp))
            .clickable { onPaletteChanged(CustomThemePalette()) }
            .testTag("custom_color_reset_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = "Reset custom colors",
          tint = tokens.textSecondary,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    // Live Mini Preview Strip
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(42.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(
            Brush.horizontalGradient(
              listOf(
                Color(palette.backgroundArgb),
                Color(palette.primaryArgb),
                Color(palette.secondaryArgb),
              )
            )
          )
          .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Live Palette Preview",
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = argbToHex(palette.primaryArgb),
        fontFamily = JetBrainsMonoFamily,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
      )
    }
  }
}

private fun argbToHex(argb: Int): String =
  String.format(Locale.US, "#%06X", 0xFFFFFF and argb)

private fun isLightArgb(argb: Int): Boolean {
  val r = AndroidColor.red(argb) / 255f
  val g = AndroidColor.green(argb) / 255f
  val b = AndroidColor.blue(argb) / 255f
  return (0.299f * r + 0.587f * g + 0.114f * b) > 0.55f
}
