package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GroupVoiceEngine
import com.example.data.CartEntry
import com.example.data.CloudinaryUploader
import com.example.data.CommentItem
import com.example.data.GroupMessage
import com.example.data.GroupRoom
import com.example.data.OrderRecord
import com.example.data.PostItem
import com.example.data.ProductItem
import com.example.data.StoryItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VesperRepository
import com.example.data.VesperSettingsStore
import com.example.data.VoiceParticipant
import com.example.media.VideoCompressionEngine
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
    private val uploader: CloudinaryUploader,
    private val compressor: VideoCompressionEngine,
    private val settingsStore: VesperSettingsStore,
    private val voiceEngine: GroupVoiceEngine,
    val currentUserId: String
) : ViewModel() {

    val uploadPreset: StateFlow<String> = settingsStore.uploadPresetFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), VesperSettingsStore.DEFAULT_UPLOAD_PRESET)

    val cloudinaryApiKey: StateFlow<String> = settingsStore.cloudinaryApiKeyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")

    val cloudinaryApiSecret: StateFlow<String> = settingsStore.cloudinaryApiSecretFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")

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
    }

    val storiesState: StateFlow<UiState<List<StoryItem>>> = repository.observeActiveStories()
        .toUiState("stories")

    val postsState: StateFlow<UiState<List<PostItem>>> = repository.observePosts()
        .toUiState("posts")

    val userPostsState: StateFlow<UiState<List<PostItem>>> = repository.observeUserPosts(currentUserId)
        .toUiState("userPosts")

    val reelsState: StateFlow<UiState<List<PostItem>>> = postsState.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(
                state.data.filter { it.isReel || it.mediaType == "video" }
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

    val commentsState: StateFlow<UiState<List<CommentItem>>> = _activeCommentPostId
        .flatMapLatest { postId ->
            if (postId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeComments(postId)
                    .map<List<CommentItem>, UiState<List<CommentItem>>> { UiState.Success(it) }
                    .catch { err ->
                        val msg = unwrapOrThrowCancellation(err, "comments")
                        emit(UiState.Error(msg))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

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
    }

    fun closeComments() {
        _activeCommentPostId.value = null
    }

    fun saveSettings(
        preset: String,
        apiKey: String,
        apiSecret: String,
        webClientId: String
    ) {
        viewModelScope.launch {
            settingsStore.saveUploadPreset(preset)
            settingsStore.saveCloudinaryCredentials(apiKey, apiSecret)
            settingsStore.saveGoogleWebClientId(webClientId)
            _actionMessage.value = "Cloud settings updated."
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
                .onSuccess { _actionMessage.value = "Video deleted from your account." }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to delete post."
                }
        }
    }

    fun toggleLike(post: PostItem, forceLike: Boolean? = null) {
        viewModelScope.launch {
            repository.togglePostLike(post.id, forceLike).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update like."
            }
        }
    }

    fun sendComment(postId: String, text: String, onResult: (Result<Unit>) -> Unit = {}) {
        val profile = currentResolvedProfile()
        viewModelScope.launch {
            val res = repository.addComment(postId, profile, text)
            res.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Unable to post comment."
            }
            onResult(res)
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
            val uploadRes = uploader.uploadAudioFile(
                file = file,
                uploadPreset = uploadPreset.value,
                folder = "vesper/voice_notes",
                apiKey = cloudinaryApiKey.value,
                apiSecret = cloudinaryApiSecret.value
            )
            file.delete()
            uploadRes.onSuccess { result ->
                repository.sendGroupMessage(
                    groupId = groupId,
                    user = profile,
                    text = "",
                    audioUrl = result.secureUrl,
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
        productCategory: String,
        presetOverride: String,
        apiKeyOverride: String,
        apiSecretOverride: String
    ) {
        viewModelScope.launch {
            val activePreset = presetOverride.trim()
            if (activePreset != uploadPreset.value) {
                settingsStore.saveUploadPreset(activePreset)
            }
            val activeKey = apiKeyOverride.trim()
            val activeSecret = apiSecretOverride.trim()
            if (activeKey != cloudinaryApiKey.value || activeSecret != cloudinaryApiSecret.value) {
                settingsStore.saveCloudinaryCredentials(activeKey, activeSecret)
            }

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
                    "Compressed $origSizeLabel → $finalSizeLabel • Uploading..."
                } else {
                    "Uploading $finalSizeLabel to Cloudinary..."
                }

                _uploadStatus.value = UploadStatus.UploadingMedia(0.03f, uploadDetail)
                val folder = when (targetType) {
                    UploadTargetType.POST_OR_REEL -> if (isReel || prepared.isVideo) "vesper/reels" else "vesper/posts"
                    UploadTargetType.STORY_24H -> "vesper/stories"
                    UploadTargetType.SHOP_PRODUCT -> "vesper/products"
                }

                val uploadResult = uploader.uploadPreparedFile(
                    file = prepared.file,
                    mimeType = prepared.mimeType,
                    uploadPreset = activePreset,
                    folder = folder,
                    apiKey = activeKey,
                    apiSecret = activeSecret,
                    onProgress = { progress ->
                        _uploadStatus.value = UploadStatus.UploadingMedia(progress, uploadDetail)
                    }
                )

                uploadResult.onFailure { err ->
                    _uploadStatus.value = UploadStatus.Error(
                        err.localizedMessage ?: "Cloudinary upload failed."
                    )
                    return@launch
                }

                val cloudMedia = uploadResult.getOrThrow()
                _uploadStatus.value = UploadStatus.PublishingToCloud
                val profile = currentResolvedProfile()

                val publishResult = when (targetType) {
                    UploadTargetType.POST_OR_REEL -> repository.publishPost(
                        user = profile,
                        mediaUrl = cloudMedia.secureUrl,
                        mediaType = if (prepared.isVideo) "video" else cloudMedia.resourceType,
                        isReel = isReel || prepared.isVideo || cloudMedia.resourceType == "video",
                        caption = captionOrDescription
                    )
                    UploadTargetType.STORY_24H -> repository.publishStory(
                        user = profile,
                        mediaUrl = cloudMedia.secureUrl,
                        mediaType = if (prepared.isVideo) "video" else cloudMedia.resourceType,
                        caption = captionOrDescription
                    )
                    UploadTargetType.SHOP_PRODUCT -> repository.publishProduct(
                        user = profile,
                        title = productTitle,
                        description = captionOrDescription,
                        price = productPrice ?: 0.0,
                        category = productCategory,
                        mediaUrl = cloudMedia.secureUrl,
                        mediaType = if (prepared.isVideo) "video" else cloudMedia.resourceType
                    )
                }

                publishResult
                    .onSuccess {
                        val sizeNote = if (prepared.wasCompressed) " ($origSizeLabel → $finalSizeLabel)" else ""
                        _uploadStatus.value = UploadStatus.Success(
                            when (targetType) {
                                UploadTargetType.POST_OR_REEL -> "Published to Feed & your Account$sizeNote!"
                                UploadTargetType.STORY_24H -> "24h Story is live$sizeNote!"
                                UploadTargetType.SHOP_PRODUCT -> "Listed in Vesper Atelier$sizeNote!"
                            }
                        )
                    }
                    .onFailure { err ->
                        _uploadStatus.value = UploadStatus.Error(
                            err.localizedMessage ?: "Failed to save item to Firestore."
                        )
                    }
            } finally {
                runCatching { prepared.file.delete() }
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
            var avatarUrl: String? = null
            if (newAvatarUri != null) {
                val res = uploader.uploadMedia(
                    uri = newAvatarUri,
                    uploadPreset = uploadPreset.value,
                    folder = "vesper/avatars",
                    apiKey = cloudinaryApiKey.value,
                    apiSecret = cloudinaryApiSecret.value,
                    onProgress = {}
                )
                res.onFailure { err ->
                    val msg = err.localizedMessage ?: "Avatar upload failed."
                    _actionMessage.value = msg
                    onResult(Result.failure(err))
                    return@launch
                }
                avatarUrl = res.getOrNull()?.secureUrl
            }
            val updateRes = repository.updateUserProfile(currentUserId, fullName, username, bio, avatarUrl)
            updateRes.onSuccess {
                _actionMessage.value = "Profile updated."
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update profile."
            }
            onResult(updateRes)
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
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
