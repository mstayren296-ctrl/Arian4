package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.CloudinaryUploader
import com.example.data.FirebaseBootstrap
import com.example.data.UiState
import com.example.data.VesperRepository
import com.example.data.VesperSettingsStore
import com.example.ui.UploadTargetType
import com.example.ui.VesperViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.feed.CommentsBottomSheet
import com.example.ui.feed.FeedScreen
import com.example.ui.feed.FullscreenStoryViewer
import com.example.ui.profile.ProfileScreen
import com.example.ui.reels.ReelsScreen
import com.example.ui.shop.AnimatedBagDrawerOverlay
import com.example.ui.shop.ShopScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LuxuryGradientBrush
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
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
            googleWebClientId = googleWebClientId,
            onSaveSettings = { preset, clientId ->
                scope.launch {
                    settingsStore.saveUploadPreset(preset)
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
                            settingsStore = VesperSettingsStore(app),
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
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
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
    val googleWebClientId by viewModel.googleWebClientId.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var showUploadStudio by remember { mutableStateOf(false) }
    var uploadInitialType by remember { mutableStateOf(UploadTargetType.POST_OR_REEL) }
    var showBagDrawer by remember { mutableStateOf(false) }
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
                            val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
                            val myPosts = allPosts.filter { it.userId == viewModel.currentUserId }
                            ProfileScreen(
                                userProfile = userProfile,
                                userPosts = myPosts,
                                ordersState = ordersState,
                                uploadPreset = uploadPreset,
                                googleWebClientId = googleWebClientId,
                                onSaveSettings = viewModel::saveSettings,
                                onUpdateProfile = viewModel::updateProfile,
                                onSignOut = onSignOut,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                        }
                    }

                    if (!isExpanded) {
                        FloatingGlassBottomBar(
                            currentRoute = currentRoute,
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
                                .padding(horizontal = 16.dp, vertical = 12.dp)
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
    }
}

@Composable
private fun FloatingGlassBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onUploadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GlassSurface,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.25f),
                    ChampagneGold.copy(alpha = 0.25f),
                    Color.White.copy(alpha = 0.12f)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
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

            // Center '+' Upload Studio Button
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(LuxuryGradientBrush)
                    .border(1.5.dp, ChampagneGold, CircleShape)
                    .clickable(onClick = onUploadClick)
                    .testTag("nav_upload_plus_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Open upload studio",
                    tint = ObsidianVoid,
                    modifier = Modifier.size(26.dp)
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
private fun BottomBarTab(
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .size(width = 56.dp, height = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = if (selected) ChampagneGold else MutedSilver,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) ChampagneGold else MutedSilver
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
