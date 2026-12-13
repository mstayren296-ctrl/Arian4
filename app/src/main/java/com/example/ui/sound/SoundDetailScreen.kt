package com.example.ui.sound

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.PostItem
import com.example.data.SoundSpec
import com.example.data.TelegramMediaCache
import com.example.data.formatYouTubeCount
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.ActivePlayerCoordinator
import com.example.ui.components.VesperAvatar
import com.example.ui.theme.YoutubeRed

@OptIn(UnstableApi::class)
@Composable
fun SoundDetailScreen(
    soundSpec: SoundSpec,
    allPosts: List<PostItem>,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onUseThisSound: (SoundSpec) -> Unit,
    onOpenPost: (PostItem) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mediaCache = remember(context) { TelegramMediaCache.getInstance(context) }

    var isPreviewPlaying by remember(soundSpec.soundId) { mutableStateOf(false) }
    var isPreviewLoading by remember(soundSpec.soundId) { mutableStateOf(false) }
    var resolvedPlaybackUri by remember(soundSpec.sourceMediaRef) { mutableStateOf<String?>(null) }
    var resolvedCacheKey by remember(soundSpec.sourceMediaRef) { mutableStateOf<String?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    val matchingPosts = remember(soundSpec, allPosts) {
        allPosts.filter { post ->
            post.resolvedSoundId == soundSpec.soundId ||
                post.resolvedPostId == soundSpec.soundId ||
                (soundSpec.sourceMediaRef.isNotBlank() && post.resolvedSoundSourceRef == soundSpec.sourceMediaRef)
        }.distinctBy { it.resolvedPostId }
            .sortedByDescending { it.viewsCount }
    }

    val creatorHandlesText = remember(soundSpec, matchingPosts) {
        val handles = (listOf(soundSpec.authorUsername) + matchingPosts.map { it.username })
            .map { it.trim().removePrefix("@") }
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)
        if (handles.isEmpty()) "@creator" else handles.joinToString(", ") { "@$it" }
    }

    val previewPlayer = remember(soundSpec.soundId) {
        val sourceFactory = DefaultMediaSourceFactory(mediaCache.videoCacheDataSourceFactory)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(sourceFactory)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                playWhenReady = false
            }
    }

    DisposableEffect(previewPlayer) {
        ActivePlayerCoordinator.stopAllExcept("sound_preview_${soundSpec.soundId}")
        onDispose {
            runCatching {
                previewPlayer.playWhenReady = false
                previewPlayer.release()
            }
        }
    }

    LaunchedEffect(isPreviewPlaying, soundSpec.sourceMediaRef) {
        if (!isPreviewPlaying) {
            previewPlayer.playWhenReady = false
            previewPlayer.pause()
            return@LaunchedEffect
        }
        ActivePlayerCoordinator.stopAllExcept("sound_preview_${soundSpec.soundId}")
        if (resolvedPlaybackUri.isNullOrBlank()) {
            isPreviewLoading = true
            val resolved = mediaCache.resolveVideoSource(soundSpec.sourceMediaRef).getOrNull()
            resolvedPlaybackUri = resolved?.playbackUri
            resolvedCacheKey = resolved?.cacheKey
            isPreviewLoading = false
        }
        val uri = resolvedPlaybackUri
        if (!uri.isNullOrBlank()) {
            if (previewPlayer.currentMediaItem == null) {
                val mediaItem = MediaItem.Builder()
                    .setUri(uri)
                    .apply {
                        if (!resolvedCacheKey.isNullOrBlank()) {
                            setCustomCacheKey(resolvedCacheKey)
                        }
                    }
                    .build()
                previewPlayer.setMediaItem(mediaItem)
                previewPlayer.prepare()
            }
            previewPlayer.playWhenReady = true
            previewPlayer.play()
        } else {
            isPreviewPlaying = false
        }
    }

    BackHandler {
        isPreviewPlaying = false
        onBack()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color(0xFF0F0F0F),
        contentColor = Color.White
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            isPreviewPlaying = false
                            onBack()
                        },
                        modifier = Modifier.testTag("sound_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Use sound \"${soundSpec.soundTitle}\" by @${soundSpec.authorUsername} on Vesper Shorts"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share sound"))
                        },
                        modifier = Modifier.testTag("sound_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share sound",
                            tint = Color.White
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("sound_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More options",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = Color(0xFF1F1F24)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Use this sound", color = Color.White) },
                                onClick = {
                                    menuExpanded = false
                                    isPreviewPlaying = false
                                    onUseThisSound(soundSpec)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isSaved) "Remove from Saved" else "Save sound",
                                        color = Color.White
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleSave()
                                }
                            )
                        }
                    }
                }

                // Sound Artwork & Metadata Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val thumbModel = rememberResolvedMediaModel(soundSpec.thumbRef, defaultExt = "jpg")
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF202026))
                            .border(1.dp, Color(0xFF32323A), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (thumbModel != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(thumbModel)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = soundSpec.soundTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = soundSpec.soundTitle.ifBlank { "Original sound" },
                            color = Color.White,
                            fontSize = 20.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VesperAvatar(
                                avatarUrl = soundSpec.thumbRef,
                                fallbackName = soundSpec.authorUsername,
                                size = 24.dp
                            )
                            Text(
                                text = creatorHandlesText,
                                color = Color(0xFFBDBDC4),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${formatYouTubeCount(matchingPosts.size.coerceAtLeast(1).toLong())} Shorts",
                            color = Color(0xFF9A9AA3),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // Preview & Save Buttons Row (Matching Screenshot)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { isPreviewPlaying = !isPreviewPlaying },
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF1E1E22),
                        border = BorderStroke(1.dp, Color(0xFF33333A)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("sound_preview_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isPreviewLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPreviewPlaying) "Pause preview" else "Preview sound",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPreviewPlaying) "Pause" else "Preview",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleSave,
                        shape = RoundedCornerShape(22.dp),
                        color = if (isSaved) Color(0xFF2D2D34) else Color(0xFF1E1E22),
                        border = BorderStroke(1.dp, if (isSaved) Color.White.copy(alpha = 0.55f) else Color(0xFF33333A)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("sound_save_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isSaved) "Saved" else "Save sound",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSaved) "Saved" else "Save",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // 3-Column Shorts Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(bottom = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("sound_shorts_grid")
                ) {
                    itemsIndexed(
                        items = matchingPosts,
                        key = { _, item -> item.resolvedPostId }
                    ) { index, item ->
                        val cardThumb = rememberResolvedMediaModel(
                            item.resolvedThumbRef.ifBlank { item.resolvedMediaRef },
                            defaultExt = "jpg"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(9f / 16f)
                                .background(Color(0xFF16161B))
                                .clickable {
                                    isPreviewPlaying = false
                                    onOpenPost(item)
                                }
                                .testTag("sound_grid_item_${item.resolvedPostId}")
                        ) {
                            if (cardThumb != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(cardThumb)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = item.resolvedTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (index == 0) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LibraryMusic,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "Template",
                                            color = Color.Black,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                        )
                                    )
                            )
                            Text(
                                text = "${formatYouTubeCount(item.viewsCount)} views",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Floating Red "Use this sound" Pill Button
            Surface(
                onClick = {
                    isPreviewPlaying = false
                    onUseThisSound(soundSpec)
                },
                shape = RoundedCornerShape(26.dp),
                color = YoutubeRed,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
                    .height(48.dp)
                    .testTag("use_this_sound_cta")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Use this sound",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}
