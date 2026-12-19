package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.audio.GroupVoiceEngine
import com.example.data.FirebaseBootstrap
import com.example.data.PostItem
import com.example.data.SoundSpec
import com.example.data.TelegramMediaCache
import com.example.data.TelegramStorageService
import com.example.data.UiState
import com.example.data.VesperRepository
import com.example.data.VesperSettingsStore
import com.example.data.rememberResolvedMediaModel
import com.example.media.VideoCompressionEngine
import com.example.ui.UploadStatus
import com.example.ui.UploadTargetType
import com.example.ui.VesperViewModel
import com.example.ui.admin.AdminAnnouncementBanner
import com.example.ui.admin.AdminPanelModal
import com.example.ui.admin.AppMaintenanceGateScreen
import com.example.ui.admin.BannedAccountGateScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.components.ActivePlayerCoordinator
import com.example.ui.components.AnimatedVoiceOrb
import com.example.ui.components.BlockTarget
import com.example.ui.components.BlockUserConfirmDialog
import com.example.ui.components.DeleteAllMyPostsConfirmDialog
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.ReportTarget
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperBrandLogoMark
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.components.formatRelativeAge
import com.example.ui.feed.CommentsBottomSheet
import com.example.ui.feed.FeedScreen
import com.example.ui.lounge.GroupLoungeScreen
import com.example.ui.permissions.PermissionsHubSheet
import com.example.ui.profile.ProfileScreen
import com.example.ui.reels.ReelsScreen
import com.example.ui.search.CreatorChannelDialog
import com.example.ui.search.SearchScreen
import com.example.ui.sound.SoundDetailScreen
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.VesperTheme
import com.example.ui.theme.YoutubeRed
import com.example.ui.upload.UploadStudioModal
import com.example.ui.watch.WatchVideoScreen
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ROUTE_FEED = "feed"
private const val ROUTE_REELS = "reels"
private const val ROUTE_LOUNGE = "lounge"
private const val ROUTE_PROFILE = "profile"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseBootstrap.ensureInitialized(this)
        requestHighestRefreshRate()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )
        setContent {
            VesperRoot()
        }
    }

    private fun requestHighestRefreshRate() {
        runCatching {
            val currentDisplay = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
            val bestMode = currentDisplay?.supportedModes?.maxByOrNull { it.refreshRate }
            if (bestMode != null) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
private fun VesperRoot() {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val settingsStore = remember(context) { VesperSettingsStore(context.applicationContext) }
    val isDarkMode by settingsStore.isDarkModeFlow.collectAsStateWithLifecycle(initialValue = false)
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseBootstrap.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(isDarkMode) {
        val barColor = if (isDarkMode) android.graphics.Color.rgb(15, 15, 15) else android.graphics.Color.WHITE
        val style = if (isDarkMode) {
            SystemBarStyle.dark(barColor)
        } else {
            SystemBarStyle.light(barColor, barColor)
        }
        activity?.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    VesperTheme(darkTheme = isDarkMode) {
        val user = currentUser
        if (user == null) {
            AuthScreen(authScope = scope)
        } else {
            key(user.uid) {
                val viewModel: VesperViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            VesperViewModel(
                                repository = VesperRepository(),
                                telegramStorage = TelegramStorageService(app),
                                compressor = VideoCompressionEngine(app),
                                settingsStore = VesperSettingsStore(app),
                                voiceEngine = GroupVoiceEngine(app),
                                mediaCache = TelegramMediaCache.getInstance(app),
                                currentUserId = user.uid
                            )
                        }
                    }
                )
                VesperAuthenticatedShell(
                    viewModel = viewModel,
                    isDarkMode = isDarkMode,
                    onSignOut = {
                        scope.launch {
                            withContext(NonCancellable) {
                                FirebaseBootstrap.auth.signOut()
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun VesperAuthenticatedShell(
    viewModel: VesperViewModel,
    isDarkMode: Boolean,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_FEED

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val allCreatorsState by viewModel.allCreatorsState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val isRefreshingFeed by viewModel.isRefreshingFeed.collectAsStateWithLifecycle()
    val isLoadingMorePosts by viewModel.isLoadingMorePosts.collectAsStateWithLifecycle()
    val hasMorePosts by viewModel.hasMorePosts.collectAsStateWithLifecycle()
    val followingUserIds by viewModel.followingUserIds.collectAsStateWithLifecycle()
    val verifiedUserIds by viewModel.verifiedUserIds.collectAsStateWithLifecycle()
    val userPostsState by viewModel.userPostsState.collectAsStateWithLifecycle()
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val targetShortPostId by viewModel.targetShortPostId.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val activeCommentPostId by viewModel.activeCommentPostId.collectAsStateWithLifecycle()
    val activeWatchPost by viewModel.activeWatchPost.collectAsStateWithLifecycle()
    val minimizedWatchPost by viewModel.minimizedWatchPost.collectAsStateWithLifecycle()
    val isWatchPlayerPaused by viewModel.isWatchPlayerPaused.collectAsStateWithLifecycle()
    val seekRequest by viewModel.seekRequest.collectAsStateWithLifecycle()
    val uploadRedirectRoute by viewModel.uploadRedirectRoute.collectAsStateWithLifecycle()
    val isWipingData by viewModel.isWipingData.collectAsStateWithLifecycle()
    val watchHistoryPostIds by viewModel.watchHistoryPostIds.collectAsStateWithLifecycle()
    val selectedCreatorChannel by viewModel.selectedCreatorChannel.collectAsStateWithLifecycle()
    val selectedCreatorPostsState by viewModel.selectedCreatorPostsState.collectAsStateWithLifecycle()
    val isOfflineMode by viewModel.isOfflineMode.collectAsStateWithLifecycle()
    val blockedUserIds by viewModel.blockedUserIds.collectAsStateWithLifecycle()
    val activeSoundSpec by viewModel.activeSoundSpec.collectAsStateWithLifecycle()
    val savedSoundIds by viewModel.savedSoundIds.collectAsStateWithLifecycle()

    val uploadStatus by viewModel.uploadStatus.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val isRefreshingGroups by viewModel.isRefreshingGroups.collectAsStateWithLifecycle()
    val selectedGroup by viewModel.selectedGroup.collectAsStateWithLifecycle()
    val groupMessagesState by viewModel.groupMessagesState.collectAsStateWithLifecycle()
    val groupNameSticker by viewModel.groupNameSticker.collectAsStateWithLifecycle()
    val groupTypingUsers by viewModel.groupTypingUsers.collectAsStateWithLifecycle()
    val activeVoiceGroupId by viewModel.activeVoiceGroupId.collectAsStateWithLifecycle()
    val voiceParticipants by viewModel.voiceParticipants.collectAsStateWithLifecycle()
    val isVoiceMuted by viewModel.isVoiceMuted.collectAsStateWithLifecycle()
    val isSpeakerOn by viewModel.isSpeakerOn.collectAsStateWithLifecycle()
    val isVoiceCameraOn by viewModel.isVoiceCameraOn.collectAsStateWithLifecycle()
    val localSpeakingLevel by viewModel.localSpeakingLevel.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val isRecordingVoiceNote by viewModel.isRecordingVoiceNote.collectAsStateWithLifecycle()

    val appAdminConfig by viewModel.appAdminConfig.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val isCurrentUserAdmin by viewModel.isCurrentUserAdmin.collectAsStateWithLifecycle()
    val adminAllPostsState by viewModel.adminAllPostsState.collectAsStateWithLifecycle()

    val uiScope = rememberCoroutineScope()
    var showAdminPanel by remember { mutableStateOf(false) }
    var dismissedAnnouncementUpdatedAt by remember { mutableLongStateOf(-1L) }

    var showUploadStudio by remember { mutableStateOf(false) }
    var uploadInitialType by remember { mutableStateOf(UploadTargetType.LONG_VIDEO) }
    var uploadInitialSoundSpec by remember { mutableStateOf<SoundSpec?>(null) }
    var showPermissionsSheet by remember { mutableStateOf(false) }
    var showSearchScreen by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var activeReportTarget by remember { mutableStateOf<ReportTarget?>(null) }
    var activeBlockTarget by remember { mutableStateOf<BlockTarget?>(null) }
    var showDeleteAllMyPostsConfirm by remember { mutableStateOf(false) }

    // Global Maintenance / App Shutdown Gate (Admin bypasses automatically)
    if (!isCurrentUserAdmin && appAdminConfig.isAppShutdown) {
        AppMaintenanceGateScreen(
            config = appAdminConfig,
            onRetrySync = viewModel::refreshFeed,
            onSignOut = onSignOut
        )
        return
    }
    // Account Suspension Gate
    val currentBanProfile = userProfile
    if (!isCurrentUserAdmin && currentBanProfile?.isBanned == true) {
        BannedAccountGateScreen(
            userProfile = currentBanProfile,
            onSignOut = onSignOut
        )
        return
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val openReportForPost: (PostItem) -> Unit = openReport@{ post ->
        if (!isCurrentUserAdmin && appAdminConfig.reportsDisabled) {
            uiScope.launch { snackbarHostState.showSnackbar("Reporting is currently paused by Admin.") }
            return@openReport
        }
        val typeLabel = when {
            post.isBannerPost -> "banner"
            post.isShortVideo -> "short"
            else -> "video"
        }
        activeReportTarget = ReportTarget(
            targetType = typeLabel,
            targetId = post.resolvedPostId,
            postId = post.resolvedPostId,
            targetAuthorId = post.resolvedAuthorId,
            targetAuthorUsername = post.username.ifBlank { post.userFullName },
            targetTitle = post.resolvedTitle.ifBlank { post.caption }
        )
    }

    val openBlockForPost: (PostItem) -> Unit = { post ->
        if (post.resolvedAuthorId.isNotBlank() && post.resolvedAuthorId != viewModel.currentUserId) {
            activeBlockTarget = BlockTarget(
                userId = post.resolvedAuthorId,
                username = post.username.ifBlank { post.userFullName }
            )
        }
    }

    val watchOrMiniPostId = activeWatchPost?.resolvedPostId ?: minimizedWatchPost?.resolvedPostId ?: ""
    var watchPlaybackPositionMs by remember(watchOrMiniPostId) { mutableLongStateOf(0L) }

    val openUpload: (UploadTargetType, SoundSpec?) -> Unit = openUpload@{ type, soundSpec ->
        if (!isCurrentUserAdmin) {
            when {
                appAdminConfig.readOnlyMode -> {
                    uiScope.launch { snackbarHostState.showSnackbar("App is in Read-Only mode.") }
                    return@openUpload
                }
                appAdminConfig.uploadsDisabled -> {
                    uiScope.launch { snackbarHostState.showSnackbar("Uploads are temporarily paused by Admin.") }
                    return@openUpload
                }
                userProfile?.isUploadBlocked == true -> {
                    uiScope.launch { snackbarHostState.showSnackbar("Your account is restricted from uploading.") }
                    return@openUpload
                }
                type == UploadTargetType.SHORT_VIDEO && appAdminConfig.shortsDisabled -> {
                    uiScope.launch { snackbarHostState.showSnackbar("Shorts uploads are currently disabled by Admin.") }
                    return@openUpload
                }
                type == UploadTargetType.BANNER && appAdminConfig.photoPostsDisabled -> {
                    uiScope.launch { snackbarHostState.showSnackbar("Photo posts are currently disabled by Admin.") }
                    return@openUpload
                }
            }
        }
        ActivePlayerCoordinator.stopAllExcept()
        viewModel.setWatchPlayerPaused(true)
        viewModel.resetUploadStatus()
        uploadInitialType = type
        uploadInitialSoundSpec = soundSpec
        showUploadStudio = true
    }

    val openSearchSafe: () -> Unit = {
        if (!isCurrentUserAdmin && appAdminConfig.searchDisabled) {
            uiScope.launch { snackbarHostState.showSnackbar("Search is temporarily paused by Admin.") }
        } else {
            showSearchScreen = true
        }
    }

    val togglePostVisibility: (PostItem) -> Unit = { post ->
        val next = if (post.visibility.equals("Private", ignoreCase = true)) "Public" else "Private"
        viewModel.updatePostVisibility(post.resolvedPostId, next)
    }

    val launchSoundRemix: (PostItem) -> Unit = { post ->
        val spec = SoundSpec(
            soundId = post.resolvedSoundId,
            soundTitle = post.resolvedSoundTitle,
            authorId = post.resolvedSoundAuthorId,
            authorUsername = post.resolvedSoundAuthorUsername,
            sourceMediaRef = post.resolvedSoundSourceRef.ifBlank { post.resolvedMediaRef },
            thumbRef = post.resolvedSoundThumbRef
        )
        viewModel.closeSoundPage()
        viewModel.closeWatchPost()
        openUpload(UploadTargetType.SHORT_VIDEO, spec)
    }

    val navigateToTab: (String) -> Unit = { route ->
        if (route == ROUTE_REELS) {
            if (minimizedWatchPost != null) viewModel.setWatchPlayerPaused(true)
        } else {
            val allowedMini = minimizedWatchPost?.let { mini ->
                if (!isWatchPlayerPaused) "watch_${mini.resolvedPostId}" else ""
            }.orEmpty()
            ActivePlayerCoordinator.stopAllExcept(allowedMini)
        }
        navController.navigate(route) {
            popUpTo(ROUTE_FEED) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Auto-redirect immediately upon successful publish so new upload appears instantly
    LaunchedEffect(uploadRedirectRoute) {
        val redirect = uploadRedirectRoute ?: return@LaunchedEffect
        val (targetRoute, _) = redirect
        showUploadStudio = false
        viewModel.closeWatchPost()
        ActivePlayerCoordinator.stopAllExcept()
        when (targetRoute) {
            "reels" -> {
                navController.navigate(ROUTE_REELS) {
                    popUpTo(ROUTE_FEED) { saveState = true }
                    launchSingleTop = true
                }
            }
            "profile" -> {
                navController.navigate(ROUTE_PROFILE) {
                    popUpTo(ROUTE_FEED) { saveState = true }
                    launchSingleTop = true
                }
            }
            else -> {
                navController.navigate(ROUTE_FEED) {
                    popUpTo(ROUTE_FEED) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
        viewModel.clearUploadRedirect()
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute == ROUTE_REELS) {
            if (minimizedWatchPost != null) viewModel.setWatchPlayerPaused(true)
        } else {
            val allowedMini = minimizedWatchPost?.let { mini ->
                if (!isWatchPlayerPaused && activeWatchPost == null) "watch_${mini.resolvedPostId}" else ""
            }.orEmpty()
            ActivePlayerCoordinator.stopAllExcept(allowedMini)
        }
    }

    val openShortDirect: (PostItem) -> Unit = { shortPost ->
        viewModel.closeWatchPost()
        viewModel.closeCreatorChannel()
        showSearchScreen = false
        showNotificationsSheet = false
        viewModel.openShortPost(shortPost)
        navigateToTab(ROUTE_REELS)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(if (currentRoute == ROUTE_REELS) Color.Black else ObsidianVoid)
    ) {
        val isExpanded = maxWidth >= 840.dp
        val isReelsRoute = currentRoute == ROUTE_REELS

        BackHandler(
            enabled = showAdminPanel ||
                activeSoundSpec != null ||
                activeWatchPost != null ||
                selectedCreatorChannel != null ||
                showSearchScreen ||
                showNotificationsSheet ||
                activeCommentPostId != null ||
                showUploadStudio ||
                showPermissionsSheet ||
                currentRoute != ROUTE_FEED
        ) {
            when {
                showAdminPanel -> showAdminPanel = false
                activeSoundSpec != null -> viewModel.closeSoundPage()
                activeWatchPost != null -> viewModel.minimizeWatchPost()
                selectedCreatorChannel != null -> viewModel.closeCreatorChannel()
                showSearchScreen -> showSearchScreen = false
                showNotificationsSheet -> showNotificationsSheet = false
                activeCommentPostId != null -> viewModel.closeComments()
                showUploadStudio -> {
                    ActivePlayerCoordinator.stopAllExcept()
                    showUploadStudio = false
                    uploadInitialSoundSpec = null
                }
                showPermissionsSheet -> showPermissionsSheet = false
                currentRoute != ROUTE_FEED -> {
                    ActivePlayerCoordinator.stopAllExcept()
                    navController.navigate(ROUTE_FEED) {
                        popUpTo(ROUTE_FEED) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }

        val allFeedPostsForNotif = (postsState as? UiState.Success)?.data.orEmpty()
            .filter { it.isVisibleTo(viewModel.currentUserId) && !blockedUserIds.contains(it.resolvedAuthorId) }
        val recentActivityCount = remember(allFeedPostsForNotif, followingUserIds) {
            allFeedPostsForNotif.count {
                it.resolvedAuthorId != viewModel.currentUserId &&
                    (followingUserIds.contains(it.resolvedAuthorId) || followingUserIds.isEmpty())
            }.coerceAtMost(9)
        }

        Scaffold(
            containerColor = if (isReelsRoute) Color.Black else ObsidianVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!isReelsRoute) {
                    YouTubeTopAppBar(
                        notificationCount = recentActivityCount,
                        isAdmin = isCurrentUserAdmin,
                        onOpenAdminPanel = { showAdminPanel = true },
                        onNotificationsClick = { showNotificationsSheet = true },
                        onSearchClick = openSearchSafe
                    )
                }
            },
            bottomBar = {
                if (!isExpanded) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val mini = minimizedWatchPost
                        if (mini != null && activeWatchPost == null) {
                            WatchMiniPlayerBar(
                                post = mini,
                                isPlayingLive = !isWatchPlayerPaused &&
                                    !isReelsRoute &&
                                    !showUploadStudio &&
                                    activeSoundSpec == null &&
                                    selectedCreatorChannel == null &&
                                    !showSearchScreen,
                                isPaused = isWatchPlayerPaused,
                                isMuted = isMuted,
                                initialPositionMs = watchPlaybackPositionMs,
                                onPositionUpdate = { watchPlaybackPositionMs = it },
                                onTogglePlayPause = viewModel::toggleWatchMiniPlayerPlayPause,
                                onExpand = { viewModel.openWatchPost(mini) },
                                onClose = { viewModel.closeWatchPost() }
                            )
                        }
                        VesperCompactBottomBar(
                            currentRoute = currentRoute,
                            isDarkMode = isDarkMode,
                            isVoiceActive = activeVoiceGroupId != null,
                            onNavigate = navigateToTab,
                            onUploadClick = {
                                val defaultTarget = if (currentRoute == ROUTE_REELS) {
                                    UploadTargetType.SHORT_VIDEO
                                } else {
                                    UploadTargetType.LONG_VIDEO
                                }
                                openUpload(defaultTarget, null)
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    VesperNavigationRail(
                        currentRoute = currentRoute,
                        onNavigate = navigateToTab,
                        onUploadClick = { openUpload(UploadTargetType.LONG_VIDEO, null) }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    val activeGroupName = remember(activeVoiceGroupId, groupsState) {
                        (groupsState as? UiState.Success)?.data
                            ?.firstOrNull { it.id == activeVoiceGroupId }?.name ?: "Live Voice Lounge"
                    }
                    AnimatedVisibility(
                        visible = activeVoiceGroupId != null && currentRoute != ROUTE_LOUNGE,
                        enter = fadeIn() + slideInVertically { -it },
                        exit = fadeOut() + slideOutVertically { -it }
                    ) {
                        LiveVoiceMiniBar(
                            roomName = activeGroupName,
                            avatarUrl = userProfile?.resolvedAvatarRef.orEmpty(),
                            participantCount = voiceParticipants.size,
                            isMuted = isVoiceMuted,
                            speakingLevel = localSpeakingLevel,
                            onOpenLounge = {
                                val targetRoom = (groupsState as? UiState.Success)?.data
                                    ?.firstOrNull { it.id == activeVoiceGroupId }
                                if (targetRoom != null) {
                                    viewModel.openGroupRoom(targetRoom)
                                }
                                navigateToTab(ROUTE_LOUNGE)
                            },
                            onToggleMute = viewModel::toggleVoiceMute,
                            onLeave = viewModel::leaveVoiceRoom,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    // Background upload progress indicator if user dismissed UploadStudioModal while uploading
                    val isBackgroundUploading = !showUploadStudio && (
                        uploadStatus is UploadStatus.CompressingMedia ||
                        uploadStatus is UploadStatus.UploadingMedia ||
                        uploadStatus is UploadStatus.PublishingToCloud
                    )
                    AnimatedVisibility(
                        visible = isBackgroundUploading,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        val (bannerText, bannerProgress) = when (val st = uploadStatus) {
                            is UploadStatus.CompressingMedia -> "Compressing video: ${(st.progress * 100).toInt()}%" to st.progress
                            is UploadStatus.UploadingMedia -> "Uploading: ${(st.progress * 100).toInt()}%" to st.progress
                            is UploadStatus.PublishingToCloud -> "Publishing..." to 0.95f
                            else -> "" to 0f
                        }
                        Surface(
                            color = ObsidianElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = bannerText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IvoryText
                                    )
                                    Text(
                                        text = "${(bannerProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = YoutubeRed
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { bannerProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = YoutubeRed,
                                    trackColor = Color.DarkGray
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isOfflineMode,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            color = ObsidianElevated,
                            border = BorderStroke(0.8.dp, GlassBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("offline_retry_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WifiOff,
                                    contentDescription = null,
                                    tint = MutedSilver,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "You're offline. Showing cached videos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IvoryText,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                OutlinedButton(
                                    onClick = viewModel::refreshFeed,
                                    shape = RoundedCornerShape(18.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .height(30.dp)
                                        .testTag("offline_retry_button")
                                ) {
                                    Text(
                                        text = "Retry",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = YoutubeRed
                                    )
                                }
                            }
                        }
                    }

                    val showBanner = (appAdminConfig.announcementEnabled &&
                        appAdminConfig.announcementText.isNotBlank() &&
                        appAdminConfig.updatedAtMillis != dismissedAnnouncementUpdatedAt) ||
                        (isCurrentUserAdmin && (appAdminConfig.isAppShutdown || appAdminConfig.readOnlyMode))
                    if (showBanner) {
                        AdminAnnouncementBanner(
                            config = appAdminConfig,
                            isAdmin = isCurrentUserAdmin,
                            onOpenAdminPanel = { showAdminPanel = true },
                            onDismissLocal = { dismissedAnnouncementUpdatedAt = appAdminConfig.updatedAtMillis }
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_FEED,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        composable(ROUTE_FEED) {
                            FeedScreen(
                                currentUserId = viewModel.currentUserId,
                                postsState = postsState,
                                isRefreshing = isRefreshingFeed,
                                isLoadingMorePosts = isLoadingMorePosts,
                                hasMorePosts = hasMorePosts,
                                followingUserIds = followingUserIds,
                                verifiedUserIds = verifiedUserIds,
                                isMuted = isMuted,
                                onToggleMute = viewModel::toggleGlobalMute,
                                onLoadMorePosts = viewModel::loadMorePosts,
                                onRefreshFeed = viewModel::refreshFeed,
                                onPrebufferAround = viewModel::prebufferUpcomingVideos,
                                onViewQualified30s = viewModel::recordQualifiedView,
                                onToggleFollow = viewModel::toggleFollowUser,
                                onOpenUploadForPost = { openUpload(UploadTargetType.LONG_VIDEO, null) },
                                onOpenWatchPost = { post ->
                                    if (post.isShortVideo) openShortDirect(post)
                                    else viewModel.openWatchPost(post)
                                },
                                onOpenShort = openShortDirect,
                                onOpenCreatorChannel = { post ->
                                    viewModel.openCreatorChannelById(
                                        creatorId = post.resolvedAuthorId,
                                        fallbackName = post.userFullName,
                                        fallbackUsername = post.username,
                                        fallbackAvatar = post.userAvatarUrl
                                    )
                                },
                                onLikePost = viewModel::toggleLike,
                                onDislikePost = viewModel::toggleDislike,
                                onOpenComments = { post -> viewModel.openCommentsForPost(post.resolvedPostId) },
                                onDeletePost = { post -> viewModel.deletePost(post.resolvedPostId) },
                                onDeleteAllMyPosts = { showDeleteAllMyPostsConfirm = true },
                                onReportPost = openReportForPost,
                                onBlockUser = openBlockForPost,
                                onToggleVisibility = togglePostVisibility
                            )
                        }
                        composable(ROUTE_REELS) {
                            ReelsScreen(
                                reelsState = reelsState,
                                currentUserId = viewModel.currentUserId,
                                isScreenActive = currentRoute == ROUTE_REELS &&
                                    !showAdminPanel &&
                                    activeWatchPost == null &&
                                    activeSoundSpec == null &&
                                    !showUploadStudio &&
                                    !showSearchScreen &&
                                    !showNotificationsSheet &&
                                    selectedCreatorChannel == null,
                                hasMorePosts = hasMorePosts,
                                targetShortPostId = targetShortPostId,
                                onTargetShortConsumed = viewModel::clearTargetShortPost,
                                followingUserIds = followingUserIds,
                                verifiedUserIds = verifiedUserIds,
                                isMuted = isMuted,
                                onToggleMute = viewModel::toggleGlobalMute,
                                onLoadMorePosts = viewModel::loadMorePosts,
                                onPrebufferAround = viewModel::prebufferUpcomingVideos,
                                onToggleFollow = viewModel::toggleFollowUser,
                                onOpenCreatorChannel = { post ->
                                    viewModel.openCreatorChannelById(
                                        creatorId = post.resolvedAuthorId,
                                        fallbackName = post.userFullName,
                                        fallbackUsername = post.username,
                                        fallbackAvatar = post.userAvatarUrl
                                    )
                                },
                                onOpenSearch = openSearchSafe,
                                onWatchMinuteTick = { post, mins -> viewModel.recordWatchMinutes(post, mins) },
                                onViewQualified30s = viewModel::recordQualifiedView,
                                onLikeReel = viewModel::toggleLike,
                                onDislikeReel = viewModel::toggleDislike,
                                onOpenComments = { post -> viewModel.openCommentsForPost(post.resolvedPostId) },
                                onDeleteReel = { post -> viewModel.deletePost(post.resolvedPostId) },
                                onDeleteAllMyPosts = { showDeleteAllMyPostsConfirm = true },
                                onReportReel = openReportForPost,
                                onBlockUser = openBlockForPost,
                                onOpenSound = viewModel::openSoundPage,
                                onUseSound = launchSoundRemix,
                                onToggleVisibility = togglePostVisibility,
                                onOpenUploadReel = { openUpload(UploadTargetType.SHORT_VIDEO, null) }
                            )
                        }
                        composable(ROUTE_LOUNGE) {
                            GroupLoungeScreen(
                                currentUserId = viewModel.currentUserId,
                                currentUserDisplayName = userProfile?.fullName?.ifBlank { userProfile?.username }.orEmpty().ifBlank { "You" },
                                groupsState = groupsState,
                                isRefreshingGroups = isRefreshingGroups,
                                selectedGroup = selectedGroup,
                                messagesState = groupMessagesState,
                                nameSticker = groupNameSticker,
                                typingUsers = groupTypingUsers,
                                activeVoiceGroupId = activeVoiceGroupId,
                                voiceParticipants = voiceParticipants,
                                isVoiceMuted = isVoiceMuted,
                                isSpeakerOn = isSpeakerOn,
                                isVoiceCameraOn = isVoiceCameraOn,
                                localSpeakingLevel = localSpeakingLevel,
                                voiceError = voiceError,
                                isRecordingVoiceNote = isRecordingVoiceNote,
                                onRefreshGroups = viewModel::refreshGroups,
                                onClearVoiceError = viewModel::clearVoiceError,
                                onOpenGroup = viewModel::openGroupRoom,
                                onCloseGroup = viewModel::closeGroupRoom,
                                onCreateGroup = viewModel::createGroup,
                                onUpdateGroupPassword = viewModel::updateGroupPassword,
                                onDeleteGroup = viewModel::deleteGroup,
                                onSendGroupText = viewModel::sendGroupText,
                                onDeleteGroupMessage = viewModel::deleteGroupMessage,
                                onSelectNameSticker = viewModel::setGroupNameSticker,
                                onSetTyping = viewModel::setGroupTyping,
                                onStartVoiceNote = viewModel::startVoiceNoteRecording,
                                onStopAndSendVoiceNote = viewModel::stopAndSendVoiceNote,
                                onCancelVoiceNote = viewModel::cancelVoiceNoteRecording,
                                onJoinVoiceRoom = viewModel::joinVoiceRoom,
                                onToggleVoiceMute = viewModel::toggleVoiceMute,
                                onToggleVoiceSpeaker = viewModel::toggleVoiceSpeaker,
                                onToggleVoiceCamera = viewModel::toggleVoiceCamera,
                                onSetVoiceCameraEnabled = viewModel::setVoiceCameraEnabled,
                                onLeaveVoiceRoom = viewModel::leaveVoiceRoom
                            )
                        }
                        composable(ROUTE_PROFILE) {
                            val myDirectPosts = (userPostsState as? UiState.Success)?.data.orEmpty()
                            val allLoadedPosts = (postsState as? UiState.Success)?.data.orEmpty()
                            val fallbackMyPosts = allLoadedPosts.filter { it.resolvedAuthorId == viewModel.currentUserId }
                            val myPosts = (myDirectPosts + fallbackMyPosts)
                                .distinctBy { it.resolvedPostId }
                                .sortedByDescending { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
                            val watchHistoryPosts = remember(watchHistoryPostIds, allLoadedPosts, myDirectPosts) {
                                val lookup = (allLoadedPosts + myDirectPosts).associateBy { it.resolvedPostId }
                                watchHistoryPostIds.mapNotNull { lookup[it] }
                            }
                            ProfileScreen(
                                userProfile = userProfile,
                                userPosts = myPosts,
                                watchHistoryPosts = watchHistoryPosts,
                                currentUserId = viewModel.currentUserId,
                                followingUserIds = followingUserIds,
                                isDarkMode = isDarkMode,
                                isRefreshing = isRefreshingFeed,
                                isWipingData = isWipingData,
                                onToggleDarkMode = viewModel::setDarkMode,
                                onUpdateProfile = viewModel::updateProfile,
                                onToggleFollow = viewModel::toggleFollowUser,
                                onFetchUsers = viewModel::fetchUsersByIds,
                                onOpenCreator = viewModel::openCreatorChannel,
                                onRefreshProfile = viewModel::refreshProfileAndChannel,
                                onOpenPermissions = { showPermissionsSheet = true },
                                onOpenUpload = { openUpload(UploadTargetType.LONG_VIDEO, null) },
                                onOpenCreatePost = { openUpload(UploadTargetType.BANNER, null) },
                                onOpenWatchPost = { post ->
                                    if (post.isShortVideo) openShortDirect(post)
                                    else viewModel.openWatchPost(post)
                                },
                                onOpenShort = openShortDirect,
                                onLikePost = { post -> viewModel.toggleLike(post, null) },
                                onDislikePost = { post -> viewModel.toggleDislike(post) },
                                onOpenComments = { post -> viewModel.openCommentsForPost(post.resolvedPostId) },
                                onDeletePost = viewModel::deletePost,
                                onDeleteAllMyPosts = { showDeleteAllMyPostsConfirm = true },
                                onToggleVisibility = togglePostVisibility,
                                blockedUserIds = blockedUserIds,
                                onUnblockUser = viewModel::unblockUser,
                                onWipeAllUsersVideos = viewModel::wipeAllUsersVideosAndData,
                                isAdmin = isCurrentUserAdmin,
                                onOpenAdminPanel = { showAdminPanel = true },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }

        // Fullscreen Watch Video Screen
        val watchPost = activeWatchPost
        if (watchPost != null) {
            val allLoaded = (postsState as? UiState.Success)?.data.orEmpty()
            val related = remember(allLoaded, watchPost.resolvedPostId) {
                allLoaded.filter {
                    it.isLongVideo &&
                        it.resolvedPostId != watchPost.resolvedPostId &&
                        it.isVisibleTo(viewModel.currentUserId)
                }
            }
            WatchVideoScreen(
                post = watchPost,
                relatedPosts = related,
                commentsState = commentsState,
                currentUserId = viewModel.currentUserId,
                followingUserIds = followingUserIds,
                verifiedUserIds = verifiedUserIds,
                isMuted = isMuted,
                onToggleMute = viewModel::toggleGlobalMute,
                externalPaused = isWatchPlayerPaused,
                onPausedChanged = viewModel::setWatchPlayerPaused,
                initialPositionMs = watchPlaybackPositionMs,
                onPositionUpdate = { watchPlaybackPositionMs = it },
                seekToRequestMs = seekRequest?.takeIf { it.first == watchPost.resolvedPostId }?.second,
                onSeekConsumed = viewModel::clearSeekRequest,
                onToggleLike = { p -> viewModel.toggleLike(p, null) },
                onToggleDislike = { p -> viewModel.toggleDislike(p) },
                onToggleFollow = viewModel::toggleFollowUser,
                onOpenCreatorChannel = { p ->
                    viewModel.openCreatorChannelById(
                        creatorId = p.resolvedAuthorId,
                        fallbackName = p.userFullName,
                        fallbackUsername = p.username,
                        fallbackAvatar = p.userAvatarUrl
                    )
                },
                onOpenCommentsSheet = { viewModel.openCommentsForPost(watchPost.resolvedPostId) },
                onSelectRelatedVideo = { rel ->
                    if (rel.isShortVideo) {
                        openShortDirect(rel)
                    } else {
                        viewModel.openWatchPost(rel)
                    }
                },
                onWatchMinuteTick = { mins -> viewModel.recordWatchMinutes(watchPost, mins) },
                onViewQualified30s = { viewModel.recordQualifiedView(watchPost) },
                onDeletePost = { p -> viewModel.deletePost(p.resolvedPostId) },
                onDeleteAllMyPosts = { showDeleteAllMyPostsConfirm = true },
                onReportPost = openReportForPost,
                onBlockUser = openBlockForPost,
                onUseSound = launchSoundRemix,
                onToggleVisibility = togglePostVisibility,
                onMinimize = viewModel::minimizeWatchPost,
                onClose = viewModel::closeWatchPost
            )
        }

        // Fullscreen YouTube Shorts Sound Pivot Screen ('Use this sound')
        val soundSpec = activeSoundSpec
        if (soundSpec != null) {
            val allLoadedPosts = (postsState as? UiState.Success)?.data.orEmpty()
            val myOwnPosts = (userPostsState as? UiState.Success)?.data.orEmpty()
            val combinedSoundPosts = remember(allLoadedPosts, myOwnPosts, viewModel.currentUserId) {
                (allLoadedPosts + myOwnPosts)
                    .distinctBy { it.resolvedPostId }
                    .filter { it.isVisibleTo(viewModel.currentUserId) }
            }
            SoundDetailScreen(
                soundSpec = soundSpec,
                allPosts = combinedSoundPosts,
                isSaved = savedSoundIds.contains(soundSpec.soundId),
                onToggleSave = { viewModel.toggleSaveSound(soundSpec.soundId) },
                onUseThisSound = { spec ->
                    viewModel.closeSoundPage()
                    openUpload(UploadTargetType.SHORT_VIDEO, spec)
                },
                onOpenPost = { post ->
                    viewModel.closeSoundPage()
                    if (post.isShortVideo) openShortDirect(post)
                    else viewModel.openWatchPost(post)
                },
                onBack = viewModel::closeSoundPage
            )
        }

        // Fullscreen Search Screen (Videos & Creators with Bangla Voice Search)
        if (showSearchScreen) {
            SearchScreen(
                postsState = postsState,
                creatorsState = allCreatorsState,
                currentUserId = viewModel.currentUserId,
                followingUserIds = followingUserIds,
                blockedUserIds = blockedUserIds,
                onToggleFollow = viewModel::toggleFollowUser,
                onSelectVideo = { post ->
                    showSearchScreen = false
                    if (post.isShortVideo) {
                        openShortDirect(post)
                    } else {
                        viewModel.openWatchPost(post)
                    }
                },
                onSelectCreator = { creator ->
                    viewModel.openCreatorChannel(creator)
                },
                onClose = { showSearchScreen = false }
            )
        }

        // Notifications Activity Bottom Sheet
        if (showNotificationsSheet) {
            val allLoaded = (postsState as? UiState.Success)?.data.orEmpty()
                .filter {
                    it.isVisibleTo(viewModel.currentUserId) &&
                        it.resolvedAuthorId != viewModel.currentUserId &&
                        !blockedUserIds.contains(it.resolvedAuthorId)
                }
            val notifPosts = remember(allLoaded, followingUserIds) {
                val subscribed = allLoaded.filter { followingUserIds.contains(it.resolvedAuthorId) }
                (if (subscribed.isNotEmpty()) subscribed else allLoaded).take(20)
            }
            NotificationsBottomSheet(
                posts = notifPosts,
                onOpenPost = { post ->
                    showNotificationsSheet = false
                    if (post.isShortVideo) openShortDirect(post)
                    else viewModel.openWatchPost(post)
                },
                onDismiss = { showNotificationsSheet = false }
            )
        }

        // Creator Channel Profile Modal
        val creatorChannel = selectedCreatorChannel
        if (creatorChannel != null) {
            CreatorChannelDialog(
                creator = creatorChannel,
                postsState = selectedCreatorPostsState,
                currentUserId = viewModel.currentUserId,
                followingUserIds = followingUserIds,
                isRefreshing = isRefreshingFeed,
                onToggleFollow = viewModel::toggleFollowUser,
                onSelectVideo = { post ->
                    if (post.isShortVideo) {
                        openShortDirect(post)
                    } else {
                        viewModel.openWatchPost(post)
                    }
                },
                onSelectCreator = viewModel::openCreatorChannel,
                onFetchUsers = viewModel::fetchUsersByIds,
                onRefreshChannel = viewModel::refreshProfileAndChannel,
                onLikePost = { post -> viewModel.toggleLike(post, null) },
                onDislikePost = { post -> viewModel.toggleDislike(post) },
                onOpenComments = { post -> viewModel.openCommentsForPost(post.resolvedPostId) },
                onReportPost = openReportForPost,
                onBlockCreator = { targetCreator ->
                    if (targetCreator.resolvedUid.isNotBlank() && targetCreator.resolvedUid != viewModel.currentUserId) {
                        activeBlockTarget = BlockTarget(
                            userId = targetCreator.resolvedUid,
                            username = targetCreator.username.ifBlank { targetCreator.fullName }
                        )
                    }
                },
                onOpenSearch = openSearchSafe,
                onDismiss = viewModel::closeCreatorChannel
            )
        }

        // Slide-up Real-Time Comment Drawer (with Photo / GIF / Video attachments & Nested Replies)
        val commentTargetId = activeCommentPostId
        if (!commentTargetId.isNullOrBlank()) {
            val targetPost = (postsState as? UiState.Success)?.data
                ?.firstOrNull { it.resolvedPostId == commentTargetId }
                ?: (userPostsState as? UiState.Success)?.data
                    ?.firstOrNull { it.resolvedPostId == commentTargetId }
                ?: (selectedCreatorPostsState as? UiState.Success)?.data
                    ?.firstOrNull { it.resolvedPostId == commentTargetId }
                ?: activeWatchPost?.takeIf { it.resolvedPostId == commentTargetId }
            val targetAuthorId = targetPost?.resolvedAuthorId.orEmpty()
            CommentsBottomSheet(
                commentsState = commentsState,
                currentUserId = viewModel.currentUserId,
                postAuthorId = targetAuthorId,
                totalCommentsCountHint = targetPost?.commentsCount ?: 0L,
                onDeleteComment = { comment ->
                    viewModel.deleteComment(commentTargetId, comment)
                },
                onReportComment = { comment ->
                    activeReportTarget = ReportTarget(
                        targetType = "comment",
                        targetId = comment.id.ifBlank { "${comment.postId}_${comment.createdAtMillis}" },
                        postId = commentTargetId,
                        targetAuthorId = comment.userId,
                        targetAuthorUsername = comment.username,
                        targetTitle = comment.text.ifBlank { "Comment attachment" }
                    )
                },
                onBlockUser = { comment ->
                    if (comment.userId.isNotBlank() && comment.userId != viewModel.currentUserId) {
                        activeBlockTarget = BlockTarget(
                            userId = comment.userId,
                            username = comment.username
                        )
                    }
                },
                onSeekTimestamp = { ms ->
                    activeWatchPost?.let { wp ->
                        if (wp.resolvedPostId == commentTargetId) {
                            viewModel.requestSeekTo(wp.resolvedPostId, ms)
                            viewModel.closeComments()
                        }
                    }
                },
                onDismiss = viewModel::closeComments,
                onSendComment = { text, mediaUri, mediaType, parentCommentId, replyToUsername, onResult ->
                    viewModel.sendComment(
                        postId = commentTargetId,
                        text = text,
                        mediaUri = mediaUri,
                        mediaTypeHint = mediaType,
                        parentCommentId = parentCommentId,
                        replyToUsername = replyToUsername,
                        onResult = onResult
                    )
                }
            )
        }

        // Upload Studio Modal ('+' button -> Instant 3-Step Camera -> Editor -> Add Details)
        if (showUploadStudio) {
            UploadStudioModal(
                initialTargetType = uploadInitialType,
                uploadStatus = uploadStatus,
                userProfile = userProfile,
                initialSoundSpec = uploadInitialSoundSpec,
                onInspectVideo = viewModel::inspectSelectedVideo,
                onDismiss = {
                    ActivePlayerCoordinator.stopAllExcept()
                    showUploadStudio = false
                    uploadInitialSoundSpec = null
                },
                onResetStatus = viewModel::resetUploadStatus,
                onPublish = viewModel::uploadAndPublish
            )
        }

        // Permissions Hub Sheet
        if (showPermissionsSheet) {
            PermissionsHubSheet(
                isFirstLaunchPrompt = false,
                onDismiss = { showPermissionsSheet = false }
            )
        }

        // Report Content Modal (videos, Shorts, banners, comments)
        val reportTarget = activeReportTarget
        if (reportTarget != null) {
            ReportContentDialog(
                target = reportTarget,
                onSubmit = { reason, details ->
                    viewModel.submitContentReport(
                        targetType = reportTarget.targetType,
                        targetId = reportTarget.targetId,
                        postId = reportTarget.postId,
                        targetAuthorId = reportTarget.targetAuthorId,
                        targetAuthorUsername = reportTarget.targetAuthorUsername,
                        targetTitle = reportTarget.targetTitle,
                        reason = reason,
                        details = details
                    )
                    activeReportTarget = null
                },
                onDismiss = { activeReportTarget = null }
            )
        }

        // Block User Confirmation Modal
        val blockTarget = activeBlockTarget
        if (blockTarget != null) {
            BlockUserConfirmDialog(
                username = blockTarget.username,
                onConfirm = {
                    viewModel.blockUser(blockTarget.userId, blockTarget.username)
                    activeBlockTarget = null
                },
                onDismiss = { activeBlockTarget = null }
            )
        }

        if (showDeleteAllMyPostsConfirm) {
            DeleteAllMyPostsConfirmDialog(
                onConfirm = {
                    showDeleteAllMyPostsConfirm = false
                    viewModel.deleteAllMyPosts()
                },
                onDismiss = { showDeleteAllMyPostsConfirm = false }
            )
        }

        if (showAdminPanel && isCurrentUserAdmin) {
            AdminPanelModal(
                appConfig = appAdminConfig,
                users = (allCreatorsState as? UiState.Success)?.data.orEmpty(),
                posts = (adminAllPostsState as? UiState.Success)?.data.orEmpty(),
                reports = (reportsState as? UiState.Success)?.data.orEmpty(),
                groups = (groupsState as? UiState.Success)?.data.orEmpty(),
                currentUserId = viewModel.currentUserId,
                isWipingData = isWipingData,
                onUpdateConfig = viewModel::adminUpdateConfig,
                onToggleConfigFlag = viewModel::adminToggleConfigFlag,
                onApplyPreset = viewModel::adminApplySystemPreset,
                onAddBlockedKeyword = viewModel::adminAddBlockedKeyword,
                onRemoveBlockedKeyword = viewModel::adminRemoveBlockedKeyword,
                onClearBlockedKeywords = viewModel::adminClearBlockedKeywords,
                onAdjustFollowers = viewModel::adminAdjustUserFollowers,
                onAdjustUserStats = viewModel::adminAdjustUserStats,
                onUpdateUserModeration = viewModel::adminUpdateUserModeration,
                onToggleCoAdmin = viewModel::adminToggleCoAdmin,
                onWipeUserPosts = viewModel::adminWipeUserPosts,
                onBulkUsersAction = viewModel::adminBulkUsersAction,
                onAdjustLikes = viewModel::adminAdjustPostLikes,
                onAdjustDislikes = viewModel::adminAdjustPostDislikes,
                onAdjustViews = viewModel::adminAdjustPostViews,
                onAdjustComments = viewModel::adminAdjustPostCommentsCount,
                onUpdatePostModeration = viewModel::adminUpdatePostModeration,
                onTogglePinnedPost = viewModel::adminTogglePinnedPost,
                onDeletePost = viewModel::deletePost,
                onBulkPostsAction = viewModel::adminBulkPostsAction,
                onResolveReport = viewModel::adminResolveReport,
                onDeleteReport = viewModel::adminDeleteReport,
                onClearResolvedReports = viewModel::adminClearResolvedReports,
                onEndGroupCall = viewModel::adminEndGroupVoiceCall,
                onUpdateGroupPassword = viewModel::updateGroupPassword,
                onClearGroupChat = viewModel::adminClearGroupChat,
                onDeleteGroup = viewModel::deleteGroup,
                onRecalculateCreatorStats = viewModel::adminRecalculateAllCreatorStats,
                onForceSyncAll = viewModel::adminForceSyncEverything,
                onWipeAllUsersVideos = viewModel::wipeAllUsersVideosAndData,
                onDismiss = { showAdminPanel = false }
            )
        }
    }
}

@Composable
private fun YouTubeTopAppBar(
    notificationCount: Int,
    isAdmin: Boolean = false,
    onOpenAdminPanel: () -> Unit = {},
    onNotificationsClick: () -> Unit,
    onSearchClick: () -> Unit
) {
    Surface(
        color = ObsidianSurface,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VesperBrandLogoMark(modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(9.dp))
                Text(
                    text = "Vesper",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = IvoryText,
                    modifier = Modifier.weight(1f)
                )

                if (isAdmin) {
                    IconButton(
                        onClick = onOpenAdminPanel,
                        modifier = Modifier.testTag("top_admin_panel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = "Super Admin Panel",
                            tint = YoutubeRed,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier.testTag("top_notifications_button")
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = IvoryText,
                            modifier = Modifier.size(24.dp)
                        )
                        if (notificationCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(YoutubeRed)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier.testTag("top_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search videos or creators",
                        tint = IvoryText,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            HorizontalDivider(color = GlassBorder, thickness = 0.6.dp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationsBottomSheet(
    posts: List<PostItem>,
    onOpenPost: (PostItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = IvoryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Notifications",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = IvoryText
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close notifications", tint = IvoryText)
                }
            }
            HorizontalDivider(color = GlassBorder)
            if (posts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No new uploads yet. Follow creators to see updates here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                ) {
                    items(posts, key = { "notif_${it.resolvedPostId}" }) { post ->
                        val thumbModel = rememberResolvedMediaModel(
                            post.resolvedThumbRef.ifBlank { if (post.resolvedMediaType != "video") post.resolvedMediaRef else "" },
                            defaultExt = "jpg"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPost(post) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VesperAvatar(
                                avatarUrl = post.userAvatarUrl,
                                fallbackName = post.userFullName.ifBlank { post.username },
                                size = 36.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${post.userFullName.ifBlank { post.username }} uploaded: ${post.resolvedTitle.ifBlank { "New post" }}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = IvoryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatRelativeAge((post.createdAt ?: post.timestamp)?.toDate()?.time),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black)
                            ) {
                                if (thumbModel != null) {
                                    AsyncImage(
                                        model = thumbModel,
                                        contentDescription = post.resolvedTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchMiniPlayerBar(
    post: PostItem,
    isPlayingLive: Boolean,
    isPaused: Boolean,
    isMuted: Boolean,
    initialPositionMs: Long,
    onPositionUpdate: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onExpand: () -> Unit,
    onClose: () -> Unit
) {
    val thumbModel = rememberResolvedMediaModel(post.resolvedThumbRef, defaultExt = "jpg")
    val isVideo = post.resolvedMediaType == "video"
    Surface(
        color = ObsidianSurface,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onExpand)
            .testTag("watch_mini_player_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = GlassBorder, thickness = 0.6.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .height(42.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (isVideo) {
                        VesperVideoPlayer(
                            videoUrl = post.resolvedMediaRef,
                            isActive = isPlayingLive,
                            keepPlayerAlive = isPlayingLive,
                            playerOwnerTag = "watch_${post.resolvedPostId}",
                            isMuted = isMuted,
                            showControls = false,
                            cropToFill = true,
                            allowBackgroundAudio = true,
                            externalPaused = isPaused,
                            initialPositionMs = initialPositionMs,
                            onPositionUpdate = onPositionUpdate,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (thumbModel != null) {
                        AsyncImage(
                            model = thumbModel,
                            contentDescription = post.resolvedTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (!isPlayingLive && thumbModel != null && isVideo) {
                        AsyncImage(
                            model = thumbModel,
                            contentDescription = post.resolvedTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.resolvedTitle.ifBlank { "Now Watching" },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${post.username}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_play_pause")
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = if (isPaused) "Play" else "Pause",
                        tint = IvoryText
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("mini_player_close")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close mini player", tint = MutedSilver)
                }
            }
        }
    }
}

@Composable
private fun LiveVoiceMiniBar(
    roomName: String,
    avatarUrl: String,
    participantCount: Int,
    isMuted: Boolean,
    speakingLevel: Float,
    onOpenLounge: () -> Unit,
    onToggleMute: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.55f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenLounge)
            .testTag("live_voice_mini_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVoiceOrb(
                avatarUrl = avatarUrl,
                fallbackName = roomName,
                speakingLevel = speakingLevel,
                isMuted = isMuted,
                size = 30.dp
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = roomName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "HD Voice • ${participantCount.coerceAtLeast(1)} active",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldSuccess
                )
            }
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("mini_bar_mute_button")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    contentDescription = if (isMuted) "Unmute microphone" else "Mute microphone",
                    tint = if (isMuted) RubyError else YoutubeRed,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onLeave,
                modifier = Modifier.testTag("mini_bar_leave_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CallEnd,
                    contentDescription = "Leave voice call",
                    tint = RubyError,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun VesperCompactBottomBar(
    currentRoute: String,
    isDarkMode: Boolean,
    isVoiceActive: Boolean,
    onNavigate: (String) -> Unit,
    onUploadClick: () -> Unit
) {
    val forceDarkBar = isDarkMode || currentRoute == ROUTE_REELS
    val barBg = if (currentRoute == ROUTE_REELS) Color(0xFF0F0F0F) else ObsidianSurface
    val dividerColor = if (forceDarkBar) Color.White.copy(alpha = 0.14f) else GlassBorder
    val plusBg = if (forceDarkBar) Color.White.copy(alpha = 0.14f) else ObsidianElevated
    val plusTint = if (forceDarkBar) Color.White else IvoryText

    val plusInteraction = remember { MutableInteractionSource() }
    val plusPressed by plusInteraction.collectIsPressedAsState()
    val plusScale by animateFloatAsState(
        targetValue = if (plusPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "plus_orb_scale"
    )

    Surface(
        color = barBg,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = dividerColor, thickness = 0.6.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomBarTab(
                    label = "Home",
                    selectedIcon = Icons.Filled.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    selected = currentRoute == ROUTE_FEED,
                    darkMode = forceDarkBar,
                    onClick = { onNavigate(ROUTE_FEED) },
                    testTag = "nav_feed"
                )
                BottomBarTab(
                    label = "Shorts",
                    selectedIcon = Icons.Filled.Movie,
                    unselectedIcon = Icons.Outlined.Movie,
                    selected = currentRoute == ROUTE_REELS,
                    darkMode = forceDarkBar,
                    onClick = { onNavigate(ROUTE_REELS) },
                    testTag = "nav_reels"
                )

                // Center '+' Upload Studio Pill Button
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .minimumInteractiveComponentSize()
                        .size(width = 46.dp, height = 34.dp)
                        .scale(plusScale)
                        .clip(RoundedCornerShape(17.dp))
                        .background(plusBg)
                        .clickable(
                            interactionSource = plusInteraction,
                            indication = null,
                            onClick = onUploadClick
                        )
                        .testTag("nav_upload_plus_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Open upload studio",
                        tint = plusTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                BottomBarTab(
                    label = "Lounge",
                    selectedIcon = Icons.Filled.Forum,
                    unselectedIcon = Icons.Outlined.Forum,
                    selected = currentRoute == ROUTE_LOUNGE,
                    badgeActive = isVoiceActive,
                    darkMode = forceDarkBar,
                    onClick = { onNavigate(ROUTE_LOUNGE) },
                    testTag = "nav_lounge"
                )
                BottomBarTab(
                    label = "Channel",
                    selectedIcon = Icons.Filled.Person,
                    unselectedIcon = Icons.Outlined.Person,
                    selected = currentRoute == ROUTE_PROFILE,
                    darkMode = forceDarkBar,
                    onClick = { onNavigate(ROUTE_PROFILE) },
                    testTag = "nav_profile"
                )
            }
        }
    }
}

@Composable
private fun RowScope.BottomBarTab(
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    selected: Boolean,
    badgeActive: Boolean = false,
    darkMode: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val activeTint = if (darkMode) Color.White else IvoryText
    val inactiveTint = if (darkMode) Color(0xFFAAAAAA) else MutedSilver
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tab_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = if (selected) activeTint else inactiveTint,
                modifier = Modifier.size(21.dp)
            )
            if (badgeActive) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(EmeraldSuccess)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) activeTint else inactiveTint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
private fun VesperNavigationRail(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onUploadClick: () -> Unit
) {
    NavigationRail(
        containerColor = ObsidianSurface,
        contentColor = IvoryText,
        header = {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ObsidianElevated)
                    .clickable(onClick = onUploadClick)
                    .testTag("rail_upload_plus_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Open upload studio",
                    tint = IvoryText
                )
            }
        }
    ) {
        val items = listOf(
            Triple(ROUTE_FEED, "Home", Icons.Outlined.Home),
            Triple(ROUTE_REELS, "Shorts", Icons.Outlined.Movie),
            Triple(ROUTE_LOUNGE, "Lounge", Icons.Outlined.Forum),
            Triple(ROUTE_PROFILE, "Channel", Icons.Outlined.Person)
        )
        items.forEach { (route, label, icon) ->
            NavigationRailItem(
                selected = currentRoute == route,
                onClick = { onNavigate(route) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = IvoryText,
                    selectedTextColor = IvoryText,
                    indicatorColor = ObsidianElevated,
                    unselectedIconColor = MutedSilver,
                    unselectedTextColor = MutedSilver
                )
            )
        }
    }
}
