package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.InputMethodManager
import com.example.GuardActivity
import com.example.data.session.BlockDecision
import com.example.data.session.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FocusAccessibilityService : AccessibilityService() {

    private lateinit var sessionManager: SessionManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var currentForegroundPackage: String? = null
    private var lastLaunchedPackage: String? = null
    private var lastLaunchElapsedMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        sessionManager = SessionManager.getInstance(this)

        // Immediately enforce blocking if user pauses while sitting inside a previously-allowed app
        serviceScope.launch {
            sessionManager.state.collectLatest { state ->
                if (state.isActive && state.isPaused) {
                    currentForegroundPackage?.let { pkg ->
                        evaluateAndLaunchGuard(pkg)
                    }
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            return
        }

        val candidatePkg = extractForegroundPackage(event) ?: return
        if (shouldIgnorePackage(candidatePkg)) return

        currentForegroundPackage = candidatePkg
        evaluateAndLaunchGuard(candidatePkg)
    }

    private fun extractForegroundPackage(event: AccessibilityEvent): String? {
        val eventPkg = event.packageName?.toString()
        if (!eventPkg.isNullOrBlank() && event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return eventPkg
        }
        // Fallback for TYPE_WINDOWS_CHANGED (e.g., Recents / split-screen / notification launch)
        val activeWindowPkg = windows.firstOrNull { window ->
            window.type == AccessibilityWindowInfo.TYPE_APPLICATION && window.isFocused
        }?.root?.packageName?.toString()

        return activeWindowPkg ?: eventPkg
    }

    private fun shouldIgnorePackage(pkg: String): Boolean {
        if (pkg == packageName) return true
        if (pkg == "com.android.systemui" || pkg == "android") return true
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        val isInputMethod = imm?.enabledInputMethodList?.any { it.packageName == pkg } == true
        return isInputMethod
    }

    private fun evaluateAndLaunchGuard(pkg: String) {
        if (!::sessionManager.isInitialized) return
        val decision = sessionManager.evaluatePackageBlock(pkg)
        if (decision == BlockDecision.NONE) return

        val nowElapsed = SystemClock.elapsedRealtime()

        // Guard loop prevention: never relaunch on top of active GuardActivity or right after Back to study
        if (GuardActivity.isShowing) return
        if (nowElapsed - GuardActivity.lastDismissedElapsedMs < DISMISS_COOLDOWN_MS) return
        if (pkg == lastLaunchedPackage && nowElapsed - lastLaunchElapsedMs < RELAUNCH_DEBOUNCE_MS) return

        lastLaunchedPackage = pkg
        lastLaunchElapsedMs = nowElapsed

        val appLabel = runCatching {
            val appInfo = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(pkg)

        val guardIntent = Intent(this, GuardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(GuardActivity.EXTRA_PACKAGE_NAME, pkg)
            putExtra(GuardActivity.EXTRA_APP_LABEL, appLabel)
            putExtra(GuardActivity.EXTRA_BLOCK_MODE, decision.name)
        }
        startActivity(guardIntent)
    }

    override fun onInterrupt() {
        // Required override; no-op
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val DISMISS_COOLDOWN_MS = 1400L
        private const val RELAUNCH_DEBOUNCE_MS = 900L
    }
}
