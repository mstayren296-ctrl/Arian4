package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vesperDataStore by preferencesDataStore(name = "vesper_settings")

data class ResolvedCloudinaryConfig(
    val cloudName: String,
    val apiKey: String,
    val apiSecret: String
) {
    val uploadEndpoint: String
        get() = "https://api.cloudinary.com/v1_1/$cloudName/auto/upload"

    val isConfigured: Boolean
        get() = apiKey.isNotBlank() &&
            apiSecret.isNotBlank() &&
            !apiKey.contains("your_api_key", ignoreCase = true) &&
            !apiSecret.contains("your_api_secret", ignoreCase = true) &&
            !apiKey.startsWith("<") &&
            !apiSecret.startsWith("<")
}

object CloudinaryConfigResolver {
    private const val DEFAULT_CLOUD_NAME = "zmkreaym"

    fun resolve(): ResolvedCloudinaryConfig {
        val raw = BuildConfig.CLOUDINARY_URL
            .trim()
            .removeSurrounding("\"")
            .removeSurrounding("'")
            .let { value ->
                if (value.startsWith("CLOUDINARY_URL=", ignoreCase = true)) {
                    value.substringAfter("=")
                } else {
                    value
                }
            }
            .trim()
            .removeSurrounding("\"")
            .removeSurrounding("'")
        if (raw.startsWith("cloudinary://", ignoreCase = true)) {
            val withoutScheme = raw.substringAfter("://")
            val credsPart = withoutScheme.substringBefore("@", "")
            val cloudPart = withoutScheme.substringAfter("@", DEFAULT_CLOUD_NAME)
                .substringBefore("/")
                .substringBefore("?")
                .trim()
                .ifBlank { DEFAULT_CLOUD_NAME }

            val pieces = credsPart.split(":")
            if (pieces.size == 2) {
                return ResolvedCloudinaryConfig(
                    cloudName = cloudPart,
                    apiKey = pieces[0].trim(),
                    apiSecret = pieces[1].trim()
                )
            }
        }
        return ResolvedCloudinaryConfig(
            cloudName = DEFAULT_CLOUD_NAME,
            apiKey = "",
            apiSecret = ""
        )
    }
}

class VesperSettingsStore(context: Context) {
    private val appContext = context.applicationContext

    val googleWebClientIdFlow: Flow<String> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_GOOGLE_WEB_CLIENT_ID] ?: ""
    }

    val hasPromptedPermissionsFlow: Flow<Boolean> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_PROMPTED_PERMISSIONS] ?: false
    }

    suspend fun saveGoogleWebClientId(clientId: String) {
        appContext.vesperDataStore.edit { prefs ->
            prefs[KEY_GOOGLE_WEB_CLIENT_ID] = clientId.trim()
        }
    }

    suspend fun setHasPromptedPermissions(prompted: Boolean) {
        appContext.vesperDataStore.edit { prefs ->
            prefs[KEY_PROMPTED_PERMISSIONS] = prompted
        }
    }

    companion object {
        private val KEY_GOOGLE_WEB_CLIENT_ID = stringPreferencesKey("google_web_client_id")
        private val KEY_PROMPTED_PERMISSIONS = booleanPreferencesKey("has_prompted_permissions")
    }
}
