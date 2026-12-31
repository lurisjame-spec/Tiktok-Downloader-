package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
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
import com.example.data.settings.AppThemeStyle
import com.example.data.settings.CustomThemePalette

data class YodaGlassTokens(
  val isDark: Boolean,
  val bgTop: Color,
  val bgBottom: Color,
  val backdropTop: Color,
  val backdropMid: Color,
  val backdropBottom: Color,
  val backdropOrbA: Color,
  val backdropOrbB: Color,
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
  val accentPrimary: Color,
  val accentSecondary: Color,
  val accentTertiary: Color,
  val brandTop: Color,
  val brandMid: Color,
  val brandBottom: Color,
  val dialogSurface: Color,
) {
  val brandGradientBrush: Brush
    get() = Brush.verticalGradient(listOf(brandTop, brandMid, brandBottom))

  val accentHorizontalBrush: Brush
    get() = Brush.horizontalGradient(listOf(brandBottom, accentPrimary, accentSecondary))
}

val CyberpunkGlassTokens =
  YodaGlassTokens(
    isDark = true,
    bgTop = CyberBgMid,
    bgBottom = CyberBgBottom,
    backdropTop = CyberBgTop,
    backdropMid = CyberBgMid,
    backdropBottom = CyberBgBottom,
    backdropOrbA = CyberCyan,
    backdropOrbB = CyberMagenta,
    glassTop = Color(0x36FFFFFF),
    glassBottom = Color(0x28170C38),
    glassElevated = Color(0x44E2D9FF),
    sheenTop = Color(0x2EFFFFFF),
    sheenMid = Color(0x0CFFFFFF),
    modalTop = Color(0xFA140A34),
    modalBottom = Color(0xFC08031A),
    borderHighlight = Color(0xAA00F0FF),
    borderOuter = Color(0x7002010A),
    borderSubtle = Color(0x48FF1E8E),
    dockBackgroundTop = Color(0xE01C0E45),
    dockBackgroundBottom = Color(0xF20A041E),
    textPrimary = Color(0xFFF6F8FF),
    textSecondary = Color(0xFFD0C9EE),
    textMuted = Color(0xFF948BB8),
    trackColor = Color(0x33FFFFFF),
    accentPrimary = CyberCyan,
    accentSecondary = CyberMagenta,
    accentTertiary = CyberViolet,
    brandTop = Color(0xFF00D8F5),
    brandMid = Color(0xFF8B3DFF),
    brandBottom = CyberMagenta,
    dialogSurface = CyberSurface,
  )

val AeroSapphireGlassTokens =
  YodaGlassTokens(
    isDark = true,
    bgTop = DarkNavyBg,
    bgBottom = ObsidianBg,
    backdropTop = Color(0xFF0A1D38),
    backdropMid = Color(0xFF0D2545),
    backdropBottom = Color(0xFF050F1E),
    backdropOrbA = AeroAqua,
    backdropOrbB = AeroSapphire,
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
    accentPrimary = AeroAqua,
    accentSecondary = AeroSapphire,
    accentTertiary = AeroIce,
    brandTop = AeroAqua,
    brandMid = AeroSapphire,
    brandBottom = AeroDeepBlue,
    dialogSurface = ObsidianSurface,
  )

val EmeraldMatrixGlassTokens =
  YodaGlassTokens(
    isDark = true,
    bgTop = EmeraldBgMid,
    bgBottom = EmeraldBgBottom,
    backdropTop = EmeraldBgTop,
    backdropMid = EmeraldBgMid,
    backdropBottom = EmeraldBgBottom,
    backdropOrbA = EmeraldMint,
    backdropOrbB = EmeraldCore,
    glassTop = Color(0x34D1FAE5),
    glassBottom = Color(0x26052E22),
    glassElevated = Color(0x42ECFDF5),
    sheenTop = Color(0x2AFFFFFF),
    sheenMid = Color(0x0BFFFFFF),
    modalTop = Color(0xFA072B22),
    modalBottom = Color(0xFC03140F),
    borderHighlight = Color(0x996EE7B7),
    borderOuter = Color(0x66010A07),
    borderSubtle = Color(0x442AF598),
    dockBackgroundTop = Color(0xE00C3A2E),
    dockBackgroundBottom = Color(0xF0031912),
    textPrimary = Color(0xFFF0FDF8),
    textSecondary = Color(0xFFB4DFCF),
    textMuted = Color(0xFF74A894),
    trackColor = Color(0x2EFFFFFF),
    accentPrimary = EmeraldMint,
    accentSecondary = EmeraldCore,
    accentTertiary = EmeraldJade,
    brandTop = EmeraldMint,
    brandMid = EmeraldCore,
    brandBottom = EmeraldDeep,
    dialogSurface = EmeraldSurface,
  )

val SunsetAmberGlassTokens =
  YodaGlassTokens(
    isDark = true,
    bgTop = SunsetBgMid,
    bgBottom = SunsetBgBottom,
    backdropTop = SunsetBgTop,
    backdropMid = SunsetBgMid,
    backdropBottom = SunsetBgBottom,
    backdropOrbA = SunsetGold,
    backdropOrbB = SunsetCoral,
    glassTop = Color(0x34FFE4D6),
    glassBottom = Color(0x262E110C),
    glassElevated = Color(0x44FFF1E6),
    sheenTop = Color(0x2CFFFFFF),
    sheenMid = Color(0x0CFFFFFF),
    modalTop = Color(0xFA2B110C),
    modalBottom = Color(0xFC140705),
    borderHighlight = Color(0x99FFB703),
    borderOuter = Color(0x660A0302),
    borderSubtle = Color(0x44FB7185),
    dockBackgroundTop = Color(0xE03C1710),
    dockBackgroundBottom = Color(0xF21A0906),
    textPrimary = Color(0xFFFFF8F3),
    textSecondary = Color(0xFFEAC8BC),
    textMuted = Color(0xFFB38B7D),
    trackColor = Color(0x2EFFFFFF),
    accentPrimary = SunsetGold,
    accentSecondary = SunsetOrange,
    accentTertiary = SunsetCoral,
    brandTop = SunsetGold,
    brandMid = SunsetOrange,
    brandBottom = SunsetDeep,
    dialogSurface = SunsetSurface,
  )

val ArcticFrostGlassTokens =
  YodaGlassTokens(
    isDark = false,
    bgTop = LightBg,
    bgBottom = LightBgBottom,
    backdropTop = Color(0xFFEAF5FF),
    backdropMid = Color(0xFFD0E7FB),
    backdropBottom = Color(0xFFBCE0FA),
    backdropOrbA = Color(0xFF38BDF8),
    backdropOrbB = AeroSapphire,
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
    accentPrimary = AeroSapphire,
    accentSecondary = Color(0xFF0EA5E9),
    accentTertiary = AeroDeepBlue,
    brandTop = Color(0xFF28B8F6),
    brandMid = AeroSapphire,
    brandBottom = AeroDeepBlue,
    dialogSurface = Color.White,
  )

fun customGlassTokens(palette: CustomThemePalette): YodaGlassTokens {
  val primary = Color(palette.primaryArgb)
  val secondary = Color(palette.secondaryArgb)
  val baseBg = Color(palette.backgroundArgb)
  val isDark = palette.isDark

  fun shiftColor(color: Color, factor: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    hsv[2] = (hsv[2] * factor).coerceIn(0f, 1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
  }

  fun mixColors(a: Color, b: Color, t: Float): Color {
    val clamped = t.coerceIn(0f, 1f)
    return Color(
      red = a.red + (b.red - a.red) * clamped,
      green = a.green + (b.green - a.green) * clamped,
      blue = a.blue + (b.blue - a.blue) * clamped,
      alpha = 1f,
    )
  }

  val tertiary = mixColors(primary, secondary, 0.5f)
  val bgTop = if (isDark) mixColors(baseBg, primary, 0.14f) else mixColors(baseBg, Color.White, 0.45f)
  val bgMid = if (isDark) shiftColor(baseBg, 0.92f) else mixColors(baseBg, primary, 0.08f)
  val bgBottom = if (isDark) shiftColor(baseBg, 0.48f) else mixColors(baseBg, secondary, 0.14f)

  val textPrimary = if (isDark) Color(0xFFF6F9FF) else Color(0xFF0A1B30)
  val textSecondary = if (isDark) Color(0xFFC9D5E8) else Color(0xFF2B4362)
  val textMuted = if (isDark) Color(0xFF8C9BB5) else Color(0xFF5A718F)

  return YodaGlassTokens(
    isDark = isDark,
    bgTop = bgTop,
    bgBottom = bgBottom,
    backdropTop = bgTop,
    backdropMid = bgMid,
    backdropBottom = bgBottom,
    backdropOrbA = primary,
    backdropOrbB = secondary,
    glassTop = if (isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.86f),
    glassBottom = if (isDark) baseBg.copy(alpha = 0.34f) else mixColors(Color.White, primary, 0.08f).copy(alpha = 0.65f),
    glassElevated = if (isDark) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.94f),
    sheenTop = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.66f),
    sheenMid = if (isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.18f),
    modalTop = if (isDark) mixColors(baseBg, Color.Black, 0.22f).copy(alpha = 0.97f) else Color.White.copy(alpha = 0.98f),
    modalBottom = if (isDark) shiftColor(baseBg, 0.38f).copy(alpha = 0.98f) else bgMid.copy(alpha = 0.97f),
    borderHighlight = primary.copy(alpha = if (isDark) 0.72f else 0.92f),
    borderOuter = if (isDark) Color.Black.copy(alpha = 0.45f) else textSecondary.copy(alpha = 0.22f),
    borderSubtle = secondary.copy(alpha = if (isDark) 0.36f else 0.28f),
    dockBackgroundTop = if (isDark) mixColors(baseBg, primary, 0.12f).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.94f),
    dockBackgroundBottom = if (isDark) shiftColor(baseBg, 0.42f).copy(alpha = 0.95f) else bgMid.copy(alpha = 0.88f),
    textPrimary = textPrimary,
    textSecondary = textSecondary,
    textMuted = textMuted,
    trackColor = if (isDark) Color.White.copy(alpha = 0.22f) else primary.copy(alpha = 0.18f),
    accentPrimary = primary,
    accentSecondary = secondary,
    accentTertiary = tertiary,
    brandTop = primary,
    brandMid = tertiary,
    brandBottom = secondary,
    dialogSurface = if (isDark) shiftColor(baseBg, 0.78f) else Color.White,
  )
}

fun glassTokensFor(
  style: AppThemeStyle,
  customPalette: CustomThemePalette = CustomThemePalette(),
): YodaGlassTokens =
  when (style) {
    AppThemeStyle.CYBERPUNK_NEON -> CyberpunkGlassTokens
    AppThemeStyle.AERO_SAPPHIRE -> AeroSapphireGlassTokens
    AppThemeStyle.EMERALD_MATRIX -> EmeraldMatrixGlassTokens
    AppThemeStyle.SUNSET_AMBER -> SunsetAmberGlassTokens
    AppThemeStyle.ARCTIC_FROST -> ArcticFrostGlassTokens
    AppThemeStyle.CUSTOM -> customGlassTokens(customPalette)
  }

fun previewSwatchColors(
  style: AppThemeStyle,
  customPalette: CustomThemePalette = CustomThemePalette(),
): List<Color> =
  when (style) {
    AppThemeStyle.CYBERPUNK_NEON -> listOf(CyberBgMid, CyberCyan, CyberMagenta)
    AppThemeStyle.AERO_SAPPHIRE -> listOf(DarkNavyBg, AeroSapphire, AeroAqua)
    AppThemeStyle.EMERALD_MATRIX -> listOf(EmeraldBgMid, EmeraldCore, EmeraldMint)
    AppThemeStyle.SUNSET_AMBER -> listOf(SunsetBgMid, SunsetOrange, SunsetGold)
    AppThemeStyle.ARCTIC_FROST -> listOf(Color(0xFFEAF5FF), Color(0xFF38BDF8), AeroSapphire)
    AppThemeStyle.CUSTOM ->
      listOf(
        Color(customPalette.backgroundArgb),
        Color(customPalette.primaryArgb),
        Color(customPalette.secondaryArgb),
      )
  }

val LocalGlassTokens = staticCompositionLocalOf { CyberpunkGlassTokens }

val BrandGradientBrush: Brush
  get() = Brush.verticalGradient(listOf(Color(0xFF00D8F5), Color(0xFF8B3DFF), CyberMagenta))

val BrandAccentHorizontalBrush: Brush
  get() = Brush.horizontalGradient(listOf(CyberMagenta, CyberViolet, CyberCyan))

private fun colorSchemeFor(tokens: YodaGlassTokens): ColorScheme {
  return if (tokens.isDark) {
    darkColorScheme(
      primary = tokens.accentPrimary,
      onPrimary = Color.White,
      primaryContainer = tokens.accentPrimary.copy(alpha = 0.24f),
      onPrimaryContainer = Color.White,
      secondary = tokens.accentSecondary,
      onSecondary = Color.White,
      secondaryContainer = tokens.accentSecondary.copy(alpha = 0.24f),
      onSecondaryContainer = Color.White,
      tertiary = tokens.accentTertiary,
      onTertiary = Color.White,
      background = tokens.backdropBottom,
      onBackground = tokens.textPrimary,
      surface = tokens.dialogSurface,
      onSurface = tokens.textPrimary,
      surfaceVariant = tokens.bgTop,
      onSurfaceVariant = tokens.textSecondary,
      outline = tokens.borderSubtle,
      error = ErrorCrimson,
      onError = Color.White,
    )
  } else {
    lightColorScheme(
      primary = tokens.accentPrimary,
      onPrimary = Color.White,
      primaryContainer = tokens.accentPrimary.copy(alpha = 0.16f),
      onPrimaryContainer = AeroDeepBlue,
      secondary = tokens.accentSecondary,
      onSecondary = Color.White,
      secondaryContainer = tokens.accentSecondary.copy(alpha = 0.16f),
      onSecondaryContainer = AeroDeepBlue,
      tertiary = tokens.accentTertiary,
      onTertiary = Color.White,
      background = tokens.backdropTop,
      onBackground = tokens.textPrimary,
      surface = tokens.dialogSurface,
      onSurface = tokens.textPrimary,
      surfaceVariant = LightSurfaceHigh,
      onSurfaceVariant = tokens.textSecondary,
      outline = tokens.borderSubtle,
      error = ErrorCrimson,
      onError = Color.White,
    )
  }
}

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
  themeStyle: AppThemeStyle = AppThemeStyle.CYBERPUNK_NEON,
  customPalette: CustomThemePalette = CustomThemePalette(),
  content: @Composable () -> Unit,
) {
  val tokens = glassTokensFor(themeStyle, customPalette)
  val colorScheme = colorSchemeFor(tokens)

  CompositionLocalProvider(LocalGlassTokens provides tokens) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = YodaSaveShapes,
      content = content,
    )
  }
}

private fun Color.toArgb(): Int =
  android.graphics.Color.argb(
    (alpha * 255f + 0.5f).toInt().coerceIn(0, 255),
    (red * 255f + 0.5f).toInt().coerceIn(0, 255),
    (green * 255f + 0.5f).toInt().coerceIn(0, 255),
    (blue * 255f + 0.5f).toInt().coerceIn(0, 255),
  )
