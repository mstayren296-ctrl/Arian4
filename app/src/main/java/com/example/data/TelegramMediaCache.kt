package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ResolvedVideoPlaybackSource(
    val playbackUri: String,
    val cacheKey: String?
)

@OptIn(UnstableApi::class)
class TelegramMediaCache private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val telegramService = TelegramStorageService(appContext)
    private val fileCacheDir = File(appContext.cacheDir, "vesper_tg_files").apply { mkdirs() }
    private val fileMutexes = ConcurrentHashMap<String, Mutex>()
    private val prebufferedKeys = ConcurrentHashMap.newKeySet<String>()

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.MINUTES)
        .build()

    private val videoSimpleCache: SimpleCache by lazy {
        val cacheDir = File(appContext.cacheDir, "vesper_tg_video_cache").apply { mkdirs() }
        val evictor = LeastRecentlyUsedCacheEvictor(512L * 1024L * 1024L)
        SimpleCache(cacheDir, evictor, StandaloneDatabaseProvider(appContext))
    }

    val videoCacheDataSourceFactory: DataSource.Factory by lazy {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(25_000)
        val upstreamFactory = DefaultDataSource.Factory(appContext, httpFactory)
        CacheDataSource.Factory()
            .setCache(videoSimpleCache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    suspend fun resolveCachedFileModel(rawRef: String, defaultExt: String = "bin"): Any? {
        val trimmed = rawRef.trim()
        if (trimmed.isBlank()) return null

        val fileId = TelegramMediaRefs.extractFileId(trimmed) ?: return trimmed
        if (fileId.startsWith("local_upload_")) return null
        val safeKey = sha256Hex(fileId)
        val cachedExisting = findExistingCachedFile(safeKey)
        if (cachedExisting != null) {
            cachedExisting.setLastModified(System.currentTimeMillis())
            return cachedExisting
        }

        val mutex = fileMutexes.getOrPut(safeKey) { Mutex() }
        return mutex.withLock {
            val recheck = findExistingCachedFile(safeKey)
            if (recheck != null) {
                recheck.setLastModified(System.currentTimeMillis())
                return@withLock recheck
            }

            withContext(Dispatchers.IO) {
                val freshUrl = telegramService.resolveFreshFileUrl(fileId).getOrNull()
                    ?: return@withContext null
                val ext = freshUrl.substringBefore('?').substringAfterLast('.', defaultExt)
                    .takeIf { it.length in 2..5 && it.all { ch -> ch.isLetterOrDigit() } }
                    ?: defaultExt
                val targetFile = File(fileCacheDir, "$safeKey.$ext")
                val tempFile = File(fileCacheDir, "$safeKey.tmp")

                val downloaded = runCatching {
                    val req = Request.Builder().url(freshUrl).get().build()
                    downloadClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("HTTP ${resp.code}")
                        val body = resp.body ?: error("Empty body")
                        body.byteStream().use { input ->
                            FileOutputStream(tempFile).use { output ->
                                input.copyTo(output, bufferSize = 32 * 1024)
                            }
                        }
                    }
                    if (tempFile.length() > 0L) {
                        if (targetFile.exists()) targetFile.delete()
                        tempFile.renameTo(targetFile)
                    } else {
                        tempFile.delete()
                    }
                    targetFile.exists() && targetFile.length() > 0L
                }.getOrDefault(false)

                if (downloaded) {
                    trimFileCacheIfNeeded()
                    targetFile
                } else {
                    tempFile.delete()
                    freshUrl
                }
            }
        }
    }

    suspend fun downloadToLocalFile(rawRef: String, defaultExt: String = "mp4"): File? {
        val trimmed = rawRef.trim()
        if (trimmed.isBlank()) return null
        val resolved = resolveCachedFileModel(trimmed, defaultExt = defaultExt)
        if (resolved is File && resolved.exists() && resolved.length() > 0L) {
            return resolved
        }
        val url = resolved as? String ?: return null
        if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
            val local = runCatching { File(Uri.parse(url).path ?: url) }.getOrNull()
            return local?.takeIf { it.exists() && it.length() > 0L }
        }
        val safeKey = sha256Hex(url)
        findExistingCachedFile(safeKey)?.let { return it }

        val mutex = fileMutexes.getOrPut(safeKey) { Mutex() }
        return mutex.withLock {
            findExistingCachedFile(safeKey)?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                val targetFile = File(fileCacheDir, "$safeKey.$defaultExt")
                val tempFile = File(fileCacheDir, "$safeKey.tmp")
                val ok = runCatching {
                    val req = Request.Builder().url(url).get().build()
                    downloadClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("HTTP ${resp.code}")
                        val body = resp.body ?: error("Empty body")
                        body.byteStream().use { input ->
                            FileOutputStream(tempFile).use { output ->
                                input.copyTo(output, bufferSize = 32 * 1024)
                            }
                        }
                    }
                    if (tempFile.length() > 0L) {
                        if (targetFile.exists()) targetFile.delete()
                        tempFile.renameTo(targetFile)
                    } else {
                        tempFile.delete()
                    }
                    targetFile.exists() && targetFile.length() > 0L
                }.getOrDefault(false)
                if (ok) {
                    trimFileCacheIfNeeded()
                    targetFile
                } else {
                    tempFile.delete()
                    null
                }
            }
        }
    }

    suspend fun resolveVideoSource(rawRef: String): Result<ResolvedVideoPlaybackSource> {
        val trimmed = rawRef.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Blank video reference."))
        }
        val fileId = TelegramMediaRefs.extractFileId(trimmed)
            ?: return Result.success(
                ResolvedVideoPlaybackSource(
                    playbackUri = trimmed,
                    cacheKey = null
                )
            )

        if (fileId.startsWith("local_upload_")) {
            return Result.failure(IllegalStateException("This video is unavailable because cloud storage was not configured when uploaded."))
        }

        val cacheKey = "tg_${sha256Hex(fileId)}"
        return telegramService.resolveFreshFileUrl(fileId).map { freshUrl ->
            ResolvedVideoPlaybackSource(
                playbackUri = freshUrl,
                cacheKey = cacheKey
            )
        }
    }

    /**
     * Pre-buffers only the first ~3 seconds (~600 KB) of the next upcoming video
     * so playback begins instantaneously without lagging scrolling.
     */
    suspend fun prebufferVideo(rawRef: String, maxBytes: Long = 600_000L) {
        val trimmed = rawRef.trim()
        if (trimmed.isBlank()) return
        val source = resolveVideoSource(trimmed).getOrNull() ?: return
        val key = source.cacheKey ?: sha256Hex(source.playbackUri)
        if (!prebufferedKeys.add(key)) return

        withContext(Dispatchers.IO) {
            runCatching {
                val dataSource = (videoCacheDataSourceFactory as CacheDataSource.Factory).createDataSource()
                val dataSpec = DataSpec.Builder()
                    .setUri(source.playbackUri)
                    .setKey(source.cacheKey ?: key)
                    .setPosition(0L)
                    .setLength(maxBytes)
                    .build()
                CacheWriter(dataSource, dataSpec, null, null).cache()
            }.onFailure { err ->
                prebufferedKeys.remove(key)
                Log.d("TelegramMediaCache", "Prebuffer skipped for $key: ${err.message}")
            }
        }
    }

    suspend fun clearAllCaches() {
        prebufferedKeys.clear()
        withContext(Dispatchers.IO) {
            runCatching {
                fileCacheDir.listFiles()?.forEach { it.deleteRecursively() }
            }
            runCatching {
                val keys = videoSimpleCache.keys.toList()
                keys.forEach { key ->
                    runCatching { videoSimpleCache.removeResource(key) }
                }
            }
            runCatching {
                @Suppress("DEPRECATION")
                val loader = coil.Coil.imageLoader(appContext)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
            }
        }
    }

    suspend fun resolveVoicePlaybackUri(rawRef: String): Result<String> {
        val trimmed = rawRef.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Blank audio reference."))
        }
        if (!TelegramMediaRefs.isTelegramRef(trimmed)) {
            return Result.success(trimmed)
        }
        val resolved = resolveCachedFileModel(trimmed, defaultExt = "m4a")
        return when (resolved) {
            is File -> Result.success(Uri.fromFile(resolved).toString())
            is String -> Result.success(resolved)
            else -> Result.failure(IllegalStateException("Unable to load voice note from cloud storage."))
        }
    }

    private fun findExistingCachedFile(safeKey: String): File? =
        fileCacheDir.listFiles { f ->
            f.isFile && f.name.startsWith("$safeKey.") && !f.name.endsWith(".tmp") && f.length() > 0L
        }?.firstOrNull()

    private fun trimFileCacheIfNeeded() {
        val files = fileCacheDir.listFiles { f -> f.isFile && !f.name.endsWith(".tmp") } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_DISK_FILE_CACHE_BYTES) return
        val sorted = files.sortedBy { it.lastModified() }
        for (f in sorted) {
            if (total <= TARGET_DISK_FILE_CACHE_BYTES) break
            val len = f.length()
            if (f.delete()) {
                total -= len
            }
        }
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(32)
    }

    companion object {
        private const val MAX_DISK_FILE_CACHE_BYTES = 400L * 1024L * 1024L
        private const val TARGET_DISK_FILE_CACHE_BYTES = 300L * 1024L * 1024L

        @Volatile
        private var instance: TelegramMediaCache? = null

        fun getInstance(context: Context): TelegramMediaCache {
            return instance ?: synchronized(this) {
                instance ?: TelegramMediaCache(context.applicationContext).also { instance = it }
            }
        }
    }
}

@Composable
fun rememberResolvedMediaModel(rawRef: String, defaultExt: String = "jpg"): Any? {
    val context = LocalContext.current
    val trimmed = rawRef.trim()
    val isTelegram = remember(trimmed) { TelegramMediaRefs.isTelegramRef(trimmed) }
    var model by remember(trimmed) {
        mutableStateOf<Any?>(if (isTelegram) null else trimmed.ifBlank { null })
    }

    LaunchedEffect(trimmed) {
        if (trimmed.isBlank()) {
            model = null
        } else if (isTelegram) {
            model = TelegramMediaCache.getInstance(context).resolveCachedFileModel(trimmed, defaultExt)
        } else {
            model = trimmed
        }
    }
    return model
}
