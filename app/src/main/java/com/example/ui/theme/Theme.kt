package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class YodaGlassTokens(
  val isDark: Boolean,
  val bgTop: Color,
  val bgBottom: Color,
  val glassTop: Color,
  val glassBottom: Color,
  val glassElevated: Color,
  val modalTop: Color,
  val modalBottom: Color,
  val borderHighlight: Color,
  val borderSubtle: Color,
  val dockBackgroundTop: Color,
  val dockBackgroundBottom: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val trackColor: Color,
)

private val DarkGlassTokens =
  YodaGlassTokens(
    isDark = true,
    bgTop = DarkNavyBg,
    bgBottom = ObsidianBg,
    glassTop = GlassFillTop,
    glassBottom = GlassFillBottom,
    glassElevated = GlassFillElevated,
    modalTop = DarkModalFillTop,
    modalBottom = DarkModalFillBottom,
    borderHighlight = GlassBorderHighlight,
    borderSubtle = GlassBorderSubtle,
    dockBackgroundTop = Color(0xE013192B),
    dockBackgroundBottom = Color(0xEC090C16),
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    trackColor = Color.White.copy(alpha = 0.12f),
  )

private val LightGlassTokens =
  YodaGlassTokens(
    isDark = false,
    bgTop = LightBg,
    bgBottom = LightBgBottom,
    glassTop = LightGlassFillTop,
    glassBottom = LightGlassFillBottom,
    glassElevated = LightGlassFillElevated,
    modalTop = LightModalFillTop,
    modalBottom = LightModalFillBottom,
    borderHighlight = LightGlassBorderHighlight,
    borderSubtle = LightGlassBorderSubtle,
    dockBackgroundTop = Color(0xEEFFFFFF),
    dockBackgroundBottom = Color(0xE8F3F5FB),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    trackColor = Color(0x1A121828),
  )

val LocalGlassTokens = staticCompositionLocalOf { DarkGlassTokens }

val BrandGradientBrush: Brush
  get() = Brush.linearGradient(listOf(SnapRed, SnapOrange, SnapPurple))

private val YodaSaveDarkColorScheme =
  darkColorScheme(
    primary = SnapRed,
    onPrimary = Color.White,
    primaryContainer = Color(0x2EFF2A54),
    onPrimaryContainer = Color.White,
    secondary = SnapOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0x2EFF7A18),
    onSecondaryContainer = Color.White,
    tertiary = SnapPurple,
    onTertiary = Color.White,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderSubtle,
    error = ErrorCrimson,
    onError = Color.White,
  )

private val YodaSaveLightColorScheme =
  lightColorScheme(
    primary = SnapRed,
    onPrimary = Color.White,
    primaryContainer = Color(0x1FFF2A54),
    onPrimaryContainer = SnapRed,
    secondary = SnapOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0x1FFF7A18),
    onSecondaryContainer = SnapOrange,
    tertiary = SnapPurple,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    outline = LightGlassBorderSubtle,
    error = ErrorCrimson,
    onError = Color.White,
  )

private val YodaSaveShapes =
  Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
  )

object YodaTheme {
  val glass: YodaGlassTokens
    @Composable @ReadOnlyComposable get() = LocalGlassTokens.current
}

@Composable
fun YodaSaveTheme(
  isDarkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val tokens = if (isDarkTheme) DarkGlassTokens else LightGlassTokens
  val colorScheme = if (isDarkTheme) YodaSaveDarkColorScheme else YodaSaveLightColorScheme

  CompositionLocalProvider(LocalGlassTokens provides tokens) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = YodaSaveShapes,
      content = content,
    )
  }
}
