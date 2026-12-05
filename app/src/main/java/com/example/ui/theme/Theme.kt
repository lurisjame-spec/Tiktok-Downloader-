package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val YodaSaveColorScheme =
  darkColorScheme(
    primary = PrismCyan,
    onPrimary = ObsidianBg,
    primaryContainer = Color(0xFF0E3A46),
    onPrimaryContainer = PrismCyan,
    secondary = PrismCoral,
    onSecondary = TextPrimary,
    secondaryContainer = Color(0xFF421527),
    onSecondaryContainer = Color(0xFFFFB2C2),
    tertiary = PrismViolet,
    onTertiary = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderSubtle,
    error = ErrorCrimson,
    onError = TextPrimary,
  )

private val YodaSaveShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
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
