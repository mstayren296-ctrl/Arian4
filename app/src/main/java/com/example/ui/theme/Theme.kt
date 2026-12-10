package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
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
    secondaryContainer = YouTubeLightElevated,
    onSecondaryContainer = YouTubeDarkText,
    tertiary = YoutubeRed,
    onTertiary = Color.White,
    background = Color.White,
    onBackground = YouTubeDarkText,
    surface = YouTubeLightCard,
    onSurface = YouTubeDarkText,
    surfaceVariant = YouTubeLightElevated,
    onSurfaceVariant = YouTubeGrayText,
    outline = YouTubeBorder,
    outlineVariant = Color(0xFFEFEFEF),
    error = YoutubeRed,
    onError = Color.White
)

private val VesperDarkColorScheme = darkColorScheme(
    primary = YoutubeRed,
    onPrimary = Color.White,
    primaryContainer = YouTubeDarkElevated,
    onPrimaryContainer = YouTubeDarkPrimaryText,
    secondary = YoutubeRed,
    onSecondary = Color.White,
    secondaryContainer = YouTubeDarkElevated,
    onSecondaryContainer = YouTubeDarkPrimaryText,
    tertiary = YoutubeRed,
    onTertiary = Color.White,
    background = YouTubeDarkBg,
    onBackground = YouTubeDarkPrimaryText,
    surface = YouTubeDarkSurface,
    onSurface = YouTubeDarkPrimaryText,
    surfaceVariant = YouTubeDarkElevated,
    onSurfaceVariant = YouTubeDarkSecondaryText,
    outline = YouTubeDarkBorder,
    outlineVariant = Color(0xFF282828),
    error = Color(0xFFFF4E45),
    onError = Color.Black
)

val VesperShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun VesperTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) VesperDarkColorScheme else VesperLightColorScheme,
        typography = VesperTypography,
        shapes = VesperShapes,
        content = content
    )
}
