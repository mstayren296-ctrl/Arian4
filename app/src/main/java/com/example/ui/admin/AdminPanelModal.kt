package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CommentsDisabled
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.EditOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.ImageNotSupported
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PersonAddDisabled
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ReportOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppAdminConfig
import com.example.data.ContentReport
import com.example.data.GroupRoom
import com.example.data.PostItem
import com.example.data.UserProfile
import com.example.data.formatYouTubeCount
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

private val ADMIN_TABS = listOf(
    "Overview (92)",
    "App Control",
    "Users & Followers",
    "Content & Likes",
    "Reports",
    "Groups & System"
)

@Composable
fun AdminPanelModal(
    appConfig: AppAdminConfig,
    users: List<UserProfile>,
    posts: List<PostItem>,
    reports: List<ContentReport>,
    groups: List<GroupRoom>,
    currentUserId: String,
    isWipingData: Boolean,
    onUpdateConfig: (Map<String, Any?>, String) -> Unit,
    onToggleConfigFlag: (String, Boolean, String) -> Unit,
    onApplyPreset: (String) -> Unit,
    onAddBlockedKeyword: (String) -> Unit,
    onRemoveBlockedKeyword: (String) -> Unit,
    onClearBlockedKeywords: () -> Unit,
    onAdjustFollowers: (UserProfile, Long?, Long?) -> Unit,
    onAdjustUserStats: (UserProfile, Long, Long?, Long, Long?, Long, Boolean) -> Unit,
    onUpdateUserModeration: (String, Map<String, Any?>, String) -> Unit,
    onToggleCoAdmin: (UserProfile, Boolean) -> Unit,
    onWipeUserPosts: (String, String) -> Unit,
    onBulkUsersAction: (Long, Long, Long, Boolean?, Boolean, String) -> Unit,
    onAdjustLikes: (PostItem, Long?, Long?) -> Unit,
    onAdjustDislikes: (PostItem, Long?, Long?) -> Unit,
    onAdjustViews: (PostItem, Long?, Long?) -> Unit,
    onAdjustComments: (PostItem, Long?, Long?) -> Unit,
    onUpdatePostModeration: (String, Map<String, Any?>, String) -> Unit,
    onTogglePinnedPost: (PostItem) -> Unit,
    onDeletePost: (String) -> Unit,
    onBulkPostsAction: (List<PostItem>, String?, Long, Long, String) -> Unit,
    onResolveReport: (String, String) -> Unit,
    onDeleteReport: (String) -> Unit,
    onClearResolvedReports: () -> Unit,
    onEndGroupCall: (String) -> Unit,
    onUpdateGroupPassword: (String, String?) -> Unit,
    onClearGroupChat: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onRecalculateCreatorStats: () -> Unit,
    onForceSyncAll: () -> Unit,
    onWipeAllUsersVideos: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var inspectAuthorFromReport by remember { mutableStateOf<UserProfile?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)

        Surface(
            color = ObsidianVoid,
            modifier = Modifier
                .fillMaxSize()
                .testTag("admin_command_panel_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header
                Surface(color = ObsidianSurface, shadowElevation = 2.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = YoutubeRed.copy(alpha = 0.16f),
                                shape = CircleShape,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = YoutubeRed,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Super Admin Panel",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = IvoryText
                                    )
                                    AdminStatusBadge("92 FEATURES", AdminEmerald)
                                    if (appConfig.isAppShutdown) {
                                        AdminStatusBadge("APP LOCKED", RubyError)
                                    }
                                }
                                Text(
                                    text = "${users.size} users • ${posts.size} posts • ${reports.count { it.status.equals("pending", true) }} pending reports",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("admin_panel_close_button")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close Admin Panel", tint = IvoryText)
                            }
                        }

                        ScrollableTabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = ObsidianSurface,
                            contentColor = IvoryText,
                            edgePadding = 12.dp,
                            indicator = { tabPositions ->
                                if (selectedTab in tabPositions.indices) {
                                    TabRowDefaults.SecondaryIndicator(
                                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                        color = YoutubeRed
                                    )
                                }
                            },
                            divider = { HorizontalDivider(color = GlassBorderSubtle) }
                        ) {
                            ADMIN_TABS.forEachIndexed { index, title ->
                                Tab(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    text = {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selectedTab == index) IvoryText else MutedSilver
                                        )
                                    },
                                    modifier = Modifier.testTag("admin_tab_$index")
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (selectedTab) {
                        0 -> AdminOverviewAnd92MatrixTab(
                            config = appConfig,
                            users = users,
                            posts = posts,
                            reports = reports,
                            groups = groups,
                            onNavigateTab = { selectedTab = it },
                            onSelectUserForInspect = { u ->
                                inspectAuthorFromReport = u
                                selectedTab = 2
                            },
                            onToggleFlag = onToggleConfigFlag,
                            onUpdateConfig = onUpdateConfig,
                            onApplyPreset = onApplyPreset,
                            onBulkUsers = onBulkUsersAction,
                            onBulkPosts = onBulkPostsAction,
                            onClearResolvedReports = onClearResolvedReports,
                            onRecalculateStats = onRecalculateCreatorStats,
                            onForceSync = onForceSyncAll,
                            onClearKeywords = onClearBlockedKeywords
                        )

                        1 -> AdminAppControlTab(
                            config = appConfig,
                            onUpdateConfig = onUpdateConfig,
                            onToggleConfigFlag = onToggleConfigFlag,
                            onApplyPreset = onApplyPreset,
                            onAddBlockedKeyword = onAddBlockedKeyword,
                            onRemoveBlockedKeyword = onRemoveBlockedKeyword,
                            onClearBlockedKeywords = onClearBlockedKeywords
                        )

                        2 -> AdminUsersTab(
                            users = users,
                            appConfig = appConfig,
                            currentUserId = currentUserId,
                            initialSelectedUser = inspectAuthorFromReport,
                            onClearInitialSelectedUser = { inspectAuthorFromReport = null },
                            onAdjustFollowers = onAdjustFollowers,
                            onAdjustUserStats = onAdjustUserStats,
                            onUpdateUserModeration = onUpdateUserModeration,
                            onToggleCoAdmin = onToggleCoAdmin,
                            onWipeUserPosts = onWipeUserPosts,
                            onBulkUsersAction = onBulkUsersAction
                        )

                        3 -> AdminContentTab(
                            posts = posts,
                            appConfig = appConfig,
                            onAdjustLikes = onAdjustLikes,
                            onAdjustDislikes = onAdjustDislikes,
                            onAdjustViews = onAdjustViews,
                            onAdjustComments = onAdjustComments,
                            onUpdatePostModeration = onUpdatePostModeration,
                            onTogglePinnedPost = onTogglePinnedPost,
                            onDeletePost = onDeletePost,
                            onBulkPostsAction = onBulkPostsAction
                        )

                        4 -> AdminReportsTab(
                            reports = reports,
                            onResolveReport = onResolveReport,
                            onDeleteReport = onDeleteReport,
                            onClearResolvedReports = onClearResolvedReports,
                            onDeleteReportedPost = onDeletePost,
                            onBanReportedUser = { uid, username, reason ->
                                onUpdateUserModeration(
                                    uid,
                                    mapOf(
                                        "isBanned" to true,
                                        "banReason" to reason,
                                        "bannedAtMillis" to System.currentTimeMillis()
                                    ),
                                    "Banned @$username"
                                )
                            },
                            onInspectAuthor = { uid ->
                                inspectAuthorFromReport = users.firstOrNull { it.resolvedUid == uid }
                                selectedTab = 2
                            },
                            onAddBlockedKeyword = onAddBlockedKeyword
                        )

                        5 -> AdminGroupsAndSystemTab(
                            groups = groups,
                            users = users,
                            posts = posts,
                            reports = reports,
                            appConfig = appConfig,
                            isWipingData = isWipingData,
                            onEndGroupCall = onEndGroupCall,
                            onUpdateGroupPassword = onUpdateGroupPassword,
                            onClearGroupChat = onClearGroupChat,
                            onDeleteGroup = onDeleteGroup,
                            onRecalculateCreatorStats = onRecalculateCreatorStats,
                            onForceSyncAll = onForceSyncAll,
                            onWipeAllUsersVideos = onWipeAllUsersVideos
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOverviewAnd92MatrixTab(
    config: AppAdminConfig,
    users: List<UserProfile>,
    posts: List<PostItem>,
    reports: List<ContentReport>,
    groups: List<GroupRoom>,
    onNavigateTab: (Int) -> Unit,
    onSelectUserForInspect: (UserProfile) -> Unit,
    onToggleFlag: (String, Boolean, String) -> Unit,
    onUpdateConfig: (Map<String, Any?>, String) -> Unit,
    onApplyPreset: (String) -> Unit,
    onBulkUsers: (Long, Long, Long, Boolean?, Boolean, String) -> Unit,
    onBulkPosts: (List<PostItem>, String?, Long, Long, String) -> Unit,
    onClearResolvedReports: () -> Unit,
    onRecalculateStats: () -> Unit,
    onForceSync: () -> Unit,
    onClearKeywords: () -> Unit
) {
    var featureSearch by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("All") }

    val all92Features = remember(config, users, posts, groups) {
        build92AdminControls(
            config = config,
            users = users,
            posts = posts,
            groups = groups,
            onNavigateTab = onNavigateTab,
            onSelectTopUser = onSelectUserForInspect,
            onToggleFlag = onToggleFlag,
            onUpdateConfig = onUpdateConfig,
            onApplyPreset = onApplyPreset,
            onBulkUsers = onBulkUsers,
            onBulkPosts = onBulkPosts,
            onClearResolvedReports = onClearResolvedReports,
            onRecalculateStats = onRecalculateStats,
            onForceSync = onForceSync,
            onClearKeywords = onClearKeywords
        )
    }

    val filteredFeatures = remember(all92Features, featureSearch, categoryFilter) {
        val q = featureSearch.trim().lowercase()
        all92Features.filter { spec ->
            val catOk = categoryFilter == "All" || spec.category.equals(categoryFilter, ignoreCase = true)
            val queryOk = q.isBlank() ||
                spec.title.lowercase().contains(q) ||
                spec.description.lowercase().contains(q) ||
                spec.category.lowercase().contains(q) ||
                "#${spec.number}" == q
            catOk && queryOk
        }
    }

    val categories = remember { listOf("All", "App Control", "Users", "Content", "Safety", "Groups & Sys") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "overview_kpis") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Total Users", formatYouTubeCount(users.size.toLong()), AdminBlue, Icons.Filled.Group, Modifier.weight(1f))
                    AdminKpiCard("Verified", "${users.count { it.isOfficialAccount }}", AdminEmerald, Icons.Filled.Verified, Modifier.weight(1f))
                    AdminKpiCard("Banned", "${users.count { it.isBanned }}", RubyError, Icons.Filled.Block, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Total Posts", formatYouTubeCount(posts.size.toLong()), YoutubeRed, Icons.Filled.Movie, Modifier.weight(1f))
                    AdminKpiCard("Total Views", formatYouTubeCount(posts.sumOf { it.viewsCount }), AdminViolet, Icons.Filled.Visibility, Modifier.weight(1f))
                    AdminKpiCard("Total Likes", formatYouTubeCount(posts.sumOf { it.likesCount }), AdminEmerald, Icons.Filled.Favorite, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminKpiCard("Videos / Shorts", "${posts.count { it.isLongVideo }} / ${posts.count { it.isShortVideo }}", AdminBlue, Icons.Filled.SlowMotionVideo, Modifier.weight(1f))
                    AdminKpiCard("Reports Open", "${reports.count { it.status.equals("pending", true) }}", AdminAmber, Icons.Filled.Flag, Modifier.weight(1f))
                    AdminKpiCard("Active Groups", "${groups.size}", AdminEmerald, Icons.Filled.Public, Modifier.weight(1f))
                }
            }
        }

        item(key = "overview_emergency_bar") {
            AdminSectionCard(
                title = "Instant Emergency App Switch (App Bondo)",
                subtitle = if (config.isAppShutdown) "App is currently LOCKED for non-admin users" else "App is currently ONLINE for everyone",
                accent = if (config.isAppShutdown) RubyError else AdminEmerald
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onToggleFlag("isAppShutdown", !config.isAppShutdown, "Master App Shutdown") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (config.isAppShutdown) AdminEmerald else RubyError
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_overview_shutdown_button")
                    ) {
                        Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (config.isAppShutdown) "Turn App ON" else "Shutdown App",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = { onApplyPreset("NORMAL") },
                        border = BorderStroke(1.dp, AdminBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Reset All Locks", color = AdminBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item(key = "matrix_search") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "92-Feature Live Command Matrix (Tap any feature to run)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = IvoryText
                )
                VesperTextField(
                    value = featureSearch,
                    onValueChange = { featureSearch = it },
                    label = "Search 92 admin features (e.g. follower, like, ban, shutdown, call)",
                    placeholder = "Search...",
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MutedSilver) },
                    modifier = Modifier.testTag("admin_matrix_search")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = YoutubeRed.copy(alpha = 0.2f),
                                selectedLabelColor = YoutubeRed
                            )
                        )
                    }
                }
            }
        }

        items(filteredFeatures, key = { "matrix_${it.number}" }) { spec ->
            AdminControlCatalogRow(spec = spec)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminAppControlTab(
    config: AppAdminConfig,
    onUpdateConfig: (Map<String, Any?>, String) -> Unit,
    onToggleConfigFlag: (String, Boolean, String) -> Unit,
    onApplyPreset: (String) -> Unit,
    onAddBlockedKeyword: (String) -> Unit,
    onRemoveBlockedKeyword: (String) -> Unit,
    onClearBlockedKeywords: () -> Unit
) {
    var shutdownTitleDraft by remember(config.shutdownTitle) { mutableStateOf(config.shutdownTitle) }
    var shutdownMsgDraft by remember(config.shutdownMessage) { mutableStateOf(config.shutdownMessage) }
    var etaDraft by remember(config.maintenanceEta) { mutableStateOf(config.maintenanceEta) }
    var announcementDraft by remember(config.announcementText) { mutableStateOf(config.announcementText) }
    var keywordDraft by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "app_shutdown_card") {
            AdminSectionCard(
                title = "Master App Kill-Switch (App Bondo)",
                subtitle = "Instantly locks the entire app for all regular users with a custom notice",
                accent = RubyError
            ) {
                AdminToggleRow(
                    title = "Shutdown Entire App",
                    subtitle = "Blocks all non-admin users on a Maintenance Screen",
                    checked = config.isAppShutdown,
                    icon = Icons.Filled.PowerSettingsNew,
                    accent = RubyError,
                    testTag = "admin_switch_app_shutdown",
                    onCheckedChange = { onToggleConfigFlag("isAppShutdown", it, "Master App Shutdown") }
                )
                VesperTextField(value = shutdownTitleDraft, onValueChange = { shutdownTitleDraft = it }, label = "Maintenance Title")
                VesperTextField(value = shutdownMsgDraft, onValueChange = { shutdownMsgDraft = it }, label = "Maintenance Message", singleLine = false, maxLines = 3)
                VesperTextField(value = etaDraft, onValueChange = { etaDraft = it }, label = "Estimated Return (ETA)")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onUpdateConfig(
                                mapOf(
                                    "shutdownTitle" to shutdownTitleDraft.trim(),
                                    "shutdownMessage" to shutdownMsgDraft.trim(),
                                    "maintenanceEta" to etaDraft.trim()
                                ),
                                "Saved maintenance screen message"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RubyError),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text("Save Lock Message", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminQuickPillButton("Preset: Emergency Lock", RubyError, { onApplyPreset("LOCKDOWN") })
                    AdminQuickPillButton("Preset: Read-Only", AdminAmber, { onApplyPreset("READ_ONLY") })
                    AdminQuickPillButton("Preset: Restore Normal", AdminEmerald, { onApplyPreset("NORMAL") })
                }
            }
        }

        item(key = "app_announcement_card") {
            AdminSectionCard(
                title = "Global Top Announcement Banner",
                subtitle = "Broadcast a live notice banner at the top of every screen",
                accent = AdminBlue
            ) {
                AdminToggleRow(
                    title = "Show Announcement Banner",
                    subtitle = "Visible across Home, Lounge & Profile",
                    checked = config.announcementEnabled,
                    icon = Icons.Filled.Campaign,
                    accent = AdminBlue,
                    testTag = "admin_switch_announcement",
                    onCheckedChange = { onToggleConfigFlag("announcementEnabled", it, "Global Announcement") }
                )
                VesperTextField(
                    value = announcementDraft,
                    onValueChange = { announcementDraft = it },
                    label = "Announcement Text",
                    singleLine = false,
                    maxLines = 3
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("info" to AdminBlue, "warning" to AdminAmber, "alert" to RubyError).forEach { (type, col) ->
                        FilterChip(
                            selected = config.announcementType.equals(type, true),
                            onClick = { onUpdateConfig(mapOf("announcementType" to type), "Banner style: $type") },
                            label = { Text(type.uppercase(), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = col.copy(alpha = 0.2f))
                        )
                    }
                }
                Button(
                    onClick = {
                        onUpdateConfig(
                            mapOf(
                                "announcementText" to announcementDraft.trim(),
                                "announcementEnabled" to announcementDraft.trim().isNotBlank()
                            ),
                            "Published global announcement"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminBlue),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Publish Announcement Live", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        item(key = "app_feature_switches_card") {
            AdminSectionCard(
                title = "Granular Feature Kill-Switches (16 Modules)",
                subtitle = "Disable or restore any platform capability live across all accounts",
                accent = AdminAmber
            ) {
                AdminToggleRow("Read-Only Mode", "Freeze all writes while keeping browsing active", config.readOnlyMode, Icons.Filled.Lock, AdminAmber, "admin_switch_readonly") {
                    onToggleConfigFlag("readOnlyMode", it, "Read-Only Mode")
                }
                AdminToggleRow("Disable New Signups", "Block new user registrations in Auth screen", config.signupsDisabled, Icons.Filled.PersonAddDisabled, RubyError, "admin_switch_signups") {
                    onToggleConfigFlag("signupsDisabled", it, "Signups Disabled")
                }
                AdminToggleRow("Disable All Uploads", "Prevent publishing any video, Short, or photo", config.uploadsDisabled, Icons.Filled.UploadFile, RubyError, "admin_switch_uploads") {
                    onToggleConfigFlag("uploadsDisabled", it, "All Uploads Disabled")
                }
                AdminToggleRow("Disable Shorts Uploads", "Block vertical Shorts creation", config.shortsDisabled, Icons.Filled.SlowMotionVideo, AdminAmber) {
                    onToggleConfigFlag("shortsDisabled", it, "Shorts Disabled")
                }
                AdminToggleRow("Disable Photo/Banner Posts", "Block image posts on community feeds", config.photoPostsDisabled, Icons.Filled.ImageNotSupported, AdminAmber) {
                    onToggleConfigFlag("photoPostsDisabled", it, "Photo Posts Disabled")
                }
                AdminToggleRow("Disable Comments Globally", "Block comments and replies across all posts", config.commentsDisabled, Icons.Filled.CommentsDisabled, AdminAmber, "admin_switch_comments") {
                    onToggleConfigFlag("commentsDisabled", it, "Comments Disabled")
                }
                AdminToggleRow("Disable Likes & Dislikes", "Pause thumbs-up & thumbs-down reactions", config.likesDisabled, Icons.Filled.HeartBroken, AdminAmber) {
                    onToggleConfigFlag("likesDisabled", it, "Reactions Disabled")
                }
                AdminToggleRow("Disable Follow / Subscribe", "Prevent subscribing or unsubscribing", config.followActionsDisabled, Icons.Filled.PersonOff, AdminAmber) {
                    onToggleConfigFlag("followActionsDisabled", it, "Follow Actions Disabled")
                }
                AdminToggleRow("Disable Group Voice & Video Calls", "Block joining live Discord-style lounge calls", config.groupCallsDisabled, Icons.Filled.PhoneDisabled, RubyError, "admin_switch_calls") {
                    onToggleConfigFlag("groupCallsDisabled", it, "Group Calls Disabled")
                }
                AdminToggleRow("Disable Creating New Groups", "Block creating new community rooms", config.groupCreationDisabled, Icons.Filled.CreateNewFolder, AdminAmber) {
                    onToggleConfigFlag("groupCreationDisabled", it, "Group Creation Disabled")
                }
                AdminToggleRow("Disable Group Voice Notes", "Disable mic voice messages in group chat", config.voiceNotesDisabled, Icons.Filled.MicOff, AdminAmber) {
                    onToggleConfigFlag("voiceNotesDisabled", it, "Voice Notes Disabled")
                }
                AdminToggleRow("Disable Global Search", "Restrict search queries across the app", config.searchDisabled, Icons.Filled.SearchOff, AdminAmber) {
                    onToggleConfigFlag("searchDisabled", it, "Search Disabled")
                }
                AdminToggleRow("Disable Content Reporting", "Pause user safety reports", config.reportsDisabled, Icons.Filled.ReportOff, AdminAmber) {
                    onToggleConfigFlag("reportsDisabled", it, "Reports Disabled")
                }
                AdminToggleRow("Disable Profile Editing", "Prevent changing names, handles, bios & avatars", config.profileEditsDisabled, Icons.Filled.EditOff, AdminAmber) {
                    onToggleConfigFlag("profileEditsDisabled", it, "Profile Edits Disabled")
                }
                AdminToggleRow("Disable Feed Auto-Play", "Stop auto-playing feed videos on scroll", config.autoPlayFeedDisabled, Icons.Filled.PauseCircle, AdminBlue) {
                    onToggleConfigFlag("autoPlayFeedDisabled", it, "Auto-Play Disabled")
                }
                AdminToggleRow("Strict 20+ Age Gate", "Require 20+ age certification at signup", config.strictAgeGate20Plus, Icons.Filled.Shield, AdminBlue) {
                    onToggleConfigFlag("strictAgeGate20Plus", it, "Strict 20+ Age Gate")
                }
            }
        }

        item(key = "app_policy_keywords_card") {
            AdminSectionCard(
                title = "Spam Keywords Filter & Upload Policy",
                subtitle = "Words blocked across uploads, comments & group messages • Title limit: ${config.maxUploadTitleLength} chars",
                accent = AdminViolet
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(40, 80, 120, 200).forEach { limit ->
                        FilterChip(
                            selected = config.maxUploadTitleLength == limit,
                            onClick = { onUpdateConfig(mapOf("maxUploadTitleLength" to limit), "Max title length: $limit chars") },
                            label = { Text("Max Title $limit") }
                        )
                    }
                    FilterChip(
                        selected = config.defaultPostVisibility.equals("Private", true),
                        onClick = {
                            val next = if (config.defaultPostVisibility.equals("Private", true)) "Public" else "Private"
                            onUpdateConfig(mapOf("defaultPostVisibility" to next), "Default upload visibility: $next")
                        },
                        label = { Text("Default: ${config.defaultPostVisibility}") }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        VesperTextField(
                            value = keywordDraft,
                            onValueChange = { keywordDraft = it },
                            label = "Add blocked keyword / spam word"
                        )
                    }
                    Button(
                        onClick = {
                            if (keywordDraft.isNotBlank()) {
                                onAddBlockedKeyword(keywordDraft)
                                keywordDraft = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminViolet),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Block", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                if (config.blockedKeywords.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        config.blockedKeywords.forEach { kw ->
                            Surface(
                                color = RubyError.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.8.dp, RubyError.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onRemoveBlockedKeyword(kw) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(kw, style = MaterialTheme.typography.labelSmall, color = RubyError)
                                    Icon(Icons.Filled.Close, contentDescription = "Remove $kw", tint = RubyError, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                    OutlinedButton(onClick = onClearBlockedKeywords) {
                        Text("Clear All Keywords", color = AdminAmber)
                    }
                }
            }
        }
    }
}
