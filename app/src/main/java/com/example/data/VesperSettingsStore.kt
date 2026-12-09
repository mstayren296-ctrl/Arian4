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

data class ResolvedImageKitConfig(
    val urlEndpoint: String,
    val privateKey: String
) {
    val uploadEndpoint: String
        get() = "https://upload.imagekit.io/api/v1/files/upload"

    val hasPlaceholder: Boolean
        get() = privateKey.contains("your_imagekit", ignoreCase = true) ||
            privateKey.contains("<") ||
            privateKey.contains(">")

    val isConfigured: Boolean
        get() = privateKey.isNotBlank() && !hasPlaceholder

    companion object {
        const val DEFAULT_URL_ENDPOINT = "https://ik.imagekit.io/emoudvvoe"

        fun parse(
            rawPrivateKey: String,
            rawUrlEndpoint: String = DEFAULT_URL_ENDPOINT
        ): ResolvedImageKitConfig {
            val cleanKey = rawPrivateKey
                .trim()
                .removeSurrounding("\"")
                .removeSurrounding("'")
                .let { value ->
                    if (value.startsWith("IMAGEKIT_PRIVATE_KEY=", ignoreCase = true)) {
                        value.substringAfter("=")
                    } else {
                        value
                    }
                }
                .trim()
                .removeSurrounding("\"")
                .removeSurrounding("'")

            val cleanEndpoint = rawUrlEndpoint
                .trim()
                .removeSurrounding("\"")
                .removeSurrounding("'")
                .let { value ->
                    if (value.startsWith("IMAGEKIT_URL_ENDPOINT=", ignoreCase = true)) {
                        value.substringAfter("=")
                    } else {
                        value
                    }
                }
                .trim()
                .trimEnd('/')
                .ifBlank { DEFAULT_URL_ENDPOINT }

            return ResolvedImageKitConfig(
                urlEndpoint = cleanEndpoint,
                privateKey = cleanKey
            )
        }
    }
}

object ImageKitConfigResolver {
    fun resolve(): ResolvedImageKitConfig = ResolvedImageKitConfig.parse(
        rawPrivateKey = BuildConfig.IMAGEKIT_PRIVATE_KEY,
        rawUrlEndpoint = BuildConfig.IMAGEKIT_URL_ENDPOINT
    )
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
