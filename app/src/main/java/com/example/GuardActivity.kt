package com.example

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.UserPreferencesDataStore
import com.example.data.local.UserPreferencesState
import com.example.data.mock.MockAiRepository
import com.example.data.session.BlockDecision
import com.example.data.session.SessionManager
import com.example.ui.screens.BlockScreen
import com.example.ui.screens.InterceptScreen
import com.example.ui.theme.FocusTheme
import java.util.Locale

class GuardActivity : ComponentActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var aiRepository: MockAiRepository

    private var targetPackageState = mutableStateOf("")
    private var appLabelState = mutableStateOf("")
    private var blockModeState = mutableStateOf(BlockDecision.INTERCEPT)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sessionManager = SessionManager.getInstance(this)
        aiRepository = MockAiRepository()
        updateFromIntent(intent)

        val prefsDataStore = UserPreferencesDataStore(this)

        setContent {
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides this@GuardActivity,
                LocalOnBackPressedDispatcherOwner provides this@GuardActivity
            ) {
                val prefs by prefsDataStore.preferencesFlow.collectAsStateWithLifecycle(
                    initialValue = UserPreferencesState()
                )
                val sessionState by sessionManager.state.collectAsStateWithLifecycle()

                val baseContext = LocalContext.current
                val baseConfig = LocalConfiguration.current
                val localizedConfig = remember(prefs.languageCode, baseConfig) {
                    Configuration(baseConfig).apply {
                        setLocale(Locale(prefs.languageCode))
                    }
                }
                val localizedContext = remember(prefs.languageCode, baseContext) {
                    baseContext.createConfigurationContext(localizedConfig)
                }

                // Close guard immediately if session ended; switch to BLOCK_PAUSED if paused mid-intercept
                LaunchedEffect(sessionState.isActive, sessionState.isPaused) {
                    if (!sessionState.isActive) {
                        finishGuardWithoutHome()
                    } else if (sessionState.isPaused) {
                        blockModeState.value = BlockDecision.BLOCK_PAUSED
                    }
                }

                BackHandler {
                    goToLauncherAndFinish()
                }

                CompositionLocalProvider(
                    LocalContext provides localizedContext,
                    LocalConfiguration provides localizedConfig
                ) {
                    FocusTheme(
                        themeMode = prefs.themeMode,
                        isBengali = prefs.languageCode == "bn"
                    ) {
                        val activeMode = if (sessionState.isPaused) {
                            BlockDecision.BLOCK_PAUSED
                        } else {
                            blockModeState.value
                        }

                        when (activeMode) {
                            BlockDecision.INTERCEPT -> {
                                InterceptScreen(
                                    subject = sessionState.subject,
                                    onEvaluateStudyIntent = { query ->
                                        val result = aiRepository.evaluateWatchIntent(sessionState.subject, query)
                                        if (!result.isStudyRelated) {
                                            sessionManager.recordDistraction()
                                        }
                                        result
                                    },
                                    onAllowedStudyReturn = {
                                        // Grant 10-minute temporary study allowance (ignored if paused later)
                                        val pkg = targetPackageState.value
                                        if (pkg.isNotBlank()) {
                                            sessionManager.grantTemporaryAllowance(pkg)
                                        }
                                        lastDismissedElapsedMs = SystemClock.elapsedRealtime()
                                        finish()
                                    },
                                    onBlockedRedirect = {
                                        blockModeState.value = BlockDecision.BLOCK_STRICT
                                    },
                                    onGoBack = {
                                        goToLauncherAndFinish()
                                    }
                                )
                            }

                            BlockDecision.BLOCK_PAUSED -> {
                                BlockScreen(
                                    quoteResIds = aiRepository.getBlockQuoteResIds(),
                                    isPausedBreak = true,
                                    blockedAppLabel = appLabelState.value.takeIf { it.isNotBlank() },
                                    onBackToStudy = { goToLauncherAndFinish() }
                                )
                            }

                            BlockDecision.BLOCK_STRICT, BlockDecision.NONE -> {
                                BlockScreen(
                                    quoteResIds = aiRepository.getBlockQuoteResIds(),
                                    isPausedBreak = false,
                                    blockedAppLabel = appLabelState.value.takeIf { it.isNotBlank() },
                                    onBackToStudy = { goToLauncherAndFinish() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        updateFromIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        isShowing = true
    }

    override fun onPause() {
        super.onPause()
        isShowing = false
    }

    private fun updateFromIntent(intent: Intent?) {
        targetPackageState.value = intent?.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        appLabelState.value = intent?.getStringExtra(EXTRA_APP_LABEL).orEmpty()
        val modeName = intent?.getStringExtra(EXTRA_BLOCK_MODE)
        val parsed = runCatching {
            if (modeName != null) BlockDecision.valueOf(modeName) else BlockDecision.INTERCEPT
        }.getOrDefault(BlockDecision.INTERCEPT)
        blockModeState.value = parsed
    }

    private fun goToLauncherAndFinish() {
        lastDismissedElapsedMs = SystemClock.elapsedRealtime()
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    private fun finishGuardWithoutHome() {
        lastDismissedElapsedMs = SystemClock.elapsedRealtime()
        finish()
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_APP_LABEL = "extra_app_label"
        const val EXTRA_BLOCK_MODE = "extra_block_mode"

        @Volatile
        var isShowing: Boolean = false

        @Volatile
        var lastDismissedElapsedMs: Long = 0L
    }
}
