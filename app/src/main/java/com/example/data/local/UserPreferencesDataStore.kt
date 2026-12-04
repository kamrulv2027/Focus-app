package com.example.data.local

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.session.SharedPrefsSessionStorage
import com.example.ui.theme.ThemeMode
import com.example.util.CrashReporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.focusDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "focus_user_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

data class UserPreferencesState(
    val hasCompletedOnboarding: Boolean = false,
    val hasSeenPermissionOnboarding: Boolean = false,
    val notificationDenialCount: Int = 0,
    val languageCode: String = "en",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val strictMode: Boolean = true,
    val aiSource: String = "builtin",
    val streakDays: Int = 5,
    val dailyGoalMinutes: Int = 240,
    val monitoredPackages: Set<String> = SharedPrefsSessionStorage.DEFAULT_MONITORED_PACKAGES,
    val customSubjects: List<String> = DEFAULT_SUBJECTS
)

val DEFAULT_SUBJECTS = listOf("Physics", "Math", "Chemistry")

class UserPreferencesDataStore(context: Context) {

    private val appContext = context.applicationContext

    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val HAS_SEEN_PERMISSION_ONBOARDING = booleanPreferencesKey("has_seen_permission_onboarding")
        val NOTIFICATION_DENIAL_COUNT = intPreferencesKey("notification_denial_count")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val STRICT_MODE = booleanPreferencesKey("strict_mode")
        val AI_SOURCE = stringPreferencesKey("ai_source")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val MONITORED_PACKAGES = stringSetPreferencesKey("monitored_packages")
        val SUBJECTS = stringPreferencesKey("subjects_csv")
    }

    val preferencesFlow: Flow<UserPreferencesState> = appContext.focusDataStore.data
        .catch { exception ->
            if (exception is IOException || exception is CorruptionException) {
                CrashReporter.logNonFatal(appContext, "DataStore read failed; using defaults", exception)
                emit(emptyPreferences())
            } else {
                CrashReporter.logNonFatal(appContext, "Unexpected DataStore failure; using defaults", exception)
                emit(emptyPreferences())
            }
        }
        .map { prefs ->
            runCatching {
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
                    hasSeenPermissionOnboarding = prefs[Keys.HAS_SEEN_PERMISSION_ONBOARDING] ?: false,
                    notificationDenialCount = prefs[Keys.NOTIFICATION_DENIAL_COUNT] ?: 0,
                    languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
                    themeMode = themeMode,
                    strictMode = prefs[Keys.STRICT_MODE] ?: true,
                    aiSource = prefs[Keys.AI_SOURCE] ?: "builtin",
                    streakDays = prefs[Keys.STREAK_DAYS] ?: 5,
                    dailyGoalMinutes = prefs[Keys.DAILY_GOAL_MINUTES] ?: 240,
                    monitoredPackages = prefs[Keys.MONITORED_PACKAGES]
                        ?: SharedPrefsSessionStorage.DEFAULT_MONITORED_PACKAGES,
                    customSubjects = subjects
                )
            }.getOrElse { t ->
                CrashReporter.logNonFatal(appContext, "DataStore mapping failed; falling back to defaults", t)
                UserPreferencesState()
            }
        }

    private suspend fun safeEdit(transform: suspend (MutablePreferences) -> Unit) {
        try {
            appContext.focusDataStore.edit(transform)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            CrashReporter.logNonFatal(appContext, "DataStore write failed", t)
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        safeEdit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }

    suspend fun setPermissionOnboardingSeen(seen: Boolean) {
        safeEdit { it[Keys.HAS_SEEN_PERMISSION_ONBOARDING] = seen }
    }

    suspend fun incrementNotificationDenialCount() {
        safeEdit { prefs ->
            val current = prefs[Keys.NOTIFICATION_DENIAL_COUNT] ?: 0
            prefs[Keys.NOTIFICATION_DENIAL_COUNT] = current + 1
        }
    }

    suspend fun setLanguageCode(code: String) {
        safeEdit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        safeEdit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setStrictMode(enabled: Boolean) {
        safeEdit { it[Keys.STRICT_MODE] = enabled }
    }

    suspend fun setAiSource(source: String) {
        safeEdit { it[Keys.AI_SOURCE] = source }
    }

    suspend fun toggleMonitoredPackage(packageName: String) {
        safeEdit { prefs ->
            val current = prefs[Keys.MONITORED_PACKAGES]?.toMutableSet()
                ?: SharedPrefsSessionStorage.DEFAULT_MONITORED_PACKAGES.toMutableSet()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefs[Keys.MONITORED_PACKAGES] = current
        }
    }

    suspend fun setMonitoredPackages(packages: Set<String>) {
        safeEdit { prefs ->
            prefs[Keys.MONITORED_PACKAGES] = packages
        }
    }

    suspend fun addSubject(subject: String) {
        val cleaned = subject.trim()
        if (cleaned.isEmpty()) return
        safeEdit { prefs ->
            val current = (prefs[Keys.SUBJECTS]?.split("|")?.filter { it.isNotBlank() } ?: DEFAULT_SUBJECTS).toMutableList()
            if (current.none { it.equals(cleaned, ignoreCase = true) }) {
                current.add(cleaned)
                prefs[Keys.SUBJECTS] = current.joinToString("|")
            }
        }
    }
}
