package com.example.ui.feed

import android.content.Intent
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.PostItem
import com.example.data.UiState
import com.example.data.formatYouTubeCount
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.FeedSkeletonList
import com.example.ui.components.FloatingHeartBurst
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.LuxuryEmptyStateCard
import com.example.ui.components.OfficialVerifiedBadge
import com.example.ui.components.VesperAvatar
import com.example.ui.components.YouTubeCommunityPostCard
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed
import java.util.concurrent.TimeUnit
import kotlin.math.abs

private val FEED_FILTERS = listOf("All", "General", "Vlog", "Music", "Gaming", "Tech", "Comedy")
private const val UI_PAGE_STEP = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    currentUserId: String,
    postsState: UiState<List<PostItem>>,
    isRefreshing: Boolean,
    isLoadingMorePosts: Boolean,
    hasMorePosts: Boolean,
    followingUserIds: Set<String> = emptySet(),
    verifiedUserIds: Set<String> = emptySet(),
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
    onDislikePost: (PostItem) -> Unit = {},
    onOpenComments: (PostItem) -> Unit,
    onDeletePost: (PostItem) -> Unit,
    onDeleteAllMyPosts: () -> Unit = {},
    onReportPost: (PostItem) -> Unit = {},
    onBlockUser: (PostItem) -> Unit = {},
    onToggleVisibility: ((PostItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    var selectedFilter by remember { mutableStateOf("All") }
    var visibleVideoCount by remember(selectedFilter) { mutableIntStateOf(UI_PAGE_STEP) }

    val loadedPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val visiblePosts = remember(loadedPosts, currentUserId) {
        loadedPosts.filter { it.isVisibleTo(currentUserId) }
    }

    val filteredPosts = remember(visiblePosts, selectedFilter) {
        if (selectedFilter == "All") {
            visiblePosts
        } else {
            visiblePosts.filter { it.category.equals(selectedFilter, ignoreCase = true) }
        }
    }

    // Home Feed shows both 9:16 Shorts Shelves (2-column YouTube grid) & 16:9 Long Videos / Community Posts.
    val shortVideos = remember(filteredPosts) {
        filteredPosts.filter { it.isShortVideo }
    }
    val longFormVideos = remember(filteredPosts) {
        filteredPosts.filter { it.isLongVideo || it.isPhotoPost }
    }
    val pagedVideos = remember(longFormVideos, visibleVideoCount) {
        longFormVideos.take(visibleVideoCount)
    }

    val headerOffset = 1 + if (shortVideos.isNotEmpty()) 1 else 0
    val focusedPostIndex by remember(headerOffset, pagedVideos.size) {
        derivedStateOf {
            val layout = listState.layoutInfo
            val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo
                .filter { it.index >= headerOffset }
                .minByOrNull { item ->
                    val itemCenter = item.offset + (item.size / 2)
                    abs(itemCenter - viewportCenter)
                }
                ?.let { (it.index - headerOffset).coerceAtMost(pagedVideos.lastIndex) }
                ?: -1
        }
    }

    val lastVisiblePostIndex by remember(headerOffset) {
        derivedStateOf {
            (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) - headerOffset
        }
    }

    // Preload ONLY first 3s of the single next video when user focuses a position
    LaunchedEffect(focusedPostIndex, pagedVideos.size) {
        if (focusedPostIndex >= 0 && pagedVideos.isNotEmpty()) {
            onPrebufferAround(pagedVideos, focusedPostIndex)
        }
    }

    // Lag-free pagination: advance 5 items at a time locally & request next backend page
    LaunchedEffect(lastVisiblePostIndex, pagedVideos.size, longFormVideos.size, hasMorePosts, isLoadingMorePosts) {
        if (pagedVideos.isNotEmpty() && lastVisiblePostIndex >= pagedVideos.size - 2) {
            if (visibleVideoCount < longFormVideos.size) {
                visibleVideoCount += UI_PAGE_STEP
            } else if (hasMorePosts && !isLoadingMorePosts) {
                onLoadMorePosts()
            }
        }
    }

    // Snap back to top when pull-to-refresh finishes so rotated feed shows immediately
    var wasRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(isRefreshing) {
        if (wasRefreshing && !isRefreshing && pagedVideos.isNotEmpty()) {
            runCatching { listState.scrollToItem(0) }
        }
        wasRefreshing = isRefreshing
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing && postsState !is UiState.Loading,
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
            item(key = "feed_filter_chips", contentType = "filter_chips") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FEED_FILTERS.forEach { filter ->
                            val active = selectedFilter == filter
                            Surface(
                                color = if (active) IvoryText else ObsidianElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedFilter = filter }
                                    .testTag("feed_filter_${filter.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Text(
                                        text = filter,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) ObsidianVoid else IvoryText
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = GlassBorderSubtle, thickness = 0.6.dp)
                }
            }

            when (postsState) {
                is UiState.Loading -> {
                    item(key = "feed_loading", contentType = "loading") {
                        FeedSkeletonList(count = 4)
                    }
                }
                is UiState.Error -> {
                    item(key = "feed_error", contentType = "error") {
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
                    if (pagedVideos.isEmpty() && shortVideos.isEmpty()) {
                        item(key = "feed_empty", contentType = "empty") {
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
                        if (shortVideos.isNotEmpty()) {
                            val topShorts = if (pagedVideos.isEmpty()) shortVideos else shortVideos.take(4)
                            item(key = "feed_shorts_shelf_0", contentType = "shorts_shelf") {
                                YouTubeHomeShortsShelf(
                                    shorts = topShorts,
                                    currentUserId = currentUserId,
                                    onOpenShort = onOpenShort,
                                    onOpenChannel = onOpenCreatorChannel,
                                    onToggleLike = { onLikePost(it, null) },
                                    onDelete = onDeletePost,
                                    onReport = onReportPost,
                                    onToggleVisibility = onToggleVisibility
                                )
                            }
                        }

                        itemsIndexed(
                            items = pagedVideos,
                            key = { _, post -> post.resolvedPostId.ifBlank { post.resolvedMediaRef } },
                            contentType = { _, post -> if (post.isPhotoPost) "photo_card" else "video_card" }
                        ) { index, post ->
                            if (post.isPhotoPost) {
                                YouTubeCommunityPostCard(
                                    post = post,
                                    currentUserId = currentUserId,
                                    isAuthorVerified = verifiedUserIds.contains(post.resolvedAuthorId),
                                    onLikePost = { onLikePost(post, null) },
                                    onDislikePost = { onDislikePost(post) },
                                    onOpenComments = { onOpenComments(post) },
                                    onOpenChannel = { onOpenCreatorChannel(post) },
                                    onDeletePost = if (post.resolvedAuthorId == currentUserId) ({ onDeletePost(post) }) else null,
                                    onDeleteAllMyPosts = if (post.resolvedAuthorId == currentUserId) onDeleteAllMyPosts else null,
                                    onReportPost = if (post.resolvedAuthorId != currentUserId) ({ onReportPost(post) }) else null,
                                    onBlockUser = if (post.resolvedAuthorId != currentUserId) ({ onBlockUser(post) }) else null,
                                    onToggleVisibility = if (post.resolvedAuthorId == currentUserId) onToggleVisibility?.let { cb -> { cb(post) } } else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("feed_post_card_$index")
                                )
                            } else {
                                YouTubeFeedVideoCard(
                                    post = post,
                                    currentUserId = currentUserId,
                                    followingUserIds = followingUserIds,
                                    isAuthorVerified = verifiedUserIds.contains(post.resolvedAuthorId),
                                    onToggleFollow = onToggleFollow,
                                    onOpenWatch = { onOpenWatchPost(post) },
                                    onOpenChannel = { onOpenCreatorChannel(post) },
                                    onDoubleTapLike = { onLikePost(post, true) },
                                    onToggleLike = { onLikePost(post, null) },
                                    onOpenComments = { onOpenComments(post) },
                                    onDelete = { onDeletePost(post) },
                                    onDeleteAllMyPosts = onDeleteAllMyPosts,
                                    onReport = { onReportPost(post) },
                                    onBlockUser = { onBlockUser(post) },
                                    onToggleVisibility = onToggleVisibility?.let { cb -> { cb(post) } },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("feed_post_card_$index")
                                )
                            }
                            HorizontalDivider(
                                color = GlassBorderSubtle,
                                thickness = 0.6.dp
                            )

                            if ((index + 1) % 4 == 0) {
                                val shelfIndex = (index + 1) / 4
                                val extraShorts = shortVideos.drop(shelfIndex * 4).take(4)
                                if (extraShorts.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    YouTubeHomeShortsShelf(
                                        shorts = extraShorts,
                                        currentUserId = currentUserId,
                                        onOpenShort = onOpenShort,
                                        onOpenChannel = onOpenCreatorChannel,
                                        onToggleLike = { onLikePost(it, null) },
                                        onDelete = onDeletePost,
                                        onReport = onReportPost,
                                        onToggleVisibility = onToggleVisibility
                                    )
                                }
                            }
                        }

                        if (isLoadingMorePosts || visibleVideoCount < longFormVideos.size) {
                            item(key = "feed_pagination_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = YoutubeRed,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(26.dp)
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
    isAuthorVerified: Boolean = false,
    onToggleFollow: (String) -> Unit,
    onOpenWatch: () -> Unit,
    onOpenChannel: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onDelete: () -> Unit,
    onDeleteAllMyPosts: () -> Unit,
    onReport: () -> Unit,
    onBlockUser: () -> Unit,
    onToggleVisibility: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isLiked = post.likedBy.contains(currentUserId)
    val isOwner = post.resolvedAuthorId == currentUserId
    val isFollowing = followingUserIds.contains(post.resolvedAuthorId)
    val thumbRef = post.resolvedThumbRef.ifBlank { post.resolvedMediaRef }
    var burstTrigger by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }
    var lastLikeTapMs by remember(post.resolvedPostId) { mutableLongStateOf(0L) }
    val thumbPlaceholderBrush = remember {
        Brush.verticalGradient(
            listOf(Color(0xFF1F1F24), Color(0xFF0E0E10))
        )
    }

    // Home Feed renders ONLY crisp 16:9 thumbnails + duration badge (Zero auto-play players -> no double audio bug)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianVoid)
            .clickable(onClick = onOpenWatch)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF121216))
                .pointerInput(post.resolvedPostId) {
                    detectTapGestures(
                        onTap = { onOpenWatch() },
                        onDoubleTap = {
                            val now = System.currentTimeMillis()
                            if (now - lastLikeTapMs >= 150L) {
                                lastLikeTapMs = now
                                burstTrigger += 1
                                onDoubleTapLike()
                            }
                        }
                    )
                }
        ) {
            val posterModel = rememberResolvedMediaModel(thumbRef, defaultExt = "jpg")
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(thumbPlaceholderBrush),
                contentAlignment = Alignment.Center
            ) {
                if (posterModel != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(posterModel)
                            .crossfade(false)
                            .size(720, 405)
                            .build(),
                        contentDescription = post.resolvedTitle.ifBlank { "Video thumbnail" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Watch video",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            if (post.visibility.equals("Private", ignoreCase = true)) {
                Surface(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Private video",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Private",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }

            if (post.durationSec > 0) {
                Surface(
                    color = Color.Black.copy(alpha = 0.84f),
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

        // Clean YouTube Metadata Row: Avatar + Title + Meta Line + Overflow Menu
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
                    text = post.resolvedTitle.ifBlank { post.caption.ifBlank { "Untitled Video" } },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = IvoryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                val ageLabel = formatRelativeAge((post.createdAt ?: post.timestamp)?.toDate()?.time)
                val metricPart = "${formatYouTubeCount(post.viewsCount)} views"
                val categorySuffix = post.category.takeIf { it.isNotBlank() }?.let { "  •  $it" }.orEmpty()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable(onClick = onOpenChannel)
                ) {
                    Text(
                        text = post.userFullName.ifBlank { post.username },
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isAuthorVerified) {
                        OfficialVerifiedBadge(size = 17.dp)
                    }
                    Text(
                        text = " •  $metricPart  •  $ageLabel$categorySuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                        contentDescription = "Video options",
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
                            val now = System.currentTimeMillis()
                            if (now - lastLikeTapMs >= 150L) {
                                lastLikeTapMs = now
                                onToggleLike()
                            }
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
                        text = { Text("Share", color = IvoryText) },
                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null, tint = IvoryText) },
                        onClick = {
                            menuExpanded = false
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Watch \"${post.resolvedTitle.ifBlank { "this video" }}\" by @${post.username} on Vesper!"
                                )
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Video"))
                        }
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
                            text = { Text(if (isFollowing) "Unfollow" else "Follow", color = IvoryText) },
                            leadingIcon = { Icon(Icons.Outlined.Subscriptions, contentDescription = null, tint = IvoryText) },
                            onClick = {
                                menuExpanded = false
                                onToggleFollow(post.resolvedAuthorId)
                            },
                            modifier = Modifier.testTag("post_subscribe_button_${post.resolvedPostId}")
                        )
                    }
                    if (!isOwner) {
                        DropdownMenuItem(
                            text = { Text("Report Content", color = IvoryText) },
                            leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null, tint = IvoryText) },
                            onClick = {
                                menuExpanded = false
                                onReport()
                            },
                            modifier = Modifier.testTag("feed_report_post_${post.resolvedPostId}")
                        )
                        if (post.resolvedAuthorId.isNotBlank()) {
                            DropdownMenuItem(
                                text = { Text("Block User", color = RubyError) },
                                leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = RubyError) },
                                onClick = {
                                    menuExpanded = false
                                    onBlockUser()
                                },
                                modifier = Modifier.testTag("feed_block_user_${post.resolvedPostId}")
                            )
                        }
                    }
                    if (isOwner) {
                        if (onToggleVisibility != null) {
                            val isPrivate = post.visibility.equals("Private", ignoreCase = true)
                            DropdownMenuItem(
                                text = { Text(if (isPrivate) "Make Public" else "Make Private", color = IvoryText) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isPrivate) Icons.Outlined.Public else Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = IvoryText
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleVisibility()
                                },
                                modifier = Modifier.testTag("feed_toggle_visibility_${post.resolvedPostId}")
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                            modifier = Modifier.testTag("feed_delete_post_${post.resolvedPostId}")
                        )
                        DropdownMenuItem(
                            text = { Text("Delete all my videos & photos", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null, tint = RubyError) },
                            onClick = {
                                menuExpanded = false
                                onDeleteAllMyPosts()
                            },
                            modifier = Modifier.testTag("feed_delete_all_my_posts_${post.resolvedPostId}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeHomeShortsShelf(
    shorts: List<PostItem>,
    currentUserId: String,
    onOpenShort: (PostItem) -> Unit,
    onOpenChannel: (PostItem) -> Unit,
    onToggleLike: (PostItem) -> Unit,
    onDelete: (PostItem) -> Unit,
    onReport: (PostItem) -> Unit,
    onToggleVisibility: ((PostItem) -> Unit)? = null
) {
    val rows = remember(shorts) { shorts.chunked(2) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(YoutubeRed),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Whatshot,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = "Shorts",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = IvoryText
            )
        }

        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { shortPost ->
                    YouTubeHomeShortCard(
                        post = shortPost,
                        currentUserId = currentUserId,
                        onClick = { onOpenShort(shortPost) },
                        onOpenChannel = { onOpenChannel(shortPost) },
                        onToggleLike = { onToggleLike(shortPost) },
                        onDelete = { onDelete(shortPost) },
                        onReport = { onReport(shortPost) },
                        onToggleVisibility = onToggleVisibility?.let { cb -> { cb(shortPost) } },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun YouTubeHomeShortCard(
    post: PostItem,
    currentUserId: String,
    onClick: () -> Unit,
    onOpenChannel: () -> Unit,
    onToggleLike: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    onToggleVisibility: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val thumbRef = post.resolvedThumbRef.ifBlank { post.resolvedMediaRef }
    val posterModel = rememberResolvedMediaModel(thumbRef, defaultExt = "jpg")
    val isOwner = post.resolvedAuthorId == currentUserId
    val isLiked = post.likedBy.contains(currentUserId)
    var menuExpanded by remember { mutableStateOf(false) }

    val createdMillis = (post.createdAt ?: post.timestamp)?.toDate()?.time
    val isNew = createdMillis != null && (System.currentTimeMillis() - createdMillis) < TimeUnit.HOURS.toMillis(24)

    Box(
        modifier = modifier
            .aspectRatio(9f / 15.5f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF16161B))
            .clickable(onClick = onClick)
            .testTag("home_short_card_${post.resolvedPostId}")
    ) {
        if (posterModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(posterModel)
                    .crossfade(false)
                    .size(480, 820)
                    .build(),
                contentDescription = post.resolvedTitle.ifBlank { "Short video" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play Short",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(92.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                    )
                )
        )

        if (post.visibility.equals("Private", ignoreCase = true)) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Private Short",
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Private",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
        } else if (isNew) {
            Surface(
                color = Color.White.copy(alpha = 0.92f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = "New",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.Black,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
        ) {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(34.dp)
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
                    text = { Text(if (isLiked) "Unlike" else "Like", color = IvoryText) },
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
                    }
                )
                DropdownMenuItem(
                    text = { Text("View Channel", color = IvoryText) },
                    leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = IvoryText) },
                    onClick = {
                        menuExpanded = false
                        onOpenChannel()
                    }
                )
                if (!isOwner) {
                    DropdownMenuItem(
                        text = { Text("Report Short", color = IvoryText) },
                        leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null, tint = IvoryText) },
                        onClick = {
                            menuExpanded = false
                            onReport()
                        }
                    )
                } else {
                    if (onToggleVisibility != null) {
                        val isPrivate = post.visibility.equals("Private", ignoreCase = true)
                        DropdownMenuItem(
                            text = { Text(if (isPrivate) "Make Public" else "Make Private", color = IvoryText) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isPrivate) Icons.Outlined.Public else Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = IvoryText
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleVisibility()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Delete Short", color = RubyError) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = post.resolvedTitle.ifBlank { post.caption.ifBlank { "@${post.username}" } },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatYouTubeCount(post.viewsCount)} views",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1
            )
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
