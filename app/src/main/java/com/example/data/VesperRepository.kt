package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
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
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class VesperRepository(
    private val db: FirebaseFirestore = FirebaseBootstrap.db,
    private val auth: FirebaseAuth = FirebaseBootstrap.auth,
    private val rtdb: FirebaseDatabase = FirebaseBootstrap.rtdb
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
            try {
                get(Source.CACHE).await()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                get(Source.DEFAULT).await()
            }
        }

    private fun DataSnapshot.toStringAnyMap(): Map<String, Any?>? {
        val raw = value as? Map<*, *> ?: return null
        val out = HashMap<String, Any?>(raw.size)
        raw.forEach { (k, v) ->
            val keyStr = k?.toString() ?: return@forEach
            out[keyStr] = v
        }
        return out
    }

    private fun safeRtdbUser(snap: DataSnapshot): UserProfile? {
        val map = snap.toStringAnyMap() ?: return null
        val key = snap.key.orEmpty()
        return runCatching { FirestoreMappers.mapToUserProfile(key, map) }.getOrNull()
    }

    private fun safeRtdbPost(snap: DataSnapshot): PostItem? {
        val map = snap.toStringAnyMap() ?: return null
        val key = snap.key.orEmpty()
        return runCatching { FirestoreMappers.mapToPostItem(key, map) }.getOrNull()
    }

    private fun observeRtdbUsers(): Flow<List<UserProfile>> = callbackFlow {
        val ref = rtdb.getReference("users")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { safeRtdbUser(it) }
                    .filter { it.resolvedUid.isNotBlank() }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                // Non-fatal; allow fallback streams
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    private fun observeRtdbUser(uid: String): Flow<UserProfile?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            awaitClose {}
            return@callbackFlow
        }
        val ref = rtdb.getReference("users").child(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(safeRtdbUser(snapshot))
            }

            override fun onCancelled(error: DatabaseError) {
                // Non-fatal
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    private fun observeRtdbPosts(): Flow<List<PostItem>> = callbackFlow {
        val ref = rtdb.getReference("posts")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { safeRtdbPost(it) }
                    .filter { it.resolvedPostId.isNotBlank() && (it.resolvedMediaRef.isNotBlank() || it.isBannerPost) }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                // Non-fatal
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    private fun safeRtdbGroup(snap: DataSnapshot): GroupRoom? {
        val map = snap.toStringAnyMap() ?: return null
        val key = snap.key.orEmpty()
        return runCatching { FirestoreMappers.mapToGroupRoom(key, map) }.getOrNull()
    }

    private fun safeRtdbGroupMessage(snap: DataSnapshot): GroupMessage? {
        val map = snap.toStringAnyMap() ?: return null
        val key = snap.key.orEmpty()
        return runCatching { FirestoreMappers.mapToGroupMessage(key, map) }.getOrNull()
    }

    private fun observeRtdbGroups(): Flow<List<GroupRoom>> = callbackFlow {
        val ref = rtdb.getReference("groups")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { safeRtdbGroup(it) }
                    .filter { it.id.isNotBlank() && it.name.isNotBlank() }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                // Non-fatal
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    private fun observeRtdbGroupMessages(groupId: String): Flow<List<GroupMessage>> = callbackFlow {
        if (groupId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val ref = rtdb.getReference("groupMessages").child(groupId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { safeRtdbGroupMessage(it) }
                    .filter { it.id.isNotBlank() }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                // Non-fatal
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    private fun observeWipedAtMillis(): Flow<Long> = callbackFlow {
        val ref = rtdb.getReference("system/wipedAtMillis")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val value = (snapshot.value as? Number)?.toLong() ?: 0L
                trySend(value)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(0L)
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    private suspend fun getWipedAtMillisOnce(): Long =
        runCatching {
            (rtdb.getReference("system/wipedAtMillis").get().await().value as? Number)?.toLong() ?: 0L
        }.getOrDefault(0L)

    private fun isDisabledSocialChannelPost(post: PostItem): Boolean =
        post.resolvedAuthorId.equals("channel_scoalmediya", ignoreCase = true) ||
            post.username.equals("scoalmediya", ignoreCase = true) ||
            post.userFullName.equals("Scoal Mediya", ignoreCase = true)

    private fun mergeUserProfiles(primary: UserProfile?, secondary: UserProfile?): UserProfile? {
        if (primary == null) return secondary
        if (secondary == null) return primary
        val usePrimaryStats = primary.statsUpdatedAtMillis >= secondary.statsUpdatedAtMillis
        val statsWinner = if (usePrimaryStats) primary else secondary
        val statsOther = if (usePrimaryStats) secondary else primary
        return primary.copy(
            fullName = statsWinner.fullName.ifBlank { statsOther.fullName },
            username = statsWinner.username.ifBlank { statsOther.username },
            email = primary.email.ifBlank { secondary.email },
            profilePicFileId = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.profilePicFileId else primary.profilePicFileId.ifBlank { secondary.profilePicFileId },
            avatarUrl = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.avatarUrl else primary.avatarUrl.ifBlank { secondary.avatarUrl },
            bannerFileId = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.bannerFileId else primary.bannerFileId.ifBlank { secondary.bannerFileId },
            bannerUrl = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.bannerUrl else primary.bannerUrl.ifBlank { secondary.bannerUrl },
            bio = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.bio else primary.bio.ifBlank { secondary.bio },
            followersCount = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.followersCount else maxOf(primary.followersCount, secondary.followersCount),
            followingCount = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.followingCount else maxOf(primary.followingCount, secondary.followingCount),
            followers = (primary.followers + secondary.followers).distinct(),
            following = (primary.following + secondary.following).distinct(),
            watchTimeMinutes = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.watchTimeMinutes else maxOf(primary.watchTimeMinutes, secondary.watchTimeMinutes),
            totalViews = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.totalViews else maxOf(primary.totalViews, secondary.totalViews),
            totalLikesReceived = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.totalLikesReceived else maxOf(primary.totalLikesReceived, secondary.totalLikesReceived),
            isVerified = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.isVerified else (primary.isVerified || secondary.isVerified),
            isBanned = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.isBanned else (primary.isBanned || secondary.isBanned),
            banReason = statsWinner.banReason.ifBlank { statsOther.banReason },
            bannedAtMillis = maxOf(primary.bannedAtMillis, secondary.bannedAtMillis),
            isShadowBanned = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.isShadowBanned else (primary.isShadowBanned || secondary.isShadowBanned),
            isUploadBlocked = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.isUploadBlocked else (primary.isUploadBlocked || secondary.isUploadBlocked),
            isCommentBlocked = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.isCommentBlocked else (primary.isCommentBlocked || secondary.isCommentBlocked),
            isCallBlocked = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.isCallBlocked else (primary.isCallBlocked || secondary.isCallBlocked),
            adminNote = statsWinner.adminNote.ifBlank { statsOther.adminNote },
            roleLabel = statsWinner.roleLabel.ifBlank { statsOther.roleLabel },
            followersOverride = if (statsWinner.statsUpdatedAtMillis > 0L) statsWinner.followersOverride else (primary.followersOverride || secondary.followersOverride),
            statsUpdatedAtMillis = maxOf(primary.statsUpdatedAtMillis, secondary.statsUpdatedAtMillis)
        )
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> {
        val firestoreFlow = db.collection("users").document(uid)
            .snapshots()
            .map<DocumentSnapshot, UserProfile?> { snapshot -> safeToUser(snapshot) }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(null)
            }
        return combine(observeRtdbUser(uid), firestoreFlow) { rtdbUser, fsUser ->
            mergeUserProfiles(rtdbUser, fsUser)
        }
    }

    fun observeAllCreators(limit: Int = 120): Flow<List<UserProfile>> {
        val firestoreFlow = db.collection("users")
            .limit(limit.toLong())
            .snapshots()
            .map { snapshot -> safeToUsers(snapshot) }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(emptyList())
            }
        return combine(observeRtdbUsers(), firestoreFlow) { rtdbList, fsList ->
            val fsById = fsList.associateBy { it.resolvedUid }
            val rtdbMerged = rtdbList.map { r -> mergeUserProfiles(r, fsById[r.resolvedUid]) ?: r }
            (rtdbMerged + fsList)
                .filter { it.resolvedUid.isNotBlank() }
                .distinctBy { it.resolvedUid }
                .sortedByDescending { it.resolvedFollowersCount }
        }
    }

    suspend fun fetchAllCreatorsOnce(limit: Int = 120): Result<List<UserProfile>> = try {
        val (rtdbList, fsList) = coroutineScope {
            val rDef = async {
                runCatching {
                    rtdb.getReference("users").get().await().children.mapNotNull { safeRtdbUser(it) }
                }.getOrDefault(emptyList())
            }
            val fDef = async {
                runCatching {
                    val snapshot = db.collection("users").limit(limit.toLong()).getServerFirst()
                    safeToUsers(snapshot)
                }.getOrDefault(emptyList())
            }
            rDef.await() to fDef.await()
        }
        val fsById = fsList.associateBy { it.resolvedUid }
        val rtdbMerged = rtdbList.map { r -> mergeUserProfiles(r, fsById[r.resolvedUid]) ?: r }
        val list = (rtdbMerged + fsList)
            .filter { it.resolvedUid.isNotBlank() }
            .distinctBy { it.resolvedUid }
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
            val (rtdbUser, fsUser) = coroutineScope {
                val rDef = async {
                    runCatching {
                        safeRtdbUser(rtdb.getReference("users").child(uid).get().await())
                    }.getOrNull()
                }
                val fDef = async {
                    val snap = try {
                        db.collection("users").document(uid).get(Source.SERVER).await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        try {
                            db.collection("users").document(uid).get(Source.CACHE).await()
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Exception) {
                            db.collection("users").document(uid).get(Source.DEFAULT).await()
                        }
                    }
                    safeToUser(snap)
                }
                rDef.await() to fDef.await()
            }
            mergeUserProfiles(rtdbUser, fsUser)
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
        val existingRtdb = runCatching { rtdb.getReference("users").child(uid).get().await() }.getOrNull()
        val rtdbMap = existingRtdb?.toStringAnyMap()
        val resolvedExistingName = existingSnap?.getString("fullName")
            ?: (rtdbMap?.get("fullName") as? String)
            ?: "Vesper Member"
        val resolvedExistingEmail = existingSnap?.getString("email")
            ?: (rtdbMap?.get("email") as? String)
            ?: ""

        val isExisting = (existingSnap != null && existingSnap.exists()) || (existingRtdb != null && existingRtdb.exists())
        val targetEmail = email.trim().ifBlank { resolvedExistingEmail }
        val isOfficial = targetEmail.equals(OFFICIAL_ACCOUNT_EMAIL, ignoreCase = true) ||
            targetEmail.startsWith("mstayren", ignoreCase = true) ||
            cleanUsername.equals("hkrflix1", ignoreCase = true) ||
            cleanUsername.equals("hkrflix", ignoreCase = true) ||
            cleanUsername.startsWith("mstayren", ignoreCase = true)
        val existingFollowers = maxOf(
            existingSnap?.getLong("followersCount") ?: 0L,
            (rtdbMap?.get("followersCount") as? Number)?.toLong() ?: 0L
        )
        val fsPayload = if (isExisting) {
            hashMapOf<String, Any>(
                "uid" to uid,
                "fullName" to fullName.trim().ifBlank { resolvedExistingName },
                "username" to cleanUsername,
                "email" to targetEmail
            ).apply {
                if (resolvedPicId.isNotBlank()) put("profile_pic_file_id", resolvedPicId)
                if (avatarUrl.isNotBlank()) put("avatarUrl", avatarUrl.trim())
                if (isOfficial) {
                    put("isVerified", true)
                    if (existingFollowers < OFFICIAL_MINIMUM_FOLLOWERS) {
                        put("followersCount", OFFICIAL_MINIMUM_FOLLOWERS)
                    }
                }
            }
        } else {
            hashMapOf<String, Any>(
                "uid" to uid,
                "fullName" to fullName.trim().ifBlank { "Vesper Member" },
                "username" to cleanUsername,
                "email" to targetEmail,
                "profile_pic_file_id" to resolvedPicId,
                "avatarUrl" to avatarUrl.trim(),
                "banner_file_id" to "",
                "bannerUrl" to "",
                "bio" to "",
                "followersCount" to if (isOfficial) OFFICIAL_MINIMUM_FOLLOWERS else 0L,
                "followingCount" to 0L,
                "watchTimeMinutes" to 0L,
                "totalViews" to 0L,
                "isVerified" to isOfficial,
                "createdAt" to FieldValue.serverTimestamp()
            )
        }
        val rtdbUpdates = HashMap<String, Any>(fsPayload).apply {
            if (!isExisting) put("createdAt", System.currentTimeMillis())
        }
        val rtdbResult = runCatching {
            rtdb.getReference("users").child(uid).updateChildren(rtdbUpdates).await()
        }
        val fsResult = runCatching {
            docRef.set(fsPayload, SetOptions.merge()).await()
        }
        if (rtdbResult.isFailure && fsResult.isFailure) {
            throw (rtdbResult.exceptionOrNull() ?: fsResult.exceptionOrNull()!!)
        }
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
            val rtdbRef = rtdb.getReference("users").child(uid)
            val rtdbSnap = runCatching { rtdbRef.get().await() }.getOrNull()
            val fsSnap = runCatching { docRef.get().await() }.getOrNull()
            val existsAnywhere = (rtdbSnap != null && rtdbSnap.exists()) || (fsSnap != null && fsSnap.exists())
            val isOfficial = fallbackEmail.trim().equals(OFFICIAL_ACCOUNT_EMAIL, ignoreCase = true) ||
                fallbackEmail.trim().startsWith("mstayren", ignoreCase = true)
            if (!existsAnywhere) {
                val baseUsername = fallbackEmail.substringBefore("@")
                    .ifBlank { fallbackFullName }
                    .lowercase()
                    .replace(Regex("[^a-z0-9._]"), "")
                    .ifBlank { "member_${uid.take(6)}" }
                val basePayload = hashMapOf<String, Any>(
                    "uid" to uid,
                    "fullName" to fallbackFullName.ifBlank { "Vesper Member" },
                    "username" to baseUsername,
                    "email" to fallbackEmail,
                    "profile_pic_file_id" to TelegramMediaRefs.extractFileId(fallbackAvatarUrl).orEmpty(),
                    "avatarUrl" to fallbackAvatarUrl,
                    "banner_file_id" to "",
                    "bannerUrl" to "",
                    "bio" to "",
                    "followersCount" to if (isOfficial) OFFICIAL_MINIMUM_FOLLOWERS else 0L,
                    "followingCount" to 0L,
                    "watchTimeMinutes" to 0L,
                    "totalViews" to 0L,
                    "isVerified" to isOfficial
                )
                runCatching {
                    rtdbRef.updateChildren(basePayload + ("createdAt" to System.currentTimeMillis())).await()
                }
                runCatching {
                    docRef.set(basePayload + ("createdAt" to FieldValue.serverTimestamp()), SetOptions.merge()).await()
                }
            } else if (isOfficial) {
                val rtdbUser = rtdbSnap?.let { safeRtdbUser(it) }
                val fsUser = fsSnap?.let { safeToUser(it) }
                val currentCount = maxOf(
                    rtdbUser?.followersCount ?: 0L,
                    fsUser?.followersCount ?: 0L
                )
                val alreadyVerified = (rtdbUser?.isVerified == true) && (fsUser?.isVerified == true)
                val storedEmailOk = (rtdbUser?.email.orEmpty().equals(OFFICIAL_ACCOUNT_EMAIL, ignoreCase = true)) &&
                    (fsUser?.email.orEmpty().equals(OFFICIAL_ACCOUNT_EMAIL, ignoreCase = true))
                if (!alreadyVerified || currentCount < OFFICIAL_MINIMUM_FOLLOWERS || !storedEmailOk) {
                    val officialPatch = hashMapOf<String, Any>(
                        "email" to OFFICIAL_ACCOUNT_EMAIL,
                        "isVerified" to true,
                        "followersCount" to maxOf(currentCount, OFFICIAL_MINIMUM_FOLLOWERS)
                    )
                    runCatching { rtdbRef.updateChildren(officialPatch).await() }
                    runCatching { docRef.set(officialPatch, SetOptions.merge()).await() }
                }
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

        val currentEmail = auth.currentUser?.email.orEmpty().trim()
        val isOfficial = currentEmail.equals(OFFICIAL_ACCOUNT_EMAIL, ignoreCase = true) ||
            currentEmail.startsWith("mstayren", ignoreCase = true) ||
            cleanUsername.equals("hkrflix1", ignoreCase = true) ||
            cleanUsername.equals("hkrflix", ignoreCase = true) ||
            cleanUsername.startsWith("mstayren", ignoreCase = true)
        val updates = mutableMapOf<String, Any>(
            "uid" to uid,
            "fullName" to cleanName,
            "username" to cleanUsername,
            "bio" to bio.trim(),
            "email" to currentEmail
        )
        if (isOfficial) {
            updates["isVerified"] = true
        }
        if (!profilePicFileId.isNullOrBlank()) {
            updates["profile_pic_file_id"] = profilePicFileId
            updates["avatarUrl"] = TelegramMediaRefs.toStorageRef(profilePicFileId)
        }
        if (!bannerFileId.isNullOrBlank()) {
            updates["banner_file_id"] = bannerFileId
            updates["bannerUrl"] = TelegramMediaRefs.toStorageRef(bannerFileId)
        }
        val rtdbRes = runCatching {
            rtdb.getReference("users").child(uid).updateChildren(updates).await()
        }
        val fsRes = runCatching {
            db.collection("users").document(uid).set(updates, SetOptions.merge()).await()
        }
        if (rtdbRes.isFailure && fsRes.isFailure) {
            throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    fun observeFollowing(uid: String): Flow<List<String>> {
        val firestoreFlow = db.collection("users").document(uid)
            .snapshots()
            .map<DocumentSnapshot, List<String>> { snapshot -> safeToUser(snapshot)?.following.orEmpty() }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(emptyList())
            }
        return combine(observeRtdbUser(uid), firestoreFlow) { rtdbUser, fsFollowing ->
            val rtdbFollowing = rtdbUser?.following.orEmpty()
            (rtdbFollowing + fsFollowing).distinct()
        }
    }

    suspend fun toggleFollowUser(currentUid: String, targetUserId: String): Result<Boolean> = try {
        if (currentUid.isBlank() || targetUserId.isBlank() || currentUid == targetUserId) {
            Result.success(false)
        } else {
            val userRef = db.collection("users").document(currentUid)
            val targetRef = db.collection("users").document(targetUserId)

            val (rtdbUserSnap, fsSnap) = coroutineScope {
                val rDef = async {
                    withTimeoutOrNull(4_000L) {
                        runCatching { rtdb.getReference("users").child(currentUid).get().await() }.getOrNull()
                    }
                }
                val fDef = async {
                    withTimeoutOrNull(4_000L) {
                        runCatching { userRef.get().await() }.getOrNull()
                    }
                }
                rDef.await() to fDef.await()
            }
            val rtdbFollowing = rtdbUserSnap?.let { safeRtdbUser(it)?.following }.orEmpty()
            val fsFollowing = (fsSnap?.get("following") as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
            val isAlreadyFollowing = rtdbFollowing.contains(targetUserId) || fsFollowing.contains(targetUserId)

            if (isAlreadyFollowing) {
                val rtdbCurrentUpdates = mapOf<String, Any?>(
                    "following/$targetUserId" to null,
                    "followingCount" to ServerValue.increment(-1L)
                )
                val rtdbTargetUpdates = mapOf<String, Any?>(
                    "followers/$currentUid" to null,
                    "followersCount" to ServerValue.increment(-1L)
                )
                val (r1, f1) = coroutineScope {
                    val rDef = async {
                        val res = runCatching { rtdb.getReference("users").child(currentUid).updateChildren(rtdbCurrentUpdates).await() }
                        runCatching { rtdb.getReference("users").child(targetUserId).updateChildren(rtdbTargetUpdates).await() }
                        res
                    }
                    val fDef = async {
                        runCatching {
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
                        }
                    }
                    rDef.await() to fDef.await()
                }
                if (r1.isFailure && f1.isFailure) {
                    throw (r1.exceptionOrNull() ?: f1.exceptionOrNull()!!)
                }
                Result.success(false)
            } else {
                val rtdbCurrentUpdates = mapOf<String, Any?>(
                    "following/$targetUserId" to true,
                    "followingCount" to ServerValue.increment(1L)
                )
                val rtdbTargetUpdates = mapOf<String, Any?>(
                    "followers/$currentUid" to true,
                    "followersCount" to ServerValue.increment(1L)
                )
                val (r1, f1) = coroutineScope {
                    val rDef = async {
                        val res = runCatching { rtdb.getReference("users").child(currentUid).updateChildren(rtdbCurrentUpdates).await() }
                        runCatching { rtdb.getReference("users").child(targetUserId).updateChildren(rtdbTargetUpdates).await() }
                        res
                    }
                    val fDef = async {
                        runCatching {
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
                        }
                    }
                    rDef.await() to fDef.await()
                }
                if (r1.isFailure && f1.isFailure) {
                    throw (r1.exceptionOrNull() ?: f1.exceptionOrNull()!!)
                }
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
        val firestoreFlow = db.collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .snapshots()
            .map<QuerySnapshot, List<PostItem>> { snapshot -> safeToPosts(snapshot) }
            .catch { err ->
                if (err is CancellationException) throw err
                handleFirestoreError(err, OperationType.LIST, "posts/createdAt")
                emit(emptyList())
            }

        val unorderedFsFlow = db.collection("posts")
            .limit(limit.toLong())
            .snapshots()
            .map<QuerySnapshot, List<PostItem>> { snapshot -> safeToPosts(snapshot) }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(emptyList())
            }

        return combine(
            observeRtdbPosts(),
            firestoreFlow,
            unorderedFsFlow,
            observeWipedAtMillis()
        ) { rtdbPosts, fsPosts, fsUnordered, _ ->
            val uid = auth.currentUser?.uid.orEmpty()
            (rtdbPosts + fsPosts + fsUnordered)
                .filter {
                    it.resolvedPostId.isNotBlank() &&
                        (it.resolvedMediaRef.isNotBlank() || it.isBannerPost) &&
                        !isDisabledSocialChannelPost(it)
                }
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
        val (primaryResult, rtdbResult) = coroutineScope {
            val primaryDeferred = async {
                withTimeoutOrNull(5_000L) {
                    runCatching {
                        if (startAfterDoc == null) query.getServerFirst() else query.get().await()
                    }
                } ?: Result.success(null)
            }
            val rtdbDeferred = if (startAfterDoc == null) {
                async {
                    withTimeoutOrNull(5_000L) {
                        runCatching {
                            rtdb.getReference("posts").get().await().children.mapNotNull { safeRtdbPost(it) }
                        }
                    }
                }
            } else null

            primaryDeferred.await() to rtdbDeferred?.await()
        }

        val primarySnap = primaryResult.getOrNull()
        val primaryPosts = primarySnap?.let { safeToPosts(it) }.orEmpty()
        val rtdbPosts = rtdbResult?.getOrNull().orEmpty()

        val mergedPosts = (rtdbPosts + primaryPosts)
            .filter {
                it.resolvedPostId.isNotBlank() &&
                    (it.resolvedMediaRef.isNotBlank() || it.isBannerPost) &&
                    !isDisabledSocialChannelPost(it)
            }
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
                emit(emptyList())
            }

        val byAuthorIdFlow = db.collection("posts")
            .whereEqualTo("author_id", userId)
            .snapshots()
            .map { snapshot -> safeToPosts(snapshot) }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(emptyList())
            }

        val rtdbUserPostsFlow = observeRtdbPosts().map { all ->
            all.filter { it.resolvedAuthorId == userId }
        }

        return combine(rtdbUserPostsFlow, byUserIdFlow, byAuthorIdFlow) { rtdbPosts, byUser, byAuthor ->
            val uid = auth.currentUser?.uid.orEmpty()
            (rtdbPosts + byUser + byAuthor)
                .filter {
                    it.resolvedPostId.isNotBlank() &&
                        (it.resolvedMediaRef.isNotBlank() || it.isBannerPost) &&
                        !isDisabledSocialChannelPost(it)
                }
                .distinctBy { it.resolvedPostId }
                .filter { it.isVisibleTo(uid) }
                .sortedByDescending { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
        }
    }

    suspend fun fetchUserPostsOnce(userId: String): Result<List<PostItem>> = try {
        if (userId.isBlank()) return Result.success(emptyList())
        val uid = auth.currentUser?.uid.orEmpty()
        val (rtdbPosts, byUserRes, byAuthorRes) = coroutineScope {
            val rDef = async {
                runCatching {
                    rtdb.getReference("posts").get().await().children
                        .mapNotNull { safeRtdbPost(it) }
                        .filter { it.resolvedAuthorId == userId }
                }.getOrDefault(emptyList())
            }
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
            Triple(rDef.await(), d1.await(), d2.await())
        }
        val byUser = byUserRes.getOrNull()?.let { safeToPosts(it) }.orEmpty()
        val byAuthor = byAuthorRes.getOrNull()?.let { safeToPosts(it) }.orEmpty()
        val merged = (rtdbPosts + byUser + byAuthor)
            .filter { it.resolvedPostId.isNotBlank() && (it.resolvedMediaRef.isNotBlank() || it.isBannerPost) }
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
        postType: String = if (isReel) "short" else if (
            mediaType.equals("image", ignoreCase = true) ||
            mediaType.equals("gif", ignoreCase = true) ||
            mediaType.equals("text", ignoreCase = true)
        ) "banner" else "video",
        title: String,
        caption: String,
        category: String = "General",
        visibility: String = "Public",
        durationSec: Int = 0,
        aspectRatio: Float = 16f / 9f,
        soundId: String = "",
        soundTitle: String = "",
        soundAuthorId: String = "",
        soundAuthorUsername: String = "",
        soundSourceMediaRef: String = "",
        soundThumbRef: String = ""
    ): Result<PostItem> = try {
        val uid = requireUid()
        val docRef = db.collection("posts").document()
        val postId = rtdb.getReference("posts").push().key?.takeIf { it.isNotBlank() } ?: docRef.id
        val storageRef = if (telegramMediaFileId.isNotBlank()) TelegramMediaRefs.toStorageRef(telegramMediaFileId) else ""
        val cleanTitle = title.trim()
        val cleanCaption = caption.trim()
        val normalizedPostType = postType.trim().lowercase().takeIf {
            it == "video" || it == "short" || it == "banner"
        } ?: if (isReel) "short" else "video"
        val cleanVisibility = visibility.trim().ifBlank { "Public" }
        val resolvedSoundId = soundId.ifBlank { postId }
        val resolvedSoundTitle = soundTitle.ifBlank {
            "Original sound - @${user.username.ifBlank { "member" }}"
        }
        val resolvedSoundAuthorId = soundAuthorId.ifBlank { uid }
        val resolvedSoundAuthorUsername = soundAuthorUsername.ifBlank { user.username.ifBlank { "member" } }
        val resolvedSoundSourceRef = soundSourceMediaRef.ifBlank { storageRef }
        val resolvedSoundThumbRef = soundThumbRef.ifBlank {
            if (telegramThumbFileId.isNotBlank()) TelegramMediaRefs.toStorageRef(telegramThumbFileId) else user.resolvedAvatarRef
        }
        val nowMs = System.currentTimeMillis()
        val nowTs = Timestamp.now()

        val rtdbPayload = hashMapOf<String, Any>(
            "postId" to postId,
            "post_id" to postId,
            "userId" to uid,
            "author_id" to uid,
            "username" to user.username.ifBlank { "member" },
            "userFullName" to user.fullName.ifBlank { "Vesper Member" },
            "userAvatarUrl" to user.resolvedAvatarRef,
            "telegram_media_file_id" to telegramMediaFileId,
            "telegram_thumb_file_id" to telegramThumbFileId,
            "telegram_comment_message_id" to telegramCommentMessageId,
            "telegramMessageId" to telegramCommentMessageId,
            "mediaUrl" to storageRef,
            "videoUrl" to storageRef,
            "mediaType" to mediaType,
            "media_type" to mediaType,
            "reel" to isReel,
            "postType" to normalizedPostType,
            "post_type" to normalizedPostType,
            "title" to cleanTitle,
            "caption" to cleanCaption,
            "category" to category.ifBlank { "General" },
            "visibility" to cleanVisibility,
            "durationSec" to durationSec,
            "aspectRatio" to aspectRatio,
            "viewsCount" to 0L,
            "watchTimeMinutes" to 0L,
            "likesCount" to 0L,
            "dislikesCount" to 0L,
            "commentsCount" to 0L,
            "soundId" to resolvedSoundId,
            "soundTitle" to resolvedSoundTitle,
            "soundAuthorId" to resolvedSoundAuthorId,
            "soundAuthorUsername" to resolvedSoundAuthorUsername,
            "soundSourceMediaRef" to resolvedSoundSourceRef,
            "soundThumbRef" to resolvedSoundThumbRef,
            "timestamp" to nowMs,
            "createdAt" to nowMs
        )

        val fsPayload = hashMapOf<String, Any>(
            "post_id" to postId,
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
            "postType" to normalizedPostType,
            "post_type" to normalizedPostType,
            "title" to cleanTitle,
            "caption" to cleanCaption,
            "category" to category.ifBlank { "General" },
            "visibility" to cleanVisibility,
            "durationSec" to durationSec,
            "aspectRatio" to aspectRatio,
            "viewsCount" to 0L,
            "watchTimeMinutes" to 0L,
            "likedBy" to emptyList<String>(),
            "dislikedBy" to emptyList<String>(),
            "likesCount" to 0L,
            "dislikesCount" to 0L,
            "commentsCount" to 0L,
            "soundId" to resolvedSoundId,
            "soundTitle" to resolvedSoundTitle,
            "soundAuthorId" to resolvedSoundAuthorId,
            "soundAuthorUsername" to resolvedSoundAuthorUsername,
            "soundSourceMediaRef" to resolvedSoundSourceRef,
            "soundThumbRef" to resolvedSoundThumbRef,
            "timestamp" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp()
        )

        val (rtdbResult, fsResult) = coroutineScope {
            val rDef = async {
                runCatching { rtdb.getReference("posts").child(postId).setValue(rtdbPayload).await() }
            }
            val fDef = async {
                runCatching { db.collection("posts").document(postId).set(fsPayload).await() }
            }
            rDef.await() to fDef.await()
        }
        if (rtdbResult.isFailure && fsResult.isFailure) {
            throw (rtdbResult.exceptionOrNull() ?: fsResult.exceptionOrNull()!!)
        }

        val createdPost = PostItem(
            id = postId,
            postIdField = postId,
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
            postType = normalizedPostType,
            title = cleanTitle,
            caption = cleanCaption,
            category = category.ifBlank { "General" },
            visibility = cleanVisibility,
            durationSec = durationSec,
            aspectRatio = aspectRatio,
            soundId = resolvedSoundId,
            soundTitle = resolvedSoundTitle,
            soundAuthorId = resolvedSoundAuthorId,
            soundAuthorUsername = resolvedSoundAuthorUsername,
            soundSourceMediaRef = resolvedSoundSourceRef,
            soundThumbRef = resolvedSoundThumbRef,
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

    suspend fun updatePostVisibility(postId: String, visibility: String): Result<Unit> = try {
        val uid = requireUid()
        val cleanVis = if (visibility.trim().equals("Private", ignoreCase = true)) "Private" else "Public"
        val (rtdbRes, fsRes) = coroutineScope {
            val rDef = async {
                runCatching {
                    rtdb.getReference("posts").child(postId).updateChildren(mapOf("visibility" to cleanVis)).await()
                }
            }
            val fDef = async {
                runCatching {
                    db.collection("posts").document(postId)
                        .set(mapOf("visibility" to cleanVis, "userId" to uid), SetOptions.merge())
                        .await()
                }
            }
            rDef.await() to fDef.await()
        }
        if (rtdbRes.isFailure && fsRes.isFailure) {
            throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun attachCommentThreadMessageId(postId: String, messageId: Long): Result<Unit> = try {
        requireUid()
        val rtdbRes = runCatching {
            rtdb.getReference("posts").child(postId).updateChildren(
                mapOf(
                    "telegram_comment_message_id" to messageId,
                    "telegramCommentMessageId" to messageId
                )
            ).await()
        }
        val fsRes = runCatching {
            db.collection("posts").document(postId)
                .update("telegram_comment_message_id", messageId)
                .await()
        }
        if (rtdbRes.isFailure && fsRes.isFailure) {
            throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun incrementPostCommentCount(postId: String, exactCount: Long? = null): Result<Unit> = try {
        requireUid()
        val rtdbVal: Any = exactCount ?: ServerValue.increment(1L)
        val rtdbRes = runCatching {
            rtdb.getReference("posts").child(postId).updateChildren(mapOf("commentsCount" to rtdbVal)).await()
        }
        val postRef = db.collection("posts").document(postId)
        val fsRes = runCatching {
            if (exactCount != null) {
                postRef.update("commentsCount", exactCount).await()
            } else {
                postRef.update("commentsCount", FieldValue.increment(1L)).await()
            }
        }
        if (rtdbRes.isFailure && fsRes.isFailure) {
            throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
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
            val rtdbPostUpdates = mutableMapOf<String, Any>()
            val fsPostUpdates = mutableMapOf<String, Any>()
            if (incrementViews) {
                rtdbPostUpdates["viewsCount"] = ServerValue.increment(1L)
                fsPostUpdates["viewsCount"] = FieldValue.increment(1L)
            }
            if (watchTimeMinutesDelta > 0L) {
                rtdbPostUpdates["watchTimeMinutes"] = ServerValue.increment(watchTimeMinutesDelta)
                fsPostUpdates["watchTimeMinutes"] = FieldValue.increment(watchTimeMinutesDelta)
            }
            if (rtdbPostUpdates.isNotEmpty()) {
                runCatching { rtdb.getReference("posts").child(postId).updateChildren(rtdbPostUpdates).await() }
                runCatching { db.collection("posts").document(postId).set(fsPostUpdates, SetOptions.merge()).await() }
            }
            if (authorId.isNotBlank() && !authorId.startsWith("channel_")) {
                val rtdbUserUpdates = mutableMapOf<String, Any>()
                val fsUserUpdates = mutableMapOf<String, Any>()
                if (incrementViews) {
                    rtdbUserUpdates["totalViews"] = ServerValue.increment(1L)
                    fsUserUpdates["totalViews"] = FieldValue.increment(1L)
                }
                if (watchTimeMinutesDelta > 0L) {
                    rtdbUserUpdates["watchTimeMinutes"] = ServerValue.increment(watchTimeMinutesDelta)
                    fsUserUpdates["watchTimeMinutes"] = FieldValue.increment(watchTimeMinutesDelta)
                }
                if (rtdbUserUpdates.isNotEmpty()) {
                    runCatching { rtdb.getReference("users").child(authorId).updateChildren(rtdbUserUpdates).await() }
                    runCatching { db.collection("users").document(authorId).set(fsUserUpdates, SetOptions.merge()).await() }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal analytics update
        }
    }

    suspend fun getPostOnce(postId: String): PostItem? = try {
        val rtdbPost = runCatching {
            safeRtdbPost(rtdb.getReference("posts").child(postId).get().await())
        }.getOrNull()
        if (rtdbPost != null) {
            rtdbPost
        } else {
            val snap = try {
                db.collection("posts").document(postId).get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                try {
                    db.collection("posts").document(postId).get(Source.CACHE).await()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    db.collection("posts").document(postId).get(Source.DEFAULT).await()
                }
            }
            safeToPost(snap)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "posts/$postId")
        null
    }

    suspend fun deletePost(postId: String): Result<Unit> = try {
        val uid = requireUid()
        val fsRef = db.collection("posts").document(postId)
        val (rtdbSnap, fsSnap) = coroutineScope {
            val rDef = async {
                withTimeoutOrNull(4_000L) {
                    runCatching { rtdb.getReference("posts").child(postId).get().await() }.getOrNull()
                }
            }
            val fDef = async {
                withTimeoutOrNull(4_000L) {
                    runCatching { fsRef.get().await() }.getOrNull()
                }
            }
            rDef.await() to fDef.await()
        }
        val ownerId = (rtdbSnap?.toStringAnyMap()?.get("userId") as? String)
            ?: (rtdbSnap?.toStringAnyMap()?.get("author_id") as? String)
            ?: fsSnap?.getString("userId").orEmpty().ifBlank { fsSnap?.getString("author_id").orEmpty() }
        check(ownerId == uid || ownerId.isBlank() || isCallerAdmin()) { "You can only delete your own creations." }
        coroutineScope {
            val rDel = async {
                withTimeoutOrNull(5_000L) {
                    runCatching { rtdb.getReference("posts").child(postId).removeValue().await() }
                }
            }
            val fDel = async {
                withTimeoutOrNull(5_000L) {
                    runCatching { fsRef.delete().await() }
                }
            }
            rDel.await()
            fDel.await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun deleteAllPostsForUser(uid: String): Result<Int> = try {
        val authUid = requireUid()
        check(authUid == uid) { "You can only delete your own videos and photos." }

        val targetIds = java.util.Collections.synchronizedSet(linkedSetOf<String>())
        val resetUserStats = mapOf<String, Any>(
            "postsCount" to 0L,
            "totalViews" to 0L,
            "watchTimeMinutes" to 0L,
            "totalLikesReceived" to 0L
        )

        coroutineScope {
            val rtdbJob = async {
                withTimeoutOrNull(8_000L) {
                    runCatching {
                        val rtdbIds = mutableListOf<String>()
                        val rtdbSnap = rtdb.getReference("posts").get().await()
                        rtdbSnap.children.forEach { child ->
                            val id = child.key.orEmpty()
                            val map = child.toStringAnyMap() ?: return@forEach
                            val author = ((map["userId"] as? String)
                                ?: (map["authorId"] as? String)
                                ?: (map["author_id"] as? String)).orEmpty()
                            if (id.isNotBlank() && author == uid) {
                                rtdbIds.add(id)
                                targetIds.add(id)
                            }
                        }
                        rtdbIds.chunked(100).forEach { chunk ->
                            val updates = chunk.associateWith<String, Any?> { null }
                            runCatching { rtdb.getReference("posts").updateChildren(updates).await() }
                        }
                        runCatching { rtdb.getReference("users").child(uid).updateChildren(resetUserStats).await() }
                    }
                }
            }

            val fsJob = async {
                withTimeoutOrNull(8_000L) {
                    runCatching {
                        val fsDocRefs = linkedMapOf<String, com.google.firebase.firestore.DocumentReference>()
                        val qSnaps = coroutineScope {
                            listOf("userId", "authorId", "author_id").map { field ->
                                async {
                                    runCatching {
                                        db.collection("posts").whereEqualTo(field, uid).get().await()
                                    }.getOrNull()
                                }
                            }.mapNotNull { it.await() }
                        }
                        qSnaps.forEach { snap ->
                            snap.documents.forEach { doc ->
                                targetIds.add(doc.id)
                                fsDocRefs[doc.id] = doc.reference
                            }
                        }
                        fsDocRefs.values.toList().chunked(350).forEach { chunk ->
                            val batch = db.batch()
                            chunk.forEach { ref -> batch.delete(ref) }
                            runCatching { batch.commit().await() }
                        }
                        runCatching { db.collection("users").document(uid).set(resetUserStats, SetOptions.merge()).await() }
                    }
                }
            }

            rtdbJob.await()
            fsJob.await()
        }

        Result.success(targetIds.size)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "posts/user/$uid")
        Result.failure(e)
    }

    suspend fun togglePostLike(
        postId: String,
        shouldLike: Boolean,
        currentlyDisliked: Boolean = false
    ): Result<Unit> = try {
        val uid = requireUid()
        val currentPost = withTimeoutOrNull(1_200L) { runCatching { getPostOnce(postId) }.getOrNull() }

        if (currentPost != null) {
            val baseLiked = currentPost.likedBy.filter { it.isNotBlank() }.toMutableSet()
            val baseDisliked = currentPost.dislikedBy.filter { it.isNotBlank() }.toMutableSet()

            if (shouldLike) {
                baseLiked.add(uid)
                baseDisliked.remove(uid)
            } else {
                baseLiked.remove(uid)
            }

            val exactLikesCount = if (currentPost.likesOverride) {
                (currentPost.likesCount + if (shouldLike) 1L else -1L).coerceAtLeast(0L)
            } else {
                val boost = (currentPost.likesCount - currentPost.likedBy.size.toLong()).coerceAtLeast(0L)
                boost + baseLiked.size.toLong()
            }
            val exactDislikesCount = if (currentPost.dislikesOverride) {
                (currentPost.dislikesCount + if (currentlyDisliked && shouldLike) -1L else 0L).coerceAtLeast(0L)
            } else {
                val boost = (currentPost.dislikesCount - currentPost.dislikedBy.size.toLong()).coerceAtLeast(0L)
                boost + baseDisliked.size.toLong()
            }

            val rtdbUpdates = mutableMapOf<String, Any?>(
                "likedBy/$uid" to if (shouldLike) true else null,
                "likesCount" to exactLikesCount
            )
            if (shouldLike || currentlyDisliked) {
                rtdbUpdates["dislikedBy/$uid"] = if (baseDisliked.contains(uid)) true else null
                rtdbUpdates["dislikesCount"] = exactDislikesCount
            }
            val postRef = db.collection("posts").document(postId)
            val fsUpdates = mutableMapOf<String, Any>(
                "likedBy" to baseLiked.toList(),
                "likesCount" to exactLikesCount,
                "dislikedBy" to baseDisliked.toList(),
                "dislikesCount" to exactDislikesCount
            )
            val (rtdbRes, fsRes) = coroutineScope {
                val rDef = async {
                    withTimeoutOrNull(5_000L) {
                        runCatching { rtdb.getReference("posts").child(postId).updateChildren(rtdbUpdates).await() }
                    } ?: Result.success(Unit)
                }
                val fDef = async {
                    withTimeoutOrNull(5_000L) {
                        runCatching { postRef.set(fsUpdates, SetOptions.merge()).await() }
                    } ?: Result.success(Unit)
                }
                rDef.await() to fDef.await()
            }
            if (rtdbRes.isFailure && fsRes.isFailure) {
                throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
            }
        } else {
            val deltaLike = if (shouldLike) 1L else -1L
            val rtdbUpdates = mutableMapOf<String, Any?>(
                "likedBy/$uid" to if (shouldLike) true else null,
                "likesCount" to ServerValue.increment(deltaLike)
            )
            if (shouldLike && currentlyDisliked) {
                rtdbUpdates["dislikedBy/$uid"] = null
                rtdbUpdates["dislikesCount"] = ServerValue.increment(-1L)
            }
            val postRef = db.collection("posts").document(postId)
            val fsUpdates = mutableMapOf<String, Any>(
                "likedBy" to if (shouldLike) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
                "likesCount" to FieldValue.increment(deltaLike)
            )
            if (shouldLike && currentlyDisliked) {
                fsUpdates["dislikedBy"] = FieldValue.arrayRemove(uid)
                fsUpdates["dislikesCount"] = FieldValue.increment(-1L)
            }
            val (rtdbRes, fsRes) = coroutineScope {
                val rDef = async {
                    withTimeoutOrNull(5_000L) {
                        runCatching { rtdb.getReference("posts").child(postId).updateChildren(rtdbUpdates).await() }
                    } ?: Result.success(Unit)
                }
                val fDef = async {
                    withTimeoutOrNull(5_000L) {
                        runCatching { postRef.set(fsUpdates, SetOptions.merge()).await() }
                    } ?: Result.success(Unit)
                }
                rDef.await() to fDef.await()
            }
            if (rtdbRes.isFailure && fsRes.isFailure) {
                throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
            }
        }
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
        val currentPost = withTimeoutOrNull(1_200L) { runCatching { getPostOnce(postId) }.getOrNull() }

        if (currentPost != null) {
            val baseDisliked = currentPost.dislikedBy.filter { it.isNotBlank() }.toMutableSet()
            val baseLiked = currentPost.likedBy.filter { it.isNotBlank() }.toMutableSet()

            if (shouldDislike) {
                baseDisliked.add(uid)
                baseLiked.remove(uid)
            } else {
                baseDisliked.remove(uid)
            }

            val exactLikesCount = if (currentPost.likesOverride) {
                (currentPost.likesCount + if (currentlyLiked && shouldDislike) -1L else 0L).coerceAtLeast(0L)
            } else {
                val boost = (currentPost.likesCount - currentPost.likedBy.size.toLong()).coerceAtLeast(0L)
                boost + baseLiked.size.toLong()
            }
            val exactDislikesCount = if (currentPost.dislikesOverride) {
                (currentPost.dislikesCount + if (shouldDislike) 1L else -1L).coerceAtLeast(0L)
            } else {
                val boost = (currentPost.dislikesCount - currentPost.dislikedBy.size.toLong()).coerceAtLeast(0L)
                boost + baseDisliked.size.toLong()
            }

            val rtdbUpdates = mutableMapOf<String, Any?>(
                "dislikedBy/$uid" to if (shouldDislike) true else null,
                "dislikesCount" to exactDislikesCount
            )
            if (shouldDislike || currentlyLiked) {
                rtdbUpdates["likedBy/$uid"] = if (baseLiked.contains(uid)) true else null
                rtdbUpdates["likesCount"] = exactLikesCount
            }
            val postRef = db.collection("posts").document(postId)
            val fsUpdates = mutableMapOf<String, Any>(
                "dislikedBy" to baseDisliked.toList(),
                "dislikesCount" to exactDislikesCount,
                "likedBy" to baseLiked.toList(),
                "likesCount" to exactLikesCount
            )
            val (rtdbRes, fsRes) = coroutineScope {
                val rDef = async {
                    withTimeoutOrNull(5_000L) {
                        runCatching { rtdb.getReference("posts").child(postId).updateChildren(rtdbUpdates).await() }
                    } ?: Result.success(Unit)
                }
                val fDef = async {
                    withTimeoutOrNull(5_000L) {
                        runCatching { postRef.set(fsUpdates, SetOptions.merge()).await() }
                    } ?: Result.success(Unit)
                }
                rDef.await() to fDef.await()
            }
            if (rtdbRes.isFailure && fsRes.isFailure) {
                throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
            }
        } else {
            val deltaDislike = if (shouldDislike) 1L else -1L
            val rtdbUpdates = mutableMapOf<String, Any?>(
                "dislikedBy/$uid" to if (shouldDislike) true else null,
                "dislikesCount" to ServerValue.increment(deltaDislike)
            )
            if (shouldDislike && currentlyLiked) {
                rtdbUpdates["likedBy/$uid"] = null
                rtdbUpdates["likesCount"] = ServerValue.increment(-1L)
            }
            val postRef = db.collection("posts").document(postId)
            val fsUpdates = mutableMapOf<String, Any>(
                "dislikedBy" to if (shouldDislike) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
                "dislikesCount" to FieldValue.increment(deltaDislike)
            )
            if (shouldDislike && currentlyLiked) {
                fsUpdates["likedBy"] = FieldValue.arrayRemove(uid)
                fsUpdates["likesCount"] = FieldValue.increment(-1L)
            }
            val (rtdbRes, fsRes) = coroutineScope {
                val rDef = async {
                    withTimeoutOrNull(5_000L) {
                        runCatching { rtdb.getReference("posts").child(postId).updateChildren(rtdbUpdates).await() }
                    } ?: Result.success(Unit)
                }
                val fDef = async {
                    withTimeoutOrNull(5_000L) {
                        runCatching { postRef.set(fsUpdates, SetOptions.merge()).await() }
                    } ?: Result.success(Unit)
                }
                rDef.await() to fDef.await()
            }
            if (rtdbRes.isFailure && fsRes.isFailure) {
                throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }

    fun observeGroups(): Flow<List<GroupRoom>> {
        val fsFlow = db.collection("groups")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot -> safeToGroups(snapshot) }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(emptyList())
            }
        return combine(observeRtdbGroups(), fsFlow) { rtdbGroups, fsGroups ->
            (rtdbGroups + fsGroups)
                .filter { it.id.isNotBlank() && it.name.isNotBlank() }
                .distinctBy { it.id }
                .sortedByDescending { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
        }
    }

    fun newGroupId(): String =
        rtdb.getReference("groups").push().key?.takeIf { it.isNotBlank() }
            ?: db.collection("groups").document().id

    suspend fun fetchGroupsOnce(): Result<List<GroupRoom>> = try {
        val (rtdbList, fsList) = coroutineScope {
            val rDef = async {
                runCatching {
                    rtdb.getReference("groups").get().await().children.mapNotNull { safeRtdbGroup(it) }
                }.getOrDefault(emptyList())
            }
            val fDef = async {
                runCatching {
                    val snapshot = db.collection("groups")
                        .orderBy("updatedAt", Query.Direction.DESCENDING)
                        .getServerFirst()
                    safeToGroups(snapshot)
                }.getOrDefault(emptyList())
            }
            rDef.await() to fDef.await()
        }
        val merged = (rtdbList + fsList)
            .filter { it.id.isNotBlank() && it.name.isNotBlank() }
            .distinctBy { it.id }
            .sortedByDescending { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
        Result.success(merged)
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
        password: String? = null,
        preallocatedId: String? = null
    ): Result<String> = try {
        val uid = requireUid()
        val cleanName = name.trim()
        require(cleanName.isNotBlank()) { "Group name is required." }
        val cleanPass = password?.trim().orEmpty()
        val hasPass = cleanPass.isNotEmpty()
        val passHash = if (hasPass) hashGroupPassword(cleanPass) else ""
        val groupId = preallocatedId?.takeIf { it.isNotBlank() } ?: newGroupId()
        val nowMs = System.currentTimeMillis()
        val rtdbPayload = hashMapOf<String, Any>(
            "id" to groupId,
            "name" to cleanName,
            "topic" to topic.trim().ifBlank { "Community Lounge & Voice" },
            "creatorId" to uid,
            "creatorUsername" to user.username.ifBlank { "member" },
            "memberCount" to 1L,
            "lastMessagePreview" to "Group created by @${user.username.ifBlank { "member" }}",
            "hasPassword" to hasPass,
            "passwordHash" to passHash,
            "createdAt" to nowMs,
            "updatedAt" to nowMs
        )
        val rtdbRes = runCatching { rtdb.getReference("groups").child(groupId).setValue(rtdbPayload).await() }

        val fsPayload = hashMapOf<String, Any>(
            "name" to cleanName,
            "topic" to topic.trim().ifBlank { "Community Lounge & Voice" },
            "creatorId" to uid,
            "creatorUsername" to user.username.ifBlank { "member" },
            "memberCount" to 1L,
            "lastMessagePreview" to "Group created by @${user.username.ifBlank { "member" }}",
            "hasPassword" to hasPass,
            "passwordHash" to passHash,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val fsRes = runCatching { db.collection("groups").document(groupId).set(fsPayload).await() }
        if (rtdbRes.isFailure && fsRes.isFailure) {
            throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
        }
        Result.success(groupId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "groups")
        Result.failure(e)
    }

    suspend fun updateGroupPassword(
        groupId: String,
        newPassword: String?
    ): Result<Unit> = try {
        val uid = requireUid()
        val rtdbGroupRef = rtdb.getReference("groups").child(groupId)
        val rtdbSnap = runCatching { rtdbGroupRef.get().await() }.getOrNull()
        val groupRef = db.collection("groups").document(groupId)
        val fsSnap = runCatching { groupRef.get().await() }.getOrNull()
        val creatorId = (rtdbSnap?.toStringAnyMap()?.get("creatorId") as? String)
            ?: fsSnap?.getString("creatorId").orEmpty()
        check(creatorId == uid || creatorId.isBlank() || isCallerAdmin()) { "You can only delete or update groups you created." }

        val cleanPass = newPassword?.trim().orEmpty()
        val hasPass = cleanPass.isNotEmpty()
        val passHash = if (hasPass) hashGroupPassword(cleanPass) else ""
        val nowMs = System.currentTimeMillis()
        val rtdbUpdates = mapOf<String, Any>(
            "hasPassword" to hasPass,
            "passwordHash" to passHash,
            "updatedAt" to nowMs
        )
        val rtdbRes = runCatching { rtdbGroupRef.updateChildren(rtdbUpdates).await() }
        val fsRes = runCatching {
            groupRef.set(
                mapOf(
                    "hasPassword" to hasPass,
                    "passwordHash" to passHash,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        }
        if (rtdbRes.isFailure && fsRes.isFailure) {
            throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "groups/$groupId")
        Result.failure(e)
    }

    fun observeGroupMessages(groupId: String): Flow<List<GroupMessage>> {
        val fsFlow = db.collection("groups").document(groupId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot -> safeToGroupMessages(snapshot) }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(emptyList())
            }
        return combine(observeRtdbGroupMessages(groupId), fsFlow) { rtdbMsgs, fsMsgs ->
            (rtdbMsgs + fsMsgs)
                .filter { it.id.isNotBlank() }
                .distinctBy { it.id }
                .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        }
    }

    suspend fun sendGroupMessage(
        groupId: String,
        user: UserProfile,
        text: String,
        senderSticker: String = "",
        mediaUrl: String = "",
        mediaType: String = "",
        thumbnailUrl: String = "",
        audioUrl: String = "",
        audioDurationSec: Int = 0
    ): Result<Unit> = try {
        val uid = requireUid()
        val cleanText = text.trim()
        require(cleanText.isNotBlank() || audioUrl.isNotBlank() || mediaUrl.isNotBlank()) {
            "Enter a message, pick media, or record a voice note."
        }
        val groupRef = db.collection("groups").document(groupId)
        val msgId = rtdb.getReference("groupMessages").child(groupId).push().key
            ?.takeIf { it.isNotBlank() }
            ?: groupRef.collection("messages").document().id
        val msgRef = groupRef.collection("messages").document(msgId)
        val nowMs = System.currentTimeMillis()
        val preview = when {
            audioUrl.isNotBlank() -> "@${user.username.ifBlank { "member" }} sent a voice note (${audioDurationSec}s)"
            mediaUrl.isNotBlank() -> "@${user.username.ifBlank { "member" }} sent a ${mediaType.ifBlank { "media" }}"
            else -> "@${user.username.ifBlank { "member" }}: $cleanText"
        }

        val rtdbMsgPayload = hashMapOf<String, Any>(
            "id" to msgId,
            "groupId" to groupId,
            "senderId" to uid,
            "senderName" to user.fullName.ifBlank { user.username },
            "senderUsername" to user.username.ifBlank { "member" },
            "senderAvatarUrl" to user.resolvedAvatarRef,
            "senderSticker" to senderSticker,
            "text" to cleanText,
            "mediaUrl" to mediaUrl,
            "mediaType" to mediaType,
            "thumbnailUrl" to thumbnailUrl,
            "audioUrl" to audioUrl,
            "audioDurationSec" to audioDurationSec,
            "createdAt" to nowMs
        )
        val rtdbRes = runCatching {
            rtdb.getReference("groupMessages").child(groupId).child(msgId).setValue(rtdbMsgPayload).await()
            rtdb.getReference("groups").child(groupId).updateChildren(
                mapOf(
                    "lastMessagePreview" to preview,
                    "updatedAt" to nowMs
                )
            ).await()
            // Clear typing status immediately upon sending
            rtdb.getReference("groupTyping").child(groupId).child(uid).removeValue()
        }

        val fsRes = runCatching {
            val batch = db.batch()
            batch.set(
                msgRef,
                hashMapOf<String, Any>(
                    "groupId" to groupId,
                    "senderId" to uid,
                    "senderName" to user.fullName.ifBlank { user.username },
                    "senderUsername" to user.username.ifBlank { "member" },
                    "senderAvatarUrl" to user.resolvedAvatarRef,
                    "senderSticker" to senderSticker,
                    "text" to cleanText,
                    "mediaUrl" to mediaUrl,
                    "mediaType" to mediaType,
                    "thumbnailUrl" to thumbnailUrl,
                    "audioUrl" to audioUrl,
                    "audioDurationSec" to audioDurationSec,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                groupRef,
                mapOf(
                    "lastMessagePreview" to preview,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            batch.commit().await()
        }
        if (rtdbRes.isFailure && fsRes.isFailure) {
            throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "groups/$groupId/messages")
        Result.failure(e)
    }

    fun setGroupTyping(groupId: String, uid: String, displayName: String, isTyping: Boolean) {
        if (groupId.isBlank() || uid.isBlank()) return
        runCatching {
            val ref = rtdb.getReference("groupTyping").child(groupId).child(uid)
            if (isTyping) {
                ref.onDisconnect().removeValue()
                ref.setValue(
                    mapOf(
                        "name" to displayName.ifBlank { "Someone" },
                        "ts" to ServerValue.TIMESTAMP
                    )
                )
            } else {
                ref.removeValue()
            }
        }
    }

    fun observeGroupTyping(groupId: String, currentUid: String): Flow<List<String>> = callbackFlow {
        if (groupId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val ref = rtdb.getReference("groupTyping").child(groupId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val now = System.currentTimeMillis()
                val typers = snapshot.children.mapNotNull { child ->
                    val uid = child.key ?: return@mapNotNull null
                    if (uid == currentUid) return@mapNotNull null
                    val ts = child.child("ts").getValue(Long::class.java) ?: 0L
                    if (ts > 0L && now - ts > 6_000L) return@mapNotNull null
                    child.child("name").getValue(String::class.java)?.takeIf { it.isNotBlank() }
                }.distinct()
                trySend(typers)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun deleteGroupMessage(
        groupId: String,
        messageId: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val rtdbMsgRef = rtdb.getReference("groupMessages").child(groupId).child(messageId)
        val rtdbGroupRef = rtdb.getReference("groups").child(groupId)
        val rtdbMsgSnap = runCatching { rtdbMsgRef.get().await() }.getOrNull()
        val rtdbGroupSnap = runCatching { rtdbGroupRef.get().await() }.getOrNull()

        val groupRef = db.collection("groups").document(groupId)
        val msgRef = groupRef.collection("messages").document(messageId)
        val msgSnap = runCatching { msgRef.get().await() }.getOrNull()
        val groupSnap = runCatching { groupRef.get().await() }.getOrNull()

        val senderId = (rtdbMsgSnap?.toStringAnyMap()?.get("senderId") as? String)
            ?: msgSnap?.getString("senderId").orEmpty()
        val creatorId = (rtdbGroupSnap?.toStringAnyMap()?.get("creatorId") as? String)
            ?: groupSnap?.getString("creatorId").orEmpty()

        check(senderId == uid || creatorId == uid || senderId.isBlank() || isCallerAdmin()) {
            "You can only delete your own messages."
        }
        runCatching { rtdbMsgRef.removeValue().await() }
        runCatching {
            rtdbGroupRef.updateChildren(
                mapOf(
                    "lastMessagePreview" to "Message deleted",
                    "updatedAt" to System.currentTimeMillis()
                )
            ).await()
        }
        if (msgSnap != null && msgSnap.exists()) {
            runCatching { msgRef.delete().await() }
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
        val rtdbGroupRef = rtdb.getReference("groups").child(groupId)
        val rtdbSnap = runCatching { rtdbGroupRef.get().await() }.getOrNull()
        val groupRef = db.collection("groups").document(groupId)
        val fsSnap = runCatching { groupRef.get().await() }.getOrNull()
        val creatorId = (rtdbSnap?.toStringAnyMap()?.get("creatorId") as? String)
            ?: fsSnap?.getString("creatorId").orEmpty()
        check(creatorId == uid || creatorId.isBlank() || isCallerAdmin()) { "You can only delete groups you created." }
        runCatching { rtdb.getReference("groupMessages").child(groupId).removeValue().await() }
        runCatching { rtdbGroupRef.removeValue().await() }
        if (fsSnap != null && fsSnap.exists()) {
            runCatching {
                val msgSnaps = groupRef.collection("messages").limit(200).get().await()
                if (!msgSnaps.isEmpty) {
                    val batch = db.batch()
                    msgSnaps.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            runCatching { groupRef.delete().await() }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "groups/$groupId")
        Result.failure(e)
    }

    suspend fun recordWatchHistory(uid: String, postId: String) {
        if (uid.isBlank() || postId.isBlank()) return
        runCatching {
            rtdb.getReference("watchHistory")
                .child(uid)
                .child(postId)
                .setValue(System.currentTimeMillis())
                .await()
        }
    }

    fun observeWatchHistoryIds(uid: String): Flow<List<String>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val ref = rtdb.getReference("watchHistory").child(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val ordered = snapshot.children.mapNotNull { child ->
                    val id = child.key ?: return@mapNotNull null
                    val ts = (child.value as? Number)?.toLong() ?: 0L
                    id to ts
                }.sortedByDescending { it.second }.map { it.first }
                trySend(ordered)
            }

            override fun onCancelled(error: DatabaseError) {
                // Non-fatal
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /**
     * Wipes ALL videos, shorts, banners, watch history, and channel video stats across
     * every user in RTDB and Firestore, and records a cutoff timestamp so historical
     * Telegram web scraper posts do not repopulate after wiping.
     */
    suspend fun wipeAllUsersVideosAndData(): Result<Unit> = try {
        val nowMs = System.currentTimeMillis()
        runCatching { rtdb.getReference("system/wipedAtMillis").setValue(nowMs).await() }
        runCatching { rtdb.getReference("posts").removeValue().await() }
        runCatching { rtdb.getReference("banners").removeValue().await() }
        runCatching { rtdb.getReference("watchHistory").removeValue().await() }

        runCatching {
            val usersSnap = rtdb.getReference("users").get().await()
            val resetMap = mapOf<String, Any>(
                "totalViews" to 0L,
                "watchTimeMinutes" to 0L,
                "totalLikesReceived" to 0L,
                "banner_file_id" to "",
                "bannerUrl" to ""
            )
            usersSnap.children.forEach { child ->
                val childKey = child.key ?: return@forEach
                runCatching {
                    rtdb.getReference("users").child(childKey).updateChildren(resetMap).await()
                }
            }
        }

        runCatching {
            while (true) {
                val snap = db.collection("posts").limit(350L).get().await()
                if (snap.isEmpty) break
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }

        runCatching {
            val userDocs = db.collection("users").limit(400L).get().await()
            if (!userDocs.isEmpty) {
                val batch = db.batch()
                val fsReset = mapOf<String, Any>(
                    "totalViews" to 0L,
                    "watchTimeMinutes" to 0L,
                    "totalLikesReceived" to 0L,
                    "banner_file_id" to "",
                    "bannerUrl" to ""
                )
                userDocs.documents.forEach { batch.set(it.reference, fsReset, SetOptions.merge()) }
                batch.commit().await()
            }
        }

        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "posts/wipe")
        Result.failure(e)
    }

    suspend fun submitContentReport(report: ContentReport): Result<Unit> = try {
        val uid = requireUid()
        val cleanReason = report.reason.trim().take(80)
        require(cleanReason.isNotBlank()) { "Please select a report reason." }
        val cleanDetails = report.details.trim().take(500)
        val reportId = rtdb.getReference("reports").push().key?.takeIf { it.isNotBlank() }
            ?: db.collection("reports").document().id
        val nowMs = System.currentTimeMillis()

        val rtdbPayload = hashMapOf<String, Any>(
            "id" to reportId,
            "targetType" to report.targetType.trim().ifBlank { "video" },
            "targetId" to report.targetId.trim(),
            "postId" to report.postId.trim(),
            "targetAuthorId" to report.targetAuthorId.trim(),
            "targetAuthorUsername" to report.targetAuthorUsername.trim(),
            "targetTitle" to report.targetTitle.trim().take(200),
            "reporterUid" to uid,
            "reporterUsername" to report.reporterUsername.trim(),
            "reason" to cleanReason,
            "details" to cleanDetails,
            "status" to "pending",
            "createdAtMillis" to nowMs
        )
        val rtdbRes = runCatching {
            rtdb.getReference("reports").child(reportId).setValue(rtdbPayload).await()
        }

        val fsPayload = HashMap<String, Any>(rtdbPayload).apply {
            put("createdAt", FieldValue.serverTimestamp())
        }
        val fsRes = runCatching {
            db.collection("reports").document(reportId).set(fsPayload).await()
        }

        if (rtdbRes.isFailure && fsRes.isFailure) {
            throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "reports")
        Result.failure(e)
    }

    suspend fun blockUser(currentUid: String, targetUid: String): Result<Unit> = try {
        val uid = requireUid()
        check(uid == currentUid) { "Unauthorized block request." }
        val cleanTarget = targetUid.trim()
        require(cleanTarget.isNotBlank() && cleanTarget != uid) { "Invalid user to block." }

        val rtdbRes = runCatching {
            rtdb.getReference("users").child(uid).child("blockedUsers").child(cleanTarget).setValue(true).await()
        }
        val fsRes = runCatching {
            db.collection("users").document(uid).set(
                mapOf("blockedUsers" to FieldValue.arrayUnion(cleanTarget)),
                SetOptions.merge()
            ).await()
        }
        if (rtdbRes.isFailure && fsRes.isFailure) {
            throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$currentUid/blockedUsers")
        Result.failure(e)
    }

    suspend fun unblockUser(currentUid: String, targetUid: String): Result<Unit> = try {
        val uid = requireUid()
        check(uid == currentUid) { "Unauthorized unblock request." }
        val cleanTarget = targetUid.trim()
        if (cleanTarget.isBlank()) return Result.success(Unit)

        runCatching {
            rtdb.getReference("users").child(uid).child("blockedUsers").child(cleanTarget).removeValue().await()
        }
        runCatching {
            db.collection("users").document(uid).set(
                mapOf("blockedUsers" to FieldValue.arrayRemove(cleanTarget)),
                SetOptions.merge()
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$currentUid/blockedUsers")
        Result.failure(e)
    }

    fun observeBlockedUserIds(uid: String): Flow<Set<String>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptySet())
            awaitClose {}
            return@callbackFlow
        }
        val ref = rtdb.getReference("users").child(uid).child("blockedUsers")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val blocked = snapshot.children.mapNotNull { child ->
                    val enabled = (child.value as? Boolean) ?: true
                    if (enabled) child.key?.takeIf { it.isNotBlank() } else null
                }.toSet()
                trySend(blocked)
            }

            override fun onCancelled(error: DatabaseError) {
                // Non-fatal
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    // --- Super Admin Command Operations ---

    suspend fun isCallerAdmin(): Boolean {
        val currentUser = auth.currentUser ?: return false
        if (currentUser.email?.trim().equals(OFFICIAL_ACCOUNT_EMAIL, ignoreCase = true)) {
            return true
        }
        val uid = currentUser.uid
        if (uid.isBlank()) return false
        val rtdbAdmins = runCatching {
            val snap = rtdb.getReference("system/appConfig/adminUids").get().await()
            val raw = snap.value
            when (raw) {
                is List<*> -> raw.mapNotNull { it?.toString() }
                is Map<*, *> -> raw.keys.mapNotNull { it?.toString() }
                else -> emptyList()
            }
        }.getOrDefault(emptyList())
        if (rtdbAdmins.contains(uid)) return true
        val fsAdmins = runCatching {
            val doc = db.collection("system").document("appConfig").get().await()
            (doc.get("adminUids") as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
        }.getOrDefault(emptyList())
        return fsAdmins.contains(uid)
    }

    private suspend fun requireAdmin(): String {
        val uid = requireUid()
        check(isCallerAdmin()) { "Admin privileges required for this action." }
        return uid
    }

    fun observeAppAdminConfig(): Flow<AppAdminConfig> {
        val rtdbFlow = callbackFlow {
            val ref = rtdb.getReference("system/appConfig")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val map = snapshot.toStringAnyMap()
                    trySend(if (map != null) FirestoreMappers.mapToAppAdminConfig(map) else AppAdminConfig())
                }

                override fun onCancelled(error: DatabaseError) {
                    trySend(AppAdminConfig())
                }
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
        val fsFlow = db.collection("system").document("appConfig")
            .snapshots()
            .map { doc ->
                if (doc.exists()) FirestoreMappers.mapToAppAdminConfig(doc.data ?: emptyMap()) else AppAdminConfig()
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(AppAdminConfig())
            }
        return combine(rtdbFlow, fsFlow) { rCfg, fCfg ->
            if (fCfg.updatedAtMillis > rCfg.updatedAtMillis) fCfg else rCfg
        }
    }

    suspend fun fetchAppAdminConfigOnce(): AppAdminConfig {
        val rtdbCfg = withTimeoutOrNull(3_000L) {
            runCatching {
                rtdb.getReference("system/appConfig").get().await().toStringAnyMap()?.let {
                    FirestoreMappers.mapToAppAdminConfig(it)
                }
            }.getOrNull()
        }
        val fsCfg = withTimeoutOrNull(3_000L) {
            runCatching {
                val doc = db.collection("system").document("appConfig").get().await()
                if (doc.exists()) FirestoreMappers.mapToAppAdminConfig(doc.data ?: emptyMap()) else null
            }.getOrNull()
        }
        return when {
            rtdbCfg != null && fsCfg != null -> if (fsCfg.updatedAtMillis > rtdbCfg.updatedAtMillis) fsCfg else rtdbCfg
            rtdbCfg != null -> rtdbCfg
            fsCfg != null -> fsCfg
            else -> AppAdminConfig()
        }
    }

    suspend fun updateAppAdminConfig(patch: Map<String, Any?>): Result<Unit> = try {
        val adminUid = requireAdmin()
        val nowMs = System.currentTimeMillis()
        val fullPatch = HashMap<String, Any?>(patch).apply {
            put("updatedAtMillis", nowMs)
            put("updatedBy", auth.currentUser?.email ?: adminUid)
        }
        val (rtdbRes, fsRes) = coroutineScope {
            val rDef = async {
                runCatching { rtdb.getReference("system/appConfig").updateChildren(fullPatch).await() }
            }
            val fDef = async {
                runCatching {
                    val cleanFs = fullPatch.filterValues { it != null }.mapValues { it.value!! }
                    db.collection("system").document("appConfig").set(cleanFs, SetOptions.merge()).await()
                }
            }
            rDef.await() to fDef.await()
        }
        if (rtdbRes.isFailure && fsRes.isFailure) {
            throw (rtdbRes.exceptionOrNull() ?: fsRes.exceptionOrNull()!!)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "system/appConfig")
        Result.failure(e)
    }

    fun observeAllReports(): Flow<List<ContentReport>> {
        val rtdbFlow = callbackFlow {
            val ref = rtdb.getReference("reports")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = snapshot.children.mapNotNull { child ->
                        val map = child.toStringAnyMap() ?: return@mapNotNull null
                        FirestoreMappers.mapToContentReport(child.key.orEmpty(), map)
                    }
                    trySend(list)
                }

                override fun onCancelled(error: DatabaseError) {
                    // Non-fatal
                }
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
        val fsFlow = db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.data?.let { FirestoreMappers.mapToContentReport(doc.id, it) }
                }
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(emptyList())
            }
        return combine(rtdbFlow, fsFlow) { rtdbList, fsList ->
            (rtdbList + fsList)
                .filter { it.id.isNotBlank() }
                .distinctBy { it.id }
                .sortedByDescending { it.createdAtMillis }
        }
    }

    suspend fun updateReportStatus(reportId: String, status: String): Result<Unit> = try {
        requireAdmin()
        val cleanStatus = status.trim().lowercase().ifBlank { "resolved" }
        val (r, f) = coroutineScope {
            val rDef = async {
                runCatching { rtdb.getReference("reports").child(reportId).child("status").setValue(cleanStatus).await() }
            }
            val fDef = async {
                runCatching {
                    db.collection("reports").document(reportId).set(mapOf("status" to cleanStatus), SetOptions.merge()).await()
                }
            }
            rDef.await() to fDef.await()
        }
        if (r.isFailure && f.isFailure) throw (r.exceptionOrNull() ?: f.exceptionOrNull()!!)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
        Result.failure(e)
    }

    suspend fun deleteReport(reportId: String): Result<Unit> = try {
        requireAdmin()
        runCatching { rtdb.getReference("reports").child(reportId).removeValue().await() }
        runCatching { db.collection("reports").document(reportId).delete().await() }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "reports/$reportId")
        Result.failure(e)
    }

    suspend fun clearResolvedReports(): Result<Int> = try {
        requireAdmin()
        val ids = mutableSetOf<String>()
        runCatching {
            val snap = rtdb.getReference("reports").get().await()
            snap.children.forEach { child ->
                val status = (child.child("status").value as? String).orEmpty().lowercase()
                if (status == "resolved" || status == "dismissed") {
                    child.key?.let { ids.add(it) }
                }
            }
            if (ids.isNotEmpty()) {
                val updates = ids.associateWith<String, Any?> { null }
                rtdb.getReference("reports").updateChildren(updates).await()
            }
        }
        runCatching {
            val fsSnap = db.collection("reports").get().await()
            val toDelete = fsSnap.documents.filter {
                val s = it.getString("status").orEmpty().lowercase()
                s == "resolved" || s == "dismissed"
            }
            toDelete.forEach { ids.add(it.id) }
            toDelete.chunked(300).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
        Result.success(ids.size)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "reports/clearResolved")
        Result.failure(e)
    }

    suspend fun adminUpdateUserFields(targetUid: String, fields: Map<String, Any?>): Result<Unit> = try {
        requireAdmin()
        val cleanUid = targetUid.trim()
        require(cleanUid.isNotBlank()) { "Target user ID required." }
        val nowMs = System.currentTimeMillis()
        val rtdbPatch = HashMap<String, Any?>(fields).apply {
            put("statsUpdatedAtMillis", nowMs)
        }
        val fsPatch = rtdbPatch.filterValues { it != null }.mapValues { it.value!! }
        val (r, f) = coroutineScope {
            val rDef = async { runCatching { rtdb.getReference("users").child(cleanUid).updateChildren(rtdbPatch).await() } }
            val fDef = async { runCatching { db.collection("users").document(cleanUid).set(fsPatch, SetOptions.merge()).await() } }
            rDef.await() to fDef.await()
        }
        if (r.isFailure && f.isFailure) throw (r.exceptionOrNull() ?: f.exceptionOrNull()!!)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
        Result.failure(e)
    }

    suspend fun adminBulkUpdateUsers(
        targetUsers: List<UserProfile>,
        followersDelta: Long = 0L,
        viewsDelta: Long = 0L,
        likesDelta: Long = 0L,
        grantVerified: Boolean? = null,
        unbanAll: Boolean = false
    ): Result<Int> = try {
        requireAdmin()
        val nowMs = System.currentTimeMillis()
        var updatedCount = 0
        targetUsers.forEach { user ->
            val uid = user.resolvedUid
            if (uid.isBlank()) return@forEach
            val patch = mutableMapOf<String, Any?>(
                "statsUpdatedAtMillis" to nowMs
            )
            if (followersDelta != 0L) {
                patch["followersCount"] = (user.resolvedFollowersCount + followersDelta).coerceAtLeast(0L)
                patch["followersOverride"] = true
            }
            if (viewsDelta != 0L) {
                patch["totalViews"] = (user.totalViews + viewsDelta).coerceAtLeast(0L)
            }
            if (likesDelta != 0L) {
                patch["totalLikesReceived"] = (user.totalLikesReceived + likesDelta).coerceAtLeast(0L)
            }
            if (grantVerified != null) {
                patch["isVerified"] = grantVerified
            }
            if (unbanAll && user.isBanned) {
                patch["isBanned"] = false
                patch["banReason"] = ""
            }
            if (patch.size > 1) {
                val fsPatch = patch.filterValues { it != null }.mapValues { it.value!! }
                runCatching { rtdb.getReference("users").child(uid).updateChildren(patch).await() }
                runCatching { db.collection("users").document(uid).set(fsPatch, SetOptions.merge()).await() }
                updatedCount++
            }
        }
        Result.success(updatedCount)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/bulk")
        Result.failure(e)
    }

    suspend fun adminDeleteAllPostsForUser(targetUid: String): Result<Int> = try {
        requireAdmin()
        val uid = targetUid.trim()
        require(uid.isNotBlank()) { "Target user ID required." }
        val targetIds = java.util.Collections.synchronizedSet(linkedSetOf<String>())
        val resetUserStats = mapOf<String, Any>(
            "postsCount" to 0L,
            "totalViews" to 0L,
            "watchTimeMinutes" to 0L,
            "totalLikesReceived" to 0L,
            "statsUpdatedAtMillis" to System.currentTimeMillis()
        )
        coroutineScope {
            val rtdbJob = async {
                withTimeoutOrNull(8_000L) {
                    runCatching {
                        val rtdbIds = mutableListOf<String>()
                        val rtdbSnap = rtdb.getReference("posts").get().await()
                        rtdbSnap.children.forEach { child ->
                            val id = child.key.orEmpty()
                            val map = child.toStringAnyMap() ?: return@forEach
                            val author = ((map["userId"] as? String)
                                ?: (map["authorId"] as? String)
                                ?: (map["author_id"] as? String)).orEmpty()
                            if (id.isNotBlank() && author == uid) {
                                rtdbIds.add(id)
                                targetIds.add(id)
                            }
                        }
                        rtdbIds.chunked(100).forEach { chunk ->
                            val updates = chunk.associateWith<String, Any?> { null }
                            runCatching { rtdb.getReference("posts").updateChildren(updates).await() }
                        }
                        runCatching { rtdb.getReference("users").child(uid).updateChildren(resetUserStats).await() }
                    }
                }
            }
            val fsJob = async {
                withTimeoutOrNull(8_000L) {
                    runCatching {
                        val fsDocRefs = linkedMapOf<String, com.google.firebase.firestore.DocumentReference>()
                        val qSnaps = coroutineScope {
                            listOf("userId", "authorId", "author_id").map { field ->
                                async {
                                    runCatching {
                                        db.collection("posts").whereEqualTo(field, uid).get().await()
                                    }.getOrNull()
                                }
                            }.mapNotNull { it.await() }
                        }
                        qSnaps.forEach { snap ->
                            snap.documents.forEach { doc ->
                                targetIds.add(doc.id)
                                fsDocRefs[doc.id] = doc.reference
                            }
                        }
                        fsDocRefs.values.toList().chunked(350).forEach { chunk ->
                            val batch = db.batch()
                            chunk.forEach { ref -> batch.delete(ref) }
                            runCatching { batch.commit().await() }
                        }
                        runCatching { db.collection("users").document(uid).set(resetUserStats, SetOptions.merge()).await() }
                    }
                }
            }
            rtdbJob.await()
            fsJob.await()
        }
        Result.success(targetIds.size)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "posts/adminUser/$targetUid")
        Result.failure(e)
    }

    suspend fun adminUpdatePostFields(postId: String, fields: Map<String, Any?>): Result<Unit> = try {
        requireAdmin()
        val cleanId = postId.trim()
        require(cleanId.isNotBlank()) { "Post ID required." }
        val nowMs = System.currentTimeMillis()
        val rtdbPatch = HashMap<String, Any?>(fields).apply {
            put("statsUpdatedAtMillis", nowMs)
        }
        val fsPatch = rtdbPatch.filterValues { it != null }.mapValues { it.value!! }
        val (r, f) = coroutineScope {
            val rDef = async { runCatching { rtdb.getReference("posts").child(cleanId).updateChildren(rtdbPatch).await() } }
            val fDef = async { runCatching { db.collection("posts").document(cleanId).set(fsPatch, SetOptions.merge()).await() } }
            rDef.await() to fDef.await()
        }
        if (r.isFailure && f.isFailure) throw (r.exceptionOrNull() ?: f.exceptionOrNull()!!)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
        Result.failure(e)
    }

    suspend fun adminBulkUpdatePosts(
        posts: List<PostItem>,
        visibility: String? = null,
        likesDelta: Long = 0L,
        viewsDelta: Long = 0L
    ): Result<Int> = try {
        requireAdmin()
        val nowMs = System.currentTimeMillis()
        var count = 0
        posts.forEach { post ->
            val pid = post.resolvedPostId
            if (pid.isBlank()) return@forEach
            val patch = mutableMapOf<String, Any?>(
                "statsUpdatedAtMillis" to nowMs
            )
            if (!visibility.isNullOrBlank()) {
                patch["visibility"] = visibility
            }
            if (likesDelta != 0L) {
                patch["likesCount"] = (post.likesCount + likesDelta).coerceAtLeast(0L)
                patch["likesOverride"] = true
            }
            if (viewsDelta != 0L) {
                patch["viewsCount"] = (post.viewsCount + viewsDelta).coerceAtLeast(0L)
            }
            if (patch.size > 1) {
                val fsPatch = patch.filterValues { it != null }.mapValues { it.value!! }
                runCatching { rtdb.getReference("posts").child(pid).updateChildren(patch).await() }
                runCatching { db.collection("posts").document(pid).set(fsPatch, SetOptions.merge()).await() }
                count++
            }
        }
        Result.success(count)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "posts/bulk")
        Result.failure(e)
    }

    suspend fun adminEndGroupVoiceCall(groupId: String): Result<Unit> = try {
        requireAdmin()
        val cleanId = groupId.trim()
        require(cleanId.isNotBlank())
        runCatching {
            rtdb.getReference("voiceRooms").child(cleanId).child("participants").removeValue().await()
        }.getOrThrow()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "voiceRooms/$groupId")
        Result.failure(e)
    }

    suspend fun adminClearGroupChat(groupId: String): Result<Unit> = try {
        requireAdmin()
        val cleanId = groupId.trim()
        require(cleanId.isNotBlank())
        val nowMs = System.currentTimeMillis()
        runCatching { rtdb.getReference("groupMessages").child(cleanId).removeValue().await() }
        runCatching {
            rtdb.getReference("groups").child(cleanId).updateChildren(
                mapOf("lastMessagePreview" to "Chat cleared by Admin", "updatedAt" to nowMs)
            ).await()
        }
        runCatching {
            val groupRef = db.collection("groups").document(cleanId)
            val msgs = groupRef.collection("messages").limit(300).get().await()
            if (!msgs.isEmpty) {
                val batch = db.batch()
                msgs.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            groupRef.set(
                mapOf("lastMessagePreview" to "Chat cleared by Admin", "updatedAt" to FieldValue.serverTimestamp()),
                SetOptions.merge()
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "groups/$groupId/messages")
        Result.failure(e)
    }

    suspend fun adminRecalculateCreatorStats(
        creators: List<UserProfile>,
        posts: List<PostItem>
    ): Result<Int> = try {
        requireAdmin()
        val byAuthor = posts.groupBy { it.resolvedAuthorId }
        val nowMs = System.currentTimeMillis()
        var count = 0
        creators.forEach { user ->
            val uid = user.resolvedUid
            if (uid.isBlank()) return@forEach
            val authored = byAuthor[uid].orEmpty()
            val totalViews = authored.sumOf { it.viewsCount }
            val totalLikes = authored.sumOf { it.likesCount }
            val totalWatch = authored.sumOf { it.watchTimeMinutes }
            val patch = mapOf<String, Any>(
                "totalViews" to totalViews,
                "totalLikesReceived" to totalLikes,
                "watchTimeMinutes" to totalWatch,
                "statsUpdatedAtMillis" to nowMs
            )
            runCatching { rtdb.getReference("users").child(uid).updateChildren(patch).await() }
            runCatching { db.collection("users").document(uid).set(patch, SetOptions.merge()).await() }
            count++
        }
        Result.success(count)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/recalculate")
        Result.failure(e)
    }

    private data class FetchPageTuple(
        val primary: Result<QuerySnapshot?>,
        val rtdb: Result<List<PostItem>>?,
        val tg: Result<List<PostItem>>?,
        val wipedAtMs: Long
    )

    companion object {
        const val FEED_PAGE_SIZE = 5
    }
}
