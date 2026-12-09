package com.example.ui.upload

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.HistoryToggleOff
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.UploadStatus
import com.example.ui.UploadTargetType
import com.example.ui.components.ShimmeringLuxuryButton
import com.example.ui.components.VesperTextField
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
    uploadStatus: UploadStatus,
    onDismiss: () -> Unit,
    onResetStatus: () -> Unit,
    onPublish: (
        mediaUri: Uri,
        targetType: UploadTargetType,
        captionOrDescription: String,
        isReel: Boolean,
        productTitle: String,
        productPrice: Double?,
        productCategory: String,
        presetOverride: String
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var targetType by remember(initialTargetType) { mutableStateOf(initialTargetType) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedMime by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var publishAsReel by remember { mutableStateOf(true) }
    var productTitle by remember { mutableStateOf("") }
    var productPriceText by remember { mutableStateOf("") }
    var productCategory by remember { mutableStateOf("Atelier") }
    var presetInput by remember(currentPreset) { mutableStateOf(currentPreset) }
    var localError by remember { mutableStateOf<String?>(null) }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedMime = context.contentResolver.getType(uri).orEmpty()
            localError = null
        }
    }

    LaunchedEffect(uploadStatus) {
        if (uploadStatus is UploadStatus.Success) {
            delay(950)
            onResetStatus()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (uploadStatus !is UploadStatus.UploadingMedia && uploadStatus !is UploadStatus.PublishingToCloud) {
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
                    onClick = { targetType = UploadTargetType.POST_OR_REEL },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_type_reel")
                )
                StudioTypeChip(
                    label = "24h Story",
                    icon = Icons.Outlined.HistoryToggleOff,
                    selected = targetType == UploadTargetType.STORY_24H,
                    onClick = { targetType = UploadTargetType.STORY_24H },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_type_story")
                )
                StudioTypeChip(
                    label = "Product",
                    icon = Icons.Outlined.Storefront,
                    selected = targetType == UploadTargetType.SHOP_PRODUCT,
                    onClick = { targetType = UploadTargetType.SHOP_PRODUCT },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_type_product")
                )
            }

            // Media Picker Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianElevated)
                    .border(
                        width = 1.5.dp,
                        brush = if (selectedUri != null) LuxuryGradientBrush else Brush.linearGradient(listOf(GlassBorder, GlassBorder)),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .clickable {
                        val request = if (targetType == UploadTargetType.SHOP_PRODUCT) {
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        } else {
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        }
                        mediaPickerLauncher.launch(request)
                    }
                    .testTag("studio_pick_media_box"),
                contentAlignment = Alignment.Center
            ) {
                if (selectedUri != null) {
                    if (selectedMime.startsWith("video")) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Outlined.MovieCreation,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Video selected • Tap to change",
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryText
                            )
                        }
                    } else {
                        AsyncImage(
                            model = selectedUri,
                            contentDescription = "Selected media preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.PermMedia,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Select Photo or Video from Device",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText
                        )
                        Text(
                            text = "Direct Cloudinary upload (zmkreaym)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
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
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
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

            VesperTextField(
                value = presetInput,
                onValueChange = { presetInput = it },
                label = "Cloudinary Unsigned Upload Preset",
                placeholder = "ml_default",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.CloudUpload,
                        contentDescription = null,
                        tint = ChampagneGold
                    )
                },
                modifier = Modifier.testTag("studio_upload_preset_input")
            )

            // Upload Progress / Error / Success Feedback
            AnimatedVisibility(visible = uploadStatus !is UploadStatus.Idle || localError != null) {
                when (uploadStatus) {
                    is UploadStatus.UploadingMedia -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Uploading to Cloudinary...",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChampagneGold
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
                        Text(
                            text = uploadStatus.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = RubyError
                        )
                    }
                    UploadStatus.Idle -> {
                        localError?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RubyError
                            )
                        }
                    }
                }
            }

            val isUploading = uploadStatus is UploadStatus.UploadingMedia || uploadStatus is UploadStatus.PublishingToCloud
            ShimmeringLuxuryButton(
                text = when (targetType) {
                    UploadTargetType.POST_OR_REEL -> "Publish to Feed"
                    UploadTargetType.STORY_24H -> "Publish 24h Story"
                    UploadTargetType.SHOP_PRODUCT -> "List in Atelier"
                },
                isLoading = isUploading,
                onClick = {
                    localError = null
                    val uri = selectedUri
                    if (uri == null) {
                        localError = "Please select a real photo or video from your device first."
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
                        targetType,
                        caption,
                        publishAsReel,
                        productTitle,
                        parsedPrice,
                        productCategory,
                        presetInput
                    )
                },
                testTag = "studio_publish_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))
        }
    }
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
