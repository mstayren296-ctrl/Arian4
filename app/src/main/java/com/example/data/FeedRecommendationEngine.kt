package com.example.data

import kotlin.math.exp
import kotlin.math.ln

/**
 * Smart recommendation and ranking engine for Vesper feeds.
 *
 * Ranks videos & Shorts using:
 * 1. Freshness (exponential recency decay)
 * 2. Engagement score (views, likes, comments vs dislikes)
 * 3. User interest affinity (categories & creators from watch history + subscriptions)
 * 4. Strict 16:9 (video) vs 9:16 (short) vs banner separation + blocked user filtering.
 */
object FeedRecommendationEngine {

    fun rankLongFormVideos(
        posts: List<PostItem>,
        currentUserId: String,
        watchHistoryIds: List<String> = emptyList(),
        followingUserIds: Set<String> = emptySet(),
        blockedUserIds: Set<String> = emptySet(),
        refreshEpoch: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PostItem> = rankByType(
        posts = posts,
        predicate = { it.isLongVideo },
        currentUserId = currentUserId,
        watchHistoryIds = watchHistoryIds,
        followingUserIds = followingUserIds,
        blockedUserIds = blockedUserIds,
        refreshEpoch = refreshEpoch,
        nowMillis = nowMillis
    )

    fun rankShortsFeed(
        posts: List<PostItem>,
        currentUserId: String,
        watchHistoryIds: List<String> = emptyList(),
        followingUserIds: Set<String> = emptySet(),
        blockedUserIds: Set<String> = emptySet(),
        refreshEpoch: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PostItem> = rankByType(
        posts = posts,
        predicate = { it.isShortVideo },
        currentUserId = currentUserId,
        watchHistoryIds = watchHistoryIds,
        followingUserIds = followingUserIds,
        blockedUserIds = blockedUserIds,
        refreshEpoch = refreshEpoch,
        nowMillis = nowMillis
    )

    private fun rankByType(
        posts: List<PostItem>,
        predicate: (PostItem) -> Boolean,
        currentUserId: String,
        watchHistoryIds: List<String>,
        followingUserIds: Set<String>,
        blockedUserIds: Set<String>,
        refreshEpoch: Int,
        nowMillis: Long
    ): List<PostItem> {
        val visible = posts.filter { post ->
            post.resolvedPostId.isNotBlank() &&
                post.resolvedMediaRef.isNotBlank() &&
                post.isVisibleTo(currentUserId) &&
                !blockedUserIds.contains(post.resolvedAuthorId)
        }
        val watchedSet = watchHistoryIds.toHashSet()
        val watchedPosts = visible.filter { watchedSet.contains(it.resolvedPostId) }

        val categoryWeights = mutableMapOf<String, Double>()
        val creatorWeights = mutableMapOf<String, Double>()
        watchedPosts.forEachIndexed { idx, item ->
            val recencyWeight = 1.0 / (1.0 + idx * 0.15)
            val cat = item.category.trim().lowercase()
            if (cat.isNotBlank()) {
                categoryWeights[cat] = (categoryWeights[cat] ?: 0.0) + recencyWeight
            }
            val author = item.resolvedAuthorId
            if (author.isNotBlank()) {
                creatorWeights[author] = (creatorWeights[author] ?: 0.0) + recencyWeight
            }
        }

        return visible
            .filter(predicate)
            .sortedWith(
                compareByDescending<PostItem> { post ->
                    computeScore(
                        post = post,
                        watchedSet = watchedSet,
                        categoryWeights = categoryWeights,
                        creatorWeights = creatorWeights,
                        followingUserIds = followingUserIds,
                        refreshEpoch = refreshEpoch,
                        nowMillis = nowMillis
                    )
                }.thenByDescending { (it.createdAt ?: it.timestamp)?.toDate()?.time ?: 0L }
            )
    }

    fun computeScore(
        post: PostItem,
        watchedSet: Set<String>,
        categoryWeights: Map<String, Double>,
        creatorWeights: Map<String, Double>,
        followingUserIds: Set<String>,
        refreshEpoch: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ): Double {
        val createdMs = (post.createdAt ?: post.timestamp)?.toDate()?.time ?: nowMillis
        val ageHours = ((nowMillis - createdMs).coerceAtLeast(0L)) / 3_600_000.0

        // Freshness score: decays smoothly over days, strongly favoring newest uploads
        val freshnessScore = 60.0 * exp(-ageHours / 36.0)

        // Engagement score with logarithmic scaling so viral posts don't starve fresh uploads
        val engagementScore =
            ln(1.0 + post.viewsCount.coerceAtLeast(0L).toDouble()) * 4.5 +
                ln(1.0 + post.likesCount.coerceAtLeast(0L).toDouble()) * 9.0 +
                ln(1.0 + post.commentsCount.coerceAtLeast(0L).toDouble()) * 11.0 -
                ln(1.0 + post.dislikesCount.coerceAtLeast(0L).toDouble()) * 3.5

        // Interest affinity from watch history & subscriptions
        val catAffinity = (categoryWeights[post.category.trim().lowercase()] ?: 0.0).coerceAtMost(3.0) * 8.0
        val creatorAffinity = (creatorWeights[post.resolvedAuthorId] ?: 0.0).coerceAtMost(3.0) * 6.0
        val subscriptionBoost = if (followingUserIds.contains(post.resolvedAuthorId)) 18.0 else 0.0

        // Gentle novelty penalty if the user already watched this exact item
        val alreadyWatchedPenalty = if (watchedSet.contains(post.resolvedPostId)) -10.0 else 0.0

        // Subtle deterministic rotation when user pulls to refresh so feed never feels frozen in place
        val refreshRotationBoost = if (refreshEpoch > 0) {
            val mixedHash = (post.resolvedPostId.hashCode() xor (refreshEpoch * 0x9E3779B9.toInt()))
            ((mixedHash ushr 1) % 100) * 0.16
        } else 0.0

        return freshnessScore + engagementScore + catAffinity + creatorAffinity + subscriptionBoost + alreadyWatchedPenalty + refreshRotationBoost
    }
}

/**
 * Enforces a short click debounce cooldown and in-flight lock per post ID
 * to prevent rapid duplicate clicks without blocking quick Like <-> Dislike switches.
 */
class LikeDebounceGate(private val cooldownMs: Long = 120L) {
    private val lastTapByAction = HashMap<String, Long>()
    private val lockedUntilMsByPost = HashMap<String, Long>()
    private val activeTokenByPost = HashMap<String, Long>()
    private var nextToken: Long = 1L

    @Synchronized
    fun tryAcquire(
        postId: String,
        actionKey: String = postId,
        nowMs: Long = System.currentTimeMillis()
    ): Long? {
        if (postId.isBlank()) return null
        val lastTap = lastTapByAction[actionKey] ?: 0L
        if (nowMs - lastTap < cooldownMs) return null
        lastTapByAction[actionKey] = nowMs
        val token = nextToken++
        activeTokenByPost[postId] = token
        lockedUntilMsByPost[postId] = nowMs + 3_000L
        return token
    }

    @Synchronized
    fun release(postId: String, token: Long, nowMs: Long = System.currentTimeMillis()) {
        if (activeTokenByPost[postId] == token) {
            activeTokenByPost.remove(postId)
            lockedUntilMsByPost[postId] = nowMs + 2_200L
        }
    }

    @Synchronized
    fun unlock(postId: String, token: Long) {
        if (activeTokenByPost[postId] == token) {
            activeTokenByPost.remove(postId)
            lockedUntilMsByPost.remove(postId)
        }
    }

    @Synchronized
    fun isOptimisticStateLocked(postId: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (activeTokenByPost.containsKey(postId)) return true
        val until = lockedUntilMsByPost[postId] ?: return false
        return nowMs < until
    }
}
