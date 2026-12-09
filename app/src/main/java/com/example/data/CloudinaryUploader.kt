package com.example.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class CloudinaryUploadResult(
    val secureUrl: String,
    val resourceType: String, // "video" or "image"
    val publicId: String
)

class CloudinaryUploader(context: Context) {
    private val appContext = context.applicationContext

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    suspend fun uploadMedia(
        uri: Uri,
        uploadPreset: String,
        folder: String,
        apiKey: String = "",
        apiSecret: String = "",
        onProgress: (Float) -> Unit
    ): Result<CloudinaryUploadResult> = withContext(Dispatchers.IO) {
        try {
            val resolver = appContext.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            val fileName = resolveFileName(resolver, uri, mimeType)
            val totalBytes = resolveFileSize(resolver, uri)

            val fileRequestBody = object : RequestBody() {
                override fun contentType() = mimeType.toMediaTypeOrNull()

                override fun contentLength(): Long = totalBytes

                override fun writeTo(sink: BufferedSink) {
                    val inputStream = resolver.openInputStream(uri)
                        ?: throw IOException("Unable to read selected file from device.")
                    inputStream.use { stream ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var uploaded = 0L
                        var read: Int
                        onProgress(0.02f)
                        while (stream.read(buffer).also { read = it } != -1) {
                            sink.write(buffer, 0, read)
                            uploaded += read
                            if (totalBytes > 0L) {
                                val fraction = (uploaded.toFloat() / totalBytes.toFloat()).coerceIn(0.02f, 0.96f)
                                onProgress(fraction)
                            }
                        }
                    }
                }
            }

            executeCloudinaryRequest(
                fileName = fileName,
                fileRequestBody = fileRequestBody,
                fallbackMime = mimeType,
                uploadPreset = uploadPreset,
                folder = folder,
                apiKey = apiKey,
                apiSecret = apiSecret,
                onProgress = onProgress
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadPreparedFile(
        file: File,
        mimeType: String,
        uploadPreset: String,
        folder: String,
        apiKey: String = "",
        apiSecret: String = "",
        onProgress: (Float) -> Unit
    ): Result<CloudinaryUploadResult> = withContext(Dispatchers.IO) {
        try {
            val totalBytes = file.length()
            val cleanMime = mimeType.ifBlank { "video/mp4" }
            val fileRequestBody = object : RequestBody() {
                override fun contentType() = cleanMime.toMediaTypeOrNull()

                override fun contentLength(): Long = totalBytes

                override fun writeTo(sink: BufferedSink) {
                    file.inputStream().use { stream ->
                        val buffer = ByteArray(32 * 1024)
                        var uploaded = 0L
                        var read: Int
                        onProgress(0.02f)
                        while (stream.read(buffer).also { read = it } != -1) {
                            sink.write(buffer, 0, read)
                            uploaded += read
                            if (totalBytes > 0L) {
                                val fraction = (uploaded.toFloat() / totalBytes.toFloat()).coerceIn(0.02f, 0.96f)
                                onProgress(fraction)
                            }
                        }
                    }
                }
            }

            executeCloudinaryRequest(
                fileName = file.name,
                fileRequestBody = fileRequestBody,
                fallbackMime = cleanMime,
                uploadPreset = uploadPreset,
                folder = folder,
                apiKey = apiKey,
                apiSecret = apiSecret,
                onProgress = onProgress
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadAudioFile(
        file: File,
        uploadPreset: String,
        folder: String,
        apiKey: String = "",
        apiSecret: String = ""
    ): Result<CloudinaryUploadResult> = withContext(Dispatchers.IO) {
        try {
            val requestBody = file.asRequestBody("audio/mp4".toMediaTypeOrNull())
            executeCloudinaryRequest(
                fileName = file.name,
                fileRequestBody = requestBody,
                fallbackMime = "video/mp4",
                uploadPreset = uploadPreset,
                folder = folder,
                apiKey = apiKey,
                apiSecret = apiSecret,
                onProgress = {}
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun executeCloudinaryRequest(
        fileName: String,
        fileRequestBody: RequestBody,
        fallbackMime: String,
        uploadPreset: String,
        folder: String,
        apiKey: String,
        apiSecret: String,
        onProgress: (Float) -> Unit
    ): Result<CloudinaryUploadResult> {
        val cleanKey = apiKey.trim()
        val cleanSecret = apiSecret.trim()
        val cleanPreset = uploadPreset.trim()

        val bodyBuilder = MultipartBody.Builder().setType(MultipartBody.FORM)

        if (cleanKey.isNotEmpty() && cleanSecret.isNotEmpty()) {
            // Signed upload mode: no upload_preset required
            val timestamp = (System.currentTimeMillis() / 1000L).toString()
            val paramsToSign = buildString {
                if (folder.isNotBlank()) append("folder=").append(folder).append("&")
                append("timestamp=").append(timestamp)
                if (cleanPreset.isNotBlank() && cleanPreset != VesperSettingsStore.DEFAULT_UPLOAD_PRESET) {
                    // Keep minimal sorted params: folder, timestamp, upload_preset
                }
            }
            val signature = sha1Hex(paramsToSign + cleanSecret)
            bodyBuilder
                .addFormDataPart("api_key", cleanKey)
                .addFormDataPart("timestamp", timestamp)
                .addFormDataPart("signature", signature)
            if (folder.isNotBlank()) {
                bodyBuilder.addFormDataPart("folder", folder)
            }
        } else {
            if (cleanPreset.isBlank()) {
                return Result.failure(
                    IllegalStateException(
                        "Enter your Cloudinary Unsigned Upload Preset (or switch to Signed Upload with API Key & Secret)."
                    )
                )
            }
            bodyBuilder.addFormDataPart("upload_preset", cleanPreset)
            if (folder.isNotBlank()) {
                bodyBuilder.addFormDataPart("folder", folder)
            }
        }

        bodyBuilder.addFormDataPart("file", fileName, fileRequestBody)

        val request = Request.Builder()
            .url(VesperSettingsStore.CLOUDINARY_UPLOAD_ENDPOINT)
            .post(bodyBuilder.build())
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val rawErr = runCatching {
                    JSONObject(rawBody).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() }

                val friendlyMsg = when {
                    rawErr?.contains("Upload preset", ignoreCase = true) == true ->
                        "Cloudinary preset \"$cleanPreset\" not found on cloud ${VesperSettingsStore.CLOUDINARY_CLOUD_NAME}. Create an Unsigned preset in Cloudinary Dashboard (Settings -> Upload -> Add upload preset -> Signing Mode: Unsigned) or enter your Cloudinary API Key & Secret below."
                    !rawErr.isNullOrBlank() -> rawErr
                    else -> "Cloudinary upload failed (HTTP ${response.code})."
                }
                return Result.failure(IllegalStateException(friendlyMsg))
            }

            val json = JSONObject(rawBody)
            val secureUrl = json.optString("secure_url")
            val resourceType = json.optString("resource_type").ifBlank {
                if (fallbackMime.startsWith("video") || fallbackMime.startsWith("audio")) "video" else "image"
            }
            val publicId = json.optString("public_id")
            if (secureUrl.isBlank()) {
                return Result.failure(IllegalStateException("Cloudinary response missing secure_url."))
            }
            onProgress(1f)
            return Result.success(
                CloudinaryUploadResult(
                    secureUrl = secureUrl,
                    resourceType = resourceType,
                    publicId = publicId
                )
            )
        }
    }

    private fun sha1Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun resolveFileName(resolver: ContentResolver, uri: Uri, mimeType: String): String {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        val ext = when {
            mimeType.startsWith("video/") -> mimeType.substringAfter("video/").substringBefore(";")
            mimeType.startsWith("image/") -> mimeType.substringAfter("image/").substringBefore(";")
            else -> "bin"
        }
        return "vesper_${System.currentTimeMillis()}.$ext"
    }

    private fun resolveFileSize(resolver: ContentResolver, uri: Uri): Long {
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !cursor.isNull(idx)) {
                    return cursor.getLong(idx)
                }
            }
        }
        return -1L
    }
}
