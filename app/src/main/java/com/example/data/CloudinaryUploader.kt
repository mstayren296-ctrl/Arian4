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
import okio.BufferedSink
import org.json.JSONObject
import java.io.IOException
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

            val multipartBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("upload_preset", uploadPreset.trim())
                .addFormDataPart("folder", folder)
                .addFormDataPart("file", fileName, fileRequestBody)
                .build()

            val request = Request.Builder()
                .url(VesperSettingsStore.CLOUDINARY_UPLOAD_ENDPOINT)
                .post(multipartBody)
                .build()

            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errorMsg = runCatching {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message")
                    }.getOrNull()?.takeIf { it.isNotBlank() }
                        ?: "Cloudinary upload failed (HTTP ${response.code}). Check your unsigned upload_preset."
                    return@withContext Result.failure(IllegalStateException(errorMsg))
                }

                val json = JSONObject(rawBody)
                val secureUrl = json.optString("secure_url")
                val resourceType = json.optString("resource_type").ifBlank {
                    if (mimeType.startsWith("video")) "video" else "image"
                }
                val publicId = json.optString("public_id")
                if (secureUrl.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Cloudinary response missing secure_url."))
                }
                onProgress(1f)
                Result.success(
                    CloudinaryUploadResult(
                        secureUrl = secureUrl,
                        resourceType = resourceType,
                        publicId = publicId
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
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
