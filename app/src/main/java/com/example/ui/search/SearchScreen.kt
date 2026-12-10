package com.example.ui.search

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.PostItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.VesperAvatar
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.YoutubeRed

private enum class SearchTab { ALL, VIDEOS, CHANNELS }

@Composable
fun SearchScreen(
    postsState: UiState<List<PostItem>>,
    creatorsState: UiState<List<UserProfile>>,
    currentUserId: String,
    followingUserIds: Set<String>,
    onToggleFollow: (String) -> Unit,
    onSelectVideo: (PostItem) -> Unit,
    onSelectCreator: (UserProfile) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var query by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(SearchTab.ALL) }

    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
        .filter { it.isVisibleTo(currentUserId) }
    val allCreators = (creatorsState as? UiState.Success)?.data.orEmpty()

    val cleanQuery = query.trim().lowercase()
    val matchedPosts = remember(allPosts, cleanQuery) {
        if (cleanQuery.isBlank()) allPosts.take(25)
        else allPosts.filter { p ->
            p.resolvedTitle.lowercase().contains(cleanQuery) ||
                p.caption.lowercase().contains(cleanQuery) ||
                p.username.lowercase().contains(cleanQuery) ||
                p.userFullName.lowercase().contains(cleanQuery) ||
                p.category.lowercase().contains(cleanQuery)
        }
    }

    val matchedCreators = remember(allCreators, cleanQuery) {
        if (cleanQuery.isBlank()) allCreators.take(20)
        else allCreators.filter { u ->
            u.fullName.lowercase().contains(cleanQuery) ||
                u.username.lowercase().contains(cleanQuery) ||
                u.bio.lowercase().contains(cleanQuery)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Search Input Bar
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
                onValueChange = { query = it },
                placeholder = { Text("Search videos, Shorts, or creators...", color = MutedSilver) },
                singleLine = true,
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = MutedSilver)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = MutedSilver)
                        }
                    }
                },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = YoutubeRed,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText,
                    focusedContainerColor = ObsidianElevated,
                    unfocusedContainerColor = ObsidianElevated
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
                    .testTag("search_query_input")
            )
        }

        // Filter Tabs: All / Videos / Channels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                SearchTab.ALL to "All",
                SearchTab.VIDEOS to "Videos (${matchedPosts.size})",
                SearchTab.CHANNELS to "Users (${matchedCreators.size})"
            ).forEach { (tab, label) ->
                val active = selectedTab == tab
                Surface(
                    color = if (active) IvoryText else ObsidianElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = if (!active) BorderStroke(1.dp, GlassBorder) else null,
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedTab = tab }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) Color.White else IvoryText
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(top = 6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedTab != SearchTab.VIDEOS && matchedCreators.isNotEmpty()) {
                item(key = "search_creators_header") {
                    Text(
                        text = "Creators & Channels",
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
                            size = 44.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = creator.fullName.ifBlank { creator.username },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (creator.isMonetized) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Outlined.Verified, contentDescription = "Monetized", tint = EmeraldSuccess, modifier = Modifier.size(15.dp))
                                }
                            }
                            Text(
                                text = "@${creator.username} • ${creator.resolvedFollowersCount} followers",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isSelf) {
                            Surface(
                                color = if (isSub) ObsidianVoid else YoutubeRed,
                                shape = RoundedCornerShape(14.dp),
                                border = if (isSub) BorderStroke(1.dp, GlassBorder) else null,
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onToggleFollow(creator.resolvedUid) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text(
                                        text = if (isSub) "Subscribed" else "Subscribe",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSub) MutedSilver else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedTab != SearchTab.CHANNELS && matchedPosts.isNotEmpty()) {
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

            if (matchedPosts.isEmpty() && matchedCreators.isEmpty()) {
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
                            text = "No videos or creators matched \"$query\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                }
            }
        }
    }
}

private enum class ChannelTab { VIDEOS, SHORTS, ALL }

@Composable
fun CreatorChannelDialog(
    creator: UserProfile,
    postsState: UiState<List<PostItem>>,
    currentUserId: String,
    followingUserIds: Set<String>,
    onToggleFollow: (String) -> Unit,
    onSelectVideo: (PostItem) -> Unit,
    onSelectCreator: (UserProfile) -> Unit = {},
    onFetchUsers: suspend (List<String>) -> List<UserProfile> = { emptyList() },
    onRefreshChannel: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val isSelf = creator.resolvedUid == currentUserId
    val isSub = followingUserIds.contains(creator.resolvedUid)
    var selectedTab by remember(creator.resolvedUid) { mutableStateOf(ChannelTab.VIDEOS) }
    var followModalTitle by remember { mutableStateOf<String?>(null) }
    var followModalIds by remember { mutableStateOf<List<String>>(emptyList()) }

    val allChannelPosts = (postsState as? UiState.Success)?.data.orEmpty()
        .filter { it.isVisibleTo(currentUserId) }
    val longVideos = remember(allChannelPosts) {
        allChannelPosts.filter { it.resolvedMediaType == "video" && !it.isReel && it.aspectRatio >= 1f }
    }
    val shortsList = remember(allChannelPosts) {
        allChannelPosts.filter { it.isReel || (it.resolvedMediaType == "video" && it.aspectRatio < 1f) }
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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close channel", tint = IvoryText)
                }
                Text(
                    text = creator.fullName.ifBlank { "@${creator.username}" },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRefreshChannel,
                    modifier = Modifier.testTag("channel_refresh_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh channel", tint = IvoryText)
                }
            }
            HorizontalDivider(color = GlassBorder)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "channel_banner_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VesperAvatar(
                            avatarUrl = creator.resolvedAvatarRef,
                            fallbackName = creator.fullName.ifBlank { creator.username },
                            size = 64.dp,
                            hasActiveStoryRing = creator.isMonetized
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = creator.fullName.ifBlank { creator.username },
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryText
                                )
                                if (creator.isMonetized) {
                                    Spacer(Modifier.width(5.dp))
                                    Icon(Icons.Outlined.Verified, contentDescription = "Monetized", tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = "@${creator.username}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedSilver
                            )
                            if (creator.bio.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = creator.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSilver
                                )
                            }
                        }
                        if (!isSelf && creator.resolvedUid.isNotBlank()) {
                            Surface(
                                color = if (isSub) ObsidianElevated else YoutubeRed,
                                shape = RoundedCornerShape(16.dp),
                                border = if (isSub) BorderStroke(1.dp, GlassBorder) else null,
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onToggleFollow(creator.resolvedUid) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(
                                        text = if (isSub) "Subscribed" else "Subscribe",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSub) MutedSilver else Color.White
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Clickable Followers / Following / Videos / Shorts Stats Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianElevated)
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ChannelStatItem(
                            value = longVideos.size.toString(),
                            label = "Videos",
                            onClick = { selectedTab = ChannelTab.VIDEOS }
                        )
                        ChannelStatItem(
                            value = shortsList.size.toString(),
                            label = "Shorts",
                            onClick = { selectedTab = ChannelTab.SHORTS }
                        )
                        ChannelStatItem(
                            value = creator.resolvedFollowersCount.toString(),
                            label = "Followers",
                            onClick = {
                                followModalTitle = "Followers"
                                followModalIds = creator.followers
                            },
                            testTag = "channel_followers_stat"
                        )
                        ChannelStatItem(
                            value = creator.resolvedFollowingCount.toString(),
                            label = "Following",
                            onClick = {
                                followModalTitle = "Following"
                                followModalIds = creator.following
                            },
                            testTag = "channel_following_stat"
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Separate Videos / Shorts / All Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            ChannelTab.VIDEOS to "Videos (${longVideos.size})",
                            ChannelTab.SHORTS to "Shorts (${shortsList.size})",
                            ChannelTab.ALL to "All (${allChannelPosts.size})"
                        ).forEach { (tab, label) ->
                            val active = selectedTab == tab
                            Surface(
                                color = if (active) IvoryText else ObsidianElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = if (!active) BorderStroke(1.dp, GlassBorder) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedTab = tab }
                                    .testTag("channel_tab_${tab.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) Color.White else IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(top = 12.dp))
                }

                when (postsState) {
                    is UiState.Loading -> {
                        item(key = "channel_loading") {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = YoutubeRed)
                            }
                        }
                    }
                    is UiState.Error -> {
                        item(key = "channel_error") {
                            Text(postsState.message, color = YoutubeRed)
                        }
                    }
                    is UiState.Success -> {
                        when (selectedTab) {
                            ChannelTab.VIDEOS -> {
                                if (longVideos.isEmpty()) {
                                    item(key = "channel_empty_videos") {
                                        Text(
                                            text = "No long videos uploaded yet.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MutedSilver
                                        )
                                    }
                                } else {
                                    items(longVideos, key = { it.resolvedPostId }) { post ->
                                        SearchVideoResultRow(
                                            post = post,
                                            onClick = {
                                                onDismiss()
                                                onSelectVideo(post)
                                            }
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
                                            color = MutedSilver
                                        )
                                    }
                                } else {
                                    val shortRows = shortsList.chunked(3)
                                    items(shortRows, key = { row -> "shorts_" + row.joinToString("_") { it.resolvedPostId } }) { row ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            row.forEach { shortPost ->
                                                ChannelShortTile(
                                                    post = shortPost,
                                                    onClick = {
                                                        onDismiss()
                                                        onSelectVideo(shortPost)
                                                    },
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
                            ChannelTab.ALL -> {
                                if (allChannelPosts.isEmpty()) {
                                    item(key = "channel_empty_all") {
                                        Text(
                                            text = "No uploads yet.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MutedSilver
                                        )
                                    }
                                } else {
                                    items(allChannelPosts, key = { it.resolvedPostId }) { post ->
                                        SearchVideoResultRow(
                                            post = post,
                                            onClick = {
                                                onDismiss()
                                                onSelectVideo(post)
                                            }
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
private fun ChannelStatItem(
    value: String,
    label: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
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
private fun ChannelShortTile(
    post: PostItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbModel = rememberResolvedMediaModel(post.resolvedThumbRef, defaultExt = "jpg")
    Box(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black)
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
                text = "${post.viewsCount} views",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f)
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
                                    size = 44.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = user.fullName.ifBlank { user.username },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = IvoryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (user.isMonetized) {
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.Outlined.Verified, contentDescription = "Monetized", tint = EmeraldSuccess, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                    Text(
                                        text = "@${user.username} • ${user.resolvedFollowersCount} followers",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSilver,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!isSelf && user.resolvedUid.isNotBlank()) {
                                    Surface(
                                        color = if (isSub) ObsidianVoid else YoutubeRed,
                                        shape = RoundedCornerShape(14.dp),
                                        border = if (isSub) BorderStroke(1.dp, GlassBorder) else null,
                                        modifier = Modifier
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onToggleFollow(user.resolvedUid) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                            Text(
                                                text = if (isSub) "Subscribed" else "Subscribe",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSub) MutedSilver else Color.White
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
    val thumbModel = rememberResolvedMediaModel(post.resolvedThumbRef, defaultExt = "jpg")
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
                .width(142.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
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
            } else {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
            }
            if (post.isReel) {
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
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = post.resolvedTitle.ifBlank { post.caption.ifBlank { "Untitled Video" } },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = IvoryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "@${post.username} • ${post.viewsCount} views • ${post.category}",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
