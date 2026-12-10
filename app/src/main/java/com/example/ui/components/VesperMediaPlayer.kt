package com.example.ui.components

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.ResolvedVideoPlaybackSource
import com.example.data.TelegramMediaCache
import com.example.data.VIEW_QUALIFIED_THRESHOLD_MS
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VesperVideoPlayer(
    videoUrl: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    isMuted: Boolean = true,
    onToggleMute: (() -> Unit)? = null,
    showControls: Boolean = true,
    showFullYouTubeControls: Boolean = false,
    cropToFill: Boolean = true,
    allowBackgroundAudio: Boolean = false,
    captionsText: String = "",
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onMinimize: (() -> Unit)? = null,
    ambientModeEnabled: Boolean = false,
    onToggleAmbientMode: (() -> Unit)? = null,
    onWatchMinuteTick: ((Long) -> Unit)? = null,
    onViewQualified30s: (() -> Unit)? = null,
    onDoubleTapCenter: (() -> Unit)? = null,
    showBottomProgressBar: Boolean = false,
    allowTapToTogglePlayPause: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mediaCache = remember(context) { TelegramMediaCache.getInstance(context) }

    var isManuallyPaused by remember(videoUrl) { mutableStateOf(false) }
    var isBuffering by remember(videoUrl) { mutableStateOf(true) }
    var playerError by remember(videoUrl) { mutableStateOf<String?>(null) }
    var resolvedSource by remember(videoUrl) { mutableStateOf<ResolvedVideoPlaybackSource?>(null) }

    var playbackSpeed by remember(videoUrl) { mutableFloatStateOf(1f) }
    var showCaptions by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var seekFeedbackText by remember { mutableStateOf<String?>(null) }
    var currentPosMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var durationMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var isSeekingSlider by remember { mutableStateOf(false) }
    var sliderDragFraction by remember { mutableFloatStateOf(0f) }
    var accumulatedWatchMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var accumulatedViewMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var hasQualifiedView by remember(videoUrl) { mutableStateOf(false) }

    LaunchedEffect(videoUrl) {
        isBuffering = true
        playerError = null
        resolvedSource = null
        mediaCache.resolveVideoSource(videoUrl)
            .onSuccess { source ->
                resolvedSource = source
            }
            .onFailure { err ->
                isBuffering = false
                playerError = err.localizedMessage ?: "Unable to resolve video stream."
            }
    }

    val activeSource = resolvedSource
    val exoPlayer = remember(activeSource) {
        if (activeSource == null) {
            null
        } else {
            val mediaItem = MediaItem.Builder()
                .setUri(activeSource.playbackUri)
                .apply {
                    if (!activeSource.cacheKey.isNullOrBlank()) {
                        setCustomCacheKey(activeSource.cacheKey)
                    }
                }
                .build()

            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(mediaCache.videoCacheDataSourceFactory))
                .build()
                .apply {
                    setMediaItem(mediaItem)
                    repeatMode = if (showFullYouTubeControls) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
                    volume = if (isMuted) 0f else 1f
                    prepare()
                }
        }
    }

    LaunchedEffect(exoPlayer) {
        val player = exoPlayer ?: return@LaunchedEffect
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playerError = null
                    durationMs = player.duration.coerceAtLeast(0L)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playerError = error.localizedMessage ?: "Unable to play video."
            }
        })
    }

    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(exoPlayer, playbackSpeed) {
        exoPlayer?.playbackParameters = PlaybackParameters(playbackSpeed)
    }

    LaunchedEffect(exoPlayer, isActive, isManuallyPaused) {
        exoPlayer?.playWhenReady = isActive && !isManuallyPaused
    }

    // Periodic progress, 30-second view qualification, & watch-time tracker
    LaunchedEffect(exoPlayer, isActive, isManuallyPaused) {
        val player = exoPlayer ?: return@LaunchedEffect
        while (true) {
            if (!isSeekingSlider) {
                currentPosMs = player.currentPosition.coerceAtLeast(0L)
                val d = player.duration
                if (d > 0L) durationMs = d
            }
            if (player.isPlaying && isActive && !isManuallyPaused) {
                if (!hasQualifiedView && onViewQualified30s != null) {
                    accumulatedViewMs += 500L
                    if (accumulatedViewMs >= VIEW_QUALIFIED_THRESHOLD_MS) {
                        hasQualifiedView = true
                        onViewQualified30s()
                    }
                }
                if (onWatchMinuteTick != null) {
                    accumulatedWatchMs += 500L
                    if (accumulatedWatchMs >= 60_000L) {
                        accumulatedWatchMs -= 60_000L
                        onWatchMinuteTick(1L)
                    }
                }
            }
            delay(500L)
        }
    }

    // Auto-hide full YouTube overlay controls after 3.5s
    LaunchedEffect(controlsVisible, showFullYouTubeControls, isManuallyPaused) {
        if (showFullYouTubeControls && controlsVisible && !isManuallyPaused) {
            delay(3500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(seekFeedbackText) {
        if (seekFeedbackText != null) {
            delay(850L)
            seekFeedbackText = null
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer, allowBackgroundAudio) {
        val player = exoPlayer
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    if (!allowBackgroundAudio) {
                        player?.pause()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (isActive && !isManuallyPaused) {
                        player?.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player?.playWhenReady = false
            player?.stop()
            player?.release()
        }
    }

    Box(
        modifier = modifier
            .background(Color(0xFF0E0E11))
            .pointerInput(exoPlayer, showFullYouTubeControls) {
                if (showFullYouTubeControls) {
                    detectTapGestures(
                        onTap = { controlsVisible = !controlsVisible },
                        onDoubleTap = { offset ->
                            val player = exoPlayer ?: return@detectTapGestures
                            val width = size.width.toFloat().coerceAtLeast(1f)
                            if (offset.x < width * 0.35f) {
                                val target = (player.currentPosition - 10_000L).coerceAtLeast(0L)
                                player.seekTo(target)
                                seekFeedbackText = "-10s"
                            } else if (offset.x > width * 0.65f) {
                                val maxDur = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                val target = (player.currentPosition + 10_000L).coerceAtMost(maxDur)
                                player.seekTo(target)
                                seekFeedbackText = "+10s"
                            } else {
                                isManuallyPaused = !isManuallyPaused
                            }
                        }
                    )
                } else if (allowTapToTogglePlayPause || onDoubleTapCenter != null) {
                    detectTapGestures(
                        onTap = {
                            if (allowTapToTogglePlayPause) {
                                isManuallyPaused = !isManuallyPaused
                            }
                        },
                        onDoubleTap = { onDoubleTapCenter?.invoke() }
                    )
                }
            }
    ) {
        if (exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx)
                        .inflate(R.layout.vesper_player_view, null, false) as PlayerView
                    view.apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = if (cropToFill) {
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        } else {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { playerView ->
                    if (playerView.player !== exoPlayer) {
                        playerView.player = exoPlayer
                    }
                    playerView.resizeMode = if (cropToFill) {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isBuffering && playerError == null) {
            CircularProgressIndicator(
                color = YoutubeRed,
                strokeWidth = 2.5.dp,
                modifier = Modifier
                    .size(34.dp)
                    .align(Alignment.Center)
            )
        }

        if (playerError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = RubyError,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = playerError ?: "Video playback error",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Captions overlay
        if (showCaptions && captionsText.isNotBlank()) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = if (showFullYouTubeControls) 48.dp else 14.dp)
            ) {
                Text(
                    text = captionsText.take(120),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Double-tap seek feedback pill
        AnimatedVisibility(
            visible = seekFeedbackText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (seekFeedbackText?.startsWith("-") == true) {
                            Icons.Filled.FastRewind
                        } else {
                            Icons.Filled.FastForward
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = seekFeedbackText.orEmpty(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }

        if (showFullYouTubeControls) {
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.52f),
                                    Color.Black.copy(alpha = 0.16f),
                                    Color.Black.copy(alpha = 0.68f)
                                )
                            )
                        )
                ) {
                    // Top bar controls (Minimize, Ambient, Captions, Speed, Mute)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onMinimize != null) {
                            IconButton(
                                onClick = onMinimize,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("player_minimize_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Minimize player",
                                    tint = Color.White
                                )
                            }
                        } else {
                            Spacer(Modifier.width(40.dp))
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onToggleAmbientMode != null) {
                                Surface(
                                    color = if (ambientModeEnabled) YoutubeRed.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onToggleAmbientMode)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LightMode,
                                        contentDescription = "Ambient mode",
                                        tint = Color.White,
                                        modifier = Modifier.padding(6.dp).size(16.dp)
                                    )
                                }
                            }

                            Surface(
                                color = if (showCaptions) YoutubeRed.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showCaptions = !showCaptions }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ClosedCaption,
                                    contentDescription = "Toggle captions",
                                    tint = Color.White,
                                    modifier = Modifier.padding(6.dp).size(16.dp)
                                )
                            }

                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val speeds = listOf(0.5f, 1f, 1.25f, 1.5f, 2f)
                                        val nextIdx = (speeds.indexOf(playbackSpeed) + 1) % speeds.size
                                        playbackSpeed = speeds[nextIdx]
                                    }
                                    .testTag("player_speed_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Speed,
                                        contentDescription = "Playback speed",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "${playbackSpeed}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }

                            if (onToggleMute != null) {
                                IconButton(
                                    onClick = onToggleMute,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = if (isMuted) "Unmute" else "Mute",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Center Play/Pause + -10s/+10s controls
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val p = exoPlayer ?: return@IconButton
                                p.seekTo((p.currentPosition - 10_000L).coerceAtLeast(0L))
                                seekFeedbackText = "-10s"
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FastRewind,
                                contentDescription = "Rewind 10 seconds",
                                tint = Color.White
                            )
                        }

                        IconButton(
                            onClick = { isManuallyPaused = !isManuallyPaused },
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.62f))
                        ) {
                            Icon(
                                imageVector = if (isManuallyPaused || !isActive) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (isManuallyPaused) "Play" else "Pause",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                val p = exoPlayer ?: return@IconButton
                                val maxDur = p.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                p.seekTo((p.currentPosition + 10_000L).coerceAtMost(maxDur))
                                seekFeedbackText = "+10s"
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FastForward,
                                contentDescription = "Forward 10 seconds",
                                tint = Color.White
                            )
                        }
                    }

                    // Bottom Scrubber + Timestamp + Fullscreen button
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        val safeDur = durationMs.coerceAtLeast(1L)
                        val displayFraction = if (isSeekingSlider) {
                            sliderDragFraction
                        } else {
                            (currentPosMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
                        }
                        Slider(
                            value = displayFraction,
                            onValueChange = { frac ->
                                isSeekingSlider = true
                                sliderDragFraction = frac
                            },
                            onValueChangeFinished = {
                                val target = (sliderDragFraction * safeDur).toLong()
                                exoPlayer?.seekTo(target)
                                currentPosMs = target
                                isSeekingSlider = false
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = YoutubeRed,
                                activeTrackColor = YoutubeRed,
                                inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val shownPos = if (isSeekingSlider) (sliderDragFraction * safeDur).toLong() else currentPosMs
                            Text(
                                text = "${formatTimeMs(shownPos)} / ${formatTimeMs(durationMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = Color.White
                            )
                            if (onToggleFullscreen != null) {
                                IconButton(
                                    onClick = onToggleFullscreen,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("player_fullscreen_button")
                                ) {
                                    Icon(
                                        imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                        contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (showControls) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                IconButton(
                    onClick = { isManuallyPaused = !isManuallyPaused },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isManuallyPaused || !isActive) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = if (isManuallyPaused) "Play video" else "Pause video",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (onToggleMute != null) {
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isMuted) "Unmute video" else "Mute video",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (allowTapToTogglePlayPause && isManuallyPaused && playerError == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Paused, tap to play",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        if (showBottomProgressBar) {
            val fraction = if (durationMs > 0L) {
                (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.28f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(2.dp)
                        .background(YoutubeRed)
                )
            }
        }
    }
}

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}
