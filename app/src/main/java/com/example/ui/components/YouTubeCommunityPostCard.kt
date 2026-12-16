package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.PostItem
import com.example.data.formatYouTubeCount
import com.example.data.rememberResolvedMediaModel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed
import java.util.concurrent.TimeUnit

enum class ShortsSortOrder { LATEST, POPULAR, OLDEST }

fun formatRelativeAge(createdMillis: Long?): String {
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

/**
 * YouTube Community Post Card
 * Matches YouTube's Posts tab:
 * Header: Channel Avatar + Name + Time ago + 3 dots menu
 * Text Caption
 * Full-width High-Res Photo with rounded corners
 * Bottom Actions: Thumbs Up (like) + count, Thumbs Down, Share, Comments + count
 */
@Composable
fun YouTubeCommunityPostCard(
    post: PostItem,
    currentUserId: String,
    isAuthorVerified: Boolean = false,
    onLikePost: () -> Unit,
    onDislikePost: () -> Unit = {},
    onOpenComments: () -> Unit,
    onOpenChannel: () -> Unit,
    onDeletePost: (() -> Unit)? = null,
    onDeleteAllMyPosts: (() -> Unit)? = null,
    onReportPost: (() -> Unit)? = null,
    onBlockUser: (() -> Unit)? = null,
    onToggleVisibility: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isLiked = post.likedBy.contains(currentUserId)
    val isDisliked = post.dislikedBy.contains(currentUserId)
    val isOwner = post.resolvedAuthorId == currentUserId
    var menuExpanded by remember { mutableStateOf(false) }
    var captionExpanded by remember(post.resolvedPostId) { mutableStateOf(false) }
    var showPhotoViewer by remember(post.resolvedPostId) { mutableStateOf(false) }
    var lastVoteTapMs by remember(post.resolvedPostId) { mutableLongStateOf(0L) }

    val photoModel = if (post.hasMedia) {
        rememberResolvedMediaModel(
            post.resolvedMediaRef.ifBlank { post.resolvedThumbRef },
            defaultExt = if (post.isGifPost) "gif" else "jpg"
        )
    } else {
        null
    }
    val isMp4Animation = (photoModel as? java.io.File)?.extension?.equals("mp4", ignoreCase = true) == true ||
        (photoModel as? String)?.substringBefore('?')?.endsWith(".mp4", ignoreCase = true) == true
    val sharePost: () -> Unit = {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            val summary = post.caption.ifBlank { post.title }.ifBlank { "a post" }.take(120)
            putExtra(
                Intent.EXTRA_TEXT,
                "Check out \"$summary\" by @${post.username.ifBlank { post.userFullName }} on Vesper!"
            )
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Post"))
    }
    val fullDescription = buildString {
        val t = post.title.trim()
        val c = post.caption.trim()
        if (t.isNotBlank()) append(t)
        if (c.isNotBlank() && !c.equals(t, ignoreCase = true)) {
            if (isNotEmpty()) append("\n")
            append(c)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianVoid)
            .padding(vertical = 8.dp)
            .testTag("community_post_${post.resolvedPostId}")
    ) {
        // 1. Header: Avatar + Channel Name + Time + 3 dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VesperAvatar(
                avatarUrl = post.userAvatarUrl,
                fallbackName = post.userFullName.ifBlank { post.username },
                size = 36.dp,
                modifier = Modifier.clickable(onClick = onOpenChannel)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.clickable(onClick = onOpenChannel)
                ) {
                    Text(
                        text = post.userFullName.ifBlank { post.username },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isAuthorVerified) {
                        OfficialVerifiedBadge(size = 14.dp)
                    }
                }
                Text(
                    text = formatRelativeAge((post.createdAt ?: post.timestamp)?.toDate()?.time),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver
                )
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Post options",
                        tint = IvoryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = ObsidianSurface
                ) {
                    DropdownMenuItem(
                        text = { Text("View Channel", color = IvoryText) },
                        leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = IvoryText) },
                        onClick = {
                            menuExpanded = false
                            onOpenChannel()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Comments", color = IvoryText) },
                        leadingIcon = { Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = IvoryText) },
                        onClick = {
                            menuExpanded = false
                            onOpenComments()
                        }
                    )
                    if (!isOwner && onReportPost != null) {
                        DropdownMenuItem(
                            text = { Text("Report Content", color = IvoryText) },
                            leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null, tint = IvoryText) },
                            onClick = {
                                menuExpanded = false
                                onReportPost()
                            }
                        )
                    }
                    if (!isOwner && onBlockUser != null && post.resolvedAuthorId.isNotBlank()) {
                        DropdownMenuItem(
                            text = { Text("Block User", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = RubyError) },
                            onClick = {
                                menuExpanded = false
                                onBlockUser()
                            }
                        )
                    }
                    if (isOwner && onToggleVisibility != null) {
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
                    if (isOwner && onDeletePost != null) {
                        DropdownMenuItem(
                            text = { Text("Delete", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                            onClick = {
                                menuExpanded = false
                                onDeletePost()
                            }
                        )
                    }
                    if (isOwner && onDeleteAllMyPosts != null) {
                        DropdownMenuItem(
                            text = { Text("Delete all my videos & photos", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null, tint = RubyError) },
                            onClick = {
                                menuExpanded = false
                                onDeleteAllMyPosts()
                            }
                        )
                    }
                }
            }
        }

        // 2. Caption / Description Text with expandable '...more'
        if (fullDescription.isNotBlank()) {
            val needsTruncate = fullDescription.length > 130 || fullDescription.count { it == '\n' } >= 3
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = needsTruncate) { captionExpanded = !captionExpanded }
                    .animateContentSize()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                if (!captionExpanded && needsTruncate) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = IvoryText)) {
                                append(fullDescription.take(120).trimEnd())
                                append("  ")
                            }
                            withStyle(SpanStyle(color = MutedSilver, fontWeight = FontWeight.SemiBold)) {
                                append("...more")
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 20.sp),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = fullDescription,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 20.sp),
                        color = IvoryText
                    )
                    if (needsTruncate) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Show less",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MutedSilver
                        )
                    }
                }
            }
        }

        // 3. Full-width crisp photo or animated GIF (hidden for text-only posts, tap to expand)
        if (post.hasMedia) {
            val safeAspect = if (post.aspectRatio in 0.5f..2.5f) post.aspectRatio else (4f / 3f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .aspectRatio(safeAspect)
                    .background(Color(0xFF141418))
                    .clickable { showPhotoViewer = true },
                contentAlignment = Alignment.Center
            ) {
                if (isMp4Animation) {
                    VesperVideoPlayer(
                        videoUrl = (photoModel as? java.io.File)?.absolutePath ?: photoModel.toString(),
                        isActive = !showPhotoViewer,
                        keepPlayerAlive = false,
                        playerOwnerTag = "gif_post_${post.resolvedPostId}",
                        isMuted = true,
                        showControls = false,
                        cropToFill = true,
                        allowBackgroundAudio = false,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (photoModel != null) {
                    AsyncImage(
                        model = photoModel,
                        contentDescription = post.resolvedTitle.ifBlank { "Community post media" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (post.isGifPost) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "GIF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // 4. Exact YouTube Photo Action Bar: [👍 344k   👎]   ......   [↪   💬 1.5k]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbs up + count
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        val now = System.currentTimeMillis()
                        if (now - lastVoteTapMs >= 650L) {
                            lastVoteTapMs = now
                            onLikePost()
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("post_like_button_${post.resolvedPostId}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                    contentDescription = "Like",
                    tint = IvoryText,
                    modifier = Modifier.size(21.dp)
                )
                if (post.likesCount > 0L) {
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = formatYouTubeCount(post.likesCount),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = IvoryText
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            // Thumbs down
            IconButton(
                onClick = {
                    val now = System.currentTimeMillis()
                    if (now - lastVoteTapMs >= 650L) {
                        lastVoteTapMs = now
                        onDislikePost()
                    }
                },
                modifier = Modifier
                    .size(38.dp)
                    .testTag("post_dislike_button_${post.resolvedPostId}")
            ) {
                Icon(
                    imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                    contentDescription = "Dislike",
                    tint = IvoryText,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            // Share icon
            IconButton(
                onClick = sharePost,
                modifier = Modifier
                    .size(38.dp)
                    .testTag("post_share_button_${post.resolvedPostId}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = "Share post",
                    tint = IvoryText,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(Modifier.width(8.dp))

            // Comments + count
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenComments)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("post_comment_button_${post.resolvedPostId}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Comments",
                    tint = IvoryText,
                    modifier = Modifier.size(21.dp)
                )
                if (post.commentsCount > 0L) {
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = formatYouTubeCount(post.commentsCount),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = IvoryText
                    )
                }
            }
        }
    }

    if (showPhotoViewer) {
        Dialog(
            onDismissRequest = { showPhotoViewer = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showPhotoViewer = false },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close photo",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    VesperAvatar(
                        avatarUrl = post.userAvatarUrl,
                        fallbackName = post.userFullName.ifBlank { post.username },
                        size = 30.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = post.userFullName.ifBlank { post.username },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isAuthorVerified) {
                        Spacer(Modifier.width(5.dp))
                        OfficialVerifiedBadge(size = 14.dp)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isMp4Animation) {
                        VesperVideoPlayer(
                            videoUrl = (photoModel as? java.io.File)?.absolutePath ?: photoModel.toString(),
                            isActive = true,
                            keepPlayerAlive = true,
                            playerOwnerTag = "gif_viewer_${post.resolvedPostId}",
                            isMuted = true,
                            showControls = false,
                            cropToFill = false,
                            allowBackgroundAudio = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (photoModel != null) {
                        AsyncImage(
                            model = photoModel,
                            contentDescription = post.resolvedTitle.ifBlank { "Community photo" },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (fullDescription.isNotBlank()) {
                    Text(
                        text = fullDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                val now = System.currentTimeMillis()
                                if (now - lastVoteTapMs >= 650L) {
                                    lastVoteTapMs = now
                                    onLikePost()
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = "Like",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                        if (post.likesCount > 0L) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = formatYouTubeCount(post.likesCount),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    IconButton(
                        onClick = {
                            val now = System.currentTimeMillis()
                            if (now - lastVoteTapMs >= 650L) {
                                lastVoteTapMs = now
                                onDislikePost()
                            }
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                            contentDescription = "Dislike",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = sharePost,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share post",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                showPhotoViewer = false
                                onOpenComments()
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comments",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                        if (post.commentsCount > 0L) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = formatYouTubeCount(post.commentsCount),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * YouTube Video Row (under Channel "Videos" tab)
 * Matches Screenshot_20261210_213742_33ad7bbe.jpg:
 * Left: 16:9 thumbnail with duration badge
 * Right: Title (2 lines) + views & time ago + 3 dots menu
 */
@Composable
fun YouTubeVideoRow(
    post: PostItem,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onDeleteAllMyPosts: (() -> Unit)? = null,
    onReport: (() -> Unit)? = null,
    onBlockUser: (() -> Unit)? = null,
    onToggleVisibility: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val thumbModel = rememberResolvedMediaModel(
        post.resolvedThumbRef.ifBlank { if (post.resolvedMediaType != "video") post.resolvedMediaRef else "" },
        defaultExt = if (post.isGifPost) "gif" else "jpg"
    )
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .testTag("channel_video_row_${post.resolvedPostId}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Thumbnail on left
        Box(
            modifier = Modifier
                .width(158.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF141418)),
            contentAlignment = Alignment.Center
        ) {
            if (thumbModel != null) {
                AsyncImage(
                    model = thumbModel,
                    contentDescription = post.resolvedTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
            }
            if (post.durationSec > 0) {
                Surface(
                    color = Color.Black.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                ) {
                    val mins = post.durationSec / 60
                    val secs = post.durationSec % 60
                    Text(
                        text = "%d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(Modifier.width(14.dp))

        // Title + Meta on right
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = post.resolvedTitle.ifBlank { post.caption.ifBlank { "Untitled Video" } },
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = IvoryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            val age = formatRelativeAge((post.createdAt ?: post.timestamp)?.toDate()?.time)
            val visPrefix = if (post.visibility.equals("Private", ignoreCase = true)) "Private • " else ""
            Text(
                text = "$visPrefix${formatYouTubeCount(post.viewsCount)} views • $age",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSilver,
                maxLines = 1
            )
        }

        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Video options",
                    tint = MutedSilver,
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = ObsidianSurface
            ) {
                DropdownMenuItem(
                    text = { Text("Play Video", color = IvoryText) },
                    leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = IvoryText) },
                    onClick = {
                        menuOpen = false
                        onClick()
                    }
                )
                if (onReport != null) {
                    DropdownMenuItem(
                        text = { Text("Report Video", color = IvoryText) },
                        leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null, tint = IvoryText) },
                        onClick = {
                            menuOpen = false
                            onReport()
                        }
                    )
                }
                if (onBlockUser != null) {
                    DropdownMenuItem(
                        text = { Text("Block User", color = RubyError) },
                        leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = RubyError) },
                        onClick = {
                            menuOpen = false
                            onBlockUser()
                        }
                    )
                }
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
                            menuOpen = false
                            onToggleVisibility()
                        }
                    )
                }
                if (onDelete != null) {
                    DropdownMenuItem(
                        text = { Text("Delete", color = RubyError) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        }
                    )
                }
                if (onDeleteAllMyPosts != null) {
                    DropdownMenuItem(
                        text = { Text("Delete all my videos & photos", color = RubyError) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null, tint = RubyError) },
                        onClick = {
                            menuOpen = false
                            onDeleteAllMyPosts()
                        }
                    )
                }
            }
        }
    }
}

/**
 * YouTube Shorts Grid Tile (under Channel "Shorts" tab)
 * Matches Screenshot_20261210_213747_c7b3ae9f.jpg:
 * Vertical 9:16 tile, 3-column layout
 * Top right: 3 dots menu
 * Bottom left: view count e.g. "3.2k views"
 */
@Composable
fun YouTubeShortGridTile(
    post: PostItem,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onDeleteAllMyPosts: (() -> Unit)? = null,
    onReport: (() -> Unit)? = null,
    onBlockUser: (() -> Unit)? = null,
    onToggleVisibility: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val thumbModel = rememberResolvedMediaModel(
        post.resolvedThumbRef.ifBlank { post.resolvedMediaRef },
        defaultExt = if (post.isGifPost) "gif" else "jpg"
    )
    var menuOpen by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF141418))
            .clickable(onClick = onClick)
            .testTag("short_tile_${post.resolvedPostId}")
    ) {
        if (thumbModel != null) {
            AsyncImage(
                model = thumbModel,
                contentDescription = post.resolvedTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Gradient at bottom for text contrast
        val tileScrimBrush = remember {
            Brush.verticalGradient(
                listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(64.dp)
                .background(tileScrimBrush)
        )

        if (post.visibility.equals("Private", ignoreCase = true)) {
            Surface(
                color = Color.Black.copy(alpha = 0.76f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Private Short",
                    tint = Color.White,
                    modifier = Modifier
                        .padding(horizontal = 4.dp, vertical = 3.dp)
                        .size(11.dp)
                )
            }
        }

        // 3-dots menu at top right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
        ) {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Short options",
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
                    text = { Text("Watch Short", color = IvoryText) },
                    leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = IvoryText) },
                    onClick = {
                        menuOpen = false
                        onClick()
                    }
                )
                if (onReport != null) {
                    DropdownMenuItem(
                        text = { Text("Report Short", color = IvoryText) },
                        leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null, tint = IvoryText) },
                        onClick = {
                            menuOpen = false
                            onReport()
                        }
                    )
                }
                if (onBlockUser != null) {
                    DropdownMenuItem(
                        text = { Text("Block User", color = RubyError) },
                        leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = RubyError) },
                        onClick = {
                            menuOpen = false
                            onBlockUser()
                        }
                    )
                }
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
                            menuOpen = false
                            onToggleVisibility()
                        }
                    )
                }
                if (onDelete != null) {
                    DropdownMenuItem(
                        text = { Text("Delete", color = RubyError) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        }
                    )
                }
                if (onDeleteAllMyPosts != null) {
                    DropdownMenuItem(
                        text = { Text("Delete all my videos & photos", color = RubyError) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null, tint = RubyError) },
                        onClick = {
                            menuOpen = false
                            onDeleteAllMyPosts()
                        }
                    )
                }
            }
        }

        // View count at bottom left
        Text(
            text = "${formatYouTubeCount(post.viewsCount)} views",
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        )
    }
}

/**
 * YouTube Sub-Chips Row (e.g. Latest, Popular, Oldest)
 */
@Composable
fun YouTubeSubChipsRow(
    selectedSort: ShortsSortOrder,
    onSelectSort: (ShortsSortOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ShortsSortOrder.entries.forEach { order ->
            val isSelected = selectedSort == order
            val label = when (order) {
                ShortsSortOrder.LATEST -> "Latest"
                ShortsSortOrder.POPULAR -> "Popular"
                ShortsSortOrder.OLDEST -> "Oldest"
            }
            Surface(
                color = if (isSelected) Color(0xFF0F0F12) else ObsidianElevated,
                shape = RoundedCornerShape(10.dp),
                border = if (isSelected) BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)) else null,
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectSort(order) }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 15.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (isSelected) Color.White else IvoryText
                    )
                }
            }
        }
    }
}

/**
 * Clean, compact YouTube empty channel state (solves "আপলোড বাটনটা এত মোটা কেন")
 */
@Composable
fun YouTubeEmptyChannelState(
    message: String,
    onUploadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Videocam,
            contentDescription = null,
            tint = MutedSilver,
            modifier = Modifier.size(34.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSilver,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
        Surface(
            color = IvoryText,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onUploadClick)
                .testTag("empty_channel_create_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Create",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = ObsidianVoid
                )
            }
        }
    }
}
