package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

const val VIEW_QUALIFIED_THRESHOLD_MS = 30_000L
const val OFFICIAL_ACCOUNT_EMAIL = "mstayren296@gmail.com"
const val OFFICIAL_MINIMUM_FOLLOWERS = 1_300_000L

fun formatYouTubeCount(count: Long): String {
    val safe = count.coerceAtLeast(0L)
    return when {
        safe >= 1_000_000_000L -> {
            val v = safe / 1_000_000_000.0
            if (v >= 10.0 || safe % 1_000_000_000L < 100_000_000L) {
                "${v.toLong()}B"
            } else {
                String.format(java.util.Locale.US, "%.1fB", v).replace(".0B", "B")
            }
        }
        safe >= 1_000_000L -> {
            val v = safe / 1_000_000.0
            if (v >= 10.0) "${v.toLong()}M" else String.format(java.util.Locale.US, "%.1fM", v).replace(".0M", "M")
        }
        safe >= 1_000L -> {
            val v = safe / 1_000.0
            if (v >= 10.0) "${v.toLong()}K" else String.format(java.util.Locale.US, "%.1fK", v).replace(".0K", "K")
        }
        else -> safe.toString()
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    @field:PropertyName("profile_pic_file_id")
    @get:PropertyName("profile_pic_file_id")
    val profilePicFileId: String = "",
    val avatarUrl: String = "",
    @field:PropertyName("banner_file_id")
    @get:PropertyName("banner_file_id")
    val bannerFileId: String = "",
    val bannerUrl: String = "",
    val bio: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val followers: List<String> = emptyList(),
    val following: List<String> = emptyList(),
    val watchTimeMinutes: Long = 0L,
    val totalViews: Long = 0L,
    val totalLikesReceived: Long = 0L,
    val isVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val resolvedUid: String
        get() = uid.ifBlank { id }

    val resolvedAvatarRef: String
        get() = profilePicFileId.ifBlank { avatarUrl }

    val resolvedBannerRef: String
        get() = bannerFileId.ifBlank { bannerUrl }

    val isOfficialAccount: Boolean
        get() = isVerified || email.trim().equals(OFFICIAL_ACCOUNT_EMAIL, ignoreCase = true)

    val resolvedFollowersCount: Long
        get() {
            val base = maxOf(followersCount, followers.size.toLong())
            return if (isOfficialAccount) maxOf(base, OFFICIAL_MINIMUM_FOLLOWERS) else base
        }

    val resolvedFollowingCount: Long
        get() = maxOf(followingCount, following.size.toLong())
}

@Keep
@IgnoreExtraProperties
data class PostItem(
    @DocumentId val id: String = "",
    @field:PropertyName("post_id")
    @get:PropertyName("post_id")
    val postIdField: String = "",
    val userId: String = "",
    @field:PropertyName("author_id")
    @get:PropertyName("author_id")
    val authorIdField: String = "",
    val username: String = "",
    val userFullName: String = "",
    val userAvatarUrl: String = "",
    @field:PropertyName("telegram_media_file_id")
    @get:PropertyName("telegram_media_file_id")
    val telegramMediaFileId: String = "",
    @field:PropertyName("telegram_thumb_file_id")
    @get:PropertyName("telegram_thumb_file_id")
    val telegramThumbFileId: String = "",
    @field:PropertyName("telegram_comment_message_id")
    @get:PropertyName("telegram_comment_message_id")
    val telegramCommentMessageId: Long = 0L,
    val mediaUrl: String = "",
    val mediaType: String = "video",
    @field:PropertyName("media_type")
    @get:PropertyName("media_type")
    val mediaTypeField: String = "",
    @field:PropertyName("reel")
    @get:PropertyName("reel")
    val isReel: Boolean = false,
    @field:PropertyName("post_type")
    @get:PropertyName("post_type")
    val postType: String = "",
    val title: String = "",
    val caption: String = "",
    val category: String = "General",
    val visibility: String = "Public",
    val durationSec: Int = 0,
    val aspectRatio: Float = 16f / 9f,
    val viewsCount: Long = 0L,
    val watchTimeMinutes: Long = 0L,
    val likedBy: List<String> = emptyList(),
    val dislikedBy: List<String> = emptyList(),
    val likesCount: Long = 0L,
    val dislikesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val soundId: String = "",
    val soundTitle: String = "",
    val soundAuthorId: String = "",
    val soundAuthorUsername: String = "",
    val soundSourceMediaRef: String = "",
    val soundThumbRef: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val timestamp: Timestamp? = null
) {
    val resolvedPostId: String
        get() = id.ifBlank { postIdField }

    val resolvedAuthorId: String
        get() = authorIdField.ifBlank { userId }

    val resolvedMediaRef: String
        get() = telegramMediaFileId.ifBlank { mediaUrl }

    val resolvedMediaType: String
        get() = mediaTypeField.ifBlank { mediaType }.ifBlank { "video" }

    val resolvedThumbRef: String
        get() = telegramThumbFileId.ifBlank {
            if (resolvedMediaType == "image") resolvedMediaRef else ""
        }

    val resolvedTitle: String
        get() = title.ifBlank {
            caption.lineSequence().firstOrNull()?.take(90).orEmpty()
        }

    val resolvedPostType: String
        get() = when (postType.trim().lowercase()) {
            "video", "short", "banner" -> postType.trim().lowercase()
            else -> when {
                isReel || (resolvedMediaType.equals("video", ignoreCase = true) && aspectRatio < 1f) -> "short"
                resolvedMediaType.equals("video", ignoreCase = true) -> "video"
                resolvedMediaType.equals("image", ignoreCase = true) -> "banner"
                else -> "video"
            }
        }

    val isBannerPost: Boolean
        get() = resolvedPostType == "banner"

    val isPhotoPost: Boolean
        get() = isBannerPost

    val isShortVideo: Boolean
        get() = resolvedPostType == "short"

    val isLongVideo: Boolean
        get() = resolvedPostType == "video"

    fun isVisibleTo(currentUid: String): Boolean {
        val cleanVis = visibility.trim()
        return !cleanVis.equals("Private", ignoreCase = true) || resolvedAuthorId == currentUid
    }

    val resolvedSoundId: String
        get() = soundId.ifBlank { resolvedPostId }

    val resolvedSoundTitle: String
        get() = soundTitle.ifBlank { "Original sound - @${username.ifBlank { "creator" }}" }

    val resolvedSoundAuthorId: String
        get() = soundAuthorId.ifBlank { resolvedAuthorId }

    val resolvedSoundAuthorUsername: String
        get() = soundAuthorUsername.ifBlank { username.ifBlank { "creator" } }

    val resolvedSoundSourceRef: String
        get() = soundSourceMediaRef.ifBlank { resolvedMediaRef }

    val resolvedSoundThumbRef: String
        get() = soundThumbRef.ifBlank { resolvedThumbRef.ifBlank { userAvatarUrl } }
}

data class SoundSpec(
    val soundId: String,
    val soundTitle: String,
    val authorId: String,
    val authorUsername: String,
    val sourceMediaRef: String,
    val thumbRef: String
)

data class PagedPostsResult(
    val posts: List<PostItem>,
    val lastVisibleSnapshot: DocumentSnapshot?,
    val hasMore: Boolean
)

@Keep
@IgnoreExtraProperties
data class CommentItem(
    @DocumentId val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val username: String = "",
    val userAvatarUrl: String = "",
    val text: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "",
    val parentCommentId: String = "",
    val replyToUsername: String = "",
    val createdAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun hashGroupPassword(rawPassword: String): String {
    val clean = rawPassword.trim()
    if (clean.isEmpty()) return ""
    val digest = java.security.MessageDigest.getInstance("SHA-256")
        .digest(("vesper_group_salt:$clean").toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

@Keep
@IgnoreExtraProperties
data class GroupRoom(
    @DocumentId val id: String = "",
    val name: String = "",
    val topic: String = "",
    val creatorId: String = "",
    val creatorUsername: String = "",
    val memberCount: Long = 1L,
    val lastMessagePreview: String = "",
    val hasPassword: Boolean = false,
    val passwordHash: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isPasswordProtected: Boolean
        get() = hasPassword && passwordHash.isNotBlank()

    fun verifyPassword(entered: String): Boolean {
        if (!isPasswordProtected) return true
        return hashGroupPassword(entered) == passwordHash
    }
}

@Keep
@IgnoreExtraProperties
data class GroupMessage(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderUsername: String = "",
    val senderAvatarUrl: String = "",
    val text: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "",
    val audioUrl: String = "",
    val audioDurationSec: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class VoiceParticipant(
    val uid: String = "",
    val fullName: String = "",
    val username: String = "",
    val avatarUrl: String = "",
    val isMuted: Boolean = false,
    val isCameraOn: Boolean = false,
    val speakingLevel: Float = 0f
)

enum class ReportReason(val label: String, val code: String, val description: String) {
    SPAM("Spam or Misleading", "spam", "Scams, repetitive posts, or misleading clickbait"),
    COPYRIGHT("Copyright Infringement", "copyright", "Re-uploaded or copyrighted video/audio without permission"),
    HARMFUL_ILLEGAL("Harmful, Violent, or Illegal", "harmful_illegal", "Violence, dangerous acts, hate, or illegal content"),
    NSFW_ADULT("Adult / NSFW Content", "nsfw_adult", "Sexually explicit or inappropriate material")
}

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val targetType: String = "video",
    val targetId: String = "",
    val postId: String = "",
    val targetAuthorId: String = "",
    val targetAuthorUsername: String = "",
    val targetTitle: String = "",
    val reporterUid: String = "",
    val reporterUsername: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "pending",
    val createdAtMillis: Long = 0L
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object FirestoreMappers {
    fun mapToUserProfile(docId: String, data: Map<String, Any?>): UserProfile {
        val uid = data.str("uid").ifBlank { docId }
        val followersList = data.strList("followers")
        val followingList = data.strList("following")
        return UserProfile(
            id = docId.ifBlank { uid },
            uid = uid,
            fullName = data.str("fullName", "full_name", "name"),
            username = data.str("username", "handle"),
            email = data.str("email"),
            profilePicFileId = data.str("profile_pic_file_id", "profilePicFileId"),
            avatarUrl = data.str("avatarUrl", "avatar_url"),
            bannerFileId = data.str("banner_file_id", "bannerFileId"),
            bannerUrl = data.str("bannerUrl", "banner_url"),
            bio = data.str("bio"),
            followersCount = data.long("followersCount", "followers_count"),
            followingCount = data.long("followingCount", "following_count"),
            followers = followersList,
            following = followingList,
            watchTimeMinutes = data.long("watchTimeMinutes", "watch_time_minutes"),
            totalViews = data.long("totalViews", "total_views"),
            totalLikesReceived = data.long("totalLikesReceived", "total_likes_received"),
            isVerified = data.bool("isVerified", "verified", "is_verified"),
            createdAt = data.timestamp("createdAt", "timestamp")
        )
    }

    fun mapToPostItem(docId: String, data: Map<String, Any?>): PostItem {
        val postIdField = data.str("post_id", "postId")
        val resolvedId = docId.ifBlank { postIdField }
        val userId = data.str("userId", "authorId", "author_id", "uid")
        val authorIdField = data.str("authorId", "author_id", "userId", "uid")
        val mediaType = data.str("mediaType", "media_type").ifBlank { "video" }
        val mediaTypeField = data.str("media_type", "mediaType")
        val likedBy = data.strList("likedBy", "liked_by")
        val dislikedBy = data.strList("dislikedBy", "disliked_by")
        val likesCount = maxOf(data.long("likesCount", "likes_count"), likedBy.size.toLong())
        val dislikesCount = maxOf(data.long("dislikesCount", "dislikes_count"), dislikedBy.size.toLong())
        val aspect = data.float("aspectRatio", "aspect_ratio", default = 16f / 9f)
            .let { if (it <= 0f || it.isNaN()) 16f / 9f else it }

        return PostItem(
            id = resolvedId,
            postIdField = postIdField.ifBlank { resolvedId },
            userId = userId,
            authorIdField = authorIdField,
            username = data.str("username", "userName"),
            userFullName = data.str("userFullName", "user_full_name", "authorName"),
            userAvatarUrl = data.str("userAvatarUrl", "user_avatar_url", "authorAvatar"),
            telegramMediaFileId = data.str("telegram_media_file_id", "telegramMediaFileId"),
            telegramThumbFileId = data.str("telegram_thumb_file_id", "telegramThumbFileId", "thumbUrl", "thumbnailUrl"),
            telegramCommentMessageId = data.long("telegram_comment_message_id", "telegramCommentMessageId"),
            mediaUrl = data.str("mediaUrl", "media_url", "videoUrl", "url"),
            mediaType = mediaType,
            mediaTypeField = mediaTypeField,
            isReel = data.bool("reel", "isReel", "is_reel", "isShort"),
            postType = data.str("postType", "post_type"),
            title = data.str("title").ifBlank { data.str("caption") },
            caption = data.str("caption", "description"),
            category = data.str("category").ifBlank { "General" },
            visibility = data.str("visibility").ifBlank { "Public" },
            durationSec = data.long("durationSec", "duration_sec").toInt().coerceAtLeast(0),
            aspectRatio = aspect,
            viewsCount = data.long("viewsCount", "views_count").coerceAtLeast(0L),
            watchTimeMinutes = data.long("watchTimeMinutes", "watch_time_minutes").coerceAtLeast(0L),
            likedBy = likedBy,
            dislikedBy = dislikedBy,
            likesCount = likesCount,
            dislikesCount = dislikesCount,
            commentsCount = data.long("commentsCount", "comments_count").coerceAtLeast(0L),
            soundId = data.str("soundId", "sound_id"),
            soundTitle = data.str("soundTitle", "sound_title"),
            soundAuthorId = data.str("soundAuthorId", "sound_author_id"),
            soundAuthorUsername = data.str("soundAuthorUsername", "sound_author_username"),
            soundSourceMediaRef = data.str("soundSourceMediaRef", "sound_source_media_ref"),
            soundThumbRef = data.str("soundThumbRef", "sound_thumb_ref"),
            createdAt = data.timestamp("createdAt", "timestamp"),
            timestamp = data.timestamp("timestamp", "createdAt")
        )
    }

    fun mapToGroupRoom(docId: String, data: Map<String, Any?>): GroupRoom {
        val hash = data.str("passwordHash", "password_hash")
        val flag = data.bool("hasPassword", "has_password", default = hash.isNotBlank())
        return GroupRoom(
            id = docId.ifBlank { data.str("id") },
            name = data.str("name"),
            topic = data.str("topic"),
            creatorId = data.str("creatorId", "creator_id"),
            creatorUsername = data.str("creatorUsername", "creator_username"),
            memberCount = data.long("memberCount", "member_count", default = 1L).coerceAtLeast(1L),
            lastMessagePreview = data.str("lastMessagePreview", "last_message_preview"),
            hasPassword = flag && hash.isNotBlank(),
            passwordHash = hash,
            createdAt = data.timestamp("createdAt", "timestamp"),
            updatedAt = data.timestamp("updatedAt", "createdAt", "timestamp")
        )
    }

    fun mapToGroupMessage(docId: String, data: Map<String, Any?>): GroupMessage = GroupMessage(
        id = docId.ifBlank { data.str("id") },
        groupId = data.str("groupId", "group_id"),
        senderId = data.str("senderId", "sender_id"),
        senderName = data.str("senderName", "sender_name"),
        senderUsername = data.str("senderUsername", "sender_username"),
        senderAvatarUrl = data.str("senderAvatarUrl", "sender_avatar_url"),
        text = data.str("text"),
        mediaUrl = data.str("mediaUrl", "media_url"),
        mediaType = data.str("mediaType", "media_type"),
        audioUrl = data.str("audioUrl", "audio_url"),
        audioDurationSec = data.long("audioDurationSec", "audio_duration_sec").toInt().coerceAtLeast(0),
        createdAt = data.timestamp("createdAt", "timestamp")
    )

    fun snapshotToMapWithEstimatedTimestamps(doc: DocumentSnapshot): Map<String, Any?> {
        val raw = doc.data ?: return emptyMap()
        val copy = HashMap<String, Any?>(raw)
        listOf("createdAt", "timestamp", "updatedAt").forEach { key ->
            if (copy.containsKey(key) && copy[key] == null) {
                doc.getTimestamp(key, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.let { ts ->
                    copy[key] = ts
                }
            }
        }
        return copy
    }

    private fun Map<String, Any?>.str(vararg keys: String): String {
        for (k in keys) {
            val v = this[k]
            if (v is String && v.isNotBlank()) return v
            if (v is Number) return v.toString()
        }
        return ""
    }

    private fun Map<String, Any?>.long(vararg keys: String, default: Long = 0L): Long {
        for (k in keys) {
            val v = this[k] ?: continue
            when (v) {
                is Number -> return v.toLong()
                is String -> v.trim().toLongOrNull()?.let { return it }
            }
        }
        return default
    }

    private fun Map<String, Any?>.float(vararg keys: String, default: Float = 0f): Float {
        for (k in keys) {
            val v = this[k] ?: continue
            when (v) {
                is Number -> return v.toFloat()
                is String -> v.trim().toFloatOrNull()?.let { return it }
            }
        }
        return default
    }

    private fun Map<String, Any?>.bool(vararg keys: String, default: Boolean = false): Boolean {
        for (k in keys) {
            val v = this[k] ?: continue
            when (v) {
                is Boolean -> return v
                is Number -> return v.toInt() != 0
                is String -> {
                    val clean = v.trim().lowercase()
                    if (clean == "true" || clean == "1" || clean == "yes") return true
                    if (clean == "false" || clean == "0" || clean == "no") return false
                }
            }
        }
        return default
    }

    private fun Map<String, Any?>.strList(vararg keys: String): List<String> {
        for (k in keys) {
            val v = this[k]
            if (v is List<*>) {
                return v.mapNotNull { item -> item?.toString()?.takeIf { it.isNotBlank() } }
            }
            if (v is Map<*, *>) {
                val collected = v.entries.mapNotNull { (mk, mv) ->
                    when (mv) {
                        is Boolean -> if (mv) mk?.toString() else null
                        is String -> mv.takeIf { it.isNotBlank() }
                        else -> mk?.toString()
                    }
                }.filter { it.isNotBlank() }
                if (collected.isNotEmpty()) return collected
            }
        }
        return emptyList()
    }

    private fun Map<String, Any?>.timestamp(vararg keys: String): Timestamp? {
        for (k in keys) {
            val v = this[k] ?: continue
            when (v) {
                is Timestamp -> return v
                is java.util.Date -> return Timestamp(v)
                is Number -> {
                    val raw = v.toLong()
                    if (raw > 0L) {
                        val ms = if (raw < 10_000_000_000L) raw * 1000L else raw
                        return Timestamp(java.util.Date(ms))
                    }
                }
            }
        }
        return null
    }
}
