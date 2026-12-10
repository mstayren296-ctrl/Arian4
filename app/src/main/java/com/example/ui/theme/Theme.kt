package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VesperLightColorScheme = lightColorScheme(
    primary = YoutubeRed,
    onPrimary = Color.White,
    primaryContainer = YouTubeLightSurface,
    onPrimaryContainer = YouTubeDarkText,
    secondary = YoutubeRed,
    onSecondary = Color.White,
    secondaryContainer = YouTubeLightSurface,
    onSecondaryContainer = YouTubeDarkText,
    tertiary = YoutubeRed,
    onTertiary = Color.White,
    background = Color.White,
    onBackground = YouTubeDarkText,
    surface = Color.White,
    onSurface = YouTubeDarkText,
    surfaceVariant = YouTubeLightSurface,
    onSurfaceVariant = YouTubeGrayText,
    outline = YouTubeBorder,
    outlineVariant = YouTubeBorder,
    error = YoutubeRed,
    onError = Color.White
)

val VesperShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun VesperTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VesperLightColorScheme,
        typography = VesperTypography,
        shapes = VesperShapes,
        content = content
    )
}
