package com.example.ui.upload

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.UploadTargetType
import com.example.ui.theme.YoutubeRed
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun CameraCaptureStep(
    targetType: UploadTargetType,
    attachedSoundLabel: String,
    onTargetTypeChange: (UploadTargetType) -> Unit,
    onClose: () -> Unit,
    onOpenSoundPicker: () -> Unit,
    onCreateTextPost: () -> Unit = {},
    onMediaCaptured: (uri: Uri, isVideoHint: Boolean?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    var useFrontCamera by remember { mutableStateOf(false) }
    var isFlashOn by remember { mutableStateOf(false) }
    var maxDurationSec by remember { mutableIntStateOf(60) }
    var speedMultiplierLabel by remember { mutableStateOf("1x") }
    var timerSec by remember { mutableIntStateOf(0) }
    var countdownRemaining by remember { mutableIntStateOf(0) }

    var isRecording by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var captureStatusNote by remember { mutableStateOf<String?>(null) }

    var boundProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var videoCaptureUseCase by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var imageCaptureUseCase by remember { mutableStateOf<ImageCapture?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasAudioPermission = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    val visualMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onMediaCaptured(uri, null)
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onMediaCaptured(uri, null)
        }
    }

    val gifPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onMediaCaptured(uri, false)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission || !hasAudioPermission) {
            val missing = buildList {
                if (!hasCameraPermission) add(Manifest.permission.CAMERA)
                if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
            }.toTypedArray()
            if (missing.isNotEmpty()) {
                permissionLauncher.launch(missing)
            }
        }
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val isPhotoPostMode = targetType == UploadTargetType.BANNER
    LaunchedEffect(hasCameraPermission, useFrontCamera, isPhotoPostMode, lifecycleOwner) {
        if (!hasCameraPermission) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val provider = providerFuture.get()
                boundProvider = provider
                val preview = Preview.Builder().build().apply {
                    setSurfaceProvider(previewView.surfaceProvider)
                }

                val preferred = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                val selector = when {
                    provider.hasCamera(preferred) -> preferred
                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> null
                }
                if (selector == null) {
                    cameraError = "No camera hardware detected. Pick a photo, GIF, or video below."
                    return@runCatching
                }
                provider.unbindAll()
                val cam = if (isPhotoPostMode) {
                    val imgCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    imageCaptureUseCase = imgCapture
                    videoCaptureUseCase = null
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imgCapture)
                } else {
                    val recorder = Recorder.Builder()
                        .setQualitySelector(
                            QualitySelector.from(
                                Quality.HD,
                                FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                            )
                        )
                        .build()
                    val videoCapture = VideoCapture.withOutput(recorder)
                    videoCaptureUseCase = videoCapture
                    imageCaptureUseCase = null
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, videoCapture)
                }
                boundCamera = cam
                cam.cameraControl.enableTorch(isFlashOn && !useFrontCamera)
                cameraError = null
            }.onFailure { err ->
                Log.w("CameraCaptureStep", "Camera bind failed", err)
                cameraError = "Camera preview unavailable. Pick from Gallery or GIF below."
            }
        }, ContextCompat.getMainExecutor(context))
    }

    LaunchedEffect(isFlashOn, useFrontCamera, boundCamera) {
        runCatching {
            boundCamera?.cameraControl?.enableTorch(isFlashOn && !useFrontCamera)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecording?.stop() }
            runCatching { boundProvider?.unbindAll() }
        }
    }

    @SuppressLint("MissingPermission")
    fun beginActualRecording() {
        val vc = videoCaptureUseCase
        if (vc == null) {
            captureStatusNote = "Camera is still initializing..."
            return
        }
        val outDir = File(context.cacheDir, "camera_capture").apply { mkdirs() }
        val outFile = File(outDir, "vesper_cam_${System.currentTimeMillis()}.mp4")
        val outputOptions = FileOutputOptions.Builder(outFile).build()
        val pending = vc.output.prepareRecording(context, outputOptions).apply {
            if (hasAudioPermission) {
                withAudioEnabled()
            }
        }
        captureStatusNote = null
        elapsedMs = 0L
        isRecording = true
        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Status -> {
                    elapsedMs = event.recordingStats.recordedDurationNanos / 1_000_000L
                    if (elapsedMs >= maxDurationSec * 1000L && isRecording) {
                        runCatching { activeRecording?.stop() }
                    }
                }
                is VideoRecordEvent.Finalize -> {
                    isRecording = false
                    activeRecording = null
                    if (!event.hasError() && outFile.exists() && outFile.length() > 0L) {
                        onMediaCaptured(Uri.fromFile(outFile), true)
                    } else {
                        runCatching { outFile.delete() }
                        captureStatusNote = "Recording cancelled. Try again or pick from Gallery."
                    }
                }
            }
        }
    }

    fun captureStillPhoto() {
        val ic = imageCaptureUseCase
        if (ic == null) {
            captureStatusNote = "Camera is still initializing..."
            return
        }
        val outDir = File(context.cacheDir, "camera_capture").apply { mkdirs() }
        val outFile = File(outDir, "vesper_photo_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
        captureStatusNote = null
        ic.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    if (outFile.exists() && outFile.length() > 0L) {
                        onMediaCaptured(Uri.fromFile(outFile), false)
                    } else {
                        captureStatusNote = "Photo capture failed. Pick from Gallery or GIF below."
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    runCatching { outFile.delete() }
                    captureStatusNote = "Photo capture failed. Pick from Gallery or GIF below."
                }
            }
        )
    }

    LaunchedEffect(countdownRemaining) {
        if (countdownRemaining > 0) {
            delay(1000L)
            val next = countdownRemaining - 1
            countdownRemaining = next
            if (next == 0 && !isRecording) {
                if (isPhotoPostMode) captureStillPhoto() else beginActualRecording()
            }
        }
    }

    val shutterCorner by animateDpAsState(
        targetValue = if (isRecording) 10.dp else 30.dp,
        label = "shutter_corner"
    )
    val shutterSize by animateDpAsState(
        targetValue = if (isRecording) 30.dp else 58.dp,
        label = "shutter_size"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Live CameraX Preview
        if (hasCameraPermission && cameraError == null) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Clean Permission / Fallback View
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1A20)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (!hasCameraPermission) Icons.Outlined.CameraAlt else Icons.Outlined.VideocamOff,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    text = if (!hasCameraPermission) {
                        "Record videos & Shorts right here"
                    } else {
                        cameraError.orEmpty()
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (!hasCameraPermission) {
                        "Allow camera and microphone access, or pick a clip from your gallery."
                    } else {
                        "Select a video or photo from your device below."
                    },
                    color = Color(0xFFB5B5BE),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!hasCameraPermission) {
                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = YoutubeRed, contentColor = Color.White),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("camera_grant_permission_btn")
                        ) {
                            Text("Enable Camera", fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            visualMediaLauncher.launch(
                                PickVisualMediaRequest(
                                    if (isPhotoPostMode) ActivityResultContracts.PickVisualMedia.ImageOnly
                                    else ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                )
                            )
                        },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("camera_fallback_gallery_btn")
                    ) {
                        Text("Gallery")
                    }
                    OutlinedButton(
                        onClick = { gifPickerLauncher.launch(arrayOf("image/gif")) },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("camera_fallback_gif_btn")
                    ) {
                        Text("GIF")
                    }
                }
            }
        }

        // Top Scrim
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(120.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)))
        )

        // Bottom Scrim
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(210.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))))
        )

        // Top Bar: Progress bar, Close X, Add sound pill, Duration pill
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            if (isRecording || elapsedMs > 0L) {
                val frac = (elapsedMs.toFloat() / (maxDurationSec * 1000f)).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { frac },
                    color = YoutubeRed,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.height(8.dp))
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = {
                        if (isRecording) {
                            runCatching { activeRecording?.stop() }
                        }
                        onClose()
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .testTag("camera_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close camera", tint = Color.White)
                }

                Surface(
                    onClick = onOpenSoundPicker,
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Black.copy(alpha = 0.56f),
                    border = BorderStroke(
                        1.dp,
                        if (attachedSoundLabel.isNotBlank()) YoutubeRed.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .height(38.dp)
                        .testTag("camera_add_sound_pill")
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
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = attachedSoundLabel.ifBlank { "Add sound" },
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(if (attachedSoundLabel.length > 18) 140.dp else androidx.compose.ui.unit.Dp.Unspecified)
                        )
                    }
                }

                Surface(
                    onClick = {
                        if (!isRecording) {
                            maxDurationSec = when (maxDurationSec) {
                                15 -> 60
                                60 -> 180
                                else -> 15
                            }
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Black.copy(alpha = 0.52f),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .height(34.dp)
                        .testTag("camera_duration_chip")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(
                            text = if (maxDurationSec >= 60) "${maxDurationSec / 60}m" else "${maxDurationSec}s",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Right-side Camera Toolbar (Flip, Speed, Timer, Flash)
        if (!isRecording) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.42f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CameraToolItem(
                        icon = Icons.Outlined.Cameraswitch,
                        label = "Flip",
                        onClick = { useFrontCamera = !useFrontCamera },
                        testTag = "camera_flip_btn"
                    )
                    CameraToolItem(
                        icon = Icons.Outlined.Speed,
                        label = speedMultiplierLabel,
                        onClick = {
                            speedMultiplierLabel = when (speedMultiplierLabel) {
                                "1x" -> "2x"
                                "2x" -> "0.5x"
                                else -> "1x"
                            }
                        },
                        testTag = "camera_speed_btn"
                    )
                    CameraToolItem(
                        icon = Icons.Outlined.Timer,
                        label = if (timerSec == 0) "Timer" else "${timerSec}s",
                        onClick = {
                            timerSec = when (timerSec) {
                                0 -> 3
                                3 -> 10
                                else -> 0
                            }
                        },
                        testTag = "camera_timer_btn"
                    )
                    CameraToolItem(
                        icon = if (isFlashOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                        label = if (isFlashOn) "On" else "Flash",
                        onClick = { isFlashOn = !isFlashOn },
                        testTag = "camera_flash_btn"
                    )
                }
            }
        }

        // Countdown Overlay
        if (countdownRemaining > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = countdownRemaining.toString(),
                    color = Color.White,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Capture status / error note
        captureStatusNote?.let { note ->
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(
                    text = note,
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // Bottom Controls: Gallery + Record Shutter + Files + Mode Strip (Safe clearance above navigation bar)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isRecording) {
                val secs = (elapsedMs / 1000L).toInt()
                Surface(
                    color = YoutubeRed,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = String.format(java.util.Locale.US, "%02d:%02d", secs / 60, secs % 60),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (!isRecording) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { gifPickerLauncher.launch(arrayOf("image/gif")) },
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF1F1F26).copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("camera_gif_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GifBox,
                                contentDescription = "Pick GIF",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Add GIF",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isPhotoPostMode) {
                        Surface(
                            onClick = onCreateTextPost,
                            shape = RoundedCornerShape(20.dp),
                            color = YoutubeRed.copy(alpha = 0.92f),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("camera_write_text_post_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EditNote,
                                    contentDescription = "Write text post",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Write Post",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Gallery button (always active!)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (targetType == UploadTargetType.BANNER) {
                                visualMediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } else {
                                visualMediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            }
                        }
                        .testTag("camera_gallery_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1F1F26))
                            .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = "Pick from Gallery",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Gallery", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }

                // Red Video Shutter (or Crisp White Photo Shutter in Post mode)
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .clickable {
                            if (!hasCameraPermission) {
                                permissionLauncher.launch(
                                    arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                )
                            } else if (isPhotoPostMode) {
                                if (countdownRemaining > 0) {
                                    countdownRemaining = 0
                                } else if (timerSec > 0) {
                                    countdownRemaining = timerSec
                                } else {
                                    captureStillPhoto()
                                }
                            } else if (isRecording) {
                                runCatching { activeRecording?.stop() }
                            } else if (countdownRemaining > 0) {
                                countdownRemaining = 0
                            } else if (timerSec > 0) {
                                countdownRemaining = timerSec
                            } else {
                                beginActualRecording()
                            }
                        }
                        .testTag("camera_record_shutter"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(shutterSize)
                            .clip(RoundedCornerShape(shutterCorner))
                            .background(if (isPhotoPostMode) Color.White else YoutubeRed)
                    )
                }

                // Files picker button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val mimeTypes = if (isPhotoPostMode) {
                                arrayOf("image/*", "image/gif")
                            } else {
                                arrayOf("video/*", "image/*")
                            }
                            documentPickerLauncher.launch(mimeTypes)
                        }
                        .testTag("camera_files_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1F1F26))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = "Browse files",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Files", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }

            // Bottom Mode Switcher Strip (Video | Short | Post)
            if (!isRecording) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        UploadTargetType.LONG_VIDEO to "Video",
                        UploadTargetType.SHORT_VIDEO to "Short",
                        UploadTargetType.BANNER to "Post"
                    ).forEach { (mode, label) ->
                        val active = targetType == mode
                        Surface(
                            onClick = { onTargetTypeChange(mode) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) Color.White else Color.Black.copy(alpha = 0.45f),
                            modifier = Modifier.testTag("camera_mode_${label.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.Black else Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraToolItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(2.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
