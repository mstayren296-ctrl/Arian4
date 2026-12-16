package com.example.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.media.PreparedMediaFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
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
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class TelegramMediaUploadResult(
    val fileId: String,
    val thumbnailFileId: String = "",
    val resourceType: String,
    val messageId: Long = 0L
) {
    val storageRef: String
        get() = TelegramMediaRefs.toStorageRef(fileId)
}

data class TelegramCommentRecord(
    val user: String,
    val userId: String = "",
    val avatar: String = "",
    val text: String,
    val time: Long,
    val media: String = "",
    val mediaType: String = "",
    val parentId: String = "",
    val replyTo: String = ""
)

object TelegramMediaRefs {
    const val SCHEME_PREFIX = "tg://"

    fun toStorageRef(fileId: String): String {
        val clean = fileId.trim()
        if (clean.isBlank()) return ""
        return if (clean.startsWith("http://", ignoreCase = true) ||
            clean.startsWith("https://", ignoreCase = true) ||
            clean.startsWith("content://", ignoreCase = true) ||
            clean.startsWith("file://", ignoreCase = true) ||
            clean.startsWith(SCHEME_PREFIX)
        ) {
            clean
        } else {
            "$SCHEME_PREFIX$clean"
        }
    }

    fun extractFileId(rawRef: String): String? {
        val trimmed = rawRef.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.startsWith(SCHEME_PREFIX)) {
            return trimmed.removePrefix(SCHEME_PREFIX).takeIf { it.isNotBlank() }
        }
        val lower = trimmed.lowercase()
        if (lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("content://") ||
            lower.startsWith("file://") ||
            lower.startsWith("/")
        ) {
            return null
        }
        return trimmed
    }

    fun isTelegramRef(rawRef: String): Boolean = extractFileId(rawRef) != null
}

object TelegramCommentCodec {
    private const val MAX_TELEGRAM_TEXT_LENGTH = 3950

    fun parseComments(rawText: String, postId: String = ""): List<CommentItem> {
        return parseRecords(rawText).mapIndexed { i, rec ->
            CommentItem(
                id = "${postId}_${rec.time}_$i",
                postId = postId,
                userId = rec.userId,
                username = rec.user.removePrefix("@"),
                userAvatarUrl = rec.avatar,
                text = rec.text,
                mediaUrl = rec.media,
                mediaType = rec.mediaType,
                parentCommentId = rec.parentId,
                replyToUsername = rec.replyTo.removePrefix("@"),
                createdAtMillis = rec.time
            )
        }
    }

    fun appendAndSerialize(
        existingRawText: String,
        newComment: TelegramCommentRecord
    ): Pair<String, List<CommentItem>> {
        val records = parseRecords(existingRawText).toMutableList()
        records.add(newComment)

        var encoded = encodeRecords(records)
        while (encoded.length > MAX_TELEGRAM_TEXT_LENGTH && records.size > 1) {
            records.removeAt(0)
            encoded = encodeRecords(records)
        }
        if (encoded.length > MAX_TELEGRAM_TEXT_LENGTH && records.size == 1) {
            val single = records[0]
            records[0] = single.copy(text = single.text.take(3500))
            encoded = encodeRecords(records)
        }

        return encoded to parseComments(encoded)
    }

    fun deleteAndSerialize(
        existingRawText: String,
        targetTime: Long,
        targetUserId: String,
        targetText: String,
        targetMedia: String = ""
    ): Pair<String, List<CommentItem>> {
        val records = parseRecords(existingRawText).toMutableList()
        var removeIdx = records.indexOfFirst { rec ->
            rec.time == targetTime &&
                (targetUserId.isBlank() || rec.userId == targetUserId) &&
                rec.text == targetText &&
                rec.media == targetMedia
        }
        if (removeIdx < 0) {
            removeIdx = records.indexOfFirst { rec ->
                rec.time == targetTime && rec.text == targetText
            }
        }
        if (removeIdx < 0 && targetUserId.isNotBlank()) {
            removeIdx = records.indexOfFirst { rec ->
                rec.userId == targetUserId && rec.text == targetText && rec.media == targetMedia
            }
        }
        if (removeIdx >= 0) {
            records.removeAt(removeIdx)
        }
        val encoded = if (records.isEmpty()) "[]" else encodeRecords(records)
        return encoded to parseComments(encoded)
    }

    private fun parseRecords(rawText: String): List<TelegramCommentRecord> {
        val trimmed = rawText.trim()
        if (trimmed.isBlank() || trimmed == "[]") return emptyList()
        val parsed = runCatching { MiniJsonParser(trimmed).parseArrayOfObjects() }.getOrNull()
            ?: return emptyList()
        val out = ArrayList<TelegramCommentRecord>(parsed.size)
        for (map in parsed) {
            val user = (map["user"] as? String)?.ifBlank { null }
                ?: (map["u"] as? String)?.ifBlank { null }
                ?: "member"
            val text = (map["text"] as? String)?.ifBlank { null }
                ?: (map["t"] as? String).orEmpty()
            val time = (map["time"] as? Number)?.toLong()
                ?: (map["ts"] as? Number)?.toLong()
                ?: 0L
            val userId = (map["userId"] as? String)?.ifBlank { null }
                ?: (map["uid"] as? String).orEmpty()
            val avatar = (map["avatar"] as? String)?.ifBlank { null }
                ?: (map["a"] as? String).orEmpty()
            val media = (map["media"] as? String).orEmpty()
            val mediaType = (map["mtype"] as? String).orEmpty()
            val parentId = (map["p"] as? String)?.ifBlank { null }
                ?: (map["parentId"] as? String).orEmpty()
            val replyTo = (map["r"] as? String)?.ifBlank { null }
                ?: (map["replyTo"] as? String).orEmpty()
            if (text.isNotBlank() || media.isNotBlank()) {
                out.add(
                    TelegramCommentRecord(
                        user = user,
                        userId = userId,
                        avatar = avatar,
                        text = text,
                        time = time,
                        media = media,
                        mediaType = mediaType,
                        parentId = parentId,
                        replyTo = replyTo
                    )
                )
            }
        }
        return out
    }

    private fun encodeRecords(records: List<TelegramCommentRecord>): String {
        val sb = StringBuilder()
        sb.append('[')
        records.forEachIndexed { idx, rec ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"user\":\"").append(escapeJson(rec.user)).append('"')
            if (rec.userId.isNotBlank()) {
                sb.append(",\"userId\":\"").append(escapeJson(rec.userId)).append('"')
            }
            if (rec.avatar.isNotBlank()) {
                sb.append(",\"avatar\":\"").append(escapeJson(rec.avatar)).append('"')
            }
            sb.append(",\"text\":\"").append(escapeJson(rec.text)).append('"')
            if (rec.media.isNotBlank()) {
                sb.append(",\"media\":\"").append(escapeJson(rec.media)).append('"')
            }
            if (rec.mediaType.isNotBlank()) {
                sb.append(",\"mtype\":\"").append(escapeJson(rec.mediaType)).append('"')
            }
            if (rec.parentId.isNotBlank()) {
                sb.append(",\"p\":\"").append(escapeJson(rec.parentId)).append('"')
            }
            if (rec.replyTo.isNotBlank()) {
                sb.append(",\"r\":\"").append(escapeJson(rec.replyTo)).append('"')
            }
            sb.append(",\"time\":").append(rec.time)
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    private fun escapeJson(value: String): String {
        val sb = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format("\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseArrayOfObjects(): List<Map<String, Any?>> {
            skipWhitespace()
            if (peek() != '[') return emptyList()
            pos++
            val list = ArrayList<Map<String, Any?>>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                skipWhitespace()
                val value = parseValue()
                if (value is Map<*, *>) {
                    @Suppress("UNCHECKED_CAST")
                    list.add(value as Map<String, Any?>)
                }
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> break
                }
            }
            return list
        }

        private fun parseObject(): Map<String, Any?> {
            pos++
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                if (peek() != '"') break
                val key = parseString()
                skipWhitespace()
                if (peek() != ':') break
                pos++
                skipWhitespace()
                map[key] = parseValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> break
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            pos++
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                skipWhitespace()
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> break
                }
            }
            return list
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            return when (val ch = peek()) {
                '"' -> parseString()
                '{' -> parseObject()
                '[' -> parseArray()
                't' -> {
                    pos += 4
                    true
                }
                'f' -> {
                    pos += 5
                    false
                }
                'n' -> {
                    pos += 4
                    null
                }
                '-', in '0'..'9' -> parseNumber()
                else -> {
                    if (ch != null) pos++
                    null
                }
            }
        }

        private fun parseString(): String {
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') break
                if (ch == '\\' && pos < src.length) {
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 <= src.length) {
                                val hex = src.substring(pos, pos + 4)
                                pos += 4
                                hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                            }
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun parseNumber(): Number {
            val start = pos
            while (pos < src.length) {
                val c = src[pos]
                if (c in '0'..'9' || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                    pos++
                } else {
                    break
                }
            }
            val raw = src.substring(start, pos)
            return raw.toLongOrNull() ?: raw.toDoubleOrNull() ?: 0L
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) {
                pos++
            }
        }

        private fun peek(): Char? = if (pos < src.length) src[pos] else null
    }
}

class TelegramStorageService(context: Context) {
    private val appContext = context.applicationContext

    private val client = OkHttpClient.Builder()
        .connectTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.MINUTES)
        .readTimeout(5, TimeUnit.MINUTES)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private data class CachedUrlEntry(val url: String, val expiresAtMs: Long)
    private val freshUrlCache = ConcurrentHashMap<String, CachedUrlEntry>()
    private val commentMutexByPost = ConcurrentHashMap<Long, Mutex>()

    suspend fun uploadPreparedMedia(
        prepared: PreparedMediaFile,
        thumbnailFile: File? = null,
        captionHint: String = "",
        onProgress: (Float) -> Unit
    ): Result<TelegramMediaUploadResult> {
        val localFile = prepared.file
        val baseRes = if (localFile != null) {
            uploadPreparedFile(
                file = localFile,
                mimeType = prepared.mimeType,
                isVideo = prepared.isVideo,
                isGif = prepared.mimeType.contains("gif", ignoreCase = true),
                thumbnailFile = thumbnailFile,
                captionHint = captionHint,
                onProgress = onProgress
            )
        } else {
            val uri = prepared.sourceUri
                ?: return Result.failure(IllegalStateException("Missing media source for upload."))
            uploadMedia(
                uri = uri,
                isVideoHint = prepared.isVideo,
                thumbnailFile = thumbnailFile,
                captionHint = captionHint,
                onProgress = onProgress
            )
        }

        if (baseRes.isFailure) return baseRes
        val mediaResult = baseRes.getOrThrow()

        // Ensure custom thumbnail is also stored as a dedicated Telegram photo if available and not yet set
        if (thumbnailFile != null && thumbnailFile.exists() && thumbnailFile.length() > 0L) {
            val customThumbUpload = uploadPreparedFile(
                file = thumbnailFile,
                mimeType = "image/jpeg",
                isVideo = false,
                isGif = false,
                thumbnailFile = null,
                captionHint = "vesper_thumb",
                onProgress = {}
            ).getOrNull()
            if (customThumbUpload != null && customThumbUpload.fileId.isNotBlank()) {
                return Result.success(mediaResult.copy(thumbnailFileId = customThumbUpload.fileId))
            }
        }
        return Result.success(mediaResult)
    }

    suspend fun uploadMedia(
        uri: Uri,
        isVideoHint: Boolean? = null,
        thumbnailFile: File? = null,
        captionHint: String = "",
        onProgress: (Float) -> Unit
    ): Result<TelegramMediaUploadResult> = withContext(Dispatchers.IO) {
        try {
            val resolver = appContext.contentResolver
            val mimeType = resolver.getType(uri) ?: if (isVideoHint == true) "video/mp4" else "image/jpeg"
            val candidateName = resolveFileName(resolver, uri, mimeType, isVideoHint == true, mimeType.contains("gif", ignoreCase = true))
            val isGif = mimeType.contains("gif", ignoreCase = true) || candidateName.endsWith(".gif", ignoreCase = true)
            val isVideo = if (isGif) false else (isVideoHint ?: mimeType.startsWith("video/"))
            val fileName = if (isGif && !candidateName.endsWith(".gif", ignoreCase = true)) {
                candidateName.substringBeforeLast('.', candidateName) + ".gif"
            } else {
                candidateName
            }
            val totalBytes = resolveFileSize(resolver, uri)

            val fileRequestBody = object : RequestBody() {
                override fun contentType() = mimeType.toMediaTypeOrNull()

                override fun contentLength(): Long = totalBytes

                override fun writeTo(sink: BufferedSink) {
                    val inputStream = resolver.openInputStream(uri)
                        ?: throw IOException("Unable to read selected file from device.")
                    inputStream.use { stream ->
                        val buffer = ByteArray(64 * 1024)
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

            executeMediaUpload(
                fileName = fileName,
                fileRequestBody = fileRequestBody,
                isVideo = isVideo,
                isAudio = false,
                isGif = isGif,
                thumbnailFile = thumbnailFile,
                captionHint = captionHint,
                onProgress = onProgress
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadPreparedFile(
        file: File,
        mimeType: String,
        isVideo: Boolean,
        isGif: Boolean = false,
        thumbnailFile: File? = null,
        captionHint: String = "",
        onProgress: (Float) -> Unit
    ): Result<TelegramMediaUploadResult> = withContext(Dispatchers.IO) {
        try {
            val totalBytes = file.length()
            val cleanMime = mimeType.ifBlank {
                when {
                    isGif -> "image/gif"
                    isVideo -> "video/mp4"
                    else -> "image/jpeg"
                }
            }
            val fileRequestBody = object : RequestBody() {
                override fun contentType() = cleanMime.toMediaTypeOrNull()

                override fun contentLength(): Long = totalBytes

                override fun writeTo(sink: BufferedSink) {
                    file.inputStream().use { stream ->
                        val buffer = ByteArray(64 * 1024)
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

            executeMediaUpload(
                fileName = file.name,
                fileRequestBody = fileRequestBody,
                isVideo = isVideo,
                isAudio = false,
                isGif = isGif,
                thumbnailFile = thumbnailFile,
                captionHint = captionHint,
                onProgress = onProgress
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadAudioFile(
        file: File,
        captionHint: String = ""
    ): Result<TelegramMediaUploadResult> = withContext(Dispatchers.IO) {
        try {
            val requestBody = file.asRequestBody("audio/mp4".toMediaTypeOrNull())
            executeMediaUpload(
                fileName = file.name,
                fileRequestBody = requestBody,
                isVideo = false,
                isAudio = true,
                isGif = false,
                thumbnailFile = null,
                captionHint = captionHint,
                onProgress = {}
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        val config = requireTelegramConfig()
            ?: return@withContext Result.failure(IllegalStateException(buildConfigMissingMessage()))
        val req = Request.Builder().url("${config.apiBaseUrl}/getMe").get().build()
        runCatching {
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (!resp.isSuccessful || json?.optBoolean("ok") != true) {
                    throw IllegalStateException(json?.optString("description") ?: "HTTP ${resp.code}")
                }
                val botUsername = json.optJSONObject("result")?.optString("username").orEmpty()
                "Connected to @$botUsername"
            }
        }
    }

    private fun executeMediaUpload(
        fileName: String,
        fileRequestBody: RequestBody,
        isVideo: Boolean,
        isAudio: Boolean,
        isGif: Boolean,
        thumbnailFile: File?,
        captionHint: String,
        onProgress: (Float) -> Unit
    ): Result<TelegramMediaUploadResult> {
        val config = requireTelegramConfig()
            ?: return Result.failure(IllegalStateException(buildConfigMissingMessage()))

        val endpointMethod = when {
            isAudio -> "sendAudio"
            isGif -> "sendDocument"
            isVideo -> "sendVideo"
            else -> "sendPhoto"
        }
        val partFieldName = when {
            isAudio -> "audio"
            isGif -> "document"
            isVideo -> "video"
            else -> "photo"
        }
        val safeFileName = fileName.ifBlank {
            when {
                isAudio -> "vesper_voice_${System.currentTimeMillis()}.m4a"
                isGif -> "vesper_gif_${System.currentTimeMillis()}.gif"
                isVideo -> "vesper_vid_${System.currentTimeMillis()}.mp4"
                else -> "vesper_img_${System.currentTimeMillis()}.jpg"
            }
        }

        val bodyBuilder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("chat_id", config.channelId)
            .addFormDataPart("disable_notification", "true")

        if (isVideo) {
            bodyBuilder.addFormDataPart("supports_streaming", "true")
            if (thumbnailFile != null && thumbnailFile.exists() && thumbnailFile.length() > 0L) {
                bodyBuilder.addFormDataPart(
                    "thumbnail",
                    thumbnailFile.name,
                    thumbnailFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
                )
            }
        }
        if (captionHint.isNotBlank()) {
            bodyBuilder.addFormDataPart("caption", captionHint.take(900))
        }
        bodyBuilder.addFormDataPart(partFieldName, safeFileName, fileRequestBody)

        val request = Request.Builder()
            .url("${config.apiBaseUrl}/$endpointMethod")
            .post(bodyBuilder.build())
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(rawBody) }.getOrNull()
                if (!response.isSuccessful || json?.optBoolean("ok") != true) {
                    val desc = json?.optString("description")?.takeIf { it.isNotBlank() }
                        ?: "Cloud media upload failed (HTTP ${response.code})."
                    throw IllegalStateException(desc)
                }

                val resultObj = json.optJSONObject("result")
                    ?: throw IllegalStateException("Cloud media server returned an incomplete response.")
                val messageId = resultObj.optLong("message_id", 0L)

                val (fileId, thumbFileId, resourceType) = when {
                    isAudio -> {
                        val fid = resultObj.optJSONObject("audio")?.optString("file_id").orEmpty()
                            .ifBlank { resultObj.optJSONObject("voice")?.optString("file_id").orEmpty() }
                            .ifBlank { resultObj.optJSONObject("document")?.optString("file_id").orEmpty() }
                        Triple(fid, "", "audio")
                    }
                    isGif -> {
                        val docObj = resultObj.optJSONObject("document")
                        val animObj = resultObj.optJSONObject("animation")
                        val fid = docObj?.optString("file_id").orEmpty()
                            .ifBlank { animObj?.optString("file_id").orEmpty() }
                        val thumb = docObj?.optJSONObject("thumbnail")?.optString("file_id").orEmpty()
                            .ifBlank { animObj?.optJSONObject("thumbnail")?.optString("file_id").orEmpty() }
                        Triple(fid, thumb.ifBlank { fid }, "gif")
                    }
                    isVideo -> {
                        val videoObj = resultObj.optJSONObject("video")
                        val fid = videoObj?.optString("file_id").orEmpty()
                            .ifBlank { resultObj.optJSONObject("animation")?.optString("file_id").orEmpty() }
                            .ifBlank { resultObj.optJSONObject("document")?.optString("file_id").orEmpty() }
                        val thumb = videoObj?.optJSONObject("thumbnail")?.optString("file_id").orEmpty()
                            .ifBlank { videoObj?.optJSONObject("thumb")?.optString("file_id").orEmpty() }
                        Triple(fid, thumb, "video")
                    }
                    else -> {
                        val photos = resultObj.optJSONArray("photo")
                        val fid = if (photos != null && photos.length() > 0) {
                            photos.optJSONObject(photos.length() - 1)?.optString("file_id").orEmpty()
                        } else {
                            resultObj.optJSONObject("document")?.optString("file_id").orEmpty()
                        }
                        Triple(fid, fid, "image")
                    }
                }

                if (fileId.isBlank()) {
                    throw IllegalStateException("Cloud upload succeeded without a media ID.")
                }

                onProgress(1f)
                TelegramMediaUploadResult(
                    fileId = fileId,
                    thumbnailFileId = thumbFileId,
                    resourceType = resourceType,
                    messageId = messageId
                )
            }
        }
    }

    suspend fun resolveFreshFileUrl(fileId: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanId = fileId.trim()
        if (cleanId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Missing media ID."))
        }
        val now = System.currentTimeMillis()
        freshUrlCache[cleanId]?.let { cached ->
            if (cached.expiresAtMs > now) {
                return@withContext Result.success(cached.url)
            }
        }

        val config = requireTelegramConfig()
            ?: return@withContext Result.failure(IllegalStateException(buildConfigMissingMessage()))

        val encodedId = URLEncoder.encode(cleanId, "UTF-8")
        val request = Request.Builder()
            .url("${config.apiBaseUrl}/getFile?file_id=$encodedId")
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(rawBody) }.getOrNull()
                if (!response.isSuccessful || json?.optBoolean("ok") != true) {
                    val desc = json?.optString("description")?.takeIf { it.isNotBlank() }
                        ?: "Unable to fetch media stream (HTTP ${response.code})."
                    throw IllegalStateException(desc)
                }
                val filePath = json.optJSONObject("result")?.optString("file_path").orEmpty()
                if (filePath.isBlank()) {
                    throw IllegalStateException("Cloud media server returned an empty file path.")
                }
                val fullUrl = "${config.fileBaseUrl}/${filePath.trimStart('/')}"
                freshUrlCache[cleanId] = CachedUrlEntry(
                    url = fullUrl,
                    expiresAtMs = now + 45L * 60L * 1000L
                )
                fullUrl
            }
        }
    }

    suspend fun createCommentThreadMessage(): Result<Long> = withContext(Dispatchers.IO) {
        val config = requireTelegramConfig()
            ?: return@withContext Result.failure(IllegalStateException(buildConfigMissingMessage()))

        val form = FormBody.Builder()
            .add("chat_id", config.channelId)
            .add("text", "[]")
            .add("disable_notification", "true")
            .build()

        val request = Request.Builder()
            .url("${config.apiBaseUrl}/sendMessage")
            .post(form)
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(rawBody) }.getOrNull()
                if (!response.isSuccessful || json?.optBoolean("ok") != true) {
                    val desc = json?.optString("description")?.takeIf { it.isNotBlank() }
                        ?: "Unable to initialize comments thread (HTTP ${response.code})."
                    throw IllegalStateException(desc)
                }
                val msgId = json.optJSONObject("result")?.optLong("message_id", 0L) ?: 0L
                if (msgId <= 0L) {
                    throw IllegalStateException("Unable to create comments thread.")
                }
                msgId
            }
        }
    }

    suspend fun fetchComments(commentMessageId: Long, postId: String): Result<List<CommentItem>> =
        withContext(Dispatchers.IO) {
            if (commentMessageId <= 0L) {
                return@withContext Result.success(emptyList())
            }
            val config = requireTelegramConfig()
                ?: return@withContext Result.failure(IllegalStateException(buildConfigMissingMessage()))

            runCatching {
                val rawJson = readChannelMessageText(config, commentMessageId)
                TelegramCommentCodec.parseComments(rawJson, postId)
            }
        }

    suspend fun appendComment(
        commentMessageId: Long,
        postId: String,
        user: UserProfile,
        text: String,
        mediaRef: String = "",
        mediaType: String = "",
        parentCommentId: String = "",
        replyToUsername: String = ""
    ): Result<List<CommentItem>> = withContext(Dispatchers.IO) {
        if (commentMessageId <= 0L) {
            return@withContext Result.failure(IllegalStateException("Comments thread not initialized for this post."))
        }
        val config = requireTelegramConfig()
            ?: return@withContext Result.failure(IllegalStateException(buildConfigMissingMessage()))

        val mutex = commentMutexByPost.getOrPut(commentMessageId) { Mutex() }
        mutex.withLock {
            runCatching {
                val currentRaw = readChannelMessageText(config, commentMessageId)
                val avatarRef = user.resolvedAvatarRef
                val record = TelegramCommentRecord(
                    user = user.username.ifBlank { "member" },
                    userId = user.uid,
                    avatar = avatarRef,
                    text = text.trim(),
                    time = System.currentTimeMillis(),
                    media = mediaRef,
                    mediaType = mediaType,
                    parentId = parentCommentId.trim(),
                    replyTo = replyToUsername.trim().removePrefix("@")
                )
                val (updatedJson, parsedComments) = TelegramCommentCodec.appendAndSerialize(
                    existingRawText = currentRaw,
                    newComment = record
                )
                editChannelMessageText(config, commentMessageId, updatedJson)
                parsedComments.mapIndexed { idx, item ->
                    item.copy(id = "${postId}_${item.createdAtMillis}_$idx", postId = postId)
                }
            }
        }
    }

    suspend fun deleteComment(
        commentMessageId: Long,
        postId: String,
        targetComment: CommentItem
    ): Result<List<CommentItem>> = withContext(Dispatchers.IO) {
        if (commentMessageId <= 0L) {
            return@withContext Result.success(emptyList())
        }
        val config = requireTelegramConfig()
            ?: return@withContext Result.failure(IllegalStateException(buildConfigMissingMessage()))

        val mutex = commentMutexByPost.getOrPut(commentMessageId) { Mutex() }
        mutex.withLock {
            runCatching {
                val currentRaw = readChannelMessageText(config, commentMessageId)
                val (updatedJson, parsedComments) = TelegramCommentCodec.deleteAndSerialize(
                    existingRawText = currentRaw,
                    targetTime = targetComment.createdAtMillis,
                    targetUserId = targetComment.userId,
                    targetText = targetComment.text,
                    targetMedia = targetComment.mediaUrl
                )
                editChannelMessageText(config, commentMessageId, updatedJson)
                parsedComments.mapIndexed { idx, item ->
                    item.copy(id = "${postId}_${item.createdAtMillis}_$idx", postId = postId)
                }
            }
        }
    }

    private fun readChannelMessageText(config: ResolvedTelegramConfig, messageId: Long): String {
        val form = FormBody.Builder()
            .add("chat_id", config.channelId)
            .add("from_chat_id", config.channelId)
            .add("message_id", messageId.toString())
            .add("disable_notification", "true")
            .build()

        val forwardRequest = Request.Builder()
            .url("${config.apiBaseUrl}/forwardMessage")
            .post(form)
            .build()

        var tempMessageId = 0L
        try {
            client.newCall(forwardRequest).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(rawBody) }.getOrNull()
                if (!response.isSuccessful || json?.optBoolean("ok") != true) {
                    val desc = json?.optString("description")?.takeIf { it.isNotBlank() }
                        ?: "Unable to load comments (HTTP ${response.code})."
                    throw IllegalStateException(desc)
                }
                val resultObj = json.optJSONObject("result")
                    ?: throw IllegalStateException("Unable to read comments response.")
                tempMessageId = resultObj.optLong("message_id", 0L)
                return resultObj.optString("text", "[]").ifBlank { "[]" }
            }
        } finally {
            if (tempMessageId > 0L) {
                runCatching {
                    val delForm = FormBody.Builder()
                        .add("chat_id", config.channelId)
                        .add("message_id", tempMessageId.toString())
                        .build()
                    val delReq = Request.Builder()
                        .url("${config.apiBaseUrl}/deleteMessage")
                        .post(delForm)
                        .build()
                    client.newCall(delReq).execute().close()
                }
            }
        }
    }

    private fun editChannelMessageText(
        config: ResolvedTelegramConfig,
        messageId: Long,
        newText: String
    ) {
        val form = FormBody.Builder()
            .add("chat_id", config.channelId)
            .add("message_id", messageId.toString())
            .add("text", newText)
            .build()

        val request = Request.Builder()
            .url("${config.apiBaseUrl}/editMessageText")
            .post(form)
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(rawBody) }.getOrNull()
            if (!response.isSuccessful || json?.optBoolean("ok") != true) {
                val desc = json?.optString("description")?.takeIf { it.isNotBlank() }
                    ?: "Failed to save comment (HTTP ${response.code})."
                if (!desc.contains("message is not modified", ignoreCase = true)) {
                    throw IllegalStateException(desc)
                }
            }
        }
    }

    private fun requireTelegramConfig(): ResolvedTelegramConfig? {
        val cfg = TelegramConfigResolver.resolve()
        return if (cfg.isConfigured) cfg else null
    }

    private fun buildConfigMissingMessage(): String {
        return "Cloud media upload service is currently unavailable. Please try again shortly."
    }

    private fun resolveFileName(
        resolver: ContentResolver,
        uri: Uri,
        mimeType: String,
        isVideo: Boolean,
        isGif: Boolean
    ): String {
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
            isGif -> "gif"
            isVideo -> mimeType.substringAfter("video/", "mp4").substringBefore(";")
            mimeType.startsWith("image/") -> mimeType.substringAfter("image/", "jpg").substringBefore(";")
            else -> "bin"
        }
        return "vesper_${System.currentTimeMillis()}.$ext"
    }

    private fun resolveFileSize(resolver: ContentResolver, uri: Uri): Long {
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !cursor.isNull(idx)) {
                    val size = cursor.getLong(idx)
                    if (size > 0L) return size
                }
            }
        }
        runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                if (afd.length > 0L) return afd.length
            }
        }
        return -1L
    }
}
