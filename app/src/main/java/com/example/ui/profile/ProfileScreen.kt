package com.example.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FirebaseBootstrap
import com.example.data.OrderRecord
import com.example.data.PostItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.CloudSettingsDialog
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.VesperAvatar
import com.example.ui.components.VesperTextField
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RubyError

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    userPosts: List<PostItem>,
    ordersState: UiState<List<OrderRecord>>,
    uploadPreset: String,
    googleWebClientId: String,
    onSaveSettings: (preset: String, webClientId: String) -> Unit,
    onUpdateProfile: (fullName: String, username: String, bio: String, avatarUri: Uri?, onResult: (Result<Unit>) -> Unit) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    val authUser = remember { FirebaseBootstrap.auth.currentUser }
    val resolvedName = userProfile?.fullName?.takeIf { it.isNotBlank() }
        ?: authUser?.displayName?.takeIf { it.isNotBlank() }
        ?: "Vesper Member"
    val resolvedUsername = userProfile?.username?.takeIf { it.isNotBlank() }
        ?: authUser?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "member"
    val resolvedAvatar = userProfile?.avatarUrl?.takeIf { it.isNotBlank() }
        ?: authUser?.photoUrl?.toString().orEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "profile_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "MEMBER SUITE",
                    style = MaterialTheme.typography.headlineLarge,
                    color = IvoryText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ObsidianElevated)
                            .border(1.dp, GlassBorder, CircleShape)
                            .testTag("profile_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Cloud settings",
                            tint = ChampagneGold
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ObsidianElevated)
                            .border(1.dp, GlassBorder, CircleShape)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = "Sign out",
                            tint = RubyError
                        )
                    }
                }
            }
        }

        item(key = "profile_card") {
            FrostedGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VesperAvatar(
                        avatarUrl = resolvedAvatar,
                        fallbackName = resolvedName,
                        size = 86.dp,
                        hasActiveStoryRing = true
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = resolvedName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = IvoryText
                    )
                    Text(
                        text = "@$resolvedUsername",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                    if (!userProfile?.bio.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = userProfile!!.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = userPosts.size.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = IvoryText
                            )
                            Text(
                                text = "Creations",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                        }
                        val ordersCount = (ordersState as? UiState.Success)?.data?.size ?: 0
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = ordersCount.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = IvoryText
                            )
                            Text(
                                text = "Orders",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("edit_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Edit Profile", color = ChampagneGold, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item(key = "orders_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.ReceiptLong,
                    contentDescription = null,
                    tint = ChampagneGold
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Atelier Orders",
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryText
                )
            }
        }

        when (ordersState) {
            is UiState.Success -> {
                val orders = ordersState.data
                if (orders.isEmpty()) {
                    item(key = "no_orders") {
                        FrostedGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        ) {
                            Text(
                                text = "No orders placed yet. Explore the Atelier tab to acquire pieces.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        FrostedGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "ORDER #${order.id.take(8).uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold
                                    )
                                    Surface(
                                        color = EmeraldSuccess.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = order.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldSuccess,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                order.itemsSummary.forEach { line ->
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = IvoryText
                                    )
                                }
                                Text(
                                    text = "Ship to: ${order.shippingAddress}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSilver
                                )
                                Text(
                                    text = "Total: $${"%.2f".format(order.totalAmount)}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        color = ChampagneGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
            is UiState.Error -> {
                item(key = "orders_error") {
                    Text(ordersState.message, color = RubyError)
                }
            }
            UiState.Loading -> Unit
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = resolvedName,
            initialUsername = resolvedUsername,
            initialBio = userProfile?.bio.orEmpty(),
            initialAvatarUrl = resolvedAvatar,
            onDismiss = { showEditDialog = false },
            onSave = { name, username, bio, avatarUri, onDone ->
                onUpdateProfile(name, username, bio, avatarUri) { result ->
                    onDone(result)
                    if (result.isSuccess) {
                        showEditDialog = false
                    }
                }
            }
        )
    }

    if (showSettingsDialog) {
        CloudSettingsDialog(
            currentPreset = uploadPreset,
            currentWebClientId = googleWebClientId,
            onDismiss = { showSettingsDialog = false },
            onSave = { preset, clientId ->
                onSaveSettings(preset, clientId)
                showSettingsDialog = false
            }
        )
    }
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialUsername: String,
    initialBio: String,
    initialAvatarUrl: String,
    onDismiss: () -> Unit,
    onSave: (name: String, username: String, bio: String, avatarUri: Uri?, onDone: (Result<Unit>) -> Unit) -> Unit
) {
    var fullName by remember { mutableStateOf(initialName) }
    var username by remember { mutableStateOf(initialUsername) }
    var bio by remember { mutableStateOf(initialBio) }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedAvatarUri = uri
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        title = { Text("Edit Profile", style = MaterialTheme.typography.headlineLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clickable(enabled = !isSaving) {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                ) {
                    VesperAvatar(
                        avatarUrl = pickedAvatarUri?.toString() ?: initialAvatarUrl,
                        fallbackName = fullName.ifBlank { "V" },
                        size = 76.dp,
                        hasActiveStoryRing = true
                    )
                }
                Text(
                    text = "Tap avatar to upload photo",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold
                )
                VesperTextField(
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        errorText = null
                    },
                    label = "Full Name",
                    modifier = Modifier.testTag("edit_profile_name_input")
                )
                VesperTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        errorText = null
                    },
                    label = "Username",
                    modifier = Modifier.testTag("edit_profile_username_input")
                )
                VesperTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = "Bio",
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.testTag("edit_profile_bio_input")
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RubyError
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    if (fullName.isBlank()) {
                        errorText = "Full Name cannot be empty."
                        return@Button
                    }
                    errorText = null
                    isSaving = true
                    onSave(fullName, username, bio, pickedAvatarUri) { res ->
                        isSaving = false
                        res.onFailure { err ->
                            errorText = err.localizedMessage ?: "Unable to save profile."
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianVoid),
                modifier = Modifier.testTag("edit_profile_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = ObsidianVoid
                    )
                } else {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Cancel", color = MutedSilver)
            }
        }
    )
}
