package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vesperDataStore by preferencesDataStore(name = "vesper_settings")

class VesperSettingsStore(context: Context) {
    private val appContext = context.applicationContext

    val uploadPresetFlow: Flow<String> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_UPLOAD_PRESET] ?: DEFAULT_UPLOAD_PRESET
    }

    val cloudinaryApiKeyFlow: Flow<String> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_CLOUDINARY_API_KEY] ?: ""
    }

    val cloudinaryApiSecretFlow: Flow<String> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_CLOUDINARY_API_SECRET] ?: ""
    }

    val googleWebClientIdFlow: Flow<String> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_GOOGLE_WEB_CLIENT_ID] ?: ""
    }

    val hasPromptedPermissionsFlow: Flow<Boolean> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_PROMPTED_PERMISSIONS] ?: false
    }

    suspend fun saveUploadPreset(preset: String) {
        val cleaned = preset.trim()
        appContext.vesperDataStore.edit { prefs ->
            prefs[KEY_UPLOAD_PRESET] = cleaned
        }
    }

    suspend fun saveCloudinaryCredentials(apiKey: String, apiSecret: String) {
        appContext.vesperDataStore.edit { prefs ->
            prefs[KEY_CLOUDINARY_API_KEY] = apiKey.trim()
            prefs[KEY_CLOUDINARY_API_SECRET] = apiSecret.trim()
        }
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
        const val CLOUDINARY_CLOUD_NAME = "zmkreaym"
        const val CLOUDINARY_UPLOAD_ENDPOINT =
            "https://api.cloudinary.com/v1_1/$CLOUDINARY_CLOUD_NAME/auto/upload"
        const val DEFAULT_UPLOAD_PRESET = "ml_default"

        private val KEY_UPLOAD_PRESET = stringPreferencesKey("cloudinary_upload_preset")
        private val KEY_CLOUDINARY_API_KEY = stringPreferencesKey("cloudinary_api_key")
        private val KEY_CLOUDINARY_API_SECRET = stringPreferencesKey("cloudinary_api_secret")
        private val KEY_GOOGLE_WEB_CLIENT_ID = stringPreferencesKey("google_web_client_id")
        private val KEY_PROMPTED_PERMISSIONS = booleanPreferencesKey("has_prompted_permissions")
    }
}
