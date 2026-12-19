package com.example.ui.watch

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CommentItem
import com.example.data.PostItem
import com.example.data.UiState
import com.example.data.formatYouTubeCount
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.OfficialVerifiedBadge
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchVideoScreen(
    post: PostItem,
    relatedPosts: List<PostItem>,
    commentsState: UiState<List<CommentItem>>,
    currentUserId: String,
    followingUserIds: Set<String>,
    verifiedUserIds: Set<String> = emptySet(),
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    externalPaused: Boolean = false,
    onPausedChanged: (Boolean) -> Unit = {},
    initialPositionMs: Long = 0L,
    onPositionUpdate: (Long) -> Unit = {},
    seekToRequestMs: Long? = null,
    onSeekConsumed: () -> Unit = {},
    onToggleLike: (PostItem) -> Unit,
    onToggleDislike: (PostItem) -> Unit,
    onToggleFollow: (String) -> Unit,
    onOpenCreatorChannel: (PostItem) -> Unit,
    onOpenCommentsSheet: () -> Unit = {},
    onSelectRelatedVideo: (PostItem) -> Unit,
    onWatchMinuteTick: (Long) -> Unit,
    onViewQualified30s: () -> Unit = {},
    onDeletePost: (PostItem) -> Unit,
    onDeleteAllMyPosts: () -> Unit = {},
    onReportPost: (PostItem) -> Unit = {},
    onBlockUser: (PostItem) -> Unit = {},
    onUseSound: (PostItem) -> Unit = {},
    onToggleVisibility: ((PostItem) -> Unit)? = null,
    onSearchHashtag: (String) -> Unit = {},
    onMinimize: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var isFullscreen by remember { mutableStateOf(false) }
    var ambientMode by remember { mutableStateOf(true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isSavedLocally by remember { mutableStateOf(false) }
    var showDescriptionSheet by remember { mutableStateOf(false) }
    var lastLikeTapMs by remember(post.resolvedPostId) { mutableLongStateOf(0L) }
    var lastDislikeTapMs by remember(post.resolvedPostId) { mutableLongStateOf(0L) }

    DisposableEffect(isFullscreen) {
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        if (isFullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            insetsController?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onMinimize()
        }
    }

    val isLiked = post.likedBy.contains(currentUserId)
    val isDisliked = post.dislikedBy.contains(currentUserId)
    val isOwner = post.resolvedAuthorId == currentUserId
    val isFollowing = followingUserIds.contains(post.resolvedAuthorId)
    val isPhoto = post.isPhotoPost

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!isFullscreen) {
                        Modifier
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                    } else Modifier
                )
        ) {
            // Edge-to-Edge YouTube Player (Preserved seamlessly across portrait & fullscreen landscape!)
            if (!isPhoto || post.hasMedia) {
                Box(
                    modifier = if (isFullscreen && !isPhoto) {
                        Modifier
                            .fillMaxSize()
                            .zIndex(20f)
                            .background(Color.Black)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .background(
                                if (ambientMode && !isPhoto) {
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFF281012),
                                            Color(0xFF1A0F12),
                                            ObsidianVoid
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(listOf(Color.Black, Color.Black))
                                }
                            )
                    }
                ) {
                    if (isPhoto) {
                        val photoModel = rememberResolvedMediaModel(
                            post.resolvedMediaRef,
                            defaultExt = if (post.isGifPost) "gif" else "jpg"
                        )
                        val isLegacyMp4Gif = photoModel?.toString()?.lowercase()?.endsWith(".mp4") == true
                        if (isLegacyMp4Gif) {
                            VesperVideoPlayer(
                                videoUrl = (photoModel as? java.io.File)?.absolutePath ?: photoModel.toString(),
                                isActive = true,
                                keepPlayerAlive = false,
                                playerOwnerTag = "watch_gif_${post.resolvedPostId}",
                                isMuted = true,
                                showControls = false,
                                cropToFill = false,
                                allowBackgroundAudio = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(post.aspectRatio.coerceIn(0.6f, 2.2f))
                            )
                        } else {
                            AsyncImage(
                                model = photoModel,
                                contentDescription = post.resolvedTitle.ifBlank { if (post.isGifPost) "Post GIF" else "Post photo" },
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(post.aspectRatio.coerceIn(0.6f, 2.2f))
                            )
                        }
                    } else {
                        Box(
                            modifier = if (isFullscreen) {
                                Modifier
                                    .fillMaxSize()
                                    .background(Color.Black)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = if (ambientMode) 10.dp else 0.dp)
                                    .background(Color.Black)
                            }
                        ) {
                            VesperVideoPlayer(
                                videoUrl = post.resolvedMediaRef,
                                isActive = true,
                                keepPlayerAlive = true,
                                playerOwnerTag = "watch_${post.resolvedPostId}",
                                isMuted = isMuted,
                                onToggleMute = onToggleMute,
                                showControls = true,
                                showFullYouTubeControls = true,
                                cropToFill = false,
                                allowBackgroundAudio = true,
                                captionsText = post.resolvedTitle.ifBlank { post.caption },
                                isFullscreen = isFullscreen,
                                onToggleFullscreen = { isFullscreen = !isFullscreen },
                                onMinimize = {
                                    if (isFullscreen) {
                                        isFullscreen = false
                                    } else {
                                        onMinimize()
                                    }
                                },
                                ambientModeEnabled = ambientMode,
                                onToggleAmbientMode = { ambientMode = !ambientMode },
                                externalPaused = externalPaused,
                                onPausedChanged = onPausedChanged,
                                initialPositionMs = initialPositionMs,
                                onPositionUpdate = onPositionUpdate,
                                seekToRequestMs = seekToRequestMs,
                                onSeekConsumed = onSeekConsumed,
                                onWatchMinuteTick = onWatchMinuteTick,
                                onViewQualified30s = onViewQualified30s,
                                modifier = if (isFullscreen) {
                                    Modifier.fillMaxSize()
                                } else {
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                }
                            )
                        }
                    }
                }
            }

            if (!isFullscreen) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(ObsidianVoid),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // Clean Video Title & YouTube 1-Line Meta Summary ('@handle  likes  views  date  #tag  ...more')
                    item(key = "watch_title_meta") {
                        val ageLabel = formatWatchAge(post.createdAt?.toDate()?.time)
                        val firstTag = Regex("#[A-Za-z0-9_]+")
                            .find("${post.resolvedTitle} ${post.caption}")
                            ?.value
                        val isAuthorVerified = verifiedUserIds.contains(post.resolvedAuthorId)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDescriptionSheet = true }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("watch_description_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = post.resolvedTitle.ifBlank { "Untitled" },
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 19.sp,
                                        lineHeight = 25.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = IvoryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!isOwner) {
                                    var videoMoreOpen by remember(post.resolvedPostId) { mutableStateOf(false) }
                                    Box {
                                        IconButton(
                                            onClick = { videoMoreOpen = true },
                                            modifier = Modifier.testTag("watch_more_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.MoreVert,
                                                contentDescription = "Video options",
                                                tint = IvoryText,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = videoMoreOpen,
                                            onDismissRequest = { videoMoreOpen = false },
                                            containerColor = ObsidianSurface
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Report Video", color = IvoryText) },
                                                leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null, tint = IvoryText) },
                                                onClick = {
                                                    videoMoreOpen = false
                                                    onReportPost(post)
                                                },
                                                modifier = Modifier.testTag("watch_menu_report_button")
                                            )
                                            if (post.resolvedAuthorId.isNotBlank()) {
                                                DropdownMenuItem(
                                                    text = { Text("Block User", color = RubyError) },
                                                    leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = RubyError) },
                                                    onClick = {
                                                        videoMoreOpen = false
                                                        onBlockUser(post)
                                                    },
                                                    modifier = Modifier.testTag("watch_menu_block_button")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = IvoryText.copy(alpha = 0.9f), fontWeight = FontWeight.Medium)) {
                                            append("@${post.username.ifBlank { "creator" }}")
                                        }
                                        withStyle(SpanStyle(color = MutedSilver)) {
                                            append("  ${formatYouTubeCount(post.likesCount)} likes  ${formatYouTubeCount(post.viewsCount)} views  $ageLabel")
                                            if (!firstTag.isNullOrBlank()) {
                                                append("  $firstTag")
                                            }
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isAuthorVerified) {
                                    Spacer(Modifier.width(5.dp))
                                    OfficialVerifiedBadge(size = 17.dp)
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "...more",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = IvoryText,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Channel Row: Avatar + Name + Compact Follow Pill
                    item(key = "watch_channel_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenCreatorChannel(post) }
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VesperAvatar(
                                avatarUrl = post.userAvatarUrl,
                                fallbackName = post.userFullName.ifBlank { post.username },
                                size = 34.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = post.userFullName.ifBlank { post.username },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (verifiedUserIds.contains(post.resolvedAuthorId)) {
                                        OfficialVerifiedBadge(size = 18.dp)
                                    }
                                }
                                Text(
                                    text = "@${post.username.ifBlank { "creator" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver,
                                    maxLines = 1
                                )
                            }
                            if (!isOwner && post.resolvedAuthorId.isNotBlank()) {
                                Surface(
                                    color = if (isFollowing) ObsidianElevated else IvoryText,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onToggleFollow(post.resolvedAuthorId) }
                                        .testTag("watch_subscribe_button")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = if (isFollowing) "Following" else "Follow",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isFollowing) IvoryText else ObsidianVoid
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Compact 32dp YouTube Action Pills Row
                    item(key = "watch_action_pills") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isLiked || isDisliked) YoutubeRed.copy(alpha = 0.35f) else GlassBorderSubtle
                                ),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable {
                                                val now = System.currentTimeMillis()
                                                if (now - lastLikeTapMs >= 120L) {
                                                    lastLikeTapMs = now
                                                    onToggleLike(post)
                                                }
                                            }
                                            .padding(start = 13.dp, end = 10.dp, top = 7.dp, bottom = 7.dp)
                                            .testTag("watch_like_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                            contentDescription = "Like",
                                            tint = if (isLiked) YoutubeRed else IvoryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = formatYouTubeCount(post.likesCount),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isLiked) YoutubeRed else IvoryText
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(18.dp)
                                            .background(GlassBorder)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clickable {
                                                val now = System.currentTimeMillis()
                                                if (now - lastDislikeTapMs >= 120L) {
                                                    lastDislikeTapMs = now
                                                    onToggleDislike(post)
                                                }
                                            }
                                            .padding(start = 10.dp, end = 13.dp, top = 7.dp, bottom = 7.dp)
                                            .testTag("watch_dislike_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                                            contentDescription = "Dislike",
                                            tint = if (isDisliked) YoutubeRed else IvoryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            WatchActionPill(
                                icon = Icons.Outlined.Share,
                                label = "Share",
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Watch \"${post.resolvedTitle}\" by @${post.username} on Vesper!"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share video"))
                                },
                                testTag = "watch_share_button"
                            )

                            if (!isPhoto) {
                                WatchActionPill(
                                    icon = Icons.Outlined.AutoAwesome,
                                    label = "Remix Sound",
                                    onClick = { onUseSound(post) },
                                    testTag = "watch_use_sound_button"
                                )
                            }

                            WatchActionPill(
                                icon = if (isSavedLocally) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                label = if (isSavedLocally) "Saved" else "Save",
                                onClick = { isSavedLocally = !isSavedLocally },
                                testTag = "watch_save_button"
                            )

                            if (!isOwner) {
                                WatchActionPill(
                                    icon = Icons.Outlined.Flag,
                                    label = "Report",
                                    onClick = { onReportPost(post) },
                                    testTag = "watch_report_button"
                                )
                                if (post.resolvedAuthorId.isNotBlank()) {
                                    WatchActionPill(
                                        icon = Icons.Outlined.Block,
                                        label = "Block",
                                        tintOverride = RubyError,
                                        onClick = { onBlockUser(post) },
                                        testTag = "watch_block_button"
                                    )
                                }
                            }

                            if (isOwner) {
                                WatchActionPill(
                                    icon = Icons.Outlined.DeleteOutline,
                                    label = "Delete",
                                    tintOverride = RubyError,
                                    onClick = { showDeleteConfirm = true },
                                    testTag = "watch_delete_button"
                                )
                                var ownerMenuExpanded by remember { mutableStateOf(false) }
                                Box {
                                    WatchActionPill(
                                        icon = Icons.Filled.MoreVert,
                                        label = "More",
                                        onClick = { ownerMenuExpanded = true },
                                        testTag = "watch_owner_more_button"
                                    )
                                    DropdownMenu(
                                        expanded = ownerMenuExpanded,
                                        onDismissRequest = { ownerMenuExpanded = false },
                                        containerColor = ObsidianSurface
                                    ) {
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
                                                    ownerMenuExpanded = false
                                                    onToggleVisibility(post)
                                                },
                                                modifier = Modifier.testTag("watch_toggle_visibility")
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Delete this video", color = RubyError) },
                                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                                            onClick = {
                                                ownerMenuExpanded = false
                                                showDeleteConfirm = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete all my videos & photos", color = RubyError) },
                                            leadingIcon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null, tint = RubyError) },
                                            onClick = {
                                                ownerMenuExpanded = false
                                                onDeleteAllMyPosts()
                                            },
                                            modifier = Modifier.testTag("watch_delete_all_my_posts")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // YouTube-style Rounded Comments Preview Card (pulled up cleanly right below Action Pills)
                    item(key = "watch_comments_preview_card") {
                        val loadedComments = (commentsState as? UiState.Success)?.data.orEmpty()
                        val topComment = loadedComments.firstOrNull()
                        val totalCount = maxOf(post.commentsCount, loadedComments.size.toLong())

                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenCommentsSheet)
                                .testTag("watch_comments_preview_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Comments",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = IvoryText
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = formatYouTubeCount(totalCount),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MutedSilver
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .width(12.dp)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(IvoryText)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(MutedSilver.copy(alpha = 0.55f))
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    VesperAvatar(
                                        avatarUrl = topComment?.userAvatarUrl.orEmpty(),
                                        fallbackName = topComment?.username ?: "Vesper",
                                        size = 26.dp
                                    )
                                    if (topComment != null) {
                                        Text(
                                            text = if (topComment.text.isNotBlank()) topComment.text else "Sent a ${topComment.mediaType} attachment",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                            color = IvoryText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Surface(
                                            color = Color.White.copy(alpha = 0.08f),
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "Comment...",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                                color = MutedSilver,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Related Videos ("Up Next")
                    if (relatedPosts.isNotEmpty()) {
                        item(key = "watch_up_next_spacer") {
                            Spacer(Modifier.height(8.dp))
                        }
                        items(relatedPosts.take(10), key = { "rel_${it.resolvedPostId}" }) { rel ->
                            RelatedVideoFullCard(
                                post = rel,
                                isOwner = rel.resolvedAuthorId == currentUserId,
                                isAuthorVerified = verifiedUserIds.contains(rel.resolvedAuthorId),
                                onClick = { onSelectRelatedVideo(rel) },
                                onOpenChannel = { onOpenCreatorChannel(rel) },
                                onReport = { onReportPost(rel) },
                                onBlockUser = { onBlockUser(rel) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDescriptionSheet) {
        val ageLabel = formatWatchAge(post.createdAt?.toDate()?.time)
        val bodyDescription = post.caption.trim()
        val tags = Regex("#[A-Za-z0-9_]+").findAll("${post.resolvedTitle} ${post.caption}")
            .map { it.value }.distinct().toList()
        ModalBottomSheet(
            onDismissRequest = { showDescriptionSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ObsidianSurface,
            contentColor = IvoryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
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
                    Text(
                        text = post.resolvedTitle.ifBlank { "Untitled" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = IvoryText
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                showDescriptionSheet = false
                                onOpenCreatorChannel(post)
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        VesperAvatar(
                            avatarUrl = post.userAvatarUrl,
                            fallbackName = post.userFullName.ifBlank { post.username },
                            size = 28.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = post.userFullName.ifBlank { post.username },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (verifiedUserIds.contains(post.resolvedAuthorId)) {
                            Spacer(Modifier.width(6.dp))
                            OfficialVerifiedBadge(size = 18.dp)
                        }
                    }

                    // YouTube 3-Stat Header inside Description Sheet
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatYouTubeCount(post.likesCount),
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
                                text = formatYouTubeCount(post.viewsCount),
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
                                text = bodyDescription.ifBlank { "No additional description provided." },
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                color = if (bodyDescription.isNotBlank()) IvoryText else MutedSilver
                            )
                            if (tags.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    tags.forEach { tag ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, GlassBorder),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    showDescriptionSheet = false
                                                    onSearchHashtag(tag)
                                                }
                                                .testTag("watch_hashtag_${tag.removePrefix("#")}")
                                        ) {
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF065FD4),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (post.category.isNotBlank()) {
                                Text(
                                    text = "Category: ${post.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ObsidianSurface,
            titleContentColor = IvoryText,
            title = { Text("Delete Video?", fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently remove the video from your channel and the Feed.", color = MutedSilver) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePost(post)
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RubyError, contentColor = Color.White),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = MutedSilver)
                }
            }
        )
    }
}

@Composable
private fun WatchActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tintOverride: Color? = null,
    testTag: String
) {
    val fgColor = tintOverride ?: IvoryText
    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fgColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fgColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RelatedVideoFullCard(
    post: PostItem,
    isOwner: Boolean,
    isAuthorVerified: Boolean = false,
    onClick: () -> Unit,
    onOpenChannel: () -> Unit,
    onReport: () -> Unit,
    onBlockUser: () -> Unit
) {
    val thumbModel = rememberResolvedMediaModel(
        post.resolvedThumbRef.ifBlank { post.resolvedMediaRef },
        defaultExt = "jpg"
    )
    var menuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(bottom = 14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF141418))
        ) {
            if (thumbModel != null) {
                AsyncImage(
                    model = thumbModel,
                    contentDescription = post.resolvedTitle,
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
                    Text(
                        text = "%d:%02d".format(post.durationSec / 60, post.durationSec % 60),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            VesperAvatar(
                avatarUrl = post.userAvatarUrl,
                fallbackName = post.username.ifBlank { post.userFullName },
                size = 34.dp,
                modifier = Modifier.clickable(onClick = onOpenChannel)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.resolvedTitle.ifBlank { "Video" },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = IvoryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                        text = " • ${formatYouTubeCount(post.viewsCount)} views",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver,
                        maxLines = 1
                    )
                }
            }
            Box {
                IconButton(
                    onClick = { menuOpen = true }
                ) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = IvoryText, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = ObsidianSurface
                ) {
                    DropdownMenuItem(
                        text = { Text("Play next", color = IvoryText) },
                        onClick = {
                            menuOpen = false
                            onClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("View Channel", color = IvoryText) },
                        onClick = {
                            menuOpen = false
                            onOpenChannel()
                        }
                    )
                    if (!isOwner) {
                        DropdownMenuItem(
                            text = { Text("Report Content", color = IvoryText) },
                            leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null, tint = IvoryText) },
                            onClick = {
                                menuOpen = false
                                onReport()
                            }
                        )
                        if (post.resolvedAuthorId.isNotBlank()) {
                            DropdownMenuItem(
                                text = { Text("Block User", color = RubyError) },
                                leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = RubyError) },
                                onClick = {
                                    menuOpen = false
                                    onBlockUser()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatWatchAge(createdMillis: Long?): String {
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
