package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.FocusDatabase
import com.example.data.local.FocusSessionEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.session.CompletedSessionResult
import com.example.data.session.PersistedSessionState
import com.example.data.session.SessionManager
import com.example.util.CrashReporter
import com.example.util.LocaleHelper
import com.example.util.PermissionHelper
import com.example.util.formatTimerMmSs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class FocusSessionService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorJob: Job? = null
    private lateinit var sessionManager: SessionManager
    private lateinit var notificationManager: NotificationManager
    private var lastAlertShown = false
    private var cachedLanguageCode = "en"

    override fun onCreate() {
        super.onCreate()
        sessionManager = SessionManager.getInstance(this)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannels()

        serviceScope.launch {
            try {
                UserPreferencesDataStore(this@FocusSessionService).preferencesFlow.collect { prefs ->
                    cachedLanguageCode = prefs.languageCode
                    sessionManager.syncMonitoredPackages(prefs.monitoredPackages)
                    sessionManager.syncStrictMode(prefs.strictMode)
                    val current = sessionManager.state.value
                    if (current.isActive) {
                        notificationManager.notify(NOTIFICATION_ID_SESSION, buildSessionNotification(current))
                    }
                }
            } catch (t: Throwable) {
                CrashReporter.logNonFatal(this@FocusSessionService, "FocusSessionService prefs collector error", t)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return try {
            when (intent?.action) {
                ACTION_TOGGLE_PAUSE -> {
                    val updated = sessionManager.togglePause()
                    if (updated.isActive) {
                        startForegroundCompat(buildSessionNotification(updated))
                    } else {
                        startForegroundCompat(buildFallbackNotification())
                        stopSessionService()
                        return START_NOT_STICKY
                    }
                }
                ACTION_END_SESSION -> {
                    startForegroundCompat(buildFallbackNotification())
                    val result = sessionManager.endSessionEarly()
                    if (result != null) {
                        persistCompletedSessionAsync(result)
                    }
                    stopSessionService()
                    return START_NOT_STICKY
                }
                else -> {
                    val current = sessionManager.state.value
                    if (!current.isActive) {
                        startForegroundCompat(buildFallbackNotification())
                        stopSessionService()
                        return START_NOT_STICKY
                    }
                    startForegroundCompat(buildSessionNotification(current))
                    startMonitorLoop()
                }
            }
            START_STICKY
        } catch (t: Throwable) {
            CrashReporter.logNonFatal(this, "FocusSessionService onStartCommand error", t)
            runCatching { stopSelf() }
            START_NOT_STICKY
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID_SESSION, notification, serviceType)
    }

    private fun buildFallbackNotification(): Notification {
        val loc = LocaleHelper.localizedContext(this, cachedLanguageCode)
        return NotificationCompat.Builder(this, CHANNEL_SESSION_ID)
            .setSmallIcon(R.drawable.ic_stat_focus)
            .setContentTitle(loc.getString(R.string.app_name))
            .setSilent(true)
            .build()
    }

    private fun startMonitorLoop() {
        if (monitorJob?.isActive == true) return
        monitorJob = serviceScope.launch {
            while (sessionManager.state.value.isActive) {
                val completed = sessionManager.checkAutoFinish()
                if (completed != null) {
                    persistCompletedSessionAsync(completed)
                    showCompletionNotification(completed)
                    stopSessionService()
                    break
                }

                val state = sessionManager.state.value
                if (state.isActive) {
                    notificationManager.notify(NOTIFICATION_ID_SESSION, buildSessionNotification(state))
                    checkPermissionSafetyNet()
                }
                delay(1000L)
            }
        }
    }

    private fun checkPermissionSafetyNet() {
        val hasRequired = PermissionHelper.hasRequiredGuardPermissions(this)
        if (!hasRequired) {
            sessionManager.setPermissionLostWarning(true)
            if (!lastAlertShown) {
                lastAlertShown = true
                showPermissionWarningNotification()
            }
        } else {
            sessionManager.setPermissionLostWarning(false)
            if (lastAlertShown) {
                lastAlertShown = false
                notificationManager.cancel(NOTIFICATION_ID_ALERT)
            }
        }
    }

    private fun persistCompletedSessionAsync(result: CompletedSessionResult) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val todayDayIndex = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
                FocusDatabase.getInstance(applicationContext).focusSessionDao().insertSession(
                    FocusSessionEntity(
                        subject = result.subject,
                        focusMinutes = result.focusedMinutes,
                        wastedMinutes = result.distractionCount * 2,
                        distractionCount = result.distractionCount,
                        dayIndex = todayDayIndex,
                        weekOffset = 0,
                        isToday = true
                    )
                )
            } catch (t: Throwable) {
                CrashReporter.logNonFatal(applicationContext, "Failed persisting completed session", t)
            }
        }
    }

    private fun stopSessionService() {
        monitorJob?.cancel()
        notificationManager.cancel(NOTIFICATION_ID_ALERT)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildSessionNotification(state: PersistedSessionState): Notification {
        val loc = LocaleHelper.localizedContext(this, cachedLanguageCode)
        val now = System.currentTimeMillis()
        val remainingText = formatTimerMmSs(state.remainingSecondsAt(now))

        val title = if (state.isPaused) {
            loc.getString(R.string.notif_paused_title, state.subject)
        } else {
            loc.getString(R.string.notif_focusing_title, state.subject)
        }

        val contentText = if (state.isPaused) {
            loc.getString(R.string.notif_paused_text, remainingText)
        } else {
            loc.getString(R.string.notif_running_text, remainingText)
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseResumeIntent = PendingIntent.getService(
            this,
            REQ_TOGGLE_PAUSE,
            Intent(this, FocusSessionService::class.java).apply { action = ACTION_TOGGLE_PAUSE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val endIntent = PendingIntent.getService(
            this,
            REQ_END_SESSION,
            Intent(this, FocusSessionService::class.java).apply { action = ACTION_END_SESSION },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseActionTitle = if (state.isPaused) {
            loc.getString(R.string.notif_action_resume)
        } else {
            loc.getString(R.string.notif_action_pause)
        }

        return NotificationCompat.Builder(this, CHANNEL_SESSION_ID)
            .setSmallIcon(R.drawable.ic_stat_focus)
            .setContentTitle(title)
            .setContentText(contentText)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .addAction(0, pauseActionTitle, pauseResumeIntent)
            .addAction(0, loc.getString(R.string.notif_action_end), endIntent)
            .build()
    }

    private fun showPermissionWarningNotification() {
        val loc = LocaleHelper.localizedContext(this, cachedLanguageCode)
        val openAppIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_WARNING,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ALERT_ID)
            .setSmallIcon(R.drawable.ic_stat_focus)
            .setContentTitle(loc.getString(R.string.notif_guard_disabled_title))
            .setContentText(loc.getString(R.string.notif_guard_disabled_body))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(loc.getString(R.string.notif_guard_disabled_body))
            )
            .setContentIntent(openAppIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(NOTIFICATION_ID_ALERT, notification)
    }

    private fun showCompletionNotification(result: CompletedSessionResult) {
        val loc = LocaleHelper.localizedContext(this, cachedLanguageCode)
        val openAppIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_COMPLETE,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ALERT_ID)
            .setSmallIcon(R.drawable.ic_stat_focus)
            .setContentTitle(loc.getString(R.string.notif_session_complete_title))
            .setContentText(
                loc.getString(
                    R.string.notif_session_complete_body,
                    result.focusedMinutes,
                    result.subject
                )
            )
            .setContentIntent(openAppIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(NOTIFICATION_ID_COMPLETE, notification)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val sessionChannel = NotificationChannel(
                CHANNEL_SESSION_ID,
                getString(R.string.notif_channel_session_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_session_desc)
                setShowBadge(false)
            }

            val alertChannel = NotificationChannel(
                CHANNEL_ALERT_ID,
                getString(R.string.notif_channel_alert_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notif_channel_alert_desc)
            }

            notificationManager.createNotificationChannel(sessionChannel)
            notificationManager.createNotificationChannel(alertChannel)
        }
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START_OR_RESTORE = "com.example.action.START_OR_RESTORE"
        const val ACTION_TOGGLE_PAUSE = "com.example.action.TOGGLE_PAUSE"
        const val ACTION_END_SESSION = "com.example.action.END_SESSION"

        private const val CHANNEL_SESSION_ID = "focus_session_timer_channel"
        private const val CHANNEL_ALERT_ID = "focus_guard_alert_channel"

        private const val NOTIFICATION_ID_SESSION = 1001
        private const val NOTIFICATION_ID_ALERT = 1002
        private const val NOTIFICATION_ID_COMPLETE = 1003

        private const val REQ_OPEN_APP = 101
        private const val REQ_TOGGLE_PAUSE = 102
        private const val REQ_END_SESSION = 103
        private const val REQ_OPEN_WARNING = 104
        private const val REQ_OPEN_COMPLETE = 105

        fun start(context: Context) {
            try {
                val intent = Intent(context, FocusSessionService::class.java).apply {
                    action = ACTION_START_OR_RESTORE
                }
                ContextCompat.startForegroundService(context, intent)
            } catch (t: Throwable) {
                CrashReporter.logNonFatal(context, "FocusSessionService.start failed", t)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, FocusSessionService::class.java))
            }
        }
    }
}
