# Focus — AI Study Discipline

## 1. Project Overview & Goal
**Focus** is an Android study-discipline application built with Kotlin, Jetpack Compose, and Material 3 using a dark **"Liquid Glass"** visual aesthetic (with Light/Auto theme support and instant English/Bengali switching).  
V2 upgrades the initial V1 UI into a working end-to-end app blocker and study session engine with process-wide timestamp countdown persistence (`SessionManager`), a foreground timer notification service (`FocusSessionService`), real-time foreground app detection (`FocusAccessibilityService`), full-screen `GuardActivity` interception/blocking, step-by-step guided permissions (`PermissionFlowDialog`), and an installed launcher app picker (`AppPickerScreen`).

---

## 2. Tech Stack & Versions
- **Language:** Kotlin (`2.4.21`)
- **UI Framework:** Jetpack Compose (BOM `2024.09.00`) + Material 3
- **Build System:** Gradle (`9.3.1`) / Android Gradle Plugin (`9.1.1`) / KSP (`2.3.14`)
- **SDK Configuration:** `compileSdk = 36` (minor 1), `minSdk = 24`, `targetSdk = 36` (Blur/RenderEffect enabled on Android 12+ / API 31+, translucent glass fallback on API 24–30)
- **Local Persistence:** Room (`2.7.0`) + Preferences DataStore (`1.1.7`) + synchronous `SharedPreferences` (`SessionManager`)
- **Navigation:** Navigation Compose (`2.8.9`)
- **Typography:** Bundled static Google Fonts (`Inter` and `Noto Sans Bengali`) in `app/src/main/res/font/`
- **Architecture:** Single-Activity (`MainActivity`) + Overlay `GuardActivity`, MVVM (`ViewModel` + `StateFlow`), Foreground Service + Accessibility Service

---

## 3. Folder / File Structure
```text
/README.md                                                      # Living project guide & changelog (Rule 0)
/gradlew                                                        # Gradle wrapper script for CI/GitHub Actions
/build.gradle.kts                                               # Root Gradle plugins configuration
/settings.gradle.kts                                            # Project name ("Focus") & module includes
/gradle/libs.versions.toml                                      # Centralized dependency version catalog
/app/build.gradle.kts                                           # App module config, Compose, Room, DataStore, Navigation
/app/src/main/AndroidManifest.xml                               # Permissions, <queries>, MainActivity, GuardActivity, Services
/app/src/main/res/xml/accessibility_service_config.xml          # AccessibilityService metadata (canRetrieveWindowContent=false)
/app/src/main/res/font/inter.ttf                                # Bundled Inter font
/app/src/main/res/font/noto_sans_bengali.ttf                    # Bundled Noto Sans Bengali font
/app/src/main/res/values/strings.xml                            # Default English (EN) localized strings
/app/src/main/res/values-bn/strings.xml                         # Bengali (বাংলা) localized strings
/app/src/main/res/values/themes.xml                             # Android window theme
/app/src/main/res/drawable/ic_focus_logo.xml                    # Custom Focus brand mark vector
/app/src/main/res/drawable/ic_stat_focus.xml                    # Monochrome notification status icon
/app/src/main/res/drawable/ic_launcher_background.xml           # Adaptive icon dark teal gradient background
/app/src/main/res/drawable/ic_launcher_foreground.xml           # Adaptive icon Focus foreground vector
/app/src/main/java/com/example/FocusApp.kt                      # Application subclass installing early crash handler & safe singletons
/app/src/main/java/com/example/MainActivity.kt                  # Single-activity entry point, edge-to-edge, locale wrapper & permission dialogs
/app/src/main/java/com/example/GuardActivity.kt                 # Full-screen Intercept/Block overlay activity launched over monitored apps
/app/src/main/java/com/example/CrashReportActivity.kt           # Isolated ":crash" process viewer (plain Android Views only) with Copy/Share/Close
/app/src/main/java/com/example/service/FocusSessionService.kt   # Foreground service keeping timer accurate, notification controls & safety net
/app/src/main/java/com/example/service/FocusAccessibilityService.kt # Foreground-app detection via window state/window change events
/app/src/main/java/com/example/data/session/SessionManager.kt   # Process-wide session state, timestamp countdown, pause/resume & blocking rules
/app/src/main/java/com/example/data/local/FocusSessionEntity.kt # Room entity for completed study sessions
/app/src/main/java/com/example/data/local/FocusSessionDao.kt    # Room DAO returning reactive Flow queries
/app/src/main/java/com/example/data/local/FocusDatabase.kt      # Room database singleton with initial weekly seed data
/app/src/main/java/com/example/data/local/UserPreferencesDataStore.kt # DataStore preferences (language, theme, strict mode, package names, subjects)
/app/src/main/java/com/example/data/mock/MockAiRepository.kt    # AI repository interface + MockAiRepository implementation
/app/src/main/java/com/example/data/repository/FocusRepository.kt # Unified repository combining Room, DataStore, and Mock AI
/app/src/main/java/com/example/navigation/NavRoutes.kt          # Screen route constants & bottom bar visibility helpers
/app/src/main/java/com/example/ui/theme/Color.kt                # Dark & Light Liquid Glass color palettes
/app/src/main/java/com/example/ui/theme/Type.kt                 # Inter + Noto Sans Bengali Material 3 typography
/app/src/main/java/com/example/ui/theme/Theme.kt                # FocusTheme (Dark / Light / Auto) & glass surface tokens
/app/src/main/java/com/example/ui/components/GlassCard.kt       # Translucent Liquid Glass card (RenderEffect blur on API 31+ & fallback)
/app/src/main/java/com/example/ui/components/GlassButton.kt     # Primary mint glow pill, danger End pill, and glass action rows
/app/src/main/java/com/example/ui/components/FocusTopBar.kt     # Reusable top brand bar with Focus logo + optional trailing controls
/app/src/main/java/com/example/ui/components/TimerRing.kt       # Animated circular countdown ring (mint running / amber muted paused)
/app/src/main/java/com/example/ui/components/BarChart.kt        # Custom Canvas grouped weekly Focus vs. Wasted bar chart
/app/src/main/java/com/example/ui/components/BottomNavBar.kt    # Floating Liquid Glass bottom navigation bar (3 items)
/app/src/main/java/com/example/ui/components/YouTubeInterceptArtwork.kt # Tilted glowing YouTube card + optional padlock artwork
/app/src/main/java/com/example/ui/components/PermissionFlowDialog.kt # Step-by-step permissions flow, Accessibility disclosure & safety-net alert
/app/src/main/java/com/example/ui/viewmodel/FocusViewModel.kt   # Shared MVVM ViewModel backed by SessionManager & FocusSessionService
/app/src/main/java/com/example/ui/screens/OnboardingScreen.kt   # First-launch welcome screen with aurora wave Canvas & CTA
/app/src/main/java/com/example/ui/screens/HomeScreen.kt         # Home dashboard + hidden long-press debug menu on greeting
/app/src/main/java/com/example/ui/screens/StartSessionSheet.kt  # Modal bottom sheet for subject & duration selection
/app/src/main/java/com/example/ui/screens/ActiveSessionScreen.kt # Live MM:SS countdown, Pause/Resume, break timer, End confirmation (5s Strict hold)
/app/src/main/java/com/example/ui/screens/InterceptScreen.kt   # App-intercept overlay with 10s Think breathing timer
/app/src/main/java/com/example/ui/screens/BlockScreen.kt        # Distraction block screen (including On-Break block message)
/app/src/main/java/com/example/ui/screens/SessionSummaryScreen.kt # Post-session summary with Focus Time, Break Time, Distractions & AI Advice
/app/src/main/java/com/example/ui/screens/ReportScreen.kt       # Weekly Focus vs. Wasted Canvas chart & 3 AI insights
/app/src/main/java/com/example/ui/screens/SettingsScreen.kt     # Language, Monitored Apps, Permissions, Strict Mode, AI Source, Theme
/app/src/main/java/com/example/ui/screens/AppPickerScreen.kt    # Full launcher-app picker with icons, search, Select all / Clear all
/app/src/main/java/com/example/util/TimeFormatters.kt           # Time-of-day greeting helper and duration formatters
/app/src/main/java/com/example/util/PermissionHelper.kt         # System permission checks & settings intents
/app/src/main/java/com/example/util/LocaleHelper.kt             # Localized Context helper for Activities and Services
/app/src/main/java/com/example/util/CrashReporter.kt            # Formats, saves, and reads crash/non-fatal logs in filesDir/last_crash.txt
/app/src/test/java/com/example/SessionManagerTest.kt            # Unit tests for SessionManager timer, pause, allowance, end & process death
/app/src/test/java/com/example/ExampleUnitTest.kt               # Unit tests for MockAiRepository & TimeFormatters
```

---

## 4. Design System
- **Visual Style:** Dark **"Liquid Glass"** (plus matching Soft White-Teal Light theme).
- **Dark Background Gradient:** Deep teal-black `#06100F` -> `#0B1A19` with subtle radial teal aura.
- **Light Background Gradient:** Soft white-teal `#EEF7F5` -> `#E0F0EC` with frosted white glass cards.
- **Glass Card Surface:**
  - Dark: `Color.White.copy(alpha = 0.065f)`, border `1.dp` `Color.White.copy(alpha = 0.12f)` with top specular highlight `0.20f`
  - Light: `Color.White.copy(alpha = 0.72f)`, border `1.dp` `Color(0xFF0E8F72).copy(alpha = 0.16f)`
  - Corner Radius: `24.dp`–`28.dp`
  - Blur: `Modifier.blur(20.dp)` / `RenderEffect` backdrop layer on Android 12+ (API 31+); crisp semi-transparent frosted fallback on older devices.
- **Accent & Semantic Colors:**
  - Primary Mint/Teal: `#2DE2B5` (with soft `#2DE2B5` glow on primary buttons, progress bars, active icons)
  - Danger: `#FF5A4F` ("End" pill button & 5-second hold-to-end fill)
  - Warning / Streak Flame / Break State: `#FF9F1C`
  - Text Primary (Dark): `#F3F4F6` | Text Muted (Dark): `#9AA7A5`
  - Text Primary (Light): `#081D1A` | Text Muted (Light): `#4F6B66`
- **Typography:** `Inter` (English) & `Noto Sans Bengali` (Bengali) bundled locally in `res/font/`. Bold large headings (`28sp`–`38sp`) and tabular `44sp` timer numerals.

---

## 5. Screen List & Status
| # | Screen / Component | Status | Notes |
|---|--------------------|--------|-------|
| 1 | Onboarding / Welcome | `done` | Shown only on first launch; triggers `PermissionFlowDialog` on completion |
| 2 | Home | `done` | Live today total, 4h goal progress, Start Focus sheet trigger, Distraction & Streak cards, long-press greeting debug menu |
| 3 | Start Focus Session (Bottom Sheet) | `done` | Subject dropdown, Duration chips, gates session start behind required permissions |
| 4 | Active Session | `done` | Timestamp countdown, Pause/Resume ("On break" state + break timer), End confirmation (5s hold in Strict Mode) |
| 5 | Intercept Overlay (`GuardActivity`) | `done` | Real system interception + `MockAiRepository` intent check + 10-minute temporary study allowance + 10s Think timer |
| 6 | Block Screen (`GuardActivity`) | `done` | Locked artwork, Strict Block & Pause-Break specific message, loop-free Back to study |
| 7 | Session Summary | `done` | Focus Time, Break Time, Distraction count, `MockAiRepository` advice card |
| 8 | Report | `done` | Custom Canvas Sun–Sat grouped bar chart (`This Week` / `Last Week`), 3 `MockAiRepository` insight cards |
| 9 | Settings & App Picker | `done` | Instant EN/BN Language switch, full launcher-app `AppPickerScreen`, Permissions dialog, Strict Mode, AI Source, Theme |

---

## 6. How Blocking Works
1. **Timestamp-Based Session State (`SessionManager`):**
   - Starting a session stores `endTimeMillis = now + durationSeconds * 1000` in `SharedPreferences` (`focus_session_prefs`), so countdown remains exact when the screen is off or the app process is killed.
   - **Pause / Break Without Unblocking:** Pausing saves `remainingSecondsWhenPaused` and `pauseStartMillis`. On Resume, `endTimeMillis` is recomputed as `now + remainingSecondsWhenPaused * 1000` and cumulative break duration is recorded separately (never added to focus time).
   - **Strict Pause Rule:** Whenever `isActive && isPaused`, `evaluatePackageBlock(...)` returns `BlockDecision.BLOCK_PAUSED` for every monitored package—ignoring Strict Mode off and ignoring any active 10-minute Intercept allowance.
2. **Foreground Service (`FocusSessionService`):**
   - Runs as a `START_STICKY` `specialUse` foreground service updating a persistent notification every second with **Running / Paused** status and **Pause / Resume / End** notification actions.
   - Saves completed sessions directly to Room on natural `00:00` finish or notification End, and clears blocking state.
   - **Mid-Session Safety Net:** Polls `PermissionHelper.hasRequiredGuardPermissions()` every second while active. If Accessibility or Overlay is revoked mid-session, it immediately fires a high-priority warning notification and triggers `PermissionLostSafetyNetDialog` inside the app.
3. **Foreground App Detection (`FocusAccessibilityService` + `GuardActivity`):**
   - `FocusAccessibilityService` (`canRetrieveWindowContent="false"`) listens to `TYPE_WINDOW_STATE_CHANGED` and `TYPE_WINDOWS_CHANGED` (covering launcher, Recents, and notification launches) and reacts immediately if the user pauses while inside a previously allowed app.
   - When a monitored package enters foreground, `GuardActivity` launches over it (`SYSTEM_ALERT_WINDOW`) showing `InterceptScreen` (normal running), `BlockScreen` (Strict Mode), or `BlockScreen` with the break message (`"You are on a break. Apps stay blocked until your session ends."`).
   - **Loop Prevention:** Tapping "Back to study" / "Go back" exits to `CATEGORY_HOME` and sets a `1400ms` cooldown (`GuardActivity.lastDismissedElapsedMs`) so closing animations do not re-trigger `GuardActivity`.

---

## 7. Mock Data & Where It Lives
- **`MockAiRepository.kt`** (`app/src/main/java/com/example/data/mock/MockAiRepository.kt`):
  - `AiRepository` interface + `MockAiRepository` returning localized/canned session advice, 3 weekly AI insights, block quotes, and study-intent evaluation for the Intercept screen.
- **`FocusDatabase.kt`** (`app/src/main/java/com/example/data/local/FocusDatabase.kt`):
  - Seeds Sun–Sat focus vs. wasted minutes for **This Week** and **Last Week** on first creation so Home and Report start populated and update live as sessions finish.

---

## 8. Changelog
- **2026-12-03 — Session 1 (Initial V1 Build):**
  - **Added:** Complete V1 "Focus" app: `README.md`, custom Focus brand vector & adaptive launcher icon PNGs, bundled `Inter` & `Noto Sans Bengali` fonts, complete EN & BN `strings.xml`, Dark/Light/Auto Liquid Glass theme, `GlassCard`/`GlassButton`/`TimerRing`/`WeeklyBarChart`/`FloatingGlassBottomNavBar`/`YouTubeInterceptArtwork`, Room (`FocusDatabase`, `FocusSessionDao`, `FocusSessionEntity`), DataStore (`UserPreferencesDataStore`), `MockAiRepository`, `FocusRepository`, `FocusViewModel`, and all 9 screens wired with Navigation Compose.
  - **Changed:** Configured `applicationId` (`com.aistudio.focus.kmpqzx`), `settings.gradle.kts` (`Focus`), `metadata.json` (`Focus`), and enabled DataStore & Navigation Compose in `app/build.gradle.kts`.
  - **Removed:** Default template `.webp` launcher icons (replaced by custom Focus PNG/adaptive icons) and unused Firebase/Retrofit dependencies in V1.
- **2026-12-03 — Session 2 (End-to-End Blocking, Guided Permissions, App Picker & Pause Protection):**
  - **Added:** `SessionManager` (process-wide persisted timer & pause/allowance rules), `FocusSessionService` (foreground `specialUse` service with Pause/Resume/End actions & safety net), `FocusAccessibilityService` (`canRetrieveWindowContent=false`, Recents/notification detection & cooldown loop guard), `GuardActivity`, `PermissionFlowDialog` (4-step guided flow, `ON_RESUME` auto-advance, Accessibility prominent disclosure, Android 13+ "Allow restricted settings" App Info helper, 2x notification denial Settings redirect, mid-session safety-net dialog), `AppPickerScreen` (all launcher apps with icons, search, selected-first sort, `ON_RESUME` refresh, Select all / Clear all), `PermissionHelper`, `LocaleHelper`, `ic_stat_focus.xml`, `accessibility_service_config.xml`, and `SessionManagerTest`.
  - **Changed:** Updated `ActiveSessionScreen` & `TimerRing` with Pause/Resume ("On break" state + break timer) and End early confirmation (with 5-second hold-to-end when Strict Mode is ON); updated `BlockScreen` with break-mode text; updated `SessionSummaryScreen` to display break time; updated `SettingsScreen` with Permissions row & `AppPickerScreen` navigation; updated `MainActivity` to restore active sessions after process death and gate session start behind required permissions; updated EN/BN `strings.xml`.
  - **Removed:** Hardcoded 6-app monitoring list from `SettingsScreen` (replaced by dynamic `AppPickerScreen` storing package names).
- **2026-12-03 — Session 3 (In-App Crash Reporter & Defensive Startup Fixes):**
  - **Added:** `FocusApp` (`android:name=".FocusApp"` in `AndroidManifest.xml`), `CrashReporter` (`filesDir/last_crash.txt` writer/reader), `CrashReportActivity` (`android:process=":crash"`, `android:exported="false"`, plain Android Views only with Copy/Share/Close in EN & BN), `Settings > Last crash report` row (visible only when `last_crash.txt` exists), and `SessionManager.restore()` unit test.
  - **Changed:** Installed `Thread.setDefaultUncaughtExceptionHandler` on the first line of `FocusApp.onCreate`; wrapped `SessionManager.init`, repository setup, and preference collectors in `try/catch`; replaced direct singleton access in `FocusViewModel` with safe `application as? FocusApp` fallback; hardened `SessionManager.restore()`, `UserPreferencesDataStore` (`ReplaceFileCorruptionHandler` + `.catch`), `FocusDatabase` (`fallbackToDestructiveMigration`), `FocusSessionService` (`startForegroundCompat` before `stopSelf` for API 36), `PermissionFlowDialog` intent launches, and `MainActivity` initial Home permission prompt + exception logging.
  - **Removed:** None.
- **2026-12-03 — Session 4 (Fix Localized Context Crash in PermissionFlowDialog & BackHandler):**
  - **Cause:** Overriding `LocalContext` with `createConfigurationContext(...)` breaks Compose's `Activity` lookup from `LocalContext`, throwing `IllegalStateException: No ActivityResultRegistryOwner was provided via LocalActivityResultRegistryOwner` in `PermissionFlowDialog`'s `rememberLauncherForActivityResult`.
  - **Changed:** Wrapped `MainActivity.setContent` and `GuardActivity.setContent` with `CompositionLocalProvider(LocalActivityResultRegistryOwner provides this, LocalOnBackPressedDispatcherOwner provides this)`; replaced `view.context as? Activity` in `Theme.kt` with a safe `tailrec fun Context.findActivity()` unwrap; reinforced `FLAG_ACTIVITY_NEW_TASK` inside `PermissionFlowDialog.launchIntentSafely` (files changed: `MainActivity.kt`, `GuardActivity.kt`, `Theme.kt`, `PermissionFlowDialog.kt`, `README.md`).
  - **Removed:** None.

---

## 9. Known Issues & Next Steps
- **V2 Scope Notes:**
  - AI Advice, Weekly Insights, and Intercept watch-intent evaluation still use `MockAiRepository` (ready to swap in Gemini/Claude behind `AiRepository`).
  - On some heavily customized OEM Android skins (e.g., MIUI/ColorOS), users may also need to lock Focus in Recents or allow "Display pop-up windows while running in the background" alongside standard `SYSTEM_ALERT_WINDOW` and Battery Optimization exemption.
  - Robolectric SDK 36 test execution requires network access to Maven Central when the local SDK jar is not cached; pure JVM unit tests (`SessionManagerTest`, `ExampleUnitTest`) run fully offline.

---

## 10. Manual Test Checklist
1. **Permissions Flow:**
   - Complete Onboarding -> verify `PermissionFlowDialog` opens automatically.
   - Grant Overlay -> return to app -> verify step auto-advances to Accessibility.
   - Tap Grant on Accessibility -> verify prominent disclosure (`"Focus only detects which app is open. It never reads your screen, messages or passwords."`) appears with **Agree / Not now** before System Settings opens.
   - Verify Android 13+ "Open App Info" restricted-settings helper is visible and opens App Info.
   - Deny Notifications twice -> verify explanation + "Open System Settings" button appears.
   - Try starting a session before required permissions are granted -> verify `PermissionFlowDialog` blocks start until granted.
2. **Adding 3+ Different Apps:**
   - Open `Settings > Monitored Apps` -> verify every installed launcher app loads with icon + name.
   - Search and toggle 3+ apps ON -> verify selected apps sort to the top, test `Select all` / `Clear all`, kill & reopen app -> verify selection persists.
   - Install/update an app, return to `AppPickerScreen` -> verify `ON_RESUME` refreshes the list.
3. **Pause Then Try Opening a Blocked App:**
   - Start a session (even with Strict Mode OFF and even after getting a 10m Intercept allowance).
   - Tap **Pause** -> verify Active Session shows `"On break"`, muted/amber ring, `"Resume"` button, and live break timer.
   - Open any monitored app from launcher, Recents, or a notification -> verify `GuardActivity` opens `BlockScreen` within ~1s showing `"You are on a break. Apps stay blocked until your session ends."` (never `InterceptScreen`).
4. **Resume:**
   - Tap **Resume** (or notification **Resume** action) -> verify countdown resumes from frozen seconds, break time stops incrementing, and `endTimeMillis` shifted cleanly.
5. **Timer End (Apps Unblocked):**
   - Let a 1-minute test session hit `00:00` (or confirm End / 5-second hold-to-end in Strict Mode) -> verify foreground notification stops, Session Summary shows real focus minutes + break time, and monitored apps open freely again.
6. **Kill the App During a Session:**
   - Start a session -> swipe Focus away from Recents -> verify foreground notification stays active, blocked apps still trigger `GuardActivity`, and reopening Focus lands back on `ActiveSessionScreen` with accurate elapsed/remaining time (and preserves Pause state if paused).
7. **Disable Accessibility Mid-Session:**
   - During an active session, go to Android Settings and turn OFF Focus Accessibility Service (or Overlay permission) -> verify a high-priority warning notification appears immediately and returning to Focus shows the `"Protection Turned Off"` safety-net dialog asking to re-enable.

---

## 11. Debugging
- **How a crash report is produced:**
  1. On the very first line of `FocusApp.onCreate()` (before `super.onCreate()` or any dependency initialization), Focus installs a global `Thread.setDefaultUncaughtExceptionHandler`.
  2. When an uncaught exception occurs anywhere in the main process, `CrashReporter.writeFatalCrash(...)` captures the timestamp, app version/code, Android release & API level, device manufacturer/model, thread name, and full exception stack trace.
  3. Non-fatal startup failures (such as corrupted SharedPreferences cleared by `SessionManager.restore()`, DataStore `IOException`/corruption fallbacks, Room seeding errors, or an exception skipping the initial Home permission dialog) are also recorded via `CrashReporter.logNonFatal(...)` instead of crashing the app.
  4. Immediately after writing the report on a fatal crash, `FocusApp` launches `CrashReportActivity` in a separate isolated `:crash` process (`android:process=":crash"`, `android:exported="false"`) and terminates the crashed main process.
  5. `CrashReportActivity` uses **only plain Android Views** (no Compose, ViewModel, Room, DataStore, or `Application` cast) so it can always render the scrollable monospace trace along with **Copy**, **Share**, and **Close** actions even if Compose or startup singletons failed.
- **Where crash reports are stored:**
  - Persisted on internal app storage at `context.filesDir/last_crash.txt` (for example `/data/user/0/com.aistudio.focus.kmpqzx/files/last_crash.txt`).
  - Whenever `filesDir/last_crash.txt` exists, **Settings > Last crash report** automatically appears so you can inspect, copy, or share the latest report later.

---

## 12. How to Continue (For Another AI or Developer)
1. **Always read this `README.md` completely first.**
2. Keep all user-facing strings in both `res/values/strings.xml` and `res/values-bn/strings.xml`.
3. To swap in a real LLM backend, implement `com.example.data.mock.AiRepository` without changing UI screens.
4. Always run unit tests (`gradle :app:testDebugUnitTest --tests com.example.SessionManagerTest --tests com.example.ExampleUnitTest`) and verify build (`./gradlew assembleDebug` or `compile_applet`) after changes, then append to Section 8 (**Changelog**).
