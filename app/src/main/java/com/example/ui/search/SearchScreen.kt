package com.example.ui.search

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.PostItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatYouTubeCount
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.FeedSkeletonList
import com.example.ui.components.ShortsSortOrder
import com.example.ui.components.VesperAvatar
import com.example.ui.components.YouTubeCommunityPostCard
import com.example.ui.components.YouTubeShortGridTile
import com.example.ui.components.YouTubeSubChipsRow
import com.example.ui.components.YouTubeVideoRow
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed

private enum class SearchTab { ALL, VIDEOS, CHANNELS }

@Composable
fun SearchScreen(
    postsState: UiState<List<PostItem>>,
    creatorsState: UiState<List<UserProfile>>,
    currentUserId: String,
    followingUserIds: Set<String>,
    blockedUserIds: Set<String> = emptySet(),
    onToggleFollow: (String) -> Unit,
    onSelectVideo: (PostItem) -> Unit,
    onSelectCreator: (UserProfile) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var query by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(SearchTab.ALL) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { searchFocusRequester.requestFocus() }
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim()
            if (!spoken.isNullOrBlank()) {
                query = spoken
                voiceError = null
            }
        }
    }

    val launchBanglaVoiceSearch: () -> Unit = {
        voiceError = null
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "বাংলা বা ইংরেজিতে বলুন...")
        }
        runCatching {
            voiceSearchLauncher.launch(intent)
        }.onFailure {
            voiceError = "Voice search is not supported on this device."
        }
    }

    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
        .filter { it.isVisibleTo(currentUserId) && !blockedUserIds.contains(it.resolvedAuthorId) }
    val allCreators = (creatorsState as? UiState.Success)?.data.orEmpty()
        .filter { !blockedUserIds.contains(it.resolvedUid) }

    val cleanQuery = query.trim().lowercase()
    val hasActiveQuery = cleanQuery.isNotBlank()

    // Strictly show results only after the user types or speaks a search query (never pre-dump all users/videos).
    val matchedPosts = remember(allPosts, cleanQuery) {
        if (cleanQuery.isBlank()) {
            emptyList()
        } else {
            allPosts.filter { p ->
                p.resolvedTitle.lowercase().contains(cleanQuery) ||
                    p.caption.lowercase().contains(cleanQuery) ||
                    p.username.lowercase().contains(cleanQuery) ||
                    p.userFullName.lowercase().contains(cleanQuery) ||
                    p.category.lowercase().contains(cleanQuery)
            }
        }
    }

    val matchedCreators = remember(allCreators, cleanQuery) {
        if (cleanQuery.isBlank()) {
            emptyList()
        } else {
            allCreators.filter { u ->
                u.fullName.lowercase().contains(cleanQuery) ||
                    u.username.lowercase().contains(cleanQuery) ||
                    u.bio.lowercase().contains(cleanQuery)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("search_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = IvoryText
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    voiceError = null
                },
                placeholder = { Text("Search videos, Shorts, or creators...", color = MutedSilver) },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = MutedSilver)
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = MutedSilver, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(
                            onClick = launchBanglaVoiceSearch,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("search_voice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Voice search in Bangla or English",
                                tint = YoutubeRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IvoryText,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText,
                    focusedContainerColor = ObsidianElevated,
                    unfocusedContainerColor = ObsidianElevated
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
                    .focusRequester(searchFocusRequester)
                    .testTag("search_query_input")
            )
        }

        voiceError?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = RubyError,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }

        if (hasActiveQuery) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    SearchTab.ALL to "All",
                    SearchTab.VIDEOS to "Videos (${matchedPosts.size})",
                    SearchTab.CHANNELS to "Channels (${matchedCreators.size})"
                ).forEach { (tab, label) ->
                    val active = selectedTab == tab
                    Surface(
                        color = if (active) IvoryText else ObsidianElevated,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTab = tab }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) ObsidianVoid else IvoryText
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = GlassBorder, thickness = 0.6.dp, modifier = Modifier.padding(top = 6.dp))

        if (!hasActiveQuery) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianElevated,
                        border = BorderStroke(0.8.dp, GlassBorder),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = MutedSilver,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = "Search Vesper",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = IvoryText
                    )
                    Text(
                        text = "Type a keyword or tap the mic to search videos, Shorts, or channels.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val showCreatorsSection = selectedTab != SearchTab.VIDEOS && matchedCreators.isNotEmpty()
            val showVideosSection = selectedTab != SearchTab.CHANNELS && matchedPosts.isNotEmpty()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showCreatorsSection) {
                    item(key = "search_creators_header") {
                        Text(
                            text = "Channels",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = IvoryText
                        )
                    }
                    items(matchedCreators, key = { "creator_${it.resolvedUid}" }) { creator ->
                        val isSelf = creator.resolvedUid == currentUserId
                        val isSub = followingUserIds.contains(creator.resolvedUid)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianElevated)
                                .clickable { onSelectCreator(creator) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VesperAvatar(
                                avatarUrl = creator.resolvedAvatarRef,
                                fallbackName = creator.fullName.ifBlank { creator.username },
                                size = 42.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = creator.fullName.ifBlank { creator.username },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${creator.username} • ${formatYouTubeCount(creator.resolvedFollowersCount)} followers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!isSelf) {
                                Surface(
                                    color = if (isSub) ObsidianVoid else IvoryText,
                                    shape = RoundedCornerShape(16.dp),
                                    border = if (isSub) BorderStroke(1.dp, GlassBorder) else null,
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onToggleFollow(creator.resolvedUid) }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                        Text(
                                            text = if (isSub) "Following" else "Follow",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSub) IvoryText else ObsidianVoid
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (showVideosSection) {
                    item(key = "search_videos_header") {
                        Text(
                            text = "Videos & Shorts",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = IvoryText
                        )
                    }
                    items(matchedPosts, key = { "video_${it.resolvedPostId}" }) { post ->
                        SearchVideoResultRow(
                            post = post,
                            onClick = { onSelectVideo(post) }
                        )
                    }
                }

                if (!showCreatorsSection && !showVideosSection) {
                    item(key = "search_empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PersonSearch,
                                contentDescription = null,
                                tint = MutedSilver,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "No results matched \"${query.trim()}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class ChannelTab(val label: String) {
    HOME("Home"),
    SHORTS("Shorts"),
    VIDEOS("Videos"),
    POSTS("Posts")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorChannelDialog(
    creator: UserProfile,
    postsState: UiState<List<PostItem>>,
    currentUserId: String,
    followingUserIds: Set<String>,
    isRefreshing: Boolean = false,
    onToggleFollow: (String) -> Unit,
    onSelectVideo: (PostItem) -> Unit,
    onSelectCreator: (UserProfile) -> Unit = {},
    onFetchUsers: suspend (List<String>) -> List<UserProfile> = { emptyList() },
    onRefreshChannel: () -> Unit = {},
    onLikePost: (PostItem) -> Unit = {},
    onDislikePost: (PostItem) -> Unit = {},
    onOpenComments: (PostItem) -> Unit = {},
    onReportPost: (PostItem) -> Unit = {},
    onBlockCreator: (UserProfile) -> Unit = {},
    onDismiss: () -> Unit
) {
    val isSelf = creator.resolvedUid == currentUserId
    val isSub = followingUserIds.contains(creator.resolvedUid)
    var selectedTab by remember(creator.resolvedUid) { mutableStateOf(ChannelTab.HOME) }
    var followModalTitle by remember { mutableStateOf<String?>(null) }
    var followModalIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var bioExpanded by remember { mutableStateOf(false) }
    var channelMenuOpen by remember { mutableStateOf(false) }

    val allChannelPosts = (postsState as? UiState.Success)?.data.orEmpty()
        .filter { it.isVisibleTo(currentUserId) }
    val shortsList = remember(allChannelPosts) { allChannelPosts.filter { it.isShortVideo } }
    var shortsSortOrder by remember { mutableStateOf(ShortsSortOrder.LATEST) }
    val sortedShorts = remember(shortsList, shortsSortOrder) {
        when (shortsSortOrder) {
            ShortsSortOrder.LATEST -> shortsList.sortedByDescending { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
            ShortsSortOrder.POPULAR -> shortsList.sortedByDescending { it.viewsCount }
            ShortsSortOrder.OLDEST -> shortsList.sortedBy { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
        }
    }
    val longVideos = remember(allChannelPosts) { allChannelPosts.filter { it.isLongVideo } }
    val bannerPosts = remember(allChannelPosts) { allChannelPosts.filter { it.isBannerPost } }
    val totalVideoCount = longVideos.size + shortsList.size

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            PullToRefreshBox(
                isRefreshing = isRefreshing && postsState !is UiState.Loading,
                onRefresh = onRefreshChannel,
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    item(key = "channel_banner_header") {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val bannerModel = rememberResolvedMediaModel(creator.resolvedBannerRef, defaultExt = "jpg")
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(176.dp)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF1E1E24), Color(0xFF420D18), Color(0xFF141418))
                                        )
                                    )
                            ) {
                                if (bannerModel != null) {
                                    AsyncImage(
                                        model = bannerModel,
                                        contentDescription = "Channel banner",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(72.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.56f))
                                            )
                                        )
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.56f),
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                        .size(38.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .clickable(onClick = onDismiss)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Close channel",
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                if (!isSelf && creator.resolvedUid.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(12.dp)
                                    ) {
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.56f),
                                            shape = androidx.compose.foundation.shape.CircleShape,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(androidx.compose.foundation.shape.CircleShape)
                                                .clickable { channelMenuOpen = true }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.MoreVert,
                                                    contentDescription = "Channel options",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = channelMenuOpen,
                                            onDismissRequest = { channelMenuOpen = false },
                                            containerColor = ObsidianSurface
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Block @${creator.username}", color = RubyError) },
                                                leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, tint = RubyError) },
                                                onClick = {
                                                    channelMenuOpen = false
                                                    onBlockCreator(creator)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VesperAvatar(
                                        avatarUrl = creator.resolvedAvatarRef,
                                        fallbackName = creator.fullName.ifBlank { creator.username },
                                        size = 84.dp
                                    )
                                    Spacer(Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = creator.fullName.ifBlank { creator.username },
                                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                            color = IvoryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = "@${creator.username}  •  $totalVideoCount ${if (totalVideoCount == 1) "video" else "videos"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedSilver
                                        )
                                        Spacer(Modifier.height(5.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                            Text(
                                                text = "${formatYouTubeCount(creator.resolvedFollowersCount)} followers",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = IvoryText,
                                                modifier = Modifier
                                                    .clickable {
                                                        followModalTitle = "Followers"
                                                        followModalIds = creator.followers
                                                    }
                                                    .testTag("channel_followers_stat")
                                            )
                                            Text(
                                                text = "${formatYouTubeCount(creator.resolvedFollowingCount)} following",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = MutedSilver,
                                                modifier = Modifier
                                                    .clickable {
                                                        followModalTitle = "Following"
                                                        followModalIds = creator.following
                                                    }
                                                    .testTag("channel_following_stat")
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(14.dp))
                                Surface(
                                    color = ObsidianElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { bioExpanded = !bioExpanded }
                                        .animateContentSize()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "About this channel",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = IvoryText
                                            )
                                            Icon(
                                                imageVector = if (bioExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = MutedSilver,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = creator.bio.ifBlank { "Welcome to @${creator.username}'s official Vesper channel." },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (creator.bio.isNotBlank()) IvoryText.copy(alpha = 0.88f) else MutedSilver,
                                            maxLines = if (bioExpanded) Int.MAX_VALUE else 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (!isSelf && creator.resolvedUid.isNotBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Surface(
                                        color = if (isSub) ObsidianElevated else IvoryText,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable { onToggleFollow(creator.resolvedUid) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (isSub) "Following" else "Follow",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSub) IvoryText else ObsidianVoid
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Full-width YouTube Underline Tabs: Home | Shorts | Videos | Posts
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ChannelTab.entries.forEach { tab ->
                                val active = selectedTab == tab
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedTab = tab }
                                        .padding(top = 10.dp)
                                        .testTag("channel_tab_${tab.name.lowercase()}")
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) IvoryText else MutedSilver,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(9.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.72f)
                                            .height(2.5.dp)
                                            .background(if (active) IvoryText else Color.Transparent)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = GlassBorderSubtle, thickness = 0.7.dp)
                    }

                    when (postsState) {
                        is UiState.Loading -> {
                            item(key = "channel_loading") {
                                FeedSkeletonList(count = 2)
                            }
                        }
                        is UiState.Error -> {
                            item(key = "channel_error") {
                                Text(postsState.message, color = YoutubeRed, modifier = Modifier.padding(16.dp))
                            }
                        }
                        is UiState.Success -> {
                            when (selectedTab) {
                                ChannelTab.HOME -> {
                                    if (allChannelPosts.isEmpty()) {
                                        item(key = "channel_empty_home") {
                                            Text(
                                                text = "No uploads yet.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MutedSilver,
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    } else {
                                        if (shortsList.isNotEmpty()) {
                                            item(key = "channel_home_shorts_label") {
                                                Text(
                                                    text = "Shorts",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = IvoryText,
                                                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 8.dp)
                                                )
                                            }
                                            item(key = "channel_home_shorts_row") {
                                                LazyRow(
                                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    items(shortsList, key = { "ch_home_s_${it.resolvedPostId}" }) { shortPost ->
                                                        YouTubeShortGridTile(
                                                            post = shortPost,
                                                            onClick = {
                                                                onDismiss()
                                                                onSelectVideo(shortPost)
                                                            },
                                                            modifier = Modifier.width(122.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (longVideos.isNotEmpty()) {
                                            item(key = "channel_home_videos_label") {
                                                Text(
                                                    text = "Videos",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = IvoryText,
                                                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 6.dp)
                                                )
                                            }
                                            items(longVideos, key = { "ch_home_v_${it.resolvedPostId}" }) { post ->
                                                YouTubeVideoRow(
                                                    post = post,
                                                    onClick = {
                                                        onDismiss()
                                                        onSelectVideo(post)
                                                    }
                                                )
                                            }
                                        }
                                        if (bannerPosts.isNotEmpty()) {
                                            item(key = "channel_home_posts_label") {
                                                Text(
                                                    text = "Banners",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = IvoryText,
                                                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 6.dp)
                                                )
                                            }
                                            items(bannerPosts, key = { "ch_home_p_${it.resolvedPostId}" }) { post ->
                                                YouTubeCommunityPostCard(
                                                    post = post,
                                                    currentUserId = currentUserId,
                                                    onLikePost = { onLikePost(post) },
                                                    onDislikePost = { onDislikePost(post) },
                                                    onOpenComments = { onOpenComments(post) },
                                                    onOpenChannel = {},
                                                    onReportPost = if (!isSelf) ({ onReportPost(post) }) else null,
                                                    onBlockUser = if (!isSelf) ({ onBlockCreator(creator) }) else null
                                                )
                                            }
                                        }
                                    }
                                }
                                ChannelTab.VIDEOS -> {
                                    if (longVideos.isEmpty()) {
                                        item(key = "channel_empty_videos") {
                                            Text(
                                                text = "No videos uploaded yet.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MutedSilver,
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    } else {
                                        items(longVideos, key = { it.resolvedPostId }) { post ->
                                            YouTubeVideoRow(
                                                post = post,
                                                onClick = {
                                                    onDismiss()
                                                    onSelectVideo(post)
                                                },
                                                onReport = if (!isSelf) ({ onReportPost(post) }) else null,
                                                onBlockUser = if (!isSelf) ({ onBlockCreator(creator) }) else null
                                            )
                                        }
                                    }
                                }
                                ChannelTab.SHORTS -> {
                                    if (shortsList.isEmpty()) {
                                        item(key = "channel_empty_shorts") {
                                            Text(
                                                text = "No Shorts uploaded yet.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MutedSilver,
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    } else {
                                        item(key = "ch_shorts_subchips") {
                                            YouTubeSubChipsRow(
                                                selectedSort = shortsSortOrder,
                                                onSelectSort = { shortsSortOrder = it }
                                            )
                                        }
                                        val shortRows = sortedShorts.chunked(3)
                                        items(shortRows, key = { row -> "shorts_" + row.joinToString("_") { it.resolvedPostId } }) { row ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                row.forEach { shortPost ->
                                                    YouTubeShortGridTile(
                                                        post = shortPost,
                                                        onClick = {
                                                            onDismiss()
                                                            onSelectVideo(shortPost)
                                                        },
                                                        onReport = if (!isSelf) ({ onReportPost(shortPost) }) else null,
                                                        onBlockUser = if (!isSelf) ({ onBlockCreator(creator) }) else null,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                repeat(3 - row.size) {
                                                    Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                                ChannelTab.POSTS -> {
                                    if (bannerPosts.isEmpty()) {
                                        item(key = "channel_empty_posts") {
                                            Text(
                                                text = "No community posts yet.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MutedSilver,
                                                modifier = Modifier.padding(16.dp)
                                            )
                                        }
                                    } else {
                                        items(bannerPosts, key = { "ch_tab_p_${it.resolvedPostId}" }) { post ->
                                            YouTubeCommunityPostCard(
                                                post = post,
                                                currentUserId = currentUserId,
                                                onLikePost = { onLikePost(post) },
                                                onDislikePost = { onDislikePost(post) },
                                                onOpenComments = { onOpenComments(post) },
                                                onOpenChannel = {},
                                                onReportPost = if (!isSelf) ({ onReportPost(post) }) else null,
                                                onBlockUser = if (!isSelf) ({ onBlockCreator(creator) }) else null
                                            )
                                            HorizontalDivider(color = GlassBorderSubtle, thickness = 0.6.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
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
                onSelectCreator(picked)
            },
            onDismiss = { followModalTitle = null }
        )
    }
}

@Composable
private fun ChannelShortTile(
    post: PostItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbModel = rememberResolvedMediaModel(
        post.resolvedThumbRef.ifBlank { if (post.resolvedMediaType != "video") post.resolvedMediaRef else "" },
        defaultExt = "jpg"
    )
    Box(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF16161A))
            .clickable(onClick = onClick)
    ) {
        if (thumbModel != null) {
            AsyncImage(
                model = thumbModel,
                contentDescription = post.resolvedTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.Center)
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
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
        ) {
            Text(
                text = post.resolvedTitle.ifBlank { "Short" },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatYouTubeCount(post.viewsCount)} views",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
fun FollowUsersSheetDialog(
    title: String,
    userIds: List<String>,
    currentUserId: String,
    followingUserIds: Set<String>,
    onFetchUsers: suspend (List<String>) -> List<UserProfile>,
    onToggleFollow: (String) -> Unit,
    onSelectUser: (UserProfile) -> Unit,
    onDismiss: () -> Unit
) {
    var users by remember(userIds) { mutableStateOf<List<UserProfile>>(emptyList()) }
    var isLoading by remember(userIds) { mutableStateOf(true) }

    LaunchedEffect(userIds) {
        isLoading = true
        users = onFetchUsers(userIds)
        isLoading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close $title", tint = IvoryText)
                }
                Text(
                    text = "$title (${userIds.size})",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = IvoryText,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = GlassBorder)

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = YoutubeRed)
                    }
                }
                users.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Group,
                            contentDescription = null,
                            tint = MutedSilver,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No $title yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(users, key = { it.resolvedUid }) { user ->
                            val isSelf = user.resolvedUid == currentUserId
                            val isSub = followingUserIds.contains(user.resolvedUid)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianElevated)
                                    .clickable { onSelectUser(user) }
                                    .padding(10.dp)
                                    .testTag("follow_user_row_${user.resolvedUid}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VesperAvatar(
                                    avatarUrl = user.resolvedAvatarRef,
                                    fallbackName = user.fullName.ifBlank { user.username },
                                    size = 42.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.fullName.ifBlank { user.username },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${user.username} • ${formatYouTubeCount(user.resolvedFollowersCount)} followers",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSilver,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!isSelf && user.resolvedUid.isNotBlank()) {
                                    Surface(
                                        color = if (isSub) ObsidianVoid else IvoryText,
                                        shape = RoundedCornerShape(16.dp),
                                        border = if (isSub) BorderStroke(1.dp, GlassBorder) else null,
                                        modifier = Modifier
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onToggleFollow(user.resolvedUid) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp)) {
                                            Text(
                                                text = if (isSub) "Following" else "Follow",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSub) IvoryText else ObsidianVoid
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
    }
}

@Composable
private fun SearchVideoResultRow(
    post: PostItem,
    onClick: () -> Unit
) {
    val thumbModel = rememberResolvedMediaModel(
        post.resolvedThumbRef.ifBlank { if (post.resolvedMediaType != "video") post.resolvedMediaRef else "" },
        defaultExt = "jpg"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(138.dp)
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
            if (post.isShortVideo) {
                Surface(
                    color = YoutubeRed,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                ) {
                    Text(
                        text = "SHORT",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            } else if (post.isBannerPost) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                ) {
                    Text(
                        text = "BANNER",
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
            Spacer(Modifier.height(2.dp))
            val metricText = if (post.isPhotoPost) {
                "${formatYouTubeCount(post.likesCount)} likes"
            } else {
                "${formatYouTubeCount(post.viewsCount)} views"
            }
            Text(
                text = "@${post.username} • $metricText • ${post.category}",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
