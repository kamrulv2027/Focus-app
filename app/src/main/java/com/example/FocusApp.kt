package com.example

import android.app.Application
import android.content.Intent
import android.os.Process
import com.example.data.local.FocusDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.mock.MockAiRepository
import com.example.data.repository.FocusRepository
import com.example.data.session.SessionManager
import com.example.util.CrashReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.system.exitProcess

class FocusApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var sessionManagerInstance: SessionManager? = null

    @Volatile
    private var preferencesDataStoreInstance: UserPreferencesDataStore? = null

    @Volatile
    private var repositoryInstance: FocusRepository? = null

    override fun onCreate() {
        // First line, before anything else: install uncaught exception handler
        installCrashHandler()

        super.onCreate()

        try {
            sessionManagerInstance = SessionManager.init(this)
        } catch (t: Throwable) {
            CrashReporter.logNonFatal(this, "FocusApp SessionManager.init failed", t)
        }

        try {
            getOrCreateRepository()
        } catch (t: Throwable) {
            CrashReporter.logNonFatal(this, "FocusApp repository initialization failed", t)
        }

        appScope.launch {
            try {
                getOrCreatePreferencesDataStore().preferencesFlow.collect { prefs ->
                    try {
                        val manager = getOrCreateSessionManager()
                        manager.syncMonitoredPackages(prefs.monitoredPackages)
                        manager.syncStrictMode(prefs.strictMode)
                    } catch (t: Throwable) {
                        CrashReporter.logNonFatal(
                            this@FocusApp,
                            "FocusApp preferences sync failed",
                            t
                        )
                    }
                }
            } catch (t: Throwable) {
                CrashReporter.logNonFatal(
                    this@FocusApp,
                    "FocusApp preferences collector failed",
                    t
                )
            }
        }
    }

    private fun installCrashHandler() {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            var launched = false
            try {
                val report = CrashReporter.writeFatalCrash(
                    context = this@FocusApp,
                    threadName = thread.name,
                    throwable = throwable
                )
                val crashIntent = Intent(this@FocusApp, CrashReportActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION
                    )
                    putExtra(CrashReportActivity.EXTRA_REPORT_TEXT, report)
                    putExtra(CrashReportActivity.EXTRA_FROM_CRASH, true)
                }
                startActivity(crashIntent)
                launched = true
            } catch (_: Throwable) {
                // Best-effort crash reporting; avoid recursive crashes inside handler
            }

            if (launched) {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            } else if (previousHandler != null) {
                previousHandler.uncaughtException(thread, throwable)
            } else {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }

    fun getOrCreateSessionManager(): SessionManager {
        return sessionManagerInstance ?: synchronized(this) {
            sessionManagerInstance ?: SessionManager.init(this).also {
                sessionManagerInstance = it
            }
        }
    }

    fun getOrCreatePreferencesDataStore(): UserPreferencesDataStore {
        return preferencesDataStoreInstance ?: synchronized(this) {
            preferencesDataStoreInstance ?: UserPreferencesDataStore(this).also {
                preferencesDataStoreInstance = it
            }
        }
    }

    fun getOrCreateRepository(): FocusRepository {
        return repositoryInstance ?: synchronized(this) {
            repositoryInstance ?: FocusRepository(
                sessionDao = FocusDatabase.getInstance(this).focusSessionDao(),
                preferencesDataStore = getOrCreatePreferencesDataStore(),
                aiRepository = MockAiRepository()
            ).also {
                repositoryInstance = it
            }
        }
    }
}
