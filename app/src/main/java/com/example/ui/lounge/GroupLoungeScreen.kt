package com.example.ui.lounge

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import coil.compose.AsyncImage
import com.example.data.GroupMessage
import com.example.data.GroupRoom
import com.example.data.TelegramMediaCache
import com.example.data.UiState
import com.example.data.VoiceParticipant
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.AnimatedVoiceOrb
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.LuxuryEmptyStateCard
import com.example.ui.components.PremiumGlassIconButton
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperTextField
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuxuryGradientBrush
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupLoungeScreen(
    currentUserId: String,
    currentUserDisplayName: String = "You",
    groupsState: UiState<List<GroupRoom>>,
    isRefreshingGroups: Boolean = false,
    selectedGroup: GroupRoom?,
    messagesState: UiState<List<GroupMessage>>,
    nameSticker: String = "❄️",
    typingUsers: List<String> = emptyList(),
    activeVoiceGroupId: String?,
    voiceParticipants: List<VoiceParticipant>,
    isVoiceMuted: Boolean,
    isVoiceCameraOn: Boolean = false,
    isSpeakerOn: Boolean,
    localSpeakingLevel: Float,
    voiceError: String? = null,
    isRecordingVoiceNote: Boolean,
    onRefreshGroups: () -> Unit = {},
    onClearVoiceError: () -> Unit = {},
    onOpenGroup: (GroupRoom) -> Unit,
    onCloseGroup: () -> Unit,
    onCreateGroup: (name: String, topic: String, password: String?, onResult: (Result<String>) -> Unit) -> Unit,
    onUpdateGroupPassword: (groupId: String, newPassword: String?, onResult: (Result<Unit>) -> Unit) -> Unit = { _, _, _ -> },
    onDeleteGroup: (String) -> Unit = {},
    onSendGroupText: (groupId: String, text: String, mediaUri: Uri?, mediaTypeHint: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onDeleteGroupMessage: (groupId: String, messageId: String) -> Unit = { _, _ -> },
    onSelectNameSticker: (String) -> Unit = {},
    onSetTyping: (groupId: String, isTyping: Boolean) -> Unit = { _, _ -> },
    onStartVoiceNote: () -> Boolean,
    onStopAndSendVoiceNote: (groupId: String) -> Unit,
    onCancelVoiceNote: () -> Unit,
    onJoinVoiceRoom: (groupId: String) -> Unit,
    onToggleVoiceMute: () -> Unit,
    onToggleVoiceCamera: () -> Unit = {},
    onSetVoiceCameraEnabled: (Boolean) -> Unit = {},
    onToggleVoiceSpeaker: () -> Unit,
    onLeaveVoiceRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var groupPendingDelete by remember { mutableStateOf<GroupRoom?>(null) }
    var groupPendingUnlock by remember { mutableStateOf<GroupRoom?>(null) }
    var groupPendingPasswordEdit by remember { mutableStateOf<GroupRoom?>(null) }
    var unlockedGroupIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val tryEnterGroup: (GroupRoom) -> Unit = { room ->
        val canBypassLock = !room.isPasswordProtected ||
            room.creatorId == currentUserId ||
            unlockedGroupIds.contains(room.id)
        if (canBypassLock) {
            onOpenGroup(room)
        } else {
            groupPendingUnlock = room
        }
    }

    if (selectedGroup != null) {
        BackHandler { onCloseGroup() }
        GroupRoomDetailView(
            group = selectedGroup,
            currentUserId = currentUserId,
            currentUserDisplayName = currentUserDisplayName,
            messagesState = messagesState,
            nameSticker = nameSticker,
            typingUsers = typingUsers,
            isVoiceJoinedHere = activeVoiceGroupId == selectedGroup.id,
            voiceParticipants = if (activeVoiceGroupId == selectedGroup.id) voiceParticipants else emptyList(),
            isVoiceMuted = isVoiceMuted,
            isVoiceCameraOn = isVoiceCameraOn,
            isSpeakerOn = isSpeakerOn,
            localSpeakingLevel = localSpeakingLevel,
            voiceError = voiceError,
            isRecordingVoiceNote = isRecordingVoiceNote,
            onBack = onCloseGroup,
            onRequestManagePassword = { groupPendingPasswordEdit = selectedGroup },
            onRequestDeleteGroup = { groupPendingDelete = selectedGroup },
            onClearVoiceError = onClearVoiceError,
            onSelectNameSticker = onSelectNameSticker,
            onSetTyping = { isTyping -> onSetTyping(selectedGroup.id, isTyping) },
            onSendText = { text, mediaUri, mediaTypeHint, onResult ->
                onSendGroupText(selectedGroup.id, text, mediaUri, mediaTypeHint, onResult)
            },
            onDeleteMessage = { msgId -> onDeleteGroupMessage(selectedGroup.id, msgId) },
            onStartVoiceNote = onStartVoiceNote,
            onStopAndSendVoiceNote = { onStopAndSendVoiceNote(selectedGroup.id) },
            onCancelVoiceNote = onCancelVoiceNote,
            onJoinVoice = { onJoinVoiceRoom(selectedGroup.id) },
            onToggleVoiceMute = onToggleVoiceMute,
            onToggleVoiceCamera = onToggleVoiceCamera,
            onSetVoiceCameraEnabled = onSetVoiceCameraEnabled,
            onToggleVoiceSpeaker = onToggleVoiceSpeaker,
            onLeaveVoice = onLeaveVoiceRoom,
            modifier = modifier
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianVoid)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Group Lounge",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = IvoryText
                    )
                    Text(
                        text = "Open & Password Groups • Live Voice & Face Call",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                }
                Surface(
                    color = IvoryText,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showCreateGroupDialog = true }
                        .testTag("create_group_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = ObsidianVoid, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "New Group",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianVoid
                        )
                    }
                }
            }

            HorizontalDivider(color = GlassBorderSubtle, thickness = 0.6.dp)

            PullToRefreshBox(
                isRefreshing = isRefreshingGroups,
                onRefresh = onRefreshGroups,
                modifier = Modifier.fillMaxSize()
            ) {
                when (groupsState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = YoutubeRed)
                        }
                    }
                    is UiState.Error -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = groupsState.message,
                                color = RubyError,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                    is UiState.Success -> {
                        val groups = groupsState.data
                        if (groups.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                LuxuryEmptyStateCard(
                                    title = "No Groups Yet",
                                    subtitle = "Create an Open or Password-protected group to talk live with voice, live camera face preview, and media chat.",
                                    icon = Icons.Outlined.Groups,
                                    ctaText = "Create Group",
                                    onCtaClick = { showCreateGroupDialog = true },
                                    modifier = Modifier.widthIn(max = 520.dp),
                                    testTag = "lounge_empty_create_cta"
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(groups, key = { it.id }) { room ->
                                    val isLiveHere = activeVoiceGroupId == room.id
                                    val isGroupOwner = room.creatorId == currentUserId || room.creatorId.isBlank()
                                    val isLockedForMe = room.isPasswordProtected &&
                                        !isGroupOwner &&
                                        !unlockedGroupIds.contains(room.id)

                                    FrostedGlassCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 600.dp)
                                            .clickable { tryEnterGroup(room) }
                                            .testTag("group_card_${room.id}"),
                                        shape = RoundedCornerShape(14.dp),
                                        borderBrush = if (isLiveHere) LuxuryGradientBrush else Brush.linearGradient(
                                            listOf(GlassBorder, GlassBorder)
                                        ),
                                        contentPadding = PaddingValues(13.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isLiveHere) YoutubeRed.copy(alpha = 0.14f)
                                                        else ObsidianElevated
                                                    )
                                                    .border(
                                                        width = 1.dp,
                                                        color = if (isLiveHere) YoutubeRed else GlassBorder,
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = when {
                                                        isLiveHere -> Icons.Filled.GraphicEq
                                                        room.isPasswordProtected -> Icons.Outlined.Lock
                                                        else -> Icons.Outlined.Forum
                                                    },
                                                    contentDescription = null,
                                                    tint = if (isLiveHere || room.isPasswordProtected) YoutubeRed else IvoryText,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }

                                            Spacer(Modifier.width(12.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = room.name,
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = IvoryText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Surface(
                                                        color = if (room.isPasswordProtected) {
                                                            YoutubeRed.copy(alpha = 0.14f)
                                                        } else {
                                                            EmeraldSuccess.copy(alpha = 0.14f)
                                                        },
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = if (room.isPasswordProtected) "Locked" else "Open",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = if (room.isPasswordProtected) YoutubeRed else EmeraldSuccess,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                    if (isLiveHere) {
                                                        Surface(
                                                            color = EmeraldSuccess.copy(alpha = 0.16f),
                                                            shape = RoundedCornerShape(6.dp)
                                                        ) {
                                                            Text(
                                                                text = "LIVE",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = EmeraldSuccess,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = room.topic,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MutedSilver,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (room.lastMessagePreview.isNotBlank()) {
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = room.lastMessagePreview,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MutedSilver,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            Spacer(Modifier.width(8.dp))

                                            Surface(
                                                color = if (isLiveHere) EmeraldSuccess else ObsidianElevated,
                                                shape = RoundedCornerShape(16.dp),
                                                border = if (!isLiveHere) BorderStroke(0.8.dp, GlassBorder) else null,
                                                modifier = Modifier
                                                    .height(30.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable { tryEnterGroup(room) }
                                                    .testTag("join_group_card_button_${room.id}")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 10.dp)
                                                ) {
                                                    if (isLockedForMe) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Lock,
                                                            contentDescription = null,
                                                            tint = IvoryText,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                    }
                                                    Text(
                                                        text = if (isLiveHere) "Live" else "Join",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isLiveHere) Color.White else IvoryText
                                                    )
                                                }
                                            }

                                            if (isGroupOwner) {
                                                var menuExpanded by remember { mutableStateOf(false) }
                                                Box {
                                                    IconButton(
                                                        onClick = { menuExpanded = true },
                                                        modifier = Modifier.testTag("group_menu_${room.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.MoreVert,
                                                            contentDescription = "Group options",
                                                            tint = MutedSilver,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    DropdownMenu(
                                                        expanded = menuExpanded,
                                                        onDismissRequest = { menuExpanded = false },
                                                        containerColor = ObsidianSurface
                                                    ) {
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    text = if (room.isPasswordProtected) "Change / Remove Password" else "Add Password",
                                                                    color = IvoryText
                                                                )
                                                            },
                                                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = IvoryText) },
                                                            onClick = {
                                                                menuExpanded = false
                                                                groupPendingPasswordEdit = room
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Delete group", color = RubyError) },
                                                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                                                            onClick = {
                                                                menuExpanded = false
                                                                groupPendingDelete = room
                                                            },
                                                            modifier = Modifier.testTag("delete_group_${room.id}")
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
        }
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            onDismiss = { showCreateGroupDialog = false },
            onCreate = { name, topic, password, onDone ->
                onCreateGroup(name, topic, password) { res ->
                    onDone(res)
                    if (res.isSuccess) showCreateGroupDialog = false
                }
            }
        )
    }

    val unlockTarget = groupPendingUnlock
    if (unlockTarget != null) {
        JoinGroupPasswordDialog(
            group = unlockTarget,
            onDismiss = { groupPendingUnlock = null },
            onUnlocked = {
                unlockedGroupIds = unlockedGroupIds + unlockTarget.id
                groupPendingUnlock = null
                onOpenGroup(unlockTarget)
            }
        )
    }

    val passwordEditTarget = groupPendingPasswordEdit
    if (passwordEditTarget != null) {
        ManageGroupPasswordDialog(
            group = passwordEditTarget,
            onDismiss = { groupPendingPasswordEdit = null },
            onSave = { nextPassword, onDone ->
                onUpdateGroupPassword(passwordEditTarget.id, nextPassword) { res ->
                    onDone(res)
                    if (res.isSuccess) groupPendingPasswordEdit = null
                }
            }
        )
    }

    val deleteTarget = groupPendingDelete
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { groupPendingDelete = null },
            containerColor = ObsidianSurface,
            titleContentColor = IvoryText,
            title = { Text("Delete Group?", fontWeight = FontWeight.Bold) },
            text = { Text("This will remove \"${deleteTarget.name}\" and its chat history.", color = MutedSilver) },
            confirmButton = {
                Button(
                    onClick = {
                        groupPendingDelete = null
                        onDeleteGroup(deleteTarget.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RubyError, contentColor = Color.White)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { groupPendingDelete = null }) {
                    Text("Cancel", color = MutedSilver)
                }
            }
        )
    }
}

private val DiscordChatBg = Color(0xFF313338)
private val DiscordHeaderBg = Color(0xFF2B2D31)
private val DiscordComposerBg = Color(0xFF383A40)
private val DiscordDividerColor = Color(0xFF232428)
private val DiscordNameWhite = Color(0xFFF2F3F5)
private val DiscordTextPrimary = Color(0xFFDBDEE1)
private val DiscordMutedMeta = Color(0xFF949BA4)
private val DiscordTypingColor = Color(0xFFB5BAC1)
private val DiscordAccentBlurple = Color(0xFF5865F2)

private val GroupNameStickers = listOf(
    "", "❄️", "🔥", "👑", "⭐", "💎",
    "🍀", "⚡", "🦋", "🎮", "🎧", "🌸",
    "🐉", "🌙", "❤️", "✨", "🚀", "💀",
    "🎯", "🎵", "🐺", "🧊", "🏆", "💫"
)

@Composable
private fun GroupRoomDetailView(
    group: GroupRoom,
    currentUserId: String,
    currentUserDisplayName: String = "You",
    messagesState: UiState<List<GroupMessage>>,
    nameSticker: String = "❄️",
    typingUsers: List<String> = emptyList(),
    isVoiceJoinedHere: Boolean,
    voiceParticipants: List<VoiceParticipant>,
    isVoiceMuted: Boolean,
    isVoiceCameraOn: Boolean,
    isSpeakerOn: Boolean,
    localSpeakingLevel: Float,
    voiceError: String?,
    isRecordingVoiceNote: Boolean,
    onBack: () -> Unit,
    onRequestManagePassword: () -> Unit = {},
    onRequestDeleteGroup: () -> Unit = {},
    onClearVoiceError: () -> Unit,
    onSelectNameSticker: (String) -> Unit = {},
    onSetTyping: (Boolean) -> Unit = {},
    onSendText: (String, Uri?, String, (Result<Unit>) -> Unit) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onStartVoiceNote: () -> Boolean,
    onStopAndSendVoiceNote: () -> Unit,
    onCancelVoiceNote: () -> Unit,
    onJoinVoice: () -> Unit,
    onToggleVoiceMute: () -> Unit,
    onToggleVoiceCamera: () -> Unit,
    onSetVoiceCameraEnabled: (Boolean) -> Unit,
    onToggleVoiceSpeaker: () -> Unit,
    onLeaveVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var messageDraft by remember { mutableStateOf("") }
    var attachedUri by remember { mutableStateOf<Uri?>(null) }
    var attachedType by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }
    var micPermissionError by remember { mutableStateOf<String?>(null) }
    var pendingPermissionAction by remember { mutableStateOf<String?>(null) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var showCallChatMode by remember(group.id, isVoiceJoinedHere) { mutableStateOf(false) }
    var showStickerPicker by remember { mutableStateOf(false) }
    var showAttachmentTray by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedUri = uri
            attachedType = "image"
        }
    }
    val gifPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            attachedUri = uri
            attachedType = "gif"
        }
    }
    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedUri = uri
            attachedType = "video"
        }
    }

    LaunchedEffect(isRecordingVoiceNote) {
        if (isRecordingVoiceNote) {
            recordingSeconds = 0
            while (true) {
                delay(1000L)
                recordingSeconds += 1
            }
        } else {
            recordingSeconds = 0
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionError = null
            when (pendingPermissionAction) {
                "join_voice" -> onJoinVoice()
                "voice_note" -> onStartVoiceNote()
            }
        } else {
            micPermissionError = "Microphone permission is required for live talk and voice notes."
        }
        pendingPermissionAction = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionError = null
            onSetVoiceCameraEnabled(true)
        } else {
            micPermissionError = "Camera permission is needed to show your face in the live group."
        }
    }

    val videoCallPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val camGranted = results[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (micGranted) {
            micPermissionError = null
            onJoinVoice()
            if (camGranted) {
                onSetVoiceCameraEnabled(true)
            } else {
                micPermissionError = "Joined voice; allow Camera permission to show your face."
            }
        } else {
            micPermissionError = "Microphone permission is required to join live call."
        }
    }

    val ensureMicPermissionThen: (String, () -> Unit) -> Unit = { actionKey, block ->
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            micPermissionError = null
            block()
        } else {
            pendingPermissionAction = actionKey
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val joinWithFace: () -> Unit = {
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (micGranted && camGranted) {
            micPermissionError = null
            onJoinVoice()
            onSetVoiceCameraEnabled(true)
        } else {
            val needed = buildList {
                if (!micGranted) add(Manifest.permission.RECORD_AUDIO)
                if (!camGranted) add(Manifest.permission.CAMERA)
            }.toTypedArray()
            videoCallPermissionsLauncher.launch(needed)
        }
    }

    val toggleCameraSafe: () -> Unit = {
        if (isVoiceCameraOn) {
            onToggleVoiceCamera()
        } else {
            val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            if (camGranted) {
                micPermissionError = null
                onSetVoiceCameraEnabled(true)
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // Live typing indicator broadcast: clear automatically after 3.5s idle or leaving room
    LaunchedEffect(group.id, messageDraft) {
        if (messageDraft.isNotBlank()) {
            onSetTyping(true)
            delay(3_500L)
            onSetTyping(false)
        } else {
            onSetTyping(false)
        }
    }
    DisposableEffect(group.id) {
        onDispose { onSetTyping(false) }
    }

    val channelSlug = remember(group.name) {
        group.name.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), "-").ifBlank { "general" }
    }

    BackHandler(enabled = isVoiceJoinedHere && showCallChatMode) {
        showCallChatMode = false
    }

    if (showStickerPicker) {
        NameStickerPickerDialog(
            displayName = currentUserDisplayName,
            selectedSticker = nameSticker,
            onSelectSticker = { sticker ->
                onSelectNameSticker(sticker)
            },
            onDismiss = { showStickerPicker = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DiscordChatBg)
            .imePadding()
    ) {
        // Discord-style Dark Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DiscordHeaderBg)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("group_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to groups",
                    tint = DiscordNameWhite
                )
            }
            Spacer(Modifier.width(2.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "#",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = DiscordMutedMeta
                    )
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = DiscordNameWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = if (group.isPasswordProtected) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                        contentDescription = if (group.isPasswordProtected) "Password protected" else "Open group",
                        tint = if (group.isPasswordProtected) YoutubeRed else EmeraldSuccess,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (group.topic.isNotBlank()) {
                    Text(
                        text = group.topic,
                        style = MaterialTheme.typography.labelSmall,
                        color = DiscordMutedMeta,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            // Name Sticker Badge Picker (48dp touch target)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DiscordComposerBg)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                    .clickable { showStickerPicker = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = "Choose name sticker" }
                    .testTag("group_sticker_picker_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = nameSticker.ifBlank { "✨" },
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Badge",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = DiscordTextPrimary
                    )
                }
            }
            if (group.creatorId == currentUserId || group.creatorId.isBlank()) {
                var detailMenuOpen by remember { mutableStateOf(false) }
                Box {
                    IconButton(
                        onClick = { detailMenuOpen = true },
                        modifier = Modifier.testTag("group_detail_menu_button")
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Group options", tint = DiscordNameWhite)
                    }
                    DropdownMenu(
                        expanded = detailMenuOpen,
                        onDismissRequest = { detailMenuOpen = false },
                        containerColor = DiscordHeaderBg
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (group.isPasswordProtected) "Change / Remove Password" else "Add Password",
                                    color = DiscordNameWhite
                                )
                            },
                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = DiscordNameWhite) },
                            onClick = {
                                detailMenuOpen = false
                                onRequestManagePassword()
                            },
                            modifier = Modifier.testTag("group_detail_password_button")
                        )
                        DropdownMenuItem(
                            text = { Text("Delete group", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                            onClick = {
                                detailMenuOpen = false
                                onRequestDeleteGroup()
                            },
                            modifier = Modifier.testTag("group_detail_delete_button")
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = DiscordDividerColor, thickness = 1.dp)

        val activeVoiceError = micPermissionError ?: voiceError
        AnimatedVisibility(visible = !activeVoiceError.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activeVoiceError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = RubyError,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    micPermissionError = null
                    onClearVoiceError()
                }) {
                    Text("Dismiss", color = RubyError)
                }
            }
        }

        if (isVoiceJoinedHere && !showCallChatMode) {
            val hasCamPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            DiscordGroupCallStage(
                groupName = group.name,
                currentUserId = currentUserId,
                participants = voiceParticipants,
                isVoiceMuted = isVoiceMuted,
                isVoiceCameraOn = isVoiceCameraOn,
                hasCameraPermission = hasCamPermission,
                isSpeakerOn = isSpeakerOn,
                localSpeakingLevel = localSpeakingLevel,
                useFrontCamera = useFrontCamera,
                onFlipCamera = { useFrontCamera = !useFrontCamera },
                onToggleMute = onToggleVoiceMute,
                onToggleCamera = toggleCameraSafe,
                onToggleSpeaker = onToggleVoiceSpeaker,
                onOpenChat = { showCallChatMode = true },
                onLeaveVoice = onLeaveVoice,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else {
            // Compact flat Discord-style live voice strip
            Surface(
                color = DiscordHeaderBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (isVoiceJoinedHere) EmeraldSuccess.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.06f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhoneInTalk,
                        contentDescription = null,
                        tint = if (isVoiceJoinedHere) EmeraldSuccess else DiscordTypingColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isVoiceJoinedHere) {
                                "Live Call • ${voiceParticipants.size.coerceAtLeast(1)} active"
                            } else {
                                "Live Voice & Video"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isVoiceJoinedHere) EmeraldSuccess else DiscordNameWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isVoiceJoinedHere) {
                                "Tap Return to view live call"
                            } else {
                                "HD noise-gated audio"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = DiscordMutedMeta,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isVoiceJoinedHere) {
                        Button(
                            onClick = { showCallChatMode = false },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("return_to_call_grid_button")
                        ) {
                            Text("Return", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    } else {
                        Button(
                            onClick = { ensureMicPermissionThen("join_voice", onJoinVoice) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF248046), contentColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("join_voice_room_button")
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Voice", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        IconButton(
                            onClick = joinWithFace,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(DiscordComposerBg)
                                .testTag("join_voice_with_face_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Videocam,
                                contentDescription = "Join with video",
                                tint = DiscordNameWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

        // Discord-style Flat Messages Stream
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(DiscordChatBg)
        ) {
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(DiscordComposerBg)
                    ) {
                        Text(
                            text = "#",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = DiscordNameWhite
                        )
                    }
                    Text(
                        text = "Welcome to #$channelSlug!",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = DiscordNameWhite
                    )
                    Text(
                        text = "Say hello, share videos or GIFs, or pick a name badge from the header.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DiscordMutedMeta
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(messages, key = { it.id.ifBlank { "${it.senderId}_${it.text.hashCode()}" } }) { msg ->
                        val isMine = msg.senderId == currentUserId
                        val canDelete = (isMine || group.creatorId == currentUserId) && msg.id.isNotBlank()
                        GroupMessageRow(
                            message = msg,
                            isMine = isMine,
                            canDelete = canDelete,
                            onDelete = { onDeleteMessage(msg.id) }
                        )
                    }
                }
            }
        }

        // Recording banner
        AnimatedVisibility(visible = isRecordingVoiceNote) {
            Surface(
                color = YoutubeRed.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, YoutubeRed.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = YoutubeRed)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Recording HD Voice... ${recordingSeconds}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = IvoryText
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onCancelVoiceNote) {
                            Text("Discard", color = MutedSilver)
                        }
                        Button(
                            onClick = onStopAndSendVoiceNote,
                            colors = ButtonDefaults.buttonColors(containerColor = YoutubeRed, contentColor = Color.White),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Send", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Attachment Preview Chip
        AnimatedVisibility(visible = !sendError.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
            ) {
                Text(
                    text = sendError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = RubyError,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { sendError = null }) {
                    Text("Dismiss", color = RubyError)
                }
            }
        }
        if (attachedUri != null) {
            val previewUri = attachedUri!!
            var localVideoPreview by remember(previewUri, attachedType) { mutableStateOf<Bitmap?>(null) }
            LaunchedEffect(previewUri, attachedType) {
                if (attachedType.equals("video", ignoreCase = true)) {
                    localVideoPreview = withContext(Dispatchers.IO) {
                        val retriever = MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(context, previewUri)
                            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        } catch (_: Throwable) {
                            null
                        } finally {
                            runCatching { retriever.release() }
                        }
                    }
                } else {
                    localVideoPreview = null
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF141418))
                ) {
                    if (attachedType.equals("video", ignoreCase = true)) {
                        val bmp = localVideoPreview
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Selected video preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.28f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        AsyncImage(
                            model = previewUri,
                            contentDescription = "Chat media attachment",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Text(
                    text = if (isSending) {
                        if (attachedType.equals("video", ignoreCase = true)) "Uploading video..." else "Uploading $attachedType..."
                    } else {
                        "Ready to send $attachedType"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    enabled = !isSending,
                    onClick = {
                        attachedUri = null
                        attachedType = ""
                        sendError = null
                    }
                ) {
                    Text("Remove", color = RubyError)
                }
            }
        }

        // Discord-style Bottom Composer Bar + Expandable Media Tray + Typing Animation Below
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DiscordChatBg)
                .padding(horizontal = 12.dp)
                .padding(top = 4.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AnimatedVisibility(visible = showAttachmentTray) {
                Surface(
                    color = DiscordHeaderBg,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showAttachmentTray = false
                                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("lounge_attach_photo_button")
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = "Send photo", tint = DiscordTextPrimary, modifier = Modifier.size(22.dp))
                            Text("Photo", style = MaterialTheme.typography.labelSmall, color = DiscordMutedMeta)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showAttachmentTray = false
                                    gifPicker.launch(arrayOf("image/gif"))
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("lounge_attach_gif_button")
                        ) {
                            Icon(Icons.Outlined.GifBox, contentDescription = "Send GIF", tint = DiscordTextPrimary, modifier = Modifier.size(22.dp))
                            Text("GIF", style = MaterialTheme.typography.labelSmall, color = DiscordMutedMeta)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showAttachmentTray = false
                                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("lounge_attach_video_button")
                        ) {
                            Icon(Icons.Outlined.Videocam, contentDescription = "Send short video", tint = DiscordTextPrimary, modifier = Modifier.size(22.dp))
                            Text("Video", style = MaterialTheme.typography.labelSmall, color = DiscordMutedMeta)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showAttachmentTray = false
                                    showStickerPicker = true
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(nameSticker.ifBlank { "✨" }, fontSize = 19.sp)
                            Text("Sticker", style = MaterialTheme.typography.labelSmall, color = DiscordMutedMeta)
                        }
                    }
                }
            }

            // Rounded pill bar: (+)  Message #channel   [Mic] [Send]
            Surface(
                color = DiscordComposerBg,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showAttachmentTray = !showAttachmentTray },
                        modifier = Modifier.testTag("group_composer_plus_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (showAttachmentTray) DiscordNameWhite else DiscordTypingColor)
                        ) {
                            Icon(
                                imageVector = if (showAttachmentTray) Icons.Filled.Close else Icons.Filled.Add,
                                contentDescription = "Attach media",
                                tint = DiscordChatBg,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 12.dp)
                    ) {
                        if (messageDraft.isEmpty()) {
                            Text(
                                text = "Message #$channelSlug",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DiscordMutedMeta,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = messageDraft,
                            onValueChange = { messageDraft = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = DiscordTextPrimary),
                            cursorBrush = SolidColor(DiscordNameWhite),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("group_message_input")
                        )
                    }

                    IconButton(
                        onClick = {
                            if (isRecordingVoiceNote) {
                                onStopAndSendVoiceNote()
                            } else {
                                ensureMicPermissionThen("voice_note") { onStartVoiceNote() }
                            }
                        },
                        modifier = Modifier.testTag("group_voice_note_button")
                    ) {
                        Icon(
                            imageVector = if (isRecordingVoiceNote) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = "Record voice message",
                            tint = if (isRecordingVoiceNote) YoutubeRed else DiscordTypingColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    val canSend = !isSending && (messageDraft.isNotBlank() || attachedUri != null)
                    IconButton(
                        enabled = canSend,
                        onClick = {
                            val txt = messageDraft.trim()
                            val media = attachedUri
                            val type = attachedType
                            if (txt.isNotEmpty() || media != null) {
                                isSending = true
                                sendError = null
                                onSetTyping(false)
                                onSendText(txt, media, type) { res ->
                                    isSending = false
                                    if (res.isSuccess) {
                                        messageDraft = ""
                                        attachedUri = null
                                        attachedType = ""
                                        sendError = null
                                        showAttachmentTray = false
                                    } else {
                                        sendError = res.exceptionOrNull()?.localizedMessage ?: "Failed to upload media. Please try again."
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag("group_send_message_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canSend || isSending) DiscordAccentBlurple
                                    else Color.White.copy(alpha = 0.08f)
                                )
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send message",
                                    tint = if (canSend) Color.White else DiscordMutedMeta,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Live Typing Animation Indicator directly BELOW the composer (matching Discord)
            DiscordTypingIndicatorBar(
                typingUsers = typingUsers,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 20.dp)
                    .padding(horizontal = 6.dp)
            )
        }
    }
}
}

private fun formatDiscordTimestamp(timestamp: Timestamp?): String {
    val millis = timestamp?.toDate()?.time ?: return ""
    val now = Calendar.getInstance()
    val msg = Calendar.getInstance().apply { timeInMillis = millis }
    val timeText = SimpleDateFormat("h:mm a", Locale.US).format(Date(millis))
    val sameYear = now.get(Calendar.YEAR) == msg.get(Calendar.YEAR)
    val dayDiff = if (sameYear) {
        now.get(Calendar.DAY_OF_YEAR) - msg.get(Calendar.DAY_OF_YEAR)
    } else {
        99
    }
    return when (dayDiff) {
        0 -> "Today at $timeText"
        1 -> "Yesterday at $timeText"
        else -> SimpleDateFormat("MMM d 'at' h:mm a", Locale.US).format(Date(millis))
    }
}

@Composable
private fun DiscordTypingIndicatorBar(
    typingUsers: List<String>,
    modifier: Modifier = Modifier
) {
    if (typingUsers.isEmpty()) {
        Spacer(modifier = modifier)
        return
    }
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "typing_phase"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.testTag("group_typing_indicator")
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { index ->
                val dist = kotlin.math.abs(phase - index.toFloat()).let { d ->
                    minOf(d, 3f - d)
                }
                val pulse = (1f - dist).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .graphicsLayer {
                            translationY = -pulse * 3.5f
                            alpha = 0.45f + pulse * 0.55f
                        }
                        .clip(CircleShape)
                        .background(DiscordNameWhite)
                )
            }
        }
        val label = buildAnnotatedString {
            when {
                typingUsers.size == 1 -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = DiscordNameWhite)) {
                        append(typingUsers[0])
                    }
                    withStyle(SpanStyle(color = DiscordTypingColor)) {
                        append(" is typing...")
                    }
                }
                typingUsers.size == 2 -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = DiscordNameWhite)) {
                        append(typingUsers[0])
                    }
                    withStyle(SpanStyle(color = DiscordTypingColor)) {
                        append(" and ")
                    }
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = DiscordNameWhite)) {
                        append(typingUsers[1])
                    }
                    withStyle(SpanStyle(color = DiscordTypingColor)) {
                        append(" are typing...")
                    }
                }
                else -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = DiscordTypingColor)) {
                        append("Several people are typing...")
                    }
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NameStickerPickerDialog(
    displayName: String,
    selectedSticker: String,
    onSelectSticker: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DiscordHeaderBg,
        title = {
            Text(
                text = "Name Sticker Badge",
                color = DiscordNameWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Pick a sticker to appear next to your name on every group message.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DiscordMutedMeta
                )
                // Live Discord-style preview row
                Surface(
                    color = DiscordChatBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VesperAvatar(
                            avatarUrl = "",
                            fallbackName = displayName,
                            size = 34.dp
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = displayName.ifBlank { "You" },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = DiscordNameWhite
                                )
                                if (selectedSticker.isNotBlank()) {
                                    Text(text = selectedSticker, fontSize = 14.sp)
                                }
                                Text(
                                    text = "Today at now",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = DiscordMutedMeta
                                )
                            }
                            Text(
                                text = "Hey everyone!",
                                style = MaterialTheme.typography.bodySmall,
                                color = DiscordTextPrimary
                            )
                        }
                    }
                }
                // Sticker grid (6 per row)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GroupNameStickers.chunked(6).forEach { rowStickers ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowStickers.forEach { sticker ->
                                val isSelected = sticker == selectedSticker
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) DiscordAccentBlurple.copy(alpha = 0.28f)
                                            else DiscordComposerBg
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) DiscordAccentBlurple else Color.White.copy(alpha = 0.06f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onSelectSticker(sticker) }
                                        .testTag("sticker_option_${if (sticker.isEmpty()) "none" else sticker.hashCode()}")
                                ) {
                                    if (sticker.isEmpty()) {
                                        Text(
                                            text = "Off",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DiscordMutedMeta
                                        )
                                    } else {
                                        Text(text = sticker, fontSize = 20.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = DiscordAccentBlurple, contentColor = Color.White)
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun GroupMessageRow(
    message: GroupMessage,
    isMine: Boolean,
    canDelete: Boolean,
    onDelete: () -> Unit
) {
    val displayName = remember(message.senderName, message.senderUsername, isMine) {
        when {
            message.senderName.isNotBlank() -> message.senderName
            message.senderUsername.isNotBlank() -> message.senderUsername
            isMine -> "You"
            else -> "Member"
        }
    }
    val timestampLabel = remember(message.createdAt) { formatDiscordTimestamp(message.createdAt) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        VesperAvatar(
            avatarUrl = message.senderAvatarUrl,
            fallbackName = displayName,
            size = 40.dp
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        ),
                        color = DiscordNameWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (message.senderSticker.isNotBlank()) {
                        Text(
                            text = message.senderSticker,
                            fontSize = 14.sp
                        )
                    }
                    if (timestampLabel.isNotBlank()) {
                        Text(
                            text = timestampLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = DiscordMutedMeta,
                            maxLines = 1
                        )
                    }
                }
                if (canDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete message",
                        tint = DiscordMutedMeta.copy(alpha = 0.75f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(18.dp)
                            .clickable(onClick = onDelete)
                            .testTag("delete_group_msg_${message.id}")
                    )
                }
            }

            if (message.text.isNotBlank()) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    ),
                    color = DiscordTextPrimary
                )
            }

            if (message.mediaUrl.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                val cleanMediaLower = message.mediaUrl.lowercase()
                val isVideoMsg = message.mediaType.equals("video", ignoreCase = true) ||
                    cleanMediaLower.endsWith(".mp4") ||
                    cleanMediaLower.endsWith(".mov") ||
                    cleanMediaLower.endsWith(".mkv") ||
                    cleanMediaLower.endsWith(".webm")
                val ext = if (message.mediaType.equals("gif", ignoreCase = true)) "gif" else "jpg"
                val model = rememberResolvedMediaModel(message.mediaUrl, defaultExt = ext)
                if (isVideoMsg) {
                    var showVideoViewer by remember(message.id) { mutableStateOf(false) }
                    GroupChatVideoPreviewCard(
                        message = message,
                        onClick = { showVideoViewer = true },
                        modifier = Modifier.testTag("group_video_msg_${message.id.ifBlank { message.mediaUrl.hashCode() }}")
                    )
                    if (showVideoViewer) {
                        GroupChatVideoViewerDialog(
                            message = message,
                            isMine = isMine,
                            onDismiss = { showVideoViewer = false }
                        )
                    }
                } else {
                    AsyncImage(
                        model = model,
                        contentDescription = "Chat media",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .widthIn(max = 240.dp)
                            .height(155.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DiscordHeaderBg)
                    )
                }
            }

            if (message.audioUrl.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                VoiceNoteInlinePlayer(
                    audioUrl = message.audioUrl,
                    durationSec = message.audioDurationSec
                )
            }
        }
    }
}

private data class ChatVideoFrameInfo(
    val bitmap: Bitmap?,
    val durationSec: Int
)

private val chatVideoFrameCache = LruCache<String, ChatVideoFrameInfo>(24)

@Composable
private fun GroupChatVideoPreviewCard(
    message: GroupMessage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val thumbModel = if (message.thumbnailUrl.isNotBlank()) {
        rememberResolvedMediaModel(message.thumbnailUrl, defaultExt = "jpg")
    } else {
        null
    }
    var extractedFrame by remember(message.mediaUrl) {
        mutableStateOf(chatVideoFrameCache.get(message.mediaUrl))
    }

    LaunchedEffect(message.mediaUrl, message.thumbnailUrl) {
        if (message.thumbnailUrl.isBlank() && extractedFrame == null) {
            val loaded = withContext(Dispatchers.IO) {
                val source = TelegramMediaCache.getInstance(context)
                    .resolveVideoSource(message.mediaUrl)
                    .getOrNull() ?: return@withContext null
                val retriever = MediaMetadataRetriever()
                try {
                    val uri = source.playbackUri
                    if (uri.startsWith("http://", ignoreCase = true) || uri.startsWith("https://", ignoreCase = true)) {
                        retriever.setDataSource(uri, emptyMap())
                    } else {
                        retriever.setDataSource(uri)
                    }
                    val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0L
                    val rawBmp = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    val scaled = if (rawBmp != null && rawBmp.width > 480) {
                        val ratio = 480f / rawBmp.width.toFloat()
                        val targetH = (rawBmp.height * ratio).toInt().coerceAtLeast(1)
                        Bitmap.createScaledBitmap(rawBmp, 480, targetH, true).also {
                            if (it !== rawBmp) rawBmp.recycle()
                        }
                    } else {
                        rawBmp
                    }
                    ChatVideoFrameInfo(
                        bitmap = scaled,
                        durationSec = (durationMs / 1000L).toInt().coerceAtLeast(0)
                    )
                } catch (_: Throwable) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
            if (loaded != null) {
                chatVideoFrameCache.put(message.mediaUrl, loaded)
                extractedFrame = loaded
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .width(220.dp)
            .height(145.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF141418))
            .clickable(onClick = onClick)
    ) {
        when {
            thumbModel != null -> {
                AsyncImage(
                    model = thumbModel,
                    contentDescription = "Chat video thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            extractedFrame?.bitmap != null -> {
                Image(
                    bitmap = extractedFrame!!.bitmap!!.asImageBitmap(),
                    contentDescription = "Chat video thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF25252D), Color(0xFF141418))
                            )
                        )
                )
            }
        }

        // Subtle scrim so Play button and badges always pop clearly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
        )

        // Centered circular Play button
        Surface(
            color = Color.Black.copy(alpha = 0.68f),
            shape = CircleShape,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play video",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // VIDEO badge
        Surface(
            color = Color.Black.copy(alpha = 0.72f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "VIDEO",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }

        val durationSec = extractedFrame?.durationSec ?: 0
        if (durationSec > 0) {
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(5.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = "%d:%02d".format(durationSec / 60, durationSec % 60),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun GroupChatVideoViewerDialog(
    message: GroupMessage,
    isMine: Boolean,
    onDismiss: () -> Unit
) {
    var isMuted by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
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
                    onClick = onDismiss,
                    modifier = Modifier.testTag("group_video_viewer_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close video",
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMine) "You" else "@${message.senderUsername.ifBlank { message.senderName }}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Group Video",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                VesperVideoPlayer(
                    videoUrl = message.mediaUrl,
                    isActive = true,
                    keepPlayerAlive = true,
                    playerOwnerTag = "group_chat_video_${message.id.ifBlank { message.mediaUrl.hashCode() }}",
                    isMuted = isMuted,
                    onToggleMute = { isMuted = !isMuted },
                    showControls = true,
                    showFullYouTubeControls = true,
                    cropToFill = false,
                    allowBackgroundAudio = false,
                    allowTapToTogglePlayPause = true,
                    onMinimize = onDismiss,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (message.text.isNotBlank()) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun VoiceNoteInlinePlayer(
    audioUrl: String,
    durationSec: Int
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var resolvedAudioUri by remember(audioUrl) { mutableStateOf<String?>(null) }

    LaunchedEffect(audioUrl) {
        resolvedAudioUri = TelegramMediaCache.getInstance(context)
            .resolveVoicePlaybackUri(audioUrl)
            .getOrNull()
    }

    val activeAudioUri = resolvedAudioUri
    val player = remember(activeAudioUri) {
        if (activeAudioUri.isNullOrBlank()) {
            null
        } else {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(activeAudioUri))
                prepare()
            }
        }
    }

    DisposableEffect(player) {
        val p = player
        if (p == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        isPlaying = false
                        p.seekTo(0)
                        p.pause()
                    }
                }
            }
            p.addListener(listener)
            onDispose {
                p.removeListener(listener)
                p.stop()
                p.release()
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianVoid)
            .clickable(enabled = player != null) {
                val p = player ?: return@clickable
                if (isPlaying) {
                    p.pause()
                    isPlaying = false
                } else {
                    p.play()
                    isPlaying = true
                }
            }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
            tint = YoutubeRed,
            modifier = Modifier.size(20.dp)
        )
        Icon(
            imageVector = Icons.Filled.GraphicEq,
            contentDescription = null,
            tint = YoutubeRed,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "${durationSec}s Voice",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = IvoryText
        )
    }
}

@Composable
private fun CreateGroupDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, topic: String, password: String?, onDone: (Result<String>) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var usePassword by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isCreating by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isCreating) onDismiss() },
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        title = { Text("Create Group", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VesperTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = "Group Name",
                    placeholder = "Creator Lounge",
                    modifier = Modifier.testTag("create_group_name_input")
                )
                VesperTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = "Topic / Vibe",
                    placeholder = "Live Voice & Face Chat",
                    modifier = Modifier.testTag("create_group_topic_input")
                )

                Text(
                    text = "Access Mode",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = IvoryText
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (!usePassword) EmeraldSuccess.copy(alpha = 0.14f) else ObsidianElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (!usePassword) EmeraldSuccess else GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                usePassword = false
                                errorText = null
                            }
                            .testTag("create_group_open_mode")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LockOpen,
                                contentDescription = null,
                                tint = if (!usePassword) EmeraldSuccess else MutedSilver,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (!usePassword) EmeraldSuccess else MutedSilver
                            )
                        }
                    }

                    Surface(
                        color = if (usePassword) YoutubeRed.copy(alpha = 0.14f) else ObsidianElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (usePassword) YoutubeRed else GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                usePassword = true
                                errorText = null
                            }
                            .testTag("create_group_password_mode")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = if (usePassword) YoutubeRed else MutedSilver,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Password",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (usePassword) YoutubeRed else MutedSilver
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = usePassword) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorText = null
                        },
                        label = { Text("Group Password") },
                        placeholder = { Text("Set room password", color = MutedSilver.copy(alpha = 0.65f)) },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = MutedSilver
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = YoutubeRed,
                            unfocusedBorderColor = GlassBorder,
                            focusedLabelColor = YoutubeRed,
                            unfocusedLabelColor = MutedSilver,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText,
                            focusedContainerColor = ObsidianElevated.copy(alpha = 0.55f),
                            unfocusedContainerColor = ObsidianElevated.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_group_password_input")
                    )
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RubyError
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isCreating,
                onClick = {
                    if (name.isBlank()) {
                        errorText = "Enter a group name."
                        return@Button
                    }
                    if (usePassword && password.trim().length < 2) {
                        errorText = "Enter a password (at least 2 characters)."
                        return@Button
                    }
                    isCreating = true
                    errorText = null
                    onCreate(name, topic, if (usePassword) password.trim() else null) { res ->
                        isCreating = false
                        res.onFailure { err ->
                            errorText = err.localizedMessage ?: "Failed to create group."
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = YoutubeRed, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_create_group_button")
            ) {
                if (isCreating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isCreating, onClick = onDismiss) {
                Text("Cancel", color = MutedSilver)
            }
        }
    )
}

@Composable
private fun JoinGroupPasswordDialog(
    group: GroupRoom,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    var draft by remember(group.id) { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        icon = {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = YoutubeRed, modifier = Modifier.size(26.dp))
        },
        title = {
            Text(
                text = "Join \"${group.name}\"",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "This group requires a password to join.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSilver
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = {
                        draft = it
                        errorText = null
                    },
                    label = { Text("Enter Password") },
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (visible) "Hide" else "Show",
                                tint = MutedSilver
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = YoutubeRed,
                        unfocusedBorderColor = GlassBorder,
                        focusedLabelColor = YoutubeRed,
                        unfocusedLabelColor = MutedSilver,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        focusedContainerColor = ObsidianElevated.copy(alpha = 0.55f),
                        unfocusedContainerColor = ObsidianElevated.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_group_password_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = RubyError
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (draft.isBlank()) {
                        errorText = "Enter the group password."
                    } else if (group.verifyPassword(draft)) {
                        onUnlocked()
                    } else {
                        errorText = "Incorrect password. Please try again."
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = YoutubeRed, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_join_group_password_button")
            ) {
                Text("Unlock & Join", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedSilver)
            }
        }
    )
}

@Composable
private fun ManageGroupPasswordDialog(
    group: GroupRoom,
    onDismiss: () -> Unit,
    onSave: (newPassword: String?, onDone: (Result<Unit>) -> Unit) -> Unit
) {
    var usePassword by remember(group.id) { mutableStateOf(group.isPasswordProtected) }
    var draft by remember(group.id) { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        title = {
            Text(
                text = "Group Access & Password",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (!usePassword) EmeraldSuccess.copy(alpha = 0.14f) else ObsidianElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (!usePassword) EmeraldSuccess else GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                usePassword = false
                                errorText = null
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Open (No Password)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (!usePassword) EmeraldSuccess else MutedSilver
                            )
                        }
                    }
                    Surface(
                        color = if (usePassword) YoutubeRed.copy(alpha = 0.14f) else ObsidianElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (usePassword) YoutubeRed else GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                usePassword = true
                                errorText = null
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Password Lock",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (usePassword) YoutubeRed else MutedSilver
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = usePassword) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = {
                            draft = it
                            errorText = null
                        },
                        label = { Text("New Password") },
                        placeholder = { Text("Enter new password", color = MutedSilver.copy(alpha = 0.65f)) },
                        singleLine = true,
                        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { visible = !visible }) {
                                Icon(
                                    imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (visible) "Hide" else "Show",
                                    tint = MutedSilver
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = YoutubeRed,
                            unfocusedBorderColor = GlassBorder,
                            focusedLabelColor = YoutubeRed,
                            unfocusedLabelColor = MutedSilver,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText,
                            focusedContainerColor = ObsidianElevated.copy(alpha = 0.55f),
                            unfocusedContainerColor = ObsidianElevated.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (errorText != null) {
                    Text(text = errorText.orEmpty(), style = MaterialTheme.typography.bodySmall, color = RubyError)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    if (usePassword && draft.trim().length < 2) {
                        errorText = "Enter at least 2 characters for the password."
                        return@Button
                    }
                    isSaving = true
                    onSave(if (usePassword) draft.trim() else null) { res ->
                        isSaving = false
                        res.onFailure { err -> errorText = err.localizedMessage ?: "Failed to update password." }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = YoutubeRed, contentColor = Color.White)
            ) {
                Text(if (usePassword) "Save Password" else "Make Open", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Cancel", color = MutedSilver)
            }
        }
    )
}
