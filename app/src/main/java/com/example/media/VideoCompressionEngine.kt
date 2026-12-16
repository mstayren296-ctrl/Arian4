package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min

data class PreparedMediaFile(
    val file: File?,
    val sourceUri: Uri?,
    val mimeType: String,
    val originalBytes: Long,
    val finalBytes: Long,
    val wasCompressed: Boolean,
    val isVideo: Boolean
)

data class VideoInspectResult(
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val aspectRatio: Float,
    val isPortraitShort: Boolean,
    val frameFiles: List<File>
)

class VideoCompressionEngine(context: Context) {
    private val appContext = context.applicationContext

    suspend fun inspectVideoAndExtractFrames(
        uri: Uri,
        frameCount: Int = 4
    ): VideoInspectResult = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<File>()
        var durationMs = 10_000L
        var width = 1280
        var height = 720

        runCatching {
            retriever.setDataSource(appContext, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(1_000L) ?: 10_000L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1280
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 720
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) {
                width = rawH
                height = rawW
            } else {
                width = rawW
                height = rawH
            }

            val thumbDir = File(appContext.cacheDir, "thumb_frames").apply { mkdirs() }
            val stamp = System.currentTimeMillis()
            for (i in 0 until frameCount) {
                val frac = (i + 0.5f) / frameCount.toFloat()
                val timeUs = (durationMs * 1000L * frac).toLong().coerceAtLeast(0L)
                val bmp = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (bmp != null) {
                    val outFile = File(thumbDir, "frame_${stamp}_$i.jpg")
                    writeCompressedBitmapUnderCap(bmp, outFile, THUMBNAIL_MAX_BYTES)
                    bmp.recycle()
                    if (outFile.exists() && outFile.length() > 0L) {
                        frames.add(outFile)
                    }
                }
            }
        }
        runCatching { retriever.release() }

        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val isPortrait = safeH > safeW
        val isShortDuration = durationMs in 1L..60_000L
        val ratio = if (isPortrait && isShortDuration) 9f / 16f else 16f / 9f
        VideoInspectResult(
            durationMs = durationMs,
            width = safeW,
            height = safeH,
            aspectRatio = ratio,
            isPortraitShort = isPortrait && isShortDuration,
            frameFiles = frames
        )
    }

    suspend fun compressThumbnailUnder100Kb(sourceUri: Uri): File? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(sourceUri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1280) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = resolver.openInputStream(sourceUri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                ?: return@runCatching null

            val outDir = File(appContext.cacheDir, "thumb_frames").apply { mkdirs() }
            val outFile = File(outDir, "custom_thumb_${System.currentTimeMillis()}.jpg")
            writeCompressedBitmapUnderCap(bmp, outFile, THUMBNAIL_MAX_BYTES)
            bmp.recycle()
            outFile.takeIf { it.exists() && it.length() > 0L }
        }.getOrNull()
    }

    fun stageThumbFileSynchronously(sourceFile: File): File? = runCatching {
        if (!sourceFile.exists() || sourceFile.length() <= 0L) return@runCatching null
        val stageDir = File(appContext.cacheDir, "upload_staging").apply { mkdirs() }
        val staged = File(stageDir, "thumb_stage_${System.currentTimeMillis()}_${sourceFile.name}")
        sourceFile.copyTo(staged, overwrite = true)
        staged.takeIf { it.exists() && it.length() > 0L }
    }.getOrNull()

    suspend fun extractFallbackThumbnail(uri: Uri, localFile: File?): File? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            val loaded = runCatching {
                if (localFile != null && localFile.exists() && localFile.length() > 0L) {
                    retriever.setDataSource(localFile.absolutePath)
                } else {
                    retriever.setDataSource(appContext, uri)
                }
            }.isSuccess
            if (!loaded) return@withContext null

            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(1_000L) ?: 2_000L
            val targetUs = (durationMs * 250L).coerceAtMost(2_000_000L)
            val bmp = retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return@withContext null

            val outDir = File(appContext.cacheDir, "thumb_frames").apply { mkdirs() }
            val outFile = File(outDir, "auto_thumb_${System.currentTimeMillis()}.jpg")
            writeCompressedBitmapUnderCap(bmp, outFile, THUMBNAIL_MAX_BYTES)
            bmp.recycle()
            outFile.takeIf { it.exists() && it.length() > 0L }
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun writeCompressedBitmapUnderCap(bitmap: Bitmap, outFile: File, maxBytes: Int) {
        val scaled = if (bitmap.width > 960 || bitmap.height > 960) {
            val scale = 960f / max(bitmap.width, bitmap.height).toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }

        var quality = 86
        var bytes: ByteArray
        do {
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            bytes = baos.toByteArray()
            quality -= 10
        } while (bytes.size > maxBytes && quality >= 30)

        if (scaled !== bitmap) scaled.recycle()
        FileOutputStream(outFile).use { it.write(bytes) }
    }

    suspend fun prepareMediaForUpload(
        uri: Uri,
        isVideoHint: Boolean?,
        trimStartMs: Long? = null,
        trimEndMs: Long? = null,
        musicUri: Uri? = null,
        replaceOriginalAudio: Boolean = true,
        onCompressionProgress: (Float, String) -> Unit
    ): Result<PreparedMediaFile> {
        val isVideo = isVideoHint ?: detectIsVideo(uri)
        val resolver = appContext.contentResolver
        val detectedMime = resolver.getType(uri).orEmpty()
        val displayName = resolveUriDisplayName(uri)
        val isGif = detectedMime.contains("gif", ignoreCase = true) ||
            displayName.endsWith(".gif", ignoreCase = true)
        if (isGif) {
            return copyUriToCacheFile(uri, isVideo = false, overrideMime = "image/gif")
        }

        val resolvedMime = when {
            isVideo && detectedMime.startsWith("video/") -> detectedMime
            isVideo -> "video/mp4"
            detectedMime.startsWith("image/") -> detectedMime
            else -> "image/jpeg"
        }

        val knownBytes = resolveUriSizeBytes(uri)
        if (!isVideo) {
            return prepareImageForTelegram(uri, resolvedMime, knownBytes, onCompressionProgress)
        }

        val fullDurationMs = extractDurationMs(uri)
        val safeTrimStart = trimStartMs?.coerceAtLeast(0L) ?: 0L
        val safeTrimEnd = trimEndMs?.coerceAtMost(fullDurationMs) ?: fullDurationMs
        val hasTrim = trimStartMs != null && trimEndMs != null &&
            (safeTrimStart > 400L || safeTrimEnd < fullDurationMs - 400L) &&
            safeTrimEnd > safeTrimStart + 800L
        val hasCustomMusic = musicUri != null

        if (!hasTrim && !hasCustomMusic && knownBytes in 1L..PASS_THROUGH_MAX_BYTES) {
            onCompressionProgress(0.35f, "Preparing media...")
            val staged = copyUriToCacheFile(uri, isVideo = true, overrideMime = resolvedMime)
            if (staged.isSuccess) {
                onCompressionProgress(1f, "Media ready")
                return staged
            }
        }

        val effectiveDurationMs = if (hasTrim) (safeTrimEnd - safeTrimStart) else fullDurationMs
        val durationSec = (effectiveDurationMs / 1000.0).coerceAtLeast(3.0)
        val targetBytes = if (durationSec > 300.0) LONG_VIDEO_TARGET_BYTES else TARGET_COMPRESSED_BYTES
        val audioBitrate = if (durationSec > 480.0) 48_000.0 else 96_000.0
        val minVideoBps = if (durationSec > 480.0) 180_000 else 380_000
        val totalTargetBits = targetBytes * 8.0
        val calculatedVideoBps = ((totalTargetBits / durationSec) - audioBitrate).toInt()
        val targetVideoBitrate = calculatedVideoBps.coerceIn(minVideoBps, 2_400_000)

        val (videoWidth, videoHeight) = extractDimensionsPx(uri)
        val shortSide = if (videoWidth > 0 && videoHeight > 0) min(videoWidth, videoHeight) else 720
        val maxShortSide = when {
            durationSec > 480.0 -> 480
            durationSec > 120.0 -> 540
            else -> 720
        }
        val clampedShort = ((shortSide.coerceAtMost(maxShortSide)) / 2) * 2
        val rawOutputHeight = if (videoWidth > 0 && videoHeight > videoWidth) {
            ((clampedShort.toDouble() * videoHeight.toDouble()) / videoWidth.toDouble())
                .toInt()
                .coerceIn(480, 1280)
        } else {
            clampedShort
        }
        val targetOutputHeight = ((rawOutputHeight / 2) * 2).coerceIn(360, 1280)

        val outDir = File(appContext.cacheDir, "compressed_media").apply { mkdirs() }
        val outputFile = File(outDir, "vesper_opt_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val origLabel = if (knownBytes > 0L) formatMb(knownBytes) else "video"
        val stepDesc = when {
            hasTrim && hasCustomMusic -> "Trimming, mixing music & optimizing..."
            hasTrim -> "Trimming & optimizing $origLabel..."
            hasCustomMusic -> "Adding mobile music & optimizing..."
            else -> "Optimizing $origLabel..."
        }
        onCompressionProgress(0.03f, stepDesc)

        val compressResult = runCatching {
            withTimeoutOrNull(90_000L) {
                runTransformerOnMain(
                    sourceUri = uri,
                    outputFile = outputFile,
                    targetVideoBitrate = targetVideoBitrate,
                    targetOutputHeight = targetOutputHeight,
                    trimStartMs = if (hasTrim) safeTrimStart else null,
                    trimEndMs = if (hasTrim) safeTrimEnd else null,
                    musicUri = musicUri,
                    musicDurationCapMs = effectiveDurationMs,
                    replaceOriginalAudio = replaceOriginalAudio,
                    onProgress = { progress ->
                        onCompressionProgress(
                            progress,
                            "$stepDesc (${(progress * 100).toInt()}%)"
                        )
                    }
                )
            } ?: Result.failure(IllegalStateException("Video optimization timed out."))
        }.getOrElse { err ->
            Log.w(TAG, "Transformer exception caught safely: ${err.message}", err)
            Result.failure(err)
        }

        return if (compressResult.isSuccess && outputFile.exists() && outputFile.length() > 1024L) {
            val finalSize = outputFile.length()
            if (finalSize > TELEGRAM_BOT_UPLOAD_MAX_BYTES) {
                outputFile.delete()
                return Result.failure(
                    IllegalStateException(
                        "Video compressed to ${formatMb(finalSize)}, which exceeds the 19.5 MB playable stream limit."
                    )
                )
            }
            Result.success(
                PreparedMediaFile(
                    file = outputFile,
                    sourceUri = null,
                    mimeType = "video/mp4",
                    originalBytes = if (knownBytes > 0L) knownBytes else finalSize,
                    finalBytes = finalSize,
                    wasCompressed = true,
                    isVideo = true
                )
            )
        } else {
            val err = compressResult.exceptionOrNull()
            Log.w(TAG, "Media3 transform fallback: ${err?.message}", err)
            outputFile.delete()
            if (knownBytes > TELEGRAM_BOT_UPLOAD_MAX_BYTES) {
                Result.failure(
                    IllegalStateException(
                        "Video is ${formatMb(knownBytes)} and could not be compressed under the 19.5 MB playable stream limit."
                    )
                )
            } else {
                copyUriToCacheFile(uri, isVideo = true, overrideMime = resolvedMime).also { copiedRes ->
                    val copiedBytes = copiedRes.getOrNull()?.finalBytes ?: 0L
                    if (copiedBytes > TELEGRAM_BOT_UPLOAD_MAX_BYTES) {
                        copiedRes.getOrNull()?.file?.delete()
                        return Result.failure(
                            IllegalStateException(
                                "Selected video (${formatMb(copiedBytes)}) exceeds the 19.5 MB playable stream limit."
                            )
                        )
                    }
                }
            }
        }
    }

    private suspend fun prepareImageForTelegram(
        uri: Uri,
        resolvedMime: String,
        knownBytes: Long,
        onProgress: (Float, String) -> Unit
    ): Result<PreparedMediaFile> = withContext(Dispatchers.IO) {
        if (knownBytes in 1L..TELEGRAM_PHOTO_SAFE_BYTES) {
            val staged = copyUriToCacheFile(uri, isVideo = false, overrideMime = resolvedMime)
            if (staged.isSuccess) return@withContext staged
        }

        if (knownBytes > TELEGRAM_PHOTO_SAFE_BYTES || knownBytes <= 0L) {
            onProgress(0.25f, "Optimizing high-res photo...")
            val compressed = compressImageToJpeg(uri, knownBytes)
            if (compressed != null) {
                onProgress(1f, "Photo optimized")
                return@withContext Result.success(compressed)
            }
        }

        copyUriToCacheFile(uri, isVideo = false)
    }

    private fun compressImageToJpeg(uri: Uri, originalBytes: Long): PreparedMediaFile? = runCatching {
        val resolver = appContext.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
        val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 2048) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            ?: return@runCatching null

        val outDir = File(appContext.cacheDir, "compressed_media").apply { mkdirs() }
        val outFile = File(outDir, "vesper_img_${System.currentTimeMillis()}.jpg")
        var quality = 90
        var bytes: ByteArray
        do {
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            bytes = baos.toByteArray()
            quality -= 10
        } while (bytes.size > TELEGRAM_PHOTO_SAFE_BYTES && quality >= 40)

        bitmap.recycle()
        FileOutputStream(outFile).use { it.write(bytes) }
        val finalSize = outFile.length()
        PreparedMediaFile(
            file = outFile,
            sourceUri = null,
            mimeType = "image/jpeg",
            originalBytes = if (originalBytes > 0L) originalBytes else finalSize,
            finalBytes = finalSize,
            wasCompressed = originalBytes <= 0L || finalSize < originalBytes,
            isVideo = false
        )
    }.getOrNull()

    @OptIn(UnstableApi::class)
    private suspend fun runTransformerOnMain(
        sourceUri: Uri,
        outputFile: File,
        targetVideoBitrate: Int,
        targetOutputHeight: Int,
        trimStartMs: Long?,
        trimEndMs: Long?,
        musicUri: Uri?,
        musicDurationCapMs: Long,
        replaceOriginalAudio: Boolean,
        onProgress: (Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val mainHandler = Handler(Looper.getMainLooper())
            var finished = false
            var transformerRef: Transformer? = null
            val progressHolder = ProgressHolder()

            val pollRunnable = object : Runnable {
                override fun run() {
                    if (finished) return
                    val transformer = transformerRef ?: return
                    val state = transformer.getProgress(progressHolder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        val fraction = (progressHolder.progress / 100f).coerceIn(0.02f, 0.99f)
                        onProgress(fraction)
                    }
                    if (!finished) {
                        mainHandler.postDelayed(this, 220L)
                    }
                }
            }

            try {
                val videoEncoderSettings = VideoEncoderSettings.Builder()
                    .setBitrate(targetVideoBitrate)
                    .build()

                val encoderFactory = DefaultEncoderFactory.Builder(appContext)
                    .setRequestedVideoEncoderSettings(videoEncoderSettings)
                    .setEnableFallback(true)
                    .build()

                val videoEffects = Effects(
                    emptyList(),
                    listOf(Presentation.createForHeight(targetOutputHeight))
                )

                val mediaItemBuilder = MediaItem.Builder().setUri(sourceUri)
                if (trimStartMs != null && trimEndMs != null && trimEndMs > trimStartMs) {
                    mediaItemBuilder.setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(trimStartMs)
                            .setEndPositionMs(trimEndMs)
                            .build()
                    )
                }

                val editedVideoItem = EditedMediaItem.Builder(mediaItemBuilder.build())
                    .setRemoveAudio(musicUri != null && replaceOriginalAudio)
                    .setEffects(videoEffects)
                    .build()

                val listener = object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (finished) return
                        finished = true
                        mainHandler.removeCallbacks(pollRunnable)
                        onProgress(1f)
                        if (cont.isActive) cont.resume(Result.success(Unit))
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        if (finished) return
                        finished = true
                        mainHandler.removeCallbacks(pollRunnable)
                        if (cont.isActive) cont.resume(Result.failure(exportException))
                    }
                }

                val transformer = Transformer.Builder(appContext)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .setEncoderFactory(encoderFactory)
                    .addListener(listener)
                    .build()

                transformerRef = transformer
                cont.invokeOnCancellation {
                    finished = true
                    mainHandler.removeCallbacks(pollRunnable)
                    mainHandler.post { runCatching { transformer.cancel() } }
                }

                if (musicUri != null) {
                    val audioMediaItem = MediaItem.Builder()
                        .setUri(musicUri)
                        .setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(0L)
                                .setEndPositionMs(musicDurationCapMs.coerceAtLeast(1_000L))
                                .build()
                        )
                        .build()
                    val editedAudioItem = EditedMediaItem.Builder(audioMediaItem)
                        .setRemoveVideo(true)
                        .build()
                    val videoSeq = EditedMediaItemSequence.Builder(listOf(editedVideoItem)).build()
                    val audioSeq = EditedMediaItemSequence.Builder(listOf(editedAudioItem))
                        .setIsLooping(true)
                        .build()
                    val composition = Composition.Builder(listOf(videoSeq, audioSeq)).build()
                    transformer.start(composition, outputFile.absolutePath)
                } else {
                    transformer.start(editedVideoItem, outputFile.absolutePath)
                }
                mainHandler.postDelayed(pollRunnable, 200L)
            } catch (t: Throwable) {
                finished = true
                mainHandler.removeCallbacks(pollRunnable)
                if (cont.isActive) cont.resume(Result.failure(t))
            }
        }
    }

    private suspend fun copyUriToCacheFile(
        uri: Uri,
        isVideo: Boolean,
        overrideMime: String? = null
    ): Result<PreparedMediaFile> = withContext(Dispatchers.IO) {
        try {
            val resolver = appContext.contentResolver
            val detectedMime = overrideMime ?: resolver.getType(uri).orEmpty()
            val mimeType = when {
                detectedMime.contains("gif", ignoreCase = true) -> "image/gif"
                isVideo && detectedMime.startsWith("video/") -> detectedMime
                isVideo -> "video/mp4"
                detectedMime.startsWith("image/") -> detectedMime
                else -> "image/jpeg"
            }
            val ext = when {
                mimeType.contains("gif", ignoreCase = true) -> "gif"
                isVideo -> "mp4"
                mimeType.contains("png", ignoreCase = true) -> "png"
                mimeType.contains("webp", ignoreCase = true) -> "webp"
                else -> "jpg"
            }

            val outDir = File(appContext.cacheDir, "compressed_media").apply { mkdirs() }
            val outFile = File(outDir, "vesper_stage_${System.currentTimeMillis()}.$ext")

            val input = resolver.openInputStream(uri)
                ?: throw IOException("Unable to read selected file. Please choose it again.")
            input.use { stream ->
                FileOutputStream(outFile).use { fos ->
                    stream.copyTo(fos, bufferSize = 64 * 1024)
                }
            }

            val size = outFile.length()
            if (size <= 0L) {
                outFile.delete()
                throw IOException("Selected file appears to be empty.")
            }

            Result.success(
                PreparedMediaFile(
                    file = outFile,
                    sourceUri = null,
                    mimeType = mimeType,
                    originalBytes = size,
                    finalBytes = size,
                    wasCompressed = false,
                    isVideo = isVideo
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun resolveUriDisplayName(uri: Uri): String {
        runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment.orEmpty()
    }

    private fun resolveUriSizeBytes(uri: Uri): Long {
        val resolver = appContext.contentResolver
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !c.isNull(idx)) {
                        val value = c.getLong(idx)
                        if (value > 0L) return value
                    }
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

    private fun detectIsVideo(uri: Uri): Boolean {
        val resolver = appContext.contentResolver
        val mime = resolver.getType(uri).orEmpty().lowercase()
        if (mime.startsWith("video/")) return true
        if (mime.startsWith("image/")) return false
        val name = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull().orEmpty().lowercase()
        return name.endsWith(".mp4") || name.endsWith(".mov") || name.endsWith(".mkv") || name.endsWith(".webm")
    }

    private fun extractDurationMs(uri: Uri): Long = runCatching {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(appContext, uri)
        val raw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 10_000L
        retriever.release()
        raw
    }.getOrDefault(10_000L)

    private fun extractDimensionsPx(uri: Uri): Pair<Int, Int> = runCatching {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(appContext, uri)
        val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        retriever.release()
        w to h
    }.getOrDefault(0 to 0)

    companion object {
        private const val TAG = "VesperCompressor"
        const val PASS_THROUGH_MAX_BYTES = 18_000_000L
        private const val TARGET_COMPRESSED_BYTES = 11_500_000L
        private const val LONG_VIDEO_TARGET_BYTES = 16_500_000L
        private const val TELEGRAM_PHOTO_SAFE_BYTES = 9_000_000L
        private const val TELEGRAM_BOT_UPLOAD_MAX_BYTES = 19_500_000L
        private const val THUMBNAIL_MAX_BYTES = 95 * 1024

        fun formatMb(bytes: Long): String {
            return if (bytes >= 1024L * 1024L * 1024L) {
                val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
                "${"%.2f".format(gb)} GB"
            } else {
                val mb = bytes.toDouble() / (1024.0 * 1024.0)
                "${"%.1f".format(mb)} MB"
            }
        }
    }
}
