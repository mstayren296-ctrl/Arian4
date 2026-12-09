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
    val file: File,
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
        if (!isVideo) {
            return copyUriToCacheFile(uri, isVideo = false)
        }

        val stagedOriginal = copyUriToCacheFile(uri, isVideo = true).getOrElse { err ->
            return Result.failure(err)
        }

        val originalSize = stagedOriginal.originalBytes
        if (originalSize in 1L..PASS_THROUGH_MAX_BYTES) {
            // Already within the 10-15 MB sweet spot (<= 14.2 MB)
            return Result.success(stagedOriginal)
        }

        val durationMs = extractDurationMs(stagedOriginal.file)
        val durationSec = (durationMs / 1000.0).coerceAtLeast(3.0)
        // Target ~12.2 MB total MP4 file (comfortably in the 10-15 MB range)
        val totalTargetBits = TARGET_COMPRESSED_BYTES * 8.0
        val audioBitrate = 96_000.0
        val calculatedVideoBps = ((totalTargetBits / durationSec) - audioBitrate).toInt()
        val targetVideoBitrate = calculatedVideoBps.coerceIn(450_000, 2_800_000)

        val (videoWidth, videoHeight) = extractDimensionsPx(stagedOriginal.file)
        val shortSide = if (videoWidth > 0 && videoHeight > 0) min(videoWidth, videoHeight) else 720
        val maxShortSide = if (durationSec > 120.0) 540 else 720
        val clampedShort = shortSide.coerceAtMost(maxShortSide)
        val targetOutputHeight = if (videoWidth > 0 && videoHeight > videoWidth) {
            ((clampedShort.toDouble() * videoHeight.toDouble()) / videoWidth.toDouble())
                .toInt()
                .coerceIn(720, 1280)
        } else {
            clampedShort
        }

        val outDir = File(appContext.cacheDir, "compressed_media").apply { mkdirs() }
        val outputFile = File(outDir, "vesper_opt_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        onCompressionProgress(
            0.03f,
            "Compressing ${formatMb(originalSize)} → 10–15 MB..."
        )

        val compressResult = runTransformerOnMain(
            sourceUri = Uri.fromFile(stagedOriginal.file),
            outputFile = outputFile,
            targetVideoBitrate = targetVideoBitrate,
            targetOutputHeight = targetOutputHeight,
            onProgress = { progress ->
                onCompressionProgress(
                    progress,
                    "Compressing ${formatMb(originalSize)} → 10–15 MB (${(progress * 100).toInt()}%)"
                )
            }
        )

        return if (compressResult.isSuccess && outputFile.exists() && outputFile.length() > 1024L) {
            val finalSize = outputFile.length()
            stagedOriginal.file.delete()
            Result.success(
                PreparedMediaFile(
                    file = outputFile,
                    mimeType = "video/mp4",
                    originalBytes = originalSize,
                    finalBytes = finalSize,
                    wasCompressed = true,
                    isVideo = true
                )
            )
        } else {
            val err = compressResult.exceptionOrNull()
            Log.w(TAG, "Media3 compression fallback to staged original: ${err?.message}", err)
            outputFile.delete()
            if (originalSize <= MAX_FALLBACK_UPLOAD_BYTES) {
                Result.success(stagedOriginal)
            } else {
                stagedOriginal.file.delete()
                Result.failure(
                    IllegalStateException(
                        "Video compression failed (${err?.localizedMessage ?: "unsupported codec"}) and file exceeds 95 MB."
                    )
                )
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

    private fun extractDurationMs(file: File): Long = runCatching {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(file.absolutePath)
        val raw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 10_000L
        retriever.release()
        raw
    }.getOrDefault(10_000L)

    private fun extractDimensionsPx(file: File): Pair<Int, Int> = runCatching {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(file.absolutePath)
        val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        retriever.release()
        w to h
    }.getOrDefault(0 to 0)

    companion object {
        private const val TAG = "VesperCompressor"
        private const val PASS_THROUGH_MAX_BYTES = 14_500_000L // <= ~13.8 MB already fits 10-15 MB target
        private const val TARGET_COMPRESSED_BYTES = 12_200_000L // ~11.6 MB target output
        private const val MAX_FALLBACK_UPLOAD_BYTES = 95_000_000L

        fun formatMb(bytes: Long): String {
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            return "${"%.1f".format(mb)} MB"
        }
    }
}
