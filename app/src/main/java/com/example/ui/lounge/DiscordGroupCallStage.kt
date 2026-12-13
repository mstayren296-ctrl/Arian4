package com.example.ui.lounge

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VoiceParticipant
import com.example.ui.components.VesperAvatar
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianSurface

private data class DiscordTileTheme(
    val cardBackground: Color,
    val borderAccent: Color
)

private val DISCORD_TILE_PALETTE = listOf(
    DiscordTileTheme(cardBackground = Color(0xFF53586B), borderAccent = Color(0xFFEF4444)), // Slate + Red
    DiscordTileTheme(cardBackground = Color(0xFF282D3B), borderAccent = Color(0xFF2563EB)), // Midnight + Blue
    DiscordTileTheme(cardBackground = Color(0xFF560A1D), borderAccent = Color(0xFF9333EA)), // Maroon + Purple
    DiscordTileTheme(cardBackground = Color(0xFF3E342A), borderAccent = Color(0xFFEAB308))  // Umber + Gold
)

private val DISCORD_STAGE_BG = Color(0xFF0E1017)
private val DISCORD_DOCK_BG = Color(0xFF1A1B22)
private val DISCORD_DOCK_BTN_BG = Color(0xFF2A2C36)
private val DISCORD_SPEAKING_GREEN = Color(0xFF22C55E)
private val DISCORD_HANGUP_RED = Color(0xFFEF4444)

@Composable
fun DiscordGroupCallStage(
    groupName: String,
    currentUserId: String,
    participants: List<VoiceParticipant>,
    isVoiceMuted: Boolean,
    isVoiceCameraOn: Boolean,
    hasCameraPermission: Boolean,
    isSpeakerOn: Boolean,
    localSpeakingLevel: Float,
    useFrontCamera: Boolean,
    onFlipCamera: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleCamera: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onOpenChat: () -> Unit,
    onLeaveVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    var showParticipantsDialog by remember { mutableStateOf(false) }

    val displayParticipants = remember(participants, currentUserId, isVoiceMuted, isVoiceCameraOn) {
        if (participants.isNotEmpty()) {
            participants
        } else {
            listOf(
                VoiceParticipant(
                    uid = currentUserId,
                    fullName = "You",
                    username = "you",
                    isMuted = isVoiceMuted,
                    isCameraOn = isVoiceCameraOn,
                    speakingLevel = localSpeakingLevel
                )
            )
        }
    }

    val columns = if (displayParticipants.size == 1) 1 else 2

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DISCORD_STAGE_BG)
            .testTag("discord_group_call_stage")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp)
        ) {
            // Subtle Top Call Status Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = DISCORD_DOCK_BG,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(DISCORD_SPEAKING_GREEN)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "$groupName • ${displayParticipants.size} in call",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = DISCORD_DOCK_BG,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenChat)
                        .testTag("call_stage_chat_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Forum,
                            contentDescription = "Open group chat",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Chat",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }

            // Participant Tiles Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                itemsIndexed(
                    items = displayParticipants,
                    key = { index, p -> p.uid.ifBlank { "p_$index" } }
                ) { index, participant ->
                    val isSelf = participant.uid == currentUserId
                    val effectiveMuted = if (isSelf) isVoiceMuted else participant.isMuted
                    val effectiveCamera = if (isSelf) (isVoiceCameraOn && hasCameraPermission) else participant.isCameraOn
                    val effectiveSpeaking = if (isSelf) localSpeakingLevel else participant.speakingLevel
                    val theme = DISCORD_TILE_PALETTE[index % DISCORD_TILE_PALETTE.size]

                    DiscordParticipantTile(
                        participant = participant,
                        isSelf = isSelf,
                        isMuted = effectiveMuted,
                        isCameraActive = effectiveCamera,
                        speakingLevel = effectiveSpeaking,
                        useFrontCamera = useFrontCamera,
                        tileTheme = theme,
                        singleTileMode = displayParticipants.size == 1,
                        onFlipCamera = onFlipCamera
                    )
                }
            }
        }

        // Floating Rounded Dark Pill Control Dock at Bottom
        Surface(
            color = DISCORD_DOCK_BG,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .testTag("discord_call_control_dock")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
            ) {
                // 1. Mic Mute / Unmute
                CallDockIconButton(
                    icon = if (isVoiceMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    contentDescription = if (isVoiceMuted) "Unmute microphone" else "Mute microphone",
                    backgroundColor = if (isVoiceMuted) Color(0xFF3A1D22) else DISCORD_DOCK_BTN_BG,
                    iconTint = if (isVoiceMuted) DISCORD_HANGUP_RED else Color.White,
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("voice_mute_toggle")
                )

                // 2. Camera On / Off
                CallDockIconButton(
                    icon = if (isVoiceCameraOn) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                    contentDescription = if (isVoiceCameraOn) "Turn camera off" else "Turn camera on",
                    backgroundColor = if (isVoiceCameraOn) Color.White else DISCORD_DOCK_BTN_BG,
                    iconTint = if (isVoiceCameraOn) Color.Black else Color.White,
                    onClick = onToggleCamera,
                    modifier = Modifier.testTag("voice_camera_toggle")
                )

                // 3. Speaker / Earpiece Audio Route
                CallDockIconButton(
                    icon = if (isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.Filled.Hearing,
                    contentDescription = if (isSpeakerOn) "Switch to earpiece" else "Switch to speaker",
                    backgroundColor = if (isSpeakerOn) Color(0xFF2B3548) else DISCORD_DOCK_BTN_BG,
                    iconTint = Color.White,
                    onClick = onToggleSpeaker,
                    modifier = Modifier.testTag("voice_speaker_toggle")
                )

                // 4. Participants
                CallDockIconButton(
                    icon = Icons.Outlined.Groups,
                    contentDescription = "Participants",
                    backgroundColor = DISCORD_DOCK_BTN_BG,
                    iconTint = Color.White,
                    onClick = { showParticipantsDialog = true },
                    modifier = Modifier.testTag("voice_participants_button")
                )

                // 5. Chat toggle
                CallDockIconButton(
                    icon = Icons.Outlined.Forum,
                    contentDescription = "Group chat",
                    backgroundColor = DISCORD_DOCK_BTN_BG,
                    iconTint = Color.White,
                    onClick = onOpenChat,
                    modifier = Modifier.testTag("voice_open_chat_button")
                )

                // 6. More options (...)
                Box {
                    CallDockIconButton(
                        icon = Icons.Filled.MoreHoriz,
                        contentDescription = "More call options",
                        backgroundColor = DISCORD_DOCK_BTN_BG,
                        iconTint = Color.White,
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.testTag("voice_more_options_button")
                    )
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        containerColor = ObsidianSurface
                    ) {
                        if (isVoiceCameraOn) {
                            DropdownMenuItem(
                                text = { Text("Flip Camera", color = IvoryText) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Cameraswitch, contentDescription = null, tint = IvoryText)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onFlipCamera()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Show Chat", color = IvoryText) },
                            leadingIcon = { Icon(Icons.Outlined.Forum, contentDescription = null, tint = IvoryText) },
                            onClick = {
                                showMoreMenu = false
                                onOpenChat()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Participants (${displayParticipants.size})", color = IvoryText) },
                            leadingIcon = { Icon(Icons.Outlined.Groups, contentDescription = null, tint = IvoryText) },
                            onClick = {
                                showMoreMenu = false
                                showParticipantsDialog = true
                            }
                        )
                    }
                }

                // 7. Bright Red Hang-Up Button
                Surface(
                    color = DISCORD_HANGUP_RED,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .width(52.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onLeaveVoice)
                        .testTag("leave_voice_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.CallEnd,
                            contentDescription = "Leave call",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }

    if (showParticipantsDialog) {
        AlertDialog(
            onDismissRequest = { showParticipantsDialog = false },
            containerColor = ObsidianSurface,
            titleContentColor = IvoryText,
            title = {
                Text(
                    text = "In Call (${displayParticipants.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    displayParticipants.forEach { p ->
                        val isSelf = p.uid == currentUserId
                        val muted = if (isSelf) isVoiceMuted else p.isMuted
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VesperAvatar(
                                avatarUrl = p.avatarUrl,
                                fallbackName = p.username.ifBlank { p.fullName },
                                size = 34.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isSelf) "You" else p.fullName.ifBlank { p.username },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${p.username.ifBlank { "member" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver
                                )
                            }
                            Icon(
                                imageVector = if (muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                contentDescription = if (muted) "Muted" else "Active mic",
                                tint = if (muted) DISCORD_HANGUP_RED else DISCORD_SPEAKING_GREEN,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showParticipantsDialog = false }) {
                    Text("Close", color = IvoryText)
                }
            }
        )
    }
}

@Composable
private fun DiscordParticipantTile(
    participant: VoiceParticipant,
    isSelf: Boolean,
    isMuted: Boolean,
    isCameraActive: Boolean,
    speakingLevel: Float,
    useFrontCamera: Boolean,
    tileTheme: DiscordTileTheme,
    singleTileMode: Boolean,
    onFlipCamera: () -> Unit
) {
    val isSpeaking = !isMuted && speakingLevel > 0.14f
    val borderColor by animateColorAsState(
        targetValue = if (isSpeaking) DISCORD_SPEAKING_GREEN else tileTheme.borderAccent,
        label = "discord_tile_border"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSpeaking) 2.5.dp else 1.5.dp,
        animationSpec = spring(),
        label = "discord_tile_border_w"
    )
    val avatarRingColor by animateColorAsState(
        targetValue = if (isSpeaking) DISCORD_SPEAKING_GREEN else tileTheme.borderAccent,
        label = "discord_avatar_ring"
    )
    val displayName = if (isSelf) "You" else participant.fullName.ifBlank {
        "@${participant.username.ifBlank { "member" }}"
    }

    Surface(
        color = tileTheme.cardBackground,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(if (singleTileMode) 1.05f else 1.08f)
            .clip(RoundedCornerShape(16.dp))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isSelf && isCameraActive) {
                SelfFaceCameraPreview(
                    useFrontCamera = useFrontCamera,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onFlipCamera)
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
            } else {
                // Centered Avatar with Colored Ring + Mic Badge on Bottom-Right
                Box(
                    modifier = Modifier.align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (singleTileMode) 104.dp else 82.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.25f))
                            .border(3.dp, avatarRingColor, CircleShape)
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        VesperAvatar(
                            avatarUrl = participant.avatarUrl,
                            fallbackName = participant.username.ifBlank { participant.fullName },
                            size = if (singleTileMode) 96.dp else 74.dp
                        )
                    }

                    // Bottom-right mic / mute indicator icon matching screenshot
                    Surface(
                        color = Color(0xFF141620),
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, tileTheme.cardBackground),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                contentDescription = if (isMuted) "Muted" else "Speaking",
                                tint = if (isMuted) DISCORD_HANGUP_RED else DISCORD_SPEAKING_GREEN,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Bottom-start subtle name pill
            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CallDockIconButton(
    icon: ImageVector,
    contentDescription: String,
    backgroundColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .size(width = 44.dp, height = 42.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
