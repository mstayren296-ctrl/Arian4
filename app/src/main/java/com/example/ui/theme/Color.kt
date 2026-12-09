package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val ObsidianVoid = Color(0xFF06060A)
val ObsidianSurface = Color(0xFF0E0E15)
val ObsidianElevated = Color(0xFF151520)
val GlassSurface = Color(0xCC171724)
val GlassSurfaceSoft = Color(0x991E1E2E)
val GlassBorder = Color(0x33FFFFFF)
val GlassBorderSubtle = Color(0x1AFFFFFF)

val ChampagneGold = Color(0xFFE6C88A)
val ChampagneGoldBright = Color(0xFFF6DFB0)
val AmberGlow = Color(0xFFD4A359)
val RoseSilk = Color(0xFFE86A92)
val IridescentViolet = Color(0xFF8C5CE6)
val DeepAmethyst = Color(0xFF4C2B85)

val IvoryText = Color(0xFFF6F4F0)
val MutedSilver = Color(0xFFA0A0B2)
val DimSlate = Color(0xFF646478)

val RubyError = Color(0xFFFF5C77)
val EmeraldSuccess = Color(0xFF4ADE80)

val LuxuryGradientBrush = Brush.linearGradient(
    colors = listOf(ChampagneGold, RoseSilk, IridescentViolet)
)

val ShimmerGoldBrush = Brush.linearGradient(
    colors = listOf(AmberGlow, ChampagneGoldBright, RoseSilk)
)

val StoryRingBrush = Brush.sweepGradient(
    colors = listOf(
        ChampagneGold,
        RoseSilk,
        IridescentViolet,
        ChampagneGoldBright,
        ChampagneGold
    )
)
