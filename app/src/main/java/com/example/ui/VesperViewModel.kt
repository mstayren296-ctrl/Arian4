package com.example.ui

import android.app.Application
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
import com.example.data.ResolvedTelegramConfig
import com.example.data.StoryItem
import com.example.data.TelegramConfigResolver
import com.example.data.TelegramMediaCache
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class UploadTargetType {
    LONG_VIDEO,
    SHORT_VIDEO,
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
    private val mediaCache: TelegramMediaCache,
    val currentUserId: String
) : ViewModel() {

    val googleWebClientId: StateFlow<String> = settingsStore.googleWebClientIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")

    val telegramBotToken: StateFlow<String> = settingsStore.telegramBotTokenFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")

    val telegramChannelId: StateFlow<String> = settingsStore.telegramChannelIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ResolvedTelegramConfig.DEFAULT_CHANNEL_ID)

    val hasPromptedPermissions: StateFlow<Boolean> = settingsStore.hasPromptedPermissionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { err ->
            unwrapOrThrowCancellation(err, "userProfile")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val allCreatorsState: StateFlow<UiState<List<UserProfile>>> = repository.observeAllCreators()
        .toUiState("creators")

    val followingUserIds: StateFlow<Set<String>> = repository.observeFollowing(currentUserId)
        .map { it.toSet() }
        .catch { emit(emptySet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    private val _postsState = MutableStateFlow<UiState<List<PostItem>>>(UiState.Loading)
    val postsState: StateFlow<UiState<List<PostItem>>> = _postsState.asStateFlow()

    private val _isRefreshingFeed = MutableStateFlow(false)
    val isRefreshingFeed: StateFlow<Boolean> = _isRefreshingFeed.asStateFlow()

    private val _isLoadingMorePosts = MutableStateFlow(false)
    val isLoadingMorePosts: StateFlow<Boolean> = _isLoadingMorePosts.asStateFlow()

    private val _hasMorePosts = MutableStateFlow(true)
    val hasMorePosts: StateFlow<Boolean> = _hasMorePosts.asStateFlow()

    private var lastPostCursor: DocumentSnapshot? = null
    private var isFetchingPosts = false

    private val _activeWatchPost = MutableStateFlow<PostItem?>(null)
    val activeWatchPost: StateFlow<PostItem?> = _activeWatchPost.asStateFlow()

    private val _minimizedWatchPost = MutableStateFlow<PostItem?>(null)
    val minimizedWatchPost: StateFlow<PostItem?> = _minimizedWatchPost.asStateFlow()

    private val _selectedCreatorChannel = MutableStateFlow<UserProfile?>(null)
    val selectedCreatorChannel: StateFlow<UserProfile?> = _selectedCreatorChannel.asStateFlow()

    val selectedCreatorPostsState: StateFlow<UiState<List<PostItem>>> = _selectedCreatorChannel
        .flatMapLatest { creator ->
            if (creator == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeUserPosts(creator.resolvedUid)
                    .map<List<PostItem>, UiState<List<PostItem>>> { UiState.Success(it) }
                    .catch { err ->
                        val msg = unwrapOrThrowCancellation(err, "creatorPosts")
                        emit(UiState.Error(msg))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    init {
        viewModelScope.launch {
            combine(
                settingsStore.telegramBotTokenFlow,
                settingsStore.telegramChannelIdFlow
            ) { token, channel -> token to channel }
                .collect { (token, channel) ->
                    TelegramConfigResolver.updateRuntimeOverrides(token, channel)
                }
        }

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

        // Real-time feed subscription so uploads from any user show up instantly across accounts
        viewModelScope.launch {
            repository.observeFeedPosts(limit = 40)
                .catch { err ->
                    val msg = unwrapOrThrowCancellation(err, "feedPosts")
                    if (_postsState.value !is UiState.Success) {
                        _postsState.value = UiState.Error(msg)
                    }
                }
                .collect { livePosts ->
                    val existing = (_postsState.value as? UiState.Success)?.data.orEmpty()
                    val merged = if (existing.size > livePosts.size) {
                        val liveIds = livePosts.map { it.resolvedPostId }.toHashSet()
                        livePosts + existing.filterNot { liveIds.contains(it.resolvedPostId) }
                    } else {
                        livePosts
                    }
                    _postsState.value = UiState.Success(merged)
                    syncActiveWatchPostFromList(merged)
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
            is UiState.Success -> {
                val shorts = state.data.filter {
                    it.isReel || (it.resolvedMediaType == "video" && it.aspectRatio < 1f)
                }
                val fallbackVideos = if (shorts.isEmpty()) {
                    state.data.filter { it.resolvedMediaType == "video" }
                } else {
                    shorts
                }
                UiState.Success(fallbackVideos)
            }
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
    val voiceError: StateFlow<String?> = voiceEngine.voiceError

    private val _isRefreshingGroups = MutableStateFlow(false)
    val isRefreshingGroups: StateFlow<Boolean> = _isRefreshingGroups.asStateFlow()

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

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun refreshFeed() {
        if (isFetchingPosts) return
        viewModelScope.launch {
            isFetchingPosts = true
            _isRefreshingFeed.value = true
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
                syncActiveWatchPostFromList(page.posts)
                prebufferUpcomingVideos(page.posts, 0)
            }.onFailure { err ->
                if (_postsState.value !is UiState.Success) {
                    _postsState.value = UiState.Error(
                        err.localizedMessage ?: "Unable to sync feed posts."
                    )
                } else {
                    _actionMessage.value = err.localizedMessage ?: "Failed to refresh feed."
                }
            }
            _isRefreshingFeed.value = false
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

    fun prebufferUpcomingVideos(posts: List<PostItem>, currentIndex: Int) {
        if (posts.isEmpty()) return
        val start = (currentIndex + 1).coerceAtLeast(0)
        val end = (currentIndex + 3).coerceAtMost(posts.lastIndex)
        if (start > end) return
        viewModelScope.launch {
            for (idx in start..end) {
                val p = posts[idx]
                if (p.resolvedMediaType == "video" && p.resolvedMediaRef.isNotBlank()) {
                    mediaCache.prebufferVideo(p.resolvedMediaRef)
                }
            }
        }
    }

    fun openWatchPost(post: PostItem) {
        _minimizedWatchPost.value = null
        _activeWatchPost.value = post
        if (post.resolvedPostId.isNotBlank()) {
            loadCommentsForPost(post)
            viewModelScope.launch {
                repository.recordViewAndWatchTime(
                    postId = post.resolvedPostId,
                    authorId = post.resolvedAuthorId,
                    incrementViews = true,
                    watchTimeMinutesDelta = 0L
                )
            }
            updatePostInLoadedFeed(post.resolvedPostId) { it.copy(viewsCount = it.viewsCount + 1) }
        }
    }

    fun minimizeWatchPost() {
        val current = _activeWatchPost.value
        _activeWatchPost.value = null
        _minimizedWatchPost.value = current
    }

    fun closeWatchPost() {
        _activeWatchPost.value = null
        _minimizedWatchPost.value = null
    }

    fun recordWatchMinutes(post: PostItem, minutesDelta: Long) {
        if (minutesDelta <= 0L || post.resolvedPostId.isBlank()) return
        viewModelScope.launch {
            repository.recordViewAndWatchTime(
                postId = post.resolvedPostId,
                authorId = post.resolvedAuthorId,
                incrementViews = false,
                watchTimeMinutesDelta = minutesDelta
            )
        }
    }

    fun openCreatorChannelById(creatorId: String, fallbackName: String = "", fallbackUsername: String = "", fallbackAvatar: String = "") {
        val existing = (allCreatorsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.resolvedUid == creatorId }
        _selectedCreatorChannel.value = existing ?: UserProfile(
            id = creatorId,
            uid = creatorId,
            fullName = fallbackName,
            username = fallbackUsername,
            avatarUrl = fallbackAvatar
        )
        viewModelScope.launch {
            val fresh = repository.getUserProfileOnce(creatorId)
            if (fresh != null) {
                _selectedCreatorChannel.value = fresh
            }
        }
    }

    fun openCreatorChannel(creator: UserProfile) {
        _selectedCreatorChannel.value = creator
    }

    fun closeCreatorChannel() {
        _selectedCreatorChannel.value = null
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
        val loadedPost = findLoadedPost(postId)
        if (loadedPost != null) {
            loadCommentsForPost(loadedPost)
        } else {
            _commentsState.value = UiState.Loading
            viewModelScope.launch {
                val post = repository.getPostOnce(postId)
                if (post != null) {
                    loadCommentsForPost(post)
                } else {
                    _commentsState.value = UiState.Success(emptyList())
                }
            }
        }
    }

    private fun findLoadedPost(postId: String): PostItem? {
        if (postId.isBlank()) return null
        (_activeWatchPost.value)?.takeIf { it.resolvedPostId == postId }?.let { return it }
        (_minimizedWatchPost.value)?.takeIf { it.resolvedPostId == postId }?.let { return it }
        (_postsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.resolvedPostId == postId }?.let { return it }
        (userPostsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.resolvedPostId == postId }?.let { return it }
        (selectedCreatorPostsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.resolvedPostId == postId }?.let { return it }
        return null
    }

    private fun loadCommentsForPost(post: PostItem) {
        val postId = post.resolvedPostId
        _commentsState.value = UiState.Loading
        viewModelScope.launch {
            val msgId = post.telegramCommentMessageId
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

    fun saveSettings(webClientId: String, botToken: String = telegramBotToken.value, channelId: String = telegramChannelId.value) {
        viewModelScope.launch {
            settingsStore.saveGoogleWebClientId(webClientId)
            settingsStore.saveTelegramConfig(botToken, channelId)
            _actionMessage.value = "Settings saved."
        }
    }

    fun testTelegramConnection(onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            onResult(telegramStorage.testConnection())
        }
    }

    fun markPermissionsPrompted() {
        viewModelScope.launch {
            settingsStore.setHasPromptedPermissions(true)
        }
    }

    fun deletePost(postId: String) {
        if (postId.isBlank()) return
        // Optimistic immediate UI removal
        val current = (_postsState.value as? UiState.Success)?.data
        if (current != null) {
            _postsState.value = UiState.Success(current.filterNot { it.resolvedPostId == postId })
        }
        if (_activeWatchPost.value?.resolvedPostId == postId) {
            _activeWatchPost.value = null
        }
        if (_minimizedWatchPost.value?.resolvedPostId == postId) {
            _minimizedWatchPost.value = null
        }

        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess {
                    _actionMessage.value = "Video deleted from your channel."
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to delete post."
                    refreshFeed()
                }
        }
    }

    fun toggleLike(post: PostItem, forceLike: Boolean? = null) {
        val postId = post.resolvedPostId
        if (postId.isBlank()) return
        val currentlyLiked = post.likedBy.contains(currentUserId)
        val currentlyDisliked = post.dislikedBy.contains(currentUserId)
        val shouldLike = forceLike ?: !currentlyLiked
        if (shouldLike == currentlyLiked) return

        updatePostInLoadedFeed(postId) { item ->
            val updatedLikes = if (shouldLike) {
                (item.likedBy + currentUserId).distinct()
            } else {
                item.likedBy.filterNot { it == currentUserId }
            }
            val updatedDislikes = if (shouldLike) {
                item.dislikedBy.filterNot { it == currentUserId }
            } else {
                item.dislikedBy
            }
            item.copy(
                likedBy = updatedLikes,
                likesCount = updatedLikes.size.toLong(),
                dislikedBy = updatedDislikes,
                dislikesCount = updatedDislikes.size.toLong()
            )
        }

        viewModelScope.launch {
            repository.togglePostLike(postId, shouldLike, currentlyDisliked).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update like."
            }
        }
    }

    fun toggleDislike(post: PostItem) {
        val postId = post.resolvedPostId
        if (postId.isBlank()) return
        val currentlyDisliked = post.dislikedBy.contains(currentUserId)
        val currentlyLiked = post.likedBy.contains(currentUserId)
        val shouldDislike = !currentlyDisliked

        updatePostInLoadedFeed(postId) { item ->
            val updatedDislikes = if (shouldDislike) {
                (item.dislikedBy + currentUserId).distinct()
            } else {
                item.dislikedBy.filterNot { it == currentUserId }
            }
            val updatedLikes = if (shouldDislike) {
                item.likedBy.filterNot { it == currentUserId }
            } else {
                item.likedBy
            }
            item.copy(
                likedBy = updatedLikes,
                likesCount = updatedLikes.size.toLong(),
                dislikedBy = updatedDislikes,
                dislikesCount = updatedDislikes.size.toLong()
            )
        }

        viewModelScope.launch {
            repository.togglePostDislike(postId, shouldDislike, currentlyLiked).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update dislike."
            }
        }
    }

    fun toggleFollowUser(targetUserId: String) {
        if (targetUserId.isBlank() || targetUserId == currentUserId) return
        viewModelScope.launch {
            repository.toggleFollowUser(currentUserId, targetUserId)
                .onSuccess { nowFollowing ->
                    _selectedCreatorChannel.value?.let { ch ->
                        if (ch.resolvedUid == targetUserId) {
                            val updatedFollowers = if (nowFollowing) {
                                (ch.followers + currentUserId).distinct()
                            } else {
                                ch.followers.filterNot { it == currentUserId }
                            }
                            val delta = if (nowFollowing) 1L else -1L
                            _selectedCreatorChannel.value = ch.copy(
                                followers = updatedFollowers,
                                followersCount = (ch.resolvedFollowersCount + delta).coerceAtLeast(0L)
                            )
                        }
                    }
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Unable to update subscription."
                }
        }
    }

    suspend fun fetchUsersByIds(uids: List<String>): List<UserProfile> {
        val cleanIds = uids.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return emptyList()
        val cachedMap = buildMap<String, UserProfile> {
            userProfile.value?.let { put(it.resolvedUid, it) }
            (allCreatorsState.value as? UiState.Success)?.data?.forEach { put(it.resolvedUid, it) }
        }
        val missingIds = cleanIds.filterNot { cachedMap.containsKey(it) }
        val fetchedMissing = if (missingIds.isNotEmpty()) {
            repository.getUsersByIds(missingIds).associateBy { it.resolvedUid }
        } else {
            emptyMap()
        }
        val combined = cachedMap + fetchedMissing
        return cleanIds.mapNotNull { id ->
            combined[id] ?: UserProfile(
                id = id,
                uid = id,
                fullName = "Vesper User",
                username = "member_${id.take(5)}"
            )
        }
    }

    fun refreshProfileAndChannel() {
        refreshFeed()
        val selectedId = _selectedCreatorChannel.value?.resolvedUid
        if (!selectedId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.getUserProfileOnce(selectedId)?.let { fresh ->
                    _selectedCreatorChannel.value = fresh
                }
            }
        }
    }

    fun sendComment(
        postId: String,
        text: String,
        mediaUri: Uri? = null,
        mediaTypeHint: String = "",
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val profile = currentResolvedProfile()
        val trimmed = text.trim()
        if (trimmed.isEmpty() && mediaUri == null) {
            onResult(Result.failure(IllegalArgumentException("Enter a comment or attach media.")))
            return
        }

        val optimisticComment = CommentItem(
            id = "opt_${System.currentTimeMillis()}",
            postId = postId,
            userId = currentUserId,
            username = profile.username,
            userAvatarUrl = profile.resolvedAvatarRef,
            text = trimmed,
            mediaUrl = mediaUri?.toString().orEmpty(),
            mediaType = mediaTypeHint,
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
                var uploadedMediaRef = ""
                var resolvedType = mediaTypeHint
                if (mediaUri != null) {
                    val isVideo = mediaTypeHint == "video"
                    val prepared = if (isVideo) {
                        compressor.prepareMediaForUpload(mediaUri, isVideoHint = true) { _, _ -> }.getOrNull()
                    } else null
                    val tgRes = if (prepared != null) {
                        telegramStorage.uploadPreparedMedia(prepared, captionHint = "vesper_comment|@$postId") {}
                            .also { runCatching { prepared.file?.delete() } }
                    } else {
                        telegramStorage.uploadMedia(mediaUri, isVideoHint = isVideo, captionHint = "vesper_comment|@$postId") {}
                    }
                    tgRes.onSuccess { uploaded ->
                        uploadedMediaRef = uploaded.storageRef
                        if (resolvedType.isBlank()) resolvedType = uploaded.resourceType
                    }.onFailure { err ->
                        _actionMessage.value = err.localizedMessage ?: "Attachment upload failed."
                    }
                }

                val loadedPost = findLoadedPost(postId)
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
                        text = trimmed,
                        mediaRef = uploadedMediaRef,
                        mediaType = resolvedType
                    )
                    appendRes.onSuccess { updatedList ->
                        if (_activeCommentPostId.value == postId || _activeWatchPost.value?.resolvedPostId == postId) {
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

    fun deleteComment(postId: String, comment: CommentItem) {
        if (postId.isBlank()) return
        val currentComments = (_commentsState.value as? UiState.Success)?.data.orEmpty()
        val updatedLocal = currentComments.filterNot {
            (it.id.isNotBlank() && it.id == comment.id) ||
                (it.createdAtMillis == comment.createdAtMillis && it.userId == comment.userId && it.text == comment.text)
        }
        _commentsState.value = UiState.Success(updatedLocal)
        updatePostInLoadedFeed(postId) {
            it.copy(commentsCount = updatedLocal.size.toLong().coerceAtLeast(0L))
        }

        viewModelScope.launch {
            val loadedPost = findLoadedPost(postId) ?: repository.getPostOnce(postId)
            val msgId = loadedPost?.telegramCommentMessageId ?: 0L
            if (msgId > 0L) {
                telegramStorage.deleteComment(msgId, postId, comment)
                    .onSuccess { updatedList ->
                        if (_activeCommentPostId.value == postId || _activeWatchPost.value?.resolvedPostId == postId) {
                            _commentsState.value = UiState.Success(updatedList)
                        }
                        repository.incrementPostCommentCount(postId, exactCount = updatedList.size.toLong())
                        updatePostInLoadedFeed(postId) {
                            it.copy(commentsCount = updatedList.size.toLong())
                        }
                        _actionMessage.value = "Comment deleted."
                    }
                    .onFailure { err ->
                        _actionMessage.value = err.localizedMessage ?: "Failed to delete comment from Telegram."
                    }
            } else {
                repository.incrementPostCommentCount(postId, exactCount = updatedLocal.size.toLong())
                _actionMessage.value = "Comment deleted."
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
    fun refreshGroups() {
        viewModelScope.launch {
            _isRefreshingGroups.value = true
            repository.fetchGroupsOnce().onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Unable to refresh groups."
            }
            _isRefreshingGroups.value = false
        }
    }

    fun openGroupRoom(room: GroupRoom) {
        _selectedGroup.value = room
    }

    fun closeGroupRoom() {
        _selectedGroup.value = null
    }

    fun createGroup(name: String, topic: String, onResult: (Result<String>) -> Unit) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("Enter a group name.")))
            return
        }
        val cleanTopic = topic.trim().ifBlank { "Live Voice & Salon Chat" }
        val profile = currentResolvedProfile()
        val preId = repository.newGroupId()

        // Instant optimistic entry into the newly created group
        _selectedGroup.value = GroupRoom(
            id = preId,
            name = cleanName,
            topic = cleanTopic,
            creatorId = currentUserId,
            creatorUsername = profile.username.ifBlank { "member" },
            lastMessagePreview = "Group created by @${profile.username.ifBlank { "member" }}"
        )
        onResult(Result.success(preId))

        viewModelScope.launch {
            repository.createGroup(profile, cleanName, cleanTopic, preallocatedId = preId)
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Group sync error — please retry."
                }
        }
    }

    fun deleteGroupMessage(groupId: String, messageId: String) {
        if (groupId.isBlank() || messageId.isBlank()) return
        viewModelScope.launch {
            repository.deleteGroupMessage(groupId, messageId)
                .onSuccess { _actionMessage.value = "Message deleted." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Unable to delete message." }
        }
    }

    fun sendGroupText(
        groupId: String,
        text: String,
        mediaUri: Uri? = null,
        mediaTypeHint: String = "",
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val profile = currentResolvedProfile()
        viewModelScope.launch {
            var uploadedMediaRef = ""
            var resolvedType = mediaTypeHint
            if (mediaUri != null) {
                val isVideo = mediaTypeHint == "video"
                val prepared = if (isVideo) {
                    compressor.prepareMediaForUpload(mediaUri, isVideoHint = true) { _, _ -> }.getOrNull()
                } else null
                val tgRes = if (prepared != null) {
                    telegramStorage.uploadPreparedMedia(prepared, captionHint = "vesper_lounge|$groupId") {}
                        .also { runCatching { prepared.file?.delete() } }
                } else {
                    telegramStorage.uploadMedia(mediaUri, isVideoHint = isVideo, captionHint = "vesper_lounge|$groupId") {}
                }
                tgRes.onSuccess { uploaded ->
                    uploadedMediaRef = uploaded.storageRef
                    if (resolvedType.isBlank()) resolvedType = uploaded.resourceType
                }.onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Media upload failed."
                    onResult(Result.failure(err))
                    return@launch
                }
            }

            val res = repository.sendGroupMessage(
                groupId = groupId,
                user = profile,
                text = text,
                mediaUrl = uploadedMediaRef,
                mediaType = resolvedType
            )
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

    fun clearVoiceError() = voiceEngine.clearVoiceError()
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

    suspend fun inspectSelectedVideo(uri: Uri) = compressor.inspectVideoAndExtractFrames(uri)

    fun uploadAndPublish(
        mediaUri: Uri,
        isVideoHint: Boolean?,
        targetType: UploadTargetType,
        title: String,
        captionOrDescription: String,
        category: String,
        visibility: String,
        trimStartMs: Long?,
        trimEndMs: Long?,
        musicUri: Uri?,
        replaceOriginalAudio: Boolean,
        customThumbUri: Uri?,
        selectedFrameThumbFile: File?,
        durationSec: Int,
        aspectRatio: Float,
        productTitle: String,
        productPrice: Double?,
        productCategory: String
    ) {
        viewModelScope.launch {
            var tempThumbFile: File? = null
            try {
                _uploadStatus.value = UploadStatus.CompressingMedia(
                    progress = 0.02f,
                    detail = "Preparing media in background..."
                )

                if (customThumbUri != null) {
                    tempThumbFile = compressor.compressThumbnailUnder100Kb(customThumbUri)
                }
                val resolvedThumbFile = tempThumbFile ?: selectedFrameThumbFile

                val prepared = compressor.prepareMediaForUpload(
                    uri = mediaUri,
                    isVideoHint = isVideoHint,
                    trimStartMs = trimStartMs,
                    trimEndMs = trimEndMs,
                    musicUri = musicUri,
                    replaceOriginalAudio = replaceOriginalAudio,
                    onCompressionProgress = { progress, detail ->
                        _uploadStatus.value = UploadStatus.CompressingMedia(progress, detail)
                    }
                ).getOrElse { err ->
                    val msg = err.localizedMessage ?: "Unable to prepare selected video/photo."
                    _uploadStatus.value = UploadStatus.Error(msg)
                    _actionMessage.value = msg
                    return@launch
                }

                try {
                    val finalSizeLabel = VideoCompressionEngine.formatMb(prepared.finalBytes)
                    val origSizeLabel = VideoCompressionEngine.formatMb(prepared.originalBytes)
                    val uploadDetail = if (prepared.wasCompressed) {
                        "Optimized $origSizeLabel -> $finalSizeLabel • Uploading to Telegram..."
                    } else {
                        "Uploading $finalSizeLabel to Telegram..."
                    }

                    _uploadStatus.value = UploadStatus.UploadingMedia(0.03f, uploadDetail)
                    val profile = currentResolvedProfile()
                    val tag = when (targetType) {
                        UploadTargetType.LONG_VIDEO -> "vesper_video|@${profile.username}|$title"
                        UploadTargetType.SHORT_VIDEO -> "vesper_short|@${profile.username}|$title"
                        UploadTargetType.STORY_24H -> "vesper_story|@${profile.username}"
                        UploadTargetType.SHOP_PRODUCT -> "vesper_product|$productTitle"
                    }

                    val uploadResult = telegramStorage.uploadPreparedMedia(
                        prepared = prepared,
                        thumbnailFile = resolvedThumbFile,
                        captionHint = tag,
                        onProgress = { progress ->
                            _uploadStatus.value = UploadStatus.UploadingMedia(progress, uploadDetail)
                        }
                    )

                    uploadResult.onFailure { err ->
                        val msg = err.localizedMessage ?: "Telegram media upload failed."
                        _uploadStatus.value = UploadStatus.Error(msg)
                        _actionMessage.value = msg
                        return@launch
                    }

                    val tgMedia = uploadResult.getOrThrow()
                    _uploadStatus.value = UploadStatus.PublishingToCloud
                    val finalMediaType = if (prepared.isVideo) "video" else tgMedia.resourceType

                    when (targetType) {
                        UploadTargetType.LONG_VIDEO, UploadTargetType.SHORT_VIDEO -> {
                            val isShort = targetType == UploadTargetType.SHORT_VIDEO
                            val commentThreadRes = telegramStorage.createCommentThreadMessage()
                            val commentMessageId = commentThreadRes.getOrDefault(0L)
                            val publishRes = repository.publishPost(
                                user = profile,
                                telegramMediaFileId = tgMedia.fileId,
                                telegramThumbFileId = tgMedia.thumbnailFileId,
                                telegramCommentMessageId = commentMessageId,
                                mediaType = finalMediaType,
                                isReel = isShort,
                                title = title.ifBlank { captionOrDescription.take(60) },
                                caption = captionOrDescription,
                                category = category,
                                visibility = visibility,
                                durationSec = durationSec,
                                aspectRatio = if (isShort) 9f / 16f else aspectRatio
                            )
                            publishRes.onSuccess { createdPost ->
                                val current = (_postsState.value as? UiState.Success)?.data.orEmpty()
                                _postsState.value = UiState.Success(
                                    (listOf(createdPost) + current).distinctBy { it.resolvedPostId }
                                )
                                val label = if (isShort) "Short" else "Video"
                                _uploadStatus.value = UploadStatus.Success("$label published to Telegram & Feed!")
                                _actionMessage.value = "$label published live!"
                            }.onFailure { err ->
                                val msg = err.localizedMessage ?: "Failed to index post in Firestore."
                                _uploadStatus.value = UploadStatus.Error(msg)
                                _actionMessage.value = msg
                            }
                        }

                        UploadTargetType.STORY_24H -> {
                            repository.publishStory(
                                user = profile,
                                telegramMediaFileId = tgMedia.fileId,
                                mediaType = finalMediaType,
                                caption = captionOrDescription
                            ).onSuccess {
                                _uploadStatus.value = UploadStatus.Success("24h Story is live!")
                                _actionMessage.value = "24h Story published!"
                            }.onFailure { err ->
                                val msg = err.localizedMessage ?: "Failed to publish story."
                                _uploadStatus.value = UploadStatus.Error(msg)
                                _actionMessage.value = msg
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
                                _uploadStatus.value = UploadStatus.Success("Listed in Vesper Atelier!")
                                _actionMessage.value = "Listed in Vesper Atelier!"
                            }.onFailure { err ->
                                val msg = err.localizedMessage ?: "Failed to index product."
                                _uploadStatus.value = UploadStatus.Error(msg)
                                _actionMessage.value = msg
                            }
                        }
                    }
                } finally {
                    runCatching { prepared.file?.delete() }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Unhandled exception in uploadAndPublish", t)
                val msg = t.localizedMessage ?: "An unexpected error occurred during upload."
                _uploadStatus.value = UploadStatus.Error(msg)
                _actionMessage.value = msg
            } finally {
                runCatching { tempThumbFile?.delete() }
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
                    _actionMessage.value = "Profile saved."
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

    private fun syncActiveWatchPostFromList(posts: List<PostItem>) {
        val activeId = _activeWatchPost.value?.resolvedPostId ?: return
        posts.firstOrNull { it.resolvedPostId == activeId }?.let { updated ->
            _activeWatchPost.value = updated
        }
    }

    private fun updatePostInLoadedFeed(postId: String, transform: (PostItem) -> PostItem) {
        val current = (_postsState.value as? UiState.Success)?.data
        if (current != null) {
            _postsState.value = UiState.Success(
                current.map { item -> if (item.resolvedPostId == postId) transform(item) else item }
            )
        }
        val active = _activeWatchPost.value
        if (active != null && active.resolvedPostId == postId) {
            _activeWatchPost.value = transform(active)
        }
        val minimized = _minimizedWatchPost.value
        if (minimized != null && minimized.resolvedPostId == postId) {
            _minimizedWatchPost.value = transform(minimized)
        }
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
