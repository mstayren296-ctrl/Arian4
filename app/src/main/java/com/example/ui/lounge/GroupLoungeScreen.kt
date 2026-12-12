package com.example.ui.lounge

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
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
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupLoungeScreen(
    currentUserId: String,
    groupsState: UiState<List<GroupRoom>>,
    isRefreshingGroups: Boolean = false,
    selectedGroup: GroupRoom?,
    messagesState: UiState<List<GroupMessage>>,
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
            messagesState = messagesState,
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
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .testTag("group_menu_${room.id}")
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

@Composable
private fun GroupRoomDetailView(
    group: GroupRoom,
    currentUserId: String,
    messagesState: UiState<List<GroupMessage>>,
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
    var micPermissionError by remember { mutableStateOf<String?>(null) }
    var pendingPermissionAction by remember { mutableStateOf<String?>(null) }
    var useFrontCamera by remember { mutableStateOf(true) }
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .imePadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PremiumGlassIconButton(
                onClick = onBack,
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to groups",
                size = 38.dp,
                testTag = "group_back_button"
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = IvoryText,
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
                Text(
                    text = group.topic,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (group.creatorId == currentUserId || group.creatorId.isBlank()) {
                var detailMenuOpen by remember { mutableStateOf(false) }
                Box {
                    IconButton(
                        onClick = { detailMenuOpen = true },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("group_detail_menu_button")
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Group options", tint = IvoryText)
                    }
                    DropdownMenu(
                        expanded = detailMenuOpen,
                        onDismissRequest = { detailMenuOpen = false },
                        containerColor = ObsidianSurface
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (group.isPasswordProtected) "Change / Remove Password" else "Add Password",
                                    color = IvoryText
                                )
                            },
                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = IvoryText) },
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

        // Live Voice & Face Camera Stage Card
        FrostedGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            shape = RoundedCornerShape(16.dp),
            borderBrush = if (isVoiceJoinedHere) LuxuryGradientBrush else Brush.linearGradient(
                listOf(GlassBorder, GlassBorder)
            ),
            contentPadding = PaddingValues(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.PhoneInTalk,
                            contentDescription = null,
                            tint = if (isVoiceJoinedHere) EmeraldSuccess else YoutubeRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isVoiceJoinedHere) {
                                    "Live Call • ${voiceParticipants.size.coerceAtLeast(1)} active"
                                } else {
                                    "Live Group Call"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isVoiceJoinedHere) EmeraldSuccess else IvoryText
                            )
                            Text(
                                text = if (isVoiceJoinedHere) {
                                    if (isVoiceCameraOn) "Mic & Camera Live" else "Voice Active • Tap Face to turn on camera"
                                } else {
                                    "Tap Join to talk live or turn on your face camera"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!isVoiceJoinedHere) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { ensureMicPermissionThen("join_voice", onJoinVoice) },
                            colors = ButtonDefaults.buttonColors(containerColor = YoutubeRed, contentColor = Color.White),
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("join_voice_room_button")
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Join Voice", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }

                        OutlinedButton(
                            onClick = joinWithFace,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, GlassBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ObsidianElevated,
                                contentColor = IvoryText
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("join_voice_with_face_button")
                        ) {
                            Icon(Icons.Outlined.Videocam, contentDescription = null, tint = YoutubeRed, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Join + Face", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }

                if (isVoiceJoinedHere) {
                    val hasCamPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED

                    AnimatedVisibility(visible = isVoiceCameraOn && hasCamPermission) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(176.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, EmeraldSuccess.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        ) {
                            SelfFaceCameraPreview(
                                useFrontCamera = useFrontCamera,
                                modifier = Modifier.fillMaxSize()
                            )

                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldSuccess)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (isVoiceMuted) "You (Muted)" else "You • Live Face",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable { useFrontCamera = !useFrontCamera }
                                        .testTag("flip_self_camera_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Cameraswitch,
                                            contentDescription = "Flip camera",
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (voiceParticipants.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(voiceParticipants, key = { it.uid }) { participant ->
                                val level = if (participant.uid == currentUserId) {
                                    localSpeakingLevel
                                } else {
                                    participant.speakingLevel
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(contentAlignment = Alignment.BottomEnd) {
                                        AnimatedVoiceOrb(
                                            avatarUrl = participant.avatarUrl,
                                            fallbackName = participant.username.ifBlank { participant.fullName },
                                            speakingLevel = level,
                                            isMuted = participant.isMuted,
                                            size = 42.dp
                                        )
                                        if (participant.isCameraOn) {
                                            Surface(
                                                color = EmeraldSuccess,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .padding(4.dp)
                                                    .size(16.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Videocam,
                                                        contentDescription = "Camera active",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (participant.uid == currentUserId) "You" else "@${participant.username}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (participant.isMuted) MutedSilver else IvoryText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StageControlChip(
                            icon = if (isVoiceMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            label = if (isVoiceMuted) "Muted" else "Talk",
                            isActive = !isVoiceMuted,
                            activeColor = EmeraldSuccess,
                            inactiveColor = RubyError,
                            onClick = onToggleVoiceMute,
                            modifier = Modifier.weight(1f).testTag("voice_mute_toggle")
                        )
                        StageControlChip(
                            icon = if (isVoiceCameraOn) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                            label = if (isVoiceCameraOn) "Face On" else "Face",
                            isActive = isVoiceCameraOn,
                            activeColor = YoutubeRed,
                            inactiveColor = MutedSilver,
                            onClick = toggleCameraSafe,
                            modifier = Modifier.weight(1f).testTag("voice_camera_toggle")
                        )
                        StageControlChip(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            label = if (isSpeakerOn) "Speaker" else "Ear",
                            isActive = isSpeakerOn,
                            activeColor = IvoryText,
                            inactiveColor = MutedSilver,
                            onClick = onToggleVoiceSpeaker,
                            modifier = Modifier.weight(1f).testTag("voice_speaker_toggle")
                        )
                        Surface(
                            color = RubyError.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, RubyError.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onLeaveVoice)
                                .testTag("leave_voice_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Filled.CallEnd, contentDescription = "Leave call", tint = RubyError, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Leave", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = RubyError)
                            }
                        }
                    }
                }
            }
        }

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

        // Messages Stream
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No messages yet — join the live voice & face call above or send text, photos, GIFs, or voice notes!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(messages, key = { it.id.ifBlank { "${it.senderId}_${it.text.hashCode()}" } }) { msg ->
                        val isMine = msg.senderId == currentUserId
                        val canDelete = (isMine || group.creatorId == currentUserId) && msg.id.isNotBlank()
                        GroupMessageBubble(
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
        if (attachedUri != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                AsyncImage(
                    model = attachedUri,
                    contentDescription = "Chat media attachment",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Text(
                    text = "Ready to send $attachedType",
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

        // Bottom Text, Media (Photo/GIF/Video) & Voice Note Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OutlinedTextField(
                value = messageDraft,
                onValueChange = { messageDraft = it },
                placeholder = { Text("Message...", color = MutedSilver) },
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
                    .testTag("group_message_input")
            )

            IconButton(
                onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier
                    .size(34.dp)
                    .testTag("lounge_attach_photo_button")
            ) {
                Icon(Icons.Outlined.Image, contentDescription = "Send photo", tint = MutedSilver, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = { gifPicker.launch(arrayOf("image/gif")) },
                modifier = Modifier
                    .size(34.dp)
                    .testTag("lounge_attach_gif_button")
            ) {
                Icon(Icons.Outlined.GifBox, contentDescription = "Send GIF", tint = MutedSilver, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                modifier = Modifier
                    .size(34.dp)
                    .testTag("lounge_attach_video_button")
            ) {
                Icon(Icons.Outlined.Videocam, contentDescription = "Send short video", tint = MutedSilver, modifier = Modifier.size(20.dp))
            }

            PremiumGlassIconButton(
                onClick = {
                    if (isRecordingVoiceNote) {
                        onStopAndSendVoiceNote()
                    } else {
                        ensureMicPermissionThen("voice_note") { onStartVoiceNote() }
                    }
                },
                icon = if (isRecordingVoiceNote) Icons.Filled.Stop else Icons.Filled.Mic,
                contentDescription = "Record voice message",
                isActive = isRecordingVoiceNote,
                tint = YoutubeRed,
                size = 38.dp,
                testTag = "group_voice_note_button"
            )

            IconButton(
                enabled = !isSending && (messageDraft.isNotBlank() || attachedUri != null),
                onClick = {
                    val txt = messageDraft.trim()
                    val media = attachedUri
                    val type = attachedType
                    if (txt.isNotEmpty() || media != null) {
                        isSending = true
                        onSendText(txt, media, type) { res ->
                            isSending = false
                            if (res.isSuccess) {
                                messageDraft = ""
                                attachedUri = null
                                attachedType = ""
                            }
                        }
                    }
                },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(YoutubeRed)
                    .testTag("group_send_message_button")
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
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StageControlChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (isActive) activeColor else inactiveColor
    Surface(
        color = if (isActive) activeColor.copy(alpha = 0.14f) else ObsidianElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.8.dp, if (isActive) activeColor.copy(alpha = 0.45f) else GlassBorder),
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GroupMessageBubble(
    message: GroupMessage,
    isMine: Boolean,
    canDelete: Boolean,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMine) {
            VesperAvatar(
                avatarUrl = message.senderAvatarUrl,
                fallbackName = message.senderUsername.ifBlank { message.senderName },
                size = 30.dp
            )
            Spacer(Modifier.width(8.dp))
        }

        Surface(
            color = if (isMine) YoutubeRed.copy(alpha = 0.12f) else ObsidianElevated,
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            ),
            border = BorderStroke(
                1.dp,
                if (isMine) YoutubeRed.copy(alpha = 0.35f) else GlassBorder
            ),
            modifier = Modifier.widthIn(max = 270.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isMine) "You" else "@${message.senderUsername}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = YoutubeRed
                    )
                    if (canDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete message",
                            tint = RubyError.copy(alpha = 0.85f),
                            modifier = Modifier
                                .size(16.dp)
                                .clickable(onClick = onDelete)
                                .testTag("delete_group_msg_${message.id}")
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                if (message.mediaUrl.isNotBlank()) {
                    val ext = if (message.mediaType == "gif") "gif" else "jpg"
                    val model = rememberResolvedMediaModel(message.mediaUrl, defaultExt = ext)
                    if (message.mediaType == "video") {
                        VesperVideoPlayer(
                            videoUrl = message.mediaUrl,
                            isActive = false,
                            isMuted = true,
                            showControls = true,
                            cropToFill = true,
                            modifier = Modifier
                                .width(200.dp)
                                .height(126.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        AsyncImage(
                            model = model,
                            contentDescription = "Chat media",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(190.dp)
                                .height(130.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianSurface)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }
                if (message.audioUrl.isNotBlank()) {
                    VoiceNoteInlinePlayer(
                        audioUrl = message.audioUrl,
                        durationSec = message.audioDurationSec
                    )
                }
                if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText
                    )
                }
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
