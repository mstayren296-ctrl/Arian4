package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val YoutubeRed = Color(0xFFFF0033)
val YouTubeLightSurface = Color(0xFFF8F8F8)
val YouTubeLightElevated = Color(0xFFF1F1F1)
val YouTubeLightCard = Color(0xFFFFFFFF)
val YouTubeBorder = Color(0xFFE5E5E5)
val YouTubeDarkText = Color(0xFF0F0F0F)
val YouTubeGrayText = Color(0xFF606060)

val YouTubeDarkBg = Color(0xFF0F0F0F)
val YouTubeDarkSurface = Color(0xFF181818)
val YouTubeDarkElevated = Color(0xFF272727)
val YouTubeDarkBorder = Color(0xFF2E2E2E)
val YouTubeDarkPrimaryText = Color(0xFFF1F1F1)
val YouTubeDarkSecondaryText = Color(0xFFAAAAAA)

val ObsidianVoid: Color
    @Composable get() = MaterialTheme.colorScheme.background

val ObsidianSurface: Color
    @Composable get() = MaterialTheme.colorScheme.surface

val ObsidianElevated: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant

val GlassSurface: Color
    @Composable get() = MaterialTheme.colorScheme.surface

val GlassSurfaceSoft: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)

val GlassBorder: Color
    @Composable get() = MaterialTheme.colorScheme.outline

val GlassBorderSubtle: Color
    @Composable get() = MaterialTheme.colorScheme.outlineVariant

val ChampagneGold = Color(0xFFFF0033)
val ChampagneGoldBright = Color(0xFFFF1A47)
val AmberGlow = Color(0xFFD90429)
val RoseSilk = Color(0xFFFF0033)
val IridescentViolet = Color(0xFFD90429)

val DeepAmethyst: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant

val IvoryText: Color
    @Composable get() = MaterialTheme.colorScheme.onBackground

val MutedSilver: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

val DimSlate: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

val RubyError = Color(0xFFD92D20)
val EmeraldSuccess = Color(0xFF065FD4)

val LuxuryGradientBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFF1A47), Color(0xFFD90429))
)

val ShimmerGoldBrush = Brush.linearGradient(
    colors = listOf(YoutubeRed, Color(0xFFD90429))
)

val StoryRingBrush = Brush.sweepGradient(
    colors = listOf(
        YoutubeRed,
        Color(0xFFFF1A47),
        Color(0xFFD90429),
        YoutubeRed
    )
)
