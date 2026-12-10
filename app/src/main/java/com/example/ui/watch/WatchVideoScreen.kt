package com.example.ui.watch

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import com.example.ui.theme.YoutubeRed

@Composable
fun WatchVideoScreen(
    post: PostItem,
    relatedPosts: List<PostItem>,
    commentsState: UiState<List<CommentItem>>,
    currentUserId: String,
    followingUserIds: Set<String>,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onToggleLike: (PostItem) -> Unit,
    onToggleDislike: (PostItem) -> Unit,
    onToggleFollow: (String) -> Unit,
    onOpenCreatorChannel: (PostItem) -> Unit,
    onSendComment: (String, Uri?, String) -> Unit,
    onDeleteComment: (CommentItem) -> Unit = {},
    onSelectRelatedVideo: (PostItem) -> Unit,
    onWatchMinuteTick: (Long) -> Unit,
    onDeletePost: (PostItem) -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var isFullscreen by remember { mutableStateOf(false) }
    var ambientMode by remember { mutableStateOf(true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isSavedLocally by remember { mutableStateOf(false) }

    var commentDraft by remember { mutableStateOf("") }
    var attachedCommentUri by remember { mutableStateOf<Uri?>(null) }
    var attachedCommentType by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedCommentUri = uri
            attachedCommentType = "image"
        }
    }
    val gifPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            attachedCommentUri = uri
            attachedCommentType = "gif"
        }
    }
    val shortVideoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedCommentUri = uri
            attachedCommentType = "video"
        }
    }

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
    val isSubscribed = followingUserIds.contains(post.resolvedAuthorId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (ambientMode && !isFullscreen) ObsidianVoid else ObsidianVoid)
    ) {
        if (isFullscreen) {
            VesperVideoPlayer(
                videoUrl = post.resolvedMediaRef,
                isActive = true,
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
                onWatchMinuteTick = onWatchMinuteTick,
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
                // Top ~35% 16:9 YouTube Player with subtle optional Ambient Glow
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (ambientMode) {
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF141418),
                                        YoutubeRed.copy(alpha = 0.08f),
                                        ObsidianVoid
                                    )
                                )
                            } else {
                                Brush.verticalGradient(listOf(Color.Black, Color.Black))
                            }
                        )
                ) {
                    VesperVideoPlayer(
                        videoUrl = post.resolvedMediaRef,
                        isActive = true,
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
                        onWatchMinuteTick = onWatchMinuteTick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                }

                // Bottom ~65% Scrollable Details, Channel Info, Actions, Comments & Up Next
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(ObsidianVoid),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item(key = "watch_title_meta") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = post.resolvedTitle.ifBlank { "Untitled Video" },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${formatCount(post.viewsCount)} views • ${post.category} • ${post.visibility}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedSilver
                            )
                            if (post.caption.isNotBlank() && post.caption != post.resolvedTitle) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = post.caption,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSilver,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Compact 36dp YouTube Action Pills Row
                    item(key = "watch_action_pills") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WatchActionPill(
                                icon = if (isLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                label = formatCount(post.likesCount),
                                active = isLiked,
                                onClick = { onToggleLike(post) },
                                testTag = "watch_like_button"
                            )
                            WatchActionPill(
                                icon = if (isDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                                label = "Dislike",
                                active = isDisliked,
                                onClick = { onToggleDislike(post) },
                                testTag = "watch_dislike_button"
                            )
                            WatchActionPill(
                                icon = Icons.Outlined.Share,
                                label = "Share",
                                active = false,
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
                                icon = Icons.Outlined.BookmarkBorder,
                                label = if (isSavedLocally) "Saved" else "Save",
                                active = isSavedLocally,
                                onClick = { isSavedLocally = !isSavedLocally },
                                testTag = "watch_save_button"
                            )
                            if (isOwner) {
                                WatchActionPill(
                                    icon = Icons.Outlined.DeleteOutline,
                                    label = "Delete",
                                    active = true,
                                    tintOverride = RubyError,
                                    onClick = { showDeleteConfirm = true },
                                    testTag = "watch_delete_button"
                                )
                            }
                        }
                    }

                    // Creator Channel Strip
                    item(key = "watch_channel_row") {
                        HorizontalDivider(
                            color = GlassBorder,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenCreatorChannel(post) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VesperAvatar(
                                avatarUrl = post.userAvatarUrl,
                                fallbackName = post.userFullName.ifBlank { post.username },
                                size = 40.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = post.userFullName.ifBlank { post.username },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${post.username.ifBlank { "creator" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver
                                )
                            }
                            if (!isOwner && post.resolvedAuthorId.isNotBlank()) {
                                Surface(
                                    color = if (isSubscribed) ObsidianElevated else YoutubeRed,
                                    shape = RoundedCornerShape(18.dp),
                                    border = if (isSubscribed) BorderStroke(1.dp, GlassBorder) else null,
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onToggleFollow(post.resolvedAuthorId) }
                                        .testTag("watch_subscribe_button")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = if (isSubscribed) "Subscribed" else "Subscribe",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSubscribed) MutedSilver else Color.White
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = GlassBorder)
                    }

                    // Comments Section + Inline Media Comment Composer (Image / GIF / Short Video)
                    item(key = "watch_comments_composer") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = IvoryText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Comments (${post.commentsCount})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryText
                                )
                            }

                            if (attachedCommentUri != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AsyncImage(
                                        model = attachedCommentUri,
                                        contentDescription = "Attached media",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Text(
                                        text = "Attached $attachedCommentType",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSilver,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = {
                                        attachedCommentUri = null
                                        attachedCommentType = ""
                                    }) {
                                        Text("Remove", color = RubyError)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = commentDraft,
                                    onValueChange = { commentDraft = it },
                                    placeholder = { Text("Add a comment...", color = MutedSilver) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(20.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = YoutubeRed,
                                        unfocusedBorderColor = GlassBorder,
                                        focusedTextColor = IvoryText,
                                        unfocusedTextColor = IvoryText,
                                        focusedContainerColor = ObsidianElevated,
                                        unfocusedContainerColor = ObsidianElevated
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("watch_comment_input")
                                )
                                IconButton(
                                    onClick = {
                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Outlined.Image, contentDescription = "Attach photo", tint = MutedSilver)
                                }
                                IconButton(
                                    onClick = { gifPicker.launch(arrayOf("image/gif")) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Outlined.GifBox, contentDescription = "Attach GIF", tint = MutedSilver)
                                }
                                IconButton(
                                    onClick = {
                                        shortVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Outlined.Videocam, contentDescription = "Attach short video", tint = MutedSilver)
                                }
                                IconButton(
                                    enabled = commentDraft.isNotBlank() || attachedCommentUri != null,
                                    onClick = {
                                        onSendComment(commentDraft.trim(), attachedCommentUri, attachedCommentType)
                                        commentDraft = ""
                                        attachedCommentUri = null
                                        attachedCommentType = ""
                                    },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(YoutubeRed)
                                        .testTag("watch_comment_send")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send comment",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    when (commentsState) {
                        is UiState.Loading -> {
                            item(key = "watch_comments_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = YoutubeRed, modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                        is UiState.Success -> {
                            val list = commentsState.data
                            items(list, key = { it.id.ifBlank { "${it.userId}_${it.createdAtMillis}" } }) { c ->
                                val canDelete = c.userId == currentUserId ||
                                    (post.resolvedAuthorId.isNotBlank() && post.resolvedAuthorId == currentUserId) ||
                                    c.userId.isBlank()
                                WatchCommentRow(
                                    comment = c,
                                    canDelete = canDelete,
                                    onDelete = { onDeleteComment(c) }
                                )
                            }
                        }
                        is UiState.Error -> Unit
                    }

                    if (relatedPosts.isNotEmpty()) {
                        item(key = "watch_up_next_header") {
                            HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 8.dp))
                            Text(
                                text = "Up Next",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        items(relatedPosts.take(10), key = { "rel_${it.resolvedPostId}" }) { rel ->
                            RelatedVideoRow(
                                post = rel,
                                onClick = { onSelectRelatedVideo(rel) }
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
            text = { Text("This will remove the video from your channel and the Feed.", color = MutedSilver) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePost(post)
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RubyError, contentColor = Color.White)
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
    active: Boolean,
    onClick: () -> Unit,
    tintOverride: Color? = null,
    testTag: String
) {
    val bgColor = if (active) (tintOverride ?: YoutubeRed).copy(alpha = 0.12f) else ObsidianElevated
    val fgColor = tintOverride ?: if (active) YoutubeRed else IvoryText
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (active) fgColor.copy(alpha = 0.45f) else GlassBorder),
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fgColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = fgColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WatchCommentRow(
    comment: CommentItem,
    canDelete: Boolean,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        VesperAvatar(
            avatarUrl = comment.userAvatarUrl,
            fallbackName = comment.username,
            size = 30.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "@${comment.username}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MutedSilver
            )
            if (comment.text.isNotBlank()) {
                Text(
                    text = comment.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText
                )
            }
            if (comment.mediaUrl.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                val model = rememberResolvedMediaModel(comment.mediaUrl, defaultExt = if (comment.mediaType == "gif") "gif" else "jpg")
                if (comment.mediaType == "video") {
                    VesperVideoPlayer(
                        videoUrl = comment.mediaUrl,
                        isActive = false,
                        isMuted = true,
                        showControls = true,
                        cropToFill = true,
                        modifier = Modifier
                            .width(180.dp)
                            .height(110.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    AsyncImage(
                        model = model,
                        contentDescription = "Comment attachment",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(170.dp)
                            .height(120.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            }
        }
        if (canDelete) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("watch_delete_comment_${comment.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete comment",
                    tint = RubyError,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun RelatedVideoRow(
    post: PostItem,
    onClick: () -> Unit
) {
    val thumbModel = rememberResolvedMediaModel(post.resolvedThumbRef, defaultExt = "jpg")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(140.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(ObsidianElevated)
        ) {
            if (thumbModel != null) {
                AsyncImage(
                    model = thumbModel,
                    contentDescription = post.resolvedTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = post.resolvedTitle.ifBlank { "Video" },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = IvoryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "@${post.username} • ${formatCount(post.viewsCount)} views",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatCount(count: Long): String {
    return when {
        count >= 1_000_000L -> "${"%.1f".format(count / 1_000_000.0)}M"
        count >= 1_000L -> "${"%.1f".format(count / 1_000.0)}K"
        else -> count.toString()
    }
}
