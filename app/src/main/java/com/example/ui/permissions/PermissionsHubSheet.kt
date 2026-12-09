package com.example.ui.permissions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.BluetoothAudio
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ShimmeringLuxuryButton
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IridescentViolet
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LuxuryGradientBrush
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseSilk

data class VesperPermissionSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val manifestPermission: String?,
    val isGranted: Boolean
)

fun evaluateVesperPermissions(context: Context): List<VesperPermissionSpec> {
    fun has(perm: String): Boolean =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        has(Manifest.permission.POST_NOTIFICATIONS)
    } else true

    val btGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        has(Manifest.permission.BLUETOOTH_CONNECT)
    } else true

    return listOf(
        VesperPermissionSpec(
            id = "mic",
            title = "1. Microphone Audio",
            subtitle = "Crystal-clear Group Voice Lounge & voice notes",
            icon = Icons.Outlined.Mic,
            manifestPermission = Manifest.permission.RECORD_AUDIO,
            isGranted = has(Manifest.permission.RECORD_AUDIO)
        ),
        VesperPermissionSpec(
            id = "camera",
            title = "2. Camera Studio",
            subtitle = "Record Reels, 24h Stories & product videos directly",
            icon = Icons.Outlined.CameraAlt,
            manifestPermission = Manifest.permission.CAMERA,
            isGranted = has(Manifest.permission.CAMERA)
        ),
        VesperPermissionSpec(
            id = "notifications",
            title = "3. Live Notifications",
            subtitle = "Real-time voice room invites, comments & order alerts",
            icon = Icons.Outlined.NotificationsActive,
            manifestPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.POST_NOTIFICATIONS
            } else null,
            isGranted = notifGranted
        ),
        VesperPermissionSpec(
            id = "bluetooth",
            title = "4. Bluetooth Headsets",
            subtitle = "Route HD voice lounge audio to wireless earbuds",
            icon = Icons.Outlined.BluetoothAudio,
            manifestPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Manifest.permission.BLUETOOTH_CONNECT
            } else null,
            isGranted = btGranted
        ),
        VesperPermissionSpec(
            id = "location",
            title = "5. Atelier City Location",
            subtitle = "Approximate city tag for Atelier & shipping zones",
            icon = Icons.Outlined.LocationOn,
            manifestPermission = Manifest.permission.ACCESS_COARSE_LOCATION,
            isGranted = has(Manifest.permission.ACCESS_COARSE_LOCATION)
        ),
        VesperPermissionSpec(
            id = "audio_dsp",
            title = "6. Hardware Echo & DSP",
            subtitle = "Speakerphone, Acoustic Echo Canceler & Noise Suppressor",
            icon = Icons.AutoMirrored.Outlined.VolumeUp,
            manifestPermission = null,
            isGranted = true
        ),
        VesperPermissionSpec(
            id = "media_picker",
            title = "7. Video & Photo Gallery",
            subtitle = "Private Photo Picker for 10–15 MB compressed uploads",
            icon = Icons.Outlined.PermMedia,
            manifestPermission = null,
            isGranted = true
        ),
        VesperPermissionSpec(
            id = "cloud_sync",
            title = "8. Cloud Stream & Sync",
            subtitle = "Real-time Firestore & Cloudinary media transport",
            icon = Icons.Outlined.CloudDone,
            manifestPermission = null,
            isGranted = true
        )
    )
}

fun hasPendingRuntimePermissions(context: Context): Boolean =
    evaluateVesperPermissions(context).any { !it.isGranted && it.manifestPermission != null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsHubSheet(
    isFirstLaunchPrompt: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissions = remember(refreshTick) { evaluateVesperPermissions(context) }
    val grantedCount = permissions.count { it.isGranted }
    val pendingRuntimePermissions = permissions
        .filter { !it.isGranted && it.manifestPermission != null }
        .mapNotNull { it.manifestPermission }
        .toTypedArray()

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshTick++
    }

    val singlePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        refreshTick++
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = IvoryText,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ObsidianElevated)
                            .border(1.5.dp, LuxuryGradientBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isFirstLaunchPrompt) "Welcome • Permissions" else "Vesper Permissions (8)",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IvoryText
                        )
                        Text(
                            text = "$grantedCount of 8 capabilities ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (grantedCount == 8) EmeraldSuccess else ChampagneGold
                        )
                    }
                }

                Surface(
                    color = if (grantedCount == 8) EmeraldSuccess.copy(alpha = 0.16f) else ChampagneGold.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (grantedCount == 8) EmeraldSuccess.copy(alpha = 0.5f) else ChampagneGold.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = "$grantedCount/8",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (grantedCount == 8) EmeraldSuccess else ChampagneGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Text(
                text = "Enable permissions once so HD group voice calls, camera recording, notifications, and 10–15 MB video uploads work seamlessly.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )

            if (pendingRuntimePermissions.isNotEmpty()) {
                ShimmeringLuxuryButton(
                    text = "Allow All Permissions (${pendingRuntimePermissions.size})",
                    onClick = {
                        multiPermissionLauncher.launch(pendingRuntimePermissions)
                    },
                    icon = Icons.Outlined.Security,
                    testTag = "grant_all_permissions_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            permissions.forEach { item ->
                Surface(
                    color = ObsidianElevated.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.dp,
                        if (item.isGranted) {
                            Brush.linearGradient(
                                listOf(EmeraldSuccess.copy(alpha = 0.45f), GlassBorder)
                            )
                        } else {
                            Brush.linearGradient(
                                listOf(ChampagneGold.copy(alpha = 0.5f), RoseSilk.copy(alpha = 0.3f))
                            )
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            val perm = item.manifestPermission
                            if (!item.isGranted && perm != null) {
                                singlePermissionLauncher.launch(perm)
                            } else if (!item.isGranted) {
                                openAndroidAppSettings(context)
                            }
                        }
                        .testTag("permission_card_${item.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (item.isGranted) EmeraldSuccess.copy(alpha = 0.14f)
                                    else ChampagneGold.copy(alpha = 0.14f)
                                )
                                .border(
                                    1.dp,
                                    if (item.isGranted) EmeraldSuccess.copy(alpha = 0.4f)
                                    else ChampagneGold.copy(alpha = 0.45f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = if (item.isGranted) EmeraldSuccess else ChampagneGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = IvoryText
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        if (item.isGranted) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Allowed",
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "On",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldSuccess
                                )
                            }
                        } else {
                            Surface(
                                color = ChampagneGold.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = "Allow",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ChampagneGold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { openAndroidAppSettings(context) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, IridescentViolet.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianElevated,
                        contentColor = IvoryText
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_os_app_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        tint = ChampagneGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("System Settings", style = MaterialTheme.typography.labelLarge)
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("permissions_done_button")
                ) {
                    Text(
                        text = if (isFirstLaunchPrompt) "Continue" else "Done",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = ChampagneGold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

private fun openAndroidAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
