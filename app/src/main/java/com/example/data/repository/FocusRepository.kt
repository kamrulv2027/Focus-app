package com.example.data.repository

import com.example.data.local.FocusSessionDao
import com.example.data.local.FocusSessionEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.local.UserPreferencesState
import com.example.data.mock.AiRepository
import com.example.data.mock.InterceptEvaluation
import com.example.data.mock.SessionAdviceTemplate
import com.example.data.mock.WeeklyInsight
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class FocusRepository(
    private val sessionDao: FocusSessionDao,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val aiRepository: AiRepository
) {
    val preferences: Flow<UserPreferencesState> = preferencesDataStore.preferencesFlow
    val todaySessions: Flow<List<FocusSessionEntity>> = sessionDao.getTodaySessions()

    fun getWeekSessions(weekOffset: Int): Flow<List<FocusSessionEntity>> =
        sessionDao.getSessionsForWeek(weekOffset)

    suspend fun saveCompletedSession(
        subject: String,
        focusMinutes: Int,
        distractionCount: Int
    ) {
        val todayDayIndex = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
        sessionDao.insertSession(
            FocusSessionEntity(
                subject = subject,
                focusMinutes = focusMinutes.coerceAtLeast(0),
                wastedMinutes = distractionCount * 2,
                distractionCount = distractionCount,
                dayIndex = todayDayIndex,
                weekOffset = 0,
                isToday = true
            )
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) =
        preferencesDataStore.setOnboardingCompleted(completed)

    suspend fun setPermissionOnboardingSeen(seen: Boolean) =
        preferencesDataStore.setPermissionOnboardingSeen(seen)

    suspend fun incrementNotificationDenialCount() =
        preferencesDataStore.incrementNotificationDenialCount()

    suspend fun setLanguageCode(code: String) =
        preferencesDataStore.setLanguageCode(code)

    suspend fun setThemeMode(mode: ThemeMode) =
        preferencesDataStore.setThemeMode(mode)

    suspend fun setStrictMode(enabled: Boolean) =
        preferencesDataStore.setStrictMode(enabled)

    suspend fun setAiSource(source: String) =
        preferencesDataStore.setAiSource(source)

    suspend fun toggleMonitoredPackage(packageName: String) =
        preferencesDataStore.toggleMonitoredPackage(packageName)

    suspend fun setMonitoredPackages(packages: Set<String>) =
        preferencesDataStore.setMonitoredPackages(packages)

    suspend fun addSubject(subject: String) =
        preferencesDataStore.addSubject(subject)

    fun getSessionAdvice(subject: String, focusMinutes: Int, distractions: Int): SessionAdviceTemplate =
        aiRepository.getSessionAdvice(subject, focusMinutes, distractions)

    fun getWeeklyInsights(weekOffset: Int): List<WeeklyInsight> =
        aiRepository.getWeeklyInsights(weekOffset)

    fun getBlockQuoteResIds(): List<Int> =
        aiRepository.getBlockQuoteResIds()

    fun evaluateWatchIntent(subject: String, query: String): InterceptEvaluation =
        aiRepository.evaluateWatchIntent(subject, query)
}
