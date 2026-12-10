package com.example.ui.feed

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CommentItem
import com.example.data.UiState
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    commentsState: UiState<List<CommentItem>>,
    currentUserId: String = "",
    postAuthorId: String = "",
    onDeleteComment: (CommentItem) -> Unit = {},
    onDismiss: () -> Unit,
    onSendComment: (text: String, mediaUri: Uri?, mediaTypeHint: String, onResult: (Result<Unit>) -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentDraft by remember { mutableStateOf("") }
    var attachedUri by remember { mutableStateOf<Uri?>(null) }
    var attachedType by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }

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
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .heightIn(min = 340.dp, max = 580.dp)
        ) {
            Text(
                text = "Comments",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = IvoryText,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            HorizontalDivider(color = GlassBorder)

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
                        val list = commentsState.data
                        if (list.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = YoutubeRed.copy(alpha = 0.7f),
                                    modifier = Modifier.size(36.dp)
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
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(list, key = { it.id.ifBlank { "${it.userId}_${it.text.hashCode()}_${it.createdAtMillis}" } }) { item ->
                                    val canDelete = item.userId == currentUserId ||
                                        (postAuthorId.isNotBlank() && postAuthorId == currentUserId) ||
                                        item.userId.isBlank()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        VesperAvatar(
                                            avatarUrl = item.userAvatarUrl,
                                            fallbackName = item.username,
                                            size = 34.dp
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "@${item.username}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = MutedSilver,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            )
                                            if (item.text.isNotBlank()) {
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = item.text,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = IvoryText
                                                )
                                            }
                                            if (item.mediaUrl.isNotBlank()) {
                                                Spacer(Modifier.height(6.dp))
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
                                        }
                                        if (canDelete) {
                                            IconButton(
                                                onClick = { onDeleteComment(item) },
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .testTag("delete_comment_${item.id}")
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
                            }
                        }
                    }
                }
            }

            if (sendError != null) {
                Text(
                    text = sendError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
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
                            .size(46.dp)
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

            HorizontalDivider(color = GlassBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = {
                        commentDraft = it
                        sendError = null
                    },
                    placeholder = { Text("Add a comment...", color = MutedSilver) },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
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
                        .testTag("comment_input_field")
                )
                IconButton(
                    onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.size(36.dp).testTag("comment_attach_photo_button")
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = "Attach photo", tint = MutedSilver)
                }
                IconButton(
                    onClick = { gifPicker.launch(arrayOf("image/gif")) },
                    modifier = Modifier.size(36.dp).testTag("comment_attach_gif_button")
                ) {
                    Icon(Icons.Outlined.GifBox, contentDescription = "Attach GIF", tint = MutedSilver)
                }
                IconButton(
                    onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                    modifier = Modifier.size(36.dp).testTag("comment_attach_video_button")
                ) {
                    Icon(Icons.Outlined.Videocam, contentDescription = "Attach short video", tint = MutedSilver)
                }
                IconButton(
                    enabled = !isSending && (commentDraft.isNotBlank() || attachedUri != null),
                    onClick = {
                        val trimmed = commentDraft.trim()
                        val media = attachedUri
                        val type = attachedType
                        if (trimmed.isNotEmpty() || media != null) {
                            isSending = true
                            sendError = null
                            onSendComment(trimmed, media, type) { res ->
                                isSending = false
                                res.onSuccess {
                                    commentDraft = ""
                                    attachedUri = null
                                    attachedType = ""
                                }.onFailure { err ->
                                    sendError = err.localizedMessage ?: "Failed to post comment."
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(YoutubeRed)
                        .border(1.dp, YoutubeRed, CircleShape)
                        .testTag("send_comment_button")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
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
    }
}
