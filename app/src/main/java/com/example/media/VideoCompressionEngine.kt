package com.example.media

import android.content.Context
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
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.coroutines.resume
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

class VideoCompressionEngine(context: Context) {
    private val appContext = context.applicationContext

    suspend fun prepareMediaForUpload(
        uri: Uri,
        isVideoHint: Boolean?,
        onCompressionProgress: (Float, String) -> Unit
    ): Result<PreparedMediaFile> {
        val isVideo = isVideoHint ?: detectIsVideo(uri)
        val resolver = appContext.contentResolver
        val detectedMime = resolver.getType(uri).orEmpty()
        val resolvedMime = when {
            isVideo && detectedMime.startsWith("video/") -> detectedMime
            isVideo -> "video/mp4"
            detectedMime.startsWith("image/") -> detectedMime
            else -> "image/jpeg"
        }

        val knownBytes = resolveUriSizeBytes(uri)
        if (knownBytes > MAX_UPLOAD_BYTES) {
            return Result.failure(
                IllegalStateException(
                    "Selected file (${formatMb(knownBytes)}) exceeds the 2 GB maximum limit."
                )
            )
        }

        if (!isVideo) {
            if (knownBytes > 0L) {
                return Result.success(
                    PreparedMediaFile(
                        file = null,
                        sourceUri = uri,
                        mimeType = resolvedMime,
                        originalBytes = knownBytes,
                        finalBytes = knownBytes,
                        wasCompressed = false,
                        isVideo = false
                    )
                )
            }
            return copyUriToCacheFile(uri, isVideo = false)
        }

        if (knownBytes in 1L..PASS_THROUGH_MAX_BYTES) {
            return Result.success(
                PreparedMediaFile(
                    file = null,
                    sourceUri = uri,
                    mimeType = resolvedMime,
                    originalBytes = knownBytes,
                    finalBytes = knownBytes,
                    wasCompressed = false,
                    isVideo = true
                )
            )
        }

        val durationMs = extractDurationMs(uri)
        val durationSec = (durationMs / 1000.0).coerceAtLeast(3.0)
        // Keep short/medium videos around 12.2 MB, and very long large videos well under 95 MB
        val targetBytes = if (durationSec > 600.0) LONG_VIDEO_TARGET_BYTES else TARGET_COMPRESSED_BYTES
        val audioBitrate = if (durationSec > 900.0) 64_000.0 else 96_000.0
        val minVideoBps = if (durationSec > 900.0) 260_000 else 450_000
        val totalTargetBits = targetBytes * 8.0
        val calculatedVideoBps = ((totalTargetBits / durationSec) - audioBitrate).toInt()
        val targetVideoBitrate = calculatedVideoBps.coerceIn(minVideoBps, 2_800_000)

        val (videoWidth, videoHeight) = extractDimensionsPx(uri)
        val shortSide = if (videoWidth > 0 && videoHeight > 0) min(videoWidth, videoHeight) else 720
        val maxShortSide = when {
            durationSec > 900.0 -> 480
            durationSec > 120.0 -> 540
            else -> 720
        }
        val clampedShort = shortSide.coerceAtMost(maxShortSide)
        val targetOutputHeight = if (videoWidth > 0 && videoHeight > videoWidth) {
            ((clampedShort.toDouble() * videoHeight.toDouble()) / videoWidth.toDouble())
                .toInt()
                .coerceIn(480, 1280)
        } else {
            clampedShort
        }

        val outDir = File(appContext.cacheDir, "compressed_media").apply { mkdirs() }
        val outputFile = File(outDir, "vesper_opt_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val origLabel = if (knownBytes > 0L) formatMb(knownBytes) else "video"
        onCompressionProgress(0.03f, "Optimizing $origLabel before upload...")

        val compressResult = runTransformerOnMain(
            sourceUri = uri,
            outputFile = outputFile,
            targetVideoBitrate = targetVideoBitrate,
            targetOutputHeight = targetOutputHeight,
            onProgress = { progress ->
                onCompressionProgress(
                    progress,
                    "Optimizing $origLabel (${(progress * 100).toInt()}%)"
                )
            }
        )

        return if (compressResult.isSuccess && outputFile.exists() && outputFile.length() > 1024L) {
            val finalSize = outputFile.length()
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
            Log.w(TAG, "Media3 compression skipped; streaming original up to 2 GB: ${err?.message}", err)
            outputFile.delete()
            if (knownBytes in 1L..MAX_UPLOAD_BYTES) {
                Result.success(
                    PreparedMediaFile(
                        file = null,
                        sourceUri = uri,
                        mimeType = resolvedMime,
                        originalBytes = knownBytes,
                        finalBytes = knownBytes,
                        wasCompressed = false,
                        isVideo = true
                    )
                )
            } else {
                copyUriToCacheFile(uri, isVideo = true).also { copiedRes ->
                    val copiedBytes = copiedRes.getOrNull()?.finalBytes ?: 0L
                    if (copiedBytes > MAX_UPLOAD_BYTES) {
                        copiedRes.getOrNull()?.file?.delete()
                        return Result.failure(
                            IllegalStateException("Selected video exceeds the 2 GB maximum upload size.")
                        )
                    }
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun runTransformerOnMain(
        sourceUri: Uri,
        outputFile: File,
        targetVideoBitrate: Int,
        targetOutputHeight: Int,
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
                    if (!finished && state != Transformer.PROGRESS_STATE_NOT_STARTED) {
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

                val editedItem = EditedMediaItem.Builder(MediaItem.fromUri(sourceUri))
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

                transformer.start(editedItem, outputFile.absolutePath)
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
        isVideo: Boolean
    ): Result<PreparedMediaFile> = withContext(Dispatchers.IO) {
        try {
            val resolver = appContext.contentResolver
            val detectedMime = resolver.getType(uri).orEmpty()
            val mimeType = when {
                isVideo && detectedMime.startsWith("video/") -> detectedMime
                isVideo -> "video/mp4"
                detectedMime.startsWith("image/") -> detectedMime
                else -> "image/jpeg"
            }
            val ext = when {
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
        private const val PASS_THROUGH_MAX_BYTES = 14_500_000L // <= ~13.8 MB uploads directly
        private const val TARGET_COMPRESSED_BYTES = 12_200_000L // ~11.6 MB target output
        private const val LONG_VIDEO_TARGET_BYTES = 45_000_000L // keep long videos well under 100 MB
        const val MAX_UPLOAD_BYTES = 2L * 1024L * 1024L * 1024L // 2 GB limit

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
