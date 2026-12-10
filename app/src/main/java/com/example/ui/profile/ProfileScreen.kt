package com.example.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import com.example.data.PostItem
import com.example.data.UserProfile
import com.example.data.formatYouTubeCount
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.LuxuryEmptyStateCard
import com.example.ui.components.PremiumGlassIconButton
import com.example.ui.components.ShortsSortOrder
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperTextField
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.components.YouTubeCommunityPostCard
import com.example.ui.components.YouTubeEmptyChannelState
import com.example.ui.components.YouTubeShortGridTile
import com.example.ui.components.YouTubeSubChipsRow
import com.example.ui.components.YouTubeVideoRow
import com.example.ui.permissions.evaluateVesperPermissions
import com.example.ui.search.FollowUsersSheetDialog
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed

private enum class ProfileTab(val label: String) {
    HOME("Home"),
    SHORTS("Shorts"),
    VIDEOS("Videos"),
    POSTS("Posts")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    userPosts: List<PostItem>,
    currentUserId: String = "",
    followingUserIds: Set<String> = emptySet(),
    isDarkMode: Boolean = false,
    isRefreshing: Boolean = false,
    googleWebClientId: String = "",
    onToggleDarkMode: (Boolean) -> Unit = {},
    onSaveGoogleWebClientId: (String) -> Unit = {},
    onUpdateProfile: (
        fullName: String,
        username: String,
        bio: String,
        avatarUri: Uri?,
        bannerUri: Uri?,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit,
    onToggleFollow: (String) -> Unit = {},
    onFetchUsers: suspend (List<String>) -> List<UserProfile> = { emptyList() },
    onOpenCreator: (UserProfile) -> Unit = {},
    onRefreshProfile: () -> Unit = {},
    onOpenPermissions: () -> Unit,
    onOpenUpload: () -> Unit,
    onOpenWatchPost: (PostItem) -> Unit,
    onOpenShort: (PostItem) -> Unit = onOpenWatchPost,
    onLikePost: (PostItem) -> Unit = {},
    onDislikePost: (PostItem) -> Unit = {},
    onOpenComments: (PostItem) -> Unit = {},
    onDeletePost: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showGoogleClientDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(ProfileTab.HOME) }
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
    val resolvedBanner = userProfile?.resolvedBannerRef.orEmpty()

    val followersTotal = userProfile?.resolvedFollowersCount ?: 0L
    val followingTotal = userProfile?.resolvedFollowingCount ?: 0L

    var shortsSortOrder by remember { mutableStateOf(ShortsSortOrder.LATEST) }
    val shortsPosts = remember(userPosts) { userPosts.filter { it.isShortVideo } }
    val sortedShorts = remember(shortsPosts, shortsSortOrder) {
        when (shortsSortOrder) {
            ShortsSortOrder.LATEST -> shortsPosts.sortedByDescending { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
            ShortsSortOrder.POPULAR -> shortsPosts.sortedByDescending { it.viewsCount }
            ShortsSortOrder.OLDEST -> shortsPosts.sortedBy { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
        }
    }
    val longVideoPosts = remember(userPosts) { userPosts.filter { it.isLongVideo } }
    val photoPosts = remember(userPosts) { userPosts.filter { it.isPhotoPost } }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefreshProfile,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Channel Toolbar (Overflow menu only; pull down to refresh)
                item(key = "profile_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Channel",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = IvoryText
                        )
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("profile_overflow_menu_button")
                            ) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Channel menu", tint = IvoryText)
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                                containerColor = ObsidianSurface
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode",
                                            color = IvoryText
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                            contentDescription = null,
                                            tint = IvoryText
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onToggleDarkMode(!isDarkMode)
                                    },
                                    modifier = Modifier.testTag("profile_menu_theme_toggle")
                                )
                                DropdownMenuItem(
                                    text = { Text("Permissions ($grantedPermCount/${permSpecs.size})", color = IvoryText) },
                                    leadingIcon = { Icon(Icons.Outlined.Security, contentDescription = null, tint = IvoryText) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenPermissions()
                                    },
                                    modifier = Modifier.testTag("profile_permissions_button")
                                )
                                DropdownMenuItem(
                                    text = { Text("Google Sign-In ID", color = IvoryText) },
                                    leadingIcon = { Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = IvoryText) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showGoogleClientDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Sign Out", color = RubyError) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = RubyError) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onSignOut()
                                    },
                                    modifier = Modifier.testTag("sign_out_button")
                                )
                            }
                        }
                    }
                }

                // YouTube Channel Banner + Avatar + Bio + Action Pills + Theme Switch
                item(key = "profile_card") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        val bannerModel = rememberResolvedMediaModel(resolvedBanner, defaultExt = "jpg")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 4.6f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF1D1D22), Color(0xFF3A0E16), Color(0xFF141418))
                                    )
                                )
                                .clickable { showEditDialog = true }
                                .testTag("profile_channel_banner"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (bannerModel != null) {
                                AsyncImage(
                                    model = bannerModel,
                                    contentDescription = "Channel banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Add channel banner",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VesperAvatar(
                                avatarUrl = resolvedAvatar,
                                fallbackName = resolvedName,
                                size = 64.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = resolvedName,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "@$resolvedUsername  •  ${userPosts.size} uploads",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "${formatYouTubeCount(followersTotal)} followers",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = IvoryText,
                                        modifier = Modifier
                                            .clickable {
                                                followModalTitle = "Followers"
                                                followModalIds = userProfile?.followers.orEmpty()
                                            }
                                            .testTag("profile_followers_stat")
                                    )
                                    Text(
                                        text = "${formatYouTubeCount(followingTotal)} following",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MutedSilver,
                                        modifier = Modifier
                                            .clickable {
                                                followModalTitle = "Following"
                                                followModalIds = userProfile?.following.orEmpty()
                                            }
                                            .testTag("profile_following_stat")
                                    )
                                }
                            }
                        }

                        val bioText = userProfile?.bio.orEmpty()
                        if (bioText.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = bioText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSilver,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Compact 34dp Side-by-Side Pills ("Upload" & "Edit channel")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(onClick = onOpenUpload)
                                    .testTag("profile_upload_video_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Outlined.Videocam, contentDescription = null, tint = IvoryText, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Upload", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = IvoryText)
                                }
                            }
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { showEditDialog = true }
                                    .testTag("edit_profile_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = IvoryText, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Edit channel", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = IvoryText)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }

                // Clean YouTube Underline Tabs: Home | Shorts | Videos | Posts
                item(key = "profile_tabs") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedTab = tab }
                                        .padding(top = 10.dp)
                                        .testTag("profile_tab_${tab.name.lowercase()}")
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) IvoryText else MutedSilver,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.7f)
                                            .height(2.5.dp)
                                            .background(if (selected) IvoryText else Color.Transparent)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = GlassBorder, thickness = 0.8.dp)
                    }
                }

                when (selectedTab) {
                    ProfileTab.HOME -> {
                        if (userPosts.isEmpty()) {
                            item(key = "empty_channel_home") {
                                YouTubeEmptyChannelState(
                                    message = "Upload a video or photo to get started",
                                    onUploadClick = onOpenUpload,
                                    modifier = Modifier.widthIn(max = 680.dp)
                                )
                            }
                        } else {
                            if (shortsPosts.isNotEmpty()) {
                                item(key = "profile_home_shorts_header") {
                                    Text(
                                        text = "Shorts",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryText,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 680.dp)
                                            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)
                                    )
                                }
                                item(key = "profile_home_shorts_shelf") {
                                    LazyRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 680.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(shortsPosts, key = { "home_short_${it.resolvedPostId}" }) { post ->
                                            YouTubeShortGridTile(
                                                post = post,
                                                onClick = { onOpenShort(post) },
                                                onDelete = { onDeletePost(post.resolvedPostId) },
                                                modifier = Modifier.width(122.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (longVideoPosts.isNotEmpty()) {
                                item(key = "profile_home_videos_header") {
                                    Text(
                                        text = "Videos",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryText,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 680.dp)
                                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
                                    )
                                }
                                items(longVideoPosts, key = { "home_vid_${it.resolvedPostId}" }) { post ->
                                    YouTubeVideoRow(
                                        post = post,
                                        onClick = { onOpenWatchPost(post) },
                                        onDelete = { onDeletePost(post.resolvedPostId) },
                                        modifier = Modifier.widthIn(max = 680.dp)
                                    )
                                }
                            }

                            if (photoPosts.isNotEmpty()) {
                                item(key = "profile_home_posts_header") {
                                    Text(
                                        text = "Posts",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryText,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 680.dp)
                                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
                                    )
                                }
                                items(photoPosts, key = { "home_photo_${it.resolvedPostId}" }) { post ->
                                    YouTubeCommunityPostCard(
                                        post = post,
                                        currentUserId = currentUserId,
                                        onLikePost = { onLikePost(post) },
                                        onDislikePost = { onDislikePost(post) },
                                        onOpenComments = { onOpenComments(post) },
                                        onOpenChannel = {},
                                        onDeletePost = { onDeletePost(post.resolvedPostId) },
                                        modifier = Modifier.widthIn(max = 680.dp)
                                    )
                                }
                            }
                        }
                    }

                    ProfileTab.SHORTS -> {
                        if (shortsPosts.isEmpty()) {
                            item(key = "empty_shorts_tab") {
                                YouTubeEmptyChannelState(
                                    message = "No Shorts yet. Create vertical 9:16 videos.",
                                    onUploadClick = onOpenUpload,
                                    modifier = Modifier.widthIn(max = 680.dp)
                                )
                            }
                        } else {
                            item(key = "shorts_sort_subchips") {
                                YouTubeSubChipsRow(
                                    selectedSort = shortsSortOrder,
                                    onSelectSort = { shortsSortOrder = it },
                                    modifier = Modifier.widthIn(max = 680.dp)
                                )
                            }
                            val rows = sortedShorts.chunked(3)
                            items(rows, key = { row -> "shorts_grid_" + row.joinToString("_") { it.resolvedPostId } }) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 680.dp)
                                        .padding(horizontal = 14.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowItems.forEach { post ->
                                        YouTubeShortGridTile(
                                            post = post,
                                            onClick = { onOpenShort(post) },
                                            onDelete = { onDeletePost(post.resolvedPostId) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    ProfileTab.VIDEOS -> {
                        if (longVideoPosts.isEmpty()) {
                            item(key = "empty_videos_tab") {
                                YouTubeEmptyChannelState(
                                    message = "No videos yet. Upload 16:9 widescreen videos.",
                                    onUploadClick = onOpenUpload,
                                    modifier = Modifier.widthIn(max = 680.dp)
                                )
                            }
                        } else {
                            items(longVideoPosts, key = { "vid_tab_${it.resolvedPostId}" }) { post ->
                                YouTubeVideoRow(
                                    post = post,
                                    onClick = { onOpenWatchPost(post) },
                                    onDelete = { onDeletePost(post.resolvedPostId) },
                                    modifier = Modifier.widthIn(max = 680.dp)
                                )
                            }
                        }
                    }

                    ProfileTab.POSTS -> {
                        if (photoPosts.isEmpty()) {
                            item(key = "empty_posts_tab") {
                                YouTubeEmptyChannelState(
                                    message = "No photo posts yet. Share photos and updates with subscribers.",
                                    onUploadClick = onOpenUpload,
                                    modifier = Modifier.widthIn(max = 680.dp)
                                )
                            }
                        } else {
                            items(photoPosts, key = { "post_tab_${it.resolvedPostId}" }) { post ->
                                YouTubeCommunityPostCard(
                                    post = post,
                                    currentUserId = currentUserId,
                                    onLikePost = { onLikePost(post) },
                                    onDislikePost = { onDislikePost(post) },
                                    onOpenComments = { onOpenComments(post) },
                                    onOpenChannel = {},
                                    onDeletePost = { onDeletePost(post.resolvedPostId) },
                                    modifier = Modifier.widthIn(max = 680.dp)
                                )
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
            initialBannerUrl = resolvedBanner,
            onDismiss = { showEditDialog = false },
            onSave = { name, username, bio, avatarUri, bannerUri, onDone ->
                onUpdateProfile(name, username, bio, avatarUri, bannerUri) { result ->
                    onDone(result)
                    if (result.isSuccess) showEditDialog = false
                }
            }
        )
    }

    if (showGoogleClientDialog) {
        GoogleClientIdSetupDialog(
            initialValue = googleWebClientId,
            onDismiss = { showGoogleClientDialog = false },
            onSave = { clientId ->
                onSaveGoogleWebClientId(clientId)
                showGoogleClientDialog = false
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
private fun GoogleClientIdSetupDialog(
    initialValue: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        title = {
            Text(
                text = "Google Sign-In",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Optional Firebase Web Client ID used for Google Sign-In.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSilver
                )
                VesperTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = "Web Client ID",
                    placeholder = "xxxx.apps.googleusercontent.com"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = IvoryText, contentColor = ObsidianVoid),
                modifier = Modifier.height(34.dp)
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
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
private fun ChannelShortTileCard(
    post: PostItem,
    onWatch: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val posterUrl = post.resolvedThumbRef.ifBlank {
        if (post.resolvedMediaType != "video") post.resolvedMediaRef else ""
    }
    val posterModel = rememberResolvedMediaModel(posterUrl, defaultExt = "jpg")
    var menuOpen by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF16161A))
            .clickable(onClick = onWatch)
            .testTag("profile_media_card_${post.resolvedPostId}")
    ) {
        if (posterModel != null) {
            AsyncImage(
                model = posterModel,
                contentDescription = post.resolvedTitle.ifBlank { "Short" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
        ) {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Short options", tint = Color.White, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = ObsidianSurface
            ) {
                DropdownMenuItem(
                    text = { Text("Watch Short", color = IvoryText) },
                    leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = IvoryText) },
                    onClick = {
                        menuOpen = false
                        onWatch()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = RubyError) },
                    leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                    modifier = Modifier.testTag("profile_card_delete_${post.resolvedPostId}")
                )
            }
        }
        Text(
            text = "${formatYouTubeCount(post.viewsCount)} views",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = Color.White,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        )
    }
}

@Composable
private fun ChannelVideoListRow(
    post: PostItem,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val posterUrl = post.resolvedThumbRef.ifBlank {
        if (post.resolvedMediaType != "video") post.resolvedMediaRef else ""
    }
    val thumbModel = rememberResolvedMediaModel(posterUrl, defaultExt = "jpg")
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("profile_media_card_${post.resolvedPostId}"),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(148.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF16161A)),
            contentAlignment = Alignment.Center
        ) {
            if (thumbModel != null) {
                AsyncImage(
                    model = thumbModel,
                    contentDescription = post.resolvedTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
            }
            if (post.durationSec > 0) {
                Surface(
                    color = Color.Black.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                ) {
                    Text(
                        text = "%d:%02d".format(post.durationSec / 60, post.durationSec % 60),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = post.resolvedTitle.ifBlank { post.caption.ifBlank { "Untitled" } },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = IvoryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            val metricText = if (post.isPhotoPost) {
                "${formatYouTubeCount(post.likesCount)} likes  •  ${post.category}"
            } else {
                "${formatYouTubeCount(post.viewsCount)} views  •  ${post.category}"
            }
            Text(
                text = metricText,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSilver,
                maxLines = 1
            )
        }
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Video options", tint = IvoryText, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = ObsidianSurface
            ) {
                DropdownMenuItem(
                    text = { Text(if (post.isPhotoPost) "View" else "Watch", color = IvoryText) },
                    onClick = {
                        menuOpen = false
                        onClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete", color = RubyError) },
                    leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                    modifier = Modifier.testTag("profile_card_delete_${post.resolvedPostId}")
                )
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
                    contentDescription = "Delete",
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
    initialBannerUrl: String,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        username: String,
        bio: String,
        avatarUri: Uri?,
        bannerUri: Uri?,
        onDone: (Result<Unit>) -> Unit
    ) -> Unit
) {
    var fullName by remember { mutableStateOf(initialName) }
    var username by remember { mutableStateOf(initialUsername) }
    var bio by remember { mutableStateOf(initialBio) }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var pickedBannerUri by remember { mutableStateOf<Uri?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedAvatarUri = uri
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedBannerUri = uri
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
                val bannerPreviewModel: Any? = pickedBannerUri ?: rememberResolvedMediaModel(initialBannerUrl, defaultExt = "jpg")
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 5f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("edit_profile_banner_picker")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bannerPreviewModel != null) {
                            AsyncImage(
                                model = bannerPreviewModel,
                                contentDescription = "Channel banner preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Change banner",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .clickable {
                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("edit_profile_avatar_picker")
                ) {
                    VesperAvatar(
                        avatarUrl = pickedAvatarUri?.toString() ?: initialAvatarUrl,
                        fallbackName = fullName.ifBlank { "V" },
                        size = 66.dp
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
                    onSave(fullName, username, bio, pickedAvatarUri, pickedBannerUri) { _ -> }
                    onDismiss()
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IvoryText, contentColor = ObsidianVoid),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("edit_profile_save_button")
            ) {
                Text("Save", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedSilver)
            }
        }
    )
}
