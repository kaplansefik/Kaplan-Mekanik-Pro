package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Kaplan Mekanik Pro", appName)
  }

  @Test
  fun `test build config version and developer info`() {
    val versionName = BuildConfig.VERSION_NAME
    assertNotNull("VERSION_NAME should not be null", versionName)
    assertTrue("VERSION_NAME should not be empty", versionName.isNotEmpty())
    assertTrue("VERSION_CODE should be positive", BuildConfig.VERSION_CODE > 0)
  }

  @Test
  fun `test social media helper instagram launcher executes safely`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    // Should safely fallback to web browser intent or toast on robolectric without throwing unhandled exceptions
    com.example.ui.screens.SocialMediaHelper.openInstagram(context, "sefikking")
  }
}
