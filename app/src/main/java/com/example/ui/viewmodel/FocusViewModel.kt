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
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    val subject: String = "Physics",
    val totalSeconds: Int = 3600,
    val remainingSeconds: Int = 3600,
    val isRunning: Boolean = false,
    val isMusicEnabled: Boolean = false,
    val isDimmed: Boolean = false,
    val sessionDistractions: Int = 0
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else remainingSeconds.toFloat() / totalSeconds.toFloat()
}

data class SessionSummaryUiState(
    val subject: String = "Physics",
    val focusedMinutes: Int = 60,
    val distractionCount: Int = 3,
    val advice: SessionAdviceTemplate = SessionAdviceTemplate.Great("Physics", 3)
)

class FocusViewModel(application: Application) : AndroidViewModel(application) {

    private val database = FocusDatabase.getInstance(application)
    private val preferencesDataStore = UserPreferencesDataStore(application)
    private val repository = FocusRepository(
        sessionDao = database.focusSessionDao(),
        preferencesDataStore = preferencesDataStore,
        aiRepository = MockAiRepository()
    )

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

    private val _selectedWeekOffset = MutableStateFlow(0) // 0 = This Week, -1 = Last Week
    val selectedWeekOffset: StateFlow<Int> = _selectedWeekOffset.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val weeklySessions: StateFlow<List<FocusSessionEntity>> = _selectedWeekOffset
        .flatMapLatest { offset -> repository.getWeekSessions(offset) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _activeSession = MutableStateFlow(ActiveSessionUiState())
    val activeSession: StateFlow<ActiveSessionUiState> = _activeSession.asStateFlow()

    private val _sessionSummary = MutableStateFlow(SessionSummaryUiState())
    val sessionSummary: StateFlow<SessionSummaryUiState> = _sessionSummary.asStateFlow()

    private val _sessionAutoFinished = MutableStateFlow(false)
    val sessionAutoFinished: StateFlow<Boolean> = _sessionAutoFinished.asStateFlow()

    private var timerJob: Job? = null

    init {
        // Ensure database callback runs promptly so initial seed is ready immediately
        viewModelScope.launch {
            repository.todaySessions.first()
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingCompleted(true)
        }
    }

    fun startFocusSession(subject: String, durationMinutes: Int) {
        timerJob?.cancel()
        val safeMinutes = durationMinutes.coerceIn(1, 300)
        val totalSecs = safeMinutes * 60
        _sessionAutoFinished.value = false
        _activeSession.value = ActiveSessionUiState(
            subject = subject,
            totalSeconds = totalSecs,
            remainingSeconds = totalSecs,
            isRunning = true,
            isMusicEnabled = false,
            isDimmed = false,
            sessionDistractions = 0
        )
        startTicker()
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_activeSession.value.isRunning && _activeSession.value.remainingSeconds > 0) {
                delay(1000L)
                _activeSession.update { state ->
                    val next = (state.remainingSeconds - 1).coerceAtLeast(0)
                    state.copy(remainingSeconds = next)
                }
                if (_activeSession.value.remainingSeconds == 0) {
                    finalizeCurrentSession(autoCompleted = true)
                    break
                }
            }
        }
    }

    fun toggleMusic() {
        _activeSession.update { it.copy(isMusicEnabled = !it.isMusicEnabled) }
    }

    fun toggleDim() {
        _activeSession.update { it.copy(isDimmed = !it.isDimmed) }
    }

    fun clearDim() {
        _activeSession.update { it.copy(isDimmed = false) }
    }

    fun endFocusSession() {
        finalizeCurrentSession(autoCompleted = false)
    }

    fun consumeSessionAutoFinished() {
        _sessionAutoFinished.value = false
    }

    private fun finalizeCurrentSession(autoCompleted: Boolean) {
        timerJob?.cancel()
        val state = _activeSession.value
        _activeSession.update { it.copy(isRunning = false, isDimmed = false) }

        val elapsedSeconds = (state.totalSeconds - state.remainingSeconds).coerceAtLeast(60)
        val focusedMinutes = if (autoCompleted) {
            (state.totalSeconds / 60).coerceAtLeast(1)
        } else {
            // In V1, Ending early still rewards at least 1 minute or full planned time if minimal elapsed
            (elapsedSeconds / 60).coerceAtLeast(1)
        }
        val distractions = state.sessionDistractions
        val advice = repository.getSessionAdvice(state.subject, focusedMinutes, distractions)

        _sessionSummary.value = SessionSummaryUiState(
            subject = state.subject,
            focusedMinutes = focusedMinutes,
            distractionCount = distractions,
            advice = advice
        )

        if (autoCompleted) {
            _sessionAutoFinished.value = true
        }
    }

    fun saveSummaryAndFinish() {
        val summary = _sessionSummary.value
        viewModelScope.launch {
            repository.saveCompletedSession(
                subject = summary.subject,
                focusMinutes = summary.focusedMinutes,
                distractionCount = summary.distractionCount
            )
        }
    }

    fun recordDistractionAttempt() {
        _activeSession.update { it.copy(sessionDistractions = it.sessionDistractions + 1) }
    }

    fun evaluateWatchIntent(query: String): InterceptEvaluation {
        val subject = _activeSession.value.subject
        val evaluation = repository.evaluateWatchIntent(subject, query)
        if (!evaluation.isStudyRelated) {
            recordDistractionAttempt()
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
        viewModelScope.launch {
            repository.setStrictMode(enabled)
        }
    }

    fun setAiSource(source: String) {
        viewModelScope.launch {
            repository.setAiSource(source)
        }
    }

    fun toggleMonitoredApp(appName: String) {
        viewModelScope.launch {
            repository.toggleMonitoredApp(appName)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
