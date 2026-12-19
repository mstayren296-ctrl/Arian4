package com.example.ui.upload

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.SoundSpec
import com.example.data.UserProfile
import com.example.media.VideoInspectResult
import com.example.ui.UploadStatus
import com.example.ui.UploadTargetType
import com.example.ui.components.ActivePlayerCoordinator
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperTextField
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.YoutubeRed
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private val STUDIO_CATEGORIES = listOf("General", "Vlog", "Music", "Gaming", "Tech", "Comedy", "Education")
private val EDITOR_FILTERS = listOf("Original", "Vivid", "Warm", "Cinema", "B&W")
private val EDITOR_EFFECTS = listOf("None", "Glow", "Spotlight", "Retro")
private val EDITOR_STICKERS = listOf("🔥", "😍", "🎵", "🎬", "✨", "❤️", "😂", "💯")

private enum class StudioStep {
    CAMERA,
    EDITOR,
    DETAILS
}

private enum class EditorToolSheet {
    NONE,
    TRIM_EDIT,
    FILTERS,
    EFFECTS,
    STICKERS,
    SOUND,
    THUMBNAIL,
    VISIBILITY,
    AUDIENCE,
    DESCRIPTION,
    CATEGORY,
    FORMAT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadStudioModal(
    initialTargetType: UploadTargetType,
    uploadStatus: UploadStatus,
    userProfile: UserProfile? = null,
    initialSoundSpec: SoundSpec? = null,
    initialMusicUri: Uri? = null,
    initialMusicName: String = "",
    onInspectVideo: suspend (Uri) -> VideoInspectResult,
    onDismiss: () -> Unit,
    onResetStatus: () -> Unit,
    onPublish: (
        mediaUri: Uri?,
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
        soundSpec: SoundSpec?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentStep by remember { mutableStateOf(StudioStep.CAMERA) }
    var activeToolSheet by remember { mutableStateOf(EditorToolSheet.NONE) }
    var showTextOverlayDialog by remember { mutableStateOf(false) }

    var isPreviewActive by remember { mutableStateOf(true) }
    var targetType by remember(initialTargetType) { mutableStateOf(initialTargetType) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedIsVideo by remember { mutableStateOf(false) }
    var selectedIsGif by remember { mutableStateOf(false) }
    var isPreviewMuted by remember { mutableStateOf(false) }
    var detailsValidationError by remember { mutableStateOf<String?>(null) }

    var videoDurationMs by remember { mutableLongStateOf(0L) }
    var detectedAspectRatio by remember { mutableFloatStateOf(if (initialTargetType == UploadTargetType.SHORT_VIDEO) 9f / 16f else 16f / 9f) }
    var trimRangeSec by remember { mutableStateOf(0f..10f) }
    var extractedFrameFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var selectedFrameIdx by remember { mutableIntStateOf(0) }
    var customThumbUri by remember { mutableStateOf<Uri?>(null) }

    var activeSoundSpec by remember(initialSoundSpec) { mutableStateOf(initialSoundSpec) }
    var pickedMusicUri by remember(initialMusicUri) { mutableStateOf(initialMusicUri) }
    var pickedMusicName by remember(initialMusicName, initialSoundSpec) {
        mutableStateOf(
            initialMusicName.ifBlank { initialSoundSpec?.soundTitle.orEmpty() }
        )
    }
    var replaceOriginalAudio by remember { mutableStateOf(true) }

    // Editor visual overlays
    var overlayText by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Original") }
    var selectedEffect by remember { mutableStateOf("None") }
    var selectedSticker by remember { mutableStateOf("") }
    var captionsEnabled by remember { mutableStateOf(false) }

    // Step 3 Details fields
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var visibility by remember { mutableStateOf("Public") }
    var isMadeForKids by remember { mutableStateOf(false) }
    var submittedFrameFile by remember { mutableStateOf<File?>(null) }

    val handleCloseStudio: () -> Unit = {
        isPreviewActive = false
        ActivePlayerCoordinator.stopAllExcept()
        onResetStatus()
        onDismiss()
    }

    val handlePickedUri: (Uri?, Boolean?) -> Unit = { uri, hintedVideo ->
        if (uri != null) {
            selectedUri = uri
            val isGif = detectIsGif(context, uri)
            val isVid = if (isGif) false else (hintedVideo ?: detectIsVideo(context, uri))
            selectedIsVideo = isVid
            selectedIsGif = isGif
            detailsValidationError = null
            customThumbUri = null
            selectedFrameIdx = 0
            if (uploadStatus is UploadStatus.Error) {
                onResetStatus()
            }
            currentStep = StudioStep.EDITOR
            if (isVid) {
                scope.launch {
                    val info = onInspectVideo(uri)
                    videoDurationMs = info.durationMs
                    val totalSec = (info.durationMs / 1000f).coerceAtLeast(1f)
                    trimRangeSec = 0f..totalSec
                    extractedFrameFiles.forEach { runCatching { it.delete() } }
                    extractedFrameFiles = info.frameFiles

                    if (targetType == UploadTargetType.SHORT_VIDEO) {
                        if (info.durationMs > 90_000L && initialSoundSpec == null) {
                            targetType = UploadTargetType.LONG_VIDEO
                            detectedAspectRatio = 16f / 9f
                        } else {
                            detectedAspectRatio = 9f / 16f
                        }
                    } else if (targetType == UploadTargetType.LONG_VIDEO) {
                        detectedAspectRatio = 16f / 9f
                    } else {
                        if (info.isPortraitShort && info.durationMs <= 60_000L) {
                            targetType = UploadTargetType.SHORT_VIDEO
                            detectedAspectRatio = 9f / 16f
                        } else {
                            targetType = UploadTargetType.LONG_VIDEO
                            detectedAspectRatio = 16f / 9f
                        }
                    }
                }
            } else {
                videoDurationMs = 0L
                extractedFrameFiles = emptyList()
                targetType = UploadTargetType.BANNER
                detectedAspectRatio = detectImageAspectRatio(context, uri)
            }
        }
    }

    val postPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedIsGif = detectIsGif(context, uri)
            selectedIsVideo = false
            detectedAspectRatio = detectImageAspectRatio(context, uri)
            detailsValidationError = null
        }
    }

    val postGifPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedIsGif = true
            selectedIsVideo = false
            detectedAspectRatio = detectImageAspectRatio(context, uri)
            detailsValidationError = null
        }
    }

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
            activeSoundSpec = null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            isPreviewActive = false
            extractedFrameFiles.forEach { file ->
                if (file != submittedFrameFile) {
                    runCatching { file.delete() }
                }
            }
        }
    }

    Dialog(
        onDismissRequest = handleCloseStudio,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler {
            when (currentStep) {
                StudioStep.DETAILS -> currentStep = if (selectedUri == null) StudioStep.CAMERA else StudioStep.EDITOR
                StudioStep.EDITOR -> {
                    ActivePlayerCoordinator.stopAllExcept()
                    currentStep = StudioStep.CAMERA
                }
                StudioStep.CAMERA -> handleCloseStudio()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when (currentStep) {
                StudioStep.CAMERA -> {
                    CameraCaptureStep(
                        targetType = targetType,
                        attachedSoundLabel = pickedMusicName.ifBlank { activeSoundSpec?.soundTitle.orEmpty() },
                        onTargetTypeChange = { next ->
                            targetType = next
                            detectedAspectRatio = if (next == UploadTargetType.SHORT_VIDEO) 9f / 16f else 16f / 9f
                        },
                        onClose = handleCloseStudio,
                        onOpenSoundPicker = { activeToolSheet = EditorToolSheet.SOUND },
                        onCreateTextPost = {
                            selectedUri = null
                            selectedIsVideo = false
                            selectedIsGif = false
                            videoDurationMs = 0L
                            extractedFrameFiles = emptyList()
                            customThumbUri = null
                            detailsValidationError = null
                            targetType = UploadTargetType.BANNER
                            detectedAspectRatio = 16f / 9f
                            currentStep = StudioStep.DETAILS
                        },
                        onMediaCaptured = { uri, isVideoHint ->
                            handlePickedUri(uri, isVideoHint)
                        }
                    )
                }

                StudioStep.EDITOR -> {
                    ShortsEditorStep(
                        mediaUri = selectedUri,
                        isVideo = selectedIsVideo,
                        isGif = selectedIsGif,
                        isShort = targetType == UploadTargetType.SHORT_VIDEO,
                        isPreviewActive = isPreviewActive && currentStep == StudioStep.EDITOR,
                        isMuted = isPreviewMuted,
                        soundLabel = pickedMusicName.ifBlank { activeSoundSpec?.soundTitle.orEmpty() },
                        overlayText = overlayText,
                        selectedFilter = selectedFilter,
                        selectedEffect = selectedEffect,
                        selectedSticker = selectedSticker,
                        captionsEnabled = captionsEnabled,
                        onToggleMute = { isPreviewMuted = !isPreviewMuted },
                        onBack = {
                            ActivePlayerCoordinator.stopAllExcept()
                            currentStep = StudioStep.CAMERA
                        },
                        onOpenSound = { activeToolSheet = EditorToolSheet.SOUND },
                        onOpenText = { showTextOverlayDialog = true },
                        onOpenEffects = { activeToolSheet = EditorToolSheet.EFFECTS },
                        onOpenFilters = { activeToolSheet = EditorToolSheet.FILTERS },
                        onOpenStickers = { activeToolSheet = EditorToolSheet.STICKERS },
                        onToggleCaptions = { captionsEnabled = !captionsEnabled },
                        onOpenMore = { activeToolSheet = EditorToolSheet.TRIM_EDIT },
                        onOpenHelpEdit = { activeToolSheet = EditorToolSheet.TRIM_EDIT },
                        onNext = {
                            if (title.isBlank() && overlayText.isNotBlank()) {
                                title = overlayText
                            }
                            ActivePlayerCoordinator.stopAllExcept()
                            currentStep = StudioStep.DETAILS
                        }
                    )
                }

                StudioStep.DETAILS -> {
                    val durationSec = if (selectedIsVideo && videoDurationMs > 2000L) {
                        ((trimRangeSec.endInclusive - trimRangeSec.start).toInt()).coerceAtLeast(1)
                    } else {
                        (videoDurationMs / 1000L).toInt().coerceAtLeast(0)
                    }
                    val activeFrameFile = extractedFrameFiles.getOrNull(selectedFrameIdx)

                    AddDetailsStep(
                        targetType = targetType,
                        userProfile = userProfile,
                        mediaUri = selectedUri,
                        isGif = selectedIsGif,
                        customThumbUri = customThumbUri,
                        frameThumbFile = activeFrameFile,
                        durationSec = durationSec,
                        title = title,
                        caption = caption,
                        visibility = visibility,
                        isMadeForKids = isMadeForKids,
                        category = category,
                        soundLabel = pickedMusicName.ifBlank { activeSoundSpec?.soundTitle.orEmpty() },
                        validationError = detailsValidationError,
                        onTitleChange = {
                            title = it
                            detailsValidationError = null
                        },
                        onAppendHashtag = { tag ->
                            caption = if (caption.isBlank()) tag else if (caption.contains(tag)) caption else "$caption $tag"
                        },
                        onPickPostPhoto = {
                            postPhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickPostGif = {
                            postGifPickerLauncher.launch(arrayOf("image/gif"))
                        },
                        onClearMedia = {
                            selectedUri = null
                            selectedIsGif = false
                            selectedIsVideo = false
                            customThumbUri = null
                        },
                        onBack = {
                            currentStep = if (selectedUri == null) StudioStep.CAMERA else StudioStep.EDITOR
                        },
                        onEditThumbnail = { activeToolSheet = EditorToolSheet.THUMBNAIL },
                        onOpenVisibility = { activeToolSheet = EditorToolSheet.VISIBILITY },
                        onOpenAudience = { activeToolSheet = EditorToolSheet.AUDIENCE },
                        onOpenDescription = { activeToolSheet = EditorToolSheet.DESCRIPTION },
                        onOpenCategory = { activeToolSheet = EditorToolSheet.CATEGORY },
                        onOpenFormat = { activeToolSheet = EditorToolSheet.FORMAT },
                        onOpenSound = { activeToolSheet = EditorToolSheet.SOUND },
                        onPublishClick = {
                            val uri = selectedUri
                            if (uri == null && (targetType != UploadTargetType.BANNER || (title.isBlank() && caption.isBlank()))) {
                                detailsValidationError = "Write a post caption or choose a photo/GIF first."
                                return@AddDetailsStep
                            }
                            val trimStartMs = if (uri != null && selectedIsVideo && videoDurationMs > 2000L) {
                                (trimRangeSec.start * 1000f).toLong()
                            } else null
                            val trimEndMs = if (uri != null && selectedIsVideo && videoDurationMs > 2000L) {
                                (trimRangeSec.endInclusive * 1000f).toLong()
                            } else null
                            submittedFrameFile = activeFrameFile
                            isPreviewActive = false
                            ActivePlayerCoordinator.stopAllExcept()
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
                                activeFrameFile,
                                durationSec,
                                when (targetType) {
                                    UploadTargetType.SHORT_VIDEO -> 9f / 16f
                                    UploadTargetType.BANNER -> detectedAspectRatio
                                    UploadTargetType.LONG_VIDEO -> 16f / 9f
                                },
                                activeSoundSpec
                            )
                            onDismiss()
                        }
                    )
                }
            }

            if (showTextOverlayDialog) {
                var draftText by remember(overlayText) { mutableStateOf(overlayText) }
                AlertDialog(
                    onDismissRequest = { showTextOverlayDialog = false },
                    containerColor = Color(0xFF1A1A20),
                    titleContentColor = Color.White,
                    textContentColor = Color.White,
                    title = { Text("Add Text Overlay", fontWeight = FontWeight.Bold) },
                    text = {
                        VesperTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            label = "Text",
                            placeholder = "Write text on your video...",
                            modifier = Modifier.testTag("editor_text_dialog_input")
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                overlayText = draftText.trim()
                                showTextOverlayDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showTextOverlayDialog = false }) {
                            Text("Cancel", color = Color.White.copy(alpha = 0.7f))
                        }
                    }
                )
            }

            if (activeToolSheet != EditorToolSheet.NONE) {
                ModalBottomSheet(
                    onDismissRequest = { activeToolSheet = EditorToolSheet.NONE },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = Color(0xFF18181D),
                    contentColor = Color.White
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (activeToolSheet) {
                            EditorToolSheet.SOUND -> {
                                Text("Add sound", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                if (pickedMusicName.isNotBlank() || activeSoundSpec != null) {
                                    Surface(
                                        color = Color(0xFF24242C),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = YoutubeRed)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pickedMusicName.ifBlank { activeSoundSpec?.soundTitle ?: "Attached sound" },
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (replaceOriginalAudio) "Replaces original audio (Tap to mix)" else "Mixed with original audio (Tap to replace)",
                                                    color = Color(0xFFB5B5BE),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.clickable { replaceOriginalAudio = !replaceOriginalAudio }
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    pickedMusicUri = null
                                                    pickedMusicName = ""
                                                    activeSoundSpec = null
                                                }
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = "Remove sound", tint = Color.White)
                                            }
                                        }
                                    }
                                }
                                Button(
                                    onClick = { musicPickerLauncher.launch(arrayOf("audio/*")) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Black, contentColor = Color.White),
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth().height(46.dp)
                                ) {
                                    Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Choose Audio from Device", fontWeight = FontWeight.Bold)
                                }
                            }

                            EditorToolSheet.TRIM_EDIT -> {
                                Text("Edit & Trim", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                val totalSec = (videoDurationMs / 1000f).coerceAtLeast(1f)
                                if (selectedIsVideo && totalSec > 2f) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Clip range", color = Color(0xFFBDBDC4))
                                        Text(
                                            text = "${formatSec(trimRangeSec.start.roundToInt())} – ${formatSec(trimRangeSec.endInclusive.roundToInt())}",
                                            color = YoutubeRed,
                                            fontWeight = FontWeight.Bold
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
                                        colors = SliderDefaults.colors(thumbColor = YoutubeRed, activeTrackColor = YoutubeRed)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        UploadTargetType.SHORT_VIDEO to "Short (9:16)",
                                        UploadTargetType.LONG_VIDEO to "Video (16:9)",
                                        UploadTargetType.BANNER to "Post"
                                    ).forEach { (type, label) ->
                                        val selected = targetType == type
                                        OutlinedButton(
                                            onClick = { targetType = type },
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = if (selected) Color.White else Color.Transparent,
                                                contentColor = if (selected) Color.Black else Color.White
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(label, fontSize = 12.sp, maxLines = 1)
                                        }
                                    }
                                }
                                Button(
                                    onClick = { activeToolSheet = EditorToolSheet.NONE },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth().height(44.dp)
                                ) {
                                    Text("Done", fontWeight = FontWeight.Bold)
                                }
                            }

                            EditorToolSheet.FILTERS -> {
                                Text("Filters", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EDITOR_FILTERS.forEach { filter ->
                                        val active = selectedFilter == filter
                                        Surface(
                                            onClick = { selectedFilter = filter },
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (active) Color.White else Color(0xFF282830)
                                        ) {
                                            Text(
                                                text = filter,
                                                color = if (active) Color.Black else Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            EditorToolSheet.EFFECTS -> {
                                Text("Effects", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EDITOR_EFFECTS.forEach { effect ->
                                        val active = selectedEffect == effect
                                        Surface(
                                            onClick = { selectedEffect = effect },
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (active) Color.White else Color(0xFF282830)
                                        ) {
                                            Text(
                                                text = effect,
                                                color = if (active) Color.Black else Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            EditorToolSheet.STICKERS -> {
                                Text("Stickers", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            selectedSticker = ""
                                            activeToolSheet = EditorToolSheet.NONE
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFF282830)
                                    ) {
                                        Text("None", color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                                    }
                                    EDITOR_STICKERS.forEach { emoji ->
                                        Surface(
                                            onClick = {
                                                selectedSticker = emoji
                                                activeToolSheet = EditorToolSheet.NONE
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selectedSticker == emoji) Color.White else Color(0xFF282830)
                                        ) {
                                            Text(emoji, fontSize = 22.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                                        }
                                    }
                                }
                            }

                            EditorToolSheet.THUMBNAIL -> {
                                Text("Choose thumbnail", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 86.dp, height = 124.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF282830))
                                            .border(
                                                width = if (customThumbUri != null) 2.dp else 1.dp,
                                                color = if (customThumbUri != null) Color.White else Color(0xFF3E3E48),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                thumbPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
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
                                                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = Color.White)
                                                Spacer(Modifier.height(4.dp))
                                                Text("Gallery", fontSize = 11.sp, color = Color.White)
                                            }
                                        }
                                    }
                                    extractedFrameFiles.forEachIndexed { idx, file ->
                                        val isSel = customThumbUri == null && selectedFrameIdx == idx
                                        Box(
                                            modifier = Modifier
                                                .size(width = 86.dp, height = 124.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(
                                                    width = if (isSel) 2.dp else 1.dp,
                                                    color = if (isSel) Color.White else Color.Transparent,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    customThumbUri = null
                                                    selectedFrameIdx = idx
                                                    activeToolSheet = EditorToolSheet.NONE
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

                            EditorToolSheet.VISIBILITY -> {
                                Text("Set visibility", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                listOf(
                                    "Public" to "Anyone can search for and view",
                                    "Private" to "Only you can view"
                                ).forEach { (vis, desc) ->
                                    val selected = visibility == vis
                                    Surface(
                                        onClick = {
                                            visibility = vis
                                            activeToolSheet = EditorToolSheet.NONE
                                        },
                                        color = if (selected) Color(0xFF282830) else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (vis == "Public") Icons.Outlined.Public else Icons.Outlined.Lock,
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(vis, fontWeight = FontWeight.Bold, color = Color.White)
                                                Text(desc, color = Color(0xFFB5B5BE), style = MaterialTheme.typography.bodySmall)
                                            }
                                            if (selected) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                                            }
                                        }
                                    }
                                }
                            }

                            EditorToolSheet.AUDIENCE -> {
                                Text("Select audience", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                listOf(
                                    false to "No, it's not Made for Kids",
                                    true to "Yes, it's Made for Kids"
                                ).forEach { (kids, label) ->
                                    val selected = isMadeForKids == kids
                                    Surface(
                                        onClick = {
                                            isMadeForKids = kids
                                            activeToolSheet = EditorToolSheet.NONE
                                        },
                                        color = if (selected) Color(0xFF282830) else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(label, modifier = Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.SemiBold)
                                            if (selected) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                                            }
                                        }
                                    }
                                }
                            }

                            EditorToolSheet.DESCRIPTION -> {
                                Text("Add description", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                VesperTextField(
                                    value = caption,
                                    onValueChange = { caption = it },
                                    label = "Description & Hashtags",
                                    placeholder = "Tell viewers about your video...",
                                    singleLine = false,
                                    maxLines = 4,
                                    modifier = Modifier.testTag("details_description_input")
                                )
                                Button(
                                    onClick = { activeToolSheet = EditorToolSheet.NONE },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth().height(44.dp)
                                ) {
                                    Text("Done", fontWeight = FontWeight.Bold)
                                }
                            }

                            EditorToolSheet.CATEGORY -> {
                                Text("Category", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    STUDIO_CATEGORIES.forEach { cat ->
                                        val selected = category == cat
                                        Surface(
                                            onClick = {
                                                category = cat
                                                activeToolSheet = EditorToolSheet.NONE
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (selected) Color.White else Color(0xFF282830)
                                        ) {
                                            Text(
                                                text = cat,
                                                color = if (selected) Color.Black else Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            EditorToolSheet.FORMAT -> {
                                Text("Format", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                listOf(
                                    UploadTargetType.SHORT_VIDEO to "Short (9:16)",
                                    UploadTargetType.LONG_VIDEO to "Video (16:9)",
                                    UploadTargetType.BANNER to "Post (Photo)"
                                ).forEach { (type, label) ->
                                    val selected = targetType == type
                                    Surface(
                                        onClick = {
                                            targetType = type
                                            activeToolSheet = EditorToolSheet.NONE
                                        },
                                        color = if (selected) Color(0xFF282830) else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(label, modifier = Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.SemiBold)
                                            if (selected) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
                                            }
                                        }
                                    }
                                }
                            }

                            EditorToolSheet.NONE -> Unit
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortsEditorStep(
    mediaUri: Uri?,
    isVideo: Boolean,
    isGif: Boolean = false,
    isShort: Boolean,
    isPreviewActive: Boolean,
    isMuted: Boolean,
    soundLabel: String,
    overlayText: String,
    selectedFilter: String,
    selectedEffect: String,
    selectedSticker: String,
    captionsEnabled: Boolean,
    onToggleMute: () -> Unit,
    onBack: () -> Unit,
    onOpenSound: () -> Unit,
    onOpenText: () -> Unit,
    onOpenEffects: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenStickers: () -> Unit,
    onToggleCaptions: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenHelpEdit: () -> Unit,
    onNext: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Fullscreen Preview Canvas
        if (mediaUri != null) {
            if (isVideo) {
                VesperVideoPlayer(
                    videoUrl = mediaUri.toString(),
                    isActive = isPreviewActive,
                    keepPlayerAlive = isPreviewActive,
                    playerOwnerTag = "shorts_editor_preview",
                    isMuted = isMuted,
                    onToggleMute = onToggleMute,
                    showControls = false,
                    allowBackgroundAudio = false,
                    cropToFill = isShort,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = mediaUri,
                    contentDescription = if (isGif) "Selected GIF preview" else "Selected photo preview",
                    contentScale = if (isGif || !isShort) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (isGif) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .statusBarsPadding()
                            .padding(start = 14.dp, top = 64.dp)
                    ) {
                        Text(
                            text = "GIF",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Subtle visual filter / effect tint
        val filterTint = when (selectedFilter) {
            "Vivid" -> Color(0x18FF4081)
            "Warm" -> Color(0x22FFA726)
            "Cinema" -> Color(0x2400897B)
            "B&W" -> Color(0x55212121)
            else -> Color.Transparent
        }
        if (filterTint != Color.Transparent) {
            Box(modifier = Modifier.fillMaxSize().background(filterTint))
        }
        if (selectedEffect == "Spotlight") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                        )
                    )
            )
        } else if (selectedEffect == "Glow") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }

        // User Text / Sticker Overlays
        if (overlayText.isNotBlank() || selectedSticker.isNotBlank()) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedSticker.isNotBlank()) {
                    Text(text = selectedSticker, fontSize = 48.sp)
                }
                if (overlayText.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = overlayText,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (captionsEnabled) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 128.dp)
            ) {
                Text(
                    text = overlayText.ifBlank { "Auto captions enabled" },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        // Top Bar: Circular Back + "Add sound" Pill + Top Right "Next" Button
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .testTag("editor_back_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.50f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to camera",
                        tint = Color.White
                    )
                }
            }

            Surface(
                onClick = onOpenSound,
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.54f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .height(40.dp)
                    .testTag("editor_add_sound_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = soundLabel.ifBlank { "Add sound" },
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 130.dp)
                    )
                }
            }

            // High-visibility Top-Right "Next" Button (Like YouTube Shorts & TikTok!)
            Surface(
                onClick = onNext,
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .height(48.dp)
                    .testTag("editor_top_next_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Next",
                        color = Color.Black,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black
                    )
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Next",
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Right-side Vertical Glass Rail with Left Labels (Matching Screenshot 2!)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(26.dp),
                    modifier = Modifier.padding(end = 10.dp)
                ) {
                    EditorSideLabel("Text", onClick = onOpenText)
                    EditorSideLabel("Effects", onClick = onOpenEffects)
                    EditorSideLabel("Filters", onClick = onOpenFilters)
                    EditorSideLabel("Stickers", onClick = onOpenStickers)
                    EditorSideLabel("Captions", onClick = onToggleCaptions)
                    EditorSideLabel("More", onClick = onOpenMore)
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color.Black.copy(alpha = 0.52f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        EditorRailIcon(
                            icon = Icons.Outlined.Title,
                            contentDescription = "Text",
                            active = overlayText.isNotBlank(),
                            onClick = onOpenText,
                            testTag = "editor_rail_text"
                        )
                        EditorRailIcon(
                            icon = Icons.Outlined.AutoAwesome,
                            contentDescription = "Effects",
                            active = selectedEffect != "None",
                            onClick = onOpenEffects,
                            testTag = "editor_rail_effects"
                        )
                        EditorRailIcon(
                            icon = Icons.Outlined.Tune,
                            contentDescription = "Filters",
                            active = selectedFilter != "Original",
                            onClick = onOpenFilters,
                            testTag = "editor_rail_filters"
                        )
                        EditorRailIcon(
                            icon = Icons.Outlined.EmojiEmotions,
                            contentDescription = "Stickers",
                            active = selectedSticker.isNotBlank(),
                            onClick = onOpenStickers,
                            testTag = "editor_rail_stickers"
                        )
                        EditorRailIcon(
                            icon = Icons.Outlined.ClosedCaption,
                            contentDescription = "Captions",
                            active = captionsEnabled,
                            onClick = onToggleCaptions,
                            testTag = "editor_rail_captions"
                        )
                        EditorRailIcon(
                            icon = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "More",
                            active = false,
                            onClick = onOpenMore,
                            testTag = "editor_rail_more"
                        )
                    }
                }
            }
        }

        // Bottom Area: "Help me edit" Pill + [ Edit ] [ Next ] Bar (Elevated 96dp high above Navigation Bar!)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 96.dp, top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                onClick = onOpenHelpEdit,
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.58f),
                modifier = Modifier
                    .height(42.dp)
                    .testTag("editor_help_me_edit_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCut,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Help me edit",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onOpenHelpEdit,
                    shape = RoundedCornerShape(30.dp),
                    color = Color(0xFF27272A),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(60.dp)
                        .testTag("editor_edit_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCut,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Edit",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }
                }

                Surface(
                    onClick = onNext,
                    shape = RoundedCornerShape(30.dp),
                    color = Color.White,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .weight(1.1f)
                        .height(60.dp)
                        .testTag("editor_next_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Next",
                            color = Color.Black,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorSideLabel(
    label: String,
    onClick: () -> Unit
) {
    Text(
        text = label,
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun EditorRailIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = if (active) YoutubeRed else Color.White,
        modifier = Modifier
            .size(24.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    )
}

@Composable
private fun AddDetailsStep(
    targetType: UploadTargetType,
    userProfile: UserProfile?,
    mediaUri: Uri?,
    isGif: Boolean = false,
    customThumbUri: Uri?,
    frameThumbFile: File?,
    durationSec: Int,
    title: String,
    caption: String,
    visibility: String,
    isMadeForKids: Boolean,
    category: String,
    soundLabel: String,
    validationError: String? = null,
    onTitleChange: (String) -> Unit,
    onAppendHashtag: (String) -> Unit,
    onPickPostPhoto: () -> Unit = {},
    onPickPostGif: () -> Unit = {},
    onClearMedia: () -> Unit = {},
    onBack: () -> Unit,
    onEditThumbnail: () -> Unit,
    onOpenVisibility: () -> Unit,
    onOpenAudience: () -> Unit,
    onOpenDescription: () -> Unit,
    onOpenCategory: () -> Unit,
    onOpenFormat: () -> Unit,
    onOpenSound: () -> Unit,
    onPublishClick: () -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onBackground
    val secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = bgColor,
        contentColor = textColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Header: Back arrow + Title + Top Upload/Publish Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("details_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = textColor
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (targetType == UploadTargetType.BANNER) "Create post" else "Add details",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onPublishClick,
                    colors = ButtonDefaults.buttonColors(containerColor = YoutubeRed, contentColor = Color.White),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(46.dp)
                        .padding(end = 6.dp)
                        .testTag("details_top_publish_button")
                ) {
                    Text(
                        text = when (targetType) {
                            UploadTargetType.SHORT_VIDEO -> "Upload"
                            UploadTargetType.LONG_VIDEO -> "Upload"
                            UploadTargetType.BANNER -> "Publish"
                        },
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Thumbnail + Caption Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    val thumbModel: Any? = customThumbUri ?: frameThumbFile ?: mediaUri
                    val thumbWidth = if (targetType == UploadTargetType.SHORT_VIDEO) 94.dp else 128.dp
                    val thumbHeight = if (targetType == UploadTargetType.SHORT_VIDEO) 136.dp else 88.dp

                    Box(
                        modifier = Modifier
                            .size(width = thumbWidth, height = thumbHeight)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E1E24))
                            .clickable {
                                if (mediaUri == null && targetType == UploadTargetType.BANNER) {
                                    onPickPostPhoto()
                                } else {
                                    onEditThumbnail()
                                }
                            }
                            .testTag("details_edit_thumbnail_box"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (thumbModel != null) {
                            AsyncImage(
                                model = thumbModel,
                                contentDescription = if (isGif) "GIF preview" else "Thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (targetType == UploadTargetType.BANNER) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.7f))
                                        .clickable(onClick = onClearMedia)
                                        .testTag("details_clear_media_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove photo or GIF",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.62f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit thumbnail",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (isGif) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.76f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "GIF",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddPhotoAlternate,
                                    contentDescription = "Add Photo or GIF",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = "Photo / GIF",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (durationSec > 0) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = formatSec(durationSec),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                            if (title.isEmpty()) {
                                Text(
                                    text = when (targetType) {
                                        UploadTargetType.SHORT_VIDEO -> "Caption your Short"
                                        UploadTargetType.BANNER -> "Share an update, photo, or GIF..."
                                        UploadTargetType.LONG_VIDEO -> "Create a title"
                                    },
                                    color = secondaryColor,
                                    fontSize = 16.sp
                                )
                            }
                            BasicTextField(
                                value = title,
                                onValueChange = onTitleChange,
                                textStyle = TextStyle(
                                    color = textColor,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                cursorBrush = SolidColor(textColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("details_title_input")
                            )
                        }

                        if (targetType == UploadTargetType.BANNER) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    onClick = onPickPostPhoto,
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.testTag("details_attach_photo_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "Attach photo", tint = textColor, modifier = Modifier.size(15.dp))
                                        Text("Photo", color = textColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Surface(
                                    onClick = onPickPostGif,
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.testTag("details_attach_gif_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Outlined.GifBox, contentDescription = "Attach GIF", tint = textColor, modifier = Modifier.size(15.dp))
                                        Text("GIF", color = textColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("#shorts", "#viral", "#music", "#gaming", "#vlog", "#vesper").forEach { tag ->
                                val used = caption.contains(tag, ignoreCase = true)
                                Surface(
                                    onClick = { onAppendHashtag(tag) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (used) Color.Black else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                ) {
                                    Text(
                                        text = tag,
                                        color = if (used) Color.White else textColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                // Creator Profile Identity Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VesperAvatar(
                        avatarUrl = userProfile?.resolvedAvatarRef.orEmpty(),
                        fallbackName = userProfile?.fullName ?: "Vesper Member",
                        size = 40.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = userProfile?.fullName?.ifBlank { "Vesper Member" } ?: "Vesper Member",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = textColor
                        )
                        Text(
                            text = "@${userProfile?.username?.ifBlank { "member" } ?: "member"}",
                            fontSize = 13.sp,
                            color = secondaryColor
                        )
                    }
                }

                // Details Settings Rows
                DetailsSettingRow(
                    icon = if (visibility.equals("Private", ignoreCase = true)) Icons.Outlined.Lock else Icons.Outlined.Public,
                    label = "Visibility",
                    value = visibility,
                    onClick = onOpenVisibility,
                    testTag = "details_visibility_row"
                )
                DetailsSettingRow(
                    icon = Icons.Outlined.Group,
                    label = "Audience",
                    value = if (isMadeForKids) "Yes, it's Made for Kids" else "No, it's not Made for Kids",
                    onClick = onOpenAudience,
                    testTag = "details_audience_row"
                )
                DetailsSettingRow(
                    icon = Icons.Outlined.Description,
                    label = if (caption.isBlank()) "Add description" else "Description",
                    value = caption.ifBlank { null },
                    onClick = onOpenDescription,
                    testTag = "details_description_row"
                )
                DetailsSettingRow(
                    icon = Icons.Outlined.SmartDisplay,
                    label = "Format",
                    value = when (targetType) {
                        UploadTargetType.SHORT_VIDEO -> "Short (9:16)"
                        UploadTargetType.LONG_VIDEO -> "Video (16:9)"
                        UploadTargetType.BANNER -> when {
                            mediaUri == null -> "Post (Text)"
                            isGif -> "Post (GIF)"
                            else -> "Post (Photo)"
                        }
                    },
                    onClick = onOpenFormat,
                    testTag = "details_format_row"
                )
                DetailsSettingRow(
                    icon = Icons.Outlined.Category,
                    label = "Category",
                    value = category,
                    onClick = onOpenCategory,
                    testTag = "details_category_row"
                )
                DetailsSettingRow(
                    icon = Icons.Outlined.MusicNote,
                    label = "Sound",
                    value = soundLabel.ifBlank { "Original sound" },
                    onClick = onOpenSound,
                    testTag = "details_sound_row"
                )

                Spacer(Modifier.height(16.dp))
            }

            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError,
                    color = YoutubeRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }

            // Bottom Pinned Publish/Upload Button (Elevated 96dp above navigation bar!)
            Surface(
                onClick = onPublishClick,
                shape = RoundedCornerShape(30.dp),
                color = Color(0xFF0F0F12),
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.35f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 96.dp, top = 8.dp)
                    .height(60.dp)
                    .testTag("studio_publish_button")
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (targetType) {
                            UploadTargetType.SHORT_VIDEO -> "Upload Short"
                            UploadTargetType.LONG_VIDEO -> "Upload Video"
                            UploadTargetType.BANNER -> if (isGif) "Publish GIF Post" else "Publish Post"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailsSettingRow(
    icon: ImageVector,
    label: String,
    value: String?,
    onClick: () -> Unit,
    testTag: String
) {
    val textColor = MaterialTheme.colorScheme.onBackground
    val secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = textColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            if (!value.isNullOrBlank()) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = secondaryColor
                )
                Text(
                    text = value,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = label,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor
                )
            }
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = textColor.copy(alpha = 0.7f),
            modifier = Modifier.size(22.dp)
        )
    }
}

private fun formatSec(totalSec: Int): String {
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%d:%02d".format(mins, secs)
}

private fun detectIsGif(context: Context, uri: Uri): Boolean {
    val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
    if (mime.contains("gif")) return true
    val name = resolveDisplayName(context, uri).lowercase()
    return name.endsWith(".gif")
}

private fun detectImageAspectRatio(context: Context, uri: Uri): Float {
    return runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
        val w = opts.outWidth
        val h = opts.outHeight
        if (w > 0 && h > 0) (w.toFloat() / h.toFloat()).coerceIn(0.65f, 2.0f) else (4f / 3f)
    }.getOrDefault(4f / 3f)
}

private fun detectIsVideo(context: Context, uri: Uri): Boolean {
    val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
    if (mime.contains("gif")) return false
    if (mime.startsWith("video")) return true
    if (mime.startsWith("image")) return false

    val name = resolveDisplayName(context, uri).lowercase()
    if (name.endsWith(".gif")) return false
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
