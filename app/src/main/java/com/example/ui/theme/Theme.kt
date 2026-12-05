package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val YodaSaveColorScheme =
  darkColorScheme(
    primary = Color.White,
    onPrimary = ObsidianBg,
    primaryContainer = Color(0x26FFFFFF),
    onPrimaryContainer = Color.White,
    secondary = PrismCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = Color(0x265AC8FA),
    onSecondaryContainer = PrismCyan,
    tertiary = PrismViolet,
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

private val YodaSaveShapes =
  Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(30.dp),
  )

@Composable
fun YodaSaveTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = YodaSaveColorScheme,
    typography = Typography,
    shapes = YodaSaveShapes,
    content = content,
  )
}
