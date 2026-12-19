package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.ui.draw.shadow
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.rememberResolvedMediaModel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LuxuryGradientBrush
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StoryRingBrush
import com.example.ui.theme.YoutubeRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Vesper official royal blue V brand logo.
 */
@Composable
fun VesperBrandLogoMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.vesper_brand_logo),
        contentDescription = "Vesper",
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(percent = 22))
    )
}

@Composable
fun rememberSkeletonShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "vesper_skeleton_shimmer")
    val progress by transition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_sweep"
    )
    val baseColor = ObsidianElevated
    val highlightColor = GlassBorder.copy(alpha = 0.55f)
    return Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(x = progress * 600f, y = 0f),
        end = Offset(x = (progress + 0.55f) * 600f, y = 260f)
    )
}

@Composable
fun FeedSkeletonList(
    count: Int = 4,
    modifier: Modifier = Modifier
) {
    val shimmerBrush = rememberSkeletonShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        repeat(count) { index ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(shimmerBrush)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(shimmerBrush)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(shimmerBrush)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.56f)
                                .height(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(shimmerBrush)
                        )
                    }
                }
                if (index < count - 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.6.dp)
                            .background(GlassBorderSubtle)
                    )
                }
            }
        }
    }
}

@Composable
fun ShortsSkeletonPlaceholder(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shorts_skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shorts_pulse"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0D))
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 92.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = alpha * 0.25f))
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = alpha * 0.25f))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = alpha * 0.2f))
            )
        }
    }
}

@Composable
fun FrostedGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    borderBrush: Brush = Brush.linearGradient(
        listOf(GlassBorder, GlassBorder)
    ),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .clip(shape)
            .border(width = 0.8.dp, brush = borderBrush, shape = shape),
        shape = shape,
        color = GlassSurface,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp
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
        targetValue = if (isPressed && enabled) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sleek_button_scale"
    )

    val taggedModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(19.dp),
        border = BorderStroke(1.dp, if (enabled) Color.White.copy(alpha = 0.22f) else GlassBorderSubtle),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (enabled) Color(0xFF0C0C0F) else ObsidianElevated,
            disabledContainerColor = ObsidianElevated.copy(alpha = 0.7f),
            contentColor = Color.White,
            disabledContentColor = MutedSilver
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
        modifier = taggedModifier
            .scale(scale)
            .height(38.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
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
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (enabled) Color.White else MutedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
    tint: Color = YoutubeRed,
    size: Dp = 44.dp,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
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
                if (isActive) tint.copy(alpha = 0.14f) else ObsidianElevated
            )
            .border(
                width = 0.8.dp,
                color = if (isActive) tint.copy(alpha = 0.55f) else GlassBorder,
                shape = CircleShape
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isActive) tint else IvoryText,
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
                    .background(YoutubeRed.copy(alpha = 0.14f * animatedLevel))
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
fun OfficialVerifiedBadge(
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 2.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0095F6), Color(0xFF1D9BF0))
                )
            )
            .border(1.2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            .testTag("official_verified_badge"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = "Official verified account",
            tint = Color.White,
            modifier = Modifier.size(size * 0.72f)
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
    val initial = fallbackName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (hasActiveStoryRing) {
            VesperSpinningStoryRing(isViewed = isViewed)
        }

        val innerPadding = if (hasActiveStoryRing) 4.dp else 0.dp
        val resolvedAvatarModel = rememberResolvedMediaModel(avatarUrl, defaultExt = "jpg")
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clip(CircleShape)
                .background(ObsidianElevated)
                .border(0.6.dp, GlassBorder, CircleShape),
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
                        color = IvoryText,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
private fun VesperSpinningStoryRing(isViewed: Boolean) {
    val rotation = if (isViewed) {
        0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "story_ring")
        val anim by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring_rotation"
        )
        anim
    }
    val muted = MutedSilver
    val viewedBrush = remember(muted) {
        Brush.linearGradient(listOf(muted.copy(alpha = 0.45f), muted.copy(alpha = 0.25f)))
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (!isViewed) rotationZ = rotation
            }
            .border(
                width = 2.dp,
                brush = if (isViewed) viewedBrush else StoryRingBrush,
                shape = CircleShape
            )
    )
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
    val tilt = remember(triggerKey) { Animatable(-12f) }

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
                1.28f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            )
            scale.animateTo(1.02f, tween(180))
        }
        launch {
            offsetY.snapTo(20f)
            offsetY.animateTo(-44f, tween(680, easing = FastOutSlowInEasing))
        }
        launch {
            tilt.snapTo(-12f)
            tilt.animateTo(4f, spring(dampingRatio = Spring.DampingRatioLowBouncy))
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = YoutubeRed,
            modifier = Modifier
                .size(90.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                    translationY = offsetY.value
                    rotationZ = tilt.value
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
            .padding(horizontal = 20.dp, vertical = 14.dp),
        shape = RoundedCornerShape(16.dp),
        borderBrush = Brush.linearGradient(listOf(GlassBorder, GlassBorder)),
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ObsidianElevated)
                    .border(0.8.dp, GlassBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = YoutubeRed,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = IvoryText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSilver,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            ShimmeringLuxuryButton(
                text = ctaText,
                onClick = onCtaClick,
                icon = Icons.Filled.Add,
                testTag = testTag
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
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotEmpty()) {
            { Text(placeholder, color = MutedSilver.copy(alpha = 0.65f)) }
        } else null,
        singleLine = singleLine,
        maxLines = maxLines,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        isError = isError,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = YoutubeRed,
            unfocusedBorderColor = GlassBorder,
            focusedLabelColor = YoutubeRed,
            unfocusedLabelColor = MutedSilver,
            focusedTextColor = IvoryText,
            unfocusedTextColor = IvoryText,
            cursorColor = YoutubeRed,
            focusedContainerColor = ObsidianElevated.copy(alpha = 0.55f),
            unfocusedContainerColor = ObsidianElevated.copy(alpha = 0.35f)
        ),
        modifier = modifier.fillMaxWidth()
    )
}
