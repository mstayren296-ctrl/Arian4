package com.example.ui.reels

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PostItem
import com.example.data.UiState
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.FloatingHeartBurst
import com.example.ui.components.LuxuryEmptyStateCard
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseSilk
import com.example.ui.theme.RubyError

@Composable
fun ReelsScreen(
    reelsState: UiState<List<PostItem>>,
    currentUserId: String,
    hasMorePosts: Boolean,
    followingUserIds: Set<String> = emptySet(),
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onLoadMorePosts: () -> Unit,
    onToggleFollow: (String) -> Unit = {},
    onLikeReel: (PostItem, Boolean?) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    onOpenUploadReel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        when (reelsState) {
            is UiState.Loading -> {
                CircularProgressIndicator(
                    color = ChampagneGold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is UiState.Error -> {
                Text(
                    text = reelsState.message,
                    color = RubyError,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )
            }
            is UiState.Success -> {
                val reels = reelsState.data
                if (reels.isEmpty()) {
                    LuxuryEmptyStateCard(
                        title = stringResource(R.string.empty_reels_title),
                        subtitle = stringResource(R.string.empty_reels_subtitle),
                        icon = Icons.Outlined.MovieFilter,
                        ctaText = "Upload First Reel",
                        onCtaClick = onOpenUploadReel,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .widthIn(max = 520.dp),
                        testTag = "reels_empty_upload_cta"
                    )
                } else {
                    val pagerState = rememberPagerState(pageCount = { reels.size })
                    LaunchedEffect(pagerState.currentPage, reels.size, hasMorePosts) {
                        if (hasMorePosts && pagerState.currentPage >= reels.size - 2) {
                            onLoadMorePosts()
                        }
                    }

                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = 0,
                        key = { idx -> reels[idx].resolvedPostId.ifBlank { idx.toString() } },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("reels_vertical_pager")
                    ) { page ->
                        val reel = reels[page]
                        val isActive = pagerState.currentPage == page
                        ReelPageItem(
                            reel = reel,
                            currentUserId = currentUserId,
                            followingUserIds = followingUserIds,
                            onToggleFollow = onToggleFollow,
                            isActive = isActive,
                            isMuted = isMuted,
                            onToggleMute = onToggleMute,
                            onDoubleTapLike = { onLikeReel(reel, true) },
                            onToggleLike = { onLikeReel(reel, null) },
                            onOpenComments = { onOpenComments(reel) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReelPageItem(
    reel: PostItem,
    currentUserId: String,
    followingUserIds: Set<String>,
    onToggleFollow: (String) -> Unit,
    isActive: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit
) {
    val isLiked = reel.likedBy.contains(currentUserId)
    val mediaType = reel.resolvedMediaType
    val mediaRef = reel.resolvedMediaRef
    val thumbRef = reel.resolvedThumbRef
    var burstTrigger by remember { mutableIntStateOf(0) }
    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.2f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "reel_like_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .pointerInput(reel.resolvedPostId) {
                detectTapGestures(
                    onDoubleTap = {
                        burstTrigger += 1
                        onDoubleTapLike()
                    }
                )
            }
    ) {
        if (mediaType == "video") {
            if (isActive) {
                VesperVideoPlayer(
                    videoUrl = mediaRef,
                    isActive = true,
                    isMuted = isMuted,
                    onToggleMute = null,
                    showControls = false,
                    cropToFill = true,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val posterModel = rememberResolvedMediaModel(thumbRef, defaultExt = "jpg")
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (posterModel != null) {
                        AsyncImage(
                            model = posterModel,
                            contentDescription = reel.caption,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = ChampagneGold.copy(alpha = 0.7f),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
        } else {
            val photoModel = rememberResolvedMediaModel(mediaRef, defaultExt = "jpg")
            AsyncImage(
                model = photoModel,
                contentDescription = reel.caption,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Bottom Cinematic Gradient Scrim
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.88f))
                    )
                )
        )

        FloatingHeartBurst(
            triggerKey = burstTrigger,
            modifier = Modifier.align(Alignment.Center)
        )

        // Right Floating Rail: Like, Comment, Sound
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable(onClick = onToggleLike)
                    .testTag("reel_like_button_${reel.resolvedPostId}")
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ObsidianElevated.copy(alpha = 0.65f))
                        .border(1.dp, GlassBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like reel",
                        tint = if (isLiked) RoseSilk else IvoryText,
                        modifier = Modifier
                            .size(26.dp)
                            .scale(likeScale)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = reel.likesCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = IvoryText
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable(onClick = onOpenComments)
                    .testTag("reel_comment_button_${reel.resolvedPostId}")
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ObsidianElevated.copy(alpha = 0.65f))
                        .border(1.dp, GlassBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = IvoryText,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = reel.commentsCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = IvoryText
                )
            }

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ObsidianElevated.copy(alpha = 0.65f))
                    .border(1.dp, GlassBorder, CircleShape)
                    .testTag("reel_mute_button")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute reel" else "Mute reel",
                    tint = if (isMuted) IvoryText else ChampagneGold
                )
            }
        }

        // Bottom-Start Creator Attribution & Caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.76f)
                .padding(start = 18.dp, bottom = 104.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VesperAvatar(
                    avatarUrl = reel.userAvatarUrl,
                    fallbackName = reel.username,
                    size = 42.dp
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = reel.userFullName.ifBlank { reel.username },
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "@${reel.username}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                }
                if (reel.userId.isNotBlank() && reel.userId != currentUserId) {
                    Spacer(Modifier.width(10.dp))
                    val isSubscribed = followingUserIds.contains(reel.userId)
                    Surface(
                        color = if (isSubscribed) ObsidianElevated.copy(alpha = 0.85f) else Color(0xFFCC0000),
                        shape = RoundedCornerShape(14.dp),
                        border = if (isSubscribed) BorderStroke(1.dp, GlassBorder) else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleFollow(reel.userId) }
                            .testTag("reel_subscribe_button_${reel.resolvedPostId}")
                    ) {
                        Text(
                            text = if (isSubscribed) "Subscribed" else "Subscribe",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSubscribed) MutedSilver else Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            if (reel.caption.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = reel.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText
                )
            }
        }
    }
}
