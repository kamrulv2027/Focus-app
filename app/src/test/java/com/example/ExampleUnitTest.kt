package com.example

import com.example.data.mock.MockAiRepository
import com.example.util.formatHoursMinutes
import com.example.util.formatTimerMmSs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun mockAi_evaluatesStudyVsDistraction() {
        val repo = MockAiRepository()
        assertTrue(repo.evaluateWatchIntent("Physics", "Physics lecture chapter 3").isStudyRelated)
        assertFalse(repo.evaluateWatchIntent("Physics", "funny gaming highlights").isStudyRelated)
    }

    @Test
    fun timeFormatters_formatTimerAndDurationCorrectly() {
        assertEquals("59:32", formatTimerMmSs(59 * 60 + 32))
        assertEquals("2 h 30 m", formatHoursMinutes(150, "h", "m"))
    }
}
