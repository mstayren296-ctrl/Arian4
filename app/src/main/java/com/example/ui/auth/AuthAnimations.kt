package com.example.ui.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.VesperBrandLogoMark
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed

/**
 * GPU-cached ambient backdrop for AuthScreen.
 * Uses drawWithCache so radial gradient shaders are allocated only when canvas size changes,
 * maintaining 60fps+ with zero per-frame allocations or layout invalidations.
 */
@Composable
fun AuthAmbientBackdrop(modifier: Modifier = Modifier) {
    val accentGlow = YoutubeRed
    val baseVoid = ObsidianVoid

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseVoid)
            .drawWithCache {
                val topCrimsonBrush = Brush.radialGradient(
                    colors = listOf(
                        accentGlow.copy(alpha = 0.15f),
                        accentGlow.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.12f),
                    radius = maxOf(size.width, size.height) * 0.58f
                )
                val bottomAccentBrush = Brush.radialGradient(
                    colors = listOf(
                        accentGlow.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.88f),
                    radius = maxOf(size.width, size.height) * 0.45f
                )
                onDrawBehind {
                    drawRect(brush = topCrimsonBrush)
                    drawRect(brush = bottomAccentBrush)
                }
            }
    )
}

/**
 * One-shot GPU-layer entrance animation (fade + slight upward glide) with zero idle overhead.
 */
@Composable
fun Modifier.authStaggeredEntrance(
    delayMillis: Int = 0,
    initialOffsetDp: Float = 18f
): Modifier {
    val density = LocalDensity.current
    val initialPx = remember(density, initialOffsetDp) { with(density) { initialOffsetDp.dp.toPx() } }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(delayMillis) {
        if (delayMillis > 0) kotlinx.coroutines.delay(delayMillis.toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
        )
    }

    return this.graphicsLayer {
        val t = progress.value
        alpha = t
        translationY = initialPx * (1f - t)
    }
}

/**
 * Crisp horizontal spring shake via graphicsLayer whenever errorKey changes to a non-null value.
 */
@Composable
fun Modifier.authErrorShake(errorKey: String?): Modifier {
    val density = LocalDensity.current
    val offsetX = remember { Animatable(0f) }

    LaunchedEffect(errorKey) {
        if (!errorKey.isNullOrBlank()) {
            val amplitude = with(density) { 8.dp.toPx() }
            offsetX.snapTo(0f)
            val keyframes = listOf(-1f, 0.85f, -0.6f, 0.35f, 0f)
            keyframes.forEach { factor ->
                offsetX.animateTo(
                    targetValue = amplitude * factor,
                    animationSpec = tween(durationMillis = 45, easing = LinearEasing)
                )
            }
        }
    }

    return this.graphicsLayer {
        translationX = offsetX.value
    }
}

/**
 * Hero app logo presentation with subtle GPU-driven breathing aura behind the glossy V icon.
 */
@Composable
fun AuthHeroLogoSpotlight(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "hero_logo_aura")
    val haloScale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )
    val haloAlpha by transition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_alpha"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(72.dp)
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .graphicsLayer {
                    scaleX = haloScale
                    scaleY = haloScale
                    alpha = haloAlpha
                }
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.radialGradient(
                        listOf(YoutubeRed.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            shadowElevation = 10.dp,
            modifier = Modifier.size(56.dp)
        ) {
            VesperBrandLogoMark(modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * Sliding segmented pill switcher between Sign In and Create Account.
 * Animates the pill position using smooth spring physics without rebuilding layouts.
 */
@Composable
fun AuthAnimatedSegmentedTabs(
    isSignUpMode: Boolean,
    signInLabel: String,
    signUpLabel: String,
    onSelectMode: (isSignUp: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianElevated)
            .border(0.6.dp, GlassBorder, RoundedCornerShape(14.dp))
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / 2f
        val pillOffset by animateDpAsState(
            targetValue = if (isSignUpMode) segmentWidth else 0.dp,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "auth_tab_pill_offset"
        )

        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.7.dp, GlassBorder),
            shadowElevation = 2.dp,
            modifier = Modifier
                .offset(x = pillOffset)
                .width(segmentWidth)
                .fillMaxHeight()
        ) {}

        Row(modifier = Modifier.fillMaxSize()) {
            SegmentedTabLabel(
                label = signInLabel,
                selected = !isSignUpMode,
                onClick = { onSelectMode(false) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("auth_mode_signin")
            )
            SegmentedTabLabel(
                label = signUpLabel,
                selected = isSignUpMode,
                onClick = { onSelectMode(true) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("auth_mode_signup")
            )
        }
    }
}

@Composable
private fun SegmentedTabLabel(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor by animateColorAsState(
        targetValue = if (selected) IvoryText else MutedSilver,
        animationSpec = tween(durationMillis = 180),
        label = "tab_label_color"
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.1.sp
            ),
            color = textColor,
            maxLines = 1
        )
    }
}

/**
 * Real-time animated password strength indicator shown during account creation.
 */
@Composable
fun AnimatedPasswordStrengthMeter(
    password: String,
    modifier: Modifier = Modifier
) {
    val score = remember(password) {
        var pts = 0
        if (password.length >= 6) pts++
        if (password.length >= 9) pts++
        if (password.any { it.isDigit() } && password.any { it.isLetter() }) pts++
        if (password.any { !it.isLetterOrDigit() }) pts++
        pts.coerceIn(0, 4)
    }
    val (label, targetColor) = when {
        password.length < 6 -> "Too short (min 6 chars)" to RubyError
        score <= 1 -> "Weak" to RubyError
        score == 2 -> "Fair" to Color(0xFFF59E0B)
        score == 3 -> "Good" to Color(0xFF38BDF8)
        else -> "Strong" to EmeraldSuccess
    }
    val animatedFill by animateFloatAsState(
        targetValue = (score.coerceAtLeast(1) / 4f),
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "pwd_fill"
    )
    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 220),
        label = "pwd_color"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(ObsidianElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFill)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(animatedColor)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Password strength",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSilver
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = animatedColor
            )
        }
    }
}

/**
 * Reusable press-scale modifier using GPU graphicsLayer for tactile feedback without layout relayout.
 */
@Composable
fun Modifier.authPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.975f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "auth_press_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun AuthFeaturePillStrip(modifier: Modifier = Modifier) {
    val tags = remember { listOf("4K Video", "Shorts", "Live Lounge") }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tags.forEach { tag ->
            Surface(
                color = ObsidianElevated.copy(alpha = 0.72f),
                shape = CircleShape,
                border = BorderStroke(0.6.dp, GlassBorder)
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MutedSilver,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
