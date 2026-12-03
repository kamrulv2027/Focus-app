# Focus — AI Study Discipline (V1)

## 1. Project Overview & Goal
**Focus** is an Android study-discipline application built with Kotlin, Jetpack Compose, and Material 3 using a dark **"Liquid Glass"** visual aesthetic.  
The goal of V1 is to deliver the complete user interface, real local countdown session timer, local persistence (Room + DataStore), weekly focus/distraction analytics, bilingual support (English & Bengali), Dark/Light/Auto theming, and a clean `MockAiRepository` abstraction so real AI APIs (Gemini/Claude) and system-level app interception (Accessibility Service / Overlay) can be integrated in later versions without breaking the UI layer.

---

## 2. Tech Stack & Versions
- **Language:** Kotlin (`2.4.21`)
- **UI Framework:** Jetpack Compose (BOM `2024.09.00`) + Material 3
- **Build System:** Gradle (`9.3.1`) / Android Gradle Plugin (`9.1.1`) / KSP (`2.3.14`)
- **SDK Configuration:** `compileSdk = 36` (minor 1), `minSdk = 24` (Blur/RenderEffect enabled on Android 12+ / API 31+, translucent glass fallback on API 24–30; note: project target baseline in spec is min SDK 26+ / target SDK 34+, template configured at `minSdk 24` / `targetSdk 36` for toolchain compatibility)
- **Local Persistence:** Room (`2.7.0`) + Preferences DataStore (`1.1.7`)
- **Navigation:** Navigation Compose (`2.8.9`)
- **Typography:** Bundled static Google Fonts (`Inter` and `Noto Sans Bengali`) in `app/src/main/res/font/`
- **Architecture:** Single-Activity (`MainActivity`), MVVM (`ViewModel` + `StateFlow`), Repository Pattern

---

## 3. Folder / File Structure
```text
/README.md                                                      # Living project guide & changelog (Rule 0)
/gradlew                                                        # Gradle wrapper script for CI/GitHub Actions
/build.gradle.kts                                               # Root Gradle plugins configuration
/settings.gradle.kts                                            # Project name ("Focus") & module includes
/gradle/libs.versions.toml                                      # Centralized dependency version catalog
/app/build.gradle.kts                                           # App module config, Compose, Room, DataStore, Navigation
/app/src/main/AndroidManifest.xml                               # App manifest, launcher icon, theme, MainActivity
/app/src/main/res/font/inter.ttf                                # Bundled Inter font
/app/src/main/res/font/noto_sans_bengali.ttf                    # Bundled Noto Sans Bengali font
/app/src/main/res/values/strings.xml                            # Default English (EN) localized strings
/app/src/main/res/values-bn/strings.xml                         # Bengali (বাংলা) localized strings
/app/src/main/res/values/themes.xml                             # Android window theme
/app/src/main/res/drawable/ic_focus_logo.xml                    # Custom Focus brand mark vector
/app/src/main/res/drawable/ic_launcher_background.xml           # Adaptive icon dark teal gradient background
/app/src/main/res/drawable/ic_launcher_foreground.xml           # Adaptive icon Focus foreground vector
/app/src/main/java/com/example/MainActivity.kt                  # Single-activity entry point with edge-to-edge & locale wrapper
/app/src/main/java/com/example/ui/theme/Color.kt                # Dark & Light Liquid Glass color palettes
/app/src/main/java/com/example/ui/theme/Type.kt                 # Inter + Noto Sans Bengali Material 3 typography
/app/src/main/java/com/example/ui/theme/Theme.kt                # FocusTheme (Dark / Light / Auto) & glass surface tokens
/app/src/main/java/com/example/ui/components/GlassCard.kt       # Translucent Liquid Glass card (RenderEffect blur on API 31+ & fallback)
/app/src/main/java/com/example/ui/components/GlassButton.kt     # Primary mint glow pill, danger End pill, and glass action rows
/app/src/main/java/com/example/ui/components/FocusTopBar.kt     # Reusable top brand bar with Focus logo + optional trailing controls
/app/src/main/java/com/example/ui/components/TimerRing.kt       # Animated circular countdown ring with glowing thumb
/app/src/main/java/com/example/ui/components/BarChart.kt        # Custom Canvas grouped weekly Focus vs. Wasted bar chart
/app/src/main/java/com/example/ui/components/BottomNavBar.kt    # Floating Liquid Glass bottom navigation bar (3 items)
/app/src/main/java/com/example/ui/components/YouTubeInterceptArtwork.kt # Tilted glowing YouTube card + optional padlock artwork
/app/src/main/java/com/example/data/local/FocusSessionEntity.kt # Room entity for completed study sessions
/app/src/main/java/com/example/data/local/FocusSessionDao.kt    # Room DAO returning reactive Flow queries
/app/src/main/java/com/example/data/local/FocusDatabase.kt      # Room database singleton with initial weekly seed data
/app/src/main/java/com/example/data/local/UserPreferencesDataStore.kt # DataStore preferences (language, theme, strict mode, apps, subjects, onboarding, streak)
/app/src/main/java/com/example/data/mock/MockAiRepository.kt    # AI repository interface + MockAiRepository implementation
/app/src/main/java/com/example/data/repository/FocusRepository.kt # Unified repository combining Room, DataStore, and Mock AI
/app/src/main/java/com/example/navigation/NavRoutes.kt          # Screen route constants & bottom bar visibility helpers
/app/src/main/java/com/example/ui/viewmodel/FocusViewModel.kt   # Shared MVVM ViewModel with real countdown timer & UI state
/app/src/main/java/com/example/ui/screens/OnboardingScreen.kt   # First-launch welcome screen with aurora wave Canvas & CTA
/app/src/main/java/com/example/ui/screens/HomeScreen.kt         # Home dashboard + hidden long-press debug menu on greeting
/app/src/main/java/com/example/ui/screens/StartSessionSheet.kt  # Modal bottom sheet for subject & duration selection
/app/src/main/java/com/example/ui/screens/ActiveSessionScreen.kt # Live MM:SS countdown, music/dim toggles, End button
/app/src/main/java/com/example/ui/screens/InterceptScreen.kt   # App-intercept overlay with 10s Think breathing timer
/app/src/main/java/com/example/ui/screens/BlockScreen.kt        # Distraction block screen with motivational quote
/app/src/main/java/com/example/ui/screens/SessionSummaryScreen.kt # Post-session summary with Mock AI advice
/app/src/main/java/com/example/ui/screens/ReportScreen.kt       # Weekly Focus vs. Wasted Canvas chart & 3 AI insights
/app/src/main/java/com/example/ui/screens/SettingsScreen.kt     # Language (EN/BN), Monitored Apps, Strict Mode, AI Source, Theme
/app/src/main/java/com/example/util/TimeFormatters.kt           # Time-of-day greeting helper and duration formatters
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
  - Danger: `#FF5A4F` ("End" pill button)
  - Warning / Streak Flame: `#FF9F1C`
  - Text Primary (Dark): `#F3F4F6` | Text Muted (Dark): `#9AA7A5`
  - Text Primary (Light): `#081D1A` | Text Muted (Light): `#4F6B66`
- **Typography:** `Inter` (English) & `Noto Sans Bengali` (Bengali) bundled locally in `res/font/`. Bold large headings (`28sp`–`38sp`) and tabular `44sp` timer numerals.
- **Spacing & Motion:** `8.dp` grid (`16.dp`–`20.dp` screen horizontal padding, `12.dp`–`16.dp` card gaps). Subtle `200ms`–`350ms` fade/scale transitions and smooth `animateFloatAsState` timer ring.

---

## 5. Screen List & Status
| # | Screen | Status | Notes |
|---|--------|--------|-------|
| 1 | Onboarding / Welcome | `done` | Shown only on first launch (`hasCompletedOnboarding` in DataStore) |
| 2 | Home | `done` | Live today total, 4h goal progress, Start Focus sheet trigger, Distraction & Streak cards, long-press greeting debug menu |
| 3 | Start Focus Session (Bottom Sheet) | `done` | Subject dropdown (Physics, Math, Chemistry, + Add new), Duration chips (30m, 1h, 2h, Custom), Start CTA |
| 4 | Active Session | `done` | Real working `MM:SS` countdown, animated `TimerRing`, ambient music & dim toggles, red End button |
| 5 | Intercept Overlay | `mock` | Functional UI + `MockAiRepository` intent check + real 10s breathing timer; awaits Accessibility Service in V2 |
| 6 | Block Screen | `done` | Locked YouTube hero graphic, motivational quote, Back to study CTA |
| 7 | Session Summary | `done` | Focus Time, Distraction count, `MockAiRepository` advice card, Done saves to Room & returns Home |
| 8 | Report | `done` | Custom Canvas Sun–Sat grouped bar chart (`This Week` / `Last Week`), 3 `MockAiRepository` insight cards |
| 9 | Settings | `done` | Instant EN/BN Language switch, Monitored Apps toggles, Strict Mode switch, AI Source selector, Auto/Light/Dark Theme |

---

## 6. Navigation Map
- **Floating Bottom Navigation Bar (3 tabs: Home, Report, Settings):** Visible **only** on `home`, `report`, and `settings`. Hidden on `onboarding`, `active_session`, `intercept`, `block`, and `session_summary`.
- **Flow:**
  - App Launch -> `onboarding` (if first launch) -> `home`
  - `home` -> **Start Focus** opens `StartSessionSheet` -> **Start** navigates to `active_session`
  - `active_session` -> **End** navigates to `session_summary` -> **Done** pops back to `home`
  - `home` (long-press greeting debug menu) OR `active_session` (`•••` debug menu) -> `intercept` or `block`
  - `intercept`:
    - **For study** -> evaluates query via `MockAiRepository` -> returns to study or navigates to `block`
    - **Go back** -> pops back
    - **Think 10s** -> runs 10-second breathing countdown, then allows returning to study

---

## 7. Mock Data & Where It Lives
- **`MockAiRepository.kt`** (`app/src/main/java/com/example/data/mock/MockAiRepository.kt`):
  - `AiRepository` interface + `MockAiRepository` returning localized/canned session advice, 3 weekly AI insights, block quotes, and study-intent evaluation for the Intercept screen.
- **`FocusDatabase.kt`** (`app/src/main/java/com/example/data/local/FocusDatabase.kt`):
  - Seeds realistic Sun–Sat focus vs. wasted minutes for **This Week** and **Last Week** on first database creation so the Home dashboard (`2h 30m` / `63%`, `12 times` distraction, `5 days` streak) and Report chart match the reference design immediately while updating live as new sessions are completed.

---

## 8. Changelog
- **2026-12-03 — Session 1 (Initial V1 Build):**
  - **Added:** Complete V1 "Focus" app: `README.md`, custom Focus brand vector & adaptive launcher icon PNGs, bundled `Inter` & `Noto Sans Bengali` fonts, complete EN & BN `strings.xml`, Dark/Light/Auto Liquid Glass theme, `GlassCard`/`GlassButton`/`TimerRing`/`WeeklyBarChart`/`FloatingGlassBottomNavBar`/`YouTubeInterceptArtwork`, Room (`FocusDatabase`, `FocusSessionDao`, `FocusSessionEntity`), DataStore (`UserPreferencesDataStore`), `MockAiRepository`, `FocusRepository`, `FocusViewModel`, and all 9 screens wired with Navigation Compose.
  - **Changed:** Configured `applicationId` (`com.aistudio.focus.kmpqzx`), `settings.gradle.kts` (`Focus`), `metadata.json` (`Focus`), and enabled DataStore & Navigation Compose in `app/build.gradle.kts`.
  - **Removed:** Default template `.webp` launcher icons (replaced by custom Focus PNG/adaptive icons) and unused Firebase/Retrofit dependencies in V1.

---

## 9. Known Issues & Next Steps
- **V1 Intentional Scope Limits:**
  - System-level app detection (`AccessibilityService`, `UsageStatsManager`) and `SYSTEM_ALERT_WINDOW` overlay permissions are **not** implemented yet (planned for V2).
  - AI Advice, Insights, and Intercept intent verification use `MockAiRepository` (canned/rule-based responses).
- **Next Steps for V2:**
  1. Replace `MockAiRepository` implementation with real Gemini / Claude API client behind the existing `AiRepository` interface.
  2. Add Android `AccessibilityService` + foreground usage monitor to trigger `InterceptScreen` / `BlockScreen` automatically when monitored apps launch during an active session.
  3. Add foreground service + notification channel for background timer persistence when the screen is off.

---

## 10. How to Continue (For Another AI or Developer)
1. **Always read this `README.md` completely first.**
2. Check Section 3 for exact file paths and Section 7 for mock vs. real boundaries.
3. Keep all user-facing strings in both `res/values/strings.xml` and `res/values-bn/strings.xml`.
4. To swap in a real LLM backend, implement `com.example.data.mock.AiRepository` without changing any Composable signatures.
5. After making any changes, verify the build (`./gradlew assembleDebug` or `gradle assembleDebug`) and append a dated entry to Section 8 (**Changelog**).
