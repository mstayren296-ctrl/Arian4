package com.example.ui.feed

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.example.data.formatYouTubeCount
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.FloatingHeartBurst
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.LuxuryEmptyStateCard
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.components.YouTubeCommunityPostCard
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed
import java.util.concurrent.TimeUnit
import kotlin.math.abs

private val FEED_FILTERS = listOf("All", "Videos", "Shorts", "Posts", "Vlog", "Music", "Gaming", "Tech", "Comedy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    currentUserId: String,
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
    onViewQualified30s: (PostItem) -> Unit = {},
    onToggleFollow: (String) -> Unit = {},
    onOpenUploadForPost: () -> Unit,
    onOpenWatchPost: (PostItem) -> Unit,
    onOpenShort: (PostItem) -> Unit = onOpenWatchPost,
    onOpenCreatorChannel: (PostItem) -> Unit,
    onLikePost: (PostItem, Boolean?) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    onDeletePost: (PostItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var selectedFilter by remember { mutableStateOf("All") }

    val loadedPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val visiblePosts = remember(loadedPosts, currentUserId) {
        loadedPosts.filter { it.isVisibleTo(currentUserId) }
    }
    val shortsShelfPosts = remember(visiblePosts) {
        visiblePosts.filter { it.isShortVideo }.take(12)
    }
    val filteredPosts = remember(visiblePosts, selectedFilter) {
        when (selectedFilter) {
            "All" -> visiblePosts.filterNot { it.isShortVideo }.ifEmpty { visiblePosts }
            "Videos" -> visiblePosts.filter { it.isLongVideo }
            "Shorts" -> visiblePosts.filter { it.isShortVideo }
            "Posts" -> visiblePosts.filter { it.isPhotoPost }
            else -> visiblePosts.filter { it.category.equals(selectedFilter, ignoreCase = true) }
        }
    }

    val headerOffset = 1 // 0 = FilterChips
    val focusedPostIndex by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo
                .filter { it.index >= headerOffset }
                .minByOrNull { item ->
                    val itemCenter = item.offset + (item.size / 2)
                    abs(itemCenter - viewportCenter)
                }
                ?.let { (it.index - headerOffset).coerceAtMost(filteredPosts.lastIndex) }
                ?: -1
        }
    }

    val lastVisiblePostIndex by remember {
        derivedStateOf {
            (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) - headerOffset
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
            contentPadding = PaddingValues(top = 6.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedFilter = filter }
                                .testTag("feed_filter_${filter.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 11.dp)
                            ) {
                                Text(
                                    text = filter,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = if (active) ObsidianVoid else IvoryText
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
                                    color = IvoryText,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(onClick = onRefreshFeed)
                                ) {
                                    Text(
                                        text = "Try Again",
                                        color = ObsidianVoid,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    if (filteredPosts.isEmpty() && shortsShelfPosts.isEmpty()) {
                        item(key = "feed_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LuxuryEmptyStateCard(
                                    title = if (selectedFilter == "All") stringResource(R.string.empty_feed_title) else "No $selectedFilter yet",
                                    subtitle = stringResource(R.string.empty_feed_subtitle),
                                    icon = Icons.Outlined.MovieCreation,
                                    ctaText = "Upload",
                                    onCtaClick = onOpenUploadForPost,
                                    modifier = Modifier.widthIn(max = 520.dp),
                                    testTag = "feed_empty_upload_cta"
                                )
                            }
                        }
                    } else {
                        val showInlineShorts = selectedFilter == "All" && shortsShelfPosts.isNotEmpty()
                        val shelfInsertAfterIndex = if (filteredPosts.size > 1) 0 else -1

                        if (showInlineShorts && shelfInsertAfterIndex < 0) {
                            item(key = "inline_shorts_shelf_top") {
                                InlineShortsShelf(
                                    shorts = shortsShelfPosts,
                                    currentUserId = currentUserId,
                                    onOpenShort = onOpenShort,
                                    onOpenChannel = onOpenCreatorChannel,
                                    onDelete = onDeletePost
                                )
                            }
                        }

                        itemsIndexed(
                            items = filteredPosts,
                            key = { _, post -> post.resolvedPostId.ifBlank { post.resolvedMediaRef } }
                        ) { index, post ->
                            if (post.isPhotoPost) {
                                YouTubeCommunityPostCard(
                                    post = post,
                                    currentUserId = currentUserId,
                                    onLikePost = { onLikePost(post, null) },
                                    onDislikePost = {},
                                    onOpenComments = { onOpenComments(post) },
                                    onOpenChannel = { onOpenCreatorChannel(post) },
                                    onDeletePost = { onDeletePost(post) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("feed_post_card_$index")
                                )
                            } else {
                                val isSingleFocusedVideo = focusedPostIndex == index
                                val handleClick = {
                                    if (post.isShortVideo) {
                                        onOpenShort(post)
                                    } else {
                                        onOpenWatchPost(post)
                                    }
                                }
                                YouTubeFeedVideoCard(
                                    post = post,
                                    currentUserId = currentUserId,
                                    followingUserIds = followingUserIds,
                                    isActiveVideo = isSingleFocusedVideo,
                                    isMuted = isMuted,
                                    onToggleMute = onToggleMute,
                                    onViewQualified30s = { onViewQualified30s(post) },
                                    onToggleFollow = onToggleFollow,
                                    onOpenWatch = handleClick,
                                    onOpenChannel = { onOpenCreatorChannel(post) },
                                    onDoubleTapLike = { onLikePost(post, true) },
                                    onToggleLike = { onLikePost(post, null) },
                                    onOpenComments = { onOpenComments(post) },
                                    onDelete = { onDeletePost(post) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("feed_post_card_$index")
                                )
                            }

                            if (showInlineShorts && index == shelfInsertAfterIndex) {
                                Spacer(Modifier.height(10.dp))
                                InlineShortsShelf(
                                    shorts = shortsShelfPosts,
                                    currentUserId = currentUserId,
                                    onOpenShort = onOpenShort,
                                    onOpenChannel = onOpenCreatorChannel,
                                    onDelete = onDeletePost
                                )
                            }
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
private fun InlineShortsShelf(
    shorts: List<PostItem>,
    currentUserId: String,
    onOpenShort: (PostItem) -> Unit,
    onOpenChannel: (PostItem) -> Unit,
    onDelete: (PostItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianVoid)
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VesperShortsGlyph(modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Shorts",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = IvoryText,
                modifier = Modifier.weight(1f)
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(
                items = shorts,
                key = { _, item -> "shelf_${item.resolvedPostId.ifBlank { item.resolvedMediaRef }}" }
            ) { idx, shortPost ->
                val isOwner = shortPost.resolvedAuthorId == currentUserId
                var menuExpanded by remember { mutableStateOf(false) }
                val previewModel = rememberResolvedMediaModel(
                    shortPost.resolvedThumbRef.ifBlank { shortPost.resolvedMediaRef },
                    defaultExt = "jpg"
                )
                Box(
                    modifier = Modifier
                        .width(152.dp)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF141418))
                        .clickable { onOpenShort(shortPost) }
                        .testTag("feed_short_tile_$idx")
                ) {
                    if (previewModel != null) {
                        AsyncImage(
                            model = previewModel,
                            contentDescription = shortPost.resolvedTitle.ifBlank { "Short video" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(92.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                )
                            )
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                    ) {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Short options",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = ObsidianSurface
                        ) {
                            DropdownMenuItem(
                                text = { Text("Watch Short", color = IvoryText) },
                                leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = IvoryText) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenShort(shortPost)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("View Channel", color = IvoryText) },
                                leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = IvoryText) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenChannel(shortPost)
                                }
                            )
                            if (isOwner) {
                                DropdownMenuItem(
                                    text = { Text("Delete", color = RubyError) },
                                    leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                                    onClick = {
                                        menuExpanded = false
                                        onDelete(shortPost)
                                    }
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = shortPost.resolvedTitle.ifBlank { shortPost.caption.ifBlank { "Short" } },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${formatYouTubeCount(shortPost.viewsCount)} views",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VesperShortsGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.56f, h * 0.08f)
            lineTo(w * 0.88f, h * 0.34f)
            lineTo(w * 0.72f, h * 0.50f)
            lineTo(w * 0.88f, h * 0.66f)
            lineTo(w * 0.44f, h * 0.92f)
            lineTo(w * 0.12f, h * 0.66f)
            lineTo(w * 0.28f, h * 0.50f)
            lineTo(w * 0.12f, h * 0.34f)
            close()
        }
        drawPath(path = path, color = YoutubeRed)
        val playPath = Path().apply {
            moveTo(w * 0.41f, h * 0.35f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.41f, h * 0.65f)
            close()
        }
        drawPath(path = playPath, color = Color.White)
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
    onViewQualified30s: () -> Unit,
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
    val isSubscribed = followingUserIds.contains(post.resolvedAuthorId)
    val mediaType = post.resolvedMediaType
    val mediaRef = post.resolvedMediaRef
    val thumbRef = post.resolvedThumbRef
    var burstTrigger by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianVoid)
            .clickable(onClick = onOpenWatch)
    ) {
        val cardRatio = if (mediaType == "image") 4f / 3f else 16f / 9f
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
                        showControls = false,
                        cropToFill = false,
                        allowBackgroundAudio = false,
                        onViewQualified30s = onViewQualified30s,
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

            if (post.durationSec > 0) {
                Surface(
                    color = Color.Black.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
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

            FloatingHeartBurst(
                triggerKey = burstTrigger,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Clean YouTube Metadata Row: Avatar + Title + Single Meta Line + Overflow Menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            VesperAvatar(
                avatarUrl = post.userAvatarUrl,
                fallbackName = post.username.ifBlank { post.userFullName },
                size = 36.dp,
                modifier = Modifier.clickable(onClick = onOpenChannel)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.resolvedTitle.ifBlank { post.caption.ifBlank { "Untitled" } },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = IvoryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                val ageLabel = formatRelativeAge(post.createdAt?.toDate()?.time)
                val metricPart = if (post.isPhotoPost) {
                    "${formatYouTubeCount(post.likesCount)} likes"
                } else {
                    "${formatYouTubeCount(post.viewsCount)} views"
                }
                Text(
                    text = "${post.userFullName.ifBlank { post.username }}  •  $metricPart  •  $ageLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onOpenChannel)
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("feed_menu_${post.resolvedPostId}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Post options",
                        tint = IvoryText,
                        modifier = Modifier.size(19.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = ObsidianSurface
                ) {
                    DropdownMenuItem(
                        text = { Text(if (isLiked) "Unlike (${formatYouTubeCount(post.likesCount)})" else "Like (${formatYouTubeCount(post.likesCount)})", color = IvoryText) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = null,
                                tint = if (isLiked) YoutubeRed else IvoryText
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleLike()
                        },
                        modifier = Modifier.testTag("like_button_${post.resolvedPostId}")
                    )
                    DropdownMenuItem(
                        text = { Text("Comments (${formatYouTubeCount(post.commentsCount)})", color = IvoryText) },
                        leadingIcon = { Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = IvoryText) },
                        onClick = {
                            menuExpanded = false
                            onOpenComments()
                        },
                        modifier = Modifier.testTag("comment_button_${post.resolvedPostId}")
                    )
                    DropdownMenuItem(
                        text = { Text("View Channel", color = IvoryText) },
                        leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = IvoryText) },
                        onClick = {
                            menuExpanded = false
                            onOpenChannel()
                        }
                    )
                    if (!isOwner && post.resolvedAuthorId.isNotBlank()) {
                        DropdownMenuItem(
                            text = { Text(if (isSubscribed) "Unsubscribe" else "Subscribe", color = IvoryText) },
                            leadingIcon = { Icon(Icons.Outlined.Subscriptions, contentDescription = null, tint = IvoryText) },
                            onClick = {
                                menuExpanded = false
                                onToggleFollow(post.resolvedAuthorId)
                            },
                            modifier = Modifier.testTag("post_subscribe_button_${post.resolvedPostId}")
                        )
                    }
                    if (isOwner) {
                        DropdownMenuItem(
                            text = { Text("Delete", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                            modifier = Modifier.testTag("feed_delete_post_${post.resolvedPostId}")
                        )
                    }
                }
            }
        }
    }
}

private fun formatRelativeAge(createdMillis: Long?): String {
    if (createdMillis == null) return "Recently"
    val diff = (System.currentTimeMillis() - createdMillis).coerceAtLeast(0L)
    val mins = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days < 30 -> "${days}d ago"
        days < 365 -> "${days / 30}mo ago"
        else -> "${days / 365}y ago"
    }
}
