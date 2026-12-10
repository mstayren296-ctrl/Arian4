package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.example.ui.auth.AuthScreen
import com.example.ui.components.AnimatedVoiceOrb
import com.example.ui.components.CloudSettingsDialog
import com.example.ui.feed.CommentsBottomSheet
import com.example.ui.feed.FeedScreen
import com.example.ui.feed.FullscreenStoryViewer
import com.example.ui.lounge.GroupLoungeScreen
import com.example.ui.permissions.PermissionsHubSheet
import com.example.ui.profile.ProfileScreen
import com.example.ui.reels.ReelsScreen
import com.example.ui.search.CreatorChannelDialog
import com.example.ui.search.SearchScreen
import com.example.ui.shop.AnimatedBagDrawerOverlay
import com.example.ui.shop.ShopScreen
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
private const val ROUTE_SHOP = "shop"
private const val ROUTE_PROFILE = "profile"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseBootstrap.ensureInitialized(this)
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
            VesperTheme {
                VesperRoot()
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
    val context = androidx.compose.ui.platform.LocalContext.current
    val settingsStore = remember(context) { VesperSettingsStore(context.applicationContext) }
    val googleWebClientId by settingsStore.googleWebClientIdFlow.collectAsStateWithLifecycle(initialValue = "")
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseBootstrap.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(
            authScope = scope,
            googleWebClientId = googleWebClientId,
            onSaveSettings = { clientId ->
                scope.launch {
                    settingsStore.saveGoogleWebClientId(clientId)
                }
            }
        )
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

@Composable
private fun VesperAuthenticatedShell(
    viewModel: VesperViewModel,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_FEED

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val allCreatorsState by viewModel.allCreatorsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val isRefreshingFeed by viewModel.isRefreshingFeed.collectAsStateWithLifecycle()
    val isLoadingMorePosts by viewModel.isLoadingMorePosts.collectAsStateWithLifecycle()
    val hasMorePosts by viewModel.hasMorePosts.collectAsStateWithLifecycle()
    val followingUserIds by viewModel.followingUserIds.collectAsStateWithLifecycle()
    val userPostsState by viewModel.userPostsState.collectAsStateWithLifecycle()
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val activeCommentPostId by viewModel.activeCommentPostId.collectAsStateWithLifecycle()
    val activeWatchPost by viewModel.activeWatchPost.collectAsStateWithLifecycle()
    val minimizedWatchPost by viewModel.minimizedWatchPost.collectAsStateWithLifecycle()
    val selectedCreatorChannel by viewModel.selectedCreatorChannel.collectAsStateWithLifecycle()
    val selectedCreatorPostsState by viewModel.selectedCreatorPostsState.collectAsStateWithLifecycle()

    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartCount by viewModel.cartTotalCount.collectAsStateWithLifecycle()
    val cartTotalPrice by viewModel.cartTotalPrice.collectAsStateWithLifecycle()
    val uploadStatus by viewModel.uploadStatus.collectAsStateWithLifecycle()
    val googleWebClientId by viewModel.googleWebClientId.collectAsStateWithLifecycle()
    val telegramBotToken by viewModel.telegramBotToken.collectAsStateWithLifecycle()
    val telegramChannelId by viewModel.telegramChannelId.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val isRefreshingGroups by viewModel.isRefreshingGroups.collectAsStateWithLifecycle()
    val selectedGroup by viewModel.selectedGroup.collectAsStateWithLifecycle()
    val groupMessagesState by viewModel.groupMessagesState.collectAsStateWithLifecycle()
    val activeVoiceGroupId by viewModel.activeVoiceGroupId.collectAsStateWithLifecycle()
    val voiceParticipants by viewModel.voiceParticipants.collectAsStateWithLifecycle()
    val isVoiceMuted by viewModel.isVoiceMuted.collectAsStateWithLifecycle()
    val isSpeakerOn by viewModel.isSpeakerOn.collectAsStateWithLifecycle()
    val localSpeakingLevel by viewModel.localSpeakingLevel.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val isRecordingVoiceNote by viewModel.isRecordingVoiceNote.collectAsStateWithLifecycle()

    var showUploadStudio by remember { mutableStateOf(false) }
    var uploadInitialType by remember { mutableStateOf(UploadTargetType.LONG_VIDEO) }
    var showBagDrawer by remember { mutableStateOf(false) }
    var showPermissionsSheet by remember { mutableStateOf(false) }
    var showSearchScreen by remember { mutableStateOf(false) }
    var showCloudSettings by remember { mutableStateOf(false) }
    var storyViewerStartIndex by remember { mutableStateOf<Int?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val openUpload: (UploadTargetType) -> Unit = { type ->
        viewModel.resetUploadStatus()
        uploadInitialType = type
        showUploadStudio = true
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(ROUTE_FEED) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val isExpanded = maxWidth >= 840.dp

        BackHandler(
            enabled = activeWatchPost != null ||
                selectedCreatorChannel != null ||
                showSearchScreen ||
                showCloudSettings ||
                activeCommentPostId != null ||
                showUploadStudio ||
                storyViewerStartIndex != null ||
                showBagDrawer ||
                showPermissionsSheet ||
                currentRoute != ROUTE_FEED
        ) {
            when {
                activeWatchPost != null -> viewModel.minimizeWatchPost()
                selectedCreatorChannel != null -> viewModel.closeCreatorChannel()
                showSearchScreen -> showSearchScreen = false
                showCloudSettings -> showCloudSettings = false
                activeCommentPostId != null -> viewModel.closeComments()
                showUploadStudio -> showUploadStudio = false
                storyViewerStartIndex != null -> storyViewerStartIndex = null
                showBagDrawer -> showBagDrawer = false
                showPermissionsSheet -> showPermissionsSheet = false
                currentRoute != ROUTE_FEED -> {
                    navController.navigate(ROUTE_FEED) {
                        popUpTo(ROUTE_FEED) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }

        Scaffold(
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                YouTubeTopAppBar(
                    cartCount = cartCount,
                    onSearchClick = { showSearchScreen = true },
                    onRefreshClick = {
                        when (currentRoute) {
                            ROUTE_LOUNGE -> viewModel.refreshGroups()
                            ROUTE_PROFILE -> viewModel.refreshProfileAndChannel()
                            else -> viewModel.refreshFeed()
                        }
                    },
                    onSettingsClick = { showCloudSettings = true },
                    onBagClick = { showBagDrawer = true }
                )
            },
            bottomBar = {
                if (!isExpanded) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val mini = minimizedWatchPost
                        if (mini != null && activeWatchPost == null) {
                            WatchMiniPlayerBar(
                                post = mini,
                                onExpand = { viewModel.openWatchPost(mini) },
                                onClose = { viewModel.closeWatchPost() }
                            )
                        }
                        VesperCompactBottomBar(
                            currentRoute = currentRoute,
                            isVoiceActive = activeVoiceGroupId != null,
                            onNavigate = navigateToTab,
                            onUploadClick = {
                                val defaultTarget = if (currentRoute == ROUTE_REELS) {
                                    UploadTargetType.SHORT_VIDEO
                                } else {
                                    UploadTargetType.LONG_VIDEO
                                }
                                openUpload(defaultTarget)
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
                        onUploadClick = { openUpload(UploadTargetType.LONG_VIDEO) }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    // Live Background Upload Progress Banner
                    UploadProgressBanner(
                        status = uploadStatus,
                        onDismiss = viewModel::resetUploadStatus
                    )

                    // Floating Live Voice Mini-Bar when in a call outside Lounge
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

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_FEED,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        composable(ROUTE_FEED) {
                            FeedScreen(
                                currentUser = userProfile,
                                currentUserId = viewModel.currentUserId,
                                storiesState = storiesState,
                                postsState = postsState,
                                isRefreshing = isRefreshingFeed,
                                isLoadingMorePosts = isLoadingMorePosts,
                                hasMorePosts = hasMorePosts,
                                followingUserIds = followingUserIds,
                                isMuted = isMuted,
                                onToggleMute = viewModel::toggleGlobalMute,
                                onLoadMorePosts = viewModel::loadMorePosts,
                                onRefreshFeed = viewModel::refreshFeed,
                                onPrebufferAround = viewModel::prebufferUpcomingVideos,
                                onToggleFollow = viewModel::toggleFollowUser,
                                onOpenUploadForStory = { openUpload(UploadTargetType.STORY_24H) },
                                onOpenUploadForPost = { openUpload(UploadTargetType.LONG_VIDEO) },
                                onOpenStoryViewer = { startIndex -> storyViewerStartIndex = startIndex },
                                onOpenWatchPost = { post ->
                                    if (post.isReel) {
                                        navigateToTab(ROUTE_REELS)
                                    } else {
                                        viewModel.openWatchPost(post)
                                    }
                                },
                                onOpenCreatorChannel = { post ->
                                    viewModel.openCreatorChannelById(
                                        creatorId = post.resolvedAuthorId,
                                        fallbackName = post.userFullName,
                                        fallbackUsername = post.username,
                                        fallbackAvatar = post.userAvatarUrl
                                    )
                                },
                                onLikePost = viewModel::toggleLike,
                                onOpenComments = { post -> viewModel.openCommentsForPost(post.resolvedPostId) },
                                onDeletePost = { post -> viewModel.deletePost(post.resolvedPostId) }
                            )
                        }
                        composable(ROUTE_REELS) {
                            ReelsScreen(
                                reelsState = reelsState,
                                currentUserId = viewModel.currentUserId,
                                hasMorePosts = hasMorePosts,
                                followingUserIds = followingUserIds,
                                isMuted = isMuted,
                                onToggleMute = viewModel::toggleGlobalMute,
                                onLoadMorePosts = viewModel::loadMorePosts,
                                onRefreshReels = viewModel::refreshFeed,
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
                                onLikeReel = viewModel::toggleLike,
                                onOpenComments = { post -> viewModel.openCommentsForPost(post.resolvedPostId) },
                                onDeleteReel = { post -> viewModel.deletePost(post.resolvedPostId) },
                                onOpenUploadReel = { openUpload(UploadTargetType.SHORT_VIDEO) }
                            )
                        }
                        composable(ROUTE_LOUNGE) {
                            GroupLoungeScreen(
                                currentUserId = viewModel.currentUserId,
                                groupsState = groupsState,
                                isRefreshingGroups = isRefreshingGroups,
                                selectedGroup = selectedGroup,
                                messagesState = groupMessagesState,
                                activeVoiceGroupId = activeVoiceGroupId,
                                voiceParticipants = voiceParticipants,
                                isVoiceMuted = isVoiceMuted,
                                isSpeakerOn = isSpeakerOn,
                                localSpeakingLevel = localSpeakingLevel,
                                voiceError = voiceError,
                                isRecordingVoiceNote = isRecordingVoiceNote,
                                onRefreshGroups = viewModel::refreshGroups,
                                onClearVoiceError = viewModel::clearVoiceError,
                                onOpenGroup = viewModel::openGroupRoom,
                                onCloseGroup = viewModel::closeGroupRoom,
                                onCreateGroup = viewModel::createGroup,
                                onSendGroupText = viewModel::sendGroupText,
                                onDeleteGroupMessage = viewModel::deleteGroupMessage,
                                onStartVoiceNote = viewModel::startVoiceNoteRecording,
                                onStopAndSendVoiceNote = viewModel::stopAndSendVoiceNote,
                                onCancelVoiceNote = viewModel::cancelVoiceNoteRecording,
                                onJoinVoiceRoom = viewModel::joinVoiceRoom,
                                onToggleVoiceMute = viewModel::toggleVoiceMute,
                                onToggleVoiceSpeaker = viewModel::toggleVoiceSpeaker,
                                onLeaveVoiceRoom = viewModel::leaveVoiceRoom
                            )
                        }
                        composable(ROUTE_SHOP) {
                            ShopScreen(
                                productsState = productsState,
                                cartCount = cartCount,
                                onAddToCart = viewModel::addToCart,
                                onOpenCartDrawer = { showBagDrawer = true },
                                onOpenUploadProduct = { openUpload(UploadTargetType.SHOP_PRODUCT) }
                            )
                        }
                        composable(ROUTE_PROFILE) {
                            val myDirectPosts = (userPostsState as? UiState.Success)?.data
                            val fallbackMyPosts = (postsState as? UiState.Success)?.data
                                ?.filter { it.resolvedAuthorId == viewModel.currentUserId }
                                .orEmpty()
                            val myPosts = (myDirectPosts ?: fallbackMyPosts).ifEmpty { fallbackMyPosts }
                            ProfileScreen(
                                userProfile = userProfile,
                                userPosts = myPosts,
                                ordersState = ordersState,
                                currentUserId = viewModel.currentUserId,
                                followingUserIds = followingUserIds,
                                googleWebClientId = googleWebClientId,
                                telegramBotToken = telegramBotToken,
                                telegramChannelId = telegramChannelId,
                                onSaveSettings = viewModel::saveSettings,
                                onTestTelegram = viewModel::testTelegramConnection,
                                onUpdateProfile = viewModel::updateProfile,
                                onToggleFollow = viewModel::toggleFollowUser,
                                onFetchUsers = viewModel::fetchUsersByIds,
                                onOpenCreator = viewModel::openCreatorChannel,
                                onRefreshProfile = viewModel::refreshProfileAndChannel,
                                onOpenPermissions = { showPermissionsSheet = true },
                                onOpenUpload = { openUpload(UploadTargetType.LONG_VIDEO) },
                                onOpenWatchPost = viewModel::openWatchPost,
                                onDeletePost = viewModel::deletePost,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }

        // Fullscreen YouTube Watch Video Screen
        val watchPost = activeWatchPost
        if (watchPost != null) {
            val allLoaded = (postsState as? UiState.Success)?.data.orEmpty()
            val related = remember(allLoaded, watchPost.resolvedPostId) {
                allLoaded.filter {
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
                isMuted = isMuted,
                onToggleMute = viewModel::toggleGlobalMute,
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
                onSendComment = { text, mediaUri, mediaType ->
                    viewModel.sendComment(watchPost.resolvedPostId, text, mediaUri, mediaType) {}
                },
                onDeleteComment = { comment ->
                    viewModel.deleteComment(watchPost.resolvedPostId, comment)
                },
                onSelectRelatedVideo = viewModel::openWatchPost,
                onWatchMinuteTick = { mins -> viewModel.recordWatchMinutes(watchPost, mins) },
                onDeletePost = { p -> viewModel.deletePost(p.resolvedPostId) },
                onMinimize = viewModel::minimizeWatchPost,
                onClose = viewModel::closeWatchPost
            )
        }

        // Fullscreen Search Screen (Videos & Users)
        if (showSearchScreen) {
            SearchScreen(
                postsState = postsState,
                creatorsState = allCreatorsState,
                currentUserId = viewModel.currentUserId,
                followingUserIds = followingUserIds,
                onToggleFollow = viewModel::toggleFollowUser,
                onSelectVideo = { post ->
                    showSearchScreen = false
                    if (post.isReel) {
                        navigateToTab(ROUTE_REELS)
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

        // Creator Channel Profile Modal
        val creatorChannel = selectedCreatorChannel
        if (creatorChannel != null) {
            CreatorChannelDialog(
                creator = creatorChannel,
                postsState = selectedCreatorPostsState,
                currentUserId = viewModel.currentUserId,
                followingUserIds = followingUserIds,
                onToggleFollow = viewModel::toggleFollowUser,
                onSelectVideo = { post ->
                    if (post.isReel) {
                        navigateToTab(ROUTE_REELS)
                    } else {
                        viewModel.openWatchPost(post)
                    }
                },
                onSelectCreator = viewModel::openCreatorChannel,
                onFetchUsers = viewModel::fetchUsersByIds,
                onRefreshChannel = viewModel::refreshProfileAndChannel,
                onDismiss = viewModel::closeCreatorChannel
            )
        }

        // App Settings, Telegram Cloud & Monetization Modal
        if (showCloudSettings) {
            CloudSettingsDialog(
                currentWebClientId = googleWebClientId,
                currentBotToken = telegramBotToken,
                currentChannelId = telegramChannelId,
                followersCount = userProfile?.resolvedFollowersCount ?: 0L,
                watchTimeMinutes = userProfile?.watchTimeMinutes ?: 0L,
                showMonetizationSection = true,
                onTestTelegram = viewModel::testTelegramConnection,
                onDismiss = { showCloudSettings = false },
                onSave = { clientId, botToken, channelId ->
                    viewModel.saveSettings(clientId, botToken, channelId)
                    showCloudSettings = false
                }
            )
        }

        // Fullscreen 24h Story Viewer
        val activeStories = (storiesState as? UiState.Success)?.data.orEmpty()
        val viewerIdx = storyViewerStartIndex
        if (viewerIdx != null && activeStories.isNotEmpty()) {
            FullscreenStoryViewer(
                stories = activeStories,
                initialIndex = viewerIdx,
                onStoryViewed = viewModel::markStoryViewed,
                onDismiss = { storyViewerStartIndex = null }
            )
        }

        // Slide-up Real-Time Comment Drawer (with Photo / GIF / Video attachments)
        val commentTargetId = activeCommentPostId
        if (!commentTargetId.isNullOrBlank()) {
            val targetAuthorId = (postsState as? UiState.Success)?.data
                ?.firstOrNull { it.resolvedPostId == commentTargetId }?.resolvedAuthorId
                ?: (userPostsState as? UiState.Success)?.data
                    ?.firstOrNull { it.resolvedPostId == commentTargetId }?.resolvedAuthorId
                ?: (selectedCreatorPostsState as? UiState.Success)?.data
                    ?.firstOrNull { it.resolvedPostId == commentTargetId }?.resolvedAuthorId
                ?: ""
            CommentsBottomSheet(
                commentsState = commentsState,
                currentUserId = viewModel.currentUserId,
                postAuthorId = targetAuthorId,
                onDeleteComment = { comment ->
                    viewModel.deleteComment(commentTargetId, comment)
                },
                onDismiss = viewModel::closeComments,
                onSendComment = { text, mediaUri, mediaType, onResult ->
                    viewModel.sendComment(commentTargetId, text, mediaUri, mediaType, onResult)
                }
            )
        }

        // Real Upload Studio Modal ('+' button)
        if (showUploadStudio) {
            UploadStudioModal(
                initialTargetType = uploadInitialType,
                uploadStatus = uploadStatus,
                onInspectVideo = viewModel::inspectSelectedVideo,
                onDismiss = { showUploadStudio = false },
                onResetStatus = viewModel::resetUploadStatus,
                onPublish = viewModel::uploadAndPublish
            )
        }

        // Animated Slide-Out Shopping Bag Drawer
        AnimatedBagDrawerOverlay(
            visible = showBagDrawer,
            cartItems = cartItems,
            totalPrice = cartTotalPrice,
            onDismiss = { showBagDrawer = false },
            onUpdateQuantity = viewModel::updateCartQuantity,
            onPlaceOrder = viewModel::checkoutBag
        )

        // Permissions Hub Sheet
        if (showPermissionsSheet) {
            PermissionsHubSheet(
                isFirstLaunchPrompt = false,
                onDismiss = { showPermissionsSheet = false }
            )
        }
    }
}

@Composable
private fun YouTubeTopAppBar(
    cartCount: Int,
    onSearchClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onBagClick: () -> Unit
) {
    Surface(
        color = Color.White,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Brand Mark (YouTube-inspired Red Play Badge + Vesper)
                Surface(
                    color = YoutubeRed,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(width = 32.dp, height = 22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Vesper",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = IvoryText,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier.size(40.dp).testTag("top_search_button")
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search videos or users", tint = IvoryText)
                }
                IconButton(
                    onClick = onRefreshClick,
                    modifier = Modifier.size(40.dp).testTag("top_refresh_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh feed", tint = IvoryText)
                }
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.size(40.dp).testTag("top_settings_button")
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings and Monetization", tint = IvoryText)
                }
                IconButton(
                    onClick = onBagClick,
                    modifier = Modifier.size(40.dp).testTag("top_bag_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (cartCount > 0) {
                                Badge(containerColor = YoutubeRed, contentColor = Color.White) {
                                    Text(cartCount.toString())
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.ShoppingBag, contentDescription = "Atelier bag", tint = IvoryText)
                    }
                }
            }
            HorizontalDivider(color = GlassBorder, thickness = 0.6.dp)
        }
    }
}

@Composable
private fun UploadProgressBanner(
    status: UploadStatus,
    onDismiss: () -> Unit
) {
    when (status) {
        is UploadStatus.Idle -> Unit
        is UploadStatus.CompressingMedia -> {
            Surface(
                color = ObsidianElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(
                        text = status.detail.ifBlank { "Optimizing video..." },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { status.progress.coerceIn(0f, 1f) },
                        color = YoutubeRed,
                        trackColor = Color.White,
                        modifier = Modifier.fillMaxWidth().height(4.dp)
                    )
                }
            }
        }
        is UploadStatus.UploadingMedia -> {
            Surface(
                color = ObsidianElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(
                        text = status.detail.ifBlank { "Uploading to Telegram Cloud..." },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { status.progress.coerceIn(0f, 1f) },
                        color = EmeraldSuccess,
                        trackColor = Color.White,
                        modifier = Modifier.fillMaxWidth().height(4.dp)
                    )
                }
            }
        }
        is UploadStatus.PublishingToCloud -> {
            Surface(
                color = ObsidianElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(
                        text = "Publishing to Feed...",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = IvoryText
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        color = YoutubeRed,
                        trackColor = Color.White,
                        modifier = Modifier.fillMaxWidth().height(4.dp)
                    )
                }
            }
        }
        is UploadStatus.Success -> {
            Surface(
                color = EmeraldSuccess.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = status.message,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismiss) {
                        Text("OK", color = EmeraldSuccess)
                    }
                }
            }
        }
        is UploadStatus.Error -> {
            Surface(
                color = RubyError.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = status.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = RubyError,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Dismiss", color = RubyError)
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchMiniPlayerBar(
    post: PostItem,
    onExpand: () -> Unit,
    onClose: () -> Unit
) {
    val thumbModel = rememberResolvedMediaModel(post.resolvedThumbRef, defaultExt = "jpg")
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
                        .height(40.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumbModel != null) {
                        AsyncImage(
                            model = thumbModel,
                            contentDescription = post.resolvedTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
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
                IconButton(onClick = onExpand) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Resume video", tint = YoutubeRed)
                }
                IconButton(onClick = onClose) {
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
        shape = RoundedCornerShape(16.dp),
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
                size = 32.dp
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
                modifier = Modifier.size(36.dp).testTag("mini_bar_mute_button")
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
                modifier = Modifier.size(36.dp).testTag("mini_bar_leave_button")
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
    isVoiceActive: Boolean,
    onNavigate: (String) -> Unit,
    onUploadClick: () -> Unit
) {
    val plusInteraction = remember { MutableInteractionSource() }
    val plusPressed by plusInteraction.collectIsPressedAsState()
    val plusScale by animateFloatAsState(
        targetValue = if (plusPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "plus_orb_scale"
    )

    Surface(
        color = Color.White,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = GlassBorder, thickness = 0.6.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomBarTab(
                    label = "Home",
                    selectedIcon = Icons.Filled.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    selected = currentRoute == ROUTE_FEED,
                    onClick = { onNavigate(ROUTE_FEED) },
                    testTag = "nav_feed"
                )
                BottomBarTab(
                    label = "Shorts",
                    selectedIcon = Icons.Filled.Movie,
                    unselectedIcon = Icons.Outlined.Movie,
                    selected = currentRoute == ROUTE_REELS,
                    onClick = { onNavigate(ROUTE_REELS) },
                    testTag = "nav_reels"
                )
                BottomBarTab(
                    label = "Lounge",
                    selectedIcon = Icons.Filled.Forum,
                    unselectedIcon = Icons.Outlined.Forum,
                    selected = currentRoute == ROUTE_LOUNGE,
                    badgeActive = isVoiceActive,
                    onClick = { onNavigate(ROUTE_LOUNGE) },
                    testTag = "nav_lounge"
                )

                // Center '+' Upload Studio Button
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(38.dp)
                        .scale(plusScale)
                        .clip(CircleShape)
                        .background(YoutubeRed)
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
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                BottomBarTab(
                    label = "Shop",
                    selectedIcon = Icons.Filled.Storefront,
                    unselectedIcon = Icons.Outlined.Storefront,
                    selected = currentRoute == ROUTE_SHOP,
                    onClick = { onNavigate(ROUTE_SHOP) },
                    testTag = "nav_shop"
                )
                BottomBarTab(
                    label = "Channel",
                    selectedIcon = Icons.Filled.Person,
                    unselectedIcon = Icons.Outlined.Person,
                    selected = currentRoute == ROUTE_PROFILE,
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
    onClick: () -> Unit,
    testTag: String
) {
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
                tint = if (selected) YoutubeRed else MutedSilver,
                modifier = Modifier.size(20.dp)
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
            color = if (selected) YoutubeRed else MutedSilver,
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
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(YoutubeRed)
                    .clickable(onClick = onUploadClick)
                    .testTag("rail_upload_plus_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Open upload studio",
                    tint = Color.White
                )
            }
        }
    ) {
        val items = listOf(
            Triple(ROUTE_FEED, "Home", Icons.Outlined.Home),
            Triple(ROUTE_REELS, "Shorts", Icons.Outlined.Movie),
            Triple(ROUTE_LOUNGE, "Lounge", Icons.Outlined.Forum),
            Triple(ROUTE_SHOP, "Shop", Icons.Outlined.Storefront),
            Triple(ROUTE_PROFILE, "Channel", Icons.Outlined.Person)
        )
        items.forEach { (route, label, icon) ->
            NavigationRailItem(
                selected = currentRoute == route,
                onClick = { onNavigate(route) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = YoutubeRed,
                    selectedTextColor = YoutubeRed,
                    indicatorColor = ObsidianElevated,
                    unselectedIconColor = MutedSilver,
                    unselectedTextColor = MutedSilver
                )
            )
        }
    }
}
