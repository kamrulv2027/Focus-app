package com.example

import com.example.data.session.BlockDecision
import com.example.data.session.InMemorySessionStorage
import com.example.data.session.PersistedSessionState
import com.example.data.session.SessionManager
import com.example.data.session.SessionStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionManagerTest {

    private val youtubePkg = "com.google.android.youtube"
    private val tiktokPkg = "com.zhiliaoapp.musically"
    private val monitored = setOf(youtubePkg, tiktokPkg)

    @Test
    fun startSession_setsActiveAndComputesEndTimestamp() {
        var now = 1_000_000L
        val storage = InMemorySessionStorage(initialMonitored = monitored, initialStrictMode = false)
        val manager = SessionManager(storage) { now }

        val state = manager.startSession("Physics", 60)

        assertTrue(state.isActive)
        assertFalse(state.isPaused)
        assertEquals("Physics", state.subject)
        assertEquals(3600, state.totalDurationSeconds)
        assertEquals(now + 3_600_000L, state.endTimeMillis)
        assertEquals(3600, state.remainingSecondsAt(now))

        // Screen off simulation: advance 10 minutes
        now += 10 * 60_000L
        assertEquals(3000, manager.state.value.remainingSecondsAt(now))
    }

    @Test
    fun pauseAndResume_freezesCountdownAndTracksBreakWithoutCountingAsFocus() {
        var now = 10_000_000L
        val storage = InMemorySessionStorage(initialMonitored = monitored, initialStrictMode = false)
        val manager = SessionManager(storage) { now }

        manager.startSession("Math", 30) // 1800s

        // Run for 5 minutes -> 1500s remaining
        now += 5 * 60_000L
        val paused = manager.pauseSession()
        assertTrue(paused.isPaused)
        assertEquals(1500, paused.remainingSecondsWhenPaused)

        // Stay on break for 8 minutes -> countdown stays frozen at 1500s
        now += 8 * 60_000L
        assertEquals(1500, manager.state.value.remainingSecondsAt(now))
        assertEquals(480, manager.state.value.breakSecondsAt(now))

        // Resume -> endTimeMillis recomputed from now + 1500s; totalBreakSeconds = 480
        val resumed = manager.resumeSession()
        assertFalse(resumed.isPaused)
        assertEquals(now + 1_500_000L, resumed.endTimeMillis)
        assertEquals(480, resumed.totalBreakSeconds)
        assertEquals(1500, resumed.remainingSecondsAt(now))
    }

    @Test
    fun blockedWhilePaused_alwaysReturnsBlockPausedForMonitoredApps() {
        var now = 5_000_000L
        val storage = InMemorySessionStorage(initialMonitored = monitored, initialStrictMode = false)
        val manager = SessionManager(storage) { now }

        manager.startSession("Chemistry", 60)
        assertEquals(BlockDecision.INTERCEPT, manager.evaluatePackageBlock(youtubePkg))
        assertEquals(BlockDecision.NONE, manager.evaluatePackageBlock("com.android.calculator2"))

        // Pause -> strict block mode even when strictMode = false
        manager.pauseSession()
        assertEquals(BlockDecision.BLOCK_PAUSED, manager.evaluatePackageBlock(youtubePkg))
        assertEquals(BlockDecision.BLOCK_PAUSED, manager.evaluatePackageBlock(tiktokPkg))
        assertEquals(BlockDecision.NONE, manager.evaluatePackageBlock("com.android.calculator2"))
    }

    @Test
    fun allowanceIgnoredWhilePaused_blocksImmediatelyDespite10MinuteStudyPass() {
        var now = 2_000_000L
        val storage = InMemorySessionStorage(initialMonitored = monitored, initialStrictMode = false)
        val manager = SessionManager(storage) { now }

        manager.startSession("Physics", 60)
        manager.grantTemporaryAllowance(youtubePkg, durationMillis = 10 * 60_000L)

        // While running, YouTube is temporarily allowed
        now += 60_000L
        assertEquals(BlockDecision.NONE, manager.evaluatePackageBlock(youtubePkg))

        // While paused, 10-minute allowance MUST be ignored
        manager.pauseSession()
        assertEquals(BlockDecision.BLOCK_PAUSED, manager.evaluatePackageBlock(youtubePkg))

        // On resume (still within 10m window), allowance resumes unless expired
        manager.resumeSession()
        assertEquals(BlockDecision.NONE, manager.evaluatePackageBlock(youtubePkg))

        // After 10m window expires, Intercept returns
        now += 10 * 60_000L
        assertEquals(BlockDecision.INTERCEPT, manager.evaluatePackageBlock(youtubePkg))
    }

    @Test
    fun endEarly_savesOnlyRealFocusMinutesAndStopsBlocking() {
        var now = 1_000_000L
        val storage = InMemorySessionStorage(initialMonitored = monitored, initialStrictMode = true)
        val manager = SessionManager(storage) { now }

        manager.startSession("Physics", 60) // 60m planned

        // Focus 14 minutes
        now += 14 * 60_000L
        manager.pauseSession()
        // Break 10 minutes
        now += 10 * 60_000L

        val result = manager.endSessionEarly()
        assertNotNull(result)
        assertEquals(14, result!!.focusedMinutes)
        assertEquals(600, result.breakSeconds)
        assertFalse(result.completedNaturally)
        assertFalse(manager.state.value.isActive)
        assertEquals(BlockDecision.NONE, manager.evaluatePackageBlock(youtubePkg))
    }

    @Test
    fun autoFinish_stopsBlockingAtZeroAndReportsFullFocusMinutes() {
        var now = 10_000_000L
        val storage = InMemorySessionStorage(initialMonitored = monitored, initialStrictMode = true)
        val manager = SessionManager(storage) { now }

        manager.startSession("Math", 25)
        now += 24 * 60_000L
        assertNull(manager.checkAutoFinish())

        // Reach 00:00
        now += 60_000L
        val finished = manager.checkAutoFinish()
        assertNotNull(finished)
        assertTrue(finished!!.completedNaturally)
        assertEquals(25, finished.focusedMinutes)
        assertFalse(manager.state.value.isActive)
        assertEquals(BlockDecision.NONE, manager.evaluatePackageBlock(youtubePkg))
    }

    @Test
    fun pauseStateSurvivesStorageReload_simulatingProcessDeath() {
        var now = 3_000_000L
        val storage = InMemorySessionStorage(initialMonitored = monitored, initialStrictMode = false)
        val manager1 = SessionManager(storage) { now }

        manager1.startSession("Chemistry", 40)
        now += 10 * 60_000L // 1800s left
        manager1.pauseSession()
        now += 4 * 60_000L // 4m break

        // Simulate app/process recreation reading the same persisted storage
        val manager2 = SessionManager(storage) { now }
        assertTrue(manager2.state.value.isActive)
        assertTrue(manager2.state.value.isPaused)
        assertEquals(1800, manager2.state.value.remainingSecondsAt(now))
        assertEquals(240, manager2.state.value.breakSecondsAt(now))
        assertEquals(BlockDecision.BLOCK_PAUSED, manager2.evaluatePackageBlock(youtubePkg))
    }

    @Test
    fun restore_recoversAndClearsCorruptedStorageOnFailure() {
        var clearedOnFailure = false
        var failNextLoad = true
        val flakyStorage = object : SessionStorage {
            override fun loadSession(): PersistedSessionState {
                if (failNextLoad) throw ClassCastException("Corrupted preference type")
                return PersistedSessionState()
            }

            override fun saveSession(state: PersistedSessionState) {
                if (!state.isActive) clearedOnFailure = true
            }

            override fun loadMonitoredPackages(): Set<String> = emptySet()
            override fun saveMonitoredPackages(packages: Set<String>) {}
            override fun loadStrictMode(): Boolean = true
            override fun saveStrictMode(enabled: Boolean) {}
        }

        val manager = SessionManager(flakyStorage)
        assertFalse(manager.state.value.isActive)
        assertTrue(clearedOnFailure)

        val restored = manager.restore()
        assertFalse(restored.isActive)
    }
}
