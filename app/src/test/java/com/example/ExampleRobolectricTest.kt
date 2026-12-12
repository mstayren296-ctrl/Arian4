package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Vesper", appName)
  }

  @Test
  fun `offline error helpers sanitize Firestore offline exceptions`() {
    val rawFirestoreOffline = IllegalStateException("Failed to get document because the client is offline.")
    assertTrue(com.example.data.isOfflineThrowable(rawFirestoreOffline))
    val userFacing = com.example.data.friendlyNetworkMessage(rawFirestoreOffline)
    assertFalse(userFacing.contains("Failed to get document", ignoreCase = true))
    assertTrue(userFacing.contains("offline", ignoreCase = true))

    val generic = RuntimeException("Custom validation error")
    assertFalse(com.example.data.isOfflineThrowable(generic))
    assertEquals("Custom validation error", com.example.data.friendlyNetworkMessage(generic))
  }
}

