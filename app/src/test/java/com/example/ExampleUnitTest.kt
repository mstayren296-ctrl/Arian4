package com.example

import com.example.data.ResolvedImageKitConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun resolvedImageKitConfig_parsesStandardAndPrefixedKeys() {
        val standard = ResolvedImageKitConfig.parse(
            rawPrivateKey = "private_dummyKeyForTest123=",
            rawUrlEndpoint = "https://ik.imagekit.io/emoudvvoe"
        )
        assertTrue(standard.isConfigured)
        assertEquals("https://ik.imagekit.io/emoudvvoe", standard.urlEndpoint)
        assertEquals("private_dummyKeyForTest123=", standard.privateKey)
        assertEquals("https://upload.imagekit.io/api/v1/files/upload", standard.uploadEndpoint)

        val prefixed = ResolvedImageKitConfig.parse(
            rawPrivateKey = "  \"IMAGEKIT_PRIVATE_KEY=private_anotherDummyKey456=\"  ",
            rawUrlEndpoint = "https://ik.imagekit.io/emoudvvoe/"
        )
        assertTrue(prefixed.isConfigured)
        assertEquals("https://ik.imagekit.io/emoudvvoe", prefixed.urlEndpoint)
        assertEquals("private_anotherDummyKey456=", prefixed.privateKey)
    }

    @Test
    fun resolvedImageKitConfig_rejectsPlaceholders() {
        val placeholder = ResolvedImageKitConfig.parse("private_<your_imagekit_private_key>")
        assertFalse(placeholder.isConfigured)
        assertTrue(placeholder.hasPlaceholder)
    }
}
