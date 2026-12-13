package com.example.ui.auth

import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppAdminConfig
import com.example.data.FirebaseBootstrap
import com.example.data.VesperRepository
import com.example.data.VesperSettingsStore
import com.example.data.friendlyNetworkMessage
import com.example.ui.components.Age20PlusCertificationCheckbox
import com.example.ui.components.ShimmeringLuxuryButton
import com.example.ui.components.TermsAcceptanceCheckbox
import com.example.ui.components.TermsAndGuidelinesDialog
import com.example.ui.components.VesperTextField
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RubyError
import com.example.ui.theme.YoutubeRed
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val TAG = "VesperAuth"

@Composable
fun AuthScreen(
    authScope: CoroutineScope
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val repository = remember { VesperRepository() }
    val settingsStore = remember(context) { VesperSettingsStore(context) }

    var isSignUpMode by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var ageYears by remember { mutableStateOf("") }
    var agreedToAge20Plus by remember { mutableStateOf(false) }
    var agreedToTerms by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val appConfig by remember(repository) { repository.observeAppAdminConfig() }
        .collectAsStateWithLifecycle(initialValue = AppAdminConfig())

    val submitEmailAuth: () -> Unit = {
        focusManager.clearFocus()
        errorMessage = null
        val cleanEmail = email.trim()
        val parsedAge = ageYears.trim().toIntOrNull()
        when {
            isSignUpMode && appConfig.signupsDisabled -> {
                errorMessage = "New account registrations are currently paused by Admin."
            }
            cleanEmail.isBlank() || !cleanEmail.contains("@") -> {
                errorMessage = "Enter a valid email address."
            }
            password.length < 6 -> {
                errorMessage = "Password must be at least 6 characters long."
            }
            isSignUpMode && (fullName.isBlank() || username.isBlank()) -> {
                errorMessage = "Channel Name and Username are required to create your channel."
            }
            isSignUpMode && appConfig.strictAgeGate20Plus && (parsedAge == null || parsedAge < 20) -> {
                errorMessage = "Access restricted: You must be at least 20 years old to register. Users under 20 are strictly prohibited."
            }
            isSignUpMode && appConfig.strictAgeGate20Plus && !agreedToAge20Plus -> {
                errorMessage = "Please tick the 20+ age legal certification & platform liability waiver to register."
            }
            isSignUpMode && !agreedToTerms -> {
                errorMessage = "Please agree to the Terms of Service & Community Guidelines before signing up."
            }
            else -> {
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
                                username = username.trim().removePrefix("@"),
                                email = cleanEmail
                            ).getOrThrow()
                            settingsStore.setAcceptedTerms(true)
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
                        errorMessage = friendlyNetworkMessage(e, "Authentication failed. Please try again.")
                    } finally {
                        isLoading = false
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // GPU-cached atmospheric radial studio glow (zero layout overhead)
        AuthAmbientBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))

            // Staggered Block 1: Hero App Logo & Editorial Brand Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.authStaggeredEntrance(delayMillis = 0, initialOffsetDp = 16f)
            ) {
                AuthHeroLogoSpotlight()
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp
                    ),
                    color = IvoryText
                )
                Spacer(Modifier.height(6.dp))
                AuthFeaturePillStrip()
                Spacer(Modifier.height(10.dp))
                AnimatedContent(
                    targetState = isSignUpMode,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 3 }) togetherWith
                            fadeOut(tween(150))
                    },
                    label = "auth_hero_subtitle"
                ) { signUp ->
                    Text(
                        text = if (signUp) {
                            "Create your channel and start streaming in seconds."
                        } else {
                            stringResource(R.string.auth_welcome_subtitle)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 340.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Staggered Block 2: Elevated Crisp Surface Card with Sliding Tabs & Fields
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(0.9.dp, GlassBorder),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .authStaggeredEntrance(delayMillis = 70, initialOffsetDp = 22f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AuthAnimatedSegmentedTabs(
                        isSignUpMode = isSignUpMode,
                        signInLabel = stringResource(R.string.auth_sign_in_tab),
                        signUpLabel = stringResource(R.string.auth_sign_up_tab),
                        onSelectMode = { targetSignUp ->
                            if (isSignUpMode != targetSignUp) {
                                isSignUpMode = targetSignUp
                                errorMessage = null
                            }
                        }
                    )

                    if (appConfig.isAppShutdown || (isSignUpMode && appConfig.signupsDisabled)) {
                        Surface(
                            color = RubyError.copy(alpha = 0.11f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.8.dp, RubyError.copy(alpha = 0.42f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = RubyError,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (appConfig.isAppShutdown) {
                                        "${appConfig.shutdownTitle.ifBlank { "App Paused" }}: Only Administrator sign-in is active right now."
                                    } else {
                                        "New registrations are temporarily paused by Admin."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RubyError
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isSignUpMode,
                        enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            expandVertically(tween(240, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(150)) +
                            shrinkVertically(tween(200, easing = FastOutSlowInEasing))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            VesperTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = stringResource(R.string.auth_full_name_label),
                                placeholder = "Your channel name",
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Badge,
                                        contentDescription = null,
                                        tint = MutedSilver
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                modifier = Modifier.testTag("auth_fullname_input")
                            )
                            VesperTextField(
                                value = username,
                                onValueChange = { raw ->
                                    username = raw.filterNot { it.isWhitespace() }
                                },
                                label = stringResource(R.string.auth_username_label),
                                placeholder = "creatorhandle",
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.AlternateEmail,
                                        contentDescription = null,
                                        tint = MutedSilver
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Ascii,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                modifier = Modifier.testTag("auth_username_input")
                            )
                            if (appConfig.strictAgeGate20Plus) {
                                VesperTextField(
                                    value = ageYears,
                                    onValueChange = { raw ->
                                        ageYears = raw.filter { it.isDigit() }.take(3)
                                    },
                                    label = "Your Age (Must be 20+)",
                                    placeholder = "e.g. 21",
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                    ),
                                    modifier = Modifier.testTag("auth_age_input")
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
                                tint = MutedSilver
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        modifier = Modifier.testTag("auth_email_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.auth_password_label)) },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { submitEmailAuth() }
                        ),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MutedSilver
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
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = YoutubeRed,
                            unfocusedBorderColor = GlassBorder,
                            focusedLabelColor = YoutubeRed,
                            unfocusedLabelColor = MutedSilver,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText,
                            cursorColor = YoutubeRed,
                            focusedContainerColor = ObsidianElevated.copy(alpha = 0.55f),
                            unfocusedContainerColor = ObsidianElevated.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input")
                    )

                    AnimatedVisibility(
                        visible = isSignUpMode && password.isNotEmpty(),
                        enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
                    ) {
                        AnimatedPasswordStrengthMeter(password = password)
                    }

                    AnimatedVisibility(
                        visible = isSignUpMode,
                        enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (appConfig.strictAgeGate20Plus) {
                                Age20PlusCertificationCheckbox(
                                    checked = agreedToAge20Plus,
                                    onCheckedChange = {
                                        agreedToAge20Plus = it
                                        if (it) errorMessage = null
                                    },
                                    testTag = "auth_age_checkbox"
                                )
                            }
                            TermsAcceptanceCheckbox(
                                checked = agreedToTerms,
                                onCheckedChange = {
                                    agreedToTerms = it
                                    if (it) errorMessage = null
                                },
                                onReadTermsClick = { showTermsDialog = true },
                                testTag = "auth_terms_checkbox"
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = errorMessage != null,
                        enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
                    ) {
                        Surface(
                            color = RubyError.copy(alpha = 0.11f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.8.dp, RubyError.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .authErrorShake(errorMessage)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = RubyError,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RubyError
                                )
                            }
                        }
                    }

                    ShimmeringLuxuryButton(
                        text = if (isSignUpMode) stringResource(R.string.auth_sign_up_cta) else stringResource(R.string.auth_sign_in_cta),
                        isLoading = isLoading,
                        onClick = submitEmailAuth,
                        testTag = "auth_primary_submit_button",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            TextButton(
                onClick = { showTermsDialog = true },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .authStaggeredEntrance(delayMillis = 130, initialOffsetDp = 12f)
            ) {
                Text(
                    text = "Terms of Service & Community Guidelines",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSilver
                )
            }

            Spacer(Modifier.height(12.dp))
        }

        if (showTermsDialog) {
            TermsAndGuidelinesDialog(onDismiss = { showTermsDialog = false })
        }
    }
}
