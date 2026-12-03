package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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
    assertEquals("Focus", appName)
  }

  @Test
  fun `mock ai evaluates study vs distraction intents`() {
    val repo = com.example.data.mock.MockAiRepository()
    assertEquals(true, repo.evaluateWatchIntent("Physics", "Physics lecture chapter 3").isStudyRelated)
    assertEquals(false, repo.evaluateWatchIntent("Physics", "funny gaming highlights").isStudyRelated)
  }

  @Test
  fun `time formatters produce expected timer and duration labels`() {
    assertEquals("59:32", com.example.util.formatTimerMmSs(59 * 60 + 32))
    assertEquals("2 h 30 m", com.example.util.formatHoursMinutes(150, "h", "m"))
  }
}
