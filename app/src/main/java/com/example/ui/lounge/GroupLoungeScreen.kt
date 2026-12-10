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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.components.ShimmeringLuxuryButton
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperTextField
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IridescentViolet
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuxuryGradientBrush
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseSilk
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
    isSpeakerOn: Boolean,
    localSpeakingLevel: Float,
    voiceError: String? = null,
    isRecordingVoiceNote: Boolean,
    onRefreshGroups: () -> Unit = {},
    onClearVoiceError: () -> Unit = {},
    onOpenGroup: (GroupRoom) -> Unit,
    onCloseGroup: () -> Unit,
    onCreateGroup: (name: String, topic: String, onResult: (Result<String>) -> Unit) -> Unit,
    onDeleteGroup: (String) -> Unit = {},
    onSendGroupText: (groupId: String, text: String, mediaUri: Uri?, mediaTypeHint: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onDeleteGroupMessage: (groupId: String, messageId: String) -> Unit = { _, _ -> },
    onStartVoiceNote: () -> Boolean,
    onStopAndSendVoiceNote: (groupId: String) -> Unit,
    onCancelVoiceNote: () -> Unit,
    onJoinVoiceRoom: (groupId: String) -> Unit,
    onToggleVoiceMute: () -> Unit,
    onToggleVoiceSpeaker: () -> Unit,
    onLeaveVoiceRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var groupPendingDelete by remember { mutableStateOf<GroupRoom?>(null) }

    if (selectedGroup != null) {
        BackHandler { onCloseGroup() }
        GroupRoomDetailView(
            group = selectedGroup,
            currentUserId = currentUserId,
            messagesState = messagesState,
            isVoiceJoinedHere = activeVoiceGroupId == selectedGroup.id,
            voiceParticipants = if (activeVoiceGroupId == selectedGroup.id) voiceParticipants else emptyList(),
            isVoiceMuted = isVoiceMuted,
            isSpeakerOn = isSpeakerOn,
            localSpeakingLevel = localSpeakingLevel,
            voiceError = voiceError,
            isRecordingVoiceNote = isRecordingVoiceNote,
            onBack = onCloseGroup,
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
                        text = "Voice Lounge",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = IvoryText
                    )
                    Text(
                        text = "Private Groups, Chat Media & Live Voice",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                }
                PremiumGlassIconButton(
                    onClick = { showCreateGroupDialog = true },
                    icon = Icons.Filled.Add,
                    contentDescription = "Create new group",
                    isActive = true,
                    size = 38.dp,
                    testTag = "create_group_button"
                )
            }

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
                                    title = "No Voice Groups Yet",
                                    subtitle = "Create a private lounge to talk live, send voice notes, or share photos, GIFs, and videos.",
                                    icon = Icons.Outlined.Groups,
                                    ctaText = "Create First Group",
                                    onCtaClick = { showCreateGroupDialog = true },
                                    modifier = Modifier.widthIn(max = 520.dp),
                                    testTag = "lounge_empty_create_cta"
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxSize()
                            ) {
                            item(key = "create_group_banner") {
                                ShimmeringLuxuryButton(
                                    text = "Create New Voice Group",
                                    icon = Icons.Outlined.RecordVoiceOver,
                                    onClick = { showCreateGroupDialog = true },
                                    testTag = "create_group_banner_button",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 600.dp)
                                )
                            }

                            items(groups, key = { it.id }) { room ->
                                val isLiveHere = activeVoiceGroupId == room.id
                                FrostedGlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 600.dp)
                                        .clickable { onOpenGroup(room) }
                                        .testTag("group_card_${room.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    borderBrush = if (isLiveHere) LuxuryGradientBrush else Brush.linearGradient(
                                        listOf(GlassBorder, GlassBorder)
                                    ),
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isLiveHere) YoutubeRed.copy(alpha = 0.14f)
                                                    else ObsidianElevated
                                                )
                                                .border(1.dp, if (isLiveHere) YoutubeRed else GlassBorder, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isLiveHere) Icons.Filled.GraphicEq else Icons.Outlined.Forum,
                                                contentDescription = null,
                                                tint = YoutubeRed,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = room.name,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = IvoryText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (isLiveHere) {
                                                    Surface(
                                                        color = EmeraldSuccess.copy(alpha = 0.16f),
                                                        shape = RoundedCornerShape(8.dp)
                                                    ) {
                                                        Text(
                                                            text = "LIVE",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = EmeraldSuccess,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
                                        val isGroupOwner = room.creatorId == currentUserId || room.creatorId.isBlank()
                                        if (isGroupOwner) {
                                            var menuExpanded by remember { mutableStateOf(false) }
                                            Box {
                                                IconButton(
                                                    onClick = { menuExpanded = true },
                                                    modifier = Modifier
                                                        .size(34.dp)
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
            onCreate = { name, topic, onDone ->
                onCreateGroup(name, topic) { res ->
                    onDone(res)
                    if (res.isSuccess) showCreateGroupDialog = false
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
    isSpeakerOn: Boolean,
    localSpeakingLevel: Float,
    voiceError: String?,
    isRecordingVoiceNote: Boolean,
    onBack: () -> Unit,
    onRequestDeleteGroup: () -> Unit = {},
    onClearVoiceError: () -> Unit,
    onSendText: (String, Uri?, String, (Result<Unit>) -> Unit) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onStartVoiceNote: () -> Boolean,
    onStopAndSendVoiceNote: () -> Unit,
    onCancelVoiceNote: () -> Unit,
    onJoinVoice: () -> Unit,
    onToggleVoiceMute: () -> Unit,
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
    var pendingMicAction by remember { mutableStateOf<String?>(null) }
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
            when (pendingMicAction) {
                "join_voice" -> onJoinVoice()
                "voice_note" -> onStartVoiceNote()
            }
        } else {
            micPermissionError = "Microphone permission is required for live voice chat and voice notes."
        }
        pendingMicAction = null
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
            pendingMicAction = actionKey
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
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
                size = 40.dp,
                testTag = "group_back_button"
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
                        modifier = Modifier.size(36.dp).testTag("group_detail_menu_button")
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Group options", tint = IvoryText)
                    }
                    DropdownMenu(
                        expanded = detailMenuOpen,
                        onDismissRequest = { detailMenuOpen = false },
                        containerColor = ObsidianSurface
                    ) {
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

        // Compact Live Voice Stage Card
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.PhoneInTalk,
                            contentDescription = null,
                            tint = if (isVoiceJoinedHere) EmeraldSuccess else YoutubeRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isVoiceJoinedHere) {
                                "HD Voice Live • ${voiceParticipants.size} active"
                            } else {
                                "HD Group Voice Stage"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isVoiceJoinedHere) EmeraldSuccess else IvoryText
                        )
                    }

                    if (!isVoiceJoinedHere) {
                        Surface(
                            color = YoutubeRed,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { ensureMicPermissionThen("join_voice", onJoinVoice) }
                                .testTag("join_voice_room_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Join Voice", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (isVoiceJoinedHere) {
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
                                    AnimatedVoiceOrb(
                                        avatarUrl = participant.avatarUrl,
                                        fallbackName = participant.username.ifBlank { participant.fullName },
                                        speakingLevel = level,
                                        isMuted = participant.isMuted,
                                        size = 42.dp
                                    )
                                    Text(
                                        text = if (participant.uid == currentUserId) "You" else "@${participant.username}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (participant.isMuted) MutedSilver else YoutubeRed,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PremiumGlassIconButton(
                            onClick = onToggleVoiceMute,
                            icon = if (isVoiceMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            contentDescription = if (isVoiceMuted) "Unmute mic" else "Mute mic",
                            isActive = !isVoiceMuted,
                            tint = if (isVoiceMuted) RubyError else YoutubeRed,
                            size = 38.dp,
                            testTag = "voice_mute_toggle"
                        )
                        PremiumGlassIconButton(
                            onClick = onToggleVoiceSpeaker,
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Toggle speakerphone",
                            isActive = isSpeakerOn,
                            tint = if (isSpeakerOn) YoutubeRed else MutedSilver,
                            size = 38.dp,
                            testTag = "voice_speaker_toggle"
                        )
                        Spacer(Modifier.weight(1f))
                        Surface(
                            color = RubyError.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RubyError.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onLeaveVoice)
                                .testTag("leave_voice_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Filled.CallEnd, contentDescription = "Leave voice", tint = RubyError, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Leave", style = MaterialTheme.typography.labelMedium, color = RubyError, fontWeight = FontWeight.Bold)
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
                        text = "No messages yet — send text, photos, GIFs, short videos, or voice notes!",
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
                modifier = Modifier.size(34.dp).testTag("lounge_attach_photo_button")
            ) {
                Icon(Icons.Outlined.Image, contentDescription = "Send photo", tint = MutedSilver, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = { gifPicker.launch(arrayOf("image/gif")) },
                modifier = Modifier.size(34.dp).testTag("lounge_attach_gif_button")
            ) {
                Icon(Icons.Outlined.GifBox, contentDescription = "Send GIF", tint = MutedSilver, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                modifier = Modifier.size(34.dp).testTag("lounge_attach_video_button")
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
    onCreate: (name: String, topic: String, onDone: (Result<String>) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var isCreating by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isCreating) onDismiss() },
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        title = { Text("Create Voice Group", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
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
                    placeholder = "Live Voice & Media Chat",
                    modifier = Modifier.testTag("create_group_topic_input")
                )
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
                    isCreating = true
                    errorText = null
                    onCreate(name, topic) { res ->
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
