package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PersonOutline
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onLikePost: () -> Unit,
    onDislikePost: () -> Unit = {},
    onOpenComments: () -> Unit,
    onOpenChannel: () -> Unit,
    onDeletePost: (() -> Unit)? = null,
    onDeleteAllMyPosts: (() -> Unit)? = null,
    onReportPost: (() -> Unit)? = null,
    onBlockUser: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isLiked = post.likedBy.contains(currentUserId)
    val isDisliked = post.dislikedBy.contains(currentUserId)
    val isOwner = post.resolvedAuthorId == currentUserId
    var menuExpanded by remember { mutableStateOf(false) }
    var lastVoteTapMs by remember(post.resolvedPostId) { mutableLongStateOf(0L) }

    val photoModel = rememberResolvedMediaModel(
        post.resolvedMediaRef.ifBlank { post.resolvedThumbRef },
        defaultExt = "jpg"
    )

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
                Text(
                    text = post.userFullName.ifBlank { post.username },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onOpenChannel)
                )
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

        // 2. Caption Text
        val captionText = post.caption.ifBlank { post.title }
        if (captionText.isNotBlank()) {
            Text(
                text = captionText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 20.sp),
                color = IvoryText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        // 3. Full-width photo
        val safeAspect = if (post.aspectRatio in 0.5f..2.5f) post.aspectRatio else (4f / 3f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .aspectRatio(safeAspect)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF141418)),
            contentAlignment = Alignment.Center
        ) {
            if (photoModel != null) {
                AsyncImage(
                    model = photoModel,
                    contentDescription = post.resolvedTitle.ifBlank { "Community photo" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // 4. Action bar: Like, Dislike, Share, Comments
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbs up + count
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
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
                    tint = if (isLiked) YoutubeRed else IvoryText,
                    modifier = Modifier.size(19.dp)
                )
                if (post.likesCount > 0L) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = formatYouTubeCount(post.likesCount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isLiked) YoutubeRed else IvoryText
                    )
                }
            }

            Spacer(Modifier.width(16.dp))

            // Thumbs down
            IconButton(
                onClick = {
                    val now = System.currentTimeMillis()
                    if (now - lastVoteTapMs >= 650L) {
                        lastVoteTapMs = now
                        onDislikePost()
                    }
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                    contentDescription = "Dislike",
                    tint = if (isDisliked) YoutubeRed else IvoryText,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(Modifier.weight(1f))

            // Comments + count
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenComments)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("post_comment_button_${post.resolvedPostId}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Comments",
                    tint = IvoryText,
                    modifier = Modifier.size(19.dp)
                )
                if (post.commentsCount > 0L) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = formatYouTubeCount(post.commentsCount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = IvoryText
                    )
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
    modifier: Modifier = Modifier
) {
    val thumbModel = rememberResolvedMediaModel(
        post.resolvedThumbRef.ifBlank { if (post.resolvedMediaType != "video") post.resolvedMediaRef else "" },
        defaultExt = "jpg"
    )
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 5.dp)
            .testTag("channel_video_row_${post.resolvedPostId}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Thumbnail on left
        Box(
            modifier = Modifier
                .width(138.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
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
                        .padding(4.dp)
                ) {
                    val mins = post.durationSec / 60
                    val secs = post.durationSec % 60
                    Text(
                        text = "%d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        // Title + Meta on right
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = post.resolvedTitle.ifBlank { post.caption.ifBlank { "Untitled Video" } },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = IvoryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            val age = formatRelativeAge((post.createdAt ?: post.timestamp)?.toDate()?.time)
            Text(
                text = "${formatYouTubeCount(post.viewsCount)} views • $age",
                style = MaterialTheme.typography.labelSmall,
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
    modifier: Modifier = Modifier
) {
    val thumbModel = rememberResolvedMediaModel(
        post.resolvedThumbRef.ifBlank { post.resolvedMediaRef },
        defaultExt = "jpg"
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
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        )
    }
}

/**
 * YouTube Sub-Chips Row (e.g. Latest, Popular, Oldest)
 * Matches Screenshot_20261210_213747_c7b3ae9f.jpg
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
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ShortsSortOrder.entries.forEach { order ->
            val isSelected = selectedSort == order
            val label = when (order) {
                ShortsSortOrder.LATEST -> "Latest"
                ShortsSortOrder.POPULAR -> "Popular"
                ShortsSortOrder.OLDEST -> "Oldest"
            }
            Surface(
                color = if (isSelected) IvoryText else ObsidianElevated,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectSort(order) }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isSelected) ObsidianVoid else IvoryText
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
