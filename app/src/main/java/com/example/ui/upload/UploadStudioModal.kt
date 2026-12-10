package com.example.ui.upload

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.HistoryToggleOff
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.media.VideoCompressionEngine
import com.example.media.VideoInspectResult
import com.example.ui.UploadStatus
import com.example.ui.UploadTargetType
import com.example.ui.components.ShimmeringLuxuryButton
import com.example.ui.components.VesperTextField
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseSilk
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private val STUDIO_CATEGORIES = listOf("General", "Vlog", "Music", "Gaming", "Tech", "Comedy", "Education")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadStudioModal(
    initialTargetType: UploadTargetType,
    uploadStatus: UploadStatus,
    onInspectVideo: suspend (Uri) -> VideoInspectResult,
    onDismiss: () -> Unit,
    onResetStatus: () -> Unit,
    onPublish: (
        mediaUri: Uri,
        isVideoHint: Boolean?,
        targetType: UploadTargetType,
        title: String,
        captionOrDescription: String,
        category: String,
        visibility: String,
        trimStartMs: Long?,
        trimEndMs: Long?,
        musicUri: Uri?,
        replaceOriginalAudio: Boolean,
        customThumbUri: Uri?,
        selectedFrameThumbFile: File?,
        durationSec: Int,
        aspectRatio: Float,
        productTitle: String,
        productPrice: Double?,
        productCategory: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isPreviewActive by remember { mutableStateOf(true) }
    var targetType by remember(initialTargetType) { mutableStateOf(initialTargetType) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedIsVideo by remember { mutableStateOf(false) }
    var selectedFileName by remember { mutableStateOf("") }
    var selectedFileBytes by remember { mutableLongStateOf(0L) }
    var isPreviewMuted by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    var videoDurationMs by remember { mutableLongStateOf(0L) }
    var detectedAspectRatio by remember { mutableFloatStateOf(16f / 9f) }
    var trimRangeSec by remember { mutableStateOf(0f..10f) }
    var extractedFrameFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var selectedFrameIdx by remember { mutableIntStateOf(0) }
    var customThumbUri by remember { mutableStateOf<Uri?>(null) }

    var pickedMusicUri by remember { mutableStateOf<Uri?>(null) }
    var pickedMusicName by remember { mutableStateOf("") }
    var replaceOriginalAudio by remember { mutableStateOf(true) }

    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var visibility by remember { mutableStateOf("Public") }

    var productTitle by remember { mutableStateOf("") }
    var productPriceText by remember { mutableStateOf("") }
    var productCategory by remember { mutableStateOf("Atelier") }

    var localError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            isPreviewActive = false
            extractedFrameFiles.forEach { runCatching { it.delete() } }
        }
    }

    val handlePickedUri: (Uri?, Boolean?) -> Unit = { uri, hintedVideo ->
        if (uri != null) {
            selectedUri = uri
            val isVid = hintedVideo ?: detectIsVideo(context, uri)
            selectedIsVideo = isVid
            selectedFileName = resolveDisplayName(context, uri)
            selectedFileBytes = resolveFileSizeBytes(context, uri)
            customThumbUri = null
            selectedFrameIdx = 0
            localError = null
            if (uploadStatus is UploadStatus.Error) {
                onResetStatus()
            }
            if (isVid) {
                scope.launch {
                    val info = onInspectVideo(uri)
                    videoDurationMs = info.durationMs
                    detectedAspectRatio = info.aspectRatio
                    val totalSec = (info.durationMs / 1000f).coerceAtLeast(1f)
                    trimRangeSec = 0f..totalSec
                    extractedFrameFiles.forEach { runCatching { it.delete() } }
                    extractedFrameFiles = info.frameFiles
                    if (targetType == UploadTargetType.LONG_VIDEO || targetType == UploadTargetType.SHORT_VIDEO) {
                        targetType = if (info.isPortraitShort) UploadTargetType.SHORT_VIDEO else UploadTargetType.LONG_VIDEO
                    }
                }
            } else {
                videoDurationMs = 0L
                extractedFrameFiles = emptyList()
            }
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedUri(uri, true) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedUri(uri, false) }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> handlePickedUri(uri, null) }

    val thumbPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            customThumbUri = uri
        }
    }

    val musicPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedMusicUri = uri
            pickedMusicName = resolveDisplayName(context, uri)
        }
    }

    val cameraVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            handlePickedUri(uri, true)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val outDir = File(context.cacheDir, "camera_capture").apply { mkdirs() }
            val videoFile = File(outDir, "vesper_cam_${System.currentTimeMillis()}.mp4")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                videoFile
            )
            pendingCameraUri = uri
            cameraVideoLauncher.launch(uri)
        } else {
            localError = "Camera permission is needed to record video."
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            isPreviewActive = false
            onResetStatus()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = IvoryText,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = YoutubeRed
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Creator Upload Studio",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = IvoryText
                    )
                }
                IconButton(
                    onClick = {
                        isPreviewActive = false
                        onDismiss()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close studio", tint = MutedSilver)
                }
            }

            // Type Selector Chips (Long 16:9 / Short 9:16 / Story / Product)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioTypeChip(
                    label = "Video 16:9",
                    icon = Icons.Outlined.SmartDisplay,
                    selected = targetType == UploadTargetType.LONG_VIDEO,
                    onClick = {
                        targetType = UploadTargetType.LONG_VIDEO
                        detectedAspectRatio = 16f / 9f
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_type_long_video")
                )
                StudioTypeChip(
                    label = "Short 9:16",
                    icon = Icons.Outlined.MovieCreation,
                    selected = targetType == UploadTargetType.SHORT_VIDEO,
                    onClick = {
                        targetType = UploadTargetType.SHORT_VIDEO
                        detectedAspectRatio = 9f / 16f
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_type_short_video")
                )
                StudioTypeChip(
                    label = "Story",
                    icon = Icons.Outlined.HistoryToggleOff,
                    selected = targetType == UploadTargetType.STORY_24H,
                    onClick = { targetType = UploadTargetType.STORY_24H },
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("studio_type_story")
                )
                StudioTypeChip(
                    label = "Shop",
                    icon = Icons.Outlined.Storefront,
                    selected = targetType == UploadTargetType.SHOP_PRODUCT,
                    onClick = { targetType = UploadTargetType.SHOP_PRODUCT },
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("studio_type_product")
                )
            }

            // Live Media Preview Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianElevated)
                    .border(1.dp, if (selectedUri != null) YoutubeRed.copy(alpha = 0.65f) else GlassBorder, RoundedCornerShape(16.dp))
                    .clickable {
                        if (selectedUri == null) {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    }
                    .testTag("studio_pick_media_box"),
                contentAlignment = Alignment.Center
            ) {
                val previewUri = selectedUri
                if (previewUri != null) {
                    if (selectedIsVideo) {
                        VesperVideoPlayer(
                            videoUrl = previewUri.toString(),
                            isActive = isPreviewActive,
                            isMuted = isPreviewMuted,
                            onToggleMute = { isPreviewMuted = !isPreviewMuted },
                            showControls = true,
                            allowBackgroundAudio = false,
                            cropToFill = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AsyncImage(
                            model = previewUri,
                            contentDescription = "Selected media preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (selectedFileName.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            val sizeStr = if (selectedFileBytes > 0L) " • ${VideoCompressionEngine.formatMb(selectedFileBytes)}" else ""
                            Text(
                                text = "$selectedFileName$sizeStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PermMedia,
                            contentDescription = null,
                            tint = YoutubeRed,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Select Video or Photo to Upload",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText
                        )
                        Text(
                            text = "Auto-detects 16:9 Long Video or 9:16 Short • Stored on Telegram Cloud",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                    }
                }
            }

            // Compact 36dp Media Picker Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, YoutubeRed.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = ObsidianElevated, contentColor = YoutubeRed),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).height(36.dp).testTag("studio_pick_video_button")
                ) {
                    Icon(Icons.Outlined.Videocam, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Video", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        runCatching {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                val outDir = File(context.cacheDir, "camera_capture").apply { mkdirs() }
                                val videoFile = File(outDir, "vesper_cam_${System.currentTimeMillis()}.mp4")
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", videoFile)
                                pendingCameraUri = uri
                                cameraVideoLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }.onFailure { e -> localError = "Camera error: ${e.message}" }
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = ObsidianElevated, contentColor = IvoryText),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).height(36.dp).testTag("studio_record_camera_button")
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Cam", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = ObsidianElevated, contentColor = IvoryText),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).height(36.dp).testTag("studio_pick_photo_button")
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Photo", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { documentPickerLauncher.launch(arrayOf("video/*", "image/*")) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = ObsidianElevated, contentColor = MutedSilver),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).height(36.dp).testTag("studio_browse_files_button")
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Files", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            // Video Trimmer + Mobile Music + Custom Thumbnail Tools (shown when a video is selected)
            AnimatedVisibility(visible = selectedUri != null && selectedIsVideo) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val totalSec = (videoDurationMs / 1000f).coerceAtLeast(1f)
                    if (totalSec > 2f) {
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.ContentCut, contentDescription = null, tint = YoutubeRed, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Trim Video", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = IvoryText)
                                    }
                                    Text(
                                        text = "${formatSec(trimRangeSec.start.roundToInt())} – ${formatSec(trimRangeSec.endInclusive.roundToInt())}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = YoutubeRed
                                    )
                                }
                                RangeSlider(
                                    value = trimRangeSec,
                                    onValueChange = { next ->
                                        if (next.endInclusive - next.start >= 1f) {
                                            trimRangeSec = next
                                        }
                                    },
                                    valueRange = 0f..totalSec,
                                    colors = SliderDefaults.colors(
                                        thumbColor = YoutubeRed,
                                        activeTrackColor = YoutubeRed
                                    ),
                                    modifier = Modifier.height(28.dp)
                                )
                            }
                        }
                    }

                    // Add Mobile Music Row
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = YoutubeRed, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (pickedMusicUri != null) pickedMusicName else "Add Music from Phone",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (pickedMusicUri != null) {
                                        Text(
                                            text = if (replaceOriginalAudio) "Replaces original audio" else "Mixed with video audio",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedSilver,
                                            modifier = Modifier.clickable { replaceOriginalAudio = !replaceOriginalAudio }
                                        )
                                    }
                                }
                            }
                            if (pickedMusicUri != null) {
                                IconButton(
                                    onClick = {
                                        pickedMusicUri = null
                                        pickedMusicName = ""
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove music", tint = RubyError, modifier = Modifier.size(16.dp))
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { musicPickerLauncher.launch(arrayOf("audio/*")) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp).testTag("studio_pick_music_button")
                                ) {
                                    Text("Pick Audio", style = MaterialTheme.typography.labelSmall, color = YoutubeRed)
                                }
                            }
                        }
                    }

                    // Custom Thumbnail Picker & Auto-Extracted Frames
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Thumbnail (Custom or Video Frame)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = IvoryText
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(86.dp)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ObsidianElevated)
                                    .border(
                                        width = if (customThumbUri != null) 2.dp else 1.dp,
                                        color = if (customThumbUri != null) YoutubeRed else GlassBorder,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        thumbPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                    .testTag("studio_custom_thumb_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (customThumbUri != null) {
                                    AsyncImage(
                                        model = customThumbUri,
                                        contentDescription = "Custom thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = YoutubeRed, modifier = Modifier.size(18.dp))
                                        Text("Custom", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                                    }
                                }
                            }

                            extractedFrameFiles.forEachIndexed { idx, file ->
                                val isSelected = customThumbUri == null && selectedFrameIdx == idx
                                Box(
                                    modifier = Modifier
                                        .width(86.dp)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) YoutubeRed else GlassBorder,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            customThumbUri = null
                                            selectedFrameIdx = idx
                                        }
                                ) {
                                    AsyncImage(
                                        model = file,
                                        contentDescription = "Frame ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (targetType == UploadTargetType.SHOP_PRODUCT) {
                VesperTextField(
                    value = productTitle,
                    onValueChange = { productTitle = it },
                    label = "Product Title",
                    placeholder = "Obsidian Cashmere Trench",
                    modifier = Modifier.testTag("studio_product_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    VesperTextField(
                        value = productPriceText,
                        onValueChange = { productPriceText = it },
                        label = "Price (USD)",
                        placeholder = "480.00",
                        modifier = Modifier.weight(1f).testTag("studio_product_price_input")
                    )
                    VesperTextField(
                        value = productCategory,
                        onValueChange = { productCategory = it },
                        label = "Category",
                        placeholder = "Atelier",
                        modifier = Modifier.weight(1f).testTag("studio_product_category_input")
                    )
                }
            } else if (targetType == UploadTargetType.LONG_VIDEO || targetType == UploadTargetType.SHORT_VIDEO) {
                VesperTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Video Title",
                    placeholder = "Give your video a catchy title...",
                    modifier = Modifier.testTag("studio_title_input")
                )
            }

            VesperTextField(
                value = caption,
                onValueChange = { caption = it },
                label = if (targetType == UploadTargetType.SHOP_PRODUCT) "Product Description" else "Description / Caption",
                placeholder = "Tell viewers about your video...",
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.testTag("studio_caption_input")
            )

            if (targetType == UploadTargetType.LONG_VIDEO || targetType == UploadTargetType.SHORT_VIDEO) {
                // Category Chips + Visibility Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    STUDIO_CATEGORIES.forEach { cat ->
                        val active = category == cat
                        Surface(
                            color = if (active) YoutubeRed else ObsidianElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = if (!active) BorderStroke(1.dp, GlassBorder) else null,
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { category = cat }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) Color.White else MutedSilver
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Public" to Icons.Outlined.Public, "Private" to Icons.Outlined.Lock).forEach { (vis, icon) ->
                        val active = visibility == vis
                        Surface(
                            color = if (active) YoutubeRed.copy(alpha = 0.12f) else ObsidianElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) YoutubeRed else GlassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { visibility = vis }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(icon, contentDescription = null, tint = if (active) YoutubeRed else MutedSilver, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = vis,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) YoutubeRed else MutedSilver
                                )
                            }
                        }
                    }
                }
            }

            localError?.let {
                Surface(
                    color = RubyError.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RubyError.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RubyError,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            ShimmeringLuxuryButton(
                text = when (targetType) {
                    UploadTargetType.LONG_VIDEO -> "Publish Long Video (16:9)"
                    UploadTargetType.SHORT_VIDEO -> "Publish Short (9:16)"
                    UploadTargetType.STORY_24H -> "Publish 24h Story"
                    UploadTargetType.SHOP_PRODUCT -> "List in Atelier"
                },
                isLoading = false,
                onClick = {
                    localError = null
                    val uri = selectedUri
                    if (uri == null) {
                        localError = "Please select or record a video or photo first."
                        return@ShimmeringLuxuryButton
                    }
                    val parsedPrice = if (targetType == UploadTargetType.SHOP_PRODUCT) {
                        val p = productPriceText.toDoubleOrNull()
                        if (productTitle.isBlank() || p == null || p <= 0.0) {
                            localError = "Enter a valid product title and positive price."
                            return@ShimmeringLuxuryButton
                        }
                        p
                    } else null

                    val trimStartMs = if (selectedIsVideo && videoDurationMs > 2000L) {
                        (trimRangeSec.start * 1000f).toLong()
                    } else null
                    val trimEndMs = if (selectedIsVideo && videoDurationMs > 2000L) {
                        (trimRangeSec.endInclusive * 1000f).toLong()
                    } else null
                    val trimmedSec = if (trimStartMs != null && trimEndMs != null) {
                        ((trimEndMs - trimStartMs) / 1000L).toInt().coerceAtLeast(1)
                    } else {
                        (videoDurationMs / 1000L).toInt().coerceAtLeast(0)
                    }
                    val frameThumb = extractedFrameFiles.getOrNull(selectedFrameIdx)

                    isPreviewActive = false
                    onPublish(
                        uri,
                        selectedIsVideo,
                        targetType,
                        title,
                        caption,
                        category,
                        visibility,
                        trimStartMs,
                        trimEndMs,
                        pickedMusicUri,
                        replaceOriginalAudio,
                        customThumbUri,
                        frameThumb,
                        trimmedSec,
                        if (targetType == UploadTargetType.SHORT_VIDEO) 9f / 16f else detectedAspectRatio,
                        productTitle,
                        parsedPrice,
                        productCategory
                    )
                    onDismiss()
                },
                testTag = "studio_publish_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun formatSec(totalSec: Int): String {
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%d:%02d".format(mins, secs)
}

private fun resolveFileSizeBytes(context: Context, uri: Uri): Long {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !cursor.isNull(idx)) {
                    return cursor.getLong(idx)
                }
            }
        }
    }
    return 0L
}

private fun detectIsVideo(context: Context, uri: Uri): Boolean {
    val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
    if (mime.startsWith("video")) return true
    if (mime.startsWith("image")) return false

    val name = resolveDisplayName(context, uri).lowercase()
    if (name.endsWith(".mp4") || name.endsWith(".mov") || name.endsWith(".mkv") ||
        name.endsWith(".webm") || name.endsWith(".3gp") || name.endsWith(".m4v")
    ) {
        return true
    }

    return runCatching {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(context, uri)
        val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
        retriever.release()
        hasVideo == "yes"
    }.getOrDefault(false)
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val value = cursor.getString(idx)
                    if (!value.isNullOrBlank()) return value
                }
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "Selected media"
}

@Composable
private fun StudioTypeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) YoutubeRed.copy(alpha = 0.14f) else ObsidianElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) YoutubeRed else GlassBorder),
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) YoutubeRed else MutedSilver,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) YoutubeRed else MutedSilver,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
