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
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.media.VideoCompressionEngine
import java.io.File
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.HistoryToggleOff
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.UploadStatus
import com.example.ui.UploadTargetType
import com.example.ui.components.ShimmeringLuxuryButton
import com.example.ui.components.VesperTextField
import com.example.ui.components.VesperVideoPlayer
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LuxuryGradientBrush
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseSilk
import com.example.ui.theme.RubyError
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadStudioModal(
    initialTargetType: UploadTargetType,
    currentPreset: String,
    currentApiKey: String,
    currentApiSecret: String,
    uploadStatus: UploadStatus,
    onDismiss: () -> Unit,
    onResetStatus: () -> Unit,
    onPublish: (
        mediaUri: Uri,
        isVideoHint: Boolean?,
        targetType: UploadTargetType,
        captionOrDescription: String,
        isReel: Boolean,
        productTitle: String,
        productPrice: Double?,
        productCategory: String,
        presetOverride: String,
        apiKeyOverride: String,
        apiSecretOverride: String
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var targetType by remember(initialTargetType) { mutableStateOf(initialTargetType) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedIsVideo by remember { mutableStateOf(false) }
    var selectedFileName by remember { mutableStateOf("") }
    var selectedFileBytes by remember { mutableLongStateOf(0L) }
    var isPreviewMuted by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    var caption by remember { mutableStateOf("") }
    var publishAsReel by remember { mutableStateOf(true) }
    var productTitle by remember { mutableStateOf("") }
    var productPriceText by remember { mutableStateOf("") }
    var productCategory by remember { mutableStateOf("Atelier") }

    var useSignedUpload by remember {
        mutableStateOf(currentApiKey.isNotBlank() && currentApiSecret.isNotBlank())
    }
    var presetInput by remember(currentPreset) { mutableStateOf(currentPreset) }
    var apiKeyInput by remember(currentApiKey) { mutableStateOf(currentApiKey) }
    var apiSecretInput by remember(currentApiSecret) { mutableStateOf(currentApiSecret) }
    var localError by remember { mutableStateOf<String?>(null) }

    val handlePickedUri: (Uri?, Boolean?) -> Unit = { uri, hintedVideo ->
        if (uri != null) {
            selectedUri = uri
            selectedIsVideo = hintedVideo ?: detectIsVideo(context, uri)
            selectedFileName = resolveDisplayName(context, uri)
            selectedFileBytes = resolveFileSizeBytes(context, uri)
            localError = null
            if (uploadStatus is UploadStatus.Error) {
                onResetStatus()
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
            localError = "Camera permission is needed to record video. Grant it in Permissions or pick from Gallery."
        }
    }

    LaunchedEffect(uploadStatus) {
        if (uploadStatus is UploadStatus.Success) {
            delay(1000)
            onResetStatus()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (uploadStatus !is UploadStatus.CompressingMedia &&
                uploadStatus !is UploadStatus.UploadingMedia &&
                uploadStatus !is UploadStatus.PublishingToCloud
            ) {
                onResetStatus()
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = IvoryText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = ChampagneGold
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Vesper Upload Studio",
                    style = MaterialTheme.typography.headlineLarge,
                    color = IvoryText
                )
            }

            // Type Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioTypeChip(
                    label = "Video / Reel",
                    icon = Icons.Outlined.MovieCreation,
                    selected = targetType == UploadTargetType.POST_OR_REEL,
                    onClick = {
                        targetType = UploadTargetType.POST_OR_REEL
                        localError = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_type_reel")
                )
                StudioTypeChip(
                    label = "24h Story",
                    icon = Icons.Outlined.HistoryToggleOff,
                    selected = targetType == UploadTargetType.STORY_24H,
                    onClick = {
                        targetType = UploadTargetType.STORY_24H
                        localError = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_type_story")
                )
                StudioTypeChip(
                    label = "Product",
                    icon = Icons.Outlined.Storefront,
                    selected = targetType == UploadTargetType.SHOP_PRODUCT,
                    onClick = {
                        targetType = UploadTargetType.SHOP_PRODUCT
                        localError = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_type_product")
                )
            }

            // Live Media Preview Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianElevated)
                    .border(
                        width = 1.5.dp,
                        brush = if (selectedUri != null) LuxuryGradientBrush else Brush.linearGradient(listOf(GlassBorder, GlassBorder)),
                        shape = RoundedCornerShape(20.dp)
                    )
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
                            isActive = true,
                            isMuted = isPreviewMuted,
                            onToggleMute = { isPreviewMuted = !isPreviewMuted },
                            showControls = true,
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
                            color = ObsidianVoid.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            val sizeSuffix = if (selectedFileBytes > 0L) {
                                val sizeStr = VideoCompressionEngine.formatMb(selectedFileBytes)
                                if (selectedIsVideo && selectedFileBytes > 14_500_000L) {
                                    " • $sizeStr → ~12 MB"
                                } else {
                                    " • $sizeStr"
                                }
                            } else ""
                            Text(
                                text = "$selectedFileName$sizeSuffix",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
                            tint = ChampagneGold,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Choose or Record a Video / Photo",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText
                        )
                        Text(
                            text = "Large videos auto-compress to 10–15 MB HD before upload",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                    }
                }
            }

            // Explicit Media Picker Action Row (Video / Camera / Photo / Files)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianElevated,
                        contentColor = ChampagneGold
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("studio_pick_video_button")
                ) {
                    Icon(Icons.Outlined.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Video", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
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
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RoseSilk.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianElevated,
                        contentColor = RoseSilk
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("studio_record_camera_button")
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cam", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianElevated,
                        contentColor = IvoryText
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("studio_pick_photo_button")
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Photo", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        documentPickerLauncher.launch(arrayOf("video/*", "image/*"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianElevated,
                        contentColor = MutedSilver
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("studio_browse_files_button")
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Files", style = MaterialTheme.typography.labelLarge, maxLines = 1)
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_product_price_input")
                    )
                    VesperTextField(
                        value = productCategory,
                        onValueChange = { productCategory = it },
                        label = "Category",
                        placeholder = "Atelier",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_product_category_input")
                    )
                }
            }

            VesperTextField(
                value = caption,
                onValueChange = { caption = it },
                label = if (targetType == UploadTargetType.SHOP_PRODUCT) "Product Description" else "Caption",
                placeholder = "Crafted in the dark...",
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.testTag("studio_caption_input")
            )

            if (targetType == UploadTargetType.POST_OR_REEL) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianElevated)
                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                        .clickable { publishAsReel = !publishAsReel }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Feature in Reels Stream",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText
                        )
                        Text(
                            text = "Vertical cinema snap-scroll experience",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                    Switch(
                        checked = publishAsReel,
                        onCheckedChange = { publishAsReel = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = ChampagneGold
                        )
                    )
                }
            }

            // Cloudinary Auth Mode Switch (Unsigned Preset vs Signed API Key & Secret)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianElevated)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .clickable { useSignedUpload = !useSignedUpload }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (useSignedUpload) "Signed Upload (API Key + Secret)" else "Unsigned Upload Preset",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold
                    )
                    Text(
                        text = if (useSignedUpload) "Works without creating an upload_preset" else "Toggle on if preset shows 'not found'",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver
                    )
                }
                Switch(
                    checked = useSignedUpload,
                    onCheckedChange = { useSignedUpload = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = ChampagneGold
                    )
                )
            }

            if (!useSignedUpload) {
                VesperTextField(
                    value = presetInput,
                    onValueChange = { presetInput = it },
                    label = "Cloudinary Unsigned Upload Preset",
                    placeholder = "vesper_unsigned",
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            tint = ChampagneGold
                        )
                    },
                    modifier = Modifier.testTag("studio_upload_preset_input")
                )
            } else {
                VesperTextField(
                    value = apiKeyInput,
                    onValueChange = { raw ->
                        val parsed = parseCloudinaryUrl(raw)
                        if (parsed != null) {
                            apiKeyInput = parsed.first
                            apiSecretInput = parsed.second
                        } else {
                            apiKeyInput = raw
                        }
                    },
                    label = "Cloudinary API Key (or paste CLOUDINARY_URL)",
                    placeholder = "123456789012345",
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = null,
                            tint = ChampagneGold
                        )
                    },
                    modifier = Modifier.testTag("studio_api_key_input")
                )
                OutlinedTextField(
                    value = apiSecretInput,
                    onValueChange = { apiSecretInput = it },
                    label = { Text("Cloudinary API Secret") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = GlassBorder,
                        focusedLabelColor = ChampagneGold,
                        unfocusedLabelColor = MutedSilver,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        cursorColor = ChampagneGold,
                        focusedContainerColor = ObsidianElevated.copy(alpha = 0.72f),
                        unfocusedContainerColor = ObsidianElevated.copy(alpha = 0.48f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_api_secret_input")
                )
            }

            // Compression / Upload Progress / Error / Success Feedback
            AnimatedVisibility(visible = uploadStatus !is UploadStatus.Idle || localError != null) {
                when (uploadStatus) {
                    is UploadStatus.CompressingMedia -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Compress,
                                        contentDescription = null,
                                        tint = RoseSilk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = uploadStatus.detail,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RoseSilk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${(uploadStatus.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IvoryText
                                )
                            }
                            LinearProgressIndicator(
                                progress = { uploadStatus.progress },
                                color = RoseSilk,
                                trackColor = ObsidianElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                    is UploadStatus.UploadingMedia -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = uploadStatus.detail.ifBlank { "Uploading to Cloudinary..." },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChampagneGold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${(uploadStatus.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IvoryText
                                )
                            }
                            LinearProgressIndicator(
                                progress = { uploadStatus.progress },
                                color = ChampagneGold,
                                trackColor = ObsidianElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                    is UploadStatus.PublishingToCloud -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Syncing to Firestore...",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChampagneGold
                            )
                            LinearProgressIndicator(
                                color = RoseSilk,
                                trackColor = ObsidianElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                    is UploadStatus.Success -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccess
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = uploadStatus.message,
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldSuccess
                            )
                        }
                    }
                    is UploadStatus.Error -> {
                        Surface(
                            color = RubyError.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RubyError.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uploadStatus.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RubyError,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    UploadStatus.Idle -> {
                        localError?.let {
                            Surface(
                                color = RubyError.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, RubyError.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RubyError,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            val isUploading = uploadStatus is UploadStatus.CompressingMedia ||
                uploadStatus is UploadStatus.UploadingMedia ||
                uploadStatus is UploadStatus.PublishingToCloud
            ShimmeringLuxuryButton(
                text = when (targetType) {
                    UploadTargetType.POST_OR_REEL -> "Publish Video / Reel"
                    UploadTargetType.STORY_24H -> "Publish 24h Story"
                    UploadTargetType.SHOP_PRODUCT -> "List in Atelier"
                },
                isLoading = isUploading,
                onClick = {
                    localError = null
                    val uri = selectedUri
                    if (uri == null) {
                        localError = "Please select or record a video or photo first."
                        return@ShimmeringLuxuryButton
                    }
                    if (useSignedUpload && (apiKeyInput.isBlank() || apiSecretInput.isBlank())) {
                        localError = "Enter both Cloudinary API Key and API Secret (or paste CLOUDINARY_URL)."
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

                    onPublish(
                        uri,
                        selectedIsVideo,
                        targetType,
                        caption,
                        publishAsReel,
                        productTitle,
                        parsedPrice,
                        productCategory,
                        if (useSignedUpload) "" else presetInput,
                        if (useSignedUpload) apiKeyInput else "",
                        if (useSignedUpload) apiSecretInput else ""
                    )
                },
                testTag = "studio_publish_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))
        }
    }
}

private fun parseCloudinaryUrl(input: String): Pair<String, String>? {
    val cleaned = input.trim().removePrefix("CLOUDINARY_URL=").trim()
    if (!cleaned.startsWith("cloudinary://", ignoreCase = true)) return null
    val body = cleaned.substringAfter("://").substringBefore("@")
    val parts = body.split(":")
    if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return null
    return parts[0].trim() to parts[1].trim()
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
        color = if (selected) ChampagneGold.copy(alpha = 0.18f) else ObsidianElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (selected) ChampagneGold else GlassBorder),
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ChampagneGold else MutedSilver,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ChampagneGold else MutedSilver,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
