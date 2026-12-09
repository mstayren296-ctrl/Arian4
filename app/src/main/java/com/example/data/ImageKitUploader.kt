package com.example.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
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
import java.util.concurrent.TimeUnit

data class ImageKitUploadResult(
    val secureUrl: String,
    val resourceType: String,
    val fileId: String,
    val thumbnailUrl: String = ""
)

class ImageKitUploader(context: Context) {
    private val appContext = context.applicationContext

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    suspend fun uploadMedia(
        uri: Uri,
        folder: String,
        onProgress: (Float) -> Unit
    ): Result<ImageKitUploadResult> = withContext(Dispatchers.IO) {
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

            executeImageKitRequest(
                fileName = fileName,
                fileRequestBody = fileRequestBody,
                fallbackMime = mimeType,
                folder = folder,
                onProgress = onProgress
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadPreparedFile(
        file: File,
        mimeType: String,
        folder: String,
        onProgress: (Float) -> Unit
    ): Result<ImageKitUploadResult> = withContext(Dispatchers.IO) {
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

            executeImageKitRequest(
                fileName = file.name,
                fileRequestBody = fileRequestBody,
                fallbackMime = cleanMime,
                folder = folder,
                onProgress = onProgress
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadAudioFile(
        file: File,
        folder: String
    ): Result<ImageKitUploadResult> = withContext(Dispatchers.IO) {
        try {
            val requestBody = file.asRequestBody("audio/mp4".toMediaTypeOrNull())
            executeImageKitRequest(
                fileName = file.name,
                fileRequestBody = requestBody,
                fallbackMime = "video/mp4",
                folder = folder,
                onProgress = {}
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun executeImageKitRequest(
        fileName: String,
        fileRequestBody: RequestBody,
        fallbackMime: String,
        folder: String,
        onProgress: (Float) -> Unit
    ): Result<ImageKitUploadResult> {
        val config = ImageKitConfigResolver.resolve()
        if (!config.isConfigured) {
            return Result.failure(
                IllegalStateException(
                    "Cloud media upload is currently unavailable."
                )
            )
        }

        val normalizedFolder = folder.trim().let { raw ->
            if (raw.isBlank()) "" else if (raw.startsWith("/")) raw else "/$raw"
        }

        val bodyBuilder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("fileName", fileName.ifBlank { "vesper_${System.currentTimeMillis()}.mp4" })
            .addFormDataPart("useUniqueFileName", "true")
            .addFormDataPart("responseFields", "thumbnailUrl")

        if (normalizedFolder.isNotBlank()) {
            bodyBuilder.addFormDataPart("folder", normalizedFolder)
        }
        bodyBuilder.addFormDataPart("file", fileName, fileRequestBody)

        val request = Request.Builder()
            .url(config.uploadEndpoint)
            .header("Authorization", Credentials.basic(config.privateKey, ""))
            .post(bodyBuilder.build())
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val rawErr = runCatching {
                    JSONObject(rawBody).optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() }

                val friendlyMsg = rawErr?.takeIf { it.isNotBlank() }
                    ?: "Media upload failed (HTTP ${response.code})."
                return Result.failure(IllegalStateException(friendlyMsg))
            }

            val json = JSONObject(rawBody)
            val secureUrl = json.optString("url")
            val fileType = json.optString("fileType")
            val resourceType = when {
                fallbackMime.startsWith("video") || fallbackMime.startsWith("audio") -> "video"
                fallbackMime.startsWith("image") || fileType == "image" -> "image"
                else -> "video"
            }
            val fileId = json.optString("fileId")
            val thumbnailUrl = json.optString("thumbnailUrl")
            if (secureUrl.isBlank()) {
                return Result.failure(IllegalStateException("Media upload response missing URL."))
            }
            onProgress(1f)
            return Result.success(
                ImageKitUploadResult(
                    secureUrl = secureUrl,
                    resourceType = resourceType,
                    fileId = fileId,
                    thumbnailUrl = thumbnailUrl
                )
            )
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
