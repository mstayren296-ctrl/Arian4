package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppAdminConfig
import com.example.data.GroupRoom
import com.example.data.PostItem
import com.example.data.UserProfile
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed

data class AdminControlSpec(
    val number: Int,
    val category: String,
    val title: String,
    val description: String,
    val isActive: Boolean? = null,
    val accent: Color = AdminBlue,
    val onExecute: () -> Unit
)

fun build92AdminControls(
    config: AppAdminConfig,
    users: List<UserProfile>,
    posts: List<PostItem>,
    groups: List<GroupRoom>,
    onNavigateTab: (Int) -> Unit,
    onSelectTopUser: (UserProfile) -> Unit,
    onToggleFlag: (String, Boolean, String) -> Unit,
    onUpdateConfig: (Map<String, Any?>, String) -> Unit,
    onApplyPreset: (String) -> Unit,
    onBulkUsers: (Long, Long, Long, Boolean?, Boolean, String) -> Unit,
    onBulkPosts: (List<PostItem>, String?, Long, Long, String) -> Unit,
    onClearResolvedReports: () -> Unit,
    onRecalculateStats: () -> Unit,
    onForceSync: () -> Unit,
    onClearKeywords: () -> Unit
): List<AdminControlSpec> {
    val topUser = users.firstOrNull()
    val firstPost = posts.firstOrNull()
    val firstGroup = groups.firstOrNull()

    return listOf(
        // 1-24: App Control & Kill Switches
        AdminControlSpec(1, "App Control", "Master App Shutdown (App Bondo)", "Lock entire app for maintenance", config.isAppShutdown, RubyError) {
            onToggleFlag("isAppShutdown", !config.isAppShutdown, "Master App Shutdown")
        },
        AdminControlSpec(2, "App Control", "Emergency Lockdown Preset", "Shutdown app + disable uploads, signups, comments & calls", null, RubyError) {
            onApplyPreset("LOCKDOWN")
        },
        AdminControlSpec(3, "App Control", "Read-Only Freeze Preset", "Allow browsing while pausing all writes", config.readOnlyMode, AdminAmber) {
            onApplyPreset("READ_ONLY")
        },
        AdminControlSpec(4, "App Control", "Restore All Normal Services", "Turn off all shutdowns and restrictions", !config.isAppShutdown && !config.readOnlyMode, AdminEmerald) {
            onApplyPreset("NORMAL")
        },
        AdminControlSpec(5, "App Control", "Read-Only Mode Switch", "Freeze posts, likes, comments & edits globally", config.readOnlyMode, AdminAmber) {
            onToggleFlag("readOnlyMode", !config.readOnlyMode, "Read-Only Mode")
        },
        AdminControlSpec(6, "App Control", "Disable New Signups", "Block new account registrations on Auth screen", config.signupsDisabled, RubyError) {
            onToggleFlag("signupsDisabled", !config.signupsDisabled, "Signups Disabled")
        },
        AdminControlSpec(7, "App Control", "Disable All Uploads", "Block uploading videos, Shorts & photos", config.uploadsDisabled, RubyError) {
            onToggleFlag("uploadsDisabled", !config.uploadsDisabled, "All Uploads Disabled")
        },
        AdminControlSpec(8, "App Control", "Disable Shorts Uploads", "Pause publishing vertical Shorts", config.shortsDisabled, AdminAmber) {
            onToggleFlag("shortsDisabled", !config.shortsDisabled, "Shorts Disabled")
        },
        AdminControlSpec(9, "App Control", "Disable Photo/Banner Posts", "Pause publishing community photo posts", config.photoPostsDisabled, AdminAmber) {
            onToggleFlag("photoPostsDisabled", !config.photoPostsDisabled, "Photo Posts Disabled")
        },
        AdminControlSpec(10, "App Control", "Disable All Comments", "Globally pause posting new comments & replies", config.commentsDisabled, AdminAmber) {
            onToggleFlag("commentsDisabled", !config.commentsDisabled, "Comments Disabled")
        },
        AdminControlSpec(11, "App Control", "Disable Likes & Dislikes", "Freeze all like/dislike reactions globally", config.likesDisabled, AdminAmber) {
            onToggleFlag("likesDisabled", !config.likesDisabled, "Likes Disabled")
        },
        AdminControlSpec(12, "App Control", "Disable Follow / Subscribe", "Prevent subscribing or unsubscribing channels", config.followActionsDisabled, AdminAmber) {
            onToggleFlag("followActionsDisabled", !config.followActionsDisabled, "Follows Disabled")
        },
        AdminControlSpec(13, "App Control", "Disable Group Voice/Video Calls", "Pause joining Discord-style lounge calls", config.groupCallsDisabled, RubyError) {
            onToggleFlag("groupCallsDisabled", !config.groupCallsDisabled, "Group Calls Disabled")
        },
        AdminControlSpec(14, "App Control", "Disable Creating New Groups", "Prevent creating new community lounge rooms", config.groupCreationDisabled, AdminAmber) {
            onToggleFlag("groupCreationDisabled", !config.groupCreationDisabled, "Group Creation Disabled")
        },
        AdminControlSpec(15, "App Control", "Disable Group Voice Notes", "Block microphone voice note recording in chat", config.voiceNotesDisabled, AdminAmber) {
            onToggleFlag("voiceNotesDisabled", !config.voiceNotesDisabled, "Voice Notes Disabled")
        },
        AdminControlSpec(16, "App Control", "Disable Global Search", "Hide or restrict search queries", config.searchDisabled, AdminAmber) {
            onToggleFlag("searchDisabled", !config.searchDisabled, "Search Disabled")
        },
        AdminControlSpec(17, "App Control", "Disable Content Reporting", "Temporarily pause report submissions", config.reportsDisabled, AdminAmber) {
            onToggleFlag("reportsDisabled", !config.reportsDisabled, "Reports Disabled")
        },
        AdminControlSpec(18, "App Control", "Disable Profile Editing", "Lock channel name, handle, bio & avatar edits", config.profileEditsDisabled, AdminAmber) {
            onToggleFlag("profileEditsDisabled", !config.profileEditsDisabled, "Profile Edits Disabled")
        },
        AdminControlSpec(19, "App Control", "Disable Auto-Play Feed", "Stop auto-playing videos in Home Feed", config.autoPlayFeedDisabled, AdminBlue) {
            onToggleFlag("autoPlayFeedDisabled", !config.autoPlayFeedDisabled, "Auto-Play Disabled")
        },
        AdminControlSpec(20, "App Control", "Strict 20+ Age Gate", "Enforce 20+ signup age verification", config.strictAgeGate20Plus, AdminBlue) {
            onToggleFlag("strictAgeGate20Plus", !config.strictAgeGate20Plus, "Strict 20+ Age Gate")
        },
        AdminControlSpec(21, "App Control", "Default New Uploads Private", "Force new uploads to Private for review", config.defaultPostVisibility.equals("Private", true), AdminViolet) {
            val next = if (config.defaultPostVisibility.equals("Private", true)) "Public" else "Private"
            onUpdateConfig(mapOf("defaultPostVisibility" to next), "Default visibility set to $next")
        },
        AdminControlSpec(22, "App Control", "Global Announcement Banner", "Show top banner across all user screens", config.announcementEnabled, AdminBlue) {
            onToggleFlag("announcementEnabled", !config.announcementEnabled, "Announcement Banner")
        },
        AdminControlSpec(23, "App Control", "Customize Maintenance Message", "Edit shutdown screen title, message & ETA", null, AdminBlue) {
            onNavigateTab(1)
        },
        AdminControlSpec(24, "App Control", "Clear Blocked Spam Keywords", "Remove all ${config.blockedKeywords.size} restricted keywords", null, AdminAmber) {
            onClearKeywords()
        },

        // 25-54: Users & Followers Controls
        AdminControlSpec(25, "Users", "Search & Inspect Any Account", "Open full User Manager (${users.size} users)", null, AdminBlue) { onNavigateTab(2) },
        AdminControlSpec(26, "Users", "Bulk +100 Followers (All Users)", "Add 100 followers to every account", null, AdminEmerald) { onBulkUsers(100L, 0L, 0L, null, false, "+100 Followers") },
        AdminControlSpec(27, "Users", "Bulk +1K Followers (All Users)", "Add 1,000 followers to every account", null, AdminEmerald) { onBulkUsers(1_000L, 0L, 0L, null, false, "+1K Followers") },
        AdminControlSpec(28, "Users", "Bulk +10K Followers (All Users)", "Add 10,000 followers to every account", null, AdminEmerald) { onBulkUsers(10_000L, 0L, 0L, null, false, "+10K Followers") },
        AdminControlSpec(29, "Users", "Bulk +100K Followers (All Users)", "Add 100,000 followers to every account", null, AdminEmerald) { onBulkUsers(100_000L, 0L, 0L, null, false, "+100K Followers") },
        AdminControlSpec(30, "Users", "Bulk -1K Followers (All Users)", "Reduce followers by 1,000 across accounts", null, AdminAmber) { onBulkUsers(-1_000L, 0L, 0L, null, false, "-1K Followers") },
        AdminControlSpec(31, "Users", "Bulk +10K Views (All Creators)", "Boost total views across all creators", null, AdminBlue) { onBulkUsers(0L, 10_000L, 0L, null, false, "+10K Views") },
        AdminControlSpec(32, "Users", "Bulk +5K Likes (All Creators)", "Boost total likes received across creators", null, AdminBlue) { onBulkUsers(0L, 0L, 5_000L, null, false, "+5K Likes") },
        AdminControlSpec(33, "Users", "Bulk Grant Blue Verified Tick", "Verify all creator accounts at once", null, AdminBlue) { onBulkUsers(0L, 0L, 0L, true, false, "Verify All") },
        AdminControlSpec(34, "Users", "Bulk Revoke Verified Ticks", "Remove verified badge from creators", null, AdminAmber) { onBulkUsers(0L, 0L, 0L, false, false, "Unverify All") },
        AdminControlSpec(35, "Users", "Bulk Unban All Banned Users", "Lift all active account suspensions", null, AdminEmerald) { onBulkUsers(0L, 0L, 0L, null, true, "Unban All") },
        AdminControlSpec(36, "Users", "Set Exact Followers Count", "Type exact custom follower count for a user", null, AdminEmerald) {
            if (topUser != null) onSelectTopUser(topUser) else onNavigateTab(2)
        },
        AdminControlSpec(37, "Users", "Ban Account with Custom Reason", "Lock out violating user immediately", null, RubyError) { onNavigateTab(2) },
        AdminControlSpec(38, "Users", "Unban Suspended Account", "Restore access for a banned user", null, AdminEmerald) { onNavigateTab(2) },
        AdminControlSpec(39, "Users", "Shadow-Ban Account", "Silently hide user's content from feeds", null, AdminAmber) { onNavigateTab(2) },
        AdminControlSpec(40, "Users", "Lift Shadow-Ban", "Restore public visibility for user", null, AdminEmerald) { onNavigateTab(2) },
        AdminControlSpec(41, "Users", "Block User Uploads", "Restrict uploads for specific user", null, AdminAmber) { onNavigateTab(2) },
        AdminControlSpec(42, "Users", "Block User Comments", "Mute user from commenting anywhere", null, AdminAmber) { onNavigateTab(2) },
        AdminControlSpec(43, "Users", "Block User Group Calls", "Prevent user from joining voice/video calls", null, AdminAmber) { onNavigateTab(2) },
        AdminControlSpec(44, "Users", "Promote User to Co-Admin", "Grant full admin panel access to trusted UID", null, AdminViolet) { onNavigateTab(2) },
        AdminControlSpec(45, "Users", "Demote Co-Admin", "Revoke admin access from a user", null, RubyError) { onNavigateTab(2) },
        AdminControlSpec(46, "Users", "Edit Any User's Display Name", "Rename channel directly", null, AdminBlue) {
            if (topUser != null) onSelectTopUser(topUser) else onNavigateTab(2)
        },
        AdminControlSpec(47, "Users", "Edit Any User's @Handle", "Update channel handle", null, AdminBlue) {
            if (topUser != null) onSelectTopUser(topUser) else onNavigateTab(2)
        },
        AdminControlSpec(48, "Users", "Edit Any User's Bio", "Rewrite channel bio", null, AdminBlue) {
            if (topUser != null) onSelectTopUser(topUser) else onNavigateTab(2)
        },
        AdminControlSpec(49, "Users", "Clear User Avatar & Banner", "Reset inappropriate profile imagery", null, AdminAmber) {
            if (topUser != null) onSelectTopUser(topUser) else onNavigateTab(2)
        },
        AdminControlSpec(50, "Users", "Adjust User Views & Watch Minutes", "Raise or lower creator analytics", null, AdminBlue) {
            if (topUser != null) onSelectTopUser(topUser) else onNavigateTab(2)
        },
        AdminControlSpec(51, "Users", "Reset Single User Stats to 0", "Zero out followers, views, likes & watch time", null, RubyError) {
            if (topUser != null) onSelectTopUser(topUser) else onNavigateTab(2)
        },
        AdminControlSpec(52, "Users", "Wipe All Posts of Specific User", "Delete all videos, Shorts & photos of a user", null, RubyError) {
            if (topUser != null) onSelectTopUser(topUser) else onNavigateTab(2)
        },
        AdminControlSpec(53, "Users", "Inspect Official Channel", "Jump to @official channel stats", null, AdminBlue) {
            val official = users.firstOrNull { it.isOwnerAccount } ?: topUser
            if (official != null) onSelectTopUser(official) else onNavigateTab(2)
        },
        AdminControlSpec(54, "Users", "Sync Creator Stats From Posts", "Recalculate views & likes per creator", null, AdminEmerald) {
            onRecalculateStats()
        },

        // 55-76: Content, Likes, Dislikes & Views
        AdminControlSpec(55, "Content", "Browse All Videos, Shorts & Photos", "Manage ${posts.size} total posts (including Private)", null, YoutubeRed) { onNavigateTab(3) },
        AdminControlSpec(56, "Content", "Bulk +500 Likes (All Posts)", "Add 500 likes to every post", null, AdminEmerald) { onBulkPosts(posts, null, 500L, 0L, "+500 Likes") },
        AdminControlSpec(57, "Content", "Bulk +5K Likes (All Posts)", "Add 5,000 likes to every post", null, AdminEmerald) { onBulkPosts(posts, null, 5_000L, 0L, "+5K Likes") },
        AdminControlSpec(58, "Content", "Bulk -500 Likes (All Posts)", "Decrease likes across all posts", null, AdminAmber) { onBulkPosts(posts, null, -500L, 0L, "-500 Likes") },
        AdminControlSpec(59, "Content", "Bulk +5K Views (All Posts)", "Add 5,000 views to every video & Short", null, AdminBlue) { onBulkPosts(posts, null, 0L, 5_000L, "+5K Views") },
        AdminControlSpec(60, "Content", "Bulk +50K Views (All Posts)", "Viral boost +50K views on all posts", null, AdminBlue) { onBulkPosts(posts, null, 0L, 50_000L, "+50K Views") },
        AdminControlSpec(61, "Content", "Bulk Make All Posts Public", "Publish every Private post to feeds", null, AdminEmerald) { onBulkPosts(posts, "Public", 0L, 0L, "All Public") },
        AdminControlSpec(62, "Content", "Bulk Make All Posts Private", "Hide all posts from public feeds", null, AdminAmber) { onBulkPosts(posts, "Private", 0L, 0L, "All Private") },
        AdminControlSpec(63, "Content", "Increase Single Post Likes", "+100 / +1K / +10K / +100K Likes", null, AdminEmerald) { onNavigateTab(3) },
        AdminControlSpec(64, "Content", "Decrease Single Post Likes", "Reduce likes or reset to 0", null, AdminAmber) { onNavigateTab(3) },
        AdminControlSpec(65, "Content", "Set Exact Post Likes Count", "Enter any exact number of likes", null, AdminEmerald) { onNavigateTab(3) },
        AdminControlSpec(66, "Content", "Adjust Post Dislikes Count", "Raise, lower, or set exact dislikes", null, AdminAmber) { onNavigateTab(3) },
        AdminControlSpec(67, "Content", "Adjust Post Views Count", "Raise, lower, or set exact views", null, AdminBlue) { onNavigateTab(3) },
        AdminControlSpec(68, "Content", "Adjust Post Comments Counter", "Modify displayed comment count", null, AdminViolet) { onNavigateTab(3) },
        AdminControlSpec(69, "Content", "Pin Post to Top of Home Feed", "Feature any video or photo at position #1", firstPost?.isPinned, AdminEmerald) { onNavigateTab(3) },
        AdminControlSpec(70, "Content", "Mark Post as Featured Pick", "Highlight featured content", firstPost?.isFeatured, AdminAmber) { onNavigateTab(3) },
        AdminControlSpec(71, "Content", "Lock Comments on Any Post", "Freeze comments on a specific video", firstPost?.commentsLocked, RubyError) { onNavigateTab(3) },
        AdminControlSpec(72, "Content", "Flag Post 18+ Age-Restricted", "Apply mature warning tag", firstPost?.isAgeRestricted, AdminAmber) { onNavigateTab(3) },
        AdminControlSpec(73, "Content", "Force Post Public / Private", "Override creator visibility setting", null, AdminViolet) { onNavigateTab(3) },
        AdminControlSpec(74, "Content", "Edit Post Title & Description", "Modify title/caption of any creator post", null, AdminBlue) { onNavigateTab(3) },
        AdminControlSpec(75, "Content", "Change Post Category", "Re-categorize to Music, Gaming, Tech, etc.", null, AdminBlue) { onNavigateTab(3) },
        AdminControlSpec(76, "Content", "Delete Any Video/Short/Photo", "Remove any post instantly from all feeds", null, RubyError) { onNavigateTab(3) },

        // 77-84: Safety & Reports Queue
        AdminControlSpec(77, "Safety", "Open Live Reports Queue", "Review all user-submitted reports", null, RubyError) { onNavigateTab(4) },
        AdminControlSpec(78, "Safety", "Resolve Pending Reports", "Mark reviewed reports as resolved", null, AdminEmerald) { onNavigateTab(4) },
        AdminControlSpec(79, "Safety", "Dismiss False Reports", "Dismiss invalid reports cleanly", null, Color(0xFF94A3B8)) { onNavigateTab(4) },
        AdminControlSpec(80, "Safety", "1-Tap Delete Reported Content", "Remove reported post from report queue", null, RubyError) { onNavigateTab(4) },
        AdminControlSpec(81, "Safety", "1-Tap Ban Reported Author", "Suspend creator directly from report card", null, RubyError) { onNavigateTab(4) },
        AdminControlSpec(82, "Safety", "Clear Resolved & Dismissed Reports", "Purge handled reports from cloud database", null, AdminAmber) { onClearResolvedReports() },
        AdminControlSpec(83, "Safety", "Auto-Filter Spam Keywords", "Manage restricted word blocklist (${config.blockedKeywords.size} active)", null, AdminAmber) { onNavigateTab(1) },
        AdminControlSpec(84, "Safety", "Block Word Directly from Report", "Add offensive title term to global blocklist", null, AdminAmber) { onNavigateTab(4) },

        // 85-92: Groups, Voice Calls & System
        AdminControlSpec(85, "Groups & Sys", "Manage Group Lounge Rooms", "Inspect all ${groups.size} community rooms", null, AdminBlue) { onNavigateTab(5) },
        AdminControlSpec(86, "Groups & Sys", "Force End Active Group Voice Call", "Disconnect all participants in a room", null, RubyError) {
            if (firstGroup != null) onNavigateTab(5) else onNavigateTab(5)
        },
        AdminControlSpec(87, "Groups & Sys", "Unlock / Remove Group Password", "Remove lock from any private group", null, AdminEmerald) { onNavigateTab(5) },
        AdminControlSpec(88, "Groups & Sys", "Set / Reset Group Password", "Change room passcode as Admin", null, AdminBlue) { onNavigateTab(5) },
        AdminControlSpec(89, "Groups & Sys", "Clear Group Chat Messages", "Purge all messages in a lounge room", null, AdminAmber) { onNavigateTab(5) },
        AdminControlSpec(90, "Groups & Sys", "Delete Any Group Room", "Remove room & chat history permanently", null, RubyError) { onNavigateTab(5) },
        AdminControlSpec(91, "Groups & Sys", "Force Cloud Refresh & Sync", "Re-fetch posts, creators, groups & telemetry", null, AdminBlue) { onForceSync() },
        AdminControlSpec(92, "Groups & Sys", "Export JSON Audit & Global Wipe", "Share platform telemetry or wipe all media", null, AdminViolet) { onNavigateTab(5) }
    )
}

@Composable
fun AdminControlCatalogRow(
    spec: AdminControlSpec,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, if (spec.isActive == true) spec.accent.copy(alpha = 0.55f) else GlassBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = spec.onExecute)
            .testTag("admin_feature_${spec.number}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = spec.accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(34.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "#${spec.number}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = spec.accent
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    AdminStatusBadge(spec.category, spec.accent)
                }
                Text(
                    text = spec.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            when (spec.isActive) {
                true -> Icon(Icons.Filled.CheckCircle, contentDescription = "Active", tint = spec.accent, modifier = Modifier.size(20.dp))
                false -> Icon(Icons.Filled.RadioButtonUnchecked, contentDescription = "Inactive", tint = MutedSilver, modifier = Modifier.size(20.dp))
                null -> Icon(Icons.Filled.ArrowForward, contentDescription = "Execute", tint = spec.accent, modifier = Modifier.size(18.dp))
            }
        }
    }
}
