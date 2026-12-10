package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.rememberResolvedMediaModel
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.IridescentViolet
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LuxuryGradientBrush
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoseSilk
import com.example.ui.theme.StoryRingBrush
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FrostedGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderBrush: Brush = Brush.linearGradient(
        listOf(
            GlassBorder,
            GlassBorder
        )
    ),
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .clip(shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        shape = shape,
        color = GlassSurface,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun ShimmeringLuxuryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "luxury_button_scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "shimmer_btn")
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = -320f,
        targetValue = 960f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = ObsidianElevated.copy(alpha = 0.65f),
            contentColor = Color.White,
            disabledContentColor = MutedSilver
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = taggedModifier
            .scale(scale)
            .drawBehind {
                if (enabled) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                ChampagneGold.copy(alpha = glowPulse),
                                RoseSilk.copy(alpha = glowPulse * 0.85f),
                                IridescentViolet.copy(alpha = glowPulse * 0.65f)
                            )
                        ),
                        topLeft = Offset(-3.dp.toPx(), -2.dp.toPx()),
                        size = androidx.compose.ui.geometry.Size(
                            width = size.width + 6.dp.toPx(),
                            height = size.height + 4.dp.toPx()
                        ),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
            }
            .height(38.dp)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (enabled) 0.45f else 0.12f),
                        ChampagneGoldBright.copy(alpha = if (enabled) 0.75f else 0.20f)
                    )
                ),
                shape = RoundedCornerShape(10.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled) {
                        Brush.linearGradient(
                            colors = listOf(
                                AmberGlow,
                                ChampagneGoldBright,
                                ChampagneGold
                            ),
                            start = Offset(shimmerOffset - 260f, 0f),
                            end = Offset(shimmerOffset + 260f, 160f)
                        )
                    } else {
                        Brush.linearGradient(listOf(ObsidianElevated, ObsidianSurface))
                    },
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (enabled) Color.White else MutedSilver,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (enabled) Color.White else MutedSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun PremiumGlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    tint: Color = ChampagneGold,
    size: Dp = 44.dp,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "glass_icon_scale"
    )
    val baseMod = if (testTag != null) modifier.testTag(testTag) else modifier

    IconButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = baseMod
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(
                if (isActive) {
                    Brush.linearGradient(
                        listOf(tint.copy(alpha = 0.22f), RoseSilk.copy(alpha = 0.14f))
                    )
                } else {
                    Brush.linearGradient(listOf(ObsidianElevated, ObsidianSurface))
                }
            )
            .border(
                width = 1.dp,
                brush = if (isActive) LuxuryGradientBrush else Brush.linearGradient(listOf(GlassBorder, GlassBorder)),
                shape = CircleShape
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun AnimatedVoiceOrb(
    avatarUrl: String,
    fallbackName: String,
    speakingLevel: Float,
    isMuted: Boolean,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val animatedLevel by animateFloatAsState(
        targetValue = if (isMuted) 0f else speakingLevel.coerceIn(0f, 1f),
        animationSpec = tween(140),
        label = "voice_orb_level"
    )

    Box(
        modifier = modifier.size(size + 18.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!isMuted && animatedLevel > 0.05f) {
            Box(
                modifier = Modifier
                    .size(size + (18.dp * animatedLevel))
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        brush = LuxuryGradientBrush,
                        shape = CircleShape
                    )
                    .background(ChampagneGold.copy(alpha = 0.14f * animatedLevel))
            )
        }
        VesperAvatar(
            avatarUrl = avatarUrl,
            fallbackName = fallbackName,
            size = size,
            hasActiveStoryRing = !isMuted && animatedLevel > 0.08f
        )
    }
}

@Composable
fun VesperAvatar(
    avatarUrl: String,
    fallbackName: String,
    size: Dp = 44.dp,
    hasActiveStoryRing: Boolean = false,
    isViewed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "story_ring")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )

    val initial = fallbackName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (hasActiveStoryRing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (!isViewed) rotationZ = rotation
                    }
                    .border(
                        width = 2.5.dp,
                        brush = if (isViewed) {
                            Brush.linearGradient(listOf(MutedSilver.copy(alpha = 0.45f), MutedSilver.copy(alpha = 0.25f)))
                        } else {
                            StoryRingBrush
                        },
                        shape = CircleShape
                    )
            )
        }

        val innerPadding = if (hasActiveStoryRing) 4.dp else 0.dp
        val resolvedAvatarModel = rememberResolvedMediaModel(avatarUrl, defaultExt = "jpg")
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(ObsidianElevated, ObsidianSurface)
                    )
                )
                .border(1.dp, GlassBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (resolvedAvatarModel != null) {
                AsyncImage(
                    model = resolvedAvatarModel,
                    contentDescription = "$fallbackName avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
fun FloatingHeartBurst(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey == 0) return

    val scale = remember(triggerKey) { Animatable(0.2f) }
    val alpha = remember(triggerKey) { Animatable(0f) }
    val offsetY = remember(triggerKey) { Animatable(24f) }
    val tilt = remember(triggerKey) { Animatable(-16f) }

    LaunchedEffect(triggerKey) {
        launch {
            alpha.snapTo(0f)
            alpha.animateTo(1f, tween(120))
            delay(360)
            alpha.animateTo(0f, tween(280))
        }
        launch {
            scale.snapTo(0.25f)
            scale.animateTo(
                1.35f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            )
            scale.animateTo(1.05f, tween(180))
        }
        launch {
            offsetY.snapTo(20f)
            offsetY.animateTo(-44f, tween(680, easing = FastOutSlowInEasing))
        }
        launch {
            tilt.snapTo(-18f)
            tilt.animateTo(8f, spring(dampingRatio = Spring.DampingRatioLowBouncy))
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = RoseSilk,
            modifier = Modifier
                .size(98.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                    translationY = offsetY.value
                    rotationZ = tilt.value
                    rotationY = tilt.value * 1.4f
                }
        )
    }
}

@Composable
fun LuxuryEmptyStateCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    ctaText: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "empty_state_cta"
) {
    FrostedGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        borderBrush = Brush.linearGradient(
            listOf(
                GlassBorder,
                ChampagneGold.copy(alpha = 0.28f)
            )
        ),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(ObsidianElevated)
                    .border(1.5.dp, LuxuryGradientBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = IvoryText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            ShimmeringLuxuryButton(
                text = ctaText,
                onClick = onCtaClick,
                icon = Icons.Filled.Add,
                testTag = testTag,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun VesperTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    maxLines: Int = 1,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotEmpty()) {
            { Text(placeholder, color = MutedSilver.copy(alpha = 0.6f)) }
        } else null,
        singleLine = singleLine,
        maxLines = maxLines,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        isError = isError,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ChampagneGold,
            unfocusedBorderColor = GlassBorder,
            focusedLabelColor = ChampagneGold,
            unfocusedLabelColor = MutedSilver,
            focusedTextColor = IvoryText,
            unfocusedTextColor = IvoryText,
            cursorColor = ChampagneGold,
            focusedContainerColor = ObsidianElevated.copy(alpha = 0.72f),
            unfocusedContainerColor = ObsidianElevated.copy(alpha = 0.48f)
        ),
        modifier = modifier.fillMaxWidth()
    )
}
