package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val avatarUrl: String = "",
    val bio: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val userFullName: String = "",
    val userAvatarUrl: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "image",
    val caption: String = "",
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    val viewerIds: List<String> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class PostItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val userFullName: String = "",
    val userAvatarUrl: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "video",
    @get:PropertyName("reel")
    @PropertyName("reel")
    val isReel: Boolean = false,
    val caption: String = "",
    val likedBy: List<String> = emptyList(),
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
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
    val mediaUrl: String = "",
    val mediaType: String = "image",
    @ServerTimestamp val createdAt: Timestamp? = null
)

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
