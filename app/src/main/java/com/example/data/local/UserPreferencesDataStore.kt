package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.focusDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "focus_user_preferences"
)

data class UserPreferencesState(
    val hasCompletedOnboarding: Boolean = false,
    val languageCode: String = "en",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val strictMode: Boolean = true,
    val aiSource: String = "builtin",
    val streakDays: Int = 5,
    val dailyGoalMinutes: Int = 240,
    val monitoredApps: Set<String> = DEFAULT_MONITORED_APPS,
    val customSubjects: List<String> = DEFAULT_SUBJECTS
)

val DEFAULT_MONITORED_APPS = setOf("YouTube", "TikTok", "Instagram")
val ALL_MONITORABLE_APPS = listOf("YouTube", "TikTok", "Instagram", "Facebook", "Reddit", "X (Twitter)")
val DEFAULT_SUBJECTS = listOf("Physics", "Math", "Chemistry")

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val STRICT_MODE = booleanPreferencesKey("strict_mode")
        val AI_SOURCE = stringPreferencesKey("ai_source")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val MONITORED_APPS = stringSetPreferencesKey("monitored_apps")
        val SUBJECTS = stringPreferencesKey("subjects_csv")
    }

    val preferencesFlow: Flow<UserPreferencesState> = context.focusDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        val subjectsCsv = prefs[Keys.SUBJECTS]
        val subjects = if (subjectsCsv.isNullOrBlank()) {
            DEFAULT_SUBJECTS
        } else {
            subjectsCsv.split("|").filter { it.isNotBlank() }.ifEmpty { DEFAULT_SUBJECTS }
        }
        UserPreferencesState(
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            themeMode = themeMode,
            strictMode = prefs[Keys.STRICT_MODE] ?: true,
            aiSource = prefs[Keys.AI_SOURCE] ?: "builtin",
            streakDays = prefs[Keys.STREAK_DAYS] ?: 5,
            dailyGoalMinutes = prefs[Keys.DAILY_GOAL_MINUTES] ?: 240,
            monitoredApps = prefs[Keys.MONITORED_APPS] ?: DEFAULT_MONITORED_APPS,
            customSubjects = subjects
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.focusDataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }

    suspend fun setLanguageCode(code: String) {
        context.focusDataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.focusDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setStrictMode(enabled: Boolean) {
        context.focusDataStore.edit { it[Keys.STRICT_MODE] = enabled }
    }

    suspend fun setAiSource(source: String) {
        context.focusDataStore.edit { it[Keys.AI_SOURCE] = source }
    }

    suspend fun toggleMonitoredApp(appName: String) {
        context.focusDataStore.edit { prefs ->
            val current = prefs[Keys.MONITORED_APPS]?.toMutableSet() ?: DEFAULT_MONITORED_APPS.toMutableSet()
            if (current.contains(appName)) {
                current.remove(appName)
            } else {
                current.add(appName)
            }
            prefs[Keys.MONITORED_APPS] = current
        }
    }

    suspend fun addSubject(subject: String) {
        val cleaned = subject.trim()
        if (cleaned.isEmpty()) return
        context.focusDataStore.edit { prefs ->
            val current = (prefs[Keys.SUBJECTS]?.split("|")?.filter { it.isNotBlank() } ?: DEFAULT_SUBJECTS).toMutableList()
            if (current.none { it.equals(cleaned, ignoreCase = true) }) {
                current.add(cleaned)
                prefs[Keys.SUBJECTS] = current.joinToString("|")
            }
        }
    }

    suspend fun incrementStreakIfNeeded() {
        context.focusDataStore.edit { prefs ->
            val current = prefs[Keys.STREAK_DAYS] ?: 5
            prefs[Keys.STREAK_DAYS] = current + 1
        }
    }
}
