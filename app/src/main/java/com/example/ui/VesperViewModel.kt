package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GroupVoiceEngine
import com.example.data.CartEntry
import com.example.data.CommentItem
import com.example.data.GroupMessage
import com.example.data.GroupRoom
import com.example.data.OrderRecord
import com.example.data.PostItem
import com.example.data.ProductItem
import com.example.data.StoryItem
import com.example.data.TelegramMediaRefs
import com.example.data.TelegramStorageService
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VesperRepository
import com.example.data.VesperSettingsStore
import com.example.data.VoiceParticipant
import com.example.media.VideoCompressionEngine
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class UploadTargetType {
    POST_OR_REEL,
    STORY_24H,
    SHOP_PRODUCT
}

sealed interface UploadStatus {
    data object Idle : UploadStatus
    data class CompressingMedia(val progress: Float, val detail: String) : UploadStatus
    data class UploadingMedia(val progress: Float, val detail: String = "") : UploadStatus
    data object PublishingToCloud : UploadStatus
    data class Success(val message: String) : UploadStatus
    data class Error(val message: String) : UploadStatus
}

@OptIn(ExperimentalCoroutinesApi::class)
class VesperViewModel(
    private val repository: VesperRepository,
    private val telegramStorage: TelegramStorageService,
    private val compressor: VideoCompressionEngine,
    private val settingsStore: VesperSettingsStore,
    private val voiceEngine: GroupVoiceEngine,
    val currentUserId: String
) : ViewModel() {

    val googleWebClientId: StateFlow<String> = settingsStore.googleWebClientIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")

    val hasPromptedPermissions: StateFlow<Boolean> = settingsStore.hasPromptedPermissionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { err ->
            unwrapOrThrowCancellation(err, "userProfile")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val followingUserIds: StateFlow<Set<String>> = repository.observeFollowing(currentUserId)
        .map { it.toSet() }
        .catch { emit(emptySet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    private val _postsState = MutableStateFlow<UiState<List<PostItem>>>(UiState.Loading)
    val postsState: StateFlow<UiState<List<PostItem>>> = _postsState.asStateFlow()

    private val _isLoadingMorePosts = MutableStateFlow(false)
    val isLoadingMorePosts: StateFlow<Boolean> = _isLoadingMorePosts.asStateFlow()

    private val _hasMorePosts = MutableStateFlow(true)
    val hasMorePosts: StateFlow<Boolean> = _hasMorePosts.asStateFlow()

    private var lastPostCursor: DocumentSnapshot? = null
    private var isFetchingPosts = false

    init {
        viewModelScope.launch {
            val authUser = com.example.data.FirebaseBootstrap.auth.currentUser
            if (authUser != null && authUser.uid == currentUserId) {
                repository.ensureUserProfileExists(
                    uid = currentUserId,
                    fallbackFullName = authUser.displayName ?: "",
                    fallbackEmail = authUser.email ?: "",
                    fallbackAvatarUrl = authUser.photoUrl?.toString() ?: ""
                )
            }
        }
        refreshFeed()
    }

    val storiesState: StateFlow<UiState<List<StoryItem>>> = repository.observeActiveStories()
        .toUiState("stories")

    val userPostsState: StateFlow<UiState<List<PostItem>>> = repository.observeUserPosts(currentUserId)
        .toUiState("userPosts")

    val reelsState: StateFlow<UiState<List<PostItem>>> = postsState.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(
                state.data.filter { it.isReel || it.resolvedMediaType == "video" }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val productsState: StateFlow<UiState<List<ProductItem>>> = repository.observeProducts()
        .toUiState("products")

    val ordersState: StateFlow<UiState<List<OrderRecord>>> = repository.observeUserOrders(currentUserId)
        .toUiState("orders")

    // Groups & Live Voice Lounge
    val groupsState: StateFlow<UiState<List<GroupRoom>>> = repository.observeGroups()
        .toUiState("groups")

    private val _selectedGroup = MutableStateFlow<GroupRoom?>(null)
    val selectedGroup: StateFlow<GroupRoom?> = _selectedGroup.asStateFlow()

    val groupMessagesState: StateFlow<UiState<List<GroupMessage>>> = _selectedGroup
        .flatMapLatest { room ->
            if (room == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeGroupMessages(room.id)
                    .map<List<GroupMessage>, UiState<List<GroupMessage>>> { UiState.Success(it) }
                    .catch { err ->
                        val msg = unwrapOrThrowCancellation(err, "groupMessages")
                        emit(UiState.Error(msg))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val activeVoiceGroupId: StateFlow<String?> = voiceEngine.activeGroupId
    val voiceParticipants: StateFlow<List<VoiceParticipant>> = voiceEngine.participants
    val isVoiceMuted: StateFlow<Boolean> = voiceEngine.isMuted
    val isSpeakerOn: StateFlow<Boolean> = voiceEngine.isSpeakerOn
    val localSpeakingLevel: StateFlow<Float> = voiceEngine.localSpeakingLevel

    private val _isRecordingVoiceNote = MutableStateFlow(false)
    val isRecordingVoiceNote: StateFlow<Boolean> = _isRecordingVoiceNote.asStateFlow()

    private val _activeCommentPostId = MutableStateFlow<String?>(null)
    val activeCommentPostId: StateFlow<String?> = _activeCommentPostId.asStateFlow()

    private val _commentsState = MutableStateFlow<UiState<List<CommentItem>>>(UiState.Success(emptyList()))
    val commentsState: StateFlow<UiState<List<CommentItem>>> = _commentsState.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartEntry>>(emptyList())
    val cartItems: StateFlow<List<CartEntry>> = _cartItems.asStateFlow()

    val cartTotalCount: StateFlow<Int> = _cartItems.map { list ->
        list.sumOf { it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val cartTotalPrice: StateFlow<Double> = _cartItems.map { list ->
        list.sumOf { it.product.price * it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0.0)

    private val _uploadStatus = MutableStateFlow<UploadStatus>(UploadStatus.Idle)
    val uploadStatus: StateFlow<UploadStatus> = _uploadStatus.asStateFlow()

    private val _isMuted = MutableStateFlow(true)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun refreshFeed() {
        if (isFetchingPosts) return
        viewModelScope.launch {
            isFetchingPosts = true
            if (_postsState.value !is UiState.Success) {
                _postsState.value = UiState.Loading
            }
            val result = repository.fetchPostsPage(
                pageSize = VesperRepository.FEED_PAGE_SIZE,
                startAfterDoc = null
            )
            result.onSuccess { page ->
                lastPostCursor = page.lastVisibleSnapshot
                _hasMorePosts.value = page.hasMore
                _postsState.value = UiState.Success(page.posts)
            }.onFailure { err ->
                if (_postsState.value !is UiState.Success) {
                    _postsState.value = UiState.Error(
                        err.localizedMessage ?: "Unable to sync feed posts."
                    )
                } else {
                    _actionMessage.value = err.localizedMessage ?: "Failed to refresh feed."
                }
            }
            isFetchingPosts = false
        }
    }

    fun loadMorePosts() {
        if (isFetchingPosts || !_hasMorePosts.value) return
        val cursor = lastPostCursor ?: return
        val currentList = (_postsState.value as? UiState.Success)?.data ?: return

        viewModelScope.launch {
            isFetchingPosts = true
            _isLoadingMorePosts.value = true
            val result = repository.fetchPostsPage(
                pageSize = VesperRepository.FEED_PAGE_SIZE,
                startAfterDoc = cursor
            )
            result.onSuccess { page ->
                lastPostCursor = page.lastVisibleSnapshot ?: lastPostCursor
                _hasMorePosts.value = page.hasMore
                val merged = (currentList + page.posts).distinctBy { it.resolvedPostId }
                _postsState.value = UiState.Success(merged)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Unable to load more posts."
            }
            _isLoadingMorePosts.value = false
            isFetchingPosts = false
        }
    }

    fun toggleGlobalMute() {
        _isMuted.value = !_isMuted.value
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun resetUploadStatus() {
        _uploadStatus.value = UploadStatus.Idle
    }

    fun openCommentsForPost(postId: String) {
        _activeCommentPostId.value = postId
        _commentsState.value = UiState.Loading
        viewModelScope.launch {
            val loadedPost = (_postsState.value as? UiState.Success)?.data
                ?.firstOrNull { it.resolvedPostId == postId }
                ?: repository.getPostOnce(postId)
            val msgId = loadedPost?.telegramCommentMessageId ?: 0L
            if (msgId <= 0L) {
                _commentsState.value = UiState.Success(emptyList())
                return@launch
            }
            telegramStorage.fetchComments(msgId, postId)
                .onSuccess { list ->
                    _commentsState.value = UiState.Success(list)
                }
                .onFailure { err ->
                    _commentsState.value = UiState.Error(
                        err.localizedMessage ?: "Unable to load comments from Telegram."
                    )
                }
        }
    }

    fun closeComments() {
        _activeCommentPostId.value = null
    }

    fun saveSettings(webClientId: String) {
        viewModelScope.launch {
            settingsStore.saveGoogleWebClientId(webClientId)
            _actionMessage.value = "Settings updated."
        }
    }

    fun markPermissionsPrompted() {
        viewModelScope.launch {
            settingsStore.setHasPromptedPermissions(true)
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess {
                    val current = (_postsState.value as? UiState.Success)?.data
                    if (current != null) {
                        _postsState.value = UiState.Success(current.filterNot { it.resolvedPostId == postId })
                    }
                    _actionMessage.value = "Creation deleted from your account."
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to delete post."
                }
        }
    }

    fun toggleLike(post: PostItem, forceLike: Boolean? = null) {
        val postId = post.resolvedPostId
        if (postId.isBlank()) return
        val currentlyLiked = post.likedBy.contains(currentUserId)
        val shouldLike = forceLike ?: !currentlyLiked
        if (shouldLike != currentlyLiked) {
            updatePostInLoadedFeed(postId) { item ->
                val updatedLikes = if (shouldLike) {
                    (item.likedBy + currentUserId).distinct()
                } else {
                    item.likedBy.filterNot { it == currentUserId }
                }
                item.copy(likedBy = updatedLikes, likesCount = updatedLikes.size.toLong())
            }
        }
        viewModelScope.launch {
            repository.togglePostLike(postId, forceLike).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update like."
            }
        }
    }

    fun toggleFollowUser(targetUserId: String) {
        if (targetUserId.isBlank() || targetUserId == currentUserId) return
        viewModelScope.launch {
            repository.toggleFollowUser(currentUserId, targetUserId).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Unable to update follow."
            }
        }
    }

    fun sendComment(postId: String, text: String, onResult: (Result<Unit>) -> Unit = {}) {
        val profile = currentResolvedProfile()
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            onResult(Result.failure(IllegalArgumentException("Comment cannot be empty.")))
            return
        }

        // Instant optimistic feedback in milliseconds
        val optimisticComment = CommentItem(
            id = "opt_${System.currentTimeMillis()}",
            postId = postId,
            userId = currentUserId,
            username = profile.username,
            userAvatarUrl = profile.avatarUrl,
            text = trimmed,
            createdAtMillis = System.currentTimeMillis()
        )
        val currentComments = (_commentsState.value as? UiState.Success)?.data.orEmpty()
        _commentsState.value = UiState.Success(currentComments + optimisticComment)
        updatePostInLoadedFeed(postId) {
            it.copy(commentsCount = it.commentsCount + 1)
        }
        onResult(Result.success(Unit))

        viewModelScope.launch {
            try {
                val loadedPost = (_postsState.value as? UiState.Success)?.data
                    ?.firstOrNull { it.resolvedPostId == postId }
                    ?: repository.getPostOnce(postId)

                var msgId = loadedPost?.telegramCommentMessageId ?: 0L
                if (msgId <= 0L) {
                    val createdThread = telegramStorage.createCommentThreadMessage()
                    if (createdThread.isSuccess) {
                        msgId = createdThread.getOrDefault(0L)
                        if (msgId > 0L) {
                            repository.attachCommentThreadMessageId(postId, msgId)
                            updatePostInLoadedFeed(postId) { it.copy(telegramCommentMessageId = msgId) }
                        }
                    }
                }

                if (msgId > 0L) {
                    val appendRes = telegramStorage.appendComment(
                        commentMessageId = msgId,
                        postId = postId,
                        user = profile,
                        text = trimmed
                    )
                    appendRes.onSuccess { updatedList ->
                        if (_activeCommentPostId.value == postId) {
                            _commentsState.value = UiState.Success(updatedList)
                        }
                        repository.incrementPostCommentCount(postId, exactCount = updatedList.size.toLong())
                        updatePostInLoadedFeed(postId) {
                            it.copy(
                                telegramCommentMessageId = msgId,
                                commentsCount = updatedList.size.toLong()
                            )
                        }
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Background comment sync caught: ${t.message}", t)
            }
        }
    }

    fun markStoryViewed(story: StoryItem) {
        if (story.viewerIds.contains(currentUserId)) return
        viewModelScope.launch {
            repository.markStoryViewed(story.id)
        }
    }

    // Group Lounge Operations
    fun openGroupRoom(room: GroupRoom) {
        _selectedGroup.value = room
    }

    fun closeGroupRoom() {
        _selectedGroup.value = null
    }

    fun createGroup(name: String, topic: String, onResult: (Result<String>) -> Unit) {
        val profile = currentResolvedProfile()
        viewModelScope.launch {
            val res = repository.createGroup(profile, name, topic)
            res.onSuccess { newId ->
                _selectedGroup.value = GroupRoom(
                    id = newId,
                    name = name.trim(),
                    topic = topic.trim().ifBlank { "Live Voice & Salon Chat" },
                    creatorId = currentUserId,
                    creatorUsername = profile.username
                )
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to create group."
            }
            onResult(res)
        }
    }

    fun sendGroupText(groupId: String, text: String, onResult: (Result<Unit>) -> Unit = {}) {
        val profile = currentResolvedProfile()
        viewModelScope.launch {
            val res = repository.sendGroupMessage(groupId, profile, text)
            res.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to send message."
            }
            onResult(res)
        }
    }

    fun startVoiceNoteRecording(): Boolean {
        val started = voiceEngine.startVoiceNoteRecording()
        _isRecordingVoiceNote.value = started
        if (!started) {
            _actionMessage.value = "Unable to start microphone recording."
        }
        return started
    }

    fun cancelVoiceNoteRecording() {
        voiceEngine.stopVoiceNoteRecording(discard = true)
        _isRecordingVoiceNote.value = false
    }

    fun stopAndSendVoiceNote(groupId: String) {
        val recorded = voiceEngine.stopVoiceNoteRecording(discard = false)
        _isRecordingVoiceNote.value = false
        if (recorded == null) {
            _actionMessage.value = "Hold mic longer to record a voice message."
            return
        }
        val (file, durationSec) = recorded
        val profile = currentResolvedProfile()
        viewModelScope.launch {
            val uploadRes = telegramStorage.uploadAudioFile(
                file = file,
                captionHint = "vesper_voice|@${profile.username}|${durationSec}s"
            )
            file.delete()
            uploadRes.onSuccess { result ->
                repository.sendGroupMessage(
                    groupId = groupId,
                    user = profile,
                    text = "",
                    audioUrl = result.storageRef,
                    audioDurationSec = durationSec
                ).onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to send voice note."
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Voice note upload failed."
            }
        }
    }

    fun joinVoiceRoom(groupId: String) {
        voiceEngine.joinVoiceRoom(groupId, currentUserId, currentResolvedProfile())
    }

    fun toggleVoiceMute() = voiceEngine.toggleMute()
    fun toggleVoiceSpeaker() = voiceEngine.toggleSpeakerphone()
    fun leaveVoiceRoom() = voiceEngine.leaveVoiceRoom()

    fun addToCart(product: ProductItem) {
        val current = _cartItems.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.product.id == product.id }
        if (existingIdx >= 0) {
            val item = current[existingIdx]
            current[existingIdx] = item.copy(quantity = item.quantity + 1)
        } else {
            current.add(CartEntry(product = product, quantity = 1))
        }
        _cartItems.value = current
        _actionMessage.value = "Added ${product.title} to your Atelier Bag."
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        val current = _cartItems.value.mapNotNull { entry ->
            if (entry.product.id == productId) {
                val next = entry.quantity + delta
                if (next <= 0) null else entry.copy(quantity = next)
            } else entry
        }
        _cartItems.value = current
    }

    fun checkoutBag(shippingAddress: String, onResult: (Result<String>) -> Unit) {
        val items = _cartItems.value
        if (items.isEmpty()) {
            onResult(Result.failure(IllegalStateException("Your shopping bag is empty.")))
            return
        }
        val profile = currentResolvedProfile()
        viewModelScope.launch {
            val res = repository.placeOrder(profile, shippingAddress, items)
            res.onSuccess { orderId ->
                _cartItems.value = emptyList()
                _actionMessage.value = "Order confirmed (#${orderId.take(6).uppercase()})."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Order checkout failed."
            }
            onResult(res)
        }
    }

    fun uploadAndPublish(
        mediaUri: Uri,
        isVideoHint: Boolean?,
        targetType: UploadTargetType,
        captionOrDescription: String,
        isReel: Boolean,
        productTitle: String,
        productPrice: Double?,
        productCategory: String
    ) {
        viewModelScope.launch {
            try {
                _uploadStatus.value = UploadStatus.CompressingMedia(
                    progress = 0.02f,
                    detail = "Preparing media..."
                )

                val prepared = compressor.prepareMediaForUpload(
                    uri = mediaUri,
                    isVideoHint = isVideoHint,
                    onCompressionProgress = { progress, detail ->
                        _uploadStatus.value = UploadStatus.CompressingMedia(progress, detail)
                    }
                ).getOrElse { err ->
                    _uploadStatus.value = UploadStatus.Error(
                        err.localizedMessage ?: "Unable to prepare selected video/photo."
                    )
                    return@launch
                }

                try {
                    val finalSizeLabel = VideoCompressionEngine.formatMb(prepared.finalBytes)
                    val origSizeLabel = VideoCompressionEngine.formatMb(prepared.originalBytes)
                    val uploadDetail = if (prepared.wasCompressed) {
                        "Optimized $origSizeLabel → $finalSizeLabel • Sending..."
                    } else {
                        "Sending $finalSizeLabel to cloud..."
                    }

                    _uploadStatus.value = UploadStatus.UploadingMedia(0.03f, uploadDetail)
                    val profile = currentResolvedProfile()
                    val tag = when (targetType) {
                        UploadTargetType.POST_OR_REEL -> "vesper_post|@${profile.username}"
                        UploadTargetType.STORY_24H -> "vesper_story|@${profile.username}"
                        UploadTargetType.SHOP_PRODUCT -> "vesper_product|$productTitle"
                    }

                    val uploadResult = telegramStorage.uploadPreparedMedia(
                        prepared = prepared,
                        captionHint = tag,
                        onProgress = { progress ->
                            _uploadStatus.value = UploadStatus.UploadingMedia(progress, uploadDetail)
                        }
                    )

                    uploadResult.onFailure { err ->
                        _uploadStatus.value = UploadStatus.Error(
                            err.localizedMessage ?: "Telegram media upload failed."
                        )
                        return@launch
                    }

                    val tgMedia = uploadResult.getOrThrow()
                    _uploadStatus.value = UploadStatus.PublishingToCloud
                    val finalMediaType = if (prepared.isVideo) "video" else tgMedia.resourceType

                    when (targetType) {
                        UploadTargetType.POST_OR_REEL -> {
                            val commentThreadRes = telegramStorage.createCommentThreadMessage()
                            val commentMessageId = commentThreadRes.getOrDefault(0L)
                            val publishRes = repository.publishPost(
                                user = profile,
                                telegramMediaFileId = tgMedia.fileId,
                                telegramThumbFileId = tgMedia.thumbnailFileId,
                                telegramCommentMessageId = commentMessageId,
                                mediaType = finalMediaType,
                                isReel = isReel || prepared.isVideo || finalMediaType == "video",
                                caption = captionOrDescription
                            )
                            publishRes.onSuccess { createdPost ->
                                val current = (_postsState.value as? UiState.Success)?.data.orEmpty()
                                _postsState.value = UiState.Success(
                                    (listOf(createdPost) + current).distinctBy { it.resolvedPostId }
                                )
                                val sizeNote = if (prepared.wasCompressed) " ($origSizeLabel → $finalSizeLabel)" else ""
                                _uploadStatus.value = UploadStatus.Success("Published to Feed & your Account$sizeNote!")
                            }.onFailure { err ->
                                _uploadStatus.value = UploadStatus.Error(
                                    err.localizedMessage ?: "Failed to index post in Firestore."
                                )
                            }
                        }

                        UploadTargetType.STORY_24H -> {
                            repository.publishStory(
                                user = profile,
                                telegramMediaFileId = tgMedia.fileId,
                                mediaType = finalMediaType,
                                caption = captionOrDescription
                            ).onSuccess {
                                val sizeNote = if (prepared.wasCompressed) " ($origSizeLabel → $finalSizeLabel)" else ""
                                _uploadStatus.value = UploadStatus.Success("24h Story is live$sizeNote!")
                            }.onFailure { err ->
                                _uploadStatus.value = UploadStatus.Error(
                                    err.localizedMessage ?: "Failed to index story in Firestore."
                                )
                            }
                        }

                        UploadTargetType.SHOP_PRODUCT -> {
                            repository.publishProduct(
                                user = profile,
                                title = productTitle,
                                description = captionOrDescription,
                                price = productPrice ?: 0.0,
                                category = productCategory,
                                telegramMediaFileId = tgMedia.fileId,
                                telegramThumbFileId = tgMedia.thumbnailFileId,
                                mediaType = finalMediaType
                            ).onSuccess {
                                val sizeNote = if (prepared.wasCompressed) " ($origSizeLabel → $finalSizeLabel)" else ""
                                _uploadStatus.value = UploadStatus.Success("Listed in Vesper Atelier$sizeNote!")
                            }.onFailure { err ->
                                _uploadStatus.value = UploadStatus.Error(
                                    err.localizedMessage ?: "Failed to index product in Firestore."
                                )
                            }
                        }
                    }
                } finally {
                    runCatching { prepared.file?.delete() }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Unhandled exception in uploadAndPublish", t)
                _uploadStatus.value = UploadStatus.Error(t.localizedMessage ?: "An unexpected error occurred during upload.")
            }
        }
    }

    fun updateProfile(
        fullName: String,
        username: String,
        bio: String,
        newAvatarUri: Uri?,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            try {
                var newProfilePicFileId: String? = null
                if (newAvatarUri != null) {
                    val res = telegramStorage.uploadMedia(
                        uri = newAvatarUri,
                        isVideoHint = false,
                        captionHint = "vesper_avatar|$currentUserId",
                        onProgress = {}
                    )
                    res.onFailure { err ->
                        val msg = err.localizedMessage ?: "Avatar upload failed."
                        _actionMessage.value = msg
                        onResult(Result.failure(err))
                        return@launch
                    }
                    newProfilePicFileId = res.getOrNull()?.fileId
                }
                val updateRes = repository.updateUserProfile(
                    uid = currentUserId,
                    fullName = fullName,
                    username = username,
                    bio = bio,
                    profilePicFileId = newProfilePicFileId
                )
                updateRes.onSuccess {
                    _actionMessage.value = "Profile updated."
                }.onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to update profile."
                }
                onResult(updateRes)
            } catch (t: Throwable) {
                Log.e(TAG, "Unhandled exception in updateProfile", t)
                _actionMessage.value = t.localizedMessage ?: "Profile update failed."
                onResult(Result.failure(t))
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }

    private fun updatePostInLoadedFeed(postId: String, transform: (PostItem) -> PostItem) {
        val current = (_postsState.value as? UiState.Success)?.data ?: return
        _postsState.value = UiState.Success(
            current.map { item -> if (item.resolvedPostId == postId) transform(item) else item }
        )
    }

    private fun currentResolvedProfile(): UserProfile {
        val loaded = userProfile.value
        if (loaded != null) return loaded
        val authUser = com.example.data.FirebaseBootstrap.auth.currentUser
        return UserProfile(
            id = currentUserId,
            uid = currentUserId,
            fullName = authUser?.displayName ?: "Vesper Member",
            username = authUser?.email?.substringBefore("@") ?: "member",
            email = authUser?.email.orEmpty(),
            avatarUrl = authUser?.photoUrl?.toString().orEmpty()
        )
    }

    private fun <T> Flow<T>.toUiState(streamName: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { err ->
                val msg = unwrapOrThrowCancellation(err, streamName)
                emit(UiState.Error(msg))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private fun unwrapOrThrowCancellation(error: Throwable, streamName: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $streamName", rootError)
        return rootError.localizedMessage ?: "Unable to sync $streamName."
    }

    private companion object {
        const val TAG = "VesperVM"
    }
}
