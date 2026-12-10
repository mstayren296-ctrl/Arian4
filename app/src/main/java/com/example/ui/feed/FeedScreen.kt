package com.example.ui.feed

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import com.example.data.StoryItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.FloatingHeartBurst
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.LuxuryEmptyStateCard
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LuxuryGradientBrush
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseSilk
import com.example.ui.theme.RubyError
import kotlin.math.abs

@Composable
fun FeedScreen(
    currentUser: UserProfile?,
    currentUserId: String,
    storiesState: UiState<List<StoryItem>>,
    postsState: UiState<List<PostItem>>,
    isLoadingMorePosts: Boolean,
    hasMorePosts: Boolean,
    followingUserIds: Set<String> = emptySet(),
    cartCount: Int,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onLoadMorePosts: () -> Unit,
    onRefreshFeed: () -> Unit,
    onToggleFollow: (String) -> Unit = {},
    onOpenUploadForStory: () -> Unit,
    onOpenUploadForPost: () -> Unit,
    onOpenCartDrawer: () -> Unit,
    onOpenStoryViewer: (Int) -> Unit,
    onLikePost: (PostItem, Boolean?) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    // Select the single most-centered visible post index (offset by 1 because StoriesBar is item 0)
    val focusedPostIndex by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo
                .filter { it.index >= 1 }
                .minByOrNull { item ->
                    val itemCenter = item.offset + (item.size / 2)
                    abs(itemCenter - viewportCenter)
                }
                ?.let { it.index - 1 }
                ?: -1
        }
    }

    val lastVisiblePostIndex by remember {
        derivedStateOf {
            (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) - 1
        }
    }

    val loadedPosts = (postsState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(lastVisiblePostIndex, loadedPosts.size, hasMorePosts, isLoadingMorePosts) {
        if (loadedPosts.isNotEmpty() &&
            hasMorePosts &&
            !isLoadingMorePosts &&
            lastVisiblePostIndex >= loadedPosts.size - 2
        ) {
            onLoadMorePosts()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // Editorial Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        color = IvoryText,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
            }

            IconButton(
                onClick = onRefreshFeed,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ObsidianElevated)
                    .border(1.dp, GlassBorder, CircleShape)
                    .testTag("feed_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Refresh feed",
                    tint = MutedSilver
                )
            }
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = onOpenCartDrawer,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ObsidianElevated)
                    .border(1.dp, GlassBorder, CircleShape)
                    .testTag("feed_bag_button")
            ) {
                BadgedBox(
                    badge = {
                        if (cartCount > 0) {
                            Badge(
                                containerColor = RoseSilk,
                                contentColor = IvoryText
                            ) {
                                Text(cartCount.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingBag,
                        contentDescription = "Open shopping bag",
                        tint = ChampagneGold
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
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

            when (postsState) {
                is UiState.Loading -> {
                    item(key = "feed_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ChampagneGold)
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "feed_error") {
                        FrostedGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                        ) {
                            Text(
                                text = postsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RubyError
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val posts = postsState.data
                    if (posts.isEmpty()) {
                        item(key = "feed_empty") {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                LuxuryEmptyStateCard(
                                    title = stringResource(R.string.empty_feed_title),
                                    subtitle = stringResource(R.string.empty_feed_subtitle),
                                    icon = Icons.Outlined.MovieCreation,
                                    ctaText = "Upload First Creation",
                                    onCtaClick = onOpenUploadForPost,
                                    modifier = Modifier.widthIn(max = 520.dp),
                                    testTag = "feed_empty_upload_cta"
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = posts,
                            key = { _, post -> post.resolvedPostId.ifBlank { post.resolvedMediaRef } }
                        ) { index, post ->
                            val isSingleFocusedVideo = focusedPostIndex == index
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                FeedPostCard(
                                    post = post,
                                    currentUserId = currentUserId,
                                    followingUserIds = followingUserIds,
                                    onToggleFollow = onToggleFollow,
                                    isActiveVideo = isSingleFocusedVideo,
                                    isMuted = isMuted,
                                    onToggleMute = onToggleMute,
                                    onDoubleTapLike = { onLikePost(post, true) },
                                    onToggleLike = { onLikePost(post, null) },
                                    onOpenComments = { onOpenComments(post) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp)
                                        .testTag("feed_post_card_$index")
                                )
                            }
                        }

                        if (isLoadingMorePosts) {
                            item(key = "feed_pagination_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 18.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = ChampagneGold,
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
private fun FeedPostCard(
    post: PostItem,
    currentUserId: String,
    followingUserIds: Set<String>,
    onToggleFollow: (String) -> Unit,
    isActiveVideo: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiked = post.likedBy.contains(currentUserId)
    val mediaType = post.resolvedMediaType
    val mediaRef = post.resolvedMediaRef
    val thumbRef = post.resolvedThumbRef
    var burstTrigger by remember { mutableIntStateOf(0) }

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "feed_like_scale"
    )

    FrostedGlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Creator Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VesperAvatar(
                    avatarUrl = post.userAvatarUrl,
                    fallbackName = post.username.ifBlank { post.userFullName },
                    size = 40.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.userFullName.ifBlank { post.username },
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${post.username.ifBlank { "member" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                }
                if (post.userId.isNotBlank() && post.userId != currentUserId) {
                    val isSubscribed = followingUserIds.contains(post.userId)
                    Surface(
                        color = if (isSubscribed) ObsidianElevated else Color(0xFFCC0000),
                        shape = RoundedCornerShape(14.dp),
                        border = if (isSubscribed) BorderStroke(1.dp, GlassBorder) else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleFollow(post.userId) }
                            .testTag("post_subscribe_button_${post.resolvedPostId}")
                    ) {
                        Text(
                            text = if (isSubscribed) "Subscribed" else "Subscribe",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isSubscribed) MutedSilver else Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                if (post.isReel || mediaType == "video") {
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = if (post.isReel) "REEL" else "VIDEO",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Media Canvas with Double-Tap Heart Burst
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (post.isReel) 0.8f else 1f)
                    .background(ObsidianVoid)
                    .pointerInput(post.resolvedPostId) {
                        detectTapGestures(
                            onDoubleTap = {
                                burstTrigger += 1
                                onDoubleTapLike()
                            }
                        )
                    }
            ) {
                if (mediaType == "video") {
                    if (isActiveVideo) {
                        // Mount ExoPlayer ONLY for the single focused post; disposed immediately on scroll away
                        VesperVideoPlayer(
                            videoUrl = mediaRef,
                            isActive = true,
                            isMuted = isMuted,
                            onToggleMute = onToggleMute,
                            showControls = true,
                            cropToFill = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val posterModel = rememberResolvedMediaModel(thumbRef, defaultExt = "jpg")
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(ObsidianElevated, ObsidianVoid)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (posterModel != null) {
                                AsyncImage(
                                    model = posterModel,
                                    contentDescription = post.caption.ifBlank { "Video preview" },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianVoid.copy(alpha = 0.72f))
                                    .border(1.2.dp, LuxuryGradientBrush, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Scroll into view to auto-play",
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                } else {
                    val photoModel = rememberResolvedMediaModel(mediaRef, defaultExt = "jpg")
                    AsyncImage(
                        model = photoModel,
                        contentDescription = post.caption.ifBlank { "Post media" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                FloatingHeartBurst(
                    triggerKey = burstTrigger,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Action Bar + Caption
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onToggleLike)
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("like_button_${post.resolvedPostId}")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike post" else "Like post",
                            tint = if (isLiked) RoseSilk else IvoryText,
                            modifier = Modifier
                                .size(24.dp)
                                .scale(likeScale)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = post.likesCount.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryText
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenComments)
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("comment_button_${post.resolvedPostId}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Open comments",
                            tint = IvoryText,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = post.commentsCount.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryText
                        )
                    }
                }

                if (post.caption.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "@${post.username}  ${post.caption}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText
                    )
                }
            }
        }
    }
}
