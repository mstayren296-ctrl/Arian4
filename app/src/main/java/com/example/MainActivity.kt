package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.audio.GroupVoiceEngine
import com.example.data.CloudinaryUploader
import com.example.data.FirebaseBootstrap
import com.example.data.UiState
import com.example.data.VesperRepository
import com.example.data.VesperSettingsStore
import com.example.media.VideoCompressionEngine
import com.example.ui.UploadTargetType
import com.example.ui.VesperViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.components.AnimatedVoiceOrb
import com.example.ui.feed.CommentsBottomSheet
import com.example.ui.feed.FeedScreen
import com.example.ui.feed.FullscreenStoryViewer
import com.example.ui.lounge.GroupLoungeScreen
import com.example.ui.permissions.PermissionsHubSheet
import com.example.ui.permissions.hasPendingRuntimePermissions
import com.example.ui.profile.ProfileScreen
import com.example.ui.reels.ReelsScreen
import com.example.ui.shop.AnimatedBagDrawerOverlay
import com.example.ui.shop.ShopScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.IridescentViolet
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LuxuryGradientBrush
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseSilk
import com.example.ui.theme.RubyError
import com.example.ui.theme.VesperTheme
import com.example.ui.upload.UploadStudioModal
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
            statusBarStyle = SystemBarStyle.dark(ObsidianVoid.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianVoid.toArgb())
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
    val context = LocalContext.current
    val settingsStore = remember(context) { VesperSettingsStore(context.applicationContext) }
    val uploadPreset by settingsStore.uploadPresetFlow.collectAsStateWithLifecycle(
        initialValue = VesperSettingsStore.DEFAULT_UPLOAD_PRESET
    )
    val cloudinaryApiKey by settingsStore.cloudinaryApiKeyFlow.collectAsStateWithLifecycle(
        initialValue = ""
    )
    val cloudinaryApiSecret by settingsStore.cloudinaryApiSecretFlow.collectAsStateWithLifecycle(
        initialValue = ""
    )
    val googleWebClientId by settingsStore.googleWebClientIdFlow.collectAsStateWithLifecycle(
        initialValue = ""
    )
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseBootstrap.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(
            authScope = scope,
            uploadPreset = uploadPreset,
            cloudinaryApiKey = cloudinaryApiKey,
            cloudinaryApiSecret = cloudinaryApiSecret,
            googleWebClientId = googleWebClientId,
            onSaveSettings = { preset, apiKey, apiSecret, clientId ->
                scope.launch {
                    settingsStore.saveUploadPreset(preset)
                    settingsStore.saveCloudinaryCredentials(apiKey, apiSecret)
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
                            uploader = CloudinaryUploader(app),
                            compressor = VideoCompressionEngine(app),
                            settingsStore = VesperSettingsStore(app),
                            voiceEngine = GroupVoiceEngine(app),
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
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_FEED

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val userPostsState by viewModel.userPostsState.collectAsStateWithLifecycle()
    val reelsState by viewModel.reelsState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val activeCommentPostId by viewModel.activeCommentPostId.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartCount by viewModel.cartTotalCount.collectAsStateWithLifecycle()
    val cartTotalPrice by viewModel.cartTotalPrice.collectAsStateWithLifecycle()
    val uploadStatus by viewModel.uploadStatus.collectAsStateWithLifecycle()
    val uploadPreset by viewModel.uploadPreset.collectAsStateWithLifecycle()
    val cloudinaryApiKey by viewModel.cloudinaryApiKey.collectAsStateWithLifecycle()
    val cloudinaryApiSecret by viewModel.cloudinaryApiSecret.collectAsStateWithLifecycle()
    val googleWebClientId by viewModel.googleWebClientId.collectAsStateWithLifecycle()
    val hasPromptedPermissions by viewModel.hasPromptedPermissions.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val selectedGroup by viewModel.selectedGroup.collectAsStateWithLifecycle()
    val groupMessagesState by viewModel.groupMessagesState.collectAsStateWithLifecycle()
    val activeVoiceGroupId by viewModel.activeVoiceGroupId.collectAsStateWithLifecycle()
    val voiceParticipants by viewModel.voiceParticipants.collectAsStateWithLifecycle()
    val isVoiceMuted by viewModel.isVoiceMuted.collectAsStateWithLifecycle()
    val isSpeakerOn by viewModel.isSpeakerOn.collectAsStateWithLifecycle()
    val localSpeakingLevel by viewModel.localSpeakingLevel.collectAsStateWithLifecycle()
    val isRecordingVoiceNote by viewModel.isRecordingVoiceNote.collectAsStateWithLifecycle()

    var showUploadStudio by remember { mutableStateOf(false) }
    var uploadInitialType by remember { mutableStateOf(UploadTargetType.POST_OR_REEL) }
    var showBagDrawer by remember { mutableStateOf(false) }
    var showPermissionsSheet by remember { mutableStateOf(false) }
    var isFirstLaunchPermPrompt by remember { mutableStateOf(false) }
    var storyViewerStartIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(hasPromptedPermissions) {
        if (!hasPromptedPermissions && hasPendingRuntimePermissions(context)) {
            isFirstLaunchPermPrompt = true
            showPermissionsSheet = true
            viewModel.markPermissionsPrompted()
        }
    }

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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (isExpanded) 16.dp else 92.dp)
                )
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
                        onNavigate = { route ->
                            navController.navigate(route) {
                                popUpTo(ROUTE_FEED) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onUploadClick = { openUpload(UploadTargetType.POST_OR_REEL) }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_FEED,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_FEED) {
                            FeedScreen(
                                currentUser = userProfile,
                                currentUserId = viewModel.currentUserId,
                                storiesState = storiesState,
                                postsState = postsState,
                                cartCount = cartCount,
                                isMuted = isMuted,
                                onToggleMute = viewModel::toggleGlobalMute,
                                onOpenUploadForStory = { openUpload(UploadTargetType.STORY_24H) },
                                onOpenUploadForPost = { openUpload(UploadTargetType.POST_OR_REEL) },
                                onOpenCartDrawer = { showBagDrawer = true },
                                onOpenStoryViewer = { startIndex -> storyViewerStartIndex = startIndex },
                                onLikePost = viewModel::toggleLike,
                                onOpenComments = { post -> viewModel.openCommentsForPost(post.id) },
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                        }
                        composable(ROUTE_REELS) {
                            ReelsScreen(
                                reelsState = reelsState,
                                currentUserId = viewModel.currentUserId,
                                isMuted = isMuted,
                                onToggleMute = viewModel::toggleGlobalMute,
                                onLikeReel = viewModel::toggleLike,
                                onOpenComments = { post -> viewModel.openCommentsForPost(post.id) },
                                onOpenUploadReel = { openUpload(UploadTargetType.POST_OR_REEL) }
                            )
                        }
                        composable(ROUTE_LOUNGE) {
                            GroupLoungeScreen(
                                currentUserId = viewModel.currentUserId,
                                groupsState = groupsState,
                                selectedGroup = selectedGroup,
                                messagesState = groupMessagesState,
                                activeVoiceGroupId = activeVoiceGroupId,
                                voiceParticipants = voiceParticipants,
                                isVoiceMuted = isVoiceMuted,
                                isSpeakerOn = isSpeakerOn,
                                localSpeakingLevel = localSpeakingLevel,
                                isRecordingVoiceNote = isRecordingVoiceNote,
                                onOpenGroup = viewModel::openGroupRoom,
                                onCloseGroup = viewModel::closeGroupRoom,
                                onCreateGroup = viewModel::createGroup,
                                onSendGroupText = viewModel::sendGroupText,
                                onStartVoiceNote = viewModel::startVoiceNoteRecording,
                                onStopAndSendVoiceNote = viewModel::stopAndSendVoiceNote,
                                onCancelVoiceNote = viewModel::cancelVoiceNoteRecording,
                                onJoinVoiceRoom = viewModel::joinVoiceRoom,
                                onToggleVoiceMute = viewModel::toggleVoiceMute,
                                onToggleVoiceSpeaker = viewModel::toggleVoiceSpeaker,
                                onLeaveVoiceRoom = viewModel::leaveVoiceRoom,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                        }
                        composable(ROUTE_SHOP) {
                            ShopScreen(
                                productsState = productsState,
                                cartCount = cartCount,
                                onAddToCart = viewModel::addToCart,
                                onOpenCartDrawer = { showBagDrawer = true },
                                onOpenUploadProduct = { openUpload(UploadTargetType.SHOP_PRODUCT) },
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                        }
                        composable(ROUTE_PROFILE) {
                            val myDirectPosts = (userPostsState as? UiState.Success)?.data
                            val fallbackMyPosts = (postsState as? UiState.Success)?.data
                                ?.filter { it.userId == viewModel.currentUserId }
                                .orEmpty()
                            val myPosts = (myDirectPosts ?: fallbackMyPosts).ifEmpty { fallbackMyPosts }
                            ProfileScreen(
                                userProfile = userProfile,
                                userPosts = myPosts,
                                ordersState = ordersState,
                                uploadPreset = uploadPreset,
                                cloudinaryApiKey = cloudinaryApiKey,
                                cloudinaryApiSecret = cloudinaryApiSecret,
                                googleWebClientId = googleWebClientId,
                                onSaveSettings = viewModel::saveSettings,
                                onUpdateProfile = viewModel::updateProfile,
                                onOpenPermissions = {
                                    isFirstLaunchPermPrompt = false
                                    showPermissionsSheet = true
                                },
                                onOpenUpload = { openUpload(UploadTargetType.POST_OR_REEL) },
                                onDeletePost = viewModel::deletePost,
                                onSignOut = onSignOut,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                        }
                    }

                    // Floating Live Voice Mini-Bar when in a call outside Lounge
                    val activeGroupName = remember(activeVoiceGroupId, groupsState) {
                        (groupsState as? UiState.Success)?.data
                            ?.firstOrNull { it.id == activeVoiceGroupId }?.name ?: "Live Voice Lounge"
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeVoiceGroupId != null && currentRoute != ROUTE_LOUNGE,
                        enter = fadeIn() + slideInVertically { -it },
                        exit = fadeOut() + slideOutVertically { -it },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        LiveVoiceMiniBar(
                            roomName = activeGroupName,
                            avatarUrl = userProfile?.avatarUrl.orEmpty(),
                            participantCount = voiceParticipants.size,
                            isMuted = isVoiceMuted,
                            speakingLevel = localSpeakingLevel,
                            onOpenLounge = {
                                val targetRoom = (groupsState as? UiState.Success)?.data
                                    ?.firstOrNull { it.id == activeVoiceGroupId }
                                if (targetRoom != null) {
                                    viewModel.openGroupRoom(targetRoom)
                                }
                                navController.navigate(ROUTE_LOUNGE) {
                                    popUpTo(ROUTE_FEED) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onToggleMute = viewModel::toggleVoiceMute,
                            onLeave = viewModel::leaveVoiceRoom
                        )
                    }

                    if (!isExpanded) {
                        FloatingGlassBottomBar(
                            currentRoute = currentRoute,
                            isVoiceActive = activeVoiceGroupId != null,
                            onNavigate = { route ->
                                navController.navigate(route) {
                                    popUpTo(ROUTE_FEED) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onUploadClick = { openUpload(UploadTargetType.POST_OR_REEL) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    }
                }
            }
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

        // Slide-up Real-Time Comment Drawer
        val commentTargetId = activeCommentPostId
        if (!commentTargetId.isNullOrBlank()) {
            CommentsBottomSheet(
                commentsState = commentsState,
                onDismiss = viewModel::closeComments,
                onSendComment = { text, onResult -> viewModel.sendComment(commentTargetId, text, onResult) }
            )
        }

        // Real Upload Studio Modal ('+' button)
        if (showUploadStudio) {
            UploadStudioModal(
                initialTargetType = uploadInitialType,
                currentPreset = uploadPreset,
                currentApiKey = cloudinaryApiKey,
                currentApiSecret = cloudinaryApiSecret,
                uploadStatus = uploadStatus,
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

        // 8-Permission Guard Sheet (first launch + Profile access)
        if (showPermissionsSheet) {
            PermissionsHubSheet(
                isFirstLaunchPrompt = isFirstLaunchPermPrompt,
                onDismiss = {
                    showPermissionsSheet = false
                    isFirstLaunchPermPrompt = false
                }
            )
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
    onLeave: () -> Unit
) {
    Surface(
        color = ObsidianSurface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    EmeraldSuccess.copy(alpha = 0.65f),
                    ChampagneGold.copy(alpha = 0.55f)
                )
            )
        ),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenLounge)
            .testTag("live_voice_mini_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVoiceOrb(
                avatarUrl = avatarUrl,
                fallbackName = roomName,
                speakingLevel = speakingLevel,
                isMuted = isMuted,
                size = 34.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = roomName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "HD Voice • ${participantCount.coerceAtLeast(1)} in room",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldSuccess
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ObsidianElevated)
                    .border(
                        1.dp,
                        if (isMuted) RubyError.copy(alpha = 0.6f) else ChampagneGold.copy(alpha = 0.55f),
                        CircleShape
                    )
                    .clickable(onClick = onToggleMute)
                    .testTag("mini_bar_mute_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    contentDescription = if (isMuted) "Unmute microphone" else "Mute microphone",
                    tint = if (isMuted) RubyError else ChampagneGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(RubyError.copy(alpha = 0.18f))
                    .border(1.dp, RubyError.copy(alpha = 0.5f), CircleShape)
                    .clickable(onClick = onLeave)
                    .testTag("mini_bar_leave_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CallEnd,
                    contentDescription = "Leave voice call",
                    tint = RubyError,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun FloatingGlassBottomBar(
    currentRoute: String,
    isVoiceActive: Boolean,
    onNavigate: (String) -> Unit,
    onUploadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val plusInteraction = remember { MutableInteractionSource() }
    val plusPressed by plusInteraction.collectIsPressedAsState()
    val plusScale by animateFloatAsState(
        targetValue = if (plusPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "plus_orb_scale"
    )
    val infinite = rememberInfiniteTransition(label = "plus_glow")
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "plus_glow_alpha"
    )

    Surface(
        color = GlassSurface,
        shape = RoundedCornerShape(30.dp),
        border = BorderStroke(
            1.15.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.28f),
                    ChampagneGold.copy(alpha = 0.38f),
                    RoseSilk.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.14f)
                )
            )
        ),
        shadowElevation = 14.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(70.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomBarTab(
                label = "Feed",
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                selected = currentRoute == ROUTE_FEED,
                onClick = { onNavigate(ROUTE_FEED) },
                testTag = "nav_feed"
            )
            BottomBarTab(
                label = "Reels",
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

            // Center '+' Upload Studio Glowing Orb
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(52.dp)
                    .scale(plusScale)
                    .drawBehind {
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                listOf(
                                    ChampagneGold.copy(alpha = glowAlpha),
                                    RoseSilk.copy(alpha = glowAlpha * 0.6f),
                                    Color.Transparent
                                )
                            ),
                            topLeft = Offset(-5.dp.toPx(), -5.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(
                                width = size.width + 10.dp.toPx(),
                                height = size.height + 10.dp.toPx()
                            ),
                            cornerRadius = CornerRadius(30.dp.toPx(), 30.dp.toPx())
                        )
                    }
                    .clip(CircleShape)
                    .background(LuxuryGradientBrush)
                    .border(
                        1.5.dp,
                        Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.85f), ChampagneGold)
                        ),
                        CircleShape
                    )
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
                    tint = ObsidianVoid,
                    modifier = Modifier.size(27.dp)
                )
            }

            BottomBarTab(
                label = "Atelier",
                selectedIcon = Icons.Filled.Storefront,
                unselectedIcon = Icons.Outlined.Storefront,
                selected = currentRoute == ROUTE_SHOP,
                onClick = { onNavigate(ROUTE_SHOP) },
                testTag = "nav_shop"
            )
            BottomBarTab(
                label = "Profile",
                selectedIcon = Icons.Filled.Person,
                unselectedIcon = Icons.Outlined.Person,
                selected = currentRoute == ROUTE_PROFILE,
                onClick = { onNavigate(ROUTE_PROFILE) },
                testTag = "nav_profile"
            )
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
            .height(54.dp)
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) {
                    Brush.verticalGradient(
                        listOf(
                            ChampagneGold.copy(alpha = 0.16f),
                            RoseSilk.copy(alpha = 0.08f)
                        )
                    )
                } else {
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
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
                tint = if (selected) ChampagneGold else MutedSilver,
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
            color = if (selected) ChampagneGold else MutedSilver,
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
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(LuxuryGradientBrush)
                    .clickable(onClick = onUploadClick)
                    .testTag("rail_upload_plus_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Open upload studio",
                    tint = ObsidianVoid
                )
            }
        }
    ) {
        val items = listOf(
            Triple(ROUTE_FEED, "Feed", Icons.Outlined.Home),
            Triple(ROUTE_REELS, "Reels", Icons.Outlined.Movie),
            Triple(ROUTE_LOUNGE, "Lounge", Icons.Outlined.Forum),
            Triple(ROUTE_SHOP, "Atelier", Icons.Outlined.Storefront),
            Triple(ROUTE_PROFILE, "Profile", Icons.Outlined.Person)
        )
        items.forEach { (route, label, icon) ->
            NavigationRailItem(
                selected = currentRoute == route,
                onClick = { onNavigate(route) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = ChampagneGold,
                    selectedTextColor = ChampagneGold,
                    indicatorColor = ObsidianElevated,
                    unselectedIconColor = MutedSilver,
                    unselectedTextColor = MutedSilver
                )
            )
        }
    }
}
