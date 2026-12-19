package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ReportReason
import com.example.data.UserProfile
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed

data class ReportTarget(
    val targetType: String,
    val targetId: String,
    val postId: String,
    val targetAuthorId: String,
    val targetAuthorUsername: String,
    val targetTitle: String
)

data class BlockTarget(
    val userId: String,
    val username: String
)

@Composable
fun TermsAcceptanceCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onReadTermsClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "terms_checkbox"
) {
    Surface(
        color = Color(0xFF121216),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 0.8.dp,
            color = if (checked) Color.White.copy(alpha = 0.45f) else GlassBorder
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = Color.White,
                    uncheckedColor = MutedSilver,
                    checkmarkColor = Color.Black
                ),
                modifier = Modifier.testTag(testTag)
            )
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                val annotated = buildAnnotatedString {
                    append("I agree to the ")
                    withStyle(
                        SpanStyle(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        )
                    ) {
                        append("Terms of Service & Community Guidelines")
                    }
                    append(". No copyright infringement, adult/NSFW content, violence, or illegal uploads.")
                }
                Text(
                    text = annotated,
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryText,
                    modifier = Modifier.clickable(onClick = onReadTermsClick)
                )
            }
        }
    }
}

@Composable
fun Age20PlusCertificationCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "auth_age_checkbox"
) {
    Surface(
        color = Color(0xFF121216),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 0.9.dp,
            color = if (checked) Color.White.copy(alpha = 0.55f) else GlassBorder
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = Color.White,
                    uncheckedColor = MutedSilver,
                    checkmarkColor = Color.Black
                ),
                modifier = Modifier.testTag(testTag)
            )
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Age 20+ Legal Certification & Platform Waiver",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = IvoryText
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "I hereby certify under penalty of policy violation that I am 20 years of age or older. Individuals under 20 are strictly prohibited from this app. If any user under 20 registers, accesses, or uploads, the platform creator, owner, and developers bear ZERO legal liability or responsibility.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                    color = MutedSilver
                )
            }
        }
    }
}

@Composable
fun TermsAndGuidelinesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Gavel,
                contentDescription = null,
                tint = YoutubeRed,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Terms of Service & Community Guidelines",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GuidelineSection(
                    title = "1. Copyright & Original Ownership",
                    body = "Only upload videos, Shorts, music, or banners that you created or have legal permission to distribute. Unauthorized re-uploads of copyrighted media will be removed."
                )
                GuidelineSection(
                    title = "2. Adult / NSFW Content Prohibited",
                    body = "Sexually explicit videos, nudity, pornography, or non-consensual imagery are strictly prohibited across all uploads, thumbnails, comments, and channel banners."
                )
                GuidelineSection(
                    title = "3. No Violence, Hate, or Illegal Content",
                    body = "Content depicting graphic violence, self-harm, harassment, hate speech, dangerous activities, or illegal goods/services is banned."
                )
                GuidelineSection(
                    title = "4. Reporting & Safety Controls",
                    body = "Users can report any video, Short, or comment from the 3-dot menu and immediately block abusive accounts to hide all content from those users."
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = YoutubeRed, contentColor = Color.White),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("I Understand", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun GuidelineSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = IvoryText
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MutedSilver
        )
    }
}

@Composable
fun ReportContentDialog(
    target: ReportTarget,
    onSubmit: (reason: ReportReason, details: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedReason by remember(target) { mutableStateOf(ReportReason.SPAM) }
    var details by remember(target) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Flag,
                    contentDescription = null,
                    tint = YoutubeRed,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Report ${target.targetType.replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (target.targetTitle.isNotBlank()) {
                    Text(
                        text = target.targetTitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MutedSilver,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!target.targetType.equals("comment", ignoreCase = true) &&
                    !target.targetType.equals("user", ignoreCase = true)
                ) {
                    Text(
                        text = "Reporting will also hide this from your screen only.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver.copy(alpha = 0.9f)
                    )
                }
                ReportReason.entries.forEach { reason ->
                    val isSelected = selectedReason == reason
                    Surface(
                        color = if (isSelected) YoutubeRed.copy(alpha = 0.1f) else ObsidianElevated.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = if (isSelected) YoutubeRed else GlassBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedReason = reason }
                            .testTag("report_reason_${reason.code}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedReason = reason },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = YoutubeRed,
                                    unselectedColor = MutedSilver
                                )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = reason.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = IvoryText
                                )
                                Text(
                                    text = reason.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                VesperTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = "Additional details (optional)",
                    placeholder = "Explain the violation...",
                    singleLine = false,
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Black, contentColor = Color.White),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("submit_report_button")
            ) {
                Text("Submit Report", fontWeight = FontWeight.Bold, color = Color.White)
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
fun BlockUserConfirmDialog(
    username: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val displayHandle = username.trim().ifBlank { "this creator" }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Block,
                contentDescription = null,
                tint = RubyError,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Block @$displayHandle?",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Text(
                text = "All videos, Shorts, banners, and comments from @$displayHandle will be immediately hidden from your feed and search results. You can unblock them anytime from Channel Settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = RubyError, contentColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("confirm_block_user_button")
            ) {
                Text("Block User", fontWeight = FontWeight.SemiBold)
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
fun BlockedUsersDialog(
    blockedUserIds: Set<String>,
    onFetchUsers: suspend (List<String>) -> List<UserProfile>,
    onUnblock: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var users by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(blockedUserIds) {
        isLoading = true
        users = if (blockedUserIds.isEmpty()) {
            emptyList()
        } else {
            onFetchUsers(blockedUserIds.toList())
        }
        isLoading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        title = {
            Text(
                text = "Blocked Users (${blockedUserIds.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = YoutubeRed, modifier = Modifier.size(26.dp))
                }
            } else if (users.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = MutedSilver,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "No blocked accounts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(users, key = { it.resolvedUid }) { user ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VesperAvatar(
                                avatarUrl = user.resolvedAvatarRef,
                                fallbackName = user.fullName.ifBlank { user.username },
                                size = 36.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.fullName.ifBlank { user.username },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${user.username}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver
                                )
                            }
                            OutlinedButton(
                                onClick = { onUnblock(user.resolvedUid) },
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Unblock", style = MaterialTheme.typography.labelSmall, color = IvoryText)
                            }
                        }
                        HorizontalDivider(color = GlassBorderSubtle, thickness = 0.6.dp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = IvoryText, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun DeleteAllMyPostsConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        icon = {
            Icon(
                imageVector = Icons.Outlined.DeleteSweep,
                contentDescription = null,
                tint = RubyError,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Delete All Your Videos & Photos?",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Text(
                text = "This permanently deletes all of your own videos, Shorts, photos, and banners from your channel and feeds. Other creators' content will not be affected.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = RubyError, contentColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("confirm_delete_all_my_posts_button")
            ) {
                Text("Delete All", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedSilver)
            }
        }
    )
}

