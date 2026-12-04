package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FocusDatabase
import com.example.data.local.FocusSessionEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.local.UserPreferencesState
import com.example.data.mock.InterceptEvaluation
import com.example.data.mock.MockAiRepository
import com.example.data.mock.SessionAdviceTemplate
import com.example.data.mock.WeeklyInsight
import com.example.data.repository.FocusRepository
import com.example.data.session.CompletedSessionResult
import com.example.data.session.SessionManager
import com.example.service.FocusSessionService
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodayStatsUiState(
    val focusMinutes: Int = 150,
    val goalMinutes: Int = 240,
    val distractionCount: Int = 12,
    val streakDays: Int = 5
) {
    val progressFraction: Float
        get() = if (goalMinutes <= 0) 0f else (focusMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)

    val progressPercent: Int
        get() = ((progressFraction * 100f).toInt()).coerceIn(0, 100)
}

data class ActiveSessionUiState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val subject: String = "Physics",
    val totalSeconds: Int = 3600,
    val remainingSeconds: Int = 3600,
    val breakSeconds: Int = 0,
    val isMusicEnabled: Boolean = false,
    val isDimmed: Boolean = false,
    val sessionDistractions: Int = 0
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else remainingSeconds.toFloat() / totalSeconds.toFloat()

    val realFocusMinutesSoFar: Int
        get() = ((totalSeconds - remainingSeconds).coerceAtLeast(0)) / 60
}

data class SessionSummaryUiState(
    val subject: String = "Physics",
    val focusedMinutes: Int = 60,
    val breakSeconds: Int = 0,
    val distractionCount: Int = 3,
    val advice: SessionAdviceTemplate = SessionAdviceTemplate.Great("Physics", 3)
)

class FocusViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = FocusDatabase.getInstance(application)
    private val preferencesDataStore = UserPreferencesDataStore(application)
    private val repository = FocusRepository(
        sessionDao = database.focusSessionDao(),
        preferencesDataStore = preferencesDataStore,
        aiRepository = MockAiRepository()
    )
    val sessionManager: SessionManager = SessionManager.getInstance(application)

    val preferences: StateFlow<UserPreferencesState?> = repository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val todayStats: StateFlow<TodayStatsUiState> = combine(
        repository.todaySessions,
        repository.preferences
    ) { sessions, prefs ->
        val totalFocus = sessions.sumOf { it.focusMinutes }
        val totalDistractions = sessions.sumOf { it.distractionCount }
        TodayStatsUiState(
            focusMinutes = totalFocus,
            goalMinutes = prefs.dailyGoalMinutes,
            distractionCount = totalDistractions,
            streakDays = prefs.streakDays
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TodayStatsUiState()
    )

    private val _selectedWeekOffset = MutableStateFlow(0)
    val selectedWeekOffset: StateFlow<Int> = _selectedWeekOffset.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val weeklySessions: StateFlow<List<FocusSessionEntity>> = _selectedWeekOffset
        .flatMapLatest { offset -> repository.getWeekSessions(offset) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _clockTickMillis = MutableStateFlow(System.currentTimeMillis())

    val activeSession: StateFlow<ActiveSessionUiState> = combine(
        sessionManager.state,
        _clockTickMillis
    ) { persisted, now ->
        ActiveSessionUiState(
            isActive = persisted.isActive,
            isPaused = persisted.isPaused,
            subject = persisted.subject,
            totalSeconds = persisted.totalDurationSeconds,
            remainingSeconds = persisted.remainingSecondsAt(now),
            breakSeconds = persisted.breakSecondsAt(now),
            isMusicEnabled = persisted.isMusicEnabled,
            isDimmed = persisted.isDimmed,
            sessionDistractions = persisted.sessionDistractions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ActiveSessionUiState()
    )

    val permissionLostWarning: StateFlow<Boolean> = sessionManager.permissionLostWarning

    private val _sessionSummary = MutableStateFlow(SessionSummaryUiState())
    val sessionSummary: StateFlow<SessionSummaryUiState> = _sessionSummary.asStateFlow()

    private val _navigateToSummaryEvent = MutableStateFlow(false)
    val navigateToSummaryEvent: StateFlow<Boolean> = _navigateToSummaryEvent.asStateFlow()

    init {
        viewModelScope.launch {
            repository.todaySessions.first()
        }

        // Sync DataStore monitored packages & strict mode into SessionManager for background AccessibilityService
        viewModelScope.launch {
            repository.preferences.collect { prefs ->
                sessionManager.syncMonitoredPackages(prefs.monitoredPackages)
                sessionManager.syncStrictMode(prefs.strictMode)
            }
        }

        // Keep foreground service alive if app restarted during active session
        if (sessionManager.state.value.isActive) {
            FocusSessionService.start(appContext)
        }

        // Timestamp-driven UI ticker (screen-off accurate)
        viewModelScope.launch {
            while (true) {
                _clockTickMillis.value = System.currentTimeMillis()
                if (sessionManager.state.value.isActive) {
                    val finished = sessionManager.checkAutoFinish()
                    if (finished != null) {
                        handleCompletedSession(finished, saveFromViewModel = false)
                    }
                }
                delay(500L)
            }
        }

        // React if FocusSessionService auto-finished the session
        viewModelScope.launch {
            sessionManager.lastCompletedSession.collect { completed ->
                if (completed != null) {
                    updateSummaryState(completed)
                    _navigateToSummaryEvent.value = true
                    sessionManager.consumeCompletedSession()
                }
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingCompleted(true)
        }
    }

    fun markPermissionOnboardingSeen() {
        viewModelScope.launch {
            repository.setPermissionOnboardingSeen(true)
        }
    }

    fun incrementNotificationDenialCount() {
        viewModelScope.launch {
            repository.incrementNotificationDenialCount()
        }
    }

    fun startFocusSession(subject: String, durationMinutes: Int) {
        sessionManager.startSession(subject, durationMinutes)
        _clockTickMillis.value = System.currentTimeMillis()
        FocusSessionService.start(appContext)
    }

    fun togglePauseSession() {
        sessionManager.togglePause()
        _clockTickMillis.value = System.currentTimeMillis()
        FocusSessionService.start(appContext)
    }

    fun toggleMusic() {
        sessionManager.toggleMusic()
    }

    fun toggleDim() {
        sessionManager.toggleDim()
    }

    fun clearDim() {
        sessionManager.clearDim()
    }

    fun endFocusSessionEarly() {
        val result = sessionManager.endSessionEarly()
        FocusSessionService.stop(appContext)
        if (result != null) {
            handleCompletedSession(result, saveFromViewModel = true)
        }
    }

    private fun handleCompletedSession(
        result: CompletedSessionResult,
        saveFromViewModel: Boolean
    ) {
        updateSummaryState(result)
        if (saveFromViewModel) {
            viewModelScope.launch {
                repository.saveCompletedSession(
                    subject = result.subject,
                    focusMinutes = result.focusedMinutes,
                    distractionCount = result.distractionCount
                )
            }
        }
        sessionManager.consumeCompletedSession()
    }

    private fun updateSummaryState(result: CompletedSessionResult) {
        val advice = repository.getSessionAdvice(
            subject = result.subject,
            focusMinutes = result.focusedMinutes,
            distractions = result.distractionCount
        )
        _sessionSummary.value = SessionSummaryUiState(
            subject = result.subject,
            focusedMinutes = result.focusedMinutes,
            breakSeconds = result.breakSeconds,
            distractionCount = result.distractionCount,
            advice = advice
        )
    }

    fun consumeNavigateToSummaryEvent() {
        _navigateToSummaryEvent.value = false
    }

    fun evaluateWatchIntent(query: String): InterceptEvaluation {
        val subject = sessionManager.state.value.subject
        val evaluation = repository.evaluateWatchIntent(subject, query)
        if (!evaluation.isStudyRelated) {
            sessionManager.recordDistraction()
        }
        return evaluation
    }

    fun getBlockQuoteResIds(): List<Int> = repository.getBlockQuoteResIds()

    fun getWeeklyInsights(weekOffset: Int): List<WeeklyInsight> =
        repository.getWeeklyInsights(weekOffset)

    fun selectWeekOffset(offset: Int) {
        _selectedWeekOffset.value = offset
    }

    fun addSubject(subject: String) {
        viewModelScope.launch {
            repository.addSubject(subject)
        }
    }

    fun setLanguageCode(code: String) {
        viewModelScope.launch {
            repository.setLanguageCode(code)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun setStrictMode(enabled: Boolean) {
        sessionManager.syncStrictMode(enabled)
        viewModelScope.launch {
            repository.setStrictMode(enabled)
        }
    }

    fun setAiSource(source: String) {
        viewModelScope.launch {
            repository.setAiSource(source)
        }
    }

    fun toggleMonitoredPackage(packageName: String) {
        viewModelScope.launch {
            repository.toggleMonitoredPackage(packageName)
        }
    }

    fun selectAllMonitoredPackages(packages: Set<String>) {
        sessionManager.syncMonitoredPackages(packages)
        viewModelScope.launch {
            repository.setMonitoredPackages(packages)
        }
    }

    fun clearAllMonitoredPackages() {
        sessionManager.syncMonitoredPackages(emptySet())
        viewModelScope.launch {
            repository.setMonitoredPackages(emptySet())
        }
    }
}
