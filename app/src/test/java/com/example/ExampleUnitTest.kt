package com.example

import com.example.data.ResolvedTelegramConfig
import com.example.data.TelegramCommentCodec
import com.example.data.TelegramCommentRecord
import com.example.data.TelegramMediaRefs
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
}
