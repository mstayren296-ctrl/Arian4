package com.example.ui.feed

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CommentItem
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
import com.example.ui.theme.YoutubeRed
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    commentsState: UiState<List<CommentItem>>,
    currentUserId: String = "",
    postAuthorId: String = "",
    totalCommentsCountHint: Long = 0L,
    onDeleteComment: (CommentItem) -> Unit = {},
    onReportComment: (CommentItem) -> Unit = {},
    onBlockUser: (CommentItem) -> Unit = {},
    onSeekTimestamp: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSendComment: (
        text: String,
        mediaUri: Uri?,
        mediaTypeHint: String,
        parentCommentId: String,
        replyToUsername: String,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentDraft by remember { mutableStateOf("") }
    var attachedUri by remember { mutableStateOf<Uri?>(null) }
    var attachedType by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<CommentItem?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }
    var selectedSort by remember { mutableStateOf("Top") }
    var showGuidelinesDialog by remember { mutableStateOf(false) }
    var likedCommentKeys by remember { mutableStateOf(setOf<String>()) }
    var dislikedCommentKeys by remember { mutableStateOf(setOf<String>()) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedUri = uri
            attachedType = "image"
            sendError = null
        }
    }
    val gifPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            attachedUri = uri
            attachedType = "gif"
            sendError = null
        }
    }
    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedUri = uri
            attachedType = "video"
            sendError = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = IvoryText,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .heightIn(min = 380.dp, max = 620.dp)
        ) {
            val loadedCommentsCount = (commentsState as? UiState.Success)?.data?.size?.toLong() ?: 0L
            val displayCount = maxOf(totalCommentsCountHint, loadedCommentsCount)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Comments",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = IvoryText
                    )
                    if (displayCount > 0L) {
                        Text(
                            text = formatYouTubeCount(displayCount),
                            style = MaterialTheme.typography.titleMedium,
                            color = MutedSilver
                        )
                    }
                }
                IconButton(
                    onClick = { showGuidelinesDialog = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = "Comment guidelines", tint = IvoryText, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("close_comments_sheet")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close comments", tint = IvoryText, modifier = Modifier.size(20.dp))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Top", "Timed", "Newest").forEach { tab ->
                    val active = selectedSort == tab
                    Surface(
                        color = if (active) IvoryText else ObsidianElevated,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedSort = tab }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = tab,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) ObsidianVoid else IvoryText
                            )
                        }
                    }
                }
            }

            Surface(
                color = ObsidianElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Remember to keep comments respectful and constructive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSilver,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (commentsState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(
                            color = YoutubeRed,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    is UiState.Error -> {
                        Text(
                            text = commentsState.message,
                            color = RubyError,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(20.dp)
                        )
                    }
                    is UiState.Success -> {
                        val allComments = commentsState.data
                        val repliesByParent = remember(allComments) {
                            allComments.filter { it.parentCommentId.isNotBlank() }
                                .groupBy { it.parentCommentId }
                        }
                        val topLevel = remember(allComments, selectedSort) {
                            val roots = allComments.filter { it.parentCommentId.isBlank() }
                            when (selectedSort) {
                                "Timed" -> roots.sortedBy { it.createdAtMillis }
                                "Newest" -> roots.sortedByDescending { it.createdAtMillis }
                                else -> roots.sortedWith(
                                    compareByDescending<CommentItem> { it.mediaUrl.isNotBlank() }
                                        .thenByDescending { it.text.length }
                                        .thenByDescending { it.createdAtMillis }
                                )
                            }
                        }

                        if (allComments.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = MutedSilver,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "No comments yet — start the conversation.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSilver
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(
                                    topLevel.ifEmpty { allComments },
                                    key = { it.id.ifBlank { "${it.userId}_${it.text.hashCode()}_${it.createdAtMillis}" } }
                                ) { item ->
                                    val parentKey = item.id.ifBlank { "${item.userId}_${item.createdAtMillis}" }
                                    val nestedReplies = remember(repliesByParent, item) {
                                        val byExactId = repliesByParent[item.id].orEmpty()
                                        val byTimeKey = repliesByParent["${item.userId}_${item.createdAtMillis}"].orEmpty()
                                        (byExactId + byTimeKey).distinctBy { "${it.userId}_${it.createdAtMillis}_${it.text}" }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        CommentEntryRow(
                                            item = item,
                                            isNestedReply = false,
                                            currentUserId = currentUserId,
                                            postAuthorId = postAuthorId,
                                            likedCommentKeys = likedCommentKeys,
                                            dislikedCommentKeys = dislikedCommentKeys,
                                            onToggleLike = { commentKey ->
                                                if (likedCommentKeys.contains(commentKey)) {
                                                    likedCommentKeys = likedCommentKeys - commentKey
                                                } else {
                                                    likedCommentKeys = likedCommentKeys + commentKey
                                                    dislikedCommentKeys = dislikedCommentKeys - commentKey
                                                }
                                            },
                                            onToggleDislike = { commentKey ->
                                                if (dislikedCommentKeys.contains(commentKey)) {
                                                    dislikedCommentKeys = dislikedCommentKeys - commentKey
                                                } else {
                                                    dislikedCommentKeys = dislikedCommentKeys + commentKey
                                                    likedCommentKeys = likedCommentKeys - commentKey
                                                }
                                            },
                                            onReplyClick = { target ->
                                                replyTarget = target
                                            },
                                            onSeekTimestamp = onSeekTimestamp,
                                            onDeleteComment = onDeleteComment,
                                            onReportComment = onReportComment,
                                            onBlockUser = onBlockUser
                                        )

                                        if (nestedReplies.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 22.dp)
                                            ) {
                                                // YouTube hairline vertical branch connector line
                                                Box(
                                                    modifier = Modifier
                                                        .width(2.dp)
                                                        .fillMaxHeight()
                                                        .background(GlassBorder.copy(alpha = 0.5f))
                                                )
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    nestedReplies.forEach { reply ->
                                                        CommentEntryRow(
                                                            item = reply,
                                                            isNestedReply = true,
                                                            currentUserId = currentUserId,
                                                            postAuthorId = postAuthorId,
                                                            likedCommentKeys = likedCommentKeys,
                                                            dislikedCommentKeys = dislikedCommentKeys,
                                                            onToggleLike = { commentKey ->
                                                                if (likedCommentKeys.contains(commentKey)) {
                                                                    likedCommentKeys = likedCommentKeys - commentKey
                                                                } else {
                                                                    likedCommentKeys = likedCommentKeys + commentKey
                                                                    dislikedCommentKeys = dislikedCommentKeys - commentKey
                                                                }
                                                            },
                                                            onToggleDislike = { commentKey ->
                                                                if (dislikedCommentKeys.contains(commentKey)) {
                                                                    dislikedCommentKeys = dislikedCommentKeys - commentKey
                                                                } else {
                                                                    dislikedCommentKeys = dislikedCommentKeys + commentKey
                                                                    likedCommentKeys = likedCommentKeys - commentKey
                                                                }
                                                            },
                                                            onReplyClick = {
                                                                replyTarget = item
                                                            },
                                                            onSeekTimestamp = onSeekTimestamp,
                                                            onDeleteComment = onDeleteComment,
                                                            onReportComment = onReportComment,
                                                            onBlockUser = onBlockUser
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
                }
            }

            if (sendError != null) {
                Text(
                    text = sendError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = RubyError,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (attachedUri != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    AsyncImage(
                        model = attachedUri,
                        contentDescription = "Selected comment attachment",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = "Attached $attachedType",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        attachedUri = null
                        attachedType = ""
                    }) {
                        Text("Remove", color = RubyError)
                    }
                }
            }

            replyTarget?.let { target ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianElevated)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Replying to @${target.username}",
                        style = MaterialTheme.typography.labelMedium,
                        color = YoutubeRed
                    )
                    IconButton(
                        onClick = { replyTarget = null },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel reply", tint = MutedSilver, modifier = Modifier.size(16.dp))
                    }
                }
            }

            HorizontalDivider(color = GlassBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = ObsidianElevated,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (commentDraft.isEmpty()) {
                                Text(
                                    text = if (replyTarget != null) "Write a reply..." else "Comment...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSilver
                                )
                            }
                            BasicTextField(
                                value = commentDraft,
                                onValueChange = {
                                    commentDraft = it
                                    sendError = null
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = IvoryText),
                                cursorBrush = SolidColor(IvoryText),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("comment_input_field")
                            )
                        }
                        IconButton(
                            onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.size(28.dp).testTag("comment_attach_photo_button")
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = "Attach photo", tint = MutedSilver, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { gifPicker.launch(arrayOf("image/gif")) },
                            modifier = Modifier.size(28.dp).testTag("comment_attach_gif_button")
                        ) {
                            Icon(Icons.Outlined.GifBox, contentDescription = "Attach GIF", tint = MutedSilver, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                            modifier = Modifier.size(28.dp).testTag("comment_attach_video_button")
                        ) {
                            Icon(Icons.Outlined.Videocam, contentDescription = "Attach short video", tint = MutedSilver, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                val canSend = !isSending && (commentDraft.isNotBlank() || attachedUri != null)
                IconButton(
                    enabled = canSend,
                    onClick = {
                        val trimmed = commentDraft.trim()
                        val media = attachedUri
                        val type = attachedType
                        val parentId = replyTarget?.let { t ->
                            t.id.ifBlank { "${t.userId}_${t.createdAtMillis}" }
                        }.orEmpty()
                        val replyToName = replyTarget?.username.orEmpty()
                        if (trimmed.isNotEmpty() || media != null) {
                            isSending = true
                            sendError = null
                            onSendComment(trimmed, media, type, parentId, replyToName) { res ->
                                isSending = false
                                res.onSuccess {
                                    commentDraft = ""
                                    attachedUri = null
                                    attachedType = ""
                                    replyTarget = null
                                }.onFailure { err ->
                                    sendError = err.localizedMessage ?: "Failed to post comment."
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (canSend) IvoryText else ObsidianElevated)
                        .testTag("send_comment_button")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianVoid
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send comment",
                            tint = if (canSend) ObsidianVoid else MutedSilver,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }

    if (showGuidelinesDialog) {
        AlertDialog(
            onDismissRequest = { showGuidelinesDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Community Guidelines", fontWeight = FontWeight.Bold, color = IvoryText) },
            text = {
                Text(
                    "Be respectful in comments. Creators and authors can remove inappropriate or off-topic comments at any time.",
                    color = MutedSilver
                )
            },
            confirmButton = {
                TextButton(onClick = { showGuidelinesDialog = false }) {
                    Text("Got it", color = IvoryText)
                }
            }
        )
    }
}

@Composable
private fun CommentEntryRow(
    item: CommentItem,
    isNestedReply: Boolean,
    currentUserId: String,
    postAuthorId: String,
    likedCommentKeys: Set<String>,
    dislikedCommentKeys: Set<String>,
    onToggleLike: (String) -> Unit,
    onToggleDislike: (String) -> Unit,
    onReplyClick: (CommentItem) -> Unit,
    onSeekTimestamp: ((Long) -> Unit)?,
    onDeleteComment: (CommentItem) -> Unit,
    onReportComment: (CommentItem) -> Unit,
    onBlockUser: (CommentItem) -> Unit
) {
    val canDelete = item.userId == currentUserId ||
        (postAuthorId.isNotBlank() && postAuthorId == currentUserId) ||
        item.userId.isBlank()
    val isOtherUser = item.userId.isNotBlank() && item.userId != currentUserId
    var menuExpanded by remember { mutableStateOf(false) }

    val commentKey = item.id.ifBlank { "${item.userId}_${item.text.hashCode()}_${item.createdAtMillis}" }
    val isCommentLiked = likedCommentKeys.contains(commentKey)
    val isCommentDisliked = dislikedCommentKeys.contains(commentKey)
    val parsedTimestamps = remember(item.text) { extractTimestampsMs(item.text) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        VesperAvatar(
            avatarUrl = item.userAvatarUrl,
            fallbackName = item.username,
            size = if (isNestedReply) 26.dp else 32.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            val headerText = buildString {
                append("@${item.username}")
                if (isNestedReply && item.replyToUsername.isNotBlank()) {
                    append(" -> @${item.replyToUsername}")
                }
                append("  •  ${formatCommentAge(item.createdAtMillis)}")
            }
            Text(
                text = headerText,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSilver
            )
            if (item.text.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText
                )
            }
            if (parsedTimestamps.isNotEmpty() && onSeekTimestamp != null) {
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    parsedTimestamps.forEach { (label, ms) ->
                        Surface(
                            color = YoutubeRed.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSeekTimestamp(ms) }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = YoutubeRed,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            if (item.mediaUrl.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                val ext = if (item.mediaType == "gif") "gif" else "jpg"
                val mediaModel = rememberResolvedMediaModel(item.mediaUrl, defaultExt = ext)
                if (item.mediaType == "video") {
                    VesperVideoPlayer(
                        videoUrl = item.mediaUrl,
                        isActive = false,
                        isMuted = true,
                        showControls = true,
                        cropToFill = true,
                        modifier = Modifier
                            .width(190.dp)
                            .height(114.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    AsyncImage(
                        model = mediaModel,
                        contentDescription = "Comment attachment",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(180.dp)
                            .height(120.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianElevated)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clickable { onToggleLike(commentKey) }
                        .padding(vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = if (isCommentLiked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = "Like comment",
                        tint = if (isCommentLiked) IvoryText else MutedSilver,
                        modifier = Modifier.size(16.dp)
                    )
                    if (isCommentLiked) {
                        Text(
                            text = "1",
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryText
                        )
                    }
                }
                Icon(
                    imageVector = if (isCommentDisliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                    contentDescription = "Dislike comment",
                    tint = if (isCommentDisliked) IvoryText else MutedSilver,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onToggleDislike(commentKey) }
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable { onReplyClick(item) }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Reply to @${item.username}",
                        tint = MutedSilver,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Reply",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                }
            }
        }
        if (canDelete || isOtherUser) {
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("comment_menu_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Comment options",
                        tint = MutedSilver,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = ObsidianSurface
                ) {
                    if (isOtherUser) {
                        DropdownMenuItem(
                            text = { Text("Report Comment", color = IvoryText) },
                            leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null, tint = IvoryText) },
                            onClick = {
                                menuExpanded = false
                                onReportComment(item)
                            },
                            modifier = Modifier.testTag("report_comment_${item.id}")
                        )
                        DropdownMenuItem(
                            text = { Text("Block User", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = RubyError) },
                            onClick = {
                                menuExpanded = false
                                onBlockUser(item)
                            },
                            modifier = Modifier.testTag("block_comment_user_${item.id}")
                        )
                    }
                    if (canDelete) {
                        DropdownMenuItem(
                            text = { Text("Delete comment", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                            onClick = {
                                menuExpanded = false
                                onDeleteComment(item)
                            },
                            modifier = Modifier.testTag("delete_comment_${item.id}")
                        )
                    }
                }
            }
        }
    }
}

private fun extractTimestampsMs(text: String): List<Pair<String, Long>> {
    val regex = Regex("""\b(\d{1,2}):([0-5]\d)\b""")
    return regex.findAll(text).mapNotNull { match ->
        val mins = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
        val secs = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
        match.value to ((mins * 60L + secs) * 1000L)
    }.distinctBy { it.first }.take(3).toList()
}

private fun formatCommentAge(createdMillis: Long): String {
    if (createdMillis <= 0L) return "Just now"
    val diff = (System.currentTimeMillis() - createdMillis).coerceAtLeast(0L)
    val mins = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        else -> "${days}d ago"
    }
}
