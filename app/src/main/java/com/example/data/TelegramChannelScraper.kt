package com.example.data

import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.Date
import java.util.concurrent.TimeUnit

data class TelegramChannelPost(
    val postId: String,
    val mediaUrl: String,
    val thumbnailUrl: String = "",
    val mediaType: String, // "video" or "image"
    val caption: String,
    val timestampMillis: Long
) {
    fun toPostItem(): PostItem {
        val isShort = mediaType == "video" && (
            caption.contains("#short", ignoreCase = true) ||
                caption.contains("#reel", ignoreCase = true)
            )
        val ts = Timestamp(Date(timestampMillis))
        val cleanTitle = caption.lineSequence().firstOrNull()?.take(120)?.trim().orEmpty()
            .ifBlank { if (mediaType == "video") "Channel Video" else "Channel Post" }
        return PostItem(
            id = postId,
            postIdField = postId,
            userId = "channel_scoalmediya",
            authorIdField = "channel_scoalmediya",
            username = "scoalmediya",
            userFullName = "Scoal Mediya",
            userAvatarUrl = "",
            telegramMediaFileId = "",
            telegramThumbFileId = thumbnailUrl,
            mediaUrl = mediaUrl,
            mediaType = mediaType,
            mediaTypeField = mediaType,
            isReel = isShort,
            title = cleanTitle,
            caption = caption,
            category = "General",
            visibility = "Public",
            aspectRatio = if (isShort) 9f / 16f else if (mediaType == "image") 4f / 3f else 16f / 9f,
            createdAt = ts,
            timestamp = ts
        )
    }
}

object TelegramChannelWebScraper {
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .build()

    suspend fun fetchChannelPosts(channelUsername: String = "scoalmediya"): Result<List<TelegramChannelPost>> = withContext(Dispatchers.IO) {
        try {
            val directUrl = "https://t.me/s/$channelUsername"
            val proxyUrl = "https://api.allorigins.win/get?url=" + URLEncoder.encode(directUrl, "UTF-8")

            var htmlContent = ""
            val requests = listOf(
                Request.Builder().url(directUrl).get().addHeader("User-Agent", "Mozilla/5.0").build(),
                Request.Builder().url(proxyUrl).get().build()
            )

            for (req in requests) {
                runCatching {
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val raw = resp.body?.string().orEmpty()
                            htmlContent = if (raw.trimStart().startsWith("{")) {
                                org.json.JSONObject(raw).optString("contents", raw)
                            } else {
                                raw
                            }
                        }
                    }
                }
                if (htmlContent.isNotBlank() && htmlContent.contains("tgme_widget_message")) break
            }

            if (htmlContent.isBlank()) {
                return@withContext Result.success(emptyList())
            }

            val posts = parseTelegramHtml(htmlContent)
            Result.success(posts)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun parseTelegramHtml(html: String): List<TelegramChannelPost> {
        val list = mutableListOf<TelegramChannelPost>()
        val msgBlocks = html.split("class=\"tgme_widget_message ")
        for (i in 1 until msgBlocks.size) {
            val block = msgBlocks[i]
            val postIdMatch = Regex("data-post=\"([^\"]+)\"").find(block)
            val postId = postIdMatch?.groupValues?.get(1)?.replace('/', '_') ?: "tg_post_$i"

            val textMatch = Regex("class=\"tgme_widget_message_text[^\"]*\">([\\s\\S]*?)</div>").find(block)
            val rawCaption = textMatch?.groupValues?.get(1) ?: ""
            val cleanCaption = rawCaption
                .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("<[^>]+>"), "")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .trim()

            val videoMatch = Regex("<video[^>]+src=\"([^\"]+)\"").find(block)
            val videoUrl = videoMatch?.groupValues?.get(1)?.replace("&amp;", "&").orEmpty()

            val videoPosterMatch = Regex("<video[^>]+poster=\"([^\"]+)\"").find(block)
            val bgImageMatch = Regex("background-image:url\\(['\"]?([^'\")]+)['\"]?\\)").find(block)
            val imgTagMatch = Regex("<img[^>]+src=\"([^\"]+)\"").find(block)

            val imageUrl = (bgImageMatch?.groupValues?.get(1) ?: imgTagMatch?.groupValues?.get(1) ?: "")
                .replace("&amp;", "&")
            val thumbUrl = (videoPosterMatch?.groupValues?.get(1) ?: bgImageMatch?.groupValues?.get(1) ?: "")
                .replace("&amp;", "&")

            val timeMatch = Regex("datetime=\"([^\"]+)\"").find(block)
            val timeMillis = timeMatch?.groupValues?.get(1)?.let {
                runCatching { java.time.Instant.parse(it).toEpochMilli() }.getOrNull()
            } ?: (System.currentTimeMillis() - i * 1000L)

            if (videoUrl.isNotBlank()) {
                list.add(
                    TelegramChannelPost(
                        postId = postId,
                        mediaUrl = videoUrl,
                        thumbnailUrl = thumbUrl,
                        mediaType = "video",
                        caption = cleanCaption,
                        timestampMillis = timeMillis
                    )
                )
            } else if (imageUrl.isNotBlank() && !imageUrl.contains("emoji") && !imageUrl.contains("avatar")) {
                list.add(
                    TelegramChannelPost(
                        postId = postId,
                        mediaUrl = imageUrl,
                        thumbnailUrl = imageUrl,
                        mediaType = "image",
                        caption = cleanCaption,
                        timestampMillis = timeMillis
                    )
                )
            }
        }
        return list.sortedByDescending { it.timestampMillis }
    }
}
