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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.OrderRecord
import com.example.data.PostItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.CloudSettingsDialog
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.LuxuryEmptyStateCard
import com.example.ui.components.PremiumGlassIconButton
import com.example.ui.components.ShimmeringLuxuryButton
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperTextField
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.permissions.evaluateVesperPermissions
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

private enum class ProfileTab {
    VIDEOS,
    ALL_POSTS,
    ORDERS
}

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    userPosts: List<PostItem>,
    ordersState: UiState<List<OrderRecord>>,
    uploadPreset: String,
    cloudinaryApiKey: String,
    cloudinaryApiSecret: String,
    googleWebClientId: String,
    onSaveSettings: (preset: String, apiKey: String, apiSecret: String, webClientId: String) -> Unit,
    onUpdateProfile: (fullName: String, username: String, bio: String, avatarUri: Uri?, onResult: (Result<Unit>) -> Unit) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenUpload: () -> Unit,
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
        ?: "Vesper Member"
    val resolvedUsername = userProfile?.username?.takeIf { it.isNotBlank() }
        ?: authUser?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "member"
    val resolvedAvatar = userProfile?.avatarUrl?.takeIf { it.isNotBlank() }
        ?: authUser?.photoUrl?.toString().orEmpty()

    val videoPosts = remember(userPosts) {
        userPosts.filter { it.mediaType == "video" || it.isReel }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val columnCount = if (maxWidth >= 680.dp) 3 else 2

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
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
                        text = "MEMBER SUITE",
                        style = MaterialTheme.typography.headlineLarge,
                        color = IvoryText
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumGlassIconButton(
                            icon = Icons.Outlined.Security,
                            contentDescription = "App permissions",
                            onClick = onOpenPermissions,
                            tint = if (grantedPermCount == 8) EmeraldSuccess else ChampagneGold,
                            isActive = grantedPermCount < 8,
                            testTag = "profile_permissions_button"
                        )
                        PremiumGlassIconButton(
                            icon = Icons.Outlined.Settings,
                            contentDescription = "Cloud settings",
                            onClick = { showSettingsDialog = true },
                            tint = ChampagneGold,
                            testTag = "profile_settings_button"
                        )
                        PremiumGlassIconButton(
                            icon = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = "Sign out",
                            onClick = onSignOut,
                            tint = RubyError,
                            testTag = "sign_out_button"
                        )
                    }
                }
            }

            item(key = "profile_card") {
                FrostedGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        VesperAvatar(
                            avatarUrl = resolvedAvatar,
                            fallbackName = resolvedName,
                            size = 86.dp,
                            hasActiveStoryRing = true
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = resolvedName,
                            style = MaterialTheme.typography.headlineLarge,
                            color = IvoryText
                        )
                        Text(
                            text = "@$resolvedUsername",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                        if (!userProfile?.bio.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = userProfile!!.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = videoPosts.size.toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ChampagneGold
                                )
                                Text(
                                    text = "Videos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = userPosts.size.toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = IvoryText
                                )
                                Text(
                                    text = "Creations",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver
                                )
                            }
                            val ordersCount = (ordersState as? UiState.Success)?.data?.size ?: 0
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = ordersCount.toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = IvoryText
                                )
                                Text(
                                    text = "Orders",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ObsidianElevated.copy(alpha = 0.7f),
                                    contentColor = ChampagneGold
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Profile", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenUpload,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, RoseSilk.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ObsidianElevated.copy(alpha = 0.7f),
                                    contentColor = RoseSilk
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("profile_upload_video_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Videocam,
                                    contentDescription = null,
                                    tint = RoseSilk,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Upload", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 8-Permission Guard Card
            item(key = "permissions_guard_card") {
                Surface(
                    color = ObsidianElevated.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                if (grantedPermCount == 8) EmeraldSuccess.copy(alpha = 0.55f) else ChampagneGold.copy(alpha = 0.65f),
                                IridescentViolet.copy(alpha = 0.35f)
                            )
                        )
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenPermissions)
                        .testTag("profile_permissions_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (grantedPermCount == 8) EmeraldSuccess.copy(alpha = 0.16f)
                                    else ChampagneGold.copy(alpha = 0.16f)
                                )
                                .border(1.dp, ChampagneGold.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = if (grantedPermCount == 8) EmeraldSuccess else ChampagneGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App Permissions Guard ($grantedPermCount/8)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText
                            )
                            Text(
                                text = if (grantedPermCount == 8) {
                                    "All 8 voice, camera, media & notification permissions active"
                                } else {
                                    "Tap to enable Mic, Camera, Bluetooth, Location & Alerts"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                        Surface(
                            color = ChampagneGold.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "Manage",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ChampagneGold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Segmented Tabs: Videos / All Posts / Orders
            item(key = "profile_tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianElevated.copy(alpha = 0.72f))
                        .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProfileTabPill(
                        label = "Videos (${videoPosts.size})",
                        icon = Icons.Outlined.MovieCreation,
                        selected = selectedTab == ProfileTab.VIDEOS,
                        onClick = { selectedTab = ProfileTab.VIDEOS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_tab_videos")
                    )
                    ProfileTabPill(
                        label = "All (${userPosts.size})",
                        icon = Icons.Outlined.Collections,
                        selected = selectedTab == ProfileTab.ALL_POSTS,
                        onClick = { selectedTab = ProfileTab.ALL_POSTS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_tab_all")
                    )
                    ProfileTabPill(
                        label = "Orders",
                        icon = Icons.Outlined.ReceiptLong,
                        selected = selectedTab == ProfileTab.ORDERS,
                        onClick = { selectedTab = ProfileTab.ORDERS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_tab_orders")
                    )
                }
            }

            when (selectedTab) {
                ProfileTab.VIDEOS, ProfileTab.ALL_POSTS -> {
                    val displayedPosts = if (selectedTab == ProfileTab.VIDEOS) videoPosts else userPosts
                    if (displayedPosts.isEmpty()) {
                        item(key = "empty_account_media") {
                            LuxuryEmptyStateCard(
                                title = if (selectedTab == ProfileTab.VIDEOS) "No Videos Uploaded Yet" else "Your Vault Is Empty",
                                subtitle = "Videos you publish are automatically compressed to 10–15 MB HD and appear right here inside your account.",
                                icon = Icons.Outlined.MovieCreation,
                                ctaText = "Upload Your First Video",
                                onCtaClick = onOpenUpload,
                                testTag = "profile_empty_upload_cta",
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    } else {
                        val rows = displayedPosts.chunked(columnCount)
                        items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { post ->
                                    ProfileMediaGridCard(
                                        post = post,
                                        onClick = { previewPost = post },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columnCount - rowItems.size) {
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
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 680.dp)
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
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 680.dp),
                                        contentPadding = PaddingValues(16.dp)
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
                                                    color = ChampagneGold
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
                                                Text(
                                                    text = line,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = IvoryText
                                                )
                                            }
                                            Text(
                                                text = "Ship to: ${order.shippingAddress}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MutedSilver
                                            )
                                            Text(
                                                text = "Total: $${"%.2f".format(order.totalAmount)}",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    color = ChampagneGold,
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
                                CircularProgressIndicator(color = ChampagneGold)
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
                onDeletePost(activePreview.id)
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
            currentPreset = uploadPreset,
            currentApiKey = cloudinaryApiKey,
            currentApiSecret = cloudinaryApiSecret,
            currentWebClientId = googleWebClientId,
            onDismiss = { showSettingsDialog = false },
            onSave = { preset, apiKey, apiSecret, clientId ->
                onSaveSettings(preset, apiKey, apiSecret, clientId)
                showSettingsDialog = false
            }
        )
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
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) {
                    Brush.linearGradient(
                        listOf(ChampagneGold.copy(alpha = 0.22f), RoseSilk.copy(alpha = 0.16f))
                    )
                } else {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) ChampagneGold.copy(alpha = 0.65f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) ChampagneGold else MutedSilver,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) ChampagneGold else MutedSilver,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileMediaGridCard(
    post: PostItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVideo = post.mediaType == "video" || post.isReel
    val posterUrl = remember(post.mediaUrl, isVideo) {
        if (isVideo && post.mediaUrl.contains("/video/upload/")) {
            val replaced = post.mediaUrl.replace("/video/upload/", "/video/upload/so_0,f_jpg/")
            val lastDot = replaced.lastIndexOf('.')
            if (lastDot > replaced.lastIndexOf('/')) "${replaced.substring(0, lastDot)}.jpg" else "$replaced.jpg"
        } else {
            post.mediaUrl
        }
    }

    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (isVideo) ChampagneGold.copy(alpha = 0.45f) else GlassBorder
        ),
        modifier = modifier
            .aspectRatio(0.75f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("profile_media_card_${post.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1C1826), ObsidianVoid)
                        )
                    )
            )
            AsyncImage(
                model = posterUrl,
                contentDescription = post.caption.ifBlank { "Uploaded creation" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.15f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.82f)
                            )
                        )
                    )
            )

            if (isVideo) {
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.72f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = "Video",
                            tint = ChampagneGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (post.isReel) "REEL" else "VIDEO",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(ObsidianVoid.copy(alpha = 0.7f))
                        .border(1.2.dp, LuxuryGradientBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play video",
                        tint = ChampagneGold,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (post.caption.isNotBlank()) {
                    Text(
                        text = post.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = RoseSilk,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = post.likesCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryText
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = MutedSilver,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = post.commentsCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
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
    val isVideo = post.mediaType == "video" || post.isReel

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
        ) {
            if (isVideo) {
                VesperVideoPlayer(
                    videoUrl = post.mediaUrl,
                    isActive = true,
                    isMuted = isMuted,
                    onToggleMute = { isMuted = !isMuted },
                    showControls = true,
                    cropToFill = false,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = post.mediaUrl,
                    contentDescription = post.caption.ifBlank { "Creation preview" },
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

            if (post.caption.isNotBlank()) {
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, end = 86.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = post.caption,
                        style = MaterialTheme.typography.bodyLarge,
                        color = IvoryText,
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
    var isSaving by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedAvatarUri = uri
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        title = { Text("Edit Profile", style = MaterialTheme.typography.headlineLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clickable(enabled = !isSaving) {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                ) {
                    VesperAvatar(
                        avatarUrl = pickedAvatarUri?.toString() ?: initialAvatarUrl,
                        fallbackName = fullName.ifBlank { "V" },
                        size = 76.dp,
                        hasActiveStoryRing = true
                    )
                }
                Text(
                    text = "Tap avatar to upload photo",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
                VesperTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        errorText = null
                    },
                    label = "Full Name",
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
                    label = "Bio",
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
                enabled = !isSaving,
                onClick = {
                    if (fullName.isBlank()) {
                        errorText = "Full Name cannot be empty."
                        return@Button
                    }
                    errorText = null
                    isSaving = true
                    onSave(fullName, username, bio, pickedAvatarUri) { res ->
                        isSaving = false
                        res.onFailure { err ->
                            errorText = err.localizedMessage ?: "Unable to save profile."
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianVoid),
                modifier = Modifier.testTag("edit_profile_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = ObsidianVoid
                    )
                } else {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Cancel", color = MutedSilver)
            }
        }
    )
}
