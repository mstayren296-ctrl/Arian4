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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.outlined.Share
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
import com.example.ui.components.FloatingHeartBurst
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.LuxuryEmptyStateCard
import com.example.ui.components.VesperAvatar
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
    var visibleVideoCount by remember(selectedFilter) { mutableIntStateOf(UI_PAGE_STEP) }

    val loadedPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val visiblePosts = remember(loadedPosts, currentUserId) {
        loadedPosts.filter { it.isVisibleTo(currentUserId) }
    }

    // Strict Separation: Banners ONLY in Banner Slider; Regular 16:9 Videos ONLY in Home Feed.
    val bannerPosts = remember(visiblePosts) {
        visiblePosts.filter { it.isBannerPost }
    }
    val longFormVideos = remember(visiblePosts, selectedFilter) {
        val base = visiblePosts.filter { it.isLongVideo }
        if (selectedFilter == "All") {
            base
        } else {
            base.filter { it.category.equals(selectedFilter, ignoreCase = true) }
        }
    }
    val pagedVideos = remember(longFormVideos, visibleVideoCount) {
        longFormVideos.take(visibleVideoCount)
    }

    val headerOffset = 1 + if (bannerPosts.isNotEmpty()) 1 else 0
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
                                modifier = Modifier.padding(horizontal = 12.dp)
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

            if (bannerPosts.isNotEmpty()) {
                item(key = "feed_banner_carousel") {
                    HomeBannerCarousel(
                        banners = bannerPosts,
                        currentUserId = currentUserId,
                        onOpenCreatorChannel = onOpenCreatorChannel,
                        onDeleteBanner = onDeletePost
                    )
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
                    if (pagedVideos.isEmpty() && bannerPosts.isEmpty()) {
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
                    } else if (pagedVideos.isEmpty()) {
                        item(key = "feed_videos_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LuxuryEmptyStateCard(
                                    title = "No videos yet",
                                    subtitle = "Upload a 16:9 video to appear in the Home feed.",
                                    icon = Icons.Outlined.MovieCreation,
                                    ctaText = "Upload Video",
                                    onCtaClick = onOpenUploadForPost,
                                    modifier = Modifier.widthIn(max = 520.dp)
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = pagedVideos,
                            key = { _, post -> post.resolvedPostId.ifBlank { post.resolvedMediaRef } }
                        ) { index, post ->
                            YouTubeFeedVideoCard(
                                post = post,
                                currentUserId = currentUserId,
                                followingUserIds = followingUserIds,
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
private fun HomeBannerCarousel(
    banners: List<PostItem>,
    currentUserId: String,
    onOpenCreatorChannel: (PostItem) -> Unit,
    onDeleteBanner: (PostItem) -> Unit
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { banners.size })

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_banner_carousel")
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 12.dp),
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val banner = banners[page]
            val isOwner = banner.resolvedAuthorId == currentUserId
            val bannerModel = rememberResolvedMediaModel(
                banner.resolvedMediaRef.ifBlank { banner.resolvedThumbRef },
                defaultExt = "jpg"
            )
            var menuOpen by remember { mutableStateOf(false) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF151519))
                    .clickable { onOpenCreatorChannel(banner) }
            ) {
                if (bannerModel != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(bannerModel)
                            .crossfade(true)
                            .size(900, 506)
                            .build(),
                        contentDescription = banner.resolvedTitle.ifBlank { "Featured Banner" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(86.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                            )
                        )
                )

                Surface(
                    color = YoutubeRed,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "BANNER",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                if (isOwner) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.52f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Banner options",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            containerColor = ObsidianSurface
                        ) {
                            DropdownMenuItem(
                                text = { Text("Delete Banner", color = RubyError) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                                onClick = {
                                    menuOpen = false
                                    onDeleteBanner(banner)
                                }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (banner.resolvedTitle.isNotBlank()) {
                        Text(
                            text = banner.resolvedTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "@${banner.username.ifBlank { banner.userFullName }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
        }

        if (banners.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                banners.indices.forEach { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = if (selected) 16.dp else 6.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(if (selected) YoutubeRed else MutedSilver.copy(alpha = 0.4f))
                    )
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
    onToggleFollow: (String) -> Unit,
    onOpenWatch: () -> Unit,
    onOpenChannel: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isLiked = post.likedBy.contains(currentUserId)
    val isOwner = post.resolvedAuthorId == currentUserId
    val isSubscribed = followingUserIds.contains(post.resolvedAuthorId)
    val thumbRef = post.resolvedThumbRef.ifBlank { post.resolvedMediaRef }
    var burstTrigger by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }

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
                            burstTrigger += 1
                            onDoubleTapLike()
                        }
                    )
                }
        ) {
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
                        model = ImageRequest.Builder(context)
                            .data(posterModel)
                            .crossfade(true)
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
