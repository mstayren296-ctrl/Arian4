package com.example.ui.feed

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.data.StoryItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.FloatingHeartBurst
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.LuxuryEmptyStateCard
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed
import kotlin.math.abs

private val FEED_FILTERS = listOf("All", "Videos", "Shorts", "Vlog", "Music", "Gaming", "Tech", "Comedy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    currentUser: UserProfile?,
    currentUserId: String,
    storiesState: UiState<List<StoryItem>>,
    postsState: UiState<List<PostItem>>,
    isRefreshing: Boolean,
    isLoadingMorePosts: Boolean,
    hasMorePosts: Boolean,
    followingUserIds: Set<String> = emptySet(),
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onLoadMorePosts: () -> Unit,
    onRefreshFeed: () -> Unit,
    onPrebufferAround: (List<PostItem>, Int) -> Unit,
    onToggleFollow: (String) -> Unit = {},
    onOpenUploadForStory: () -> Unit,
    onOpenUploadForPost: () -> Unit,
    onOpenStoryViewer: (Int) -> Unit,
    onOpenWatchPost: (PostItem) -> Unit,
    onOpenCreatorChannel: (PostItem) -> Unit,
    onLikePost: (PostItem, Boolean?) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    onDeletePost: (PostItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var selectedFilter by remember { mutableStateOf("All") }

    val loadedPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val filteredPosts = remember(loadedPosts, selectedFilter, currentUserId) {
        val visible = loadedPosts.filter { it.isVisibleTo(currentUserId) }
        when (selectedFilter) {
            "All" -> visible
            "Videos" -> visible.filter { it.resolvedMediaType == "video" && !it.isReel }
            "Shorts" -> visible.filter { it.isReel || it.aspectRatio < 1f }
            else -> visible.filter { it.category.equals(selectedFilter, ignoreCase = true) }
        }
    }

    // Offset by 2 because item 0 = StoriesBar and item 1 = FilterChips
    val focusedPostIndex by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo
                .filter { it.index >= 2 }
                .minByOrNull { item ->
                    val itemCenter = item.offset + (item.size / 2)
                    abs(itemCenter - viewportCenter)
                }
                ?.let { it.index - 2 }
                ?: -1
        }
    }

    val lastVisiblePostIndex by remember {
        derivedStateOf {
            (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) - 2
        }
    }

    LaunchedEffect(focusedPostIndex, filteredPosts.size) {
        if (focusedPostIndex >= 0 && filteredPosts.isNotEmpty()) {
            onPrebufferAround(filteredPosts, focusedPostIndex)
        }
    }

    LaunchedEffect(lastVisiblePostIndex, filteredPosts.size, hasMorePosts, isLoadingMorePosts) {
        if (filteredPosts.isNotEmpty() &&
            hasMorePosts &&
            !isLoadingMorePosts &&
            lastVisiblePostIndex >= filteredPosts.size - 2
        ) {
            onLoadMorePosts()
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefreshFeed,
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "stories_bar_section") {
                val activeStories = (storiesState as? UiState.Success)?.data.orEmpty()
                StoriesBar(
                    stories = activeStories,
                    currentUser = currentUser,
                    currentUserId = currentUserId,
                    onAddStoryClick = onOpenUploadForStory,
                    onStoryClick = onOpenStoryViewer
                )
            }

            item(key = "feed_filter_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FEED_FILTERS.forEach { filter ->
                        val active = selectedFilter == filter
                        Surface(
                            color = if (active) IvoryText else ObsidianElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = if (!active) BorderStroke(1.dp, GlassBorder) else null,
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedFilter = filter }
                                .testTag("feed_filter_${filter.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = filter,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) Color.White else IvoryText
                                )
                            }
                        }
                    }
                }
            }

            when (postsState) {
                is UiState.Loading -> {
                    item(key = "feed_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = YoutubeRed)
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "feed_error") {
                        FrostedGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = postsState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RubyError
                                )
                                Surface(
                                    color = YoutubeRed,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onRefreshFeed)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Retry", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    if (filteredPosts.isEmpty()) {
                        item(key = "feed_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LuxuryEmptyStateCard(
                                    title = if (selectedFilter == "All") stringResource(R.string.empty_feed_title) else "No $selectedFilter videos yet",
                                    subtitle = stringResource(R.string.empty_feed_subtitle),
                                    icon = Icons.Outlined.MovieCreation,
                                    ctaText = "Upload Video",
                                    onCtaClick = onOpenUploadForPost,
                                    modifier = Modifier.widthIn(max = 520.dp),
                                    testTag = "feed_empty_upload_cta"
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = filteredPosts,
                            key = { _, post -> post.resolvedPostId.ifBlank { post.resolvedMediaRef } }
                        ) { index, post ->
                            val isSingleFocusedVideo = focusedPostIndex == index
                            YouTubeFeedVideoCard(
                                post = post,
                                currentUserId = currentUserId,
                                followingUserIds = followingUserIds,
                                isActiveVideo = isSingleFocusedVideo,
                                isMuted = isMuted,
                                onToggleMute = onToggleMute,
                                onToggleFollow = onToggleFollow,
                                onOpenWatch = { onOpenWatchPost(post) },
                                onOpenChannel = { onOpenCreatorChannel(post) },
                                onDoubleTapLike = { onLikePost(post, true) },
                                onToggleLike = { onLikePost(post, null) },
                                onOpenComments = { onOpenComments(post) },
                                onDelete = { onDeletePost(post) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("feed_post_card_$index")
                            )
                            HorizontalDivider(color = GlassBorder, thickness = 0.6.dp)
                        }

                        if (isLoadingMorePosts) {
                            item(key = "feed_pagination_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = YoutubeRed,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeFeedVideoCard(
    post: PostItem,
    currentUserId: String,
    followingUserIds: Set<String>,
    isActiveVideo: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onToggleFollow: (String) -> Unit,
    onOpenWatch: () -> Unit,
    onOpenChannel: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiked = post.likedBy.contains(currentUserId)
    val isOwner = post.resolvedAuthorId == currentUserId
    val mediaType = post.resolvedMediaType
    val mediaRef = post.resolvedMediaRef
    val thumbRef = post.resolvedThumbRef
    var burstTrigger by remember { mutableIntStateOf(0) }

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.16f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "feed_like_scale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianVoid)
            .clickable(onClick = onOpenWatch)
    ) {
        // Full-Width Edge-to-Edge 16:9 YouTube Player / Thumbnail Canvas
        val cardRatio = if (post.isReel && mediaType != "video") 4f / 5f else 16f / 9f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(cardRatio)
                .background(Color.Black)
                .pointerInput(post.resolvedPostId) {
                    detectTapGestures(
                        onTap = { onOpenWatch() },
                        onDoubleTap = {
                            burstTrigger += 1
                            onDoubleTapLike()
                        }
                    )
                }
        ) {
            if (mediaType == "video") {
                if (isActiveVideo) {
                    VesperVideoPlayer(
                        videoUrl = mediaRef,
                        isActive = true,
                        isMuted = isMuted,
                        onToggleMute = onToggleMute,
                        showControls = true,
                        cropToFill = false,
                        allowBackgroundAudio = false,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val posterModel = rememberResolvedMediaModel(thumbRef, defaultExt = "jpg")
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF1F1F24), Color(0xFF0E0E10))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (posterModel != null) {
                            AsyncImage(
                                model = posterModel,
                                contentDescription = post.resolvedTitle.ifBlank { "Video thumbnail" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Watch video",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            } else {
                val photoModel = rememberResolvedMediaModel(mediaRef, defaultExt = "jpg")
                AsyncImage(
                    model = photoModel,
                    contentDescription = post.resolvedTitle.ifBlank { "Post media" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Bottom-End Duration / Short Badge
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (post.isReel) {
                    Surface(
                        color = YoutubeRed,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "SHORTS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (post.durationSec > 0) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        val mins = post.durationSec / 60
                        val secs = post.durationSec % 60
                        Text(
                            text = "%d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            FloatingHeartBurst(
                triggerKey = burstTrigger,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // YouTube Metadata Row: Avatar + Title + Views + Subscribe / Delete
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            VesperAvatar(
                avatarUrl = post.userAvatarUrl,
                fallbackName = post.username.ifBlank { post.userFullName },
                size = 38.dp,
                modifier = Modifier.clickable(onClick = onOpenChannel)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.resolvedTitle.ifBlank { post.caption.ifBlank { "Untitled Video" } },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = IvoryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${post.userFullName.ifBlank { post.username }} • ${formatFeedCount(post.viewsCount)} views • ${post.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onOpenChannel)
                )
            }

            if (!isOwner && post.resolvedAuthorId.isNotBlank()) {
                val isSubscribed = followingUserIds.contains(post.resolvedAuthorId)
                Spacer(Modifier.width(6.dp))
                Surface(
                    color = if (isSubscribed) ObsidianElevated else YoutubeRed,
                    shape = RoundedCornerShape(14.dp),
                    border = if (isSubscribed) BorderStroke(1.dp, GlassBorder) else null,
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onToggleFollow(post.resolvedAuthorId) }
                        .testTag("post_subscribe_button_${post.resolvedPostId}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = if (isSubscribed) "Subscribed" else "Subscribe",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSubscribed) MutedSilver else Color.White
                        )
                    }
                }
            } else if (isOwner) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("feed_delete_post_${post.resolvedPostId}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete video",
                        tint = RubyError,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Compact Engagement Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 60.dp, end = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleLike)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("like_button_${post.resolvedPostId}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isLiked) "Unlike video" else "Like video",
                    tint = if (isLiked) YoutubeRed else MutedSilver,
                    modifier = Modifier
                        .size(18.dp)
                        .scale(likeScale)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = formatFeedCount(post.likesCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isLiked) YoutubeRed else MutedSilver
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenComments)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("comment_button_${post.resolvedPostId}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Comments",
                    tint = MutedSilver,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = formatFeedCount(post.commentsCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSilver
                )
            }
        }
    }
}

private fun formatFeedCount(count: Long): String {
    return when {
        count >= 1_000_000L -> "${"%.1f".format(count / 1_000_000.0)}M"
        count >= 1_000L -> "${"%.1f".format(count / 1_000.0)}K"
        else -> count.toString()
    }
}
