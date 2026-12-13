package com.example.ui.admin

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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SpeakerNotesOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppAdminConfig
import com.example.data.UserProfile
import com.example.data.formatYouTubeCount
import com.example.ui.components.OfficialVerifiedBadge
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperTextField
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed

private enum class UserFilterMode(val label: String) {
    ALL("All"),
    VERIFIED("Verified"),
    BANNED("Banned"),
    SHADOW("Shadow-Banned"),
    ADMINS("Admins")
}

@Composable
fun AdminUsersTab(
    users: List<UserProfile>,
    appConfig: AppAdminConfig,
    currentUserId: String,
    initialSelectedUser: UserProfile? = null,
    onClearInitialSelectedUser: () -> Unit = {},
    onAdjustFollowers: (UserProfile, Long?, Long?) -> Unit,
    onAdjustUserStats: (UserProfile, Long, Long?, Long, Long?, Long, Boolean) -> Unit,
    onUpdateUserModeration: (String, Map<String, Any?>, String) -> Unit,
    onToggleCoAdmin: (UserProfile, Boolean) -> Unit,
    onWipeUserPosts: (String, String) -> Unit,
    onBulkUsersAction: (Long, Long, Long, Boolean?, Boolean, String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(UserFilterMode.ALL) }
    var inspectingUserId by remember(initialSelectedUser) {
        mutableStateOf(initialSelectedUser?.resolvedUid)
    }

    val filteredUsers = remember(users, searchQuery, filterMode, appConfig.adminUids) {
        val q = searchQuery.trim().lowercase()
        users.filter { u ->
            val matchesFilter = when (filterMode) {
                UserFilterMode.ALL -> true
                UserFilterMode.VERIFIED -> u.isOfficialAccount
                UserFilterMode.BANNED -> u.isBanned
                UserFilterMode.SHADOW -> u.isShadowBanned
                UserFilterMode.ADMINS -> u.isOwnerAccount || appConfig.adminUids.contains(u.resolvedUid)
            }
            val matchesQuery = q.isBlank() ||
                u.fullName.lowercase().contains(q) ||
                u.username.lowercase().contains(q) ||
                u.email.lowercase().contains(q) ||
                u.resolvedUid.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "users_bulk_panel") {
            AdminSectionCard(
                title = "Bulk User & Follower Controls",
                subtitle = "Apply instant changes to all ${users.size} creator accounts",
                accent = AdminBlue
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminQuickPillButton(
                        label = "+1K Followers (All)",
                        color = AdminEmerald,
                        onClick = { onBulkUsersAction(1_000L, 0L, 0L, null, false, "+1K Followers") },
                        testTag = "admin_bulk_followers_1k"
                    )
                    AdminQuickPillButton(
                        label = "+10K Followers (All)",
                        color = AdminBlue,
                        onClick = { onBulkUsersAction(10_000L, 0L, 0L, null, false, "+10K Followers") },
                        testTag = "admin_bulk_followers_10k"
                    )
                    AdminQuickPillButton(
                        label = "+50K Views (All)",
                        color = AdminViolet,
                        onClick = { onBulkUsersAction(0L, 50_000L, 0L, null, false, "+50K Views") }
                    )
                    AdminQuickPillButton(
                        label = "Verify All",
                        color = AdminBlue,
                        onClick = { onBulkUsersAction(0L, 0L, 0L, true, false, "Verify All") }
                    )
                    AdminQuickPillButton(
                        label = "Unban All",
                        color = AdminAmber,
                        onClick = { onBulkUsersAction(0L, 0L, 0L, null, true, "Unban All") }
                    )
                }
            }
        }

        item(key = "users_search_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VesperTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "Search users by name, @handle, email, or UID",
                    placeholder = "Search...",
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MutedSilver) },
                    modifier = Modifier.testTag("admin_users_search")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UserFilterMode.entries.forEach { mode ->
                        val selected = filterMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { filterMode = mode },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = YoutubeRed.copy(alpha = 0.2f),
                                selectedLabelColor = YoutubeRed
                            )
                        )
                    }
                }
            }
        }

        items(filteredUsers, key = { "admin_user_${it.resolvedUid}" }) { user ->
            val isAdminRole = user.isOwnerAccount || appConfig.adminUids.contains(user.resolvedUid)
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = 0.9.dp,
                    color = if (user.isBanned) RubyError.copy(alpha = 0.5f) else GlassBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { inspectingUserId = user.resolvedUid }
                    .testTag("admin_user_row_${user.resolvedUid}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VesperAvatar(
                            avatarUrl = user.resolvedAvatarRef,
                            fallbackName = user.fullName.ifBlank { user.username },
                            size = 44.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = user.fullName.ifBlank { user.username.ifBlank { "Member" } },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (user.isOfficialAccount) {
                                    OfficialVerifiedBadge(size = 15.dp)
                                }
                            }
                            Text(
                                text = "@${user.username.ifBlank { "member" }} • ${user.email.ifBlank { user.resolvedUid.take(10) }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AdminStatusBadge("${formatYouTubeCount(user.resolvedFollowersCount)} followers", AdminBlue)
                                if (user.isBanned) AdminStatusBadge("BANNED", RubyError)
                                if (user.isShadowBanned) AdminStatusBadge("SHADOW", AdminAmber)
                                if (isAdminRole) AdminStatusBadge("ADMIN", AdminViolet)
                            }
                        }
                        IconButton(onClick = { inspectingUserId = user.resolvedUid }) {
                            Icon(Icons.Filled.Tune, contentDescription = "Manage user", tint = YoutubeRed)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AdminQuickPillButton(
                            label = "+1K Fol",
                            color = AdminEmerald,
                            onClick = { onAdjustFollowers(user, 1_000L, null) }
                        )
                        AdminQuickPillButton(
                            label = "-1K Fol",
                            color = AdminAmber,
                            onClick = { onAdjustFollowers(user, -1_000L, null) }
                        )
                        AdminQuickPillButton(
                            label = if (user.isVerified) "Unverify" else "Verify",
                            color = AdminBlue,
                            onClick = {
                                onUpdateUserModeration(
                                    user.resolvedUid,
                                    mapOf("isVerified" to !user.isVerified),
                                    if (!user.isVerified) "Verified @${user.username}" else "Removed badge from @${user.username}"
                                )
                            }
                        )
                        if (!user.isOwnerAccount && user.resolvedUid != currentUserId) {
                            AdminQuickPillButton(
                                label = if (user.isBanned) "Unban" else "Ban",
                                color = if (user.isBanned) AdminEmerald else RubyError,
                                onClick = {
                                    if (user.isBanned) {
                                        onUpdateUserModeration(
                                            user.resolvedUid,
                                            mapOf("isBanned" to false, "banReason" to ""),
                                            "Unbanned @${user.username}"
                                        )
                                    } else {
                                        onUpdateUserModeration(
                                            user.resolvedUid,
                                            mapOf(
                                                "isBanned" to true,
                                                "banReason" to "Suspended by Administrator",
                                                "bannedAtMillis" to System.currentTimeMillis()
                                            ),
                                            "Banned @${user.username}"
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val activeUser = inspectingUserId?.let { uid -> users.firstOrNull { it.resolvedUid == uid } }
    if (activeUser != null) {
        AdminUserInspectorDialog(
            user = activeUser,
            isCoAdmin = appConfig.adminUids.contains(activeUser.resolvedUid),
            isSelfOrOwner = activeUser.isOwnerAccount || activeUser.resolvedUid == currentUserId,
            onAdjustFollowers = onAdjustFollowers,
            onAdjustUserStats = onAdjustUserStats,
            onUpdateUserModeration = onUpdateUserModeration,
            onToggleCoAdmin = onToggleCoAdmin,
            onWipeUserPosts = onWipeUserPosts,
            onDismiss = {
                inspectingUserId = null
                onClearInitialSelectedUser()
            }
        )
    }
}

@Composable
private fun AdminUserInspectorDialog(
    user: UserProfile,
    isCoAdmin: Boolean,
    isSelfOrOwner: Boolean,
    onAdjustFollowers: (UserProfile, Long?, Long?) -> Unit,
    onAdjustUserStats: (UserProfile, Long, Long?, Long, Long?, Long, Boolean) -> Unit,
    onUpdateUserModeration: (String, Map<String, Any?>, String) -> Unit,
    onToggleCoAdmin: (UserProfile, Boolean) -> Unit,
    onWipeUserPosts: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var exactFollowersInput by remember(user.resolvedFollowersCount) { mutableStateOf(user.resolvedFollowersCount.toString()) }
    var exactViewsInput by remember(user.totalViews) { mutableStateOf(user.totalViews.toString()) }
    var exactLikesInput by remember(user.totalLikesReceived) { mutableStateOf(user.totalLikesReceived.toString()) }
    var editName by remember(user.fullName) { mutableStateOf(user.fullName) }
    var editUsername by remember(user.username) { mutableStateOf(user.username) }
    var editBio by remember(user.bio) { mutableStateOf(user.bio) }
    var showBanDialog by remember { mutableStateOf(false) }
    var banReasonDraft by remember(user.banReason) { mutableStateOf(user.banReason.ifBlank { "Community guideline violation" }) }
    var confirmWipePosts by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ObsidianVoid,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 720.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VesperAvatar(user.resolvedAvatarRef, user.fullName, size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = user.fullName.ifBlank { user.username },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText,
                                maxLines = 1
                            )
                            if (user.isOfficialAccount) OfficialVerifiedBadge(size = 15.dp)
                        }
                        Text(
                            text = "@${user.username} • UID: ${user.resolvedUid.take(12)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = IvoryText)
                    }
                }
                HorizontalDivider(color = GlassBorderSubtle)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AdminSectionCard(
                        title = "Followers Control (${formatYouTubeCount(user.resolvedFollowersCount)})",
                        subtitle = "Raise, lower, or set exact follower count",
                        accent = AdminEmerald
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(100L to "+100", 1_000L to "+1K", 10_000L to "+10K", 100_000L to "+100K", 1_000_000L to "+1M").forEach { (d, lbl) ->
                                AdminQuickPillButton(label = lbl, color = AdminEmerald, onClick = { onAdjustFollowers(user, d, null) })
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(-100L to "-100", -1_000L to "-1K", -10_000L to "-10K", -100_000L to "-100K").forEach { (d, lbl) ->
                                AdminQuickPillButton(label = lbl, color = AdminAmber, onClick = { onAdjustFollowers(user, d, null) })
                            }
                            AdminQuickPillButton(label = "Set 0", color = RubyError, onClick = { onAdjustFollowers(user, null, 0L) })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = exactFollowersInput,
                                onValueChange = { exactFollowersInput = it.filter { ch -> ch.isDigit() }.take(10) },
                                label = { Text("Exact Followers") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    exactFollowersInput.toLongOrNull()?.let { exact ->
                                        onAdjustFollowers(user, null, exact)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AdminEmerald),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Set", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    AdminSectionCard(
                        title = "Channel Views, Likes & Watch Time",
                        subtitle = "Views: ${formatYouTubeCount(user.totalViews)} • Likes: ${formatYouTubeCount(user.totalLikesReceived)} • Watch: ${user.watchTimeMinutes}m",
                        accent = AdminBlue
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AdminQuickPillButton("+10K Views", AdminBlue, { onAdjustUserStats(user, 10_000L, null, 0L, null, 0L, false) })
                            AdminQuickPillButton("-10K Views", AdminAmber, { onAdjustUserStats(user, -10_000L, null, 0L, null, 0L, false) })
                            AdminQuickPillButton("+1K Likes", AdminEmerald, { onAdjustUserStats(user, 0L, null, 1_000L, null, 0L, false) })
                            AdminQuickPillButton("-1K Likes", AdminAmber, { onAdjustUserStats(user, 0L, null, -1_000L, null, 0L, false) })
                            AdminQuickPillButton("+500m Watch", AdminViolet, { onAdjustUserStats(user, 0L, null, 0L, null, 500L, false) })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = exactViewsInput,
                                onValueChange = { exactViewsInput = it.filter { ch -> ch.isDigit() }.take(10) },
                                label = { Text("Exact Views") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = exactLikesInput,
                                onValueChange = { exactLikesInput = it.filter { ch -> ch.isDigit() }.take(10) },
                                label = { Text("Exact Likes") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    onAdjustUserStats(
                                        user,
                                        0L,
                                        exactViewsInput.toLongOrNull(),
                                        0L,
                                        exactLikesInput.toLongOrNull(),
                                        0L,
                                        false
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AdminBlue),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    AdminSectionCard(
                        title = "Account Moderation & Badges",
                        subtitle = "Ban, shadow-ban, feature restrictions, verified tick & co-admin",
                        accent = RubyError
                    ) {
                        AdminToggleRow(
                            title = "Blue Verified Badge",
                            subtitle = "Show official verified checkmark on profile & posts",
                            checked = user.isVerified,
                            icon = Icons.Filled.Verified,
                            accent = AdminBlue,
                            onCheckedChange = { next ->
                                onUpdateUserModeration(
                                    user.resolvedUid,
                                    mapOf("isVerified" to next),
                                    if (next) "Verified badge granted" else "Verified badge revoked"
                                )
                            }
                        )
                        if (!isSelfOrOwner) {
                            AdminToggleRow(
                                title = "Ban / Suspend Account",
                                subtitle = if (user.isBanned) "Reason: ${user.banReason}" else "Locks user out of app immediately",
                                checked = user.isBanned,
                                icon = Icons.Filled.Block,
                                accent = RubyError,
                                onCheckedChange = { shouldBan ->
                                    if (shouldBan) {
                                        showBanDialog = true
                                    } else {
                                        onUpdateUserModeration(
                                            user.resolvedUid,
                                            mapOf("isBanned" to false, "banReason" to ""),
                                            "Account unbanned"
                                        )
                                    }
                                }
                            )
                            AdminToggleRow(
                                title = "Shadow-Ban Account",
                                subtitle = "Hide all user posts silently from public feeds",
                                checked = user.isShadowBanned,
                                icon = Icons.Filled.VisibilityOff,
                                accent = AdminAmber,
                                onCheckedChange = { next ->
                                    onUpdateUserModeration(
                                        user.resolvedUid,
                                        mapOf("isShadowBanned" to next),
                                        if (next) "Shadow-ban enabled" else "Shadow-ban lifted"
                                    )
                                }
                            )
                            AdminToggleRow(
                                title = "Block Uploads",
                                subtitle = "Prevent user from posting videos, Shorts, or photos",
                                checked = user.isUploadBlocked,
                                icon = Icons.Filled.UploadFile,
                                accent = AdminAmber,
                                onCheckedChange = { next ->
                                    onUpdateUserModeration(user.resolvedUid, mapOf("isUploadBlocked" to next), "Upload restriction updated")
                                }
                            )
                            AdminToggleRow(
                                title = "Block Comments",
                                subtitle = "Prevent user from posting or replying in comments",
                                checked = user.isCommentBlocked,
                                icon = Icons.Filled.SpeakerNotesOff,
                                accent = AdminAmber,
                                onCheckedChange = { next ->
                                    onUpdateUserModeration(user.resolvedUid, mapOf("isCommentBlocked" to next), "Comment restriction updated")
                                }
                            )
                            AdminToggleRow(
                                title = "Block Group Voice/Video Calls",
                                subtitle = "Prevent user from joining live lounge calls",
                                checked = user.isCallBlocked,
                                icon = Icons.Filled.MicOff,
                                accent = AdminAmber,
                                onCheckedChange = { next ->
                                    onUpdateUserModeration(user.resolvedUid, mapOf("isCallBlocked" to next), "Call restriction updated")
                                }
                            )
                            AdminToggleRow(
                                title = "Promote to Co-Admin",
                                subtitle = "Grant access to this Admin Command Panel",
                                checked = isCoAdmin,
                                icon = Icons.Filled.AdminPanelSettings,
                                accent = AdminViolet,
                                onCheckedChange = { next -> onToggleCoAdmin(user, next) }
                            )
                        }
                    }

                    AdminSectionCard(
                        title = "Edit Profile & Destructive Tools",
                        subtitle = "Modify user metadata or wipe user content",
                        accent = AdminViolet
                    ) {
                        VesperTextField(value = editName, onValueChange = { editName = it }, label = "Display Name")
                        VesperTextField(value = editUsername, onValueChange = { editUsername = it.filterNot(Char::isWhitespace) }, label = "Username (@handle)")
                        VesperTextField(value = editBio, onValueChange = { editBio = it }, label = "Channel Bio", singleLine = false, maxLines = 3)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onUpdateUserModeration(
                                        user.resolvedUid,
                                        mapOf(
                                            "fullName" to editName.trim(),
                                            "username" to editUsername.trim().removePrefix("@"),
                                            "bio" to editBio.trim()
                                        ),
                                        "Updated profile details"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AdminViolet),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Profile", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateUserModeration(
                                        user.resolvedUid,
                                        mapOf(
                                            "avatarUrl" to "",
                                            "profile_pic_file_id" to "",
                                            "bannerUrl" to "",
                                            "banner_file_id" to ""
                                        ),
                                        "Cleared avatar & banner"
                                    )
                                },
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text("Clear Media", color = AdminAmber)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onAdjustUserStats(user, 0L, null, 0L, null, 0L, true) },
                                border = BorderStroke(1.dp, AdminAmber.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Text("Reset All Stats to 0", color = AdminAmber)
                            }
                            OutlinedButton(
                                onClick = { confirmWipePosts = true },
                                border = BorderStroke(1.dp, RubyError.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = RubyError, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Wipe Posts", color = RubyError)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBanDialog) {
        AlertDialog(
            onDismissRequest = { showBanDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Ban @${user.username}?", color = IvoryText, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This user will immediately see a suspension gate and cannot use Vesper.", color = MutedSilver, style = MaterialTheme.typography.bodySmall)
                    VesperTextField(
                        value = banReasonDraft,
                        onValueChange = { banReasonDraft = it },
                        label = "Ban Reason",
                        singleLine = false,
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBanDialog = false
                        onUpdateUserModeration(
                            user.resolvedUid,
                            mapOf(
                                "isBanned" to true,
                                "banReason" to banReasonDraft.trim().ifBlank { "Suspended by Administrator" },
                                "bannedAtMillis" to System.currentTimeMillis()
                            ),
                            "Banned @${user.username}"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RubyError)
                ) {
                    Text("Ban Account", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBanDialog = false }) { Text("Cancel", color = MutedSilver) }
            }
        )
    }

    if (confirmWipePosts) {
        AlertDialog(
            onDismissRequest = { confirmWipePosts = false },
            containerColor = ObsidianSurface,
            title = { Text("Wipe All Posts by @${user.username}?", color = RubyError, fontWeight = FontWeight.Bold) },
            text = { Text("Every video, Short, and photo uploaded by this user will be permanently deleted.", color = IvoryText) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmWipePosts = false
                        onWipeUserPosts(user.resolvedUid, user.username)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RubyError)
                ) {
                    Text("Delete All", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipePosts = false }) { Text("Cancel", color = MutedSilver) }
            }
        )
    }
}
