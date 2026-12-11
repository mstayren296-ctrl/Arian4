package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VesperRepository(
    private val db: FirebaseFirestore = FirebaseBootstrap.db,
    private val auth: FirebaseAuth = FirebaseBootstrap.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: error("Authentication required before accessing Vesper cloud data.")

    private fun safeToUser(doc: DocumentSnapshot): UserProfile? {
        if (!doc.exists()) return null
        return runCatching {
            FirestoreMappers.mapToUserProfile(
                doc.id,
                FirestoreMappers.snapshotToMapWithEstimatedTimestamps(doc)
            )
        }.onFailure { err ->
            handleFirestoreError(err, OperationType.GET, "users/${doc.id}")
        }.getOrNull()
    }

    private fun safeToPost(doc: DocumentSnapshot): PostItem? {
        if (!doc.exists()) return null
        return runCatching {
            FirestoreMappers.mapToPostItem(
                doc.id,
                FirestoreMappers.snapshotToMapWithEstimatedTimestamps(doc)
            )
        }.onFailure { err ->
            handleFirestoreError(err, OperationType.GET, "posts/${doc.id}")
        }.getOrNull()
    }

    private fun safeToUsers(snapshot: QuerySnapshot): List<UserProfile> =
        snapshot.documents.mapNotNull { safeToUser(it) }

    private fun safeToPosts(snapshot: QuerySnapshot): List<PostItem> =
        snapshot.documents.mapNotNull { safeToPost(it) }

    private fun safeToGroups(snapshot: QuerySnapshot): List<GroupRoom> =
        snapshot.documents.mapNotNull { doc ->
            runCatching {
                FirestoreMappers.mapToGroupRoom(
                    doc.id,
                    FirestoreMappers.snapshotToMapWithEstimatedTimestamps(doc)
                )
            }.onFailure { err ->
                handleFirestoreError(err, OperationType.GET, "groups/${doc.id}")
            }.getOrNull()
        }

    private fun safeToGroupMessages(snapshot: QuerySnapshot): List<GroupMessage> =
        snapshot.documents.mapNotNull { doc ->
            runCatching {
                FirestoreMappers.mapToGroupMessage(
                    doc.id,
                    FirestoreMappers.snapshotToMapWithEstimatedTimestamps(doc)
                )
            }.onFailure { err ->
                handleFirestoreError(err, OperationType.GET, "groups/messages/${doc.id}")
            }.getOrNull()
        }

    private suspend fun Query.getServerFirst(): QuerySnapshot =
        try {
            get(Source.SERVER).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            get(Source.DEFAULT).await()
        }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snapshot -> safeToUser(snapshot) }

    fun observeAllCreators(limit: Int = 120): Flow<List<UserProfile>> =
        db.collection("users")
            .limit(limit.toLong())
            .snapshots()
            .map { snapshot ->
                safeToUsers(snapshot)
                    .filter { it.resolvedUid.isNotBlank() }
                    .sortedByDescending { it.resolvedFollowersCount }
            }

    suspend fun fetchAllCreatorsOnce(limit: Int = 120): Result<List<UserProfile>> = try {
        val snapshot = db.collection("users")
            .limit(limit.toLong())
            .getServerFirst()
        val list = safeToUsers(snapshot)
            .filter { it.resolvedUid.isNotBlank() }
            .sortedByDescending { it.resolvedFollowersCount }
        Result.success(list)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "users")
        Result.failure(e)
    }

    suspend fun getUserProfileOnce(uid: String): UserProfile? =
        try {
            val snap = try {
                db.collection("users").document(uid).get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                db.collection("users").document(uid).get(Source.DEFAULT).await()
            }
            safeToUser(snap)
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
        val docRef = db.collection("users").document(uid)
        val existingSnap = runCatching { docRef.get().await() }.getOrNull()
        val payload = if (existingSnap != null && existingSnap.exists()) {
            hashMapOf<String, Any>(
                "uid" to uid,
                "fullName" to fullName.trim().ifBlank { existingSnap.getString("fullName") ?: "Vesper Member" },
                "username" to cleanUsername,
                "email" to email.trim().ifBlank { existingSnap.getString("email").orEmpty() }
            ).apply {
                if (resolvedPicId.isNotBlank()) put("profile_pic_file_id", resolvedPicId)
                if (avatarUrl.isNotBlank()) put("avatarUrl", avatarUrl.trim())
            }
        } else {
            hashMapOf<String, Any>(
                "uid" to uid,
                "fullName" to fullName.trim().ifBlank { "Vesper Member" },
                "username" to cleanUsername,
                "email" to email.trim(),
                "profile_pic_file_id" to resolvedPicId,
                "avatarUrl" to avatarUrl.trim(),
                "banner_file_id" to "",
                "bannerUrl" to "",
                "bio" to "",
                "followersCount" to 0L,
                "followingCount" to 0L,
                "watchTimeMinutes" to 0L,
                "totalViews" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
        }
        docRef.set(payload, SetOptions.merge()).await()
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
                    "banner_file_id" to "",
                    "bannerUrl" to "",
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
        profilePicFileId: String?,
        bannerFileId: String? = null
    ): Result<Unit> = try {
        val currentUid = requireUid()
        check(currentUid == uid) { "Cannot edit another user's profile." }
        val cleanName = fullName.trim()
        require(cleanName.isNotBlank()) { "Channel name cannot be empty." }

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
        if (!bannerFileId.isNullOrBlank()) {
            updates["banner_file_id"] = bannerFileId
            updates["bannerUrl"] = TelegramMediaRefs.toStorageRef(bannerFileId)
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
            .map { snapshot -> safeToUser(snapshot)?.following.orEmpty() }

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

    private sealed interface QueryStreamOutcome<out T> {
        data class Data<T>(val items: T) : QueryStreamOutcome<T>
        data class Failed(val error: Throwable) : QueryStreamOutcome<Nothing>
    }

    /**
     * Real-time stream of feed posts across all users so new uploads appear automatically
     * on other accounts, including documents ordered by createdAt, legacy timestamp, or unindexed docs.
     */
    fun observeFeedPosts(limit: Int = 120): Flow<List<PostItem>> {
        val createdAtFlow = db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .snapshots()
            .map<QuerySnapshot, QueryStreamOutcome<List<PostItem>>> { snapshot ->
                QueryStreamOutcome.Data(safeToPosts(snapshot))
            }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, "posts/createdAt")
                emit(QueryStreamOutcome.Failed(err))
            }

        val timestampFlow = db.collection("posts")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .snapshots()
            .map<QuerySnapshot, QueryStreamOutcome<List<PostItem>>> { snapshot ->
                QueryStreamOutcome.Data(safeToPosts(snapshot))
            }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, "posts/timestamp")
                emit(QueryStreamOutcome.Failed(err))
            }

        val fallbackUnorderedFlow = db.collection("posts")
            .limit(limit.toLong())
            .snapshots()
            .map<QuerySnapshot, QueryStreamOutcome<List<PostItem>>> { snapshot ->
                QueryStreamOutcome.Data(safeToPosts(snapshot))
            }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, "posts/unordered")
                emit(QueryStreamOutcome.Failed(err))
            }

        return combine(createdAtFlow, timestampFlow, fallbackUnorderedFlow) { byCreatedAt, byTimestamp, byFallback ->
            val outcomes = listOf(byCreatedAt, byTimestamp, byFallback)
            val successfulLists = outcomes.filterIsInstance<QueryStreamOutcome.Data<List<PostItem>>>()
            if (successfulLists.isEmpty()) {
                val firstErr = outcomes.filterIsInstance<QueryStreamOutcome.Failed>().firstOrNull()?.error
                    ?: IllegalStateException("Unable to load feed from cloud.")
                throw firstErr
            }
            val uid = auth.currentUser?.uid.orEmpty()
            successfulLists
                .flatMap { it.items }
                .filter { it.resolvedPostId.isNotBlank() && it.resolvedMediaRef.isNotBlank() }
                .distinctBy { it.resolvedPostId }
                .filter { it.isVisibleTo(uid) }
                .sortedByDescending { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
        }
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
        val (primaryResult, legacyResult, unorderedResult) = coroutineScope {
            val primaryDeferred = async {
                runCatching {
                    if (startAfterDoc == null) query.getServerFirst() else query.get().await()
                }
            }
            val legacyDeferred = if (startAfterDoc == null) {
                async {
                    runCatching {
                        db.collection("posts")
                            .orderBy("timestamp", Query.Direction.DESCENDING)
                            .limit(pageSize.toLong())
                            .getServerFirst()
                    }
                }
            } else null
            val unorderedDeferred = if (startAfterDoc == null) {
                async {
                    runCatching {
                        db.collection("posts")
                            .limit(120L)
                            .getServerFirst()
                    }
                }
            } else null
            Triple(
                primaryDeferred.await(),
                legacyDeferred?.await(),
                unorderedDeferred?.await()
            )
        }
        val allFailed = primaryResult.isFailure &&
            (legacyResult == null || legacyResult.isFailure) &&
            (unorderedResult == null || unorderedResult.isFailure)
        if (allFailed) {
            val rootErr = primaryResult.exceptionOrNull()
                ?: legacyResult?.exceptionOrNull()
                ?: unorderedResult?.exceptionOrNull()
                ?: IllegalStateException("Unable to fetch posts.")
            if (rootErr is CancellationException) throw rootErr
            handleFirestoreError(rootErr, OperationType.LIST, "posts")
            return Result.failure(rootErr)
        }

        val primarySnap = primaryResult.getOrNull()
        val primaryPosts = primarySnap?.let { safeToPosts(it) }.orEmpty()
        val legacyPosts = legacyResult?.getOrNull()?.let { safeToPosts(it) }.orEmpty()
        val unorderedPosts = unorderedResult?.getOrNull()?.let { safeToPosts(it) }.orEmpty()

        val mergedPosts = (primaryPosts + legacyPosts + unorderedPosts)
            .filter { it.resolvedPostId.isNotBlank() && it.resolvedMediaRef.isNotBlank() }
            .distinctBy { it.resolvedPostId }
            .filter { it.isVisibleTo(uid) }
            .sortedByDescending { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
        val lastDoc = primarySnap?.documents?.lastOrNull()
        Result.success(
            PagedPostsResult(
                posts = mergedPosts,
                lastVisibleSnapshot = lastDoc,
                hasMore = (primarySnap?.documents?.size ?: 0) >= pageSize
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "posts")
        Result.failure(e)
    }

    fun observeUserPosts(userId: String): Flow<List<PostItem>> {
        val byUserIdFlow = db.collection("posts")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot -> safeToPosts(snapshot) }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, "posts/userId=$userId")
                emit(emptyList())
            }

        val byAuthorIdFlow = db.collection("posts")
            .whereEqualTo("author_id", userId)
            .snapshots()
            .map { snapshot -> safeToPosts(snapshot) }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, "posts/author_id=$userId")
                emit(emptyList())
            }

        return combine(byUserIdFlow, byAuthorIdFlow) { byUser, byAuthor ->
            val uid = auth.currentUser?.uid.orEmpty()
            (byUser + byAuthor)
                .filter { it.resolvedPostId.isNotBlank() && it.resolvedMediaRef.isNotBlank() }
                .distinctBy { it.resolvedPostId }
                .filter { it.isVisibleTo(uid) }
                .sortedByDescending { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
        }
    }

    suspend fun fetchUserPostsOnce(userId: String): Result<List<PostItem>> = try {
        if (userId.isBlank()) return Result.success(emptyList())
        val uid = auth.currentUser?.uid.orEmpty()
        val (byUserRes, byAuthorRes) = coroutineScope {
            val d1 = async {
                runCatching {
                    db.collection("posts").whereEqualTo("userId", userId).getServerFirst()
                }
            }
            val d2 = async {
                runCatching {
                    db.collection("posts").whereEqualTo("author_id", userId).getServerFirst()
                }
            }
            d1.await() to d2.await()
        }
        val byUser = byUserRes.getOrNull()?.let { safeToPosts(it) }.orEmpty()
        val byAuthor = byAuthorRes.getOrNull()?.let { safeToPosts(it) }.orEmpty()
        val merged = (byUser + byAuthor)
            .filter { it.resolvedPostId.isNotBlank() && it.resolvedMediaRef.isNotBlank() }
            .distinctBy { it.resolvedPostId }
            .filter { it.isVisibleTo(uid) }
            .sortedByDescending { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
        Result.success(merged)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "posts/user/$userId")
        Result.failure(e)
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
        val nowTs = Timestamp.now()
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
        runCatching {
            val rtdbRef = FirebaseBootstrap.rtdb.getReference("posts").push()
            val rtdbPayload = mapOf<String, Any>(
                "postId" to docRef.id,
                "title" to cleanTitle,
                "caption" to cleanCaption,
                "userId" to uid,
                "author_id" to uid,
                "username" to user.username.ifBlank { "member" },
                "userFullName" to user.fullName.ifBlank { "Vesper Member" },
                "userAvatarUrl" to user.resolvedAvatarRef,
                "telegramMediaFileId" to telegramMediaFileId,
                "telegramThumbFileId" to telegramThumbFileId,
                "telegramMessageId" to telegramCommentMessageId,
                "mediaUrl" to storageRef,
                "mediaType" to mediaType,
                "reel" to isReel,
                "timestamp" to System.currentTimeMillis()
            )
            rtdbRef.setValue(rtdbPayload)
        }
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
            aspectRatio = aspectRatio,
            createdAt = nowTs,
            timestamp = nowTs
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
        val snap = try {
            db.collection("posts").document(postId).get(Source.SERVER).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            db.collection("posts").document(postId).get(Source.DEFAULT).await()
        }
        safeToPost(snap)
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

    fun observeGroups(): Flow<List<GroupRoom>> =
        db.collection("groups")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot -> safeToGroups(snapshot) }

    fun newGroupId(): String = db.collection("groups").document().id

    suspend fun fetchGroupsOnce(): Result<List<GroupRoom>> = try {
        val snapshot = db.collection("groups")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .get()
            .await()
        Result.success(safeToGroups(snapshot))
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
            "topic" to topic.trim().ifBlank { "Community Lounge & Voice" },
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
            .map { snapshot -> safeToGroupMessages(snapshot) }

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

    suspend fun deleteGroup(groupId: String): Result<Unit> = try {
        val uid = requireUid()
        val groupRef = db.collection("groups").document(groupId)
        val snap = groupRef.get().await()
        if (snap.exists()) {
            val creatorId = snap.getString("creatorId").orEmpty()
            check(creatorId == uid || creatorId.isBlank()) { "You can only delete groups you created." }
            runCatching {
                val msgSnaps = groupRef.collection("messages").limit(200).get().await()
                if (!msgSnaps.isEmpty) {
                    val batch = db.batch()
                    msgSnaps.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            groupRef.delete().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "groups/$groupId")
        Result.failure(e)
    }

    companion object {
        const val FEED_PAGE_SIZE = 40
    }
}
