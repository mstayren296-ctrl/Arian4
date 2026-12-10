package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

const val MONETIZATION_FOLLOWERS_GOAL = 3_000L
const val MONETIZATION_WATCH_TIME_GOAL_MIN = 20_000_000L

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    @get:PropertyName("profile_pic_file_id")
    @PropertyName("profile_pic_file_id")
    val profilePicFileId: String = "",
    val avatarUrl: String = "",
    val bannerUrl: String = "",
    val bio: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val followers: List<String> = emptyList(),
    val following: List<String> = emptyList(),
    val watchTimeMinutes: Long = 0L,
    val totalViews: Long = 0L,
    val totalLikesReceived: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val resolvedUid: String
        get() = uid.ifBlank { id }

    val resolvedAvatarRef: String
        get() = profilePicFileId.ifBlank { avatarUrl }

    val resolvedFollowersCount: Long
        get() = maxOf(followersCount, followers.size.toLong())

    val resolvedFollowingCount: Long
        get() = maxOf(followingCount, following.size.toLong())

    val isMonetized: Boolean
        get() = resolvedFollowersCount >= MONETIZATION_FOLLOWERS_GOAL &&
            watchTimeMinutes >= MONETIZATION_WATCH_TIME_GOAL_MIN
}

@Keep
@IgnoreExtraProperties
data class StoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val userFullName: String = "",
    val userAvatarUrl: String = "",
    @get:PropertyName("telegram_media_file_id")
    @PropertyName("telegram_media_file_id")
    val telegramMediaFileId: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "image",
    val caption: String = "",
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    val viewerIds: List<String> = emptyList()
) {
    val resolvedMediaRef: String
        get() = telegramMediaFileId.ifBlank { mediaUrl }
}

@Keep
@IgnoreExtraProperties
data class PostItem(
    @DocumentId val id: String = "",
    @get:PropertyName("post_id")
    @PropertyName("post_id")
    val postIdField: String = "",
    val userId: String = "",
    @get:PropertyName("author_id")
    @PropertyName("author_id")
    val authorIdField: String = "",
    val username: String = "",
    val userFullName: String = "",
    val userAvatarUrl: String = "",
    @get:PropertyName("telegram_media_file_id")
    @PropertyName("telegram_media_file_id")
    val telegramMediaFileId: String = "",
    @get:PropertyName("telegram_thumb_file_id")
    @PropertyName("telegram_thumb_file_id")
    val telegramThumbFileId: String = "",
    @get:PropertyName("telegram_comment_message_id")
    @PropertyName("telegram_comment_message_id")
    val telegramCommentMessageId: Long = 0L,
    val mediaUrl: String = "",
    val mediaType: String = "video",
    @get:PropertyName("media_type")
    @PropertyName("media_type")
    val mediaTypeField: String = "",
    @get:PropertyName("reel")
    @PropertyName("reel")
    val isReel: Boolean = false,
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

    fun isVisibleTo(currentUid: String): Boolean {
        return !visibility.equals("Private", ignoreCase = true) || resolvedAuthorId == currentUid
    }
}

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
    val createdAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductItem(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerUsername: String = "",
    val title: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val category: String = "Atelier",
    @get:PropertyName("telegram_media_file_id")
    @PropertyName("telegram_media_file_id")
    val telegramMediaFileId: String = "",
    @get:PropertyName("telegram_thumb_file_id")
    @PropertyName("telegram_thumb_file_id")
    val telegramThumbFileId: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "image",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val resolvedMediaRef: String
        get() = telegramMediaFileId.ifBlank { mediaUrl }

    val resolvedThumbRef: String
        get() = telegramThumbFileId.ifBlank {
            if (mediaType == "image") resolvedMediaRef else ""
        }
}

data class CartEntry(
    val product: ProductItem,
    val quantity: Int = 1
)

@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val id: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val buyerEmail: String = "",
    val shippingAddress: String = "",
    val totalAmount: Double = 0.0,
    val status: String = "Confirmed",
    val itemsSummary: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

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
    val speakingLevel: Float = 0f
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
