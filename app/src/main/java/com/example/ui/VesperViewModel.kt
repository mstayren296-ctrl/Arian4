package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GroupVoiceEngine
import com.example.data.CommentItem
import com.example.data.ContentReport
import com.example.data.FeedRecommendationEngine
import com.example.data.GroupMessage
import com.example.data.GroupRoom
import com.example.data.LikeDebounceGate
import com.example.data.PostItem
import com.example.data.ReportReason
import com.example.data.SoundSpec
import com.example.data.TelegramConfigResolver
import com.example.data.TelegramMediaCache
import com.example.data.TelegramStorageService
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VesperRepository
import com.example.data.VesperSettingsStore
import com.example.data.VoiceParticipant
import com.example.data.friendlyNetworkMessage
import com.example.data.isOfflineThrowable
import com.example.media.VideoCompressionEngine
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class UploadTargetType {
    LONG_VIDEO,
    SHORT_VIDEO,
    BANNER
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

    val hasPromptedPermissions: StateFlow<Boolean> = settingsStore.hasPromptedPermissionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val isDarkMode: StateFlow<Boolean> = settingsStore.isDarkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { err ->
            unwrapOrThrowCancellation(err, "userProfile")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val allCreatorsState: StateFlow<UiState<List<UserProfile>>> = repository.observeAllCreators()
        .toUiState("creators")

    val verifiedUserIds: StateFlow<Set<String>> = combine(
        userProfile,
        allCreatorsState
    ) { own, creatorsState ->
        val out = mutableSetOf<String>()
        if (own?.isOfficialAccount == true && own.resolvedUid.isNotBlank()) {
            out.add(own.resolvedUid)
        }
        (creatorsState as? UiState.Success)?.data
            ?.filter { it.isOfficialAccount && it.resolvedUid.isNotBlank() }
            ?.forEach { out.add(it.resolvedUid) }
        out.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    private val _optimisticFollowingOverrides = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    val followingUserIds: StateFlow<Set<String>> = combine(
        repository.observeFollowing(currentUserId)
            .map { it.toSet() }
            .catch { emit(emptySet()) },
        _optimisticFollowingOverrides
    ) { baseSet, overrides ->
        val out = baseSet.toMutableSet()
        overrides.forEach { (uid, shouldFollow) ->
            if (shouldFollow) out.add(uid) else out.remove(uid)
        }
        out
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    private val _rawPostsState = MutableStateFlow<UiState<List<PostItem>>>(UiState.Loading)
    private val _optimisticallyDeletedPostIds = MutableStateFlow<Set<String>>(emptySet())
    private val _optimisticVisibilityOverrides = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _refreshEpoch = MutableStateFlow(0)

    private val _isRefreshingFeed = MutableStateFlow(false)
    val isRefreshingFeed: StateFlow<Boolean> = _isRefreshingFeed.asStateFlow()

    private val _isLoadingMorePosts = MutableStateFlow(false)
    val isLoadingMorePosts: StateFlow<Boolean> = _isLoadingMorePosts.asStateFlow()

    private val _hasMorePosts = MutableStateFlow(true)
    val hasMorePosts: StateFlow<Boolean> = _hasMorePosts.asStateFlow()

    private val _isOfflineMode = MutableStateFlow(false)
    val isOfflineMode: StateFlow<Boolean> = _isOfflineMode.asStateFlow()

    val blockedUserIds: StateFlow<Set<String>> = combine(
        settingsStore.blockedUserIdsFlow,
        repository.observeBlockedUserIds(currentUserId)
    ) { localBlocked, remoteBlocked ->
        localBlocked + remoteBlocked
    }.catch { emit(emptySet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    private var lastPostCursor: DocumentSnapshot? = null
    private var isFetchingPosts = false
    private val qualifiedViewPostIds = mutableSetOf<String>()
    private val likeDebounceGate = LikeDebounceGate(cooldownMs = 700L)
    private val optimisticLikeSnapshot = mutableMapOf<String, PostItem>()
    private val sessionUploadedIds = mutableSetOf<String>()

    private val _activeWatchPost = MutableStateFlow<PostItem?>(null)
    val activeWatchPost: StateFlow<PostItem?> = _activeWatchPost.asStateFlow()

    private val _minimizedWatchPost = MutableStateFlow<PostItem?>(null)
    val minimizedWatchPost: StateFlow<PostItem?> = _minimizedWatchPost.asStateFlow()

    private val _isWatchPlayerPaused = MutableStateFlow(false)
    val isWatchPlayerPaused: StateFlow<Boolean> = _isWatchPlayerPaused.asStateFlow()

    private val _seekRequest = MutableStateFlow<Pair<String, Long>?>(null)
    val seekRequest: StateFlow<Pair<String, Long>?> = _seekRequest.asStateFlow()

    private val _isWipingData = MutableStateFlow(false)
    val isWipingData: StateFlow<Boolean> = _isWipingData.asStateFlow()

    private val _uploadRedirectRoute = MutableStateFlow<Pair<String, PostItem?>?>(null)
    val uploadRedirectRoute: StateFlow<Pair<String, PostItem?>?> = _uploadRedirectRoute.asStateFlow()

    val watchHistoryPostIds: StateFlow<List<String>> = combine(
        repository.observeWatchHistoryIds(currentUserId),
        settingsStore.watchHistoryIdsFlow
    ) { remoteIds, localIds ->
        (localIds + remoteIds).distinct()
    }.catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeSoundSpec = MutableStateFlow<SoundSpec?>(null)
    val activeSoundSpec: StateFlow<SoundSpec?> = _activeSoundSpec.asStateFlow()

    private val _savedSoundIds = MutableStateFlow<Set<String>>(emptySet())
    val savedSoundIds: StateFlow<Set<String>> = _savedSoundIds.asStateFlow()

    val postsState: StateFlow<UiState<List<PostItem>>> = combine(
        _rawPostsState,
        watchHistoryPostIds,
        followingUserIds,
        blockedUserIds,
        combine(_optimisticallyDeletedPostIds, _optimisticVisibilityOverrides, _refreshEpoch) { del, vis, epoch ->
            Triple(del, vis, epoch)
        }
    ) { rawState, historyIds, followingIds, blockedIds, overridesTriple ->
        val (deletedIds, visOverrides, epoch) = overridesTriple
        when (rawState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> rawState
            is UiState.Success -> {
                val visible = rawState.data
                    .filterNot { deletedIds.contains(it.resolvedPostId) }
                    .map { applyOptimisticPostOverrides(it, visOverrides) }
                    .filter { post ->
                        post.isVisibleTo(currentUserId) && !blockedIds.contains(post.resolvedAuthorId)
                    }
                val banners = visible.filter { it.isBannerPost }
                val rankedVideos = FeedRecommendationEngine.rankLongFormVideos(
                    posts = visible,
                    currentUserId = currentUserId,
                    watchHistoryIds = historyIds,
                    followingUserIds = followingIds,
                    blockedUserIds = blockedIds,
                    refreshEpoch = epoch
                )
                val rankedShorts = FeedRecommendationEngine.rankShortsFeed(
                    posts = visible,
                    currentUserId = currentUserId,
                    watchHistoryIds = historyIds,
                    followingUserIds = followingIds,
                    blockedUserIds = blockedIds,
                    refreshEpoch = epoch
                )
                val pinnedNewVideos = visible.filter { sessionUploadedIds.contains(it.resolvedPostId) && it.isLongVideo }
                val combined = (pinnedNewVideos + rankedVideos + rankedShorts + banners)
                    .distinctBy { it.resolvedPostId }
                UiState.Success(combined)
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _targetShortPostId = MutableStateFlow<String?>(null)
    val targetShortPostId: StateFlow<String?> = _targetShortPostId.asStateFlow()

    private val _pendingShortPost = MutableStateFlow<PostItem?>(null)

    private val _selectedCreatorChannel = MutableStateFlow<UserProfile?>(null)
    val selectedCreatorChannel: StateFlow<UserProfile?> = _selectedCreatorChannel.asStateFlow()

    val selectedCreatorPostsState: StateFlow<UiState<List<PostItem>>> = _selectedCreatorChannel
        .flatMapLatest { creator ->
            if (creator == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                combine(
                    repository.observeUserPosts(creator.resolvedUid),
                    postsState,
                    _optimisticallyDeletedPostIds,
                    _optimisticVisibilityOverrides
                ) { directPosts, feedState, deletedIds, visOverrides ->
                    val feedByCreator = (feedState as? UiState.Success)?.data
                        ?.filter { it.resolvedAuthorId == creator.resolvedUid }
                        .orEmpty()
                    val combined = (directPosts + feedByCreator)
                        .filterNot { deletedIds.contains(it.resolvedPostId) }
                        .map { applyOptimisticPostOverrides(it, visOverrides) }
                        .distinctBy { it.resolvedPostId }
                        .filter { it.isVisibleTo(currentUserId) }
                        .sortedByDescending { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
                    UiState.Success(combined) as UiState<List<PostItem>>
                }.catch { err ->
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

        viewModelScope.launch {
            val doneInitialWipe = runCatching {
                settingsStore.hasDoneInitialWipeV2Flow.firstOrNull()
            }.getOrNull() ?: false
            if (!doneInitialWipe) {
                performFullWipe(markInitial = true, announce = false)
            }

            repository.observeFeedPosts(limit = 80)
                .catch { err ->
                    val msg = unwrapOrThrowCancellation(err, "feedPosts")
                    if (isOfflineThrowable(err)) {
                        _isOfflineMode.value = true
                    }
                    if (_rawPostsState.value !is UiState.Success) {
                        _rawPostsState.value = UiState.Error(msg)
                    }
                }
                .collect { livePosts ->
                    val deletedIds = _optimisticallyDeletedPostIds.value
                    val existing = (_rawPostsState.value as? UiState.Success)?.data.orEmpty()
                    val merged = if (existing.size > livePosts.size && livePosts.isNotEmpty()) {
                        val liveIds = livePosts.map { it.resolvedPostId }.toHashSet()
                        livePosts + existing.filterNot { liveIds.contains(it.resolvedPostId) }
                    } else {
                        livePosts
                    }.filterNot { deletedIds.contains(it.resolvedPostId) }
                        .map { applyOptimisticPostOverrides(it, _optimisticVisibilityOverrides.value) }
                    _rawPostsState.value = UiState.Success(merged)
                    syncActiveWatchPostFromList(merged)
                }
        }

        refreshFeed()
    }

    val userPostsState: StateFlow<UiState<List<PostItem>>> = combine(
        repository.observeUserPosts(currentUserId),
        _rawPostsState,
        _optimisticallyDeletedPostIds,
        _optimisticVisibilityOverrides
    ) { directPosts, rawState, deletedIds, visOverrides ->
        val rawOwn = (rawState as? UiState.Success)?.data
            ?.filter { it.resolvedAuthorId == currentUserId }
            .orEmpty()
        val combined = (rawOwn + directPosts)
            .filterNot { deletedIds.contains(it.resolvedPostId) }
            .distinctBy { it.resolvedPostId }
            .map { applyOptimisticPostOverrides(it, visOverrides) }
            .sortedByDescending { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
        UiState.Success(combined) as UiState<List<PostItem>>
    }.catch { err ->
        val msg = unwrapOrThrowCancellation(err, "userPosts")
        emit(UiState.Error(msg))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val reelsState: StateFlow<UiState<List<PostItem>>> = combine(
        combine(_rawPostsState, _pendingShortPost) { st, pend -> st to pend },
        watchHistoryPostIds,
        followingUserIds,
        blockedUserIds,
        combine(_optimisticallyDeletedPostIds, _optimisticVisibilityOverrides, _refreshEpoch) { del, vis, epoch ->
            Triple(del, vis, epoch)
        }
    ) { statePair, historyIds, followingIds, blockedIds, overridesTriple ->
        val (state, pending) = statePair
        val (deletedIds, visOverrides, epoch) = overridesTriple
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val activePending = pending?.takeUnless { deletedIds.contains(it.resolvedPostId) }
                val targetId = activePending?.resolvedPostId.orEmpty()
                val base = if (activePending != null && state.data.none { it.resolvedPostId == targetId }) {
                    listOf(activePending) + state.data
                } else {
                    state.data
                }
                val combined = base
                    .filterNot { deletedIds.contains(it.resolvedPostId) }
                    .map { applyOptimisticPostOverrides(it, visOverrides) }
                val rankedShorts = FeedRecommendationEngine.rankShortsFeed(
                    posts = combined,
                    currentUserId = currentUserId,
                    watchHistoryIds = historyIds,
                    followingUserIds = followingIds,
                    blockedUserIds = blockedIds,
                    refreshEpoch = epoch
                )
                val pinnedPending = if (activePending != null && activePending.isShortVideo && !blockedIds.contains(activePending.resolvedAuthorId)) {
                    (listOf(applyOptimisticPostOverrides(activePending, visOverrides)) + rankedShorts).distinctBy { it.resolvedPostId }
                } else {
                    rankedShorts
                }
                UiState.Success(pinnedPending)
            }
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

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
    val isVoiceCameraOn: StateFlow<Boolean> = voiceEngine.isCameraOn
    val isSpeakerOn: StateFlow<Boolean> = voiceEngine.isSpeakerOn
    val localSpeakingLevel: StateFlow<Float> = voiceEngine.localSpeakingLevel
    val voiceError: StateFlow<String?> = voiceEngine.voiceError

    private val _isRefreshingGroups = MutableStateFlow(false)
    val isRefreshingGroups: StateFlow<Boolean> = _isRefreshingGroups.asStateFlow()

    private val _isRecordingVoiceNote = MutableStateFlow(false)
    val isRecordingVoiceNote: StateFlow<Boolean> = _isRecordingVoiceNote.asStateFlow()

    private val _activeCommentPostId = MutableStateFlow<String?>(null)
    val activeCommentPostId: StateFlow<String?> = _activeCommentPostId.asStateFlow()

    private val _rawCommentsState = MutableStateFlow<UiState<List<CommentItem>>>(UiState.Success(emptyList()))
    val commentsState: StateFlow<UiState<List<CommentItem>>> = combine(
        _rawCommentsState,
        blockedUserIds
    ) { state, blockedIds ->
        when (state) {
            is UiState.Success -> UiState.Success(state.data.filterNot { blockedIds.contains(it.userId) })
            else -> state
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _uploadStatus = MutableStateFlow<UploadStatus>(UploadStatus.Idle)
    val uploadStatus: StateFlow<UploadStatus> = _uploadStatus.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setDarkMode(enabled)
        }
    }

    fun refreshFeed() {
        if (isFetchingPosts) return
        viewModelScope.launch {
            isFetchingPosts = true
            _isRefreshingFeed.value = true
            _refreshEpoch.value = _refreshEpoch.value + 1
            try {
                if (_rawPostsState.value !is UiState.Success) {
                    _rawPostsState.value = UiState.Loading
                }
                val result = repository.fetchPostsPage(
                    pageSize = VesperRepository.FEED_PAGE_SIZE,
                    startAfterDoc = null
                )
                result.onSuccess { page ->
                    _isOfflineMode.value = false
                    lastPostCursor = page.lastVisibleSnapshot
                    _hasMorePosts.value = page.hasMore
                    val deletedIds = _optimisticallyDeletedPostIds.value
                    val visOverrides = _optimisticVisibilityOverrides.value
                    val existing = (_rawPostsState.value as? UiState.Success)?.data.orEmpty()
                    val combined = (page.posts + existing)
                        .filterNot { deletedIds.contains(it.resolvedPostId) }
                        .distinctBy { it.resolvedPostId }
                        .sortedByDescending { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
                        .map { applyOptimisticPostOverrides(it, visOverrides) }
                    _rawPostsState.value = UiState.Success(combined)
                    syncActiveWatchPostFromList(combined)
                    prebufferUpcomingVideos(combined, 0)
                }.onFailure { err ->
                    if (isOfflineThrowable(err)) {
                        _isOfflineMode.value = true
                    }
                    val friendly = friendlyNetworkMessage(err, "Unable to sync feed posts.")
                    if (_rawPostsState.value !is UiState.Success) {
                        _rawPostsState.value = UiState.Error(friendly)
                    } else if (!isOfflineThrowable(err)) {
                        _actionMessage.value = friendly
                    }
                }
            } finally {
                _isRefreshingFeed.value = false
                isFetchingPosts = false
            }
        }
    }

    fun loadMorePosts() {
        if (isFetchingPosts || !_hasMorePosts.value) return
        val cursor = lastPostCursor ?: return
        val currentList = (_rawPostsState.value as? UiState.Success)?.data ?: return

        viewModelScope.launch {
            isFetchingPosts = true
            _isLoadingMorePosts.value = true
            val result = repository.fetchPostsPage(
                pageSize = VesperRepository.FEED_PAGE_SIZE,
                startAfterDoc = cursor
            )
            result.onSuccess { page ->
                _isOfflineMode.value = false
                lastPostCursor = page.lastVisibleSnapshot ?: lastPostCursor
                _hasMorePosts.value = page.hasMore
                val merged = (currentList + page.posts)
                    .distinctBy { it.resolvedPostId }
                    .map { preserveOptimisticLikeState(it) }
                _rawPostsState.value = UiState.Success(merged)
            }.onFailure { err ->
                if (isOfflineThrowable(err)) {
                    _isOfflineMode.value = true
                }
                _actionMessage.value = friendlyNetworkMessage(err, "Unable to load more videos.")
            }
            _isLoadingMorePosts.value = false
            isFetchingPosts = false
        }
    }

    fun prebufferUpcomingVideos(posts: List<PostItem>, currentIndex: Int) {
        val nextIndex = currentIndex + 1
        if (nextIndex !in posts.indices) return
        val nextPost = posts[nextIndex]
        if (nextPost.resolvedMediaType.equals("video", ignoreCase = true) && nextPost.resolvedMediaRef.isNotBlank()) {
            viewModelScope.launch {
                // Preload only the first ~3 seconds (~600 KB) of the single next video
                mediaCache.prebufferVideo(nextPost.resolvedMediaRef, maxBytes = 600_000L)
            }
        }
    }

    fun openWatchPost(post: PostItem) {
        com.example.ui.components.ActivePlayerCoordinator.stopAllExcept("watch_${post.resolvedPostId}")
        _minimizedWatchPost.value = null
        _isWatchPlayerPaused.value = false
        _activeWatchPost.value = post
        if (post.resolvedPostId.isNotBlank()) {
            loadCommentsForPost(post)
            viewModelScope.launch {
                settingsStore.recordWatchHistoryId(post.resolvedPostId)
                repository.recordWatchHistory(currentUserId, post.resolvedPostId)
            }
        }
    }

    fun requestSeekTo(postId: String, positionMs: Long) {
        if (postId.isBlank()) return
        _seekRequest.value = postId to positionMs.coerceAtLeast(0L)
    }

    fun clearSeekRequest() {
        _seekRequest.value = null
    }

    fun setWatchPlayerPaused(paused: Boolean) {
        _isWatchPlayerPaused.value = paused
    }

    fun toggleWatchMiniPlayerPlayPause() {
        _isWatchPlayerPaused.value = !_isWatchPlayerPaused.value
    }

    fun clearUploadRedirect() {
        _uploadRedirectRoute.value = null
    }

    fun wipeAllUsersVideosAndData() {
        if (_isWipingData.value) return
        viewModelScope.launch {
            performFullWipe(markInitial = true, announce = true)
        }
    }

    private suspend fun performFullWipe(markInitial: Boolean, announce: Boolean) {
        _isWipingData.value = true
        com.example.ui.components.ActivePlayerCoordinator.stopAllExcept()
        _activeWatchPost.value = null
        _minimizedWatchPost.value = null
        _pendingShortPost.value = null
        _targetShortPostId.value = null
        qualifiedViewPostIds.clear()
        lastPostCursor = null
        _hasMorePosts.value = false

        val wipeResult = repository.wipeAllUsersVideosAndData()
        settingsStore.clearLocalWatchHistory()
        mediaCache.clearAllCaches()
        if (markInitial) {
            settingsStore.setInitialWipeV2Done(true)
        }
        _rawPostsState.value = UiState.Success(emptyList())
        _rawCommentsState.value = UiState.Success(emptyList())
        if (announce) {
            _actionMessage.value = if (wipeResult.isSuccess) {
                "All users' videos, shorts, banners, and caches cleared."
            } else {
                friendlyNetworkMessage(wipeResult.exceptionOrNull(), "Reset completed locally; cloud cleanup encountered an error.")
            }
        }
        _isWipingData.value = false
    }

    fun recordQualifiedView(post: PostItem) {
        val postId = post.resolvedPostId
        if (postId.isBlank()) return
        if (!qualifiedViewPostIds.add(postId)) return
        updatePostInLoadedFeed(postId) { it.copy(viewsCount = it.viewsCount + 1L) }
        viewModelScope.launch {
            repository.recordViewAndWatchTime(
                postId = postId,
                authorId = post.resolvedAuthorId,
                incrementViews = true,
                watchTimeMinutesDelta = 0L
            )
        }
    }

    fun minimizeWatchPost() {
        val current = _activeWatchPost.value
        _activeWatchPost.value = null
        _minimizedWatchPost.value = current
    }

    fun closeWatchPost() {
        com.example.ui.components.ActivePlayerCoordinator.stopAllExcept()
        _isWatchPlayerPaused.value = false
        _activeWatchPost.value = null
        _minimizedWatchPost.value = null
    }

    fun openShortPost(post: PostItem) {
        val postId = post.resolvedPostId
        if (postId.isBlank()) return
        _pendingShortPost.value = post
        val current = (_rawPostsState.value as? UiState.Success)?.data
        if (current != null && current.none { it.resolvedPostId == postId }) {
            _rawPostsState.value = UiState.Success(listOf(post) + current)
        }
        _targetShortPostId.value = postId
    }

    fun clearTargetShortPost() {
        _targetShortPostId.value = null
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
            repository.fetchUserPostsOnce(creatorId)
        }
    }

    fun openCreatorChannel(creator: UserProfile) {
        _selectedCreatorChannel.value = creator
        viewModelScope.launch {
            val fresh = repository.getUserProfileOnce(creator.resolvedUid)
            if (fresh != null) {
                _selectedCreatorChannel.value = fresh
            }
            repository.fetchUserPostsOnce(creator.resolvedUid)
        }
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
            _rawCommentsState.value = UiState.Loading
            viewModelScope.launch {
                val post = repository.getPostOnce(postId)
                if (post != null) {
                    loadCommentsForPost(post)
                } else {
                    _rawCommentsState.value = UiState.Success(emptyList())
                }
            }
        }
    }

    private fun findLoadedPost(postId: String): PostItem? {
        if (postId.isBlank()) return null
        (_activeWatchPost.value)?.takeIf { it.resolvedPostId == postId }?.let { return it }
        (_minimizedWatchPost.value)?.takeIf { it.resolvedPostId == postId }?.let { return it }
        (_rawPostsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.resolvedPostId == postId }?.let { return it }
        (userPostsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.resolvedPostId == postId }?.let { return it }
        (selectedCreatorPostsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.resolvedPostId == postId }?.let { return it }
        return null
    }

    private fun loadCommentsForPost(post: PostItem) {
        val postId = post.resolvedPostId
        _rawCommentsState.value = UiState.Loading
        viewModelScope.launch {
            val msgId = post.telegramCommentMessageId
            if (msgId <= 0L) {
                _rawCommentsState.value = UiState.Success(emptyList())
                return@launch
            }
            telegramStorage.fetchComments(msgId, postId)
                .onSuccess { list ->
                    _rawCommentsState.value = UiState.Success(list)
                }
                .onFailure { err ->
                    _rawCommentsState.value = UiState.Error(
                        friendlyNetworkMessage(err, "Unable to load comments.")
                    )
                }
        }
    }

    fun closeComments() {
        _activeCommentPostId.value = null
    }

    fun markPermissionsPrompted() {
        viewModelScope.launch {
            settingsStore.setHasPromptedPermissions(true)
        }
    }

    fun openSoundPage(post: PostItem) {
        if (post.resolvedSoundSourceRef.isBlank() && post.resolvedMediaRef.isBlank()) {
            _actionMessage.value = "Sound source is unavailable for this post."
            return
        }
        _activeSoundSpec.value = SoundSpec(
            soundId = post.resolvedSoundId,
            soundTitle = post.resolvedSoundTitle,
            authorId = post.resolvedSoundAuthorId,
            authorUsername = post.resolvedSoundAuthorUsername,
            sourceMediaRef = post.resolvedSoundSourceRef.ifBlank { post.resolvedMediaRef },
            thumbRef = post.resolvedSoundThumbRef
        )
    }

    fun closeSoundPage() {
        _activeSoundSpec.value = null
    }

    fun toggleSaveSound(soundId: String) {
        if (soundId.isBlank()) return
        val current = _savedSoundIds.value
        if (current.contains(soundId)) {
            _savedSoundIds.value = current - soundId
            _actionMessage.value = "Removed sound from saved."
        } else {
            _savedSoundIds.value = current + soundId
            _actionMessage.value = "Sound saved!"
        }
    }

    suspend fun resolveSoundLocalUri(soundSpec: SoundSpec): Uri? {
        val raw = soundSpec.sourceMediaRef.trim()
        if (raw.isBlank()) return null
        if (raw.startsWith("content://", ignoreCase = true) || raw.startsWith("file://", ignoreCase = true)) {
            return Uri.parse(raw)
        }
        val file = mediaCache.downloadToLocalFile(raw, defaultExt = "mp4") ?: return null
        return Uri.fromFile(file)
    }

    fun updatePostVisibility(postId: String, newVisibility: String) {
        if (postId.isBlank()) return
        val cleanVis = if (newVisibility.trim().equals("Private", ignoreCase = true)) "Private" else "Public"
        val previous = findLoadedPost(postId)?.visibility ?: "Public"
        _optimisticVisibilityOverrides.value = _optimisticVisibilityOverrides.value + (postId to cleanVis)
        if (cleanVis == "Public") {
            sessionUploadedIds.add(postId)
        }
        updatePostInLoadedFeed(postId) { it.copy(visibility = cleanVis) }
        _actionMessage.value = if (cleanVis == "Public") "Made Public now." else "Set to Private."

        viewModelScope.launch {
            repository.updatePostVisibility(postId, cleanVis)
                .onFailure { err ->
                    _optimisticVisibilityOverrides.value = _optimisticVisibilityOverrides.value + (postId to previous)
                    updatePostInLoadedFeed(postId) { it.copy(visibility = previous) }
                    _actionMessage.value = friendlyNetworkMessage(err, "Unable to update visibility.")
                }
        }
    }

    fun deletePost(postId: String) {
        if (postId.isBlank()) return
        _optimisticallyDeletedPostIds.value = _optimisticallyDeletedPostIds.value + postId
        val current = (_rawPostsState.value as? UiState.Success)?.data
        if (current != null) {
            _rawPostsState.value = UiState.Success(current.filterNot { it.resolvedPostId == postId })
        }
        if (_activeWatchPost.value?.resolvedPostId == postId) {
            com.example.ui.components.ActivePlayerCoordinator.stopAllExcept()
            _activeWatchPost.value = null
        }
        if (_minimizedWatchPost.value?.resolvedPostId == postId) {
            com.example.ui.components.ActivePlayerCoordinator.stopAllExcept()
            _minimizedWatchPost.value = null
        }
        if (_pendingShortPost.value?.resolvedPostId == postId) {
            _pendingShortPost.value = null
        }
        _actionMessage.value = "Deleted from your channel."

        viewModelScope.launch {
            repository.deletePost(postId)
                .onFailure { err ->
                    _optimisticallyDeletedPostIds.value = _optimisticallyDeletedPostIds.value - postId
                    _actionMessage.value = friendlyNetworkMessage(err, "Failed to delete post.")
                    refreshFeed()
                }
        }
    }

    fun deleteAllMyPosts() {
        val current = (_rawPostsState.value as? UiState.Success)?.data.orEmpty()
        val userPosts = (userPostsState.value as? UiState.Success)?.data.orEmpty()
        val ownIds = (current.filter { it.resolvedAuthorId == currentUserId } + userPosts)
            .map { it.resolvedPostId }
            .filter { it.isNotBlank() }
            .toSet()
        if (ownIds.isNotEmpty()) {
            _optimisticallyDeletedPostIds.value = _optimisticallyDeletedPostIds.value + ownIds
        }
        _rawPostsState.value = UiState.Success(current.filterNot { it.resolvedAuthorId == currentUserId })
        if (_activeWatchPost.value?.resolvedAuthorId == currentUserId) {
            com.example.ui.components.ActivePlayerCoordinator.stopAllExcept()
            _activeWatchPost.value = null
        }
        if (_minimizedWatchPost.value?.resolvedAuthorId == currentUserId) {
            com.example.ui.components.ActivePlayerCoordinator.stopAllExcept()
            _minimizedWatchPost.value = null
        }
        if (_pendingShortPost.value?.resolvedAuthorId == currentUserId) {
            _pendingShortPost.value = null
        }
        _actionMessage.value = "Clearing all your videos, Shorts & photos..."

        viewModelScope.launch {
            repository.deleteAllPostsForUser(currentUserId)
                .onSuccess { deletedCount ->
                    _actionMessage.value = if (deletedCount > 0) {
                        "Deleted all $deletedCount of your videos, Shorts & photos."
                    } else {
                        "All your videos, Shorts & photos have been cleared."
                    }
                }
                .onFailure { err ->
                    if (ownIds.isNotEmpty()) {
                        _optimisticallyDeletedPostIds.value = _optimisticallyDeletedPostIds.value - ownIds
                    }
                    _actionMessage.value = friendlyNetworkMessage(err, "Failed to delete all your posts.")
                    refreshFeed()
                }
        }
    }

    fun toggleLike(post: PostItem, forceLike: Boolean? = null) {
        val postId = post.resolvedPostId
        if (postId.isBlank()) return
        val latestPost = findLoadedPost(postId) ?: post
        val currentlyLiked = latestPost.likedBy.contains(currentUserId)
        val currentlyDisliked = latestPost.dislikedBy.contains(currentUserId)
        val shouldLike = forceLike ?: !currentlyLiked
        if (shouldLike == currentlyLiked) return
        if (!likeDebounceGate.tryAcquire(postId)) return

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
            val next = item.copy(
                likedBy = updatedLikes,
                likesCount = updatedLikes.size.toLong(),
                dislikedBy = updatedDislikes,
                dislikesCount = updatedDislikes.size.toLong()
            )
            optimisticLikeSnapshot[postId] = next
            next
        }

        viewModelScope.launch {
            try {
                repository.togglePostLike(postId, shouldLike, currentlyDisliked).onFailure { err ->
                    _actionMessage.value = friendlyNetworkMessage(err, "Failed to update like.")
                }
            } finally {
                likeDebounceGate.release(postId)
            }
        }
    }

    fun toggleDislike(post: PostItem) {
        val postId = post.resolvedPostId
        if (postId.isBlank()) return
        val latestPost = findLoadedPost(postId) ?: post
        val currentlyDisliked = latestPost.dislikedBy.contains(currentUserId)
        val currentlyLiked = latestPost.likedBy.contains(currentUserId)
        val shouldDislike = !currentlyDisliked
        if (!likeDebounceGate.tryAcquire(postId)) return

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
            val next = item.copy(
                likedBy = updatedLikes,
                likesCount = updatedLikes.size.toLong(),
                dislikedBy = updatedDislikes,
                dislikesCount = updatedDislikes.size.toLong()
            )
            optimisticLikeSnapshot[postId] = next
            next
        }

        viewModelScope.launch {
            try {
                repository.togglePostDislike(postId, shouldDislike, currentlyLiked).onFailure { err ->
                    _actionMessage.value = friendlyNetworkMessage(err, "Failed to update dislike.")
                }
            } finally {
                likeDebounceGate.release(postId)
            }
        }
    }

    fun toggleFollowUser(targetUserId: String) {
        if (targetUserId.isBlank() || targetUserId == currentUserId) return
        val wasFollowing = followingUserIds.value.contains(targetUserId)
        val optimisticFollowing = !wasFollowing
        _optimisticFollowingOverrides.value = _optimisticFollowingOverrides.value + (targetUserId to optimisticFollowing)
        _selectedCreatorChannel.value?.let { ch ->
            if (ch.resolvedUid == targetUserId) {
                val updatedFollowers = if (optimisticFollowing) {
                    (ch.followers + currentUserId).distinct()
                } else {
                    ch.followers.filterNot { it == currentUserId }
                }
                val delta = if (optimisticFollowing) 1L else -1L
                _selectedCreatorChannel.value = ch.copy(
                    followers = updatedFollowers,
                    followersCount = (ch.resolvedFollowersCount + delta).coerceAtLeast(0L)
                )
            }
        }

        viewModelScope.launch {
            repository.toggleFollowUser(currentUserId, targetUserId)
                .onSuccess { nowFollowing ->
                    _optimisticFollowingOverrides.value = _optimisticFollowingOverrides.value + (targetUserId to nowFollowing)
                }
                .onFailure { err ->
                    _optimisticFollowingOverrides.value = _optimisticFollowingOverrides.value + (targetUserId to wasFollowing)
                    _selectedCreatorChannel.value?.let { ch ->
                        if (ch.resolvedUid == targetUserId) {
                            val revertedFollowers = if (wasFollowing) {
                                (ch.followers + currentUserId).distinct()
                            } else {
                                ch.followers.filterNot { it == currentUserId }
                            }
                            val revertDelta = if (wasFollowing) 1L else -1L
                            _selectedCreatorChannel.value = ch.copy(
                                followers = revertedFollowers,
                                followersCount = (ch.resolvedFollowersCount + revertDelta).coerceAtLeast(0L)
                            )
                        }
                    }
                    _actionMessage.value = err.localizedMessage ?: "Unable to update follow status."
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
        parentCommentId: String = "",
        replyToUsername: String = "",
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
            parentCommentId = parentCommentId,
            replyToUsername = replyToUsername,
            createdAtMillis = System.currentTimeMillis()
        )
        val currentComments = (_rawCommentsState.value as? UiState.Success)?.data.orEmpty()
        _rawCommentsState.value = UiState.Success(currentComments + optimisticComment)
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
                        _actionMessage.value = friendlyNetworkMessage(err, "Attachment upload failed.")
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
                        mediaType = resolvedType,
                        parentCommentId = parentCommentId,
                        replyToUsername = replyToUsername
                    )
                    appendRes.onSuccess { updatedList ->
                        if (_activeCommentPostId.value == postId || _activeWatchPost.value?.resolvedPostId == postId) {
                            _rawCommentsState.value = UiState.Success(updatedList)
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
        val currentComments = (_rawCommentsState.value as? UiState.Success)?.data.orEmpty()
        val updatedLocal = currentComments.filterNot {
            (it.id.isNotBlank() && it.id == comment.id) ||
                (it.createdAtMillis == comment.createdAtMillis && it.userId == comment.userId && it.text == comment.text)
        }
        _rawCommentsState.value = UiState.Success(updatedLocal)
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
                            _rawCommentsState.value = UiState.Success(updatedList)
                        }
                        repository.incrementPostCommentCount(postId, exactCount = updatedList.size.toLong())
                        updatePostInLoadedFeed(postId) {
                            it.copy(commentsCount = updatedList.size.toLong())
                        }
                        _actionMessage.value = "Comment deleted."
                    }
                    .onFailure { err ->
                        _actionMessage.value = friendlyNetworkMessage(err, "Failed to delete comment.")
                    }
            } else {
                repository.incrementPostCommentCount(postId, exactCount = updatedLocal.size.toLong())
                _actionMessage.value = "Comment deleted."
            }
        }
    }

    fun submitContentReport(
        targetType: String,
        targetId: String,
        postId: String,
        targetAuthorId: String,
        targetAuthorUsername: String,
        targetTitle: String,
        reason: ReportReason,
        details: String,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        val profile = currentResolvedProfile()
        viewModelScope.launch {
            val report = ContentReport(
                targetType = targetType,
                targetId = targetId,
                postId = postId,
                targetAuthorId = targetAuthorId,
                targetAuthorUsername = targetAuthorUsername,
                targetTitle = targetTitle,
                reporterUid = currentUserId,
                reporterUsername = profile.username.ifBlank { profile.fullName },
                reason = reason.label,
                details = details.trim()
            )
            val res = repository.submitContentReport(report)
            res.onSuccess {
                _actionMessage.value = "Report submitted. Thank you for helping keep Vesper safe."
            }.onFailure { err ->
                _actionMessage.value = friendlyNetworkMessage(err, "Unable to submit report right now.")
            }
            onResult(res)
        }
    }

    fun blockUser(targetUserId: String, targetUsername: String) {
        val cleanId = targetUserId.trim()
        if (cleanId.isBlank() || cleanId == currentUserId) return
        viewModelScope.launch {
            settingsStore.blockUserId(cleanId)
            repository.blockUser(currentUserId, cleanId)
            if (_activeWatchPost.value?.resolvedAuthorId == cleanId) {
                closeWatchPost()
            }
            if (_selectedCreatorChannel.value?.resolvedUid == cleanId) {
                closeCreatorChannel()
            }
            _actionMessage.value = "Blocked @${targetUsername.ifBlank { "user" }}. Their content is now hidden."
        }
    }

    fun unblockUser(targetUserId: String) {
        val cleanId = targetUserId.trim()
        if (cleanId.isBlank()) return
        viewModelScope.launch {
            settingsStore.unblockUserId(cleanId)
            repository.unblockUser(currentUserId, cleanId)
            _actionMessage.value = "User unblocked."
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

    fun createGroup(
        name: String,
        topic: String,
        password: String? = null,
        onResult: (Result<String>) -> Unit
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("Enter a group name.")))
            return
        }
        val cleanTopic = topic.trim().ifBlank { "Community Lounge & Voice" }
        val cleanPass = password?.trim().orEmpty()
        val hasPass = cleanPass.isNotEmpty()
        val passHash = if (hasPass) com.example.data.hashGroupPassword(cleanPass) else ""
        val profile = currentResolvedProfile()
        val preId = repository.newGroupId()

        _selectedGroup.value = GroupRoom(
            id = preId,
            name = cleanName,
            topic = cleanTopic,
            creatorId = currentUserId,
            creatorUsername = profile.username.ifBlank { "member" },
            lastMessagePreview = "Group created by @${profile.username.ifBlank { "member" }}",
            hasPassword = hasPass,
            passwordHash = passHash
        )
        onResult(Result.success(preId))

        viewModelScope.launch {
            repository.createGroup(profile, cleanName, cleanTopic, password = cleanPass.ifBlank { null }, preallocatedId = preId)
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Group sync error — please retry."
                }
        }
    }

    fun updateGroupPassword(groupId: String, newPassword: String?, onResult: (Result<Unit>) -> Unit = {}) {
        if (groupId.isBlank()) return
        val cleanPass = newPassword?.trim().orEmpty()
        val hasPass = cleanPass.isNotEmpty()
        val passHash = if (hasPass) com.example.data.hashGroupPassword(cleanPass) else ""
        viewModelScope.launch {
            repository.updateGroupPassword(groupId, cleanPass.ifBlank { null })
                .onSuccess {
                    _selectedGroup.value?.let { cur ->
                        if (cur.id == groupId) {
                            _selectedGroup.value = cur.copy(hasPassword = hasPass, passwordHash = passHash)
                        }
                    }
                    _actionMessage.value = if (hasPass) "Group password updated." else "Group password removed."
                    onResult(Result.success(Unit))
                }
                .onFailure { err ->
                    _actionMessage.value = friendlyNetworkMessage(err, "Failed to update group password.")
                    onResult(Result.failure(err))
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

    fun deleteGroup(groupId: String) {
        if (groupId.isBlank()) return
        if (_selectedGroup.value?.id == groupId) {
            _selectedGroup.value = null
        }
        if (voiceEngine.activeGroupId.value == groupId) {
            voiceEngine.leaveVoiceRoom()
        }
        viewModelScope.launch {
            repository.deleteGroup(groupId)
                .onSuccess { _actionMessage.value = "Group deleted." }
                .onFailure { err -> _actionMessage.value = err.localizedMessage ?: "Unable to delete group." }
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
    fun toggleVoiceCamera() = voiceEngine.toggleCamera()
    fun setVoiceCameraEnabled(enabled: Boolean) = voiceEngine.setCameraEnabled(enabled)
    fun toggleVoiceSpeaker() = voiceEngine.toggleSpeakerphone()
    fun leaveVoiceRoom() = voiceEngine.leaveVoiceRoom()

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
        soundSpec: SoundSpec? = null
    ) {
        val stagedFrameThumbFile = selectedFrameThumbFile?.let { compressor.stageThumbFileSynchronously(it) }
        _actionMessage.value = "Uploading in background..."

        viewModelScope.launch {
            var tempThumbFile: File? = null
            var autoThumbFile: File? = null
            try {
                _uploadStatus.value = UploadStatus.CompressingMedia(
                    progress = 0.02f,
                    detail = "Preparing media in background..."
                )

                if (customThumbUri != null) {
                    tempThumbFile = compressor.compressThumbnailUnder100Kb(customThumbUri)
                }
                var resolvedThumbFile = tempThumbFile ?: stagedFrameThumbFile

                val effectiveMusicUri = musicUri ?: soundSpec?.let { spec ->
                    if (spec.sourceMediaRef.isNotBlank()) {
                        resolveSoundLocalUri(spec)
                    } else null
                }
                val effectiveReplaceAudio = if (musicUri != null) {
                    replaceOriginalAudio
                } else if (soundSpec != null && effectiveMusicUri != null) {
                    replaceOriginalAudio
                } else {
                    replaceOriginalAudio
                }

                val prepared = compressor.prepareMediaForUpload(
                    uri = mediaUri,
                    isVideoHint = isVideoHint,
                    trimStartMs = trimStartMs,
                    trimEndMs = trimEndMs,
                    musicUri = effectiveMusicUri,
                    replaceOriginalAudio = effectiveReplaceAudio,
                    onCompressionProgress = { progress, detail ->
                        _uploadStatus.value = UploadStatus.CompressingMedia(progress, detail)
                    }
                ).getOrElse { err ->
                    val msg = err.localizedMessage ?: "Unable to prepare selected video/photo."
                    _uploadStatus.value = UploadStatus.Error(msg)
                    _actionMessage.value = msg
                    return@launch
                }

                if (resolvedThumbFile == null && prepared.isVideo) {
                    autoThumbFile = compressor.extractFallbackThumbnail(mediaUri, prepared.file)
                    resolvedThumbFile = autoThumbFile
                }

                try {
                    val finalSizeLabel = VideoCompressionEngine.formatMb(prepared.finalBytes)
                    val origSizeLabel = VideoCompressionEngine.formatMb(prepared.originalBytes)
                    val uploadDetail = if (prepared.wasCompressed) {
                        "Optimized $origSizeLabel -> $finalSizeLabel • Uploading..."
                    } else {
                        "Uploading $finalSizeLabel..."
                    }

                    _uploadStatus.value = UploadStatus.UploadingMedia(0.03f, uploadDetail)
                    val profile = currentResolvedProfile()
                    val tag = when (targetType) {
                        UploadTargetType.LONG_VIDEO -> "vesper_video|@${profile.username}|$title"
                        UploadTargetType.SHORT_VIDEO -> "vesper_short|@${profile.username}|$title"
                        UploadTargetType.BANNER -> "vesper_banner|@${profile.username}|$title"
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
                        val msg = err.localizedMessage ?: "Media upload failed."
                        _uploadStatus.value = UploadStatus.Error(msg)
                        _actionMessage.value = msg
                        return@launch
                    }

                    val tgMedia = uploadResult.getOrThrow()
                    _uploadStatus.value = UploadStatus.PublishingToCloud
                    val finalMediaType = when {
                        targetType == UploadTargetType.BANNER -> "image"
                        prepared.isVideo -> "video"
                        else -> tgMedia.resourceType
                    }
                    val postTypeTag = when (targetType) {
                        UploadTargetType.LONG_VIDEO -> "video"
                        UploadTargetType.SHORT_VIDEO -> "short"
                        UploadTargetType.BANNER -> "banner"
                    }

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
                        postType = postTypeTag,
                        title = title.ifBlank { captionOrDescription.take(60) },
                        caption = captionOrDescription,
                        category = category,
                        visibility = visibility,
                        durationSec = durationSec,
                        aspectRatio = when {
                            isShort -> 9f / 16f
                            targetType == UploadTargetType.BANNER -> 16f / 9f
                            else -> aspectRatio
                        },
                        soundId = soundSpec?.soundId.orEmpty(),
                        soundTitle = soundSpec?.soundTitle.orEmpty(),
                        soundAuthorId = soundSpec?.authorId.orEmpty(),
                        soundAuthorUsername = soundSpec?.authorUsername.orEmpty(),
                        soundSourceMediaRef = soundSpec?.sourceMediaRef.orEmpty(),
                        soundThumbRef = soundSpec?.thumbRef.orEmpty()
                    )
                    publishRes.onSuccess { createdPost ->
                        sessionUploadedIds.add(createdPost.resolvedPostId)
                        if (isShort) {
                            _pendingShortPost.value = createdPost
                        }
                        val current = (_rawPostsState.value as? UiState.Success)?.data.orEmpty()
                        _rawPostsState.value = UiState.Success(
                            (listOf(createdPost) + current).distinctBy { it.resolvedPostId }
                        )
                        val label = when (targetType) {
                            UploadTargetType.SHORT_VIDEO -> "Short"
                            UploadTargetType.BANNER -> "Banner"
                            UploadTargetType.LONG_VIDEO -> "Video"
                        }
                        when (targetType) {
                            UploadTargetType.SHORT_VIDEO -> {
                                openShortPost(createdPost)
                                _uploadRedirectRoute.value = "reels" to createdPost
                            }
                            UploadTargetType.BANNER -> {
                                _uploadRedirectRoute.value = "profile" to createdPost
                            }
                            UploadTargetType.LONG_VIDEO -> {
                                _uploadRedirectRoute.value = "feed" to createdPost
                            }
                        }
                        _uploadStatus.value = UploadStatus.Success("$label published!")
                        _actionMessage.value = "$label published live!"
                    }.onFailure { err ->
                        val msg = err.localizedMessage ?: "Failed to publish."
                        _uploadStatus.value = UploadStatus.Error(msg)
                        _actionMessage.value = msg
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
                runCatching { autoThumbFile?.delete() }
                runCatching { stagedFrameThumbFile?.delete() }
            }
        }
    }

    fun updateProfile(
        fullName: String,
        username: String,
        bio: String,
        newAvatarUri: Uri?,
        newBannerUri: Uri? = null,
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

                var newBannerFileId: String? = null
                if (newBannerUri != null) {
                    val res = telegramStorage.uploadMedia(
                        uri = newBannerUri,
                        isVideoHint = false,
                        captionHint = "vesper_banner|$currentUserId",
                        onProgress = {}
                    )
                    res.onFailure { err ->
                        val msg = err.localizedMessage ?: "Banner upload failed."
                        _actionMessage.value = msg
                        onResult(Result.failure(err))
                        return@launch
                    }
                    newBannerFileId = res.getOrNull()?.fileId
                }

                val updateRes = repository.updateUserProfile(
                    uid = currentUserId,
                    fullName = fullName,
                    username = username,
                    bio = bio,
                    profilePicFileId = newProfilePicFileId,
                    bannerFileId = newBannerFileId
                )
                updateRes.onSuccess {
                    _actionMessage.value = "Channel saved."
                }.onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to update channel."
                }
                onResult(updateRes)
            } catch (t: Throwable) {
                Log.e(TAG, "Unhandled exception in updateProfile", t)
                _actionMessage.value = t.localizedMessage ?: "Channel update failed."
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

    private fun applyOptimisticPostOverrides(
        post: PostItem,
        visOverrides: Map<String, String>
    ): PostItem {
        val likedFixed = preserveOptimisticLikeState(post)
        val visOverride = visOverrides[post.resolvedPostId]
        return if (visOverride != null) likedFixed.copy(visibility = visOverride) else likedFixed
    }

    private fun preserveOptimisticLikeState(post: PostItem): PostItem {
        val pid = post.resolvedPostId
        if (pid.isBlank() || !likeDebounceGate.isOptimisticStateLocked(pid)) return post
        val snap = optimisticLikeSnapshot[pid] ?: return post
        return post.copy(
            likedBy = snap.likedBy,
            likesCount = snap.likesCount,
            dislikedBy = snap.dislikedBy,
            dislikesCount = snap.dislikesCount
        )
    }

    private fun updatePostInLoadedFeed(postId: String, transform: (PostItem) -> PostItem) {
        val current = (_rawPostsState.value as? UiState.Success)?.data
        if (current != null) {
            _rawPostsState.value = UiState.Success(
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
        val pendingShort = _pendingShortPost.value
        if (pendingShort != null && pendingShort.resolvedPostId == postId) {
            _pendingShortPost.value = transform(pendingShort)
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
        return friendlyNetworkMessage(rootError, "Unable to sync $streamName.")
    }

    private companion object {
        const val TAG = "VesperVM"
    }
}
