package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object FirebaseBootstrap {
    private const val API_KEY = "AIzaSyDCwxBa7PcFVNDW9y4ZLh4RP_mOOCzvwnQ"
    private const val APPLICATION_ID = "1:1099409620500:android:4f3f41bf73210d6868b101"
    private const val PROJECT_ID = "social-b467d"
    private const val DATABASE_URL = "https://social-b467d-default-rtdb.firebaseio.com"
    private const val STORAGE_BUCKET = "social-b467d.firebasestorage.app"
    private const val MESSAGING_SENDER_ID = "1099409620500"

    @Volatile
    private var persistenceConfigured = false

    @Synchronized
    fun ensureInitialized(context: Context) {
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApiKey(API_KEY)
                .setApplicationId(APPLICATION_ID)
                .setProjectId(PROJECT_ID)
                .setDatabaseUrl(DATABASE_URL)
                .setStorageBucket(STORAGE_BUCKET)
                .setGcmSenderId(MESSAGING_SENDER_ID)
                .build()
            FirebaseApp.initializeApp(appContext, options)
        }
        if (!persistenceConfigured) {
            runCatching {
                FirebaseDatabase.getInstance(DATABASE_URL).setPersistenceEnabled(true)
            }
            runCatching {
                val firestore = FirebaseFirestore.getInstance()
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                firestore.firestoreSettings = settings
            }
            persistenceConfigured = true
        }
    }

    val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    val rtdb: FirebaseDatabase
        get() = FirebaseDatabase.getInstance(DATABASE_URL)
}

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun isOfflineThrowable(throwable: Throwable?): Boolean {
    if (throwable == null) return false
    return generateSequence(throwable) { it.cause }.any { err ->
        val fsOffline = (err as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.UNAVAILABLE
        val msg = err.message.orEmpty().lowercase()
        fsOffline ||
            err is UnknownHostException ||
            err is ConnectException ||
            err is SocketTimeoutException ||
            (err is IOException && (msg.contains("network") || msg.contains("timeout") || msg.contains("host"))) ||
            msg.contains("client is offline") ||
            msg.contains("failed to get document because the client is offline") ||
            msg.contains("unable to resolve host") ||
            msg.contains("failed to resolve name") ||
            msg.contains("network error") ||
            msg.contains("offline") ||
            msg.contains("unavailable")
    }
}

fun friendlyNetworkMessage(
    throwable: Throwable?,
    fallback: String = "Something went wrong. Please try again."
): String {
    if (throwable == null) return fallback
    if (isOfflineThrowable(throwable)) {
        return "You're offline. Check your connection and tap Retry."
    }
    val raw = throwable.localizedMessage?.trim().orEmpty()
    if (raw.isBlank() ||
        raw.contains("FirebaseFirestoreException", ignoreCase = true) ||
        raw.contains("PERMISSION_DENIED", ignoreCase = true)
    ) {
        return fallback
    }
    return raw
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}
