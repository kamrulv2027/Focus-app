package com.example

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.UserPreferencesState
import com.example.navigation.NavRoutes
import com.example.ui.components.FloatingGlassBottomNavBar
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.screens.ActiveSessionScreen
import com.example.ui.screens.BlockScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InterceptScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.SessionSummaryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StartSessionSheet
import com.example.ui.theme.FocusTheme
import com.example.ui.viewmodel.FocusViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: FocusViewModel = viewModel()
            val prefsOrNull by viewModel.preferences.collectAsStateWithLifecycle()
            val prefs = prefsOrNull

            if (prefs == null) {
                FocusTheme {
                    LiquidGlassBackground {}
                }
            } else {
                val baseContext = LocalContext.current
                val baseConfig = LocalConfiguration.current
                val targetLocale = remember(prefs.languageCode) { Locale(prefs.languageCode) }
                val localizedConfig = remember(prefs.languageCode, baseConfig) {
                    Configuration(baseConfig).apply {
                        setLocale(targetLocale)
                    }
                }
                val localizedContext = remember(prefs.languageCode, baseContext) {
                    baseContext.createConfigurationContext(localizedConfig)
                }

                CompositionLocalProvider(
                    LocalContext provides localizedContext,
                    LocalConfiguration provides localizedConfig
                ) {
                    FocusTheme(
                        themeMode = prefs.themeMode,
                        isBengali = prefs.languageCode == "bn"
                    ) {
                        FocusAppRoot(
                            viewModel = viewModel,
                            preferences = prefs
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FocusAppRoot(
    viewModel: FocusViewModel,
    preferences: UserPreferencesState
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val todayStats by viewModel.todayStats.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val sessionSummary by viewModel.sessionSummary.collectAsStateWithLifecycle()
    val sessionAutoFinished by viewModel.sessionAutoFinished.collectAsStateWithLifecycle()
    val selectedWeekOffset by viewModel.selectedWeekOffset.collectAsStateWithLifecycle()
    val weeklySessions by viewModel.weeklySessions.collectAsStateWithLifecycle()

    var showStartSessionSheet by rememberSaveable { mutableStateOf(false) }

    val startDestination = remember {
        if (preferences.hasCompletedOnboarding) NavRoutes.HOME else NavRoutes.ONBOARDING
    }

    LaunchedEffect(sessionAutoFinished) {
        if (sessionAutoFinished) {
            viewModel.consumeSessionAutoFinished()
            navController.navigate(NavRoutes.SESSION_SUMMARY) {
                popUpTo(NavRoutes.HOME) { inclusive = false }
            }
        }
    }

    LiquidGlassBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                enterTransition = { fadeIn(tween(240)) },
                exitTransition = { fadeOut(tween(200)) },
                popEnterTransition = { fadeIn(tween(240)) },
                popExitTransition = { fadeOut(tween(200)) },
                modifier = Modifier.fillMaxSize()
            ) {
                composable(NavRoutes.ONBOARDING) {
                    OnboardingScreen(
                        onGetStarted = {
                            viewModel.completeOnboarding()
                            navController.navigate(NavRoutes.HOME) {
                                popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }

                composable(NavRoutes.HOME) {
                    HomeScreen(
                        stats = todayStats,
                        onStartFocusClick = { showStartSessionSheet = true },
                        onOpenInterceptDebug = { navController.navigate(NavRoutes.INTERCEPT) },
                        onOpenBlockDebug = { navController.navigate(NavRoutes.BLOCK) },
                        bottomContentPadding = PaddingValues(bottom = 112.dp)
                    )
                }

                composable(NavRoutes.ACTIVE_SESSION) {
                    ActiveSessionScreen(
                        state = activeSession,
                        onToggleMusic = { viewModel.toggleMusic() },
                        onToggleDim = { viewModel.toggleDim() },
                        onClearDim = { viewModel.clearDim() },
                        onEndSession = {
                            viewModel.endFocusSession()
                            navController.navigate(NavRoutes.SESSION_SUMMARY) {
                                popUpTo(NavRoutes.HOME) { inclusive = false }
                            }
                        },
                        onSimulateIntercept = { navController.navigate(NavRoutes.INTERCEPT) },
                        onSimulateBlock = { navController.navigate(NavRoutes.BLOCK) }
                    )
                }

                composable(NavRoutes.INTERCEPT) {
                    InterceptScreen(
                        subject = activeSession.subject,
                        onEvaluateStudyIntent = { query -> viewModel.evaluateWatchIntent(query) },
                        onAllowedStudyReturn = { navController.popBackStack() },
                        onBlockedRedirect = {
                            navController.navigate(NavRoutes.BLOCK) {
                                popUpTo(NavRoutes.INTERCEPT) { inclusive = true }
                            }
                        },
                        onGoBack = { navController.popBackStack() }
                    )
                }

                composable(NavRoutes.BLOCK) {
                    BlockScreen(
                        quoteResIds = viewModel.getBlockQuoteResIds(),
                        onBackToStudy = { navController.popBackStack() }
                    )
                }

                composable(NavRoutes.SESSION_SUMMARY) {
                    SessionSummaryScreen(
                        summary = sessionSummary,
                        onDone = {
                            viewModel.saveSummaryAndFinish()
                            navController.popBackStack(NavRoutes.HOME, inclusive = false)
                        }
                    )
                }

                composable(NavRoutes.REPORT) {
                    ReportScreen(
                        selectedWeekOffset = selectedWeekOffset,
                        weeklySessions = weeklySessions,
                        insights = viewModel.getWeeklyInsights(selectedWeekOffset),
                        onSelectWeekOffset = { viewModel.selectWeekOffset(it) },
                        bottomContentPadding = PaddingValues(bottom = 112.dp)
                    )
                }

                composable(NavRoutes.SETTINGS) {
                    SettingsScreen(
                        preferences = preferences,
                        onLanguageSelected = { viewModel.setLanguageCode(it) },
                        onThemeModeSelected = { viewModel.setThemeMode(it) },
                        onStrictModeChanged = { viewModel.setStrictMode(it) },
                        onAiSourceSelected = { viewModel.setAiSource(it) },
                        onToggleMonitoredApp = { viewModel.toggleMonitoredApp(it) },
                        bottomContentPadding = PaddingValues(bottom = 112.dp)
                    )
                }
            }

            // Floating Glass Bottom Navigation Bar (hidden on Active Session, Intercept, Block, Onboarding, Summary)
            AnimatedVisibility(
                visible = NavRoutes.shouldShowBottomBar(currentRoute),
                enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 2 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 2 },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                FloatingGlassBottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { targetRoute ->
                        if (targetRoute != currentRoute) {
                            navController.navigate(targetRoute) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }

            if (showStartSessionSheet) {
                StartSessionSheet(
                    subjects = preferences.customSubjects,
                    onAddSubject = { viewModel.addSubject(it) },
                    onDismiss = { showStartSessionSheet = false },
                    onStartSession = { subject, durationMinutes ->
                        showStartSessionSheet = false
                        viewModel.startFocusSession(subject, durationMinutes)
                        navController.navigate(NavRoutes.ACTIVE_SESSION)
                    }
                )
            }
        }
    }
}
