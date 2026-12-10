package com.example.ui.auth

import android.content.Context
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.FirebaseBootstrap
import com.example.data.VesperRepository
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.ShimmeringLuxuryButton
import com.example.ui.components.VesperTextField
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IridescentViolet
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LuxuryGradientBrush
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoseSilk
import com.example.ui.theme.RubyError
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val TAG = "VesperAuth"

@Composable
fun AuthScreen(
    authScope: CoroutineScope,
    googleWebClientId: String,
    onSaveGoogleClientId: (webClientId: String) -> Unit
) {
    val context = LocalContext.current
    val repository = remember { VesperRepository() }

    var isSignUpMode by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showGoogleConfigDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_auth_backdrop_1796793856047),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.32f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianVoid.copy(alpha = 0.55f),
                            ObsidianVoid.copy(alpha = 0.80f),
                            ObsidianVoid.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(14.dp))

            // Monogram + Brand Header
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(ObsidianElevated.copy(alpha = 0.85f))
                    .border(1.5.dp, LuxuryGradientBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "V",
                    style = MaterialTheme.typography.displayMedium.copy(color = ChampagneGold)
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.app_name).uppercase(),
                style = MaterialTheme.typography.displayLarge.copy(
                    color = IvoryText,
                    letterSpacing = 6.spCompat
                ),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.auth_welcome_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp)
            )

            Spacer(Modifier.height(24.dp))

            FrostedGlassCard(
                modifier = Modifier.widthIn(max = 480.dp),
                borderBrush = Brush.linearGradient(
                    listOf(
                        ChampagneGold.copy(alpha = 0.45f),
                        RoseSilk.copy(alpha = 0.25f),
                        IridescentViolet.copy(alpha = 0.3f)
                    )
                ),
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Segmented Toggle: Sign In / Create Account
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianVoid.copy(alpha = 0.65f))
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .padding(4.dp)
                    ) {
                        AuthModeTab(
                            label = stringResource(R.string.auth_sign_in_tab),
                            selected = !isSignUpMode,
                            onClick = {
                                isSignUpMode = false
                                errorMessage = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_mode_signin")
                        )
                        AuthModeTab(
                            label = stringResource(R.string.auth_sign_up_tab),
                            selected = isSignUpMode,
                            onClick = {
                                isSignUpMode = true
                                errorMessage = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_mode_signup")
                        )
                    }

                    AnimatedContent(
                        targetState = isSignUpMode,
                        transitionSpec = {
                            (fadeIn() + slideInVertically { it / 8 }) togetherWith fadeOut()
                        },
                        label = "auth_fields"
                    ) { signUp ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (signUp) {
                                VesperTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    label = stringResource(R.string.auth_full_name_label),
                                    placeholder = "Your channel name",
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Badge,
                                            contentDescription = null,
                                            tint = ChampagneGold
                                        )
                                    },
                                    modifier = Modifier.testTag("auth_fullname_input")
                                )
                                VesperTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = stringResource(R.string.auth_username_label),
                                    placeholder = "creatorhandle",
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.AlternateEmail,
                                            contentDescription = null,
                                            tint = ChampagneGold
                                        )
                                    },
                                    modifier = Modifier.testTag("auth_username_input")
                                )
                            }
                        }
                    }

                    VesperTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = stringResource(R.string.auth_email_label),
                        placeholder = "you@example.com",
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Email,
                                contentDescription = null,
                                tint = ChampagneGold
                            )
                        },
                        modifier = Modifier.testTag("auth_email_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.auth_password_label)) },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = ChampagneGold
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.testTag("auth_toggle_password")
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = MutedSilver
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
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
                            .testTag("auth_password_input")
                    )

                    AnimatedVisibility(visible = errorMessage != null) {
                        Surface(
                            color = RubyError.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, RubyError.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = RubyError,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    ShimmeringLuxuryButton(
                        text = if (isSignUpMode) stringResource(R.string.auth_sign_up_cta) else stringResource(R.string.auth_sign_in_cta),
                        isLoading = isLoading,
                        onClick = {
                            errorMessage = null
                            val cleanEmail = email.trim()
                            if (cleanEmail.isBlank() || password.length < 6) {
                                errorMessage = "Enter a valid email and a password of at least 6 characters."
                                return@ShimmeringLuxuryButton
                            }
                            if (isSignUpMode && (fullName.isBlank() || username.isBlank())) {
                                errorMessage = "Full Name and Username are required to create your channel."
                                return@ShimmeringLuxuryButton
                            }
                            isLoading = true
                            authScope.launch {
                                try {
                                    val auth = FirebaseBootstrap.auth
                                    if (isSignUpMode) {
                                        val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                                        val user = result.user ?: error("Account created but user session missing.")
                                        user.updateProfile(
                                            UserProfileChangeRequest.Builder()
                                                .setDisplayName(fullName.trim())
                                                .build()
                                        ).await()
                                        repository.saveUserProfile(
                                            uid = user.uid,
                                            fullName = fullName.trim(),
                                            username = username.trim(),
                                            email = cleanEmail
                                        ).getOrThrow()
                                    } else {
                                        val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
                                        val user = result.user
                                        if (user != null) {
                                            val existing = repository.getUserProfileOnce(user.uid)
                                            if (existing == null) {
                                                repository.saveUserProfile(
                                                    uid = user.uid,
                                                    fullName = user.displayName ?: cleanEmail.substringBefore("@"),
                                                    username = cleanEmail.substringBefore("@"),
                                                    email = user.email ?: cleanEmail
                                                )
                                            }
                                        }
                                    }
                                } catch (e: Exception) {
                                    Log.e(TAG, "Email auth failed", e)
                                    errorMessage = e.localizedMessage ?: "Authentication failed. Please try again."
                                } finally {
                                    isLoading = false
                                }
                            }
                        },
                        testTag = "auth_primary_submit_button",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = GlassBorder)
                        Text(
                            text = "  OR  ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = GlassBorder)
                    }

                    OutlinedButton(
                        onClick = {
                            errorMessage = null
                            if (googleWebClientId.isBlank()) {
                                showGoogleConfigDialog = true
                                return@OutlinedButton
                            }
                            isLoading = true
                            authScope.launch {
                                val res = signInWithGoogleCredentialManager(context, googleWebClientId, repository)
                                isLoading = false
                                res.onFailure { err ->
                                    if (err !is GetCredentialCancellationException) {
                                        errorMessage = err.localizedMessage ?: "Google Sign-In failed."
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianElevated.copy(alpha = 0.65f),
                            contentColor = IvoryText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        Text(
                            text = "G",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.auth_google_cta),
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryText
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        if (showGoogleConfigDialog) {
            GoogleWebClientIdDialog(
                initialValue = googleWebClientId,
                onDismiss = { showGoogleConfigDialog = false },
                onSave = { clientId ->
                    onSaveGoogleClientId(clientId)
                    showGoogleConfigDialog = false
                }
            )
        }
    }
}

@Composable
private fun GoogleWebClientIdDialog(
    initialValue: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = IvoryText,
        title = {
            Text(
                text = "Google Sign-In Setup",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter your Firebase Web Client ID to continue with Google Sign-In, or use email login above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSilver
                )
                VesperTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = "Web Client ID",
                    placeholder = "xxxx.apps.googleusercontent.com"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = Color.White),
                modifier = Modifier.height(34.dp)
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedSilver)
            }
        }
    )
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) {
                    Brush.linearGradient(
                        listOf(
                            ChampagneGold.copy(alpha = 0.20f),
                            RoseSilk.copy(alpha = 0.14f)
                        )
                    )
                } else {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) ChampagneGold.copy(alpha = 0.6f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) ChampagneGold else MutedSilver,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

private suspend fun signInWithGoogleCredentialManager(
    context: Context,
    webClientId: String,
    repository: VesperRepository
): Result<Unit> {
    return try {
        val credentialManager = CredentialManager.create(context)
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        val result = credentialManager.getCredential(context, request)
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = FirebaseBootstrap.auth.signInWithCredential(firebaseCred).await()
            val user = authResult.user ?: error("Google sign-in completed but user is null.")
            val existing = repository.getUserProfileOnce(user.uid)
            if (existing == null) {
                val fallbackName = googleCred.displayName ?: user.displayName ?: "Vesper Member"
                val fallbackUsername = (user.email?.substringBefore("@") ?: "member_${user.uid.take(5)}")
                repository.saveUserProfile(
                    uid = user.uid,
                    fullName = fallbackName,
                    username = fallbackUsername,
                    email = user.email.orEmpty(),
                    avatarUrl = googleCred.profilePictureUri?.toString().orEmpty()
                )
            }
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Unexpected credential type received."))
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w(TAG, "Google sign-in cancelled by user", e)
        Result.failure(e)
    } catch (e: NoCredentialException) {
        Log.w(TAG, "No Google credential available", e)
        Result.failure(IllegalStateException("No Google account available on this device."))
    } catch (e: Exception) {
        Log.e(TAG, "Google sign-in error", e)
        Result.failure(e)
    }
}

private val Int.spCompat
    get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
