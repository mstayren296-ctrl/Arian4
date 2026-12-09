package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class VesperRepository(
    private val db: FirebaseFirestore = FirebaseBootstrap.db,
    private val auth: FirebaseAuth = FirebaseBootstrap.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: error("Authentication required before accessing Vesper cloud data.")

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun getUserProfileOnce(uid: String): UserProfile? =
        try {
            db.collection("users").document(uid).get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            null
        }

    suspend fun saveUserProfile(
        uid: String,
        fullName: String,
        username: String,
        email: String,
        avatarUrl: String = ""
    ): Result<Unit> = try {
        val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9._]"), "")
            .ifBlank { "member_${uid.take(6)}" }
        val payload = hashMapOf<String, Any>(
            "uid" to uid,
            "fullName" to fullName.trim().ifBlank { "Vesper Member" },
            "username" to cleanUsername,
            "email" to email.trim(),
            "avatarUrl" to avatarUrl.trim(),
            "bio" to "",
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid)
            .set(payload, SetOptions.merge())
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid")
        Result.failure(e)
    }

    suspend fun ensureUserProfileExists(
        uid: String,
        fallbackFullName: String,
        fallbackEmail: String,
        fallbackAvatarUrl: String
    ) {
        try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val baseUsername = fallbackEmail.substringBefore("@")
                    .ifBlank { fallbackFullName }
                    .lowercase()
                    .replace(Regex("[^a-z0-9._]"), "")
                    .ifBlank { "member_${uid.take(6)}" }
                val payload = hashMapOf<String, Any>(
                    "uid" to uid,
                    "fullName" to fallbackFullName.ifBlank { "Vesper Member" },
                    "username" to baseUsername,
                    "email" to fallbackEmail,
                    "avatarUrl" to fallbackAvatarUrl,
                    "bio" to "",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload, SetOptions.merge()).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
        }
    }

    suspend fun updateUserProfile(
        uid: String,
        fullName: String,
        username: String,
        bio: String,
        avatarUrl: String?
    ): Result<Unit> = try {
        val currentUid = requireUid()
        check(currentUid == uid) { "Cannot edit another user's profile." }
        val cleanName = fullName.trim()
        require(cleanName.isNotBlank()) { "Full name cannot be empty." }

        val cleanUsername = username.trim()
            .removePrefix("@")
            .lowercase()
            .replace(Regex("[^a-z0-9._]"), "")
            .ifBlank {
                cleanName.lowercase().replace(Regex("[^a-z0-9._]"), "")
                    .ifBlank { "member_${uid.take(6)}" }
            }

        val updates = mutableMapOf<String, Any>(
            "uid" to uid,
            "fullName" to cleanName,
            "username" to cleanUsername,
            "bio" to bio.trim(),
            "email" to (auth.currentUser?.email.orEmpty())
        )
        if (!avatarUrl.isNullOrBlank()) {
            updates["avatarUrl"] = avatarUrl
        }
        db.collection("users").document(uid).set(updates, SetOptions.merge()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    fun observeActiveStories(): Flow<List<StoryItem>> =
        db.collection("stories")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                val nowMillis = System.currentTimeMillis()
                snapshot.toObjects(
                    StoryItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).filter { story ->
                    val exp = story.expiresAt?.toDate()?.time
                    exp == null || exp > nowMillis
                }
            }

    suspend fun publishStory(
        user: UserProfile,
        mediaUrl: String,
        mediaType: String,
        caption: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val nowMillis = System.currentTimeMillis()
        val expiresAt = Timestamp(Date(nowMillis + 24L * 60L * 60L * 1000L))
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "username" to user.username.ifBlank { "member" },
            "userFullName" to user.fullName.ifBlank { "Vesper Member" },
            "userAvatarUrl" to user.avatarUrl,
            "mediaUrl" to mediaUrl,
            "mediaType" to mediaType,
            "caption" to caption.trim(),
            "expiresAt" to expiresAt,
            "createdAt" to FieldValue.serverTimestamp(),
            "viewerIds" to emptyList<String>()
        )
        db.collection("stories").add(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "stories")
        Result.failure(e)
    }

    suspend fun markStoryViewed(storyId: String): Result<Unit> = try {
        val uid = requireUid()
        db.collection("stories").document(storyId)
            .update("viewerIds", FieldValue.arrayUnion(uid))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "stories/$storyId")
        Result.failure(e)
    }

    fun observePosts(): Flow<List<PostItem>> =
        db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PostItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeUserPosts(userId: String): Flow<List<PostItem>> =
        db.collection("posts")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PostItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun publishPost(
        user: UserProfile,
        mediaUrl: String,
        mediaType: String,
        isReel: Boolean,
        caption: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "username" to user.username.ifBlank { "member" },
            "userFullName" to user.fullName.ifBlank { "Vesper Member" },
            "userAvatarUrl" to user.avatarUrl,
            "mediaUrl" to mediaUrl,
            "mediaType" to mediaType,
            "reel" to isReel,
            "caption" to caption.trim(),
            "likedBy" to emptyList<String>(),
            "likesCount" to 0L,
            "commentsCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("posts").add(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "posts")
        Result.failure(e)
    }

    suspend fun deletePost(postId: String): Result<Unit> = try {
        val uid = requireUid()
        val ref = db.collection("posts").document(postId)
        val snap = ref.get().await()
        val ownerId = snap.getString("userId").orEmpty()
        check(ownerId == uid) { "You can only delete your own creations." }
        ref.delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun togglePostLike(postId: String, forceLike: Boolean? = null): Result<Unit> = try {
        val uid = requireUid()
        val postRef = db.collection("posts").document(postId)
        db.runTransaction { tx ->
            val snap = tx.get(postRef)
            val likedBy = (snap.get("likedBy") as? List<*>)?.filterIsInstance<String>().orEmpty()
            val currentlyLiked = likedBy.contains(uid)
            val shouldLike = forceLike ?: !currentlyLiked
            if (shouldLike && !currentlyLiked) {
                val updatedList = likedBy + uid
                tx.update(postRef, mapOf(
                    "likedBy" to updatedList,
                    "likesCount" to updatedList.size.toLong()
                ))
            } else if (!shouldLike && currentlyLiked) {
                val updatedList = likedBy.filterNot { it == uid }
                tx.update(postRef, mapOf(
                    "likedBy" to updatedList,
                    "likesCount" to updatedList.size.toLong()
                ))
            }
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }

    fun observeComments(postId: String): Flow<List<CommentItem>> =
        db.collection("posts").document(postId)
            .collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CommentItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun addComment(postId: String, user: UserProfile, text: String): Result<Unit> = try {
        val uid = requireUid()
        val trimmed = text.trim()
        require(trimmed.isNotEmpty()) { "Comment cannot be empty." }
        val postRef = db.collection("posts").document(postId)
        val commentRef = postRef.collection("comments").document()
        val batch = db.batch()
        batch.set(
            commentRef,
            hashMapOf<String, Any>(
                "postId" to postId,
                "userId" to uid,
                "username" to user.username.ifBlank { "member" },
                "userAvatarUrl" to user.avatarUrl,
                "text" to trimmed,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(postRef, "commentsCount", FieldValue.increment(1L))
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "posts/$postId/comments")
        Result.failure(e)
    }

    fun observeProducts(): Flow<List<ProductItem>> =
        db.collection("products")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ProductItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun publishProduct(
        user: UserProfile,
        title: String,
        description: String,
        price: Double,
        category: String,
        mediaUrl: String,
        mediaType: String
    ): Result<Unit> = try {
        val uid = requireUid()
        require(title.isNotBlank()) { "Product title is required." }
        require(price > 0.0) { "Price must be greater than zero." }
        val payload = hashMapOf<String, Any>(
            "sellerId" to uid,
            "sellerUsername" to user.username.ifBlank { "atelier" },
            "title" to title.trim(),
            "description" to description.trim(),
            "price" to price,
            "category" to category.trim().ifBlank { "Atelier" },
            "mediaUrl" to mediaUrl,
            "mediaType" to mediaType,
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("products").add(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "products")
        Result.failure(e)
    }

    fun observeUserOrders(userId: String): Flow<List<OrderRecord>> =
        db.collection("orders")
            .whereEqualTo("buyerId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    OrderRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun placeOrder(
        user: UserProfile,
        shippingAddress: String,
        cartItems: List<CartEntry>
    ): Result<String> = try {
        val uid = requireUid()
        require(cartItems.isNotEmpty()) { "Your shopping bag is empty." }
        require(shippingAddress.isNotBlank()) { "Shipping address is required." }

        val total = cartItems.sumOf { it.product.price * it.quantity }
        val summaryList = cartItems.map { "${it.quantity}× ${it.product.title} ($${"%.2f".format(it.product.price)})" }
        val itemsPayload = cartItems.map { entry ->
            hashMapOf<String, Any>(
                "productId" to entry.product.id,
                "title" to entry.product.title,
                "price" to entry.product.price,
                "quantity" to entry.quantity,
                "mediaUrl" to entry.product.mediaUrl
            )
        }
        val orderRef = db.collection("orders").document()
        val payload = hashMapOf<String, Any>(
            "buyerId" to uid,
            "buyerName" to user.fullName.ifBlank { user.username },
            "buyerEmail" to user.email,
            "shippingAddress" to shippingAddress.trim(),
            "totalAmount" to total,
            "status" to "Confirmed",
            "itemsSummary" to summaryList,
            "items" to itemsPayload,
            "createdAt" to FieldValue.serverTimestamp()
        )
        orderRef.set(payload).await()
        Result.success(orderRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "orders")
        Result.failure(e)
    }

    fun observeGroups(): Flow<List<GroupRoom>> =
        db.collection("groups")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    GroupRoom::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun createGroup(
        user: UserProfile,
        name: String,
        topic: String
    ): Result<String> = try {
        val uid = requireUid()
        val cleanName = name.trim()
        require(cleanName.isNotBlank()) { "Group name is required." }
        val ref = db.collection("groups").document()
        val payload = hashMapOf<String, Any>(
            "name" to cleanName,
            "topic" to topic.trim().ifBlank { "Live Voice & Salon Chat" },
            "creatorId" to uid,
            "creatorUsername" to user.username.ifBlank { "member" },
            "memberCount" to 1L,
            "lastMessagePreview" to "Group created by @${user.username.ifBlank { "member" }}",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        ref.set(payload).await()
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "groups")
        Result.failure(e)
    }

    fun observeGroupMessages(groupId: String): Flow<List<GroupMessage>> =
        db.collection("groups").document(groupId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    GroupMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun sendGroupMessage(
        groupId: String,
        user: UserProfile,
        text: String,
        audioUrl: String = "",
        audioDurationSec: Int = 0
    ): Result<Unit> = try {
        val uid = requireUid()
        val cleanText = text.trim()
        require(cleanText.isNotBlank() || audioUrl.isNotBlank()) {
            "Enter a message or record a voice note."
        }
        val groupRef = db.collection("groups").document(groupId)
        val msgRef = groupRef.collection("messages").document()
        val batch = db.batch()
        batch.set(
            msgRef,
            hashMapOf<String, Any>(
                "groupId" to groupId,
                "senderId" to uid,
                "senderName" to user.fullName.ifBlank { user.username },
                "senderUsername" to user.username.ifBlank { "member" },
                "senderAvatarUrl" to user.avatarUrl,
                "text" to cleanText,
                "audioUrl" to audioUrl,
                "audioDurationSec" to audioDurationSec,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        val preview = if (audioUrl.isNotBlank()) {
            "@${user.username.ifBlank { "member" }} sent a voice note (${audioDurationSec}s)"
        } else {
            "@${user.username.ifBlank { "member" }}: $cleanText"
        }
        batch.update(
            groupRef,
            mapOf(
                "lastMessagePreview" to preview,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "groups/$groupId/messages")
        Result.failure(e)
    }
}
