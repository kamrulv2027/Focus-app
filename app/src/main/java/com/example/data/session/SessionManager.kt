package com.example.data.session

import android.content.Context
import android.content.SharedPreferences
import com.example.util.CrashReporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BlockDecision {
    NONE,
    INTERCEPT,
    BLOCK_STRICT,
    BLOCK_PAUSED
}

data class PersistedSessionState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val subject: String = "Physics",
    val totalDurationSeconds: Int = 3600,
    val endTimeMillis: Long = 0L,
    val remainingSecondsWhenPaused: Int = 0,
    val sessionStartMillis: Long = 0L,
    val pauseStartMillis: Long? = null,
    val totalBreakSeconds: Int = 0,
    val sessionDistractions: Int = 0,
    val isMusicEnabled: Boolean = false,
    val isDimmed: Boolean = false,
    val allowedPackagesUntil: Map<String, Long> = emptyMap()
) {
    fun remainingSecondsAt(nowMillis: Long): Int {
        if (!isActive) return 0
        if (isPaused) return remainingSecondsWhenPaused.coerceAtLeast(0)
        val diff = endTimeMillis - nowMillis
        if (diff <= 0L) return 0
        return ((diff + 999L) / 1000L).toInt().coerceAtLeast(0)
    }

    fun breakSecondsAt(nowMillis: Long): Int {
        if (!isActive) return totalBreakSeconds
        val activePauseDelta = if (isPaused && pauseStartMillis != null) {
            ((nowMillis - pauseStartMillis) / 1000L).toInt().coerceAtLeast(0)
        } else {
            0
        }
        return totalBreakSeconds + activePauseDelta
    }
}

data class CompletedSessionResult(
    val subject: String,
    val focusedMinutes: Int,
    val breakSeconds: Int,
    val distractionCount: Int,
    val completedNaturally: Boolean
)

interface SessionStorage {
    fun loadSession(): PersistedSessionState
    fun saveSession(state: PersistedSessionState)
    fun loadMonitoredPackages(): Set<String>
    fun saveMonitoredPackages(packages: Set<String>)
    fun loadStrictMode(): Boolean
    fun saveStrictMode(enabled: Boolean)
}

class InMemorySessionStorage(
    initialSession: PersistedSessionState = PersistedSessionState(),
    initialMonitored: Set<String> = emptySet(),
    initialStrictMode: Boolean = true
) : SessionStorage {
    private var session = initialSession
    private var monitored = initialMonitored
    private var strict = initialStrictMode

    override fun loadSession(): PersistedSessionState = session
    override fun saveSession(state: PersistedSessionState) { session = state }
    override fun loadMonitoredPackages(): Set<String> = monitored
    override fun saveMonitoredPackages(packages: Set<String>) { monitored = packages }
    override fun loadStrictMode(): Boolean = strict
    override fun saveStrictMode(enabled: Boolean) { strict = enabled }
}

class SharedPrefsSessionStorage(context: Context) : SessionStorage {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences(
        "focus_session_prefs",
        Context.MODE_PRIVATE
    )

    override fun loadSession(): PersistedSessionState {
        return try {
            val rawAllowances = prefs.getString(KEY_ALLOWANCES, "").orEmpty()
            val allowanceMap = rawAllowances.split("|")
                .mapNotNull { entry ->
                    val parts = entry.split("=")
                    if (parts.size == 2) {
                        val pkg = parts[0]
                        val until = parts[1].toLongOrNull()
                        if (pkg.isNotBlank() && until != null) pkg to until else null
                    } else null
                }
                .toMap()

            val pauseStart = prefs.getLong(KEY_PAUSE_START, -1L).takeIf { it >= 0L }

            PersistedSessionState(
                isActive = prefs.getBoolean(KEY_IS_ACTIVE, false),
                isPaused = prefs.getBoolean(KEY_IS_PAUSED, false),
                subject = prefs.getString(KEY_SUBJECT, "Physics") ?: "Physics",
                totalDurationSeconds = prefs.getInt(KEY_TOTAL_SECS, 3600),
                endTimeMillis = prefs.getLong(KEY_END_TIME, 0L),
                remainingSecondsWhenPaused = prefs.getInt(KEY_PAUSED_REMAINING, 0),
                sessionStartMillis = prefs.getLong(KEY_SESSION_START, 0L),
                pauseStartMillis = pauseStart,
                totalBreakSeconds = prefs.getInt(KEY_TOTAL_BREAK_SECS, 0),
                sessionDistractions = prefs.getInt(KEY_DISTRACTIONS, 0),
                isMusicEnabled = prefs.getBoolean(KEY_MUSIC, false),
                isDimmed = prefs.getBoolean(KEY_DIMMED, false),
                allowedPackagesUntil = allowanceMap
            )
        } catch (t: Throwable) {
            clearSavedSession()
            CrashReporter.logNonFatal(appContext, "Corrupted session prefs cleared during restore", t)
            PersistedSessionState()
        }
    }

    override fun saveSession(state: PersistedSessionState) {
        val allowancesEncoded = state.allowedPackagesUntil.entries
            .joinToString("|") { "${it.key}=${it.value}" }

        runCatching {
            prefs.edit()
                .putBoolean(KEY_IS_ACTIVE, state.isActive)
                .putBoolean(KEY_IS_PAUSED, state.isPaused)
                .putString(KEY_SUBJECT, state.subject)
                .putInt(KEY_TOTAL_SECS, state.totalDurationSeconds)
                .putLong(KEY_END_TIME, state.endTimeMillis)
                .putInt(KEY_PAUSED_REMAINING, state.remainingSecondsWhenPaused)
                .putLong(KEY_SESSION_START, state.sessionStartMillis)
                .putLong(KEY_PAUSE_START, state.pauseStartMillis ?: -1L)
                .putInt(KEY_TOTAL_BREAK_SECS, state.totalBreakSeconds)
                .putInt(KEY_DISTRACTIONS, state.sessionDistractions)
                .putBoolean(KEY_MUSIC, state.isMusicEnabled)
                .putBoolean(KEY_DIMMED, state.isDimmed)
                .putString(KEY_ALLOWANCES, allowancesEncoded)
                .commit()
        }.onFailure { t ->
            CrashReporter.logNonFatal(appContext, "Failed saving session state", t)
        }
    }

    override fun loadMonitoredPackages(): Set<String> {
        return try {
            prefs.getStringSet(KEY_MONITORED_PACKAGES, DEFAULT_MONITORED_PACKAGES)?.toSet()
                ?: DEFAULT_MONITORED_PACKAGES
        } catch (t: Throwable) {
            runCatching { prefs.edit().remove(KEY_MONITORED_PACKAGES).commit() }
            CrashReporter.logNonFatal(appContext, "Corrupted monitored_packages cleared", t)
            DEFAULT_MONITORED_PACKAGES
        }
    }

    override fun saveMonitoredPackages(packages: Set<String>) {
        runCatching {
            prefs.edit().putStringSet(KEY_MONITORED_PACKAGES, packages).apply()
        }
    }

    override fun loadStrictMode(): Boolean {
        return try {
            prefs.getBoolean(KEY_STRICT_MODE, true)
        } catch (t: Throwable) {
            runCatching { prefs.edit().remove(KEY_STRICT_MODE).commit() }
            CrashReporter.logNonFatal(appContext, "Corrupted strict_mode cleared", t)
            true
        }
    }

    override fun saveStrictMode(enabled: Boolean) {
        runCatching {
            prefs.edit().putBoolean(KEY_STRICT_MODE, enabled).apply()
        }
    }

    private fun clearSavedSession() {
        runCatching {
            prefs.edit()
                .remove(KEY_IS_ACTIVE)
                .remove(KEY_IS_PAUSED)
                .remove(KEY_SUBJECT)
                .remove(KEY_TOTAL_SECS)
                .remove(KEY_END_TIME)
                .remove(KEY_PAUSED_REMAINING)
                .remove(KEY_SESSION_START)
                .remove(KEY_PAUSE_START)
                .remove(KEY_TOTAL_BREAK_SECS)
                .remove(KEY_DISTRACTIONS)
                .remove(KEY_MUSIC)
                .remove(KEY_DIMMED)
                .remove(KEY_ALLOWANCES)
                .commit()
        }
    }

    companion object {
        val DEFAULT_MONITORED_PACKAGES = setOf(
            "com.google.android.youtube",
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.instagram.android"
        )

        private const val KEY_IS_ACTIVE = "is_active"
        private const val KEY_IS_PAUSED = "is_paused"
        private const val KEY_SUBJECT = "subject"
        private const val KEY_TOTAL_SECS = "total_secs"
        private const val KEY_END_TIME = "end_time"
        private const val KEY_PAUSED_REMAINING = "paused_remaining"
        private const val KEY_SESSION_START = "session_start"
        private const val KEY_PAUSE_START = "pause_start"
        private const val KEY_TOTAL_BREAK_SECS = "total_break_secs"
        private const val KEY_DISTRACTIONS = "distractions"
        private const val KEY_MUSIC = "music"
        private const val KEY_DIMMED = "dimmed"
        private const val KEY_ALLOWANCES = "allowances"
        private const val KEY_MONITORED_PACKAGES = "monitored_packages"
        private const val KEY_STRICT_MODE = "strict_mode"
    }
}

class SessionManager(
    private val storage: SessionStorage,
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val _state = MutableStateFlow(safeLoadSession())
    val state: StateFlow<PersistedSessionState> = _state.asStateFlow()

    private val _lastCompletedSession = MutableStateFlow<CompletedSessionResult?>(null)
    val lastCompletedSession: StateFlow<CompletedSessionResult?> = _lastCompletedSession.asStateFlow()

    private val _permissionLostWarning = MutableStateFlow(false)
    val permissionLostWarning: StateFlow<Boolean> = _permissionLostWarning.asStateFlow()

    @Synchronized
    fun restore(): PersistedSessionState {
        val restored = safeLoadSession()
        _state.value = restored
        return restored
    }

    private fun safeLoadSession(): PersistedSessionState {
        return try {
            storage.loadSession()
        } catch (_: Throwable) {
            val fallback = PersistedSessionState()
            runCatching { storage.saveSession(fallback) }
            fallback
        }
    }

    @Synchronized
    fun startSession(subject: String, durationMinutes: Int): PersistedSessionState {
        val now = timeProvider()
        val safeMinutes = durationMinutes.coerceIn(1, 300)
        val totalSeconds = safeMinutes * 60
        val newState = PersistedSessionState(
            isActive = true,
            isPaused = false,
            subject = subject,
            totalDurationSeconds = totalSeconds,
            endTimeMillis = now + totalSeconds * 1000L,
            remainingSecondsWhenPaused = totalSeconds,
            sessionStartMillis = now,
            pauseStartMillis = null,
            totalBreakSeconds = 0,
            sessionDistractions = 0,
            isMusicEnabled = false,
            isDimmed = false,
            allowedPackagesUntil = emptyMap()
        )
        storage.saveSession(newState)
        _state.value = newState
        _lastCompletedSession.value = null
        _permissionLostWarning.value = false
        return newState
    }

    @Synchronized
    fun pauseSession(): PersistedSessionState {
        val current = _state.value
        if (!current.isActive || current.isPaused) return current
        val now = timeProvider()
        val remaining = current.remainingSecondsAt(now)
        val updated = current.copy(
            isPaused = true,
            remainingSecondsWhenPaused = remaining,
            pauseStartMillis = now,
            isDimmed = false
        )
        storage.saveSession(updated)
        _state.value = updated
        return updated
    }

    @Synchronized
    fun resumeSession(): PersistedSessionState {
        val current = _state.value
        if (!current.isActive || !current.isPaused) return current
        val now = timeProvider()
        val breakDelta = current.pauseStartMillis?.let {
            ((now - it) / 1000L).toInt().coerceAtLeast(0)
        } ?: 0
        val updated = current.copy(
            isPaused = false,
            endTimeMillis = now + current.remainingSecondsWhenPaused * 1000L,
            pauseStartMillis = null,
            totalBreakSeconds = current.totalBreakSeconds + breakDelta
        )
        storage.saveSession(updated)
        _state.value = updated
        return updated
    }

    @Synchronized
    fun togglePause(): PersistedSessionState {
        return if (_state.value.isPaused) resumeSession() else pauseSession()
    }

    @Synchronized
    fun checkAutoFinish(): CompletedSessionResult? {
        val current = _state.value
        if (!current.isActive || current.isPaused) return null
        val now = timeProvider()
        if (current.remainingSecondsAt(now) > 0) return null

        val result = CompletedSessionResult(
            subject = current.subject,
            focusedMinutes = (current.totalDurationSeconds / 60).coerceAtLeast(1),
            breakSeconds = current.totalBreakSeconds,
            distractionCount = current.sessionDistractions,
            completedNaturally = true
        )
        clearActiveSession()
        _lastCompletedSession.value = result
        return result
    }

    @Synchronized
    fun endSessionEarly(): CompletedSessionResult? {
        val current = _state.value
        if (!current.isActive) return null
        val now = timeProvider()
        val remaining = current.remainingSecondsAt(now)
        val finalBreakSeconds = current.breakSecondsAt(now)
        val realFocusSeconds = (current.totalDurationSeconds - remaining).coerceAtLeast(0)
        val realFocusMinutes = realFocusSeconds / 60

        val result = CompletedSessionResult(
            subject = current.subject,
            focusedMinutes = realFocusMinutes,
            breakSeconds = finalBreakSeconds,
            distractionCount = current.sessionDistractions,
            completedNaturally = false
        )
        clearActiveSession()
        _lastCompletedSession.value = result
        return result
    }

    private fun clearActiveSession() {
        val cleared = PersistedSessionState()
        storage.saveSession(cleared)
        _state.value = cleared
        _permissionLostWarning.value = false
    }

    @Synchronized
    fun consumeCompletedSession() {
        _lastCompletedSession.value = null
    }

    @Synchronized
    fun grantTemporaryAllowance(packageName: String, durationMillis: Long = 10 * 60_000L) {
        val current = _state.value
        if (!current.isActive) return
        val now = timeProvider()
        val updatedAllowances = current.allowedPackagesUntil.toMutableMap().apply {
            put(packageName, now + durationMillis)
        }
        val updated = current.copy(allowedPackagesUntil = updatedAllowances)
        storage.saveSession(updated)
        _state.value = updated
    }

    @Synchronized
    fun recordDistraction() {
        val current = _state.value
        if (!current.isActive) return
        val updated = current.copy(sessionDistractions = current.sessionDistractions + 1)
        storage.saveSession(updated)
        _state.value = updated
    }

    @Synchronized
    fun toggleMusic() {
        val current = _state.value
        if (!current.isActive) return
        val updated = current.copy(isMusicEnabled = !current.isMusicEnabled)
        storage.saveSession(updated)
        _state.value = updated
    }

    @Synchronized
    fun toggleDim() {
        val current = _state.value
        if (!current.isActive) return
        val updated = current.copy(isDimmed = !current.isDimmed)
        storage.saveSession(updated)
        _state.value = updated
    }

    @Synchronized
    fun clearDim() {
        val current = _state.value
        if (!current.isActive || !current.isDimmed) return
        val updated = current.copy(isDimmed = false)
        storage.saveSession(updated)
        _state.value = updated
    }

    fun evaluatePackageBlock(
        packageName: String,
        monitoredPackages: Set<String> = storage.loadMonitoredPackages(),
        strictMode: Boolean = storage.loadStrictMode()
    ): BlockDecision {
        val current = _state.value
        if (!current.isActive) return BlockDecision.NONE
        if (!monitoredPackages.contains(packageName)) return BlockDecision.NONE

        // CRITICAL RULE: While paused, ALL monitored apps stay blocked;
        // always show Block screen and ignore any 10-minute Intercept allowance.
        if (current.isPaused) {
            return BlockDecision.BLOCK_PAUSED
        }

        val now = timeProvider()
        val allowedUntil = current.allowedPackagesUntil[packageName]
        if (allowedUntil != null && allowedUntil > now) {
            return BlockDecision.NONE
        }

        return if (strictMode) BlockDecision.BLOCK_STRICT else BlockDecision.INTERCEPT
    }

    fun syncMonitoredPackages(packages: Set<String>) {
        storage.saveMonitoredPackages(packages)
    }

    fun getMonitoredPackages(): Set<String> = storage.loadMonitoredPackages()

    fun syncStrictMode(enabled: Boolean) {
        storage.saveStrictMode(enabled)
    }

    fun getStrictMode(): Boolean = storage.loadStrictMode()

    fun setPermissionLostWarning(lost: Boolean) {
        _permissionLostWarning.value = lost
    }

    companion object {
        @Volatile
        private var INSTANCE: SessionManager? = null

        fun init(context: Context): SessionManager {
            val instance = getInstance(context)
            instance.restore()
            return instance
        }

        fun getInstance(context: Context): SessionManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SessionManager(
                    storage = SharedPrefsSessionStorage(context)
                ).also { INSTANCE = it }
            }
        }
    }
}
