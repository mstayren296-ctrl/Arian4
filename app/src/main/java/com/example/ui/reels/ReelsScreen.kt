package com.example.ui.reels

import android.content.Intent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.PostItem
import com.example.data.UiState
import com.example.data.formatYouTubeCount
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.FloatingHeartBurst
import com.example.ui.components.LuxuryEmptyStateCard
import com.example.ui.components.OfficialVerifiedBadge
import com.example.ui.components.ShortsSkeletonPlaceholder
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.components.formatRelativeAge
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed

@Composable
fun ReelsScreen(
    reelsState: UiState<List<PostItem>>,
    currentUserId: String,
    isScreenActive: Boolean = true,
    hasMorePosts: Boolean,
    targetShortPostId: String? = null,
    onTargetShortConsumed: () -> Unit = {},
    followingUserIds: Set<String> = emptySet(),
    verifiedUserIds: Set<String> = emptySet(),
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onLoadMorePosts: () -> Unit,
    onPrebufferAround: (List<PostItem>, Int) -> Unit,
    onToggleFollow: (String) -> Unit = {},
    onOpenCreatorChannel: (PostItem) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onWatchMinuteTick: (PostItem, Long) -> Unit = { _, _ -> },
    onViewQualified30s: (PostItem) -> Unit = {},
    onLikeReel: (PostItem, Boolean?) -> Unit,
    onDislikeReel: (PostItem) -> Unit = {},
    onOpenComments: (PostItem) -> Unit,
    onDeleteReel: (PostItem) -> Unit = {},
    onDeleteAllMyPosts: () -> Unit = {},
    onReportReel: (PostItem) -> Unit = {},
    onBlockUser: (PostItem) -> Unit = {},
    onOpenSound: (PostItem) -> Unit = {},
    onUseSound: (PostItem) -> Unit = {},
    onToggleVisibility: ((PostItem) -> Unit)? = null,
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
                ShortsSkeletonPlaceholder()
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
                        ctaText = "Upload Short (9:16)",
                        onCtaClick = onOpenUploadReel,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .widthIn(max = 520.dp),
                        testTag = "reels_empty_upload_cta"
                    )
                } else {
                    val pagerState = rememberPagerState(pageCount = { reels.size })

                    LaunchedEffect(targetShortPostId, reels) {
                        if (!targetShortPostId.isNullOrBlank() && reels.isNotEmpty()) {
                            val idx = reels.indexOfFirst { it.resolvedPostId == targetShortPostId }
                            if (idx >= 0) {
                                pagerState.scrollToPage(idx)
                                onTargetShortConsumed()
                            }
                        }
                    }

                    LaunchedEffect(pagerState.currentPage, reels.size, hasMorePosts) {
                        onPrebufferAround(reels, pagerState.currentPage)
                        if (hasMorePosts && pagerState.currentPage >= reels.size - 2) {
                            onLoadMorePosts()
                        }
                    }

                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = 0,
                        key = { idx -> reels.getOrNull(idx)?.resolvedPostId?.ifBlank { idx.toString() } ?: "reel_removed_$idx" },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("reels_vertical_pager")
                    ) { page ->
                        val reel = reels.getOrNull(page) ?: return@VerticalPager
                        val isActive = isScreenActive && pagerState.currentPage == page
                        ReelPageItem(
                            reel = reel,
                            currentUserId = currentUserId,
                            followingUserIds = followingUserIds,
                            isAuthorVerified = verifiedUserIds.contains(reel.resolvedAuthorId),
                            onToggleFollow = onToggleFollow,
                            onOpenCreatorChannel = { onOpenCreatorChannel(reel) },
                            onOpenSearch = onOpenSearch,
                            onWatchMinuteTick = { mins -> onWatchMinuteTick(reel, mins) },
                            onViewQualified30s = { onViewQualified30s(reel) },
                            isActive = isActive,
                            isMuted = isMuted,
                            onToggleMute = onToggleMute,
                            onDoubleTapLike = { onLikeReel(reel, true) },
                            onToggleLike = { onLikeReel(reel, null) },
                            onDislike = { onDislikeReel(reel) },
                            onOpenComments = { onOpenComments(reel) },
                            onDelete = { onDeleteReel(reel) },
                            onDeleteAllMyPosts = onDeleteAllMyPosts,
                            onReport = { onReportReel(reel) },
                            onBlockUser = { onBlockUser(reel) },
                            onOpenSound = { onOpenSound(reel) },
                            onUseSound = { onUseSound(reel) },
                            onToggleVisibility = onToggleVisibility?.let { cb -> { cb(reel) } }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReelPageItem(
    reel: PostItem,
    currentUserId: String,
    followingUserIds: Set<String>,
    isAuthorVerified: Boolean = false,
    onToggleFollow: (String) -> Unit,
    onOpenCreatorChannel: () -> Unit,
    onOpenSearch: () -> Unit,
    onWatchMinuteTick: (Long) -> Unit,
    onViewQualified30s: () -> Unit,
    isActive: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onToggleLike: () -> Unit,
    onDislike: () -> Unit,
    onOpenComments: () -> Unit,
    onDelete: () -> Unit,
    onDeleteAllMyPosts: () -> Unit,
    onReport: () -> Unit,
    onBlockUser: () -> Unit,
    onOpenSound: () -> Unit,
    onUseSound: () -> Unit,
    onToggleVisibility: (() -> Unit)?
) {
    val context = LocalContext.current
    val isLiked = reel.likedBy.contains(currentUserId)
    val isDisliked = reel.dislikedBy.contains(currentUserId)
    val isOwner = reel.resolvedAuthorId == currentUserId
    val mediaType = reel.resolvedMediaType
    val mediaRef = reel.resolvedMediaRef
    val thumbRef = reel.resolvedThumbRef
    var burstTrigger by remember { mutableIntStateOf(0) }
    var topMenuExpanded by remember { mutableStateOf(false) }
    var showDescriptionSheet by remember(reel.resolvedPostId) { mutableStateOf(false) }
    var isSavedLocally by rememberSaveable(reel.resolvedPostId) { mutableStateOf(false) }
    var lastDoubleTapMs by remember(reel.resolvedPostId) { mutableLongStateOf(0L) }
    var lastLikeTapMs by remember(reel.resolvedPostId) { mutableLongStateOf(0L) }
    var lastDislikeTapMs by remember(reel.resolvedPostId) { mutableLongStateOf(0L) }

    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.2f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "reel_like_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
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
                        keepPlayerAlive = true,
                        playerOwnerTag = "short_${reel.resolvedPostId}",
                        isMuted = isMuted,
                        onToggleMute = null,
                        showControls = false,
                        cropToFill = true,
                        allowBackgroundAudio = false,
                        onWatchMinuteTick = onWatchMinuteTick,
                        onViewQualified30s = onViewQualified30s,
                        allowTapToTogglePlayPause = true,
                        showBottomProgressBar = true,
                        onDoubleTapCenter = {
                            val now = System.currentTimeMillis()
                            if (now - lastDoubleTapMs >= 450L) {
                                lastDoubleTapMs = now
                                burstTrigger += 1
                                if (!isLiked) {
                                    onDoubleTapLike()
                                }
                            }
                        },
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
                                model = ImageRequest.Builder(context)
                                    .data(posterModel)
                                    .crossfade(true)
                                    .size(540, 960)
                                    .build(),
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
                val photoModel = rememberResolvedMediaModel(
                    mediaRef,
                    defaultExt = if (reel.isGifPost) "gif" else "jpg"
                )
                AsyncImage(
                    model = photoModel,
                    contentDescription = reel.resolvedTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(reel.resolvedPostId, isLiked) {
                            detectTapGestures(
                                onDoubleTap = {
                                    val now = System.currentTimeMillis()
                                    if (now - lastDoubleTapMs >= 450L) {
                                        lastDoubleTapMs = now
                                        burstTrigger += 1
                                        if (!isLiked) {
                                            onDoubleTapLike()
                                        }
                                    }
                                }
                            )
                        }
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(92.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.56f), Color.Transparent)
                    )
                )
        )

        // Top-End YouTube Shorts Overlay Bar: Mute, Search, Overflow Menu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 8.dp, end = 8.dp)
        ) {
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("reel_mute_button")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute Short" else "Mute Short",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }

            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("reels_search_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search Shorts and creators",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { topMenuExpanded = true },
                    modifier = Modifier.testTag("reels_more_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Short options",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
                DropdownMenu(
                    expanded = topMenuExpanded,
                    onDismissRequest = { topMenuExpanded = false },
                    containerColor = ObsidianSurface
                ) {
                    DropdownMenuItem(
                        text = { Text(if (isMuted) "Unmute Sound" else "Mute Sound", color = IvoryText) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = null,
                                tint = IvoryText
                            )
                        },
                        onClick = {
                            topMenuExpanded = false
                            onToggleMute()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Description", color = IvoryText) },
                        leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null, tint = IvoryText) },
                        onClick = {
                            topMenuExpanded = false
                            showDescriptionSheet = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("View Channel", color = IvoryText) },
                        leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = IvoryText) },
                        onClick = {
                            topMenuExpanded = false
                            onOpenCreatorChannel()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Use this sound", color = IvoryText) },
                        leadingIcon = { Icon(Icons.Filled.MusicNote, contentDescription = null, tint = IvoryText) },
                        onClick = {
                            topMenuExpanded = false
                            onUseSound()
                        },
                        modifier = Modifier.testTag("reel_use_sound_menu_${reel.resolvedPostId}")
                    )
                    if (!isOwner) {
                        DropdownMenuItem(
                            text = { Text("Report Short", color = IvoryText) },
                            leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null, tint = IvoryText) },
                            onClick = {
                                topMenuExpanded = false
                                onReport()
                            },
                            modifier = Modifier.testTag("reel_report_button_${reel.resolvedPostId}")
                        )
                        if (reel.resolvedAuthorId.isNotBlank()) {
                            DropdownMenuItem(
                                text = { Text("Block User", color = RubyError) },
                                leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = RubyError) },
                                onClick = {
                                    topMenuExpanded = false
                                    onBlockUser()
                                },
                                modifier = Modifier.testTag("reel_block_button_${reel.resolvedPostId}")
                            )
                        }
                    }
                    if (isOwner) {
                        if (onToggleVisibility != null) {
                            val isPrivate = reel.visibility.equals("Private", ignoreCase = true)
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
                                    topMenuExpanded = false
                                    onToggleVisibility()
                                },
                                modifier = Modifier.testTag("reel_toggle_visibility_${reel.resolvedPostId}")
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete Short", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                            onClick = {
                                topMenuExpanded = false
                                onDelete()
                            },
                            modifier = Modifier.testTag("reel_delete_button_${reel.resolvedPostId}")
                        )
                        DropdownMenuItem(
                            text = { Text("Delete all my videos & photos", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null, tint = RubyError) },
                            onClick = {
                                topMenuExpanded = false
                                onDeleteAllMyPosts()
                            },
                            modifier = Modifier.testTag("reel_delete_all_my_posts_${reel.resolvedPostId}")
                        )
                    }
                }
            }
        }

        val bottomScrimBrush = remember {
            Brush.verticalGradient(
                listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(240.dp)
                .background(bottomScrimBrush)
        )

        FloatingHeartBurst(
            triggerKey = burstTrigger,
            modifier = Modifier.align(Alignment.Center)
        )

        // YouTube Shorts Right Rail (strict 500ms tap debounce + isolated click target)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 18.dp)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {}, onDoubleTap = {})
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = System.currentTimeMillis()
                        if (now - lastLikeTapMs >= 150L) {
                            lastLikeTapMs = now
                            onToggleLike()
                        }
                    }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("reel_like_button_${reel.resolvedPostId}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                    contentDescription = "Like Short",
                    tint = if (isLiked) YoutubeRed else Color.White,
                    modifier = Modifier
                        .size(27.dp)
                        .scale(likeScale)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = formatYouTubeCount(reel.likesCount),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (isLiked) YoutubeRed else Color.White
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = System.currentTimeMillis()
                        if (now - lastDislikeTapMs >= 120L) {
                            lastDislikeTapMs = now
                            onDislike()
                        }
                    }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("reel_dislike_button_${reel.resolvedPostId}")
            ) {
                Icon(
                    imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                    contentDescription = "Dislike Short",
                    tint = if (isDisliked) YoutubeRed else Color.White,
                    modifier = Modifier.size(25.dp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Dislike",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenComments)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("reel_comment_button_${reel.resolvedPostId}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Comments",
                    tint = Color.White,
                    modifier = Modifier.size(25.dp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = formatYouTubeCount(reel.commentsCount),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { isSavedLocally = !isSavedLocally }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("reel_save_button_${reel.resolvedPostId}")
            ) {
                Icon(
                    imageVector = if (isSavedLocally) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (isSavedLocally) "Saved" else "Save",
                    tint = Color.White,
                    modifier = Modifier.size(25.dp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (isSavedLocally) "Saved" else "Save",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Check out \"${reel.resolvedTitle.ifBlank { "this Short" }}\" by @${reel.username} on Vesper!"
                            )
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Short"))
                    }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("reel_share_button_${reel.resolvedPostId}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = "Share Short",
                    tint = Color.White,
                    modifier = Modifier.size(25.dp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Share",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White
                )
            }

            val badgeModel = rememberResolvedMediaModel(
                reel.userAvatarUrl.ifBlank { thumbRef },
                defaultExt = "jpg"
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF222226))
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenCreatorChannel)
                    .testTag("reel_channel_badge_${reel.resolvedPostId}"),
                contentAlignment = Alignment.Center
            ) {
                if (badgeModel != null) {
                    AsyncImage(
                        model = badgeModel,
                        contentDescription = "Open @${reel.username} channel",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    VesperAvatar(
                        avatarUrl = reel.userAvatarUrl,
                        fallbackName = reel.username,
                        size = 36.dp
                    )
                }
            }
        }

        // Bottom-Start Creator Attribution & Follow Pill
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.76f)
                .padding(start = 14.dp, bottom = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onOpenCreatorChannel)
            ) {
                VesperAvatar(
                    avatarUrl = reel.userAvatarUrl,
                    fallbackName = reel.username,
                    size = 32.dp
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "@${reel.username.ifBlank { reel.userFullName }}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isAuthorVerified) {
                    Spacer(Modifier.width(5.dp))
                    OfficialVerifiedBadge(size = 15.dp)
                }
                if (!isOwner && reel.resolvedAuthorId.isNotBlank()) {
                    Spacer(Modifier.width(10.dp))
                    val isFollowing = followingUserIds.contains(reel.resolvedAuthorId)
                    Surface(
                        color = if (isFollowing) Color.White.copy(alpha = 0.22f) else Color.White,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onToggleFollow(reel.resolvedAuthorId) }
                            .testTag("reel_subscribe_button_${reel.resolvedPostId}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 11.dp)
                        ) {
                            Text(
                                text = if (isFollowing) "Following" else "Follow",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isFollowing) Color.White else Color.Black
                            )
                        }
                    }
                }
            }

            val displayTitle = reel.resolvedTitle.ifBlank { reel.caption }
            val hasFullCaption = reel.caption.isNotBlank() && !reel.caption.equals(displayTitle, ignoreCase = true)
            if (displayTitle.isNotBlank() || reel.caption.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White)) {
                            append(displayTitle.ifBlank { reel.caption }.take(90))
                        }
                        if (hasFullCaption || displayTitle.length > 55) {
                            withStyle(SpanStyle(color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.Bold)) {
                                append("  ...more")
                            }
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showDescriptionSheet = true }
                        .testTag("reel_description_trigger_${reel.resolvedPostId}")
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (reel.visibility.equals("Private", ignoreCase = true)) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Private Short",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Private",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
                if (mediaType != "video") {
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Post",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenSound)
                        .testTag("reel_sound_pill_${reel.resolvedPostId}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = "Open sound page",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = reel.resolvedSoundTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showDescriptionSheet) {
        val ageLabel = formatRelativeAge((reel.createdAt ?: reel.timestamp)?.toDate()?.time)
        val fullDescription = buildString {
            val t = reel.resolvedTitle.trim()
            val c = reel.caption.trim()
            if (c.isNotBlank()) append(c)
            else if (t.isNotBlank()) append(t)
        }
        ModalBottomSheet(
            onDismissRequest = { showDescriptionSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ObsidianSurface,
            contentColor = IvoryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Description",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = IvoryText
                    )
                    IconButton(
                        onClick = { showDescriptionSheet = false }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close description",
                            tint = IvoryText
                        )
                    }
                }
                HorizontalDivider(color = GlassBorderSubtle, thickness = 0.7.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (reel.resolvedTitle.isNotBlank()) {
                        Text(
                            text = reel.resolvedTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = IvoryText
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                showDescriptionSheet = false
                                onOpenCreatorChannel()
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        VesperAvatar(
                            avatarUrl = reel.userAvatarUrl,
                            fallbackName = reel.username.ifBlank { reel.userFullName },
                            size = 28.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "@${reel.username.ifBlank { reel.userFullName }}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isAuthorVerified) {
                            Spacer(Modifier.width(5.dp))
                            OfficialVerifiedBadge(size = 14.dp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatYouTubeCount(reel.likesCount),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText
                            )
                            Text(
                                text = "Likes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatYouTubeCount(reel.viewsCount),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText
                            )
                            Text(
                                text = "Views",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = ageLabel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText
                            )
                            Text(
                                text = "Published",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                        }
                    }

                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = fullDescription.ifBlank { "No additional description provided." },
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                color = if (fullDescription.isNotBlank()) IvoryText else MutedSilver
                            )
                            if (reel.category.isNotBlank()) {
                                Text(
                                    text = "Category: ${reel.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver
                                )
                            }
                        }
                    }

                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showDescriptionSheet = false
                                onOpenSound()
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = "Sound",
                                tint = IvoryText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = reel.resolvedSoundTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = IvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
