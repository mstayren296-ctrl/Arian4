package com.example.ui.components

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import androidx.media3.exoplayer.DefaultLoadControl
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Ensures only a single ExoPlayer instance across the entire app can ever hold
 * active playback/audio focus at the same time.
 */
object ActivePlayerCoordinator {
    @Volatile
    private var activePlayer: ExoPlayer? = null

    @Volatile
    private var activeOwnerTag: String = ""

    fun claimPlayback(player: ExoPlayer, ownerTag: String) {
        synchronized(this) {
            val prev = activePlayer
            if (prev != null && prev !== player) {
                runCatching {
                    prev.playWhenReady = false
                    prev.pause()
                }
            }
            activePlayer = player
            activeOwnerTag = ownerTag
        }
    }

    fun releaseIfMatches(player: ExoPlayer?) {
        if (player == null) return
        synchronized(this) {
            if (activePlayer === player) {
                activePlayer = null
                activeOwnerTag = ""
            }
        }
    }

    fun stopAllExcept(ownerTag: String = "") {
        synchronized(this) {
            val prev = activePlayer
            if (prev != null && (ownerTag.isBlank() || activeOwnerTag != ownerTag)) {
                runCatching {
                    prev.playWhenReady = false
                    prev.pause()
                }
                if (ownerTag.isBlank()) {
                    activePlayer = null
                    activeOwnerTag = ""
                }
            }
        }
    }
}

private enum class QualityPreset(val label: String, val maxW: Int, val maxH: Int) {
    AUTO("Auto", Int.MAX_VALUE, Int.MAX_VALUE),
    P1080("1080p", 1920, 1080),
    P720("720p", 1280, 720),
    P480("480p", 854, 480),
    P360("360p", 640, 360)
}

@OptIn(UnstableApi::class)
@Composable
fun VesperVideoPlayer(
    videoUrl: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    keepPlayerAlive: Boolean = isActive,
    playerOwnerTag: String = "video_${videoUrl.hashCode()}",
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
    externalPaused: Boolean? = null,
    onPausedChanged: ((Boolean) -> Unit)? = null,
    initialPositionMs: Long = 0L,
    onPositionUpdate: ((Long) -> Unit)? = null,
    seekToRequestMs: Long? = null,
    onSeekConsumed: (() -> Unit)? = null,
    onWatchMinuteTick: ((Long) -> Unit)? = null,
    onViewQualified30s: (() -> Unit)? = null,
    onDoubleTapCenter: (() -> Unit)? = null,
    showBottomProgressBar: Boolean = false,
    allowTapToTogglePlayPause: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mediaCache = remember(context) { TelegramMediaCache.getInstance(context) }

    var internalPaused by remember(videoUrl) { mutableStateOf(false) }
    val isManuallyPaused = externalPaused ?: internalPaused
    val latestManuallyPaused by rememberUpdatedState(isManuallyPaused)
    val latestOnPausedChanged by rememberUpdatedState(onPausedChanged)
    val latestAllowTapToToggle by rememberUpdatedState(allowTapToTogglePlayPause)
    val latestOnDoubleTapCenter by rememberUpdatedState(onDoubleTapCenter)
    fun setPaused(paused: Boolean) {
        internalPaused = paused
        latestOnPausedChanged?.invoke(paused)
    }
    fun togglePaused() {
        setPaused(!latestManuallyPaused)
    }

    var isBuffering by remember(videoUrl) { mutableStateOf(true) }
    var playerError by remember(videoUrl) { mutableStateOf<String?>(null) }
    var resolvedSource by remember(videoUrl) { mutableStateOf<ResolvedVideoPlaybackSource?>(null) }

    var playbackSpeed by remember(videoUrl) { mutableFloatStateOf(1f) }
    var isHolding2x by remember(videoUrl) { mutableStateOf(false) }
    var selectedQuality by remember(videoUrl) { mutableStateOf(QualityPreset.AUTO) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var showCaptions by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var seekFeedbackText by remember { mutableStateOf<String?>(null) }
    var currentPosMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var durationMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var isSeekingSlider by remember { mutableStateOf(false) }
    var sliderDragFraction by remember { mutableFloatStateOf(0f) }
    var seekPreviewBitmap by remember(videoUrl) { mutableStateOf<Bitmap?>(null) }
    var accumulatedWatchMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var accumulatedViewMs by remember(videoUrl) { mutableLongStateOf(0L) }
    var hasQualifiedView by remember(videoUrl) { mutableStateOf(false) }

    LaunchedEffect(videoUrl) {
        isBuffering = true
        playerError = null
        resolvedSource = null
        seekPreviewBitmap = null
        mediaCache.resolveVideoSource(videoUrl)
            .onSuccess { source ->
                resolvedSource = source
            }
            .onFailure { err ->
                isBuffering = false
                playerError = err.localizedMessage ?: "Unable to resolve video stream."
            }
    }

    val activeSource = if (keepPlayerAlive) resolvedSource else null
    val exoPlayer = remember(activeSource, keepPlayerAlive) {
        if (activeSource == null || !keepPlayerAlive) {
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

            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    2_500,  // minBufferMs
                    12_000, // maxBufferMs
                    400,    // bufferForPlaybackMs (fast start)
                    900     // bufferForPlaybackAfterRebufferMs
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()

            ExoPlayer.Builder(context)
                .setLoadControl(loadControl)
                .setMediaSourceFactory(DefaultMediaSourceFactory(mediaCache.videoCacheDataSourceFactory))
                .build()
                .apply {
                    setMediaItem(mediaItem)
                    if (initialPositionMs > 0L) {
                        seekTo(initialPositionMs)
                    }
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

    LaunchedEffect(exoPlayer, playbackSpeed, isHolding2x) {
        val effectiveSpeed = if (isHolding2x) 2f else playbackSpeed
        exoPlayer?.playbackParameters = PlaybackParameters(effectiveSpeed)
    }

    LaunchedEffect(exoPlayer, selectedQuality) {
        val player = exoPlayer ?: return@LaunchedEffect
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setMaxVideoSize(selectedQuality.maxW, selectedQuality.maxH)
            .build()
    }

    LaunchedEffect(exoPlayer, isActive, isManuallyPaused) {
        val player = exoPlayer ?: return@LaunchedEffect
        val shouldPlay = isActive && !isManuallyPaused
        if (shouldPlay) {
            ActivePlayerCoordinator.claimPlayback(player, playerOwnerTag)
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            } else if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            player.playWhenReady = true
            player.play()
        } else {
            player.playWhenReady = false
            player.pause()
        }
    }

    LaunchedEffect(exoPlayer, seekToRequestMs) {
        val player = exoPlayer ?: return@LaunchedEffect
        val targetMs = seekToRequestMs ?: return@LaunchedEffect
        player.seekTo(targetMs.coerceAtLeast(0L))
        currentPosMs = targetMs.coerceAtLeast(0L)
        onSeekConsumed?.invoke()
    }

    // Periodic progress, 30-second view qualification, & watch-time tracker
    LaunchedEffect(exoPlayer, isActive, isManuallyPaused) {
        val player = exoPlayer ?: return@LaunchedEffect
        while (true) {
            val needsPositionUi = !isSeekingSlider && (
                (showFullYouTubeControls && controlsVisible) ||
                    showBottomProgressBar ||
                    showCaptions ||
                    onPositionUpdate != null
                )
            if (needsPositionUi) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                if (pos != currentPosMs) {
                    currentPosMs = pos
                }
                onPositionUpdate?.invoke(pos)
                val d = player.duration
                if (d > 0L && d != durationMs) durationMs = d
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

    // Throttled Seekbar Frame Preview extraction while user drags scrubber
    val previewQuantizedSec = remember(isSeekingSlider, sliderDragFraction, durationMs) {
        if (!isSeekingSlider || durationMs <= 0L) -1L
        else ((sliderDragFraction * durationMs).toLong() / 2000L) * 2L
    }
    LaunchedEffect(activeSource?.playbackUri, previewQuantizedSec) {
        if (!isSeekingSlider || previewQuantizedSec < 0L) return@LaunchedEffect
        val uri = activeSource?.playbackUri ?: return@LaunchedEffect
        val frame = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            runCatching {
                if (uri.startsWith("http://", true) || uri.startsWith("https://", true)) {
                    retriever.setDataSource(uri, emptyMap())
                } else {
                    retriever.setDataSource(uri)
                }
                retriever.getFrameAtTime(
                    previewQuantizedSec * 1_000_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )
            }.getOrNull().also {
                runCatching { retriever.release() }
            }
        }
        if (frame != null) {
            seekPreviewBitmap = frame
        }
    }

    // Auto-hide full YouTube overlay controls after 3.5s
    LaunchedEffect(controlsVisible, showFullYouTubeControls, isManuallyPaused, isSeekingSlider, showQualityMenu) {
        if (showFullYouTubeControls && controlsVisible && !isManuallyPaused && !isSeekingSlider && !showQualityMenu) {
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
                        player?.playWhenReady = false
                        player?.pause()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (player != null && isActive && !latestManuallyPaused) {
                        ActivePlayerCoordinator.claimPlayback(player, playerOwnerTag)
                        if (player.playbackState == Player.STATE_IDLE) {
                            player.prepare()
                        }
                        player.playWhenReady = true
                        player.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            ActivePlayerCoordinator.releaseIfMatches(player)
            runCatching {
                player?.playWhenReady = false
                player?.pause()
                player?.stop()
                player?.release()
            }
        }
    }

    val captionChunks = remember(captionsText) {
        val words = captionsText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) emptyList()
        else words.chunked(8).map { it.joinToString(" ") }
    }
    val activeCaptionLine = remember(captionChunks, currentPosMs) {
        if (captionChunks.isEmpty()) ""
        else captionChunks[((currentPosMs / 4000L).toInt()).coerceIn(0, captionChunks.lastIndex)]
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
                                togglePaused()
                            }
                        },
                        onLongPress = {
                            isHolding2x = true
                            seekFeedbackText = "2x Speed"
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (isHolding2x) {
                                isHolding2x = false
                            }
                        }
                    )
                } else if (latestAllowTapToToggle || latestOnDoubleTapCenter != null) {
                    detectTapGestures(
                        onTap = {
                            if (latestAllowTapToToggle) {
                                togglePaused()
                            }
                        },
                        onDoubleTap = { latestOnDoubleTapCenter?.invoke() }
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

        if (isBuffering && playerError == null && keepPlayerAlive) {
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

        // Timed Auto-Captions overlay (CC)
        if (showCaptions && activeCaptionLine.isNotBlank()) {
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = if (showFullYouTubeControls) 52.dp else 14.dp)
            ) {
                Text(
                    text = activeCaptionLine,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // Seekbar Frame Preview popup while scrubbing
        if (showFullYouTubeControls && isSeekingSlider) {
            val previewMs = (sliderDragFraction * durationMs.coerceAtLeast(1L)).toLong()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 58.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        seekPreviewBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Frame preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(124.dp)
                                    .height(70.dp)
                            )
                        }
                        Text(
                            text = formatTimeMs(previewMs),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Double-tap seek / 2x speed feedback pill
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
                visible = controlsVisible || isSeekingSlider,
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
                                    Color.Black.copy(alpha = 0.56f),
                                    Color.Black.copy(alpha = 0.14f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                ) {
                    // Top bar controls (Minimize, Quality, Ambient, Captions, Speed, Mute)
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
                                modifier = Modifier.testTag("player_minimize_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Minimize player",
                                    tint = Color.White
                                )
                            }
                        } else {
                            Spacer(Modifier.width(38.dp))
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Quality selector
                            Box {
                                Surface(
                                    color = if (selectedQuality != QualityPreset.AUTO) YoutubeRed.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showQualityMenu = true }
                                        .testTag("player_quality_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.HighQuality,
                                            contentDescription = "Video quality",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = selectedQuality.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showQualityMenu,
                                    onDismissRequest = { showQualityMenu = false }
                                ) {
                                    QualityPreset.entries.forEach { preset ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (preset == selectedQuality) "${preset.label} (Active)" else preset.label,
                                                    fontWeight = if (preset == selectedQuality) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                selectedQuality = preset
                                                showQualityMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (onToggleAmbientMode != null) {
                                Surface(
                                    color = if (ambientModeEnabled) YoutubeRed.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onToggleAmbientMode)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LightMode,
                                        contentDescription = "Ambient mode",
                                        tint = Color.White,
                                        modifier = Modifier.padding(6.dp).size(15.dp)
                                    )
                                }
                            }

                            Surface(
                                color = if (showCaptions) YoutubeRed.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showCaptions = !showCaptions }
                                    .testTag("player_captions_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ClosedCaption,
                                    contentDescription = "Toggle captions",
                                    tint = Color.White,
                                    modifier = Modifier.padding(6.dp).size(15.dp)
                                )
                            }

                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val speeds = listOf(0.25f, 0.5f, 1f, 1.25f, 1.5f, 2f)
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
                                    onClick = onToggleMute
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
                            }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FastRewind,
                                    contentDescription = "Rewind 10 seconds",
                                    tint = Color.White
                                )
                            }
                        }

                        IconButton(
                            onClick = { togglePaused() },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.62f))
                        ) {
                            Icon(
                                imageVector = if (isManuallyPaused || !isActive) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (isManuallyPaused) "Play" else "Pause",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                val p = exoPlayer ?: return@IconButton
                                val maxDur = p.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                p.seekTo((p.currentPosition + 10_000L).coerceAtMost(maxDur))
                                seekFeedbackText = "+10s"
                            }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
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
                                    modifier = Modifier.testTag("player_fullscreen_button")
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
                IconButton(onClick = { togglePaused() }) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isManuallyPaused || !isActive) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (isManuallyPaused) "Play video" else "Pause video",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (onToggleMute != null) {
                    IconButton(onClick = onToggleMute) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isMuted) "Unmute video" else "Mute video",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (allowTapToTogglePlayPause && isManuallyPaused && playerError == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable { togglePaused() }
                    .testTag("player_center_resume_button"),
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
