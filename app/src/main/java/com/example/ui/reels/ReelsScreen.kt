package com.example.ui.reels

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed

@Composable
fun ReelsScreen(
    reelsState: UiState<List<PostItem>>,
    currentUserId: String,
    hasMorePosts: Boolean,
    followingUserIds: Set<String> = emptySet(),
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onLoadMorePosts: () -> Unit,
    onRefreshReels: () -> Unit,
    onPrebufferAround: (List<PostItem>, Int) -> Unit,
    onToggleFollow: (String) -> Unit = {},
    onOpenCreatorChannel: (PostItem) -> Unit = {},
    onLikeReel: (PostItem, Boolean?) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    onDeleteReel: (PostItem) -> Unit = {},
    onOpenUploadReel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when (reelsState) {
            is UiState.Loading -> {
                CircularProgressIndicator(
                    color = YoutubeRed,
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
                val reels = reelsState.data.filter { it.isVisibleTo(currentUserId) }
                if (reels.isEmpty()) {
                    LuxuryEmptyStateCard(
                        title = stringResource(R.string.empty_reels_title),
                        subtitle = stringResource(R.string.empty_reels_subtitle),
                        icon = Icons.Outlined.MovieFilter,
                        ctaText = "Upload First Short (9:16)",
                        onCtaClick = onOpenUploadReel,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .widthIn(max = 520.dp),
                        testTag = "reels_empty_upload_cta"
                    )
                } else {
                    val pagerState = rememberPagerState(pageCount = { reels.size })
                    LaunchedEffect(pagerState.currentPage, reels.size, hasMorePosts) {
                        onPrebufferAround(reels, pagerState.currentPage)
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
                            onOpenCreatorChannel = { onOpenCreatorChannel(reel) },
                            isActive = isActive,
                            isMuted = isMuted,
                            onToggleMute = onToggleMute,
                            onRefresh = onRefreshReels,
                            onDoubleTapLike = { onLikeReel(reel, true) },
                            onToggleLike = { onLikeReel(reel, null) },
                            onOpenComments = { onOpenComments(reel) },
                            onDelete = { onDeleteReel(reel) }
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
    onOpenCreatorChannel: () -> Unit,
    isActive: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onRefresh: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onDelete: () -> Unit
) {
    val isLiked = reel.likedBy.contains(currentUserId)
    val isOwner = reel.resolvedAuthorId == currentUserId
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
            .background(Color.Black)
            .pointerInput(reel.resolvedPostId) {
                detectTapGestures(
                    onDoubleTap = {
                        burstTrigger += 1
                        onDoubleTapLike()
                    }
                )
            }
    ) {
        // Strict 9:16 vertical frame centered smoothly on phones and tablets
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxSize()
                .aspectRatio(9f / 16f, matchHeightConstraintsFirst = true)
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
                        allowBackgroundAudio = false,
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
                                contentDescription = reel.resolvedTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            } else {
                val photoModel = rememberResolvedMediaModel(mediaRef, defaultExt = "jpg")
                AsyncImage(
                    model = photoModel,
                    contentDescription = reel.resolvedTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top Refresh Button
        IconButton(
            onClick = onRefresh,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 12.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .testTag("reels_refresh_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = "Refresh Shorts",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        // Bottom Cinematic Scrim
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                    )
                )
        )

        FloatingHeartBurst(
            triggerKey = burstTrigger,
            modifier = Modifier.align(Alignment.Center)
        )

        // Compact Right Rail: Like, Comment, Mute, Delete (for owner)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable(onClick = onToggleLike)
                    .testTag("reel_like_button_${reel.resolvedPostId}")
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like Short",
                        tint = if (isLiked) YoutubeRed else Color.White,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(likeScale)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = reel.likesCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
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
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = reel.commentsCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .testTag("reel_mute_button")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            if (isOwner) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(RubyError.copy(alpha = 0.78f))
                        .testTag("reel_delete_button_${reel.resolvedPostId}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete Short",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Bottom-Start Creator Attribution & Title/Caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.76f)
                .padding(start = 16.dp, bottom = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onOpenCreatorChannel)
            ) {
                VesperAvatar(
                    avatarUrl = reel.userAvatarUrl,
                    fallbackName = reel.username,
                    size = 38.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = reel.userFullName.ifBlank { reel.username },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${reel.username}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1
                    )
                }
                if (!isOwner && reel.resolvedAuthorId.isNotBlank()) {
                    Spacer(Modifier.width(10.dp))
                    val isSubscribed = followingUserIds.contains(reel.resolvedAuthorId)
                    Surface(
                        color = if (isSubscribed) Color.White.copy(alpha = 0.2f) else YoutubeRed,
                        shape = RoundedCornerShape(14.dp),
                        border = if (isSubscribed) BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)) else null,
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleFollow(reel.resolvedAuthorId) }
                            .testTag("reel_subscribe_button_${reel.resolvedPostId}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = if (isSubscribed) "Subscribed" else "Subscribe",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
            val displayTitle = reel.resolvedTitle.ifBlank { reel.caption }
            if (displayTitle.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
