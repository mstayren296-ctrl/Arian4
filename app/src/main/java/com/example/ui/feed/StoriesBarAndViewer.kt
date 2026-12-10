package com.example.ui.feed

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.StoryItem
import com.example.data.UserProfile
import com.example.data.rememberResolvedMediaModel
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LuxuryGradientBrush
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import java.util.concurrent.TimeUnit

@Composable
fun StoriesBar(
    stories: List<StoryItem>,
    currentUser: UserProfile?,
    currentUserId: String,
    onAddStoryClick: () -> Unit,
    onStoryClick: (startIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "add_story_pill") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable(onClick = onAddStoryClick)
                    .testTag("add_story_button")
            ) {
                Box(
                    modifier = Modifier.size(66.dp),
                    contentAlignment = Alignment.Center
                ) {
                    VesperAvatar(
                        avatarUrl = currentUser?.resolvedAvatarRef.orEmpty(),
                        fallbackName = currentUser?.fullName ?: "You",
                        size = 62.dp,
                        hasActiveStoryRing = false
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(LuxuryGradientBrush)
                            .border(2.dp, ObsidianVoid, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add 24h story",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.empty_stories_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChampagneGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        itemsIndexed(
            items = stories,
            key = { _, story -> story.id.ifBlank { story.resolvedMediaRef } }
        ) { index, story ->
            val viewed = story.viewerIds.contains(currentUserId)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable { onStoryClick(index) }
                    .testTag("story_item_$index")
            ) {
                VesperAvatar(
                    avatarUrl = story.userAvatarUrl.ifBlank {
                        if (story.mediaType == "image") story.resolvedMediaRef else ""
                    },
                    fallbackName = story.username.ifBlank { story.userFullName },
                    size = 66.dp,
                    hasActiveStoryRing = true,
                    isViewed = viewed
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "@${story.username.ifBlank { "member" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (viewed) MutedSilver else IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun FullscreenStoryViewer(
    stories: List<StoryItem>,
    initialIndex: Int,
    onStoryViewed: (StoryItem) -> Unit,
    onDismiss: () -> Unit
) {
    if (stories.isEmpty()) {
        onDismiss()
        return
    }
    var currentIndex by remember { mutableIntStateOf(initialIndex.coerceIn(0, stories.lastIndex)) }
    var isPaused by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    val activeStory = stories[currentIndex]

    val progressAnim = remember(currentIndex) { Animatable(0f) }

    LaunchedEffect(activeStory.id) {
        onStoryViewed(activeStory)
    }

    LaunchedEffect(currentIndex, isPaused) {
        if (!isPaused) {
            val remainingRatio = (1f - progressAnim.value).coerceAtLeast(0f)
            val totalDurationMs = if (activeStory.mediaType == "video") 10000 else 5500
            val duration = (totalDurationMs * remainingRatio).toInt().coerceAtLeast(100)
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = duration, easing = LinearEasing)
            )
            if (currentIndex < stories.lastIndex) {
                currentIndex += 1
            } else {
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
                .pointerInput(currentIndex, stories.size) {
                    detectTapGestures(
                        onPress = {
                            isPaused = true
                            tryAwaitRelease()
                            isPaused = false
                        },
                        onTap = { offset ->
                            if (offset.x < size.width * 0.35f) {
                                if (currentIndex > 0) {
                                    currentIndex -= 1
                                }
                            } else {
                                if (currentIndex < stories.lastIndex) {
                                    currentIndex += 1
                                } else {
                                    onDismiss()
                                }
                            }
                        }
                    )
                }
        ) {
            if (activeStory.mediaType == "video") {
                VesperVideoPlayer(
                    videoUrl = activeStory.resolvedMediaRef,
                    isActive = !isPaused,
                    isMuted = isMuted,
                    onToggleMute = { isMuted = !isMuted },
                    showControls = true,
                    cropToFill = true,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val storyImageModel = rememberResolvedMediaModel(activeStory.resolvedMediaRef, defaultExt = "jpg")
                AsyncImage(
                    model = storyImageModel,
                    contentDescription = activeStory.caption.ifBlank { "Story media" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Top gradient scrim for readability
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(ObsidianVoid.copy(alpha = 0.78f), Color.Transparent)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                // Segmented Progress Bars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    stories.forEachIndexed { idx, _ ->
                        val fraction = when {
                            idx < currentIndex -> 1f
                            idx == currentIndex -> progressAnim.value
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.28f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .height(3.dp)
                                    .background(ChampagneGold)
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
                        avatarUrl = activeStory.userAvatarUrl,
                        fallbackName = activeStory.username,
                        size = 40.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "@${activeStory.username}",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatStoryAge(activeStory.createdAt?.toDate()?.time),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(ObsidianElevated.copy(alpha = 0.6f))
                            .border(1.dp, GlassBorder, CircleShape)
                            .testTag("close_story_viewer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close story viewer",
                            tint = IvoryText
                        )
                    }
                }
            }

            if (activeStory.caption.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.85f))
                            )
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 20.dp, vertical = 28.dp)
                ) {
                    Text(
                        text = activeStory.caption,
                        style = MaterialTheme.typography.bodyLarge,
                        color = IvoryText
                    )
                }
            }
        }
    }
}

private fun formatStoryAge(createdMillis: Long?): String {
    if (createdMillis == null) return "Just now • 24h"
    val diff = (System.currentTimeMillis() - createdMillis).coerceAtLeast(0L)
    val mins = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    return when {
        mins < 1 -> "Just now • 24h"
        mins < 60 -> "${mins}m ago"
        else -> "${hours}h ago"
    }
}
