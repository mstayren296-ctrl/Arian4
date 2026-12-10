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

    fun observeAllCreators(limit: Int = 80): Flow<List<UserProfile>> =
        db.collection("users")
            .limit(limit.toLong())
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.resolvedFollowersCount }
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

    suspend fun getUsersByIds(uids: List<String>): List<UserProfile> {
        val cleanIds = uids.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return emptyList()
        return cleanIds.mapNotNull { id -> getUserProfileOnce(id) }
    }

    suspend fun saveUserProfile(
        uid: String,
        fullName: String,
        username: String,
        email: String,
        avatarUrl: String = "",
        profilePicFileId: String = ""
    ): Result<Unit> = try {
        val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9._]"), "")
            .ifBlank { "member_${uid.take(6)}" }
        val resolvedPicId = profilePicFileId.ifBlank {
            TelegramMediaRefs.extractFileId(avatarUrl).orEmpty()
        }
        val payload = hashMapOf<String, Any>(
            "uid" to uid,
            "fullName" to fullName.trim().ifBlank { "Vesper Member" },
            "username" to cleanUsername,
            "email" to email.trim(),
            "profile_pic_file_id" to resolvedPicId,
            "avatarUrl" to avatarUrl.trim(),
            "bio" to "",
            "followersCount" to 0L,
            "followingCount" to 0L,
            "watchTimeMinutes" to 0L,
            "totalViews" to 0L,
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
                    "profile_pic_file_id" to TelegramMediaRefs.extractFileId(fallbackAvatarUrl).orEmpty(),
                    "avatarUrl" to fallbackAvatarUrl,
                    "bio" to "",
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "watchTimeMinutes" to 0L,
                    "totalViews" to 0L,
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
        profilePicFileId: String?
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
        if (!profilePicFileId.isNullOrBlank()) {
            updates["profile_pic_file_id"] = profilePicFileId
            updates["avatarUrl"] = TelegramMediaRefs.toStorageRef(profilePicFileId)
        }
        db.collection("users").document(uid).set(updates, SetOptions.merge()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    fun observeFollowing(uid: String): Flow<List<String>> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snapshot ->
                val profile = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                profile?.following.orEmpty()
            }

    suspend fun toggleFollowUser(currentUid: String, targetUserId: String): Result<Boolean> = try {
        if (currentUid.isBlank() || targetUserId.isBlank() || currentUid == targetUserId) {
            Result.success(false)
        } else {
            val userRef = db.collection("users").document(currentUid)
            val targetRef = db.collection("users").document(targetUserId)

            val currentUserSnap = userRef.get().await()
            val currentFollowing = (currentUserSnap.get("following") as? List<*>)
                ?.mapNotNull { it?.toString() }.orEmpty()

            val isAlreadyFollowing = currentFollowing.contains(targetUserId)
            if (isAlreadyFollowing) {
                userRef.set(
                    mapOf(
                        "following" to FieldValue.arrayRemove(targetUserId),
                        "followingCount" to FieldValue.increment(-1)
                    ),
                    SetOptions.merge()
                ).await()
                targetRef.set(
                    mapOf(
                        "followers" to FieldValue.arrayRemove(currentUid),
                        "followersCount" to FieldValue.increment(-1)
                    ),
                    SetOptions.merge()
                ).await()
                Result.success(false)
            } else {
                userRef.set(
                    mapOf(
                        "following" to FieldValue.arrayUnion(targetUserId),
                        "followingCount" to FieldValue.increment(1)
                    ),
                    SetOptions.merge()
                ).await()
                targetRef.set(
                    mapOf(
                        "followers" to FieldValue.arrayUnion(currentUid),
                        "followersCount" to FieldValue.increment(1)
                    ),
                    SetOptions.merge()
                ).await()
                Result.success(true)
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$currentUid/following")
        Result.failure(e)
    }

    fun observeActiveStories(): Flow<List<StoryItem>> =
        db.collection("stories")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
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
        telegramMediaFileId: String,
        mediaType: String,
        caption: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val nowMillis = System.currentTimeMillis()
        val expiresAt = Timestamp(Date(nowMillis + 24L * 60L * 60L * 1000L))
        val storageRef = TelegramMediaRefs.toStorageRef(telegramMediaFileId)
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "username" to user.username.ifBlank { "member" },
            "userFullName" to user.fullName.ifBlank { "Vesper Member" },
            "userAvatarUrl" to user.resolvedAvatarRef,
            "telegram_media_file_id" to telegramMediaFileId,
            "mediaUrl" to storageRef,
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

    /**
     * Real-time stream of feed posts across all users so new uploads appear automatically
     * on other accounts without requiring re-login.
     */
    fun observeFeedPosts(limit: Int = 40): Flow<List<PostItem>> =
        db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .snapshots()
            .map { snapshot ->
                val uid = auth.currentUser?.uid.orEmpty()
                snapshot.toObjects(
                    PostItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).filter { it.isVisibleTo(uid) }
            }

    suspend fun fetchPostsPage(
        pageSize: Int = FEED_PAGE_SIZE,
        startAfterDoc: DocumentSnapshot? = null
    ): Result<PagedPostsResult> = try {
        val uid = auth.currentUser?.uid.orEmpty()
        var query = db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(pageSize.toLong())
        if (startAfterDoc != null) {
            query = query.startAfter(startAfterDoc)
        }
        val snapshot = query.get().await()
        val posts = snapshot.toObjects(
            PostItem::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ).filter { it.isVisibleTo(uid) }
        val lastDoc = snapshot.documents.lastOrNull()
        Result.success(
            PagedPostsResult(
                posts = posts,
                lastVisibleSnapshot = lastDoc,
                hasMore = snapshot.documents.size >= pageSize
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "posts")
        Result.failure(e)
    }

    fun observeUserPosts(userId: String): Flow<List<PostItem>> =
        db.collection("posts")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                val uid = auth.currentUser?.uid.orEmpty()
                snapshot.toObjects(
                    PostItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                    .filter { it.isVisibleTo(uid) }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun publishPost(
        user: UserProfile,
        telegramMediaFileId: String,
        telegramThumbFileId: String,
        telegramCommentMessageId: Long,
        mediaType: String,
        isReel: Boolean,
        title: String,
        caption: String,
        category: String = "General",
        visibility: String = "Public",
        durationSec: Int = 0,
        aspectRatio: Float = 16f / 9f
    ): Result<PostItem> = try {
        val uid = requireUid()
        val docRef = db.collection("posts").document()
        val storageRef = TelegramMediaRefs.toStorageRef(telegramMediaFileId)
        val cleanTitle = title.trim()
        val cleanCaption = caption.trim()
        val payload = hashMapOf<String, Any>(
            "post_id" to docRef.id,
            "userId" to uid,
            "author_id" to uid,
            "username" to user.username.ifBlank { "member" },
            "userFullName" to user.fullName.ifBlank { "Vesper Member" },
            "userAvatarUrl" to user.resolvedAvatarRef,
            "telegram_media_file_id" to telegramMediaFileId,
            "telegram_thumb_file_id" to telegramThumbFileId,
            "telegram_comment_message_id" to telegramCommentMessageId,
            "mediaUrl" to storageRef,
            "mediaType" to mediaType,
            "media_type" to mediaType,
            "reel" to isReel,
            "title" to cleanTitle,
            "caption" to cleanCaption,
            "category" to category.ifBlank { "General" },
            "visibility" to visibility.ifBlank { "Public" },
            "durationSec" to durationSec,
            "aspectRatio" to aspectRatio,
            "viewsCount" to 0L,
            "watchTimeMinutes" to 0L,
            "likedBy" to emptyList<String>(),
            "dislikedBy" to emptyList<String>(),
            "likesCount" to 0L,
            "dislikesCount" to 0L,
            "commentsCount" to 0L,
            "timestamp" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
        val createdPost = PostItem(
            id = docRef.id,
            postIdField = docRef.id,
            userId = uid,
            authorIdField = uid,
            username = user.username.ifBlank { "member" },
            userFullName = user.fullName.ifBlank { "Vesper Member" },
            userAvatarUrl = user.resolvedAvatarRef,
            telegramMediaFileId = telegramMediaFileId,
            telegramThumbFileId = telegramThumbFileId,
            telegramCommentMessageId = telegramCommentMessageId,
            mediaUrl = storageRef,
            mediaType = mediaType,
            mediaTypeField = mediaType,
            isReel = isReel,
            title = cleanTitle,
            caption = cleanCaption,
            category = category.ifBlank { "General" },
            visibility = visibility.ifBlank { "Public" },
            durationSec = durationSec,
            aspectRatio = aspectRatio
        )
        Result.success(createdPost)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "posts")
        Result.failure(e)
    }

    suspend fun attachCommentThreadMessageId(postId: String, messageId: Long): Result<Unit> = try {
        requireUid()
        db.collection("posts").document(postId)
            .update("telegram_comment_message_id", messageId)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun incrementPostCommentCount(postId: String, exactCount: Long? = null): Result<Unit> = try {
        requireUid()
        val postRef = db.collection("posts").document(postId)
        if (exactCount != null) {
            postRef.update("commentsCount", exactCount).await()
        } else {
            postRef.update("commentsCount", FieldValue.increment(1L)).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun recordViewAndWatchTime(
        postId: String,
        authorId: String,
        incrementViews: Boolean,
        watchTimeMinutesDelta: Long
    ) {
        if (postId.isBlank()) return
        try {
            val postUpdates = mutableMapOf<String, Any>()
            if (incrementViews) postUpdates["viewsCount"] = FieldValue.increment(1L)
            if (watchTimeMinutesDelta > 0L) {
                postUpdates["watchTimeMinutes"] = FieldValue.increment(watchTimeMinutesDelta)
            }
            if (postUpdates.isNotEmpty()) {
                db.collection("posts").document(postId).set(postUpdates, SetOptions.merge()).await()
            }
            if (authorId.isNotBlank()) {
                val userUpdates = mutableMapOf<String, Any>()
                if (incrementViews) userUpdates["totalViews"] = FieldValue.increment(1L)
                if (watchTimeMinutesDelta > 0L) {
                    userUpdates["watchTimeMinutes"] = FieldValue.increment(watchTimeMinutesDelta)
                }
                if (userUpdates.isNotEmpty()) {
                    db.collection("users").document(authorId).set(userUpdates, SetOptions.merge()).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal analytics update
        }
    }

    suspend fun getPostOnce(postId: String): PostItem? = try {
        db.collection("posts").document(postId).get().await()
            .toObject(PostItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "posts/$postId")
        null
    }

    suspend fun deletePost(postId: String): Result<Unit> = try {
        val uid = requireUid()
        val ref = db.collection("posts").document(postId)
        val snap = ref.get().await()
        if (snap.exists()) {
            val ownerId = snap.getString("userId").orEmpty()
                .ifBlank { snap.getString("author_id").orEmpty() }
            check(ownerId == uid || ownerId.isBlank()) { "You can only delete your own creations." }
            ref.delete().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun togglePostLike(
        postId: String,
        shouldLike: Boolean,
        currentlyDisliked: Boolean = false
    ): Result<Unit> = try {
        val uid = requireUid()
        val postRef = db.collection("posts").document(postId)
        val updates = mutableMapOf<String, Any>(
            "likedBy" to if (shouldLike) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
            "likesCount" to FieldValue.increment(if (shouldLike) 1L else -1L)
        )
        if (shouldLike && currentlyDisliked) {
            updates["dislikedBy"] = FieldValue.arrayRemove(uid)
            updates["dislikesCount"] = FieldValue.increment(-1L)
        }
        postRef.set(updates, SetOptions.merge()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun togglePostDislike(
        postId: String,
        shouldDislike: Boolean,
        currentlyLiked: Boolean = false
    ): Result<Unit> = try {
        val uid = requireUid()
        val postRef = db.collection("posts").document(postId)
        val updates = mutableMapOf<String, Any>(
            "dislikedBy" to if (shouldDislike) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
            "dislikesCount" to FieldValue.increment(if (shouldDislike) 1L else -1L)
        )
        if (shouldDislike && currentlyLiked) {
            updates["likedBy"] = FieldValue.arrayRemove(uid)
            updates["likesCount"] = FieldValue.increment(-1L)
        }
        postRef.set(updates, SetOptions.merge()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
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
        telegramMediaFileId: String,
        telegramThumbFileId: String,
        mediaType: String
    ): Result<Unit> = try {
        val uid = requireUid()
        require(title.isNotBlank()) { "Product title is required." }
        require(price > 0.0) { "Price must be greater than zero." }
        val storageRef = TelegramMediaRefs.toStorageRef(telegramMediaFileId)
        val payload = hashMapOf<String, Any>(
            "sellerId" to uid,
            "sellerUsername" to user.username.ifBlank { "atelier" },
            "title" to title.trim(),
            "description" to description.trim(),
            "price" to price,
            "category" to category.trim().ifBlank { "Atelier" },
            "telegram_media_file_id" to telegramMediaFileId,
            "telegram_thumb_file_id" to telegramThumbFileId,
            "mediaUrl" to storageRef,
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
                "mediaUrl" to entry.product.resolvedMediaRef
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

    fun newGroupId(): String = db.collection("groups").document().id

    suspend fun fetchGroupsOnce(): Result<List<GroupRoom>> = try {
        val snapshot = db.collection("groups")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .get()
            .await()
        Result.success(
            snapshot.toObjects(
                GroupRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "groups")
        Result.failure(e)
    }

    suspend fun createGroup(
        user: UserProfile,
        name: String,
        topic: String,
        preallocatedId: String? = null
    ): Result<String> = try {
        val uid = requireUid()
        val cleanName = name.trim()
        require(cleanName.isNotBlank()) { "Group name is required." }
        val ref = if (!preallocatedId.isNullOrBlank()) {
            db.collection("groups").document(preallocatedId)
        } else {
            db.collection("groups").document()
        }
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
        mediaUrl: String = "",
        mediaType: String = "",
        audioUrl: String = "",
        audioDurationSec: Int = 0
    ): Result<Unit> = try {
        val uid = requireUid()
        val cleanText = text.trim()
        require(cleanText.isNotBlank() || audioUrl.isNotBlank() || mediaUrl.isNotBlank()) {
            "Enter a message, pick media, or record a voice note."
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
                "senderAvatarUrl" to user.resolvedAvatarRef,
                "text" to cleanText,
                "mediaUrl" to mediaUrl,
                "mediaType" to mediaType,
                "audioUrl" to audioUrl,
                "audioDurationSec" to audioDurationSec,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        val preview = when {
            audioUrl.isNotBlank() -> "@${user.username.ifBlank { "member" }} sent a voice note (${audioDurationSec}s)"
            mediaUrl.isNotBlank() -> "@${user.username.ifBlank { "member" }} sent a ${mediaType.ifBlank { "media" }}"
            else -> "@${user.username.ifBlank { "member" }}: $cleanText"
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

    suspend fun deleteGroupMessage(
        groupId: String,
        messageId: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val groupRef = db.collection("groups").document(groupId)
        val msgRef = groupRef.collection("messages").document(messageId)
        val msgSnap = msgRef.get().await()
        if (msgSnap.exists()) {
            val senderId = msgSnap.getString("senderId").orEmpty()
            val groupSnap = groupRef.get().await()
            val creatorId = groupSnap.getString("creatorId").orEmpty()
            check(senderId == uid || creatorId == uid || senderId.isBlank()) {
                "You can only delete your own messages."
            }
            msgRef.delete().await()
            runCatching {
                groupRef.set(
                    mapOf(
                        "lastMessagePreview" to "Message deleted",
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "groups/$groupId/messages/$messageId")
        Result.failure(e)
    }

    companion object {
        const val FEED_PAGE_SIZE = 15
    }
}
