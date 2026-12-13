package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CommentsDisabled
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.AppAdminConfig
import com.example.data.PostItem
import com.example.data.formatYouTubeCount
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.VesperTextField
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed

private enum class ContentFilterMode(val label: String) {
    ALL("All"),
    VIDEOS("Videos"),
    SHORTS("Shorts"),
    PHOTOS("Photos"),
    PINNED("Pinned"),
    FEATURED("Featured"),
    PRIVATE("Private")
}

private val POST_CATEGORIES = listOf("General", "Vlog", "Music", "Gaming", "Tech", "Comedy", "Education")

@Composable
fun AdminContentTab(
    posts: List<PostItem>,
    appConfig: AppAdminConfig,
    onAdjustLikes: (PostItem, Long?, Long?) -> Unit,
    onAdjustDislikes: (PostItem, Long?, Long?) -> Unit,
    onAdjustViews: (PostItem, Long?, Long?) -> Unit,
    onAdjustComments: (PostItem, Long?, Long?) -> Unit,
    onUpdatePostModeration: (String, Map<String, Any?>, String) -> Unit,
    onTogglePinnedPost: (PostItem) -> Unit,
    onDeletePost: (String) -> Unit,
    onBulkPostsAction: (List<PostItem>, String?, Long, Long, String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(ContentFilterMode.ALL) }
    var inspectingPostId by remember { mutableStateOf<String?>(null) }

    val filteredPosts = remember(posts, searchQuery, filterMode, appConfig.pinnedPostId) {
        val q = searchQuery.trim().lowercase()
        posts.filter { p ->
            val matchesFilter = when (filterMode) {
                ContentFilterMode.ALL -> true
                ContentFilterMode.VIDEOS -> p.isLongVideo
                ContentFilterMode.SHORTS -> p.isShortVideo
                ContentFilterMode.PHOTOS -> p.isPhotoPost
                ContentFilterMode.PINNED -> p.isPinned || p.resolvedPostId == appConfig.pinnedPostId
                ContentFilterMode.FEATURED -> p.isFeatured
                ContentFilterMode.PRIVATE -> p.visibility.equals("Private", ignoreCase = true)
            }
            val matchesQuery = q.isBlank() ||
                p.resolvedTitle.lowercase().contains(q) ||
                p.caption.lowercase().contains(q) ||
                p.username.lowercase().contains(q) ||
                p.category.lowercase().contains(q) ||
                p.resolvedPostId.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "content_bulk_panel") {
            AdminSectionCard(
                title = "Bulk Content, Likes & Views Boost",
                subtitle = "Affects ${filteredPosts.size} currently filtered posts",
                accent = YoutubeRed
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminQuickPillButton(
                        label = "+500 Likes (Filtered)",
                        color = AdminEmerald,
                        onClick = { onBulkPostsAction(filteredPosts, null, 500L, 0L, "+500 Likes") },
                        testTag = "admin_bulk_likes_500"
                    )
                    AdminQuickPillButton(
                        label = "+5K Views (Filtered)",
                        color = AdminBlue,
                        onClick = { onBulkPostsAction(filteredPosts, null, 0L, 5_000L, "+5K Views") }
                    )
                    AdminQuickPillButton(
                        label = "All Public",
                        color = AdminEmerald,
                        onClick = { onBulkPostsAction(filteredPosts, "Public", 0L, 0L, "Set Public") }
                    )
                    AdminQuickPillButton(
                        label = "All Private",
                        color = AdminAmber,
                        onClick = { onBulkPostsAction(filteredPosts, "Private", 0L, 0L, "Set Private") }
                    )
                }
            }
        }

        item(key = "content_search_filter") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VesperTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "Search videos, Shorts, photos, or @creator",
                    placeholder = "Search...",
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MutedSilver) },
                    modifier = Modifier.testTag("admin_content_search")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ContentFilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = filterMode == mode,
                            onClick = { filterMode = mode },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = YoutubeRed.copy(alpha = 0.2f),
                                selectedLabelColor = YoutubeRed
                            )
                        )
                    }
                }
            }
        }

        items(filteredPosts, key = { "admin_post_${it.resolvedPostId}" }) { post ->
            val thumbRef = post.resolvedThumbRef.ifBlank { if (post.resolvedMediaType != "video") post.resolvedMediaRef else "" }
            val thumbModel = rememberResolvedMediaModel(thumbRef, defaultExt = "jpg")
            val isPinned = post.isPinned || post.resolvedPostId == appConfig.pinnedPostId

            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.9.dp, if (isPinned) AdminEmerald.copy(alpha = 0.6f) else GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { inspectingPostId = post.resolvedPostId }
                    .testTag("admin_post_row_${post.resolvedPostId}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianElevated)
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
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = post.resolvedTitle.ifBlank { post.caption.ifBlank { "Untitled" } },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "@${post.username} • ${post.resolvedPostType.uppercase()} • ${post.visibility}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver,
                                maxLines = 1
                            )
                            Row(
                                modifier = Modifier.padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AdminStatusBadge("${formatYouTubeCount(post.likesCount)} likes", AdminEmerald)
                                AdminStatusBadge("${formatYouTubeCount(post.viewsCount)} views", AdminBlue)
                                if (isPinned) AdminStatusBadge("PINNED", AdminEmerald)
                                if (post.isFeatured) AdminStatusBadge("STAR", AdminAmber)
                                if (post.commentsLocked) AdminStatusBadge("LOCKED", RubyError)
                            }
                        }
                        IconButton(onClick = { inspectingPostId = post.resolvedPostId }) {
                            Icon(Icons.Filled.Tune, contentDescription = "Edit post", tint = YoutubeRed)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AdminQuickPillButton("+1K Likes", AdminEmerald, { onAdjustLikes(post, 1_000L, null) })
                        AdminQuickPillButton("-1K Likes", AdminAmber, { onAdjustLikes(post, -1_000L, null) })
                        AdminQuickPillButton("+10K Views", AdminBlue, { onAdjustViews(post, 10_000L, null) })
                        AdminQuickPillButton(if (isPinned) "Unpin" else "Pin Top", AdminViolet, { onTogglePinnedPost(post) })
                        AdminQuickPillButton("Delete", RubyError, { onDeletePost(post.resolvedPostId) })
                    }
                }
            }
        }
    }

    val activePost = inspectingPostId?.let { id -> posts.firstOrNull { it.resolvedPostId == id } }
    if (activePost != null) {
        AdminPostInspectorDialog(
            post = activePost,
            isGlobalPinned = appConfig.pinnedPostId == activePost.resolvedPostId,
            onAdjustLikes = onAdjustLikes,
            onAdjustDislikes = onAdjustDislikes,
            onAdjustViews = onAdjustViews,
            onAdjustComments = onAdjustComments,
            onUpdatePostModeration = onUpdatePostModeration,
            onTogglePinnedPost = onTogglePinnedPost,
            onDeletePost = {
                inspectingPostId = null
                onDeletePost(activePost.resolvedPostId)
            },
            onDismiss = { inspectingPostId = null }
        )
    }
}

@Composable
private fun AdminPostInspectorDialog(
    post: PostItem,
    isGlobalPinned: Boolean,
    onAdjustLikes: (PostItem, Long?, Long?) -> Unit,
    onAdjustDislikes: (PostItem, Long?, Long?) -> Unit,
    onAdjustViews: (PostItem, Long?, Long?) -> Unit,
    onAdjustComments: (PostItem, Long?, Long?) -> Unit,
    onUpdatePostModeration: (String, Map<String, Any?>, String) -> Unit,
    onTogglePinnedPost: (PostItem) -> Unit,
    onDeletePost: () -> Unit,
    onDismiss: () -> Unit
) {
    var exactLikes by remember(post.likesCount) { mutableStateOf(post.likesCount.toString()) }
    var exactDislikes by remember(post.dislikesCount) { mutableStateOf(post.dislikesCount.toString()) }
    var exactViews by remember(post.viewsCount) { mutableStateOf(post.viewsCount.toString()) }
    var exactComments by remember(post.commentsCount) { mutableStateOf(post.commentsCount.toString()) }
    var titleDraft by remember(post.title) { mutableStateOf(post.title) }
    var captionDraft by remember(post.caption) { mutableStateOf(post.caption) }
    var selectedCategory by remember(post.category) { mutableStateOf(post.category) }
    var confirmDelete by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ObsidianVoid,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 720.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianSurface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = post.resolvedTitle.ifBlank { "Manage Post" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "@${post.username} • ${post.resolvedPostType.uppercase()} • ${post.visibility}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = IvoryText)
                    }
                }
                HorizontalDivider(color = GlassBorderSubtle)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AdminSectionCard(
                        title = "Likes & Dislikes (${formatYouTubeCount(post.likesCount)} 👍 / ${formatYouTubeCount(post.dislikesCount)} 👎)",
                        subtitle = "Raise, lower to 0, or set exact counts",
                        accent = AdminEmerald
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(100L to "+100", 1_000L to "+1K", 10_000L to "+10K", 100_000L to "+100K").forEach { (d, lbl) ->
                                AdminQuickPillButton(lbl, AdminEmerald, { onAdjustLikes(post, d, null) })
                            }
                            listOf(-100L to "-100", -1_000L to "-1K", -10_000L to "-10K").forEach { (d, lbl) ->
                                AdminQuickPillButton(lbl, AdminAmber, { onAdjustLikes(post, d, null) })
                            }
                            AdminQuickPillButton("Likes 0", RubyError, { onAdjustLikes(post, null, 0L) })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = exactLikes,
                                onValueChange = { exactLikes = it.filter(Char::isDigit).take(10) },
                                label = { Text("Exact Likes") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = exactDislikes,
                                onValueChange = { exactDislikes = it.filter(Char::isDigit).take(10) },
                                label = { Text("Dislikes") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    exactLikes.toLongOrNull()?.let { onAdjustLikes(post, null, it) }
                                    exactDislikes.toLongOrNull()?.let { onAdjustDislikes(post, null, it) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AdminEmerald),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Set", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    AdminSectionCard(
                        title = "Views & Comments (${formatYouTubeCount(post.viewsCount)} views • ${formatYouTubeCount(post.commentsCount)} comments)",
                        subtitle = "Boost or adjust views & comment counters",
                        accent = AdminBlue
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1_000L to "+1K Views", 10_000L to "+10K Views", 100_000L to "+100K Views", -1_000L to "-1K Views").forEach { (d, lbl) ->
                                AdminQuickPillButton(lbl, if (d > 0) AdminBlue else AdminAmber, { onAdjustViews(post, d, null) })
                            }
                            AdminQuickPillButton("+50 Comments", AdminViolet, { onAdjustComments(post, 50L, null) })
                            AdminQuickPillButton("-50 Comments", AdminAmber, { onAdjustComments(post, -50L, null) })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = exactViews,
                                onValueChange = { exactViews = it.filter(Char::isDigit).take(10) },
                                label = { Text("Exact Views") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = exactComments,
                                onValueChange = { exactComments = it.filter(Char::isDigit).take(10) },
                                label = { Text("Comments") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    exactViews.toLongOrNull()?.let { onAdjustViews(post, null, it) }
                                    exactComments.toLongOrNull()?.let { onAdjustComments(post, null, it) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AdminBlue),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Set", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    AdminSectionCard(
                        title = "Visibility, Pinning & Safety Flags",
                        accent = AdminViolet
                    ) {
                        AdminToggleRow(
                            title = "Pin to Top of Home Feed",
                            subtitle = "Always surface this creation at the very top",
                            checked = post.isPinned || isGlobalPinned,
                            icon = Icons.Filled.PushPin,
                            accent = AdminEmerald,
                            onCheckedChange = { onTogglePinnedPost(post) }
                        )
                        AdminToggleRow(
                            title = "Featured / Editor's Pick",
                            subtitle = "Highlight with featured status",
                            checked = post.isFeatured,
                            icon = Icons.Filled.Star,
                            accent = AdminAmber,
                            onCheckedChange = { next ->
                                onUpdatePostModeration(post.resolvedPostId, mapOf("isFeatured" to next), if (next) "Marked as Featured" else "Removed Featured badge")
                            }
                        )
                        AdminToggleRow(
                            title = "Lock Comments",
                            subtitle = "Disable new comments on this specific post",
                            checked = post.commentsLocked,
                            icon = Icons.Filled.CommentsDisabled,
                            accent = RubyError,
                            onCheckedChange = { next ->
                                onUpdatePostModeration(post.resolvedPostId, mapOf("commentsLocked" to next), if (next) "Comments locked" else "Comments unlocked")
                            }
                        )
                        AdminToggleRow(
                            title = "Age Restricted (18+)",
                            subtitle = "Flag content as mature / age restricted",
                            checked = post.isAgeRestricted,
                            icon = Icons.Filled.Warning,
                            accent = AdminAmber,
                            onCheckedChange = { next ->
                                onUpdatePostModeration(post.resolvedPostId, mapOf("isAgeRestricted" to next), "Age restriction updated")
                            }
                        )
                        AdminToggleRow(
                            title = "Force Private (Hide from Feed)",
                            subtitle = "Only creator and Admin can view when Private",
                            checked = post.visibility.equals("Private", ignoreCase = true),
                            icon = Icons.Filled.Lock,
                            accent = RubyError,
                            onCheckedChange = { makePrivate ->
                                val vis = if (makePrivate) "Private" else "Public"
                                onUpdatePostModeration(post.resolvedPostId, mapOf("visibility" to vis), "Visibility set to $vis")
                            }
                        )
                    }

                    AdminSectionCard(
                        title = "Edit Title, Description & Category",
                        accent = AdminBlue
                    ) {
                        VesperTextField(value = titleDraft, onValueChange = { titleDraft = it }, label = "Title")
                        VesperTextField(value = captionDraft, onValueChange = { captionDraft = it }, label = "Description / Caption", singleLine = false, maxLines = 4)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            POST_CATEGORIES.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory.equals(cat, ignoreCase = true),
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onUpdatePostModeration(
                                        post.resolvedPostId,
                                        mapOf(
                                            "title" to titleDraft.trim(),
                                            "caption" to captionDraft.trim(),
                                            "category" to selectedCategory
                                        ),
                                        "Updated post details"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AdminBlue),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Details", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { confirmDelete = true },
                                border = BorderStroke(1.dp, RubyError),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = RubyError, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", color = RubyError, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = ObsidianSurface,
            title = { Text("Delete Post Permanently?", color = RubyError, fontWeight = FontWeight.Bold) },
            text = { Text("This removes \"${post.resolvedTitle.ifBlank { "this post" }}\" from all feeds immediately.", color = IvoryText) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDeletePost()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RubyError)
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = MutedSilver) }
            }
        )
    }
}
