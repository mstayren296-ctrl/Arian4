package com.example.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.data.FirebaseBootstrap
import com.example.data.OFFICIAL_ACCOUNT_EMAIL
import com.example.data.OFFICIAL_MINIMUM_FOLLOWERS
import com.example.data.PostItem
import com.example.data.UserProfile
import com.example.data.formatYouTubeCount
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.BlockedUsersDialog
import com.example.ui.components.OfficialVerifiedBadge
import com.example.ui.components.PremiumGlassIconButton
import com.example.ui.components.ShortsSortOrder
import com.example.ui.components.TermsAndGuidelinesDialog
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
import com.example.ui.theme.GlassBorderSubtle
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
    watchHistoryPosts: List<PostItem> = emptyList(),
    currentUserId: String = "",
    followingUserIds: Set<String> = emptySet(),
    isDarkMode: Boolean = false,
    isRefreshing: Boolean = false,
    isWipingData: Boolean = false,
    onToggleDarkMode: (Boolean) -> Unit = {},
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
    onOpenCreatePost: () -> Unit = onOpenUpload,
    onOpenWatchPost: (PostItem) -> Unit,
    onOpenShort: (PostItem) -> Unit = onOpenWatchPost,
    onLikePost: (PostItem) -> Unit = {},
    onDislikePost: (PostItem) -> Unit = {},
    onOpenComments: (PostItem) -> Unit = {},
    onDeletePost: (String) -> Unit,
    onDeleteAllMyPosts: () -> Unit = {},
    onToggleVisibility: (PostItem) -> Unit = {},
    blockedUserIds: Set<String> = emptySet(),
    onUnblockUser: (String) -> Unit = {},
    onWipeAllUsersVideos: () -> Unit = {},
    isAdmin: Boolean = false,
    onOpenAdminPanel: () -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showChannelOverflowMenu by remember { mutableStateOf(false) }
    var showAnalyticsDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showWipeConfirmDialog by remember { mutableStateOf(false) }
    var showBlockedUsersDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var detailsExpanded by remember { mutableStateOf(false) }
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
    val isOfficialVerified = userProfile?.isOfficialAccount == true ||
        authUser?.email.orEmpty().trim().equals(OFFICIAL_ACCOUNT_EMAIL, ignoreCase = true) ||
        authUser?.email.orEmpty().trim().startsWith("mstayren", ignoreCase = true) ||
        userProfile?.username.orEmpty().trim().equals("hkrflix1", ignoreCase = true) ||
        userProfile?.username.orEmpty().trim().equals("hkrflix", ignoreCase = true) ||
        userProfile?.username.orEmpty().trim().startsWith("mstayren", ignoreCase = true)

    val followersTotal = if (isOfficialVerified && userProfile?.followersOverride != true) {
        maxOf(userProfile?.resolvedFollowersCount ?: 0L, OFFICIAL_MINIMUM_FOLLOWERS)
    } else {
        userProfile?.resolvedFollowersCount ?: 0L
    }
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
    val bannerPosts = remember(userPosts) { userPosts.filter { it.isBannerPost } }
    val totalVideoUploads = longVideoPosts.size + shortsPosts.size
    val totalViewsAgg = remember(userPosts, userProfile) {
        maxOf(userProfile?.totalViews ?: 0L, userPosts.sumOf { it.viewsCount })
    }
    val totalWatchMinutesAgg = remember(userPosts, userProfile) {
        maxOf(userProfile?.watchTimeMinutes ?: 0L, userPosts.sumOf { it.watchTimeMinutes })
    }
    val totalLikesAgg = remember(userPosts, userProfile) {
        maxOf(userProfile?.totalLikesReceived ?: 0L, userPosts.sumOf { it.likesCount })
    }
    val totalCommentsAgg = remember(userPosts) {
        userPosts.sumOf { it.commentsCount }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing && userPosts.isNotEmpty(),
            onRefresh = onRefreshProfile,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // YouTube Rounded Channel Banner + spacious profile header
                item(key = "profile_card") {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val bannerModel = rememberResolvedMediaModel(resolvedBanner, defaultExt = "jpg")
                        val bannerFallbackBrush = remember {
                            Brush.linearGradient(
                                listOf(Color(0xFF1F232A), Color(0xFF32161E), Color(0xFF16181E))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                                .height(118.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bannerFallbackBrush)
                                .clickable { showEditDialog = true }
                                .testTag("profile_channel_banner")
                        ) {
                            if (bannerModel != null) {
                                AsyncImage(
                                    model = bannerModel,
                                    contentDescription = "Channel banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 20.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = resolvedName.uppercase(),
                                        color = Color.White,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.6.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "@$resolvedUsername",
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                color = Color.Black.copy(alpha = 0.62f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = "Edit banner",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (bannerModel != null) "Edit banner" else "Add banner",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VesperAvatar(
                                    avatarUrl = resolvedAvatar,
                                    fallbackName = resolvedName,
                                    size = 80.dp
                                )
                                Spacer(Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Text(
                                            text = resolvedName,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontSize = 24.sp,
                                                lineHeight = 28.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = IvoryText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isOfficialVerified) {
                                            Spacer(Modifier.width(6.dp))
                                            OfficialVerifiedBadge(size = 30.dp)
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "@$resolvedUsername",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                                color = MutedSilver,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isOfficialVerified) {
                                                OfficialVerifiedBadge(size = 17.dp)
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .clickable {
                                                    followModalTitle = "Followers"
                                                    followModalIds = userProfile?.followers.orEmpty()
                                                }
                                                .testTag("profile_followers_stat")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Group,
                                                contentDescription = "Followers",
                                                tint = MutedSilver,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = formatYouTubeCount(followersTotal),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                                color = MutedSilver
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.SmartDisplay,
                                                contentDescription = "Videos",
                                                tint = MutedSilver,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "$totalVideoUploads",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                                color = MutedSilver
                                            )
                                        }
                                    }
                                }
                            }

                            // Clean Inline Expandable Bio ('...more')
                            val bioText = userProfile?.bio.orEmpty().trim()
                            val displayBio = bioText.ifBlank {
                                "Welcome to @$resolvedUsername's official channel."
                            }
                            Spacer(Modifier.height(14.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { detailsExpanded = !detailsExpanded }
                                    .animateContentSize()
                                    .padding(vertical = 2.dp)
                                    .testTag("profile_channel_details_card")
                            ) {
                                if (!detailsExpanded) {
                                    val shortBio = if (displayBio.length > 52) {
                                        displayBio.take(52).trimEnd()
                                    } else {
                                        displayBio
                                    }
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(SpanStyle(color = MutedSilver)) {
                                                append(shortBio)
                                                append("  ")
                                            }
                                            withStyle(SpanStyle(color = IvoryText, fontWeight = FontWeight.SemiBold)) {
                                                append("...more")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = displayBio,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                        color = IvoryText.copy(alpha = 0.9f)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${formatYouTubeCount(followingTotal)} following",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MutedSilver,
                                            modifier = Modifier
                                                .clickable {
                                                    followModalTitle = "Following"
                                                    followModalIds = userProfile?.following.orEmpty()
                                                }
                                                .testTag("profile_following_stat")
                                        )
                                        Text(
                                            text = "${formatYouTubeCount(totalViewsAgg)} views",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MutedSilver
                                        )
                                        Text(
                                            text = "Show less",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = IvoryText
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            // Spacious 44dp Pill Buttons: Edit channel + Black Create + Channel Overflow
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = ObsidianElevated,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { showEditDialog = true }
                                        .testTag("edit_profile_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = null, tint = IvoryText, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = "Edit channel",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                                            color = IvoryText
                                        )
                                    }
                                }
                                Surface(
                                    color = Color(0xFF0F0F12),
                                    shape = RoundedCornerShape(22.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable(onClick = onOpenUpload)
                                        .testTag("profile_upload_video_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Create",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                                Box {
                                    Surface(
                                        color = ObsidianElevated,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .clickable { showChannelOverflowMenu = true }
                                            .testTag("profile_overflow_menu_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.MoreVert,
                                                contentDescription = "Channel options",
                                                tint = IvoryText,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showChannelOverflowMenu,
                                        onDismissRequest = { showChannelOverflowMenu = false },
                                        containerColor = ObsidianSurface
                                    ) {
                                        if (isAdmin) {
                                            DropdownMenuItem(
                                                text = { Text("Super Admin Panel", color = YoutubeRed, fontWeight = FontWeight.Bold) },
                                                leadingIcon = { Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = YoutubeRed) },
                                                onClick = {
                                                    showChannelOverflowMenu = false
                                                    onOpenAdminPanel()
                                                },
                                                modifier = Modifier.testTag("profile_menu_admin_panel")
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Creator Analytics", color = IvoryText) },
                                            leadingIcon = { Icon(Icons.Outlined.Analytics, contentDescription = null, tint = YoutubeRed) },
                                            onClick = {
                                                showChannelOverflowMenu = false
                                                showAnalyticsDialog = true
                                            },
                                            modifier = Modifier.testTag("profile_menu_analytics")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Channel Settings", color = IvoryText) },
                                            leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null, tint = IvoryText) },
                                            onClick = {
                                                showChannelOverflowMenu = false
                                                showSettingsDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Blocked Users (${blockedUserIds.size})", color = IvoryText) },
                                            leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = IvoryText) },
                                            onClick = {
                                                showChannelOverflowMenu = false
                                                showBlockedUsersDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Terms & Community Guidelines", color = IvoryText) },
                                            leadingIcon = { Icon(Icons.Outlined.Gavel, contentDescription = null, tint = IvoryText) },
                                            onClick = {
                                                showChannelOverflowMenu = false
                                                showTermsDialog = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete all my videos & photos", color = RubyError) },
                                            leadingIcon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null, tint = RubyError) },
                                            onClick = {
                                                showChannelOverflowMenu = false
                                                onDeleteAllMyPosts()
                                            },
                                            modifier = Modifier.testTag("profile_menu_delete_all_posts")
                                        )
                                    }
                                }
                            }
                            if (isAdmin) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    color = YoutubeRed.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, YoutubeRed.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenAdminPanel)
                                        .testTag("profile_admin_panel_button")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = YoutubeRed,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Super Admin Panel (92 Controls)",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = IvoryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Full-width YouTube Underline Tabs: Home | Shorts | Videos | Posts
                item(key = "profile_tabs") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedTab = tab }
                                        .padding(top = 12.dp)
                                        .testTag("profile_tab_${tab.name.lowercase()}")
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) IvoryText else MutedSilver,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.72f)
                                            .height(2.5.dp)
                                            .background(if (selected) IvoryText else Color.Transparent)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = GlassBorderSubtle, thickness = 0.7.dp)
                    }
                }

                when (selectedTab) {
                    ProfileTab.HOME -> {
                        if (watchHistoryPosts.isNotEmpty()) {
                            item(key = "profile_watch_history_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.History, contentDescription = null, tint = IvoryText, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "History",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryText
                                    )
                                }
                            }
                            item(key = "profile_watch_history_carousel") {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(watchHistoryPosts, key = { "hist_${it.resolvedPostId}" }) { post ->
                                        WatchHistoryThumbCard(
                                            post = post,
                                            onClick = { onOpenWatchPost(post) }
                                        )
                                    }
                                }
                            }
                        }

                        if (userPosts.isEmpty() && watchHistoryPosts.isEmpty()) {
                            item(key = "empty_channel_home") {
                                YouTubeEmptyChannelState(
                                    message = "Upload a video, Short, or post to get started",
                                    onUploadClick = onOpenUpload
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
                                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                                    )
                                }
                                item(key = "profile_home_shorts_shelf") {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(shortsPosts, key = { "home_short_${it.resolvedPostId}" }) { post ->
                                            YouTubeShortGridTile(
                                                post = post,
                                                onClick = { onOpenShort(post) },
                                                onDelete = { onDeletePost(post.resolvedPostId) },
                                                onDeleteAllMyPosts = onDeleteAllMyPosts,
                                                onToggleVisibility = { onToggleVisibility(post) },
                                                modifier = Modifier.width(126.dp)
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
                                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
                                    )
                                }
                                items(longVideoPosts, key = { "home_vid_${it.resolvedPostId}" }) { post ->
                                    YouTubeVideoRow(
                                        post = post,
                                        onClick = { onOpenWatchPost(post) },
                                        onDelete = { onDeletePost(post.resolvedPostId) },
                                        onDeleteAllMyPosts = onDeleteAllMyPosts,
                                        onToggleVisibility = { onToggleVisibility(post) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (bannerPosts.isNotEmpty()) {
                                item(key = "profile_home_banners_header") {
                                    Text(
                                        text = "Posts",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryText,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
                                    )
                                }
                                items(bannerPosts, key = { "home_banner_${it.resolvedPostId}" }) { post ->
                                    ChannelBannerItemCard(
                                        post = post,
                                        onPreview = { previewPost = post },
                                        onDelete = { onDeletePost(post.resolvedPostId) },
                                        onDeleteAllMyPosts = onDeleteAllMyPosts,
                                        onToggleVisibility = { onToggleVisibility(post) },
                                        modifier = Modifier.fillMaxWidth()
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
                                    onUploadClick = onOpenUpload
                                )
                            }
                        } else {
                            item(key = "shorts_sort_subchips") {
                                YouTubeSubChipsRow(
                                    selectedSort = shortsSortOrder,
                                    onSelectSort = { shortsSortOrder = it }
                                )
                            }
                            val rows = sortedShorts.chunked(3)
                            items(rows, key = { row -> "shorts_grid_" + row.joinToString("_") { it.resolvedPostId } }) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    rowItems.forEach { post ->
                                        YouTubeShortGridTile(
                                            post = post,
                                            onClick = { onOpenShort(post) },
                                            onDelete = { onDeletePost(post.resolvedPostId) },
                                            onDeleteAllMyPosts = onDeleteAllMyPosts,
                                            onToggleVisibility = { onToggleVisibility(post) },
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
                                    onUploadClick = onOpenUpload
                                )
                            }
                        } else {
                            items(longVideoPosts, key = { "vid_tab_${it.resolvedPostId}" }) { post ->
                                YouTubeVideoRow(
                                    post = post,
                                    onClick = { onOpenWatchPost(post) },
                                    onDelete = { onDeletePost(post.resolvedPostId) },
                                    onDeleteAllMyPosts = onDeleteAllMyPosts,
                                    onToggleVisibility = { onToggleVisibility(post) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    ProfileTab.POSTS -> {
                        item(key = "create_post_quick_bar") {
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, GlassBorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onOpenCreatePost)
                                    .testTag("profile_create_post_quick_bar")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    VesperAvatar(
                                        avatarUrl = userProfile?.resolvedAvatarRef.orEmpty(),
                                        fallbackName = resolvedName,
                                        size = 34.dp
                                    )
                                    Text(
                                        text = "Share a post, photo, or GIF...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSilver,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = YoutubeRed,
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Text(
                                            text = "Post / GIF",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (bannerPosts.isEmpty()) {
                            item(key = "empty_posts_tab") {
                                YouTubeEmptyChannelState(
                                    message = "No community posts yet. Share text, photos, or GIFs.",
                                    onUploadClick = onOpenCreatePost
                                )
                            }
                        } else {
                            items(bannerPosts, key = { "post_tab_${it.resolvedPostId}" }) { post ->
                                YouTubeCommunityPostCard(
                                    post = post,
                                    currentUserId = currentUserId,
                                    isAuthorVerified = isOfficialVerified,
                                    onLikePost = { onLikePost(post) },
                                    onDislikePost = { onDislikePost(post) },
                                    onOpenComments = { onOpenComments(post) },
                                    onOpenChannel = {},
                                    onDeletePost = { onDeletePost(post.resolvedPostId) },
                                    onDeleteAllMyPosts = onDeleteAllMyPosts,
                                    onToggleVisibility = { onToggleVisibility(post) }
                                )
                                HorizontalDivider(color = GlassBorderSubtle, thickness = 0.6.dp)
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

    if (showSettingsDialog) {
        ChannelSettingsDialog(
            isDarkMode = isDarkMode,
            isAdmin = isAdmin,
            grantedPermCount = grantedPermCount,
            totalPermCount = permSpecs.size,
            blockedUsersCount = blockedUserIds.size,
            isWipingData = isWipingData,
            onToggleDarkMode = onToggleDarkMode,
            onOpenAdminPanel = {
                showSettingsDialog = false
                onOpenAdminPanel()
            },
            onOpenPermissions = {
                showSettingsDialog = false
                onOpenPermissions()
            },
            onOpenBlockedUsers = {
                showSettingsDialog = false
                showBlockedUsersDialog = true
            },
            onOpenTerms = {
                showSettingsDialog = false
                showTermsDialog = true
            },
            onRequestWipeAllUsersVideos = {
                showSettingsDialog = false
                showWipeConfirmDialog = true
            },
            onSignOut = {
                showSettingsDialog = false
                onSignOut()
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showBlockedUsersDialog) {
        BlockedUsersDialog(
            blockedUserIds = blockedUserIds,
            onFetchUsers = onFetchUsers,
            onUnblock = onUnblockUser,
            onDismiss = { showBlockedUsersDialog = false }
        )
    }

    if (showTermsDialog) {
        TermsAndGuidelinesDialog(onDismiss = { showTermsDialog = false })
    }

    if (showWipeConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showWipeConfirmDialog = false },
            containerColor = ObsidianSurface,
            titleContentColor = IvoryText,
            title = {
                Text(
                    text = "Reset & Wipe All Users' Videos?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "This permanently deletes all videos, Shorts, banners, watch history, likes, comments, and local media caches across the entire app so every account starts 100% fresh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSilver
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirmDialog = false
                        onWipeAllUsersVideos()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RubyError, contentColor = Color.White),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("confirm_wipe_all_videos_button")
                ) {
                    Text("Wipe Everything", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirmDialog = false }) {
                    Text("Cancel", color = MutedSilver)
                }
            }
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

    if (showAnalyticsDialog) {
        CreatorAnalyticsDialog(
            channelName = resolvedName,
            totalViews = totalViewsAgg,
            totalWatchMinutes = totalWatchMinutesAgg,
            totalLikes = totalLikesAgg,
            totalComments = totalCommentsAgg,
            followersCount = followersTotal,
            videosCount = longVideoPosts.size,
            shortsCount = shortsPosts.size,
            postsCount = bannerPosts.size,
            onDismiss = { showAnalyticsDialog = false }
        )
    }
}

@Composable
private fun CreatorAnalyticsDialog(
    channelName: String,
    totalViews: Long,
    totalWatchMinutes: Long,
    totalLikes: Long,
    totalComments: Long,
    followersCount: Long,
    videosCount: Int,
    shortsCount: Int,
    postsCount: Int,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Analytics,
                    contentDescription = null,
                    tint = YoutubeRed,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Creator Analytics",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = channelName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.testTag("creator_analytics_dialog")
            ) {
                Surface(
                    color = ObsidianElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AnalyticsStatColumn("Views", formatYouTubeCount(totalViews))
                            AnalyticsStatColumn("Watch time", "${formatYouTubeCount(totalWatchMinutes)}m")
                            AnalyticsStatColumn("Followers", formatYouTubeCount(followersCount))
                        }
                        HorizontalDivider(color = GlassBorderSubtle, thickness = 0.6.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            AnalyticsStatColumn("Likes", formatYouTubeCount(totalLikes))
                            AnalyticsStatColumn("Comments", formatYouTubeCount(totalComments))
                        }
                    }
                }
                Surface(
                    color = ObsidianElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AnalyticsStatColumn("Videos", videosCount.toString())
                        AnalyticsStatColumn("Shorts", shortsCount.toString())
                        AnalyticsStatColumn("Posts", postsCount.toString())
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
private fun AnalyticsStatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = IvoryText
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSilver
        )
    }
}

@Composable
private fun WatchHistoryThumbCard(
    post: PostItem,
    onClick: () -> Unit
) {
    val thumbModel = rememberResolvedMediaModel(
        post.resolvedThumbRef.ifBlank { if (post.resolvedMediaType != "video") post.resolvedMediaRef else "" },
        defaultExt = "jpg"
    )
    Column(
        modifier = Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("history_card_${post.resolvedPostId}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF141418)),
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
        Spacer(Modifier.height(6.dp))
        Text(
            text = post.resolvedTitle.ifBlank { "Untitled" },
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = IvoryText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "@${post.username}",
            style = MaterialTheme.typography.labelSmall,
            color = MutedSilver,
            maxLines = 1
        )
    }
}

@Composable
private fun ChannelBannerItemCard(
    post: PostItem,
    onPreview: () -> Unit,
    onDelete: () -> Unit,
    onDeleteAllMyPosts: () -> Unit,
    onToggleVisibility: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val thumbModel = if (post.hasMedia) {
        rememberResolvedMediaModel(
            post.resolvedMediaRef.ifBlank { post.resolvedThumbRef },
            defaultExt = if (post.isGifPost) "gif" else "jpg"
        )
    } else {
        null
    }
    var menuOpen by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianElevated)
            .clickable(onClick = onPreview)
    ) {
        if (post.hasMedia) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7f)
                    .background(Color(0xFF141418))
            ) {
                if (thumbModel != null) {
                    AsyncImage(
                        model = thumbModel,
                        contentDescription = post.resolvedTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (post.isGifPost) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.74f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "GIF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            if (post.visibility.equals("Private", ignoreCase = true)) {
                Surface(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Private",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { menuOpen = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Banner options", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = ObsidianSurface
                    ) {
                        if (onToggleVisibility != null) {
                            val isPrivate = post.visibility.equals("Private", ignoreCase = true)
                            DropdownMenuItem(
                                text = { Text(if (isPrivate) "Make Public" else "Make Private", color = IvoryText) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isPrivate) Icons.Outlined.Public else Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = IvoryText
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    onToggleVisibility()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = RubyError) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete all my videos & photos", color = RubyError) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null, tint = RubyError) },
                            onClick = {
                                menuOpen = false
                                onDeleteAllMyPosts()
                            }
                        )
                    }
                }
            }
        }
        val displayTitle = post.resolvedTitle.ifBlank { post.caption }
        if (displayTitle.isNotBlank()) {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = IvoryText,
                maxLines = if (post.hasMedia) 1 else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun ChannelSettingsDialog(
    isDarkMode: Boolean,
    isAdmin: Boolean,
    grantedPermCount: Int,
    totalPermCount: Int,
    blockedUsersCount: Int,
    isWipingData: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenBlockedUsers: () -> Unit,
    onOpenTerms: () -> Unit,
    onRequestWipeAllUsersVideos: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        title = {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isAdmin) {
                    Surface(
                        color = YoutubeRed.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, YoutubeRed.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenAdminPanel)
                            .testTag("settings_admin_panel_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = YoutubeRed, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Super Admin Panel (92 Controls)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText
                            )
                        }
                    }
                    HorizontalDivider(color = GlassBorderSubtle)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                            contentDescription = null,
                            tint = IvoryText,
                            modifier = Modifier.size(20.dp)
                        )
                        Text("Dark Mode", style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                    }
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = onToggleDarkMode,
                        colors = SwitchDefaults.colors(checkedTrackColor = YoutubeRed)
                    )
                }
                HorizontalDivider(color = GlassBorderSubtle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenPermissions)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = IvoryText, modifier = Modifier.size(20.dp))
                    Text("Permissions ($grantedPermCount/$totalPermCount)", style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenBlockedUsers)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Block, contentDescription = null, tint = IvoryText, modifier = Modifier.size(20.dp))
                    Text("Blocked Users ($blockedUsersCount)", style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenTerms)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Gavel, contentDescription = null, tint = IvoryText, modifier = Modifier.size(20.dp))
                    Text("Terms & Community Guidelines", style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                }
                HorizontalDivider(color = GlassBorderSubtle)
                Surface(
                    color = RubyError.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RubyError.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isWipingData, onClick = onRequestWipeAllUsersVideos)
                        .testTag("wipe_all_videos_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isWipingData) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = RubyError)
                        } else {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = RubyError, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            text = if (isWipingData) "Wiping all data..." else "Reset & Wipe All Users' Videos",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = RubyError
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSignOut)
                        .padding(vertical = 8.dp)
                        .testTag("sign_out_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = RubyError, modifier = Modifier.size(20.dp))
                    Text("Sign Out", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = RubyError)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = IvoryText)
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
            } else if (post.hasMedia) {
                val previewImageModel = rememberResolvedMediaModel(
                    post.resolvedMediaRef,
                    defaultExt = if (post.isGifPost) "gif" else "jpg"
                )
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
    var isSaving by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedAvatarUri = uri
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedBannerUri = uri
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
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
                        .clickable(enabled = !isSaving) {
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
                        .clickable(enabled = !isSaving) {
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
                enabled = !isSaving,
                onClick = {
                    if (fullName.isBlank()) {
                        errorText = "Channel Name cannot be empty."
                        return@Button
                    }
                    isSaving = true
                    errorText = null
                    onSave(fullName, username, bio, pickedAvatarUri, pickedBannerUri) { res ->
                        isSaving = false
                        res.onSuccess {
                            onDismiss()
                        }.onFailure { err ->
                            errorText = err.localizedMessage ?: "Failed to save channel."
                        }
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F0F12), contentColor = Color.White),
                modifier = Modifier
                    .height(38.dp)
                    .testTag("edit_profile_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Saving...", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                } else {
                    Text("Save", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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
