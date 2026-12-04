package com.example.navigation

object NavRoutes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val ACTIVE_SESSION = "active_session"
    const val INTERCEPT = "intercept"
    const val BLOCK = "block"
    const val SESSION_SUMMARY = "session_summary"
    const val REPORT = "report"
    const val SETTINGS = "settings"
    const val APP_PICKER = "app_picker"

    val bottomBarRoutes = setOf(HOME, REPORT, SETTINGS)

    fun shouldShowBottomBar(route: String?): Boolean = route in bottomBarRoutes
}
