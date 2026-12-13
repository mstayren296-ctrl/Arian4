package com.example.ui.admin

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppAdminConfig
import com.example.data.ContentReport
import com.example.data.GroupRoom
import com.example.data.PostItem
import com.example.data.UserProfile
import com.example.ui.components.VesperTextField
import com.example.ui.components.formatRelativeAge
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed

private enum class ReportFilterMode(val label: String) {
    PENDING("Pending"),
    RESOLVED("Resolved"),
    DISMISSED("Dismissed"),
    ALL("All")
}

@Composable
fun AdminReportsTab(
    reports: List<ContentReport>,
    onResolveReport: (String, String) -> Unit,
    onDeleteReport: (String) -> Unit,
    onClearResolvedReports: () -> Unit,
    onDeleteReportedPost: (String) -> Unit,
    onBanReportedUser: (String, String, String) -> Unit,
    onInspectAuthor: (String) -> Unit,
    onAddBlockedKeyword: (String) -> Unit
) {
    var filterMode by remember { mutableStateOf(ReportFilterMode.PENDING) }
    val filtered = remember(reports, filterMode) {
        when (filterMode) {
            ReportFilterMode.ALL -> reports
            else -> reports.filter { it.status.equals(filterMode.name, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "reports_header") {
            AdminSectionCard(
                title = "Safety & Moderation Reports (${reports.count { it.status.equals("pending", true) }} Pending)",
                subtitle = "Take immediate action on flagged videos, Shorts, comments & creators",
                accent = RubyError
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReportFilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = filterMode == mode,
                            onClick = { filterMode = mode },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = YoutubeRed.copy(alpha = 0.2f),
                                selectedLabelColor = YoutubeRed
                            )
                        )
                    }
                    AdminQuickPillButton(
                        label = "Clear Resolved",
                        color = AdminAmber,
                        onClick = onClearResolvedReports
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "reports_empty") {
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = AdminEmerald, modifier = Modifier.size(32.dp))
                        Text("No ${filterMode.label.lowercase()} reports", color = IvoryText, fontWeight = FontWeight.Bold)
                        Text("Moderation queue is clean.", color = MutedSilver, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            items(filtered, key = { "admin_report_${it.id}" }) { report ->
                val statusColor = when (report.status.lowercase()) {
                    "resolved" -> AdminEmerald
                    "dismissed" -> MutedSilver
                    else -> RubyError
                }
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.9.dp, statusColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                AdminStatusBadge(report.status.uppercase(), statusColor)
                                AdminStatusBadge(report.targetType.uppercase(), AdminBlue)
                            }
                            Text(
                                text = formatRelativeAge(report.createdAtMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                        }
                        Text(
                            text = report.reason.ifBlank { "Reported Content" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryText
                        )
                        if (report.targetTitle.isNotBlank()) {
                            Text(
                                text = "Target: \"${report.targetTitle}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Author: @${report.targetAuthorUsername.ifBlank { "unknown" }} • Reporter: @${report.reporterUsername.ifBlank { "member" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                        if (report.details.isNotBlank()) {
                            Text(
                                text = report.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSilver
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AdminQuickPillButton("Resolve", AdminEmerald, { onResolveReport(report.id, "resolved") })
                            AdminQuickPillButton("Dismiss", MutedSilver, { onResolveReport(report.id, "dismissed") })
                            if (report.postId.isNotBlank()) {
                                AdminQuickPillButton(
                                    "Delete Post",
                                    RubyError,
                                    {
                                        onDeleteReportedPost(report.postId)
                                        onResolveReport(report.id, "resolved")
                                    }
                                )
                            }
                            if (report.targetAuthorId.isNotBlank()) {
                                AdminQuickPillButton(
                                    "Ban Author",
                                    RubyError,
                                    {
                                        onBanReportedUser(
                                            report.targetAuthorId,
                                            report.targetAuthorUsername,
                                            "Reported for ${report.reason}"
                                        )
                                        onResolveReport(report.id, "resolved")
                                    }
                                )
                                AdminQuickPillButton("Inspect User", AdminBlue, { onInspectAuthor(report.targetAuthorId) })
                            }
                            if (report.targetTitle.isNotBlank()) {
                                val firstWord = report.targetTitle.trim().split(" ").firstOrNull { it.length >= 4 }
                                if (!firstWord.isNullOrBlank()) {
                                    AdminQuickPillButton("Block \"$firstWord\"", AdminAmber, { onAddBlockedKeyword(firstWord) })
                                }
                            }
                            AdminQuickPillButton("Remove Log", RubyError, { onDeleteReport(report.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminGroupsAndSystemTab(
    groups: List<GroupRoom>,
    users: List<UserProfile>,
    posts: List<PostItem>,
    reports: List<ContentReport>,
    appConfig: AppAdminConfig,
    isWipingData: Boolean,
    onEndGroupCall: (String) -> Unit,
    onUpdateGroupPassword: (String, String?) -> Unit,
    onClearGroupChat: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onRecalculateCreatorStats: () -> Unit,
    onForceSyncAll: () -> Unit,
    onWipeAllUsersVideos: () -> Unit
) {
    val context = LocalContext.current
    var groupForPassword by remember { mutableStateOf<GroupRoom?>(null) }
    var newPasswordDraft by remember { mutableStateOf("") }
    var confirmWipeAll by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "system_tools_card") {
            AdminSectionCard(
                title = "System Telemetry & Maintenance Operations",
                subtitle = "Cloud sync, creator stats recalculation, JSON audit export, and global wipe",
                accent = AdminViolet
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminQuickPillButton(
                        label = "Force Cloud Sync",
                        color = AdminBlue,
                        onClick = onForceSyncAll,
                        testTag = "admin_force_sync_button"
                    )
                    AdminQuickPillButton(
                        label = "Recalculate Creator Stats",
                        color = AdminEmerald,
                        onClick = onRecalculateCreatorStats,
                        testTag = "admin_recalc_stats_button"
                    )
                    AdminQuickPillButton(
                        label = "Export Audit JSON",
                        color = AdminViolet,
                        onClick = {
                            val summaryJson = buildString {
                                appendLine("{")
                                appendLine("  \"exportedAtMillis\": ${System.currentTimeMillis()},")
                                appendLine("  \"isAppShutdown\": ${appConfig.isAppShutdown},")
                                appendLine("  \"readOnlyMode\": ${appConfig.readOnlyMode},")
                                appendLine("  \"totalUsers\": ${users.size},")
                                appendLine("  \"bannedUsers\": ${users.count { it.isBanned }},")
                                appendLine("  \"verifiedUsers\": ${users.count { it.isOfficialAccount }},")
                                appendLine("  \"totalPosts\": ${posts.size},")
                                appendLine("  \"totalViews\": ${posts.sumOf { it.viewsCount }},")
                                appendLine("  \"totalLikes\": ${posts.sumOf { it.likesCount }},")
                                appendLine("  \"totalReports\": ${reports.size},")
                                appendLine("  \"pendingReports\": ${reports.count { it.status.equals("pending", true) }},")
                                appendLine("  \"totalGroups\": ${groups.size}")
                                appendLine("}")
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Vesper Admin Audit Snapshot")
                                putExtra(Intent.EXTRA_TEXT, summaryJson)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(intent, "Share Admin Audit Snapshot"))
                            }
                        },
                        testTag = "admin_export_json_button"
                    )
                }

                Button(
                    onClick = { confirmWipeAll = true },
                    enabled = !isWipingData,
                    colors = ButtonDefaults.buttonColors(containerColor = RubyError),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_wipe_all_button")
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isWipingData) "Wiping All Data..." else "Wipe ALL Videos, Shorts, Banners & History",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item(key = "groups_header") {
            AdminSectionCard(
                title = "Group Rooms & Live Voice/Video Calls (${groups.size})",
                subtitle = "Force-end active calls, unlock passwords, clear chats, or delete rooms",
                accent = AdminBlue
            ) {
                if (groups.isEmpty()) {
                    Text("No active group rooms yet.", style = MaterialTheme.typography.bodySmall, color = MutedSilver)
                }
            }
        }

        items(groups, key = { "admin_group_${it.id}" }) { room ->
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.9.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = room.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText,
                                maxLines = 1
                            )
                            Text(
                                text = "Host: @${room.creatorUsername} • ${room.topic}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (room.isPasswordProtected) {
                            AdminStatusBadge("LOCKED", AdminAmber)
                        } else {
                            AdminStatusBadge("OPEN", AdminEmerald)
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AdminQuickPillButton("End Call", RubyError, { onEndGroupCall(room.id) })
                        if (room.isPasswordProtected) {
                            AdminQuickPillButton("Unlock Room", AdminEmerald, { onUpdateGroupPassword(room.id, null) })
                        }
                        AdminQuickPillButton(
                            "Set Password",
                            AdminBlue,
                            {
                                newPasswordDraft = ""
                                groupForPassword = room
                            }
                        )
                        AdminQuickPillButton("Clear Chat", AdminAmber, { onClearGroupChat(room.id) })
                        AdminQuickPillButton("Delete Room", RubyError, { onDeleteGroup(room.id) })
                    }
                }
            }
        }
    }

    val pwRoom = groupForPassword
    if (pwRoom != null) {
        AlertDialog(
            onDismissRequest = { groupForPassword = null },
            containerColor = ObsidianSurface,
            title = { Text("Set Password for ${pwRoom.name}", color = IvoryText, fontWeight = FontWeight.Bold) },
            text = {
                VesperTextField(
                    value = newPasswordDraft,
                    onValueChange = { newPasswordDraft = it },
                    label = "New Group Password (blank removes lock)"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateGroupPassword(pwRoom.id, newPasswordDraft.ifBlank { null })
                        groupForPassword = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminBlue)
                ) {
                    Text("Apply", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { groupForPassword = null }) { Text("Cancel", color = MutedSilver) }
            }
        )
    }

    if (confirmWipeAll) {
        AlertDialog(
            onDismissRequest = { confirmWipeAll = false },
            containerColor = ObsidianSurface,
            title = { Text("Confirm Global Wipe?", color = RubyError, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This permanently deletes ALL videos, Shorts, banners, watch history, and resets view/like counters for every user.",
                    color = IvoryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmWipeAll = false
                        onWipeAllUsersVideos()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RubyError)
                ) {
                    Text("Wipe Everything", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipeAll = false }) { Text("Cancel", color = MutedSilver) }
            }
        )
    }
}
