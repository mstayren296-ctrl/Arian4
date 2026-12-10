package com.example.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.data.FirebaseBootstrap
import com.example.data.MONETIZATION_FOLLOWERS_GOAL
import com.example.data.MONETIZATION_WATCH_TIME_GOAL_MIN
import com.example.data.OrderRecord
import com.example.data.PostItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.CloudSettingsDialog
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.LuxuryEmptyStateCard
import com.example.ui.components.PremiumGlassIconButton
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperTextField
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.permissions.evaluateVesperPermissions
import com.example.ui.search.FollowUsersSheetDialog
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed

private enum class ProfileTab {
    VIDEOS,
    SHORTS,
    ALL_POSTS,
    ORDERS
}

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    userPosts: List<PostItem>,
    ordersState: UiState<List<OrderRecord>>,
    currentUserId: String = "",
    followingUserIds: Set<String> = emptySet(),
    googleWebClientId: String,
    telegramBotToken: String,
    telegramChannelId: String,
    onSaveSettings: (webClientId: String, botToken: String, channelId: String) -> Unit,
    onTestTelegram: ((Result<String>) -> Unit) -> Unit,
    onUpdateProfile: (fullName: String, username: String, bio: String, avatarUri: Uri?, onResult: (Result<Unit>) -> Unit) -> Unit,
    onToggleFollow: (String) -> Unit = {},
    onFetchUsers: suspend (List<String>) -> List<UserProfile> = { emptyList() },
    onOpenCreator: (UserProfile) -> Unit = {},
    onRefreshProfile: () -> Unit = {},
    onOpenPermissions: () -> Unit,
    onOpenUpload: () -> Unit,
    onOpenWatchPost: (PostItem) -> Unit,
    onDeletePost: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(ProfileTab.VIDEOS) }
    var previewPost by remember { mutableStateOf<PostItem?>(null) }
    var permRefreshTick by remember { mutableIntStateOf(0) }
    var followModalTitle by remember { mutableStateOf<String?>(null) }
    var followModalIds by remember { mutableStateOf<List<String>>(emptyList()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permRefreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permSpecs = remember(permRefreshTick) { evaluateVesperPermissions(context) }
    val grantedPermCount = permSpecs.count { it.isGranted }

    val authUser = remember { FirebaseBootstrap.auth.currentUser }
    val resolvedName = userProfile?.fullName?.takeIf { it.isNotBlank() }
        ?: authUser?.displayName?.takeIf { it.isNotBlank() }
        ?: "Vesper Creator"
    val resolvedUsername = userProfile?.username?.takeIf { it.isNotBlank() }
        ?: authUser?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "creator"
    val resolvedAvatar = userProfile?.resolvedAvatarRef?.takeIf { it.isNotBlank() }
        ?: authUser?.photoUrl?.toString().orEmpty()

    val followersTotal = userProfile?.resolvedFollowersCount ?: 0L
    val followingTotal = userProfile?.resolvedFollowingCount ?: 0L
    val watchTimeMinutes = userProfile?.watchTimeMinutes ?: 0L

    val longVideoPosts = remember(userPosts) {
        userPosts.filter { it.resolvedMediaType == "video" && !it.isReel && it.aspectRatio >= 1f }
    }
    val shortsPosts = remember(userPosts) {
        userPosts.filter { it.isReel || (it.resolvedMediaType == "video" && it.aspectRatio < 1f) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val columnCount = if (maxWidth >= 680.dp) 3 else 2

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item(key = "profile_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Your Channel",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = IvoryText
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumGlassIconButton(
                            icon = Icons.Outlined.Refresh,
                            contentDescription = "Refresh channel",
                            onClick = onRefreshProfile,
                            tint = MutedSilver,
                            size = 38.dp,
                            testTag = "profile_refresh_button"
                        )
                        PremiumGlassIconButton(
                            icon = Icons.Outlined.Security,
                            contentDescription = "Permissions (${grantedPermCount}/${permSpecs.size})",
                            onClick = onOpenPermissions,
                            tint = MutedSilver,
                            size = 38.dp,
                            testTag = "profile_permissions_button"
                        )
                        PremiumGlassIconButton(
                            icon = Icons.Outlined.Settings,
                            contentDescription = "Settings & Monetization",
                            onClick = { showSettingsDialog = true },
                            tint = YoutubeRed,
                            size = 38.dp,
                            testTag = "profile_settings_button"
                        )
                        PremiumGlassIconButton(
                            icon = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = "Sign out",
                            onClick = onSignOut,
                            tint = RubyError,
                            size = 38.dp,
                            testTag = "sign_out_button"
                        )
                    }
                }
            }

            item(key = "profile_card") {
                FrostedGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        VesperAvatar(
                            avatarUrl = resolvedAvatar,
                            fallbackName = resolvedName,
                            size = 76.dp,
                            hasActiveStoryRing = userProfile?.isMonetized == true
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = resolvedName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText
                            )
                            if (userProfile?.isMonetized == true) {
                                Spacer(Modifier.width(5.dp))
                                Icon(Icons.Outlined.Verified, contentDescription = "Monetized", tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = "@$resolvedUsername",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSilver
                        )
                        val bioText = userProfile?.bio.orEmpty()
                        if (bioText.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = bioText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSilver
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatColumn(
                                value = longVideoPosts.size.toString(),
                                label = "Videos",
                                accent = YoutubeRed,
                                onClick = { selectedTab = ProfileTab.VIDEOS }
                            )
                            StatColumn(
                                value = shortsPosts.size.toString(),
                                label = "Shorts",
                                accent = YoutubeRed,
                                onClick = { selectedTab = ProfileTab.SHORTS }
                            )
                            StatColumn(
                                value = followersTotal.toString(),
                                label = "Followers",
                                accent = IvoryText,
                                onClick = {
                                    followModalTitle = "Followers"
                                    followModalIds = userProfile?.followers.orEmpty()
                                },
                                testTag = "profile_followers_stat"
                            )
                            StatColumn(
                                value = followingTotal.toString(),
                                label = "Following",
                                accent = IvoryText,
                                onClick = {
                                    followModalTitle = "Following"
                                    followModalIds = userProfile?.following.orEmpty()
                                },
                                testTag = "profile_following_stat"
                            )
                            StatColumn(
                                value = "${watchTimeMinutes}m",
                                label = "Watch",
                                accent = EmeraldSuccess,
                                onClick = { showSettingsDialog = true }
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, GlassBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ObsidianElevated,
                                    contentColor = IvoryText
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, tint = IvoryText, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Channel", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenUpload,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, YoutubeRed.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = YoutubeRed.copy(alpha = 0.08f),
                                    contentColor = YoutubeRed
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("profile_upload_video_button")
                            ) {
                                Icon(Icons.Outlined.Videocam, contentDescription = null, tint = YoutubeRed, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Upload", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            }
                        }
                    }
                }
            }

            item(key = "monetization_card") {
                MonetizationCard(
                    followersCount = followersTotal,
                    watchTimeMinutes = watchTimeMinutes,
                    onOpenSettings = { showSettingsDialog = true },
                    modifier = Modifier.widthIn(max = 680.dp)
                )
            }

            // Segmented Tabs: Videos / Shorts / All / Orders
            item(key = "profile_tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianElevated)
                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProfileTabPill(
                        label = "Videos (${longVideoPosts.size})",
                        icon = Icons.Outlined.MovieCreation,
                        selected = selectedTab == ProfileTab.VIDEOS,
                        onClick = { selectedTab = ProfileTab.VIDEOS },
                        modifier = Modifier.weight(1f).testTag("profile_tab_videos")
                    )
                    ProfileTabPill(
                        label = "Shorts (${shortsPosts.size})",
                        icon = Icons.Outlined.Smartphone,
                        selected = selectedTab == ProfileTab.SHORTS,
                        onClick = { selectedTab = ProfileTab.SHORTS },
                        modifier = Modifier.weight(1f).testTag("profile_tab_shorts")
                    )
                    ProfileTabPill(
                        label = "All (${userPosts.size})",
                        icon = Icons.Outlined.Collections,
                        selected = selectedTab == ProfileTab.ALL_POSTS,
                        onClick = { selectedTab = ProfileTab.ALL_POSTS },
                        modifier = Modifier.weight(1f).testTag("profile_tab_all")
                    )
                    ProfileTabPill(
                        label = "Orders",
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        selected = selectedTab == ProfileTab.ORDERS,
                        onClick = { selectedTab = ProfileTab.ORDERS },
                        modifier = Modifier.weight(1f).testTag("profile_tab_orders")
                    )
                }
            }

            when (selectedTab) {
                ProfileTab.VIDEOS, ProfileTab.SHORTS, ProfileTab.ALL_POSTS -> {
                    val displayedPosts = when (selectedTab) {
                        ProfileTab.VIDEOS -> longVideoPosts
                        ProfileTab.SHORTS -> shortsPosts
                        else -> userPosts
                    }
                    if (displayedPosts.isEmpty()) {
                        item(key = "empty_account_media_${selectedTab.name}") {
                            LuxuryEmptyStateCard(
                                title = when (selectedTab) {
                                    ProfileTab.VIDEOS -> "No Long Videos Yet"
                                    ProfileTab.SHORTS -> "No Shorts Uploaded Yet"
                                    else -> "Your Channel Vault Is Empty"
                                },
                                subtitle = "Videos & Shorts you upload are stored on Telegram Cloud and appear cleanly right here.",
                                icon = Icons.Outlined.MovieCreation,
                                ctaText = "Upload Now",
                                onCtaClick = onOpenUpload,
                                testTag = "profile_empty_upload_cta",
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    } else {
                        val gridCols = if (selectedTab == ProfileTab.SHORTS) (columnCount + 1).coerceAtMost(3) else columnCount
                        val rows = displayedPosts.chunked(gridCols)
                        items(rows, key = { row -> "${selectedTab.name}_" + row.joinToString("_") { it.resolvedPostId } }) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { post ->
                                    ProfileMediaGridCard(
                                        post = post,
                                        cardAspectRatio = if (selectedTab == ProfileTab.SHORTS || post.isReel) 9f / 16f else 0.88f,
                                        onClick = {
                                            if (post.resolvedMediaType == "video" && !post.isReel) {
                                                onOpenWatchPost(post)
                                            } else {
                                                previewPost = post
                                            }
                                        },
                                        onDelete = { onDeletePost(post.resolvedPostId) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(gridCols - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                ProfileTab.ORDERS -> {
                    when (ordersState) {
                        is UiState.Success -> {
                            val orders = ordersState.data
                            if (orders.isEmpty()) {
                                item(key = "no_orders") {
                                    FrostedGlassCard(
                                        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                                    ) {
                                        Text(
                                            text = "No orders placed yet. Explore the Atelier tab to acquire pieces.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MutedSilver
                                        )
                                    }
                                }
                            } else {
                                items(orders, key = { it.id }) { order ->
                                    FrostedGlassCard(
                                        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                                        contentPadding = PaddingValues(14.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "ORDER #${order.id.take(8).uppercase()}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = YoutubeRed
                                                )
                                                Surface(
                                                    color = EmeraldSuccess.copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = order.status,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = EmeraldSuccess,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            order.itemsSummary.forEach { line ->
                                                Text(line, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                                            }
                                            Text("Ship to: ${order.shippingAddress}", style = MaterialTheme.typography.bodySmall, color = MutedSilver)
                                            Text(
                                                text = "Total: $${"%.2f".format(order.totalAmount)}",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    color = YoutubeRed,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        is UiState.Error -> {
                            item(key = "orders_error") {
                                Text(ordersState.message, color = RubyError)
                            }
                        }
                        UiState.Loading -> {
                            item(key = "orders_loading") {
                                CircularProgressIndicator(color = YoutubeRed)
                            }
                        }
                    }
                }
            }
        }
    }

    val activePreview = previewPost
    if (activePreview != null) {
        ProfileMediaPreviewDialog(
            post = activePreview,
            onDelete = {
                onDeletePost(activePreview.resolvedPostId)
                previewPost = null
            },
            onDismiss = { previewPost = null }
        )
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = resolvedName,
            initialUsername = resolvedUsername,
            initialBio = userProfile?.bio.orEmpty(),
            initialAvatarUrl = resolvedAvatar,
            onDismiss = { showEditDialog = false },
            onSave = { name, username, bio, avatarUri, onDone ->
                onUpdateProfile(name, username, bio, avatarUri) { result ->
                    onDone(result)
                    if (result.isSuccess) {
                        showEditDialog = false
                    }
                }
            }
        )
    }

    if (showSettingsDialog) {
        CloudSettingsDialog(
            currentWebClientId = googleWebClientId,
            currentBotToken = telegramBotToken,
            currentChannelId = telegramChannelId,
            followersCount = followersTotal,
            watchTimeMinutes = watchTimeMinutes,
            showMonetizationSection = true,
            onTestTelegram = onTestTelegram,
            onDismiss = { showSettingsDialog = false },
            onSave = { clientId, botToken, channelId ->
                onSaveSettings(clientId, botToken, channelId)
                showSettingsDialog = false
            }
        )
    }

    val activeFollowTitle = followModalTitle
    if (activeFollowTitle != null) {
        FollowUsersSheetDialog(
            title = activeFollowTitle,
            userIds = followModalIds,
            currentUserId = currentUserId,
            followingUserIds = followingUserIds,
            onFetchUsers = onFetchUsers,
            onToggleFollow = onToggleFollow,
            onSelectUser = { picked ->
                followModalTitle = null
                if (picked.resolvedUid != currentUserId) {
                    onOpenCreator(picked)
                }
            },
            onDismiss = { followModalTitle = null }
        )
    }
}

@Composable
private fun StatColumn(
    value: String,
    label: String,
    accent: Color,
    onClick: () -> Unit = {},
    testTag: String? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSilver
        )
    }
}

@Composable
private fun MonetizationCard(
    followersCount: Long,
    watchTimeMinutes: Long,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMonetized = followersCount >= MONETIZATION_FOLLOWERS_GOAL &&
        watchTimeMinutes >= MONETIZATION_WATCH_TIME_GOAL_MIN

    FrostedGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenSettings)
            .testTag("profile_monetization_card"),
        shape = RoundedCornerShape(16.dp),
        borderBrush = Brush.linearGradient(
            if (isMonetized) listOf(EmeraldSuccess, EmeraldSuccess)
            else listOf(GlassBorder, GlassBorder)
        ),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.MonetizationOn,
                        contentDescription = null,
                        tint = if (isMonetized) EmeraldSuccess else YoutubeRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Creator Monetization",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = IvoryText
                    )
                }
                Surface(
                    color = if (isMonetized) EmeraldSuccess.copy(alpha = 0.16f) else YoutubeRed.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isMonetized) "MONETIZATION ON" else "IN PROGRESS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isMonetized) EmeraldSuccess else YoutubeRed,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Followers", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                    Text("$followersCount / 3,000", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = IvoryText)
                }
                LinearProgressIndicator(
                    progress = { (followersCount.toFloat() / MONETIZATION_FOLLOWERS_GOAL.toFloat()).coerceIn(0f, 1f) },
                    color = YoutubeRed,
                    trackColor = ObsidianElevated,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                )

                Spacer(Modifier.height(4.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Watch Time", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                    Text("$watchTimeMinutes / 20,000,000 min", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = IvoryText)
                }
                LinearProgressIndicator(
                    progress = { (watchTimeMinutes.toFloat() / MONETIZATION_WATCH_TIME_GOAL_MIN.toFloat()).coerceIn(0f, 1f) },
                    color = EmeraldSuccess,
                    trackColor = ObsidianElevated,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

@Composable
private fun ProfileTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) GlassBorder else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) YoutubeRed else MutedSilver,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) IvoryText else MutedSilver,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileMediaGridCard(
    post: PostItem,
    cardAspectRatio: Float = 0.84f,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVideo = post.resolvedMediaType == "video" || post.isReel
    val posterUrl = remember(post.resolvedMediaRef, post.resolvedThumbRef, isVideo) {
        val explicitThumb = post.resolvedThumbRef
        when {
            explicitThumb.isNotBlank() -> explicitThumb
            !isVideo -> post.resolvedMediaRef
            else -> ""
        }
    }
    val resolvedPosterModel = rememberResolvedMediaModel(posterUrl, defaultExt = "jpg")

    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier
            .aspectRatio(cardAspectRatio)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("profile_media_card_${post.resolvedPostId}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1F1F24), Color(0xFF0E0E10))
                        )
                    )
            )
            if (resolvedPosterModel != null) {
                AsyncImage(
                    model = resolvedPosterModel,
                    contentDescription = post.resolvedTitle.ifBlank { "Uploaded creation" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            // Direct Delete Button Top-Start
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.68f))
                    .clickable(onClick = onDelete)
                    .testTag("profile_card_delete_${post.resolvedPostId}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete video",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            if (isVideo) {
                Surface(
                    color = if (post.isReel) YoutubeRed else Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = "Video",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (post.isReel) "SHORT" else "16:9",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.68f))
                        .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play video",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val titleText = post.resolvedTitle.ifBlank { post.caption }
                if (titleText.isNotBlank()) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = YoutubeRed, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(post.likesCount.toString(), style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(post.commentsCount.toString(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMediaPreviewDialog(
    post: PostItem,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var isMuted by remember { mutableStateOf(false) }
    val isVideo = post.resolvedMediaType == "video" || post.isReel

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (isVideo) {
                VesperVideoPlayer(
                    videoUrl = post.resolvedMediaRef,
                    isActive = true,
                    isMuted = isMuted,
                    onToggleMute = { isMuted = !isMuted },
                    showControls = true,
                    cropToFill = false,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val previewImageModel = rememberResolvedMediaModel(post.resolvedMediaRef, defaultExt = "jpg")
                AsyncImage(
                    model = previewImageModel,
                    contentDescription = post.resolvedTitle.ifBlank { "Creation preview" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PremiumGlassIconButton(
                    icon = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete video",
                    onClick = onDelete,
                    tint = RubyError,
                    testTag = "profile_preview_delete_button"
                )
                PremiumGlassIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Close preview",
                    onClick = onDismiss,
                    tint = IvoryText,
                    testTag = "profile_preview_close_button"
                )
            }

            val caption = post.resolvedTitle.ifBlank { post.caption }
            if (caption.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.76f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, end = 86.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialUsername: String,
    initialBio: String,
    initialAvatarUrl: String,
    onDismiss: () -> Unit,
    onSave: (name: String, username: String, bio: String, avatarUri: Uri?, onDone: (Result<Unit>) -> Unit) -> Unit
) {
    var fullName by remember { mutableStateOf(initialName) }
    var username by remember { mutableStateOf(initialUsername) }
    var bio by remember { mutableStateOf(initialBio) }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedAvatarUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        title = { Text("Edit Channel", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    VesperAvatar(
                        avatarUrl = pickedAvatarUri?.toString() ?: initialAvatarUrl,
                        fallbackName = fullName.ifBlank { "V" },
                        size = 72.dp,
                        hasActiveStoryRing = true
                    )
                }
                Text(
                    text = "Tap avatar to upload photo",
                    style = MaterialTheme.typography.labelSmall,
                    color = YoutubeRed
                )
                VesperTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        errorText = null
                    },
                    label = "Channel Name",
                    modifier = Modifier.testTag("edit_profile_name_input")
                )
                VesperTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        errorText = null
                    },
                    label = "Username",
                    modifier = Modifier.testTag("edit_profile_username_input")
                )
                VesperTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = "Channel Description",
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.testTag("edit_profile_bio_input")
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
                onClick = {
                    if (fullName.isBlank()) {
                        errorText = "Channel Name cannot be empty."
                        return@Button
                    }
                    onSave(fullName, username, bio, pickedAvatarUri) { _ -> }
                    onDismiss()
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = YoutubeRed, contentColor = Color.White),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("edit_profile_save_button")
            ) {
                Text("Save", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedSilver)
            }
        }
    )
}
