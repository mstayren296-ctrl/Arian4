package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class TelegramChannelPost(
    val postId: String,
    val mediaUrl: String,
    val mediaType: String, // "video" or "image"
    val caption: String,
    val timestampMillis: Long
)

object TelegramChannelWebScraper {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun fetchChannelPosts(channelUsername: String = "scoalmediya"): Result<List<TelegramChannelPost>> = withContext(Dispatchers.IO) {
        try {
            val targetUrl = "https://t.s/s/$channelUsername"
            val proxyUrl = "https://api.allorigins.win/get?url=" + URLEncoder.encode("https://t.me/s/$channelUsername", "UTF-8")
            
            var htmlContent = ""
            // Try direct first or proxy
            val requests = listOf(
                Request.Builder().url(proxyUrl).get().build(),
                Request.Builder().url("https://t.me/s/$channelUsername").get().addHeader("User-Agent", "Mozilla/5.0").build()
            )

            for (req in requests) {
                runCatching {
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val raw = resp.body?.string().orEmpty()
                            htmlContent = if (raw.startsWith("{")) {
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

    private fun parseTelegramHtml(html: String): List<TelegramChannelPost> {
        val list = mutableListOf<TelegramChannelPost>()
        // Split by message blocks
        val msgBlocks = html.split("class=\"tgme_widget_message ")
        for (i in 1 until msgBlocks.size) {
            val block = msgBlocks[i]
            val postIdMatch = Regex("data-post=\"([^\"]+)\"").find(block)
            val postId = postIdMatch?.groupValues?.get(1)?.replace('/', '_') ?: "tg_post_$i"

            // Extract text/caption
            val textMatch = Regex("class=\"tgme_widget_message_text[^\"]*\">([\\s\\S]*?)</div>").find(block)
            val rawCaption = textMatch?.groupValues?.get(1) ?: ""
            val cleanCaption = android.text.Html.fromHtml(rawCaption, android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()

            // Extract video source url
            val videoMatch = Regex("<video[^>]+src=\"([^\"]+)\"").find(block)
            val videoUrl = videoMatch?.groupValues?.get(1) ?: ""

            // Extract photo image url from background style or img tag
            val imgMatch = Regex("background-image:url\\('([^']+)'\\)").find(block) ?: Regex("<img[^>]+src=\"([^\"]+)\"").find(block)
            val imageUrl = imgMatch?.groupValues?.get(1) ?: ""

            val timeMatch = Regex("datetime=\"([^\"]+)\"").find(block)
            val timeMillis = timeMatch?.groupValues?.get(1)?.let { 
                runCatching { java.time.Instant.parse(it).toEpochMilli() }.getOrNull()
            } ?: (System.currentTimeMillis() - i * 1000L)

            if (videoUrl.isNotBlank()) {
                list.add(
                    TelegramChannelPost(
                        postId = postId,
                        mediaUrl = videoUrl,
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
