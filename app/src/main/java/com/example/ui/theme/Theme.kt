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
  val sheenTop: Color,
  val sheenMid: Color,
  val modalTop: Color,
  val modalBottom: Color,
  val borderHighlight: Color,
  val borderOuter: Color,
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
    sheenTop = GlassSheenTop,
    sheenMid = GlassSheenMid,
    modalTop = DarkModalFillTop,
    modalBottom = DarkModalFillBottom,
    borderHighlight = GlassBorderHighlight,
    borderOuter = GlassBorderOuter,
    borderSubtle = GlassBorderSubtle,
    dockBackgroundTop = Color(0xDC1B3C66),
    dockBackgroundBottom = Color(0xEB0A192E),
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    trackColor = Color(0x2EFFFFFF),
  )

private val LightGlassTokens =
  YodaGlassTokens(
    isDark = false,
    bgTop = LightBg,
    bgBottom = LightBgBottom,
    glassTop = LightGlassFillTop,
    glassBottom = LightGlassFillBottom,
    glassElevated = LightGlassFillElevated,
    sheenTop = LightGlassSheenTop,
    sheenMid = LightGlassSheenMid,
    modalTop = LightModalFillTop,
    modalBottom = LightModalFillBottom,
    borderHighlight = LightGlassBorderHighlight,
    borderOuter = LightGlassBorderOuter,
    borderSubtle = LightGlassBorderSubtle,
    dockBackgroundTop = Color(0xF0FFFFFF),
    dockBackgroundBottom = Color(0xDCE0EFFD),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    trackColor = Color(0x240E4B87),
  )

val LocalGlassTokens = staticCompositionLocalOf { DarkGlassTokens }

val BrandGradientBrush: Brush
  get() = Brush.verticalGradient(listOf(AeroAqua, AeroSapphire, AeroDeepBlue))

val BrandAccentHorizontalBrush: Brush
  get() = Brush.horizontalGradient(listOf(AeroSapphire, AeroAqua, AeroIce))

private val YodaSaveDarkColorScheme =
  darkColorScheme(
    primary = AeroAqua,
    onPrimary = Color.White,
    primaryContainer = Color(0x3828B8F6),
    onPrimaryContainer = Color.White,
    secondary = AeroSapphire,
    onSecondary = Color.White,
    secondaryContainer = Color(0x380E74E0),
    onSecondaryContainer = Color.White,
    tertiary = AeroIce,
    onTertiary = Color(0xFF061529),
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
    primary = AeroSapphire,
    onPrimary = Color.White,
    primaryContainer = Color(0x280E74E0),
    onPrimaryContainer = AeroDeepBlue,
    secondary = AeroAqua,
    onSecondary = Color.White,
    secondaryContainer = Color(0x2828B8F6),
    onSecondaryContainer = AeroDeepBlue,
    tertiary = AeroDeepBlue,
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
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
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
