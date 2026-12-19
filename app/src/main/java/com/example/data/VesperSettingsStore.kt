package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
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
    @Volatile
    private var overrideBotToken: String = ""

    @Volatile
    private var overrideChannelId: String = ""

    fun updateRuntimeOverrides(botToken: String, channelId: String) {
        overrideBotToken = botToken.trim()
        overrideChannelId = channelId.trim()
    }

    fun resolve(
        buildBotToken: String = BuildConfig.TELEGRAM_BOT_TOKEN,
        buildChannelId: String = BuildConfig.TELEGRAM_CHANNEL_ID
    ): ResolvedTelegramConfig {
        val buildCfg = ResolvedTelegramConfig.parse(
            rawBotToken = buildBotToken,
            rawChannelId = buildChannelId
        )
        if (buildCfg.isConfigured) {
            return buildCfg
        }
        if (overrideBotToken.isNotBlank()) {
            val overrideCfg = ResolvedTelegramConfig.parse(
                rawBotToken = overrideBotToken,
                rawChannelId = overrideChannelId.ifBlank { buildChannelId }
            )
            if (overrideCfg.isConfigured) {
                return overrideCfg
            }
        }
        return buildCfg
    }
}

class VesperSettingsStore(context: Context) {
    private val appContext = context.applicationContext

    val googleWebClientIdFlow: Flow<String> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_GOOGLE_WEB_CLIENT_ID] ?: ""
    }

    val telegramBotTokenFlow: Flow<String> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_TELEGRAM_BOT_TOKEN] ?: ""
    }

    val telegramChannelIdFlow: Flow<String> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_TELEGRAM_CHANNEL_ID] ?: ResolvedTelegramConfig.DEFAULT_CHANNEL_ID
    }

    val hasPromptedPermissionsFlow: Flow<Boolean> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_PROMPTED_PERMISSIONS] ?: false
    }

    val isDarkModeFlow: Flow<Boolean> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_DARK_MODE] ?: false
    }

    val hasDoneInitialWipeV2Flow: Flow<Boolean> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_INITIAL_WIPE_V2] ?: false
    }

    val watchHistoryIdsFlow: Flow<List<String>> = appContext.vesperDataStore.data.map { prefs ->
        val raw = prefs[KEY_WATCH_HISTORY_IDS].orEmpty()
        if (raw.isBlank()) emptyList() else raw.split(",").filter { it.isNotBlank() }.distinct()
    }

    val blockedUserIdsFlow: Flow<Set<String>> = appContext.vesperDataStore.data.map { prefs ->
        val raw = prefs[KEY_BLOCKED_USER_IDS].orEmpty()
        if (raw.isBlank()) emptySet() else raw.split(",").filter { it.isNotBlank() }.toSet()
    }

    fun hiddenPostIdsFlow(userId: String): Flow<Set<String>> {
        val key = hiddenPostIdsKey(userId)
        return appContext.vesperDataStore.data.map { prefs ->
            val raw = prefs[key].orEmpty()
            if (raw.isBlank()) emptySet() else raw.split(",").filter { it.isNotBlank() }.toSet()
        }
    }

    fun groupNameStickerFlow(userId: String): Flow<String> {
        val key = groupNameStickerKey(userId)
        return appContext.vesperDataStore.data.map { prefs ->
            prefs[key] ?: "❄️"
        }
    }

    val acceptedTermsFlow: Flow<Boolean> = appContext.vesperDataStore.data.map { prefs ->
        prefs[KEY_ACCEPTED_TERMS] ?: false
    }

    suspend fun saveGoogleWebClientId(clientId: String) {
        appContext.vesperDataStore.edit { prefs ->
            prefs[KEY_GOOGLE_WEB_CLIENT_ID] = clientId.trim()
        }
    }

    suspend fun saveTelegramConfig(botToken: String, channelId: String) {
        val cleanToken = botToken.trim()
        val cleanChannel = channelId.trim().ifBlank { ResolvedTelegramConfig.DEFAULT_CHANNEL_ID }
        TelegramConfigResolver.updateRuntimeOverrides(cleanToken, cleanChannel)
        appContext.vesperDataStore.edit { prefs ->
            prefs[KEY_TELEGRAM_BOT_TOKEN] = cleanToken
            prefs[KEY_TELEGRAM_CHANNEL_ID] = cleanChannel
        }
    }

    suspend fun setHasPromptedPermissions(prompted: Boolean) {
        appContext.vesperDataStore.edit { prefs ->
            prefs[KEY_PROMPTED_PERMISSIONS] = prompted
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        appContext.vesperDataStore.edit { prefs ->
            prefs[KEY_DARK_MODE] = enabled
        }
    }

    suspend fun setInitialWipeV2Done(done: Boolean) {
        appContext.vesperDataStore.edit { prefs ->
            prefs[KEY_INITIAL_WIPE_V2] = done
        }
    }

    suspend fun setAcceptedTerms(accepted: Boolean) {
        appContext.vesperDataStore.edit { prefs ->
            prefs[KEY_ACCEPTED_TERMS] = accepted
        }
    }

    suspend fun blockUserId(uid: String) {
        val clean = uid.trim()
        if (clean.isBlank()) return
        appContext.vesperDataStore.edit { prefs ->
            val current = prefs[KEY_BLOCKED_USER_IDS].orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
                .toMutableSet()
            current.add(clean)
            prefs[KEY_BLOCKED_USER_IDS] = current.joinToString(",")
        }
    }

    suspend fun unblockUserId(uid: String) {
        val clean = uid.trim()
        if (clean.isBlank()) return
        appContext.vesperDataStore.edit { prefs ->
            val current = prefs[KEY_BLOCKED_USER_IDS].orEmpty()
                .split(",")
                .filter { it.isNotBlank() && it != clean }
            prefs[KEY_BLOCKED_USER_IDS] = current.joinToString(",")
        }
    }

    suspend fun recordWatchHistoryId(postId: String) {
        val clean = postId.trim()
        if (clean.isBlank()) return
        appContext.vesperDataStore.edit { prefs ->
            val current = prefs[KEY_WATCH_HISTORY_IDS].orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
            val updated = (listOf(clean) + current.filterNot { it == clean }).take(50)
            prefs[KEY_WATCH_HISTORY_IDS] = updated.joinToString(",")
        }
    }

    suspend fun hidePostId(userId: String, postId: String) {
        val cleanPost = postId.trim()
        if (cleanPost.isBlank()) return
        val key = hiddenPostIdsKey(userId)
        appContext.vesperDataStore.edit { prefs ->
            val current = prefs[key].orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
                .toMutableSet()
            current.add(cleanPost)
            prefs[key] = current.joinToString(",")
        }
    }

    suspend fun saveGroupNameSticker(userId: String, sticker: String) {
        val key = groupNameStickerKey(userId)
        appContext.vesperDataStore.edit { prefs ->
            prefs[key] = sticker
        }
    }

    private fun groupNameStickerKey(userId: String): Preferences.Key<String> {
        val safeUid = userId.trim().ifBlank { "default" }
        return stringPreferencesKey("group_name_sticker_$safeUid")
    }

    private fun hiddenPostIdsKey(userId: String): Preferences.Key<String> {
        val safeUid = userId.trim().ifBlank { "default" }
        return stringPreferencesKey("hidden_post_ids_$safeUid")
    }

    suspend fun clearLocalWatchHistory() {
        appContext.vesperDataStore.edit { prefs ->
            prefs.remove(KEY_WATCH_HISTORY_IDS)
        }
    }

    companion object {
        private val KEY_GOOGLE_WEB_CLIENT_ID = stringPreferencesKey("google_web_client_id")
        private val KEY_TELEGRAM_BOT_TOKEN = stringPreferencesKey("telegram_bot_token")
        private val KEY_TELEGRAM_CHANNEL_ID = stringPreferencesKey("telegram_channel_id")
        private val KEY_PROMPTED_PERMISSIONS = booleanPreferencesKey("has_prompted_permissions")
        private val KEY_DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        private val KEY_INITIAL_WIPE_V2 = booleanPreferencesKey("initial_wipe_v2_done")
        private val KEY_WATCH_HISTORY_IDS = stringPreferencesKey("watch_history_ids")
        private val KEY_BLOCKED_USER_IDS = stringPreferencesKey("blocked_user_ids")
        private val KEY_ACCEPTED_TERMS = booleanPreferencesKey("accepted_terms_v1")
    }
}
