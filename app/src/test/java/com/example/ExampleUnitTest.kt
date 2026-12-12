package com.example

import com.example.data.PostItem
import com.example.data.ResolvedTelegramConfig
import com.example.data.TelegramCommentCodec
import com.example.data.TelegramCommentRecord
import com.example.data.TelegramMediaRefs
import com.example.data.UserProfile
import com.example.data.VIEW_QUALIFIED_THRESHOLD_MS
import com.example.data.formatYouTubeCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun resolvedTelegramConfig_parsesStandardAndPrefixedValues() {
        val standard = ResolvedTelegramConfig.parse(
            rawBotToken = "1234567890:AAFakeUnitTestBotTokenValue1234567",
            rawChannelId = "-1006085305046"
        )
        assertTrue(standard.isConfigured)
        assertFalse(standard.hasPlaceholder)
        assertEquals("1234567890:AAFakeUnitTestBotTokenValue1234567", standard.botToken)
        assertEquals("-1006085305046", standard.channelId)
        assertEquals(
            "https://api.telegram.org/bot1234567890:AAFakeUnitTestBotTokenValue1234567",
            standard.apiBaseUrl
        )
        assertEquals(
            "https://api.telegram.org/file/bot1234567890:AAFakeUnitTestBotTokenValue1234567",
            standard.fileBaseUrl
        )

        val prefixed = ResolvedTelegramConfig.parse(
            rawBotToken = "  \"TELEGRAM_BOT_TOKEN=987654321:AABotTokenTestValue999\" ",
            rawChannelId = " 'TELEGRAM_CHANNEL_ID=-100999888777' "
        )
        assertTrue(prefixed.isConfigured)
        assertEquals("987654321:AABotTokenTestValue999", prefixed.botToken)
        assertEquals("-100999888777", prefixed.channelId)

        val fallbackChannel = ResolvedTelegramConfig.parse(
            rawBotToken = "111222333:AAAnotherFakeToken",
            rawChannelId = "   "
        )
        assertEquals(ResolvedTelegramConfig.DEFAULT_CHANNEL_ID, fallbackChannel.channelId)

        val positiveChannelMissingMinus = ResolvedTelegramConfig.parse(
            rawBotToken = "111222333:AAAnotherFakeToken",
            rawChannelId = "1006085305046"
        )
        assertEquals("-1006085305046", positiveChannelMissingMinus.channelId)
    }

    @Test
    fun resolvedTelegramConfig_rejectsPlaceholders() {
        val placeholder = ResolvedTelegramConfig.parse("your_telegram_bot_token")
        assertFalse(placeholder.isConfigured)
        assertTrue(placeholder.hasPlaceholder)

        val bracketed = ResolvedTelegramConfig.parse("<TELEGRAM_BOT_TOKEN>")
        assertFalse(bracketed.isConfigured)
        assertTrue(bracketed.hasPlaceholder)

        val missingColon = ResolvedTelegramConfig.parse("notavalidtokenwithoutcolon")
        assertFalse(missingColon.isConfigured)
    }

    @Test
    fun telegramMediaRefs_normalizesAndDetectsTelegramIds() {
        val fileId = "AgACAgUAAxkBAAIBamZ12345abc"
        assertEquals("tg://$fileId", TelegramMediaRefs.toStorageRef(fileId))
        assertEquals("tg://$fileId", TelegramMediaRefs.toStorageRef("tg://$fileId"))
        assertEquals(fileId, TelegramMediaRefs.extractFileId("tg://$fileId"))
        assertEquals(fileId, TelegramMediaRefs.extractFileId(fileId))
        assertTrue(TelegramMediaRefs.isTelegramRef("tg://$fileId"))
        assertTrue(TelegramMediaRefs.isTelegramRef(fileId))

        assertEquals("https://example.com/a.jpg", TelegramMediaRefs.toStorageRef("https://example.com/a.jpg"))
        assertNull(TelegramMediaRefs.extractFileId("https://example.com/a.jpg"))
        assertNull(TelegramMediaRefs.extractFileId("content://media/external/video/1"))
        assertFalse(TelegramMediaRefs.isTelegramRef("https://example.com/a.jpg"))
    }

    @Test
    fun telegramCommentCodec_parsesAppendsEscapesAndClampsToTelegramLimit() {
        val (firstJson, firstList) = TelegramCommentCodec.appendAndSerialize(
            existingRawText = "[]",
            newComment = TelegramCommentRecord(
                user = "aria",
                userId = "u1",
                avatar = "tg://avatar_file_1",
                text = "Cinematography is \"unreal\"!\nঅসাধারণ",
                time = 1700000001000L
            )
        )
        assertEquals(1, firstList.size)
        assertEquals("aria", firstList[0].username)
        assertEquals("tg://avatar_file_1", firstList[0].userAvatarUrl)
        assertEquals("Cinematography is \"unreal\"!\nঅসাধারণ", firstList[0].text)

        val parsed = TelegramCommentCodec.parseComments(firstJson, postId = "p1")
        assertEquals(1, parsed.size)
        assertEquals("p1", parsed[0].postId)
        assertEquals("Cinematography is \"unreal\"!\nঅসাধারণ", parsed[0].text)

        var rollingJson = firstJson
        for (i in 1..100) {
            val res = TelegramCommentCodec.appendAndSerialize(
                existingRawText = rollingJson,
                newComment = TelegramCommentRecord(
                    user = "user_$i",
                    userId = "uid_$i",
                    text = "Long comment payload number $i " + "x".repeat(60),
                    time = 1700000001000L + i
                )
            )
            rollingJson = res.first
        }
        assertTrue("Serialized JSON exceeded Telegram limit: ${rollingJson.length}", rollingJson.length <= 3950)
        val trimmedList = TelegramCommentCodec.parseComments(rollingJson, postId = "p1")
        assertTrue(trimmedList.isNotEmpty())
        assertEquals("user_100", trimmedList.last().username)
    }

    @Test
    fun telegramCommentCodec_deletesCommentCleanly() {
        val (firstJson, _) = TelegramCommentCodec.appendAndSerialize(
            existingRawText = "[]",
            newComment = TelegramCommentRecord(
                user = "alice",
                userId = "u1",
                text = "First comment",
                time = 1001L
            )
        )
        val (secondJson, twoComments) = TelegramCommentCodec.appendAndSerialize(
            existingRawText = firstJson,
            newComment = TelegramCommentRecord(
                user = "bob",
                userId = "u2",
                text = "Delete me",
                time = 1002L
            )
        )
        assertEquals(2, twoComments.size)

        val (afterDeleteJson, remaining) = TelegramCommentCodec.deleteAndSerialize(
            existingRawText = secondJson,
            targetTime = 1002L,
            targetUserId = "u2",
            targetText = "Delete me"
        )
        assertEquals(1, remaining.size)
        assertEquals("alice", remaining[0].username)
        assertEquals("First comment", remaining[0].text)

        val (emptyJson, noneLeft) = TelegramCommentCodec.deleteAndSerialize(
            existingRawText = afterDeleteJson,
            targetTime = 1001L,
            targetUserId = "u1",
            targetText = "First comment"
        )
        assertEquals("[]", emptyJson)
        assertTrue(noneLeft.isEmpty())
    }

    @Test
    fun youtubeFormattingAndViewThreshold_matchSpec() {
        assertEquals(30_000L, VIEW_QUALIFIED_THRESHOLD_MS)
        assertEquals("0", formatYouTubeCount(-5L))
        assertEquals("0", formatYouTubeCount(0L))
        assertEquals("999", formatYouTubeCount(999L))
        assertEquals("1K", formatYouTubeCount(1_000L))
        assertEquals("1.5K", formatYouTubeCount(1_500L))
        assertEquals("12K", formatYouTubeCount(12_400L))
        assertEquals("1.2M", formatYouTubeCount(1_200_000L))
        assertEquals("1B", formatYouTubeCount(1_000_000_000L))
    }

    @Test
    fun postItemAndProfile_classifyContentAndVisibilityCorrectly() {
        val photoPost = PostItem(
            id = "p_img",
            userId = "u1",
            mediaType = "image",
            isReel = false,
            aspectRatio = 4f / 3f,
            visibility = "Public"
        )
        assertTrue(photoPost.isPhotoPost)
        assertFalse(photoPost.isShortVideo)
        assertFalse(photoPost.isLongVideo)
        assertTrue(photoPost.isVisibleTo("u2"))

        val shortPost = PostItem(
            id = "p_short",
            userId = "u1",
            mediaType = "video",
            isReel = true,
            aspectRatio = 9f / 16f,
            visibility = "Private"
        )
        assertFalse(shortPost.isPhotoPost)
        assertTrue(shortPost.isShortVideo)
        assertFalse(shortPost.isLongVideo)
        assertTrue(shortPost.isVisibleTo("u1"))
        assertFalse(shortPost.isVisibleTo("u2"))

        val longVideo = PostItem(
            id = "p_long",
            userId = "u1",
            mediaType = "video",
            isReel = false,
            aspectRatio = 16f / 9f
        )
        assertFalse(longVideo.isPhotoPost)
        assertFalse(longVideo.isShortVideo)
        assertTrue(longVideo.isLongVideo)

        val profileWithBanner = UserProfile(bannerFileId = "tg://banner_1", bannerUrl = "https://fallback")
        assertEquals("tg://banner_1", profileWithBanner.resolvedBannerRef)
        val profileFallbackBanner = UserProfile(bannerFileId = "", bannerUrl = "https://fallback")
        assertEquals("https://fallback", profileFallbackBanner.resolvedBannerRef)
    }

    @Test
    fun firestoreMappers_safelyParsesHeterogeneousMaps() {
        val rawPostMap = mapOf(
            "authorId" to "creator_xyz",
            "caption" to "Amazing video #vlog",
            "title" to "My Great Journey",
            "telegramMediaFileId" to "tg://vid_12345",
            "telegramThumbFileId" to "tg://thumb_12345",
            "mediaType" to "video",
            "isReel" to true,
            "likesCount" to 42,
            "commentsCount" to 15L,
            "viewsCount" to 999.0,
            "durationSec" to 180,
            "likedBy" to listOf("u1", "u2"),
            "visibility" to "Public"
        )

        val post = com.example.data.FirestoreMappers.mapToPostItem("doc_p1", rawPostMap)
        assertEquals("doc_p1", post.id)
        assertEquals("creator_xyz", post.resolvedAuthorId)
        assertEquals("My Great Journey", post.title)
        assertEquals("tg://vid_12345", post.resolvedMediaRef)
        assertEquals("tg://thumb_12345", post.resolvedThumbRef)
        assertEquals(42L, post.likesCount)
        assertEquals(15L, post.commentsCount)
        assertEquals(999L, post.viewsCount)
        assertEquals(180, post.durationSec)
        assertTrue(post.isShortVideo)
        assertTrue(post.likedBy.contains("u1"))
        assertTrue(post.likedBy.contains("u2"))
        assertTrue(post.isVisibleTo("any_user"))

        val rawUserMap = mapOf(
            "fullName" to "Arif Vai",
            "username" to "arifvai01",
            "bio" to "Food lover & creator",
            "followersCount" to 32300,
            "followingCount" to 15L,
            "followers" to listOf("u1", "u2", "u3"),
            "bannerFileId" to "tg://banner_arif"
        )
        val user = com.example.data.FirestoreMappers.mapToUserProfile("user_arif", rawUserMap)
        assertEquals("user_arif", user.resolvedUid)
        assertEquals("Arif Vai", user.fullName)
        assertEquals("arifvai01", user.username)
        assertEquals(32300L, user.resolvedFollowersCount)
        assertEquals(15L, user.resolvedFollowingCount)
        assertEquals(3, user.followers.size)
        assertEquals("tg://banner_arif", user.resolvedBannerRef)
    }

    @Test
    fun shortsSortingAndRelativeAge_workAccurately() {
        val p1 = PostItem(id = "1", viewsCount = 100L)
        val p2 = PostItem(id = "2", viewsCount = 5000L)
        val p3 = PostItem(id = "3", viewsCount = 20L)

        val list = listOf(p1, p2, p3)
        val popular = list.sortedByDescending { it.viewsCount }
        assertEquals("2", popular[0].id)
        assertEquals("1", popular[1].id)
        assertEquals("3", popular[2].id)

        val justNow = com.example.ui.components.formatRelativeAge(System.currentTimeMillis() - 10_000L)
        assertEquals("Just now", justNow)

        val minsAgo = com.example.ui.components.formatRelativeAge(System.currentTimeMillis() - 300_000L)
        assertEquals("5m ago", minsAgo)
    }

    @Test
    fun telegramChannelWebScraper_parsesVideosPhotosAndConvertsToPostItem() {
        val sampleHtml = """
            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message js-widget_message" data-post="scoalmediya/101">
                <div class="tgme_widget_message_text js-message_text">Morning Vlog #short<br/>Hello &amp; Welcome!</div>
                <video src="https://cdn4.telegram-cdn.org/file/video101.mp4" poster="https://cdn4.telegram-cdn.org/file/poster101.jpg"></video>
                <time datetime="2026-12-10T10:15:30+00:00"></time>
              </div>
            </div>
            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message js-widget_message" data-post="scoalmediya/102">
                <div class="tgme_widget_message_text js-message_text">Sunset Photo</div>
                <a class="tgme_widget_message_photo_wrap" style="background-image:url('https://cdn4.telegram-cdn.org/file/photo102.jpg')"></a>
                <time datetime="2026-12-11T12:00:00+00:00"></time>
              </div>
            </div>
        """.trimIndent()

        val parsed = com.example.data.TelegramChannelWebScraper.parseTelegramHtml(sampleHtml)
        assertEquals(2, parsed.size)
        // Sorted reverse chronologically (102 newer than 101)
        assertEquals("scoalmediya_102", parsed[0].postId)
        assertEquals("image", parsed[0].mediaType)
        assertEquals("https://cdn4.telegram-cdn.org/file/photo102.jpg", parsed[0].mediaUrl)
        assertEquals("Sunset Photo", parsed[0].caption)

        assertEquals("scoalmediya_101", parsed[1].postId)
        assertEquals("video", parsed[1].mediaType)
        assertEquals("https://cdn4.telegram-cdn.org/file/video101.mp4", parsed[1].mediaUrl)
        assertEquals("https://cdn4.telegram-cdn.org/file/poster101.jpg", parsed[1].thumbnailUrl)
        assertEquals("Morning Vlog #short\nHello & Welcome!", parsed[1].caption)

        val videoPost = parsed[1].toPostItem()
        assertEquals("channel_scoalmediya", videoPost.resolvedAuthorId)
        assertEquals("scoalmediya", videoPost.username)
        assertTrue(videoPost.isShortVideo)
        assertEquals("Morning Vlog #short", videoPost.resolvedTitle)
    }

    @Test
    fun firestoreMappers_parsesRtdbBooleanMapsAndEpochTimestamps() {
        val rtdbPostMap = mapOf(
            "postId" to "rtdb_p1",
            "userId" to "uid_rtdb",
            "videoUrl" to "tg://vid_rtdb",
            "mediaType" to "video",
            "title" to "RTDB Video",
            "likedBy" to mapOf("u1" to true, "u2" to false, "u3" to true),
            "createdAt" to 1765400000000L
        )
        val post = com.example.data.FirestoreMappers.mapToPostItem("rtdb_p1", rtdbPostMap)
        assertEquals(listOf("u1", "u3"), post.likedBy)
        assertEquals(2L, post.likesCount)
        assertEquals(1765400000000L, post.createdAt?.toDate()?.time)
    }

    @Test
    fun postTypeSeparationAndPaginationPageSize_areStrictlyEnforced() {
        assertEquals(5, com.example.data.VesperRepository.FEED_PAGE_SIZE)

        val videoPost = com.example.data.FirestoreMappers.mapToPostItem(
            "p_vid",
            mapOf("postType" to "video", "mediaType" to "video", "isReel" to true)
        )
        assertTrue(videoPost.isLongVideo)
        assertFalse(videoPost.isShortVideo)
        assertFalse(videoPost.isBannerPost)

        val shortPost = com.example.data.FirestoreMappers.mapToPostItem(
            "p_short",
            mapOf("post_type" to "short", "mediaType" to "video", "isReel" to false)
        )
        assertTrue(shortPost.isShortVideo)
        assertFalse(shortPost.isLongVideo)
        assertFalse(shortPost.isBannerPost)

        val bannerPost = com.example.data.FirestoreMappers.mapToPostItem(
            "p_banner",
            mapOf("postType" to "banner", "mediaType" to "image")
        )
        assertTrue(bannerPost.isBannerPost)
        assertFalse(bannerPost.isLongVideo)
        assertFalse(bannerPost.isShortVideo)
    }

    @Test
    fun telegramCommentCodec_preservesNestedReplyFields() {
        val (parentJson, _) = TelegramCommentCodec.appendAndSerialize(
            existingRawText = "[]",
            newComment = TelegramCommentRecord(
                user = "creator",
                userId = "u_creator",
                text = "Check 01:25 for the tip!",
                time = 2000L
            )
        )
        val (withReplyJson, list) = TelegramCommentCodec.appendAndSerialize(
            existingRawText = parentJson,
            newComment = TelegramCommentRecord(
                user = "viewer",
                userId = "u_viewer",
                text = "Thanks for the timestamp!",
                parentId = "2000",
                replyTo = "creator",
                time = 2005L
            )
        )
        assertEquals(2, list.size)
        val parsed = TelegramCommentCodec.parseComments(withReplyJson, postId = "p_vid")
        assertEquals("", parsed[0].parentCommentId)
        assertEquals("2000", parsed[1].parentCommentId)
        assertEquals("creator", parsed[1].replyToUsername)
    }

    @Test
    fun feedRecommendationEngine_ranksByRelevanceAndFiltersBlockedOrWrongTypes() {
        val now = 1_800_000_000_000L
        val olderEngagedFollowed = PostItem(
            id = "v_followed",
            userId = "creator_fav",
            mediaType = "video",
            postType = "video",
            mediaUrl = "https://cdn.example.com/v1.mp4",
            category = "Tech",
            viewsCount = 25_000L,
            likesCount = 1_500L,
            commentsCount = 120L,
            createdAt = com.google.firebase.Timestamp(java.util.Date(now - 6 * 3_600_000L))
        )
        val coldLowEngagement = PostItem(
            id = "v_cold",
            userId = "creator_other",
            mediaType = "video",
            postType = "video",
            mediaUrl = "https://cdn.example.com/v2.mp4",
            category = "Music",
            viewsCount = 2L,
            likesCount = 0L,
            commentsCount = 0L,
            createdAt = com.google.firebase.Timestamp(java.util.Date(now - 72 * 3_600_000L))
        )
        val blockedCreatorVideo = PostItem(
            id = "v_blocked",
            userId = "creator_blocked",
            mediaType = "video",
            postType = "video",
            mediaUrl = "https://cdn.example.com/v3.mp4",
            viewsCount = 999_999L,
            createdAt = com.google.firebase.Timestamp(java.util.Date(now - 1_000L))
        )
        val shortVideo = PostItem(
            id = "s_1",
            userId = "creator_fav",
            mediaType = "video",
            postType = "short",
            isReel = true,
            mediaUrl = "https://cdn.example.com/s1.mp4",
            createdAt = com.google.firebase.Timestamp(java.util.Date(now - 1_000L))
        )
        val bannerPost = PostItem(
            id = "b_1",
            userId = "creator_fav",
            mediaType = "image",
            postType = "banner",
            mediaUrl = "https://cdn.example.com/b1.jpg",
            createdAt = com.google.firebase.Timestamp(java.util.Date(now - 1_000L))
        )

        val allItems = listOf(coldLowEngagement, blockedCreatorVideo, shortVideo, bannerPost, olderEngagedFollowed)
        val rankedLong = com.example.data.FeedRecommendationEngine.rankLongFormVideos(
            posts = allItems,
            currentUserId = "viewer_1",
            followingUserIds = setOf("creator_fav"),
            blockedUserIds = setOf("creator_blocked"),
            nowMillis = now
        )
        assertEquals(listOf("v_followed", "v_cold"), rankedLong.map { it.id })

        val rankedShorts = com.example.data.FeedRecommendationEngine.rankShortsFeed(
            posts = allItems,
            currentUserId = "viewer_1",
            blockedUserIds = setOf("creator_blocked"),
            nowMillis = now
        )
        assertEquals(listOf("s_1"), rankedShorts.map { it.id })
    }

    @Test
    fun likeDebounceGate_preventsRapidTapsAndHoldsOptimisticLock() {
        val gate = com.example.data.LikeDebounceGate(cooldownMs = 500L)
        assertTrue(gate.tryAcquire("short_1", nowMs = 1_000L))
        assertTrue(gate.isOptimisticStateLocked("short_1", nowMs = 1_050L))
        // Rapid tap while in-flight and within 500ms must be rejected
        assertFalse(gate.tryAcquire("short_1", nowMs = 1_100L))

        gate.release("short_1", nowMs = 1_200L)
        // Within 500ms cooldown from initial tap (1000..1499), still blocked
        assertFalse(gate.tryAcquire("short_1", nowMs = 1_350L))
        // Still locked briefly to ignore stale Firebase snapshot echo
        assertTrue(gate.isOptimisticStateLocked("short_1", nowMs = 1_400L))

        // After cooldown (500ms) and after release, a new tap succeeds
        assertTrue(gate.tryAcquire("short_1", nowMs = 1_600L))
        // Independent post IDs do not block one another
        assertTrue(gate.tryAcquire("short_2", nowMs = 1_600L))
    }

    @Test
    fun groupRoom_passwordHashingAndVerification_workForOpenAndLockedRooms() {
        val openRoom = com.example.data.GroupRoom(
            id = "g_open",
            name = "Chill Lounge",
            hasPassword = false,
            passwordHash = ""
        )
        assertFalse(openRoom.isPasswordProtected)
        assertTrue(openRoom.verifyPassword(""))
        assertTrue(openRoom.verifyPassword("anything"))

        val hash = com.example.data.hashGroupPassword("secret42")
        assertTrue(hash.isNotBlank())
        val lockedRoom = com.example.data.GroupRoom(
            id = "g_locked",
            name = "VIP Room",
            hasPassword = true,
            passwordHash = hash
        )
        assertTrue(lockedRoom.isPasswordProtected)
        assertTrue(lockedRoom.verifyPassword("secret42"))
        assertTrue(lockedRoom.verifyPassword("  secret42  "))
        assertFalse(lockedRoom.verifyPassword("wrong"))
        assertFalse(lockedRoom.verifyPassword(""))
    }

    @Test
    fun homeFeed_excludesChannelLogosBannersAndImages() {
        val now = 1_800_000_000_000L
        val regularVideo = PostItem(
            id = "vid_1",
            userId = "u1",
            mediaType = "video",
            postType = "video",
            mediaUrl = "https://cdn.example.com/video.mp4",
            createdAt = com.google.firebase.Timestamp(java.util.Date(now - 5_000L))
        )
        val bannerUpload = PostItem(
            id = "banner_1",
            userId = "u1",
            mediaType = "image",
            postType = "banner",
            mediaUrl = "https://cdn.example.com/banner.jpg",
            createdAt = com.google.firebase.Timestamp(java.util.Date(now - 1_000L))
        )
        val imageLogoUpload = PostItem(
            id = "logo_1",
            userId = "u1",
            mediaType = "image",
            postType = "image",
            mediaUrl = "https://cdn.example.com/logo.png",
            createdAt = com.google.firebase.Timestamp(java.util.Date(now - 500L))
        )

        val homeVideos = com.example.data.FeedRecommendationEngine.rankLongFormVideos(
            posts = listOf(bannerUpload, imageLogoUpload, regularVideo),
            currentUserId = "viewer_1",
            nowMillis = now
        )
        assertEquals(listOf("vid_1"), homeVideos.map { it.id })
    }

    @Test
    fun likeDebounceGate_holdsOptimisticLockForExtendedSnapshotWindow() {
        val gate = com.example.data.LikeDebounceGate(cooldownMs = 700L)
        assertTrue(gate.tryAcquire("vid_99", nowMs = 10_000L))
        gate.release("vid_99", nowMs = 10_200L)
        // Optimistic lock holds for 2.5s post-release to block stale server snapshot flicker
        assertTrue(gate.isOptimisticStateLocked("vid_99", nowMs = 12_000L))
        assertFalse(gate.isOptimisticStateLocked("vid_99", nowMs = 13_000L))
    }
}


