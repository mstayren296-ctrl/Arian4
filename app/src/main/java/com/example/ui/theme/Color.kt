package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val YoutubeRed = Color(0xFFFF0000)
val YouTubeLightSurface = Color(0xFFF9F9F9)
val YouTubeLightElevated = Color(0xFFF1F1F1)
val YouTubeLightCard = Color(0xFFFFFFFF)
val YouTubeBorder = Color(0xFFE5E5E5)
val YouTubeDarkText = Color(0xFF0F0F0F)
val YouTubeGrayText = Color(0xFF606060)

val YouTubeDarkBg = Color(0xFF0F0F0F)
val YouTubeDarkSurface = Color(0xFF181818)
val YouTubeDarkElevated = Color(0xFF272727)
val YouTubeDarkBorder = Color(0xFF333333)
val YouTubeDarkPrimaryText = Color(0xFFF1F1F1)
val YouTubeDarkSecondaryText = Color(0xFFAAAAAA)

val ObsidianVoid: Color
    @Composable get() = MaterialTheme.colorScheme.background

val ObsidianSurface: Color
    @Composable get() = MaterialTheme.colorScheme.surface

val ObsidianElevated: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant

val GlassSurface: Color
    @Composable get() = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)

val GlassSurfaceSoft: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)

val GlassBorder: Color
    @Composable get() = MaterialTheme.colorScheme.outline

val GlassBorderSubtle: Color
    @Composable get() = MaterialTheme.colorScheme.outlineVariant

val ChampagneGold = Color(0xFFCC0000)
val ChampagneGoldBright = Color(0xFFFF0000)
val AmberGlow = Color(0xFFCC0000)
val RoseSilk = Color(0xFFCC0000)
val IridescentViolet = Color(0xFFCC0000)

val DeepAmethyst: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant

val IvoryText: Color
    @Composable get() = MaterialTheme.colorScheme.onBackground

val MutedSilver: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

val DimSlate: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

val RubyError = Color(0xFFCC0000)
val EmeraldSuccess = Color(0xFF065FD4)

val LuxuryGradientBrush = Brush.linearGradient(
    colors = listOf(YoutubeRed, YoutubeRed)
)

val ShimmerGoldBrush = Brush.linearGradient(
    colors = listOf(YoutubeRed, YoutubeRed)
)

val StoryRingBrush = Brush.sweepGradient(
    colors = listOf(
        YoutubeRed,
        YoutubeRed,
        YoutubeRed,
        YoutubeRed,
        YoutubeRed
    )
)
