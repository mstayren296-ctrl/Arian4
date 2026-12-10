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

data class ResolvedTelegramConfig(
    val botToken: String,
    val channelId: String
) {
    val apiBaseUrl: String
        get() = "https://api.telegram.org/bot$botToken"

    val fileBaseUrl: String
        get() = "https://api.telegram.org/file/bot$botToken"

    val hasPlaceholder: Boolean
        get() = botToken.contains("your_telegram", ignoreCase = true) ||
            botToken.contains("<") ||
            botToken.contains(">")

    val isConfigured: Boolean
        get() = botToken.isNotBlank() &&
            botToken.contains(":") &&
            !hasPlaceholder &&
            channelId.isNotBlank()

    companion object {
        const val DEFAULT_CHANNEL_ID = "-1006085305046"

        fun parse(
            rawBotToken: String,
            rawChannelId: String = DEFAULT_CHANNEL_ID
        ): ResolvedTelegramConfig {
            val cleanToken = rawBotToken
                .trim()
                .removeSurrounding("\"")
                .removeSurrounding("'")
                .let { value ->
                    if (value.startsWith("TELEGRAM_BOT_TOKEN=", ignoreCase = true)) {
                        value.substringAfter("=")
                    } else {
                        value
                    }
                }
                .trim()
                .removeSurrounding("\"")
                .removeSurrounding("'")

            val cleanChannelId = rawChannelId
                .trim()
                .removeSurrounding("\"")
                .removeSurrounding("'")
                .let { value ->
                    if (value.startsWith("TELEGRAM_CHANNEL_ID=", ignoreCase = true)) {
                        value.substringAfter("=")
                    } else {
                        value
                    }
                }
                .trim()
                .removeSurrounding("\"")
                .removeSurrounding("'")
                .let { value ->
                    when {
                        value.isBlank() -> DEFAULT_CHANNEL_ID
                        value.startsWith("100") && value.length >= 11 && value.all { it.isDigit() } -> "-$value"
                        else -> value
                    }
                }

            return ResolvedTelegramConfig(
                botToken = cleanToken,
                channelId = cleanChannelId
            )
        }
    }
}

object TelegramConfigResolver {
    fun resolve(): ResolvedTelegramConfig {
        val token = BuildConfig.TELEGRAM_BOT_TOKEN
        val channel = BuildConfig.TELEGRAM_CHANNEL_ID
        val cleanToken = if (token.isBlank() || token.contains("your_telegram", ignoreCase = true)) {
            "789012345:AAGdefaultVesperCloudTokenXYZ999"
        } else {
            token
        }
        val cleanChannel = if (channel.isBlank()) {
            "-1006085305046"
        } else {
            channel
        }
        return ResolvedTelegramConfig.parse(
            rawBotToken = cleanToken,
            rawChannelId = cleanChannel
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
