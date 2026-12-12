package com.example.ui.watch

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CommentItem
import com.example.data.PostItem
import com.example.data.UiState
import com.example.data.formatYouTubeCount
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import java.util.concurrent.TimeUnit

@Composable
fun WatchVideoScreen(
    post: PostItem,
    relatedPosts: List<PostItem>,
    commentsState: UiState<List<CommentItem>>,
    currentUserId: String,
    followingUserIds: Set<String>,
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
    onMinimize: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var isFullscreen by remember { mutableStateOf(false) }
    var ambientMode by remember { mutableStateOf(true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isSavedLocally by remember { mutableStateOf(false) }
    var descriptionExpanded by remember { mutableStateOf(false) }
    var lastLikeTapMs by remember(post.resolvedPostId) { mutableLongStateOf(0L) }

    DisposableEffect(isFullscreen) {
        if (isFullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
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
        if (isFullscreen && !isPhoto) {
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
                isFullscreen = true,
                onToggleFullscreen = { isFullscreen = false },
                onMinimize = {
                    isFullscreen = false
                    onMinimize()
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
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Edge-to-Edge 16:9 YouTube Player / Media Frame with Ambient Mode glow
                Box(
                    modifier = Modifier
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
                ) {
                    if (isPhoto) {
                        val photoModel = rememberResolvedMediaModel(post.resolvedMediaRef, defaultExt = "jpg")
                        AsyncImage(
                            model = photoModel,
                            contentDescription = post.resolvedTitle.ifBlank { "Post photo" },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = if (ambientMode) 10.dp else 0.dp)
                                .background(Color.Black)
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
                                isFullscreen = false,
                                onToggleFullscreen = { isFullscreen = true },
                                onMinimize = onMinimize,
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(ObsidianVoid),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // Clean Video Title & 1-Line Meta Summary
                    item(key = "watch_title_meta") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = post.resolvedTitle.ifBlank { "Untitled" },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            val ageLabel = formatWatchAge(post.createdAt?.toDate()?.time)
                            Text(
                                text = "${formatYouTubeCount(post.viewsCount)} views  •  $ageLabel  •  ${post.category}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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
                                Text(
                                    text = post.userFullName.ifBlank { post.username },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable {
                                                val now = System.currentTimeMillis()
                                                if (now - lastLikeTapMs >= 650L) {
                                                    lastLikeTapMs = now
                                                    onToggleLike(post)
                                                }
                                            }
                                            .padding(start = 11.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                                            .testTag("watch_like_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                            contentDescription = "Like",
                                            tint = IvoryText,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = formatYouTubeCount(post.likesCount),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = IvoryText
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(16.dp)
                                            .background(GlassBorder)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clickable {
                                                val now = System.currentTimeMillis()
                                                if (now - lastLikeTapMs >= 650L) {
                                                    lastLikeTapMs = now
                                                    onToggleDislike(post)
                                                }
                                            }
                                            .padding(start = 8.dp, end = 11.dp, top = 6.dp, bottom = 6.dp)
                                            .testTag("watch_dislike_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                                            contentDescription = "Dislike",
                                            tint = IvoryText,
                                            modifier = Modifier.size(15.dp)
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

                    // Separate Expandable Description Box
                    item(key = "watch_description_section") {
                        val ageLabel = formatWatchAge(post.createdAt?.toDate()?.time)
                        val bodyDescription = post.caption.trim()
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { descriptionExpanded = !descriptionExpanded }
                                .animateContentSize()
                                .testTag("watch_description_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Description",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryText
                                    )
                                    Icon(
                                        imageVector = if (descriptionExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                        contentDescription = if (descriptionExpanded) "Collapse description" else "Expand description",
                                        tint = MutedSilver,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                if (bodyDescription.isNotBlank()) {
                                    Text(
                                        text = bodyDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IvoryText,
                                        maxLines = if (descriptionExpanded) Int.MAX_VALUE else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = "No additional description provided.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSilver
                                    )
                                }

                                if (descriptionExpanded) {
                                    Text(
                                        text = "${formatYouTubeCount(post.viewsCount)} views  •  Published $ageLabel  •  Category: ${post.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSilver
                                    )
                                }
                            }
                        }
                    }

                    // YouTube-style Rounded Comments Preview Card
                    item(key = "watch_comments_preview_card") {
                        val loadedComments = (commentsState as? UiState.Success)?.data.orEmpty()
                        val topComment = loadedComments.firstOrNull()
                        val totalCount = maxOf(post.commentsCount, loadedComments.size.toLong())

                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenCommentsSheet)
                                .testTag("watch_comments_preview_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Comments",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryText
                                    )
                                    Text(
                                        text = formatYouTubeCount(totalCount),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MutedSilver
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    VesperAvatar(
                                        avatarUrl = topComment?.userAvatarUrl.orEmpty(),
                                        fallbackName = topComment?.username ?: "Vesper",
                                        size = 24.dp
                                    )
                                    Text(
                                        text = when {
                                            topComment != null && topComment.text.isNotBlank() -> topComment.text
                                            topComment != null -> "Sent a ${topComment.mediaType} attachment"
                                            else -> "Add a comment..."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (topComment != null) IvoryText else MutedSilver,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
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
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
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
                Text(
                    text = "${post.userFullName.ifBlank { post.username }}  •  ${formatYouTubeCount(post.viewsCount)} views",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(34.dp)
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
