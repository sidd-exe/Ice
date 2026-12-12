# AGENTS.md — Canonical Engineering Guide for Ice

> **Repository:** `ice` (`com.savagetomato.ice`) — [current build and version](app/build.gradle.kts) · [release history](CHANGELOG.md)
> **Scope:** Authoritative architectural reference, conventions, and non-negotiable guardrails for AI coding agents and engineers working inside this repository.

---

## 1. Tech Stack, Tooling & Verification Commands

Use the [version catalog](gradle/libs.versions.toml) for dependency versions and [build guide](docs/BUILDING.md) for SDK setup. Avoid duplicating release and dependency numbers in documentation.

| Layer | Technology / Contract |
| :--- | :--- |
| **Language & JVM** | Kotlin, Gradle daemon JDK 25, Java target 11 |
| **Build System** | Android Gradle Plugin (`compileSdk = 37`, `minSdk = 36`, `targetSdk = 37`) |
| **UI & Styling** | Jetpack Compose, **Material 3 Expressive**, AndroidX Graphics Shapes, Haze, Glance |
| **Navigation** | Navigation Compose (per-tab `NavHostController` architecture) |
| **Persistence** | Room (KSP, `JournalMode.WRITE_AHEAD_LOGGING`), DataStore Preferences |
| **Networking** | Retrofit, OkHttp (20 MiB disk HTTP `Cache`), Kotlinx Serialization JSON, Jsoup |
| **Background Work** | WorkManager + optional exact alarms + `ContestNotificationScheduler` |
| **Splash / Browser** | AndroidX SplashScreen and Browser Custom Tabs |

### Verification Rule (Mandatory After Every Code Edit)
Never build or package an APK unless explicitly requested. Verify every change strictly with:

```bash
./gradlew compileDebugKotlin testDebugUnitTest
```

On Windows PowerShell when running Gradle from CLI with Android Studio's embedded JDK:

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Android Studio\jbr"
.\gradlew.bat compileDebugKotlin testDebugUnitTest
```

---

## 2. Package & File Map (`com.savagetomato.ice`)

- **Application & Entry**
  - `IceApplication.kt` — Hilt application, WorkManager worker factory, startup cache warmup and notification reconciliation.
  - `MainActivity.kt` — Configures edge-to-edge UI, SplashScreen DataStore wait condition (`settingsSnapshotFlow`), `IceMotionConfig`, `IceHaptics`, deep-link intent parsing (`EXTRA_NAV_DESTINATION`), and hosts `IceAppShell`.
- **`di/`**
  - `di/` — Focused Hilt modules for networking, Room, settings, coroutines, and the repository. `WidgetEntryPoint` exposes the dependencies used by Glance. `StartupCaches.kt` lives alongside `IceApplication.kt`.
- **`data/local/`**
  - `IceDatabase.kt` — Room database v2; `MIGRATION_1_2` creates `contest_reminders` and imports existing bells without resetting other data.
  - `Entities.kt`, `IceDaos.kt` — Room entities, indices, and `@Transaction` DAOs.
  - `SettingsDataStore.kt` — Preferences DataStore backing `UserSettings`, backup restore and catalog language versioning. `SyncStore.kt` groups local writes into transactions.
- **`data/preferences/`**
  - `IcePreferencesContracts.kt` — Typed contracts for practice generation, Revisit, practice reminders, motion, haptics and preference keys.
- **`data/remote/`**
  - `CodeforcesApi.kt`, `CodeforcesDtos.kt` — Codeforces API service & DTOs.
  - `AtCoderApi.kt`, `AtCoderDtos.kt`, `KenkooooApi.kt` — AtCoder user history & Kenkoooo problems/submissions APIs.
  - `AtCoderContestScraper.kt` — Jsoup scraper for upcoming AtCoder contests & handle existence checks.
  - `LanguageInterceptors.kt` — `CodeforcesEnglishInterceptor` (`lang=en` query + `Accept-Language`) and `EnglishHeaderInterceptor`.
- **`data/repository/`**
  - `IceRepository.kt` — Single source of truth coordinating Room, DataStore, and remote APIs. Shares `settingsFlow`, `dashboardDataFlow`, `upcomingContestsFlow`, and `observePracticeContests(platform)` via hot `shareIn(..., replay = 1)` flows on `Dispatchers.Default`.
- **`domain/`**
  - `domain/model/` — `Platform.kt` (including all 12 `ThemePalette` values), `Contest.kt`, `PracticeModels.kt`, `UserSettings.kt`, `UserStats.kt`, `SettingsBackup.kt`, `AppLinks.kt`.
- **`widget/`** — Glance widgets for upcoming contests, ratings and activity.
- **`notification/`**
  - `IceNotificationManager.kt`, `ContestNotificationScheduler.kt`, `DailyDigestWorker.kt` (Type 1/2/3/4/5), `PracticeReminderWorker.kt` (Type 6), `LiveContestService.kt`, `NotificationActionReceiver.kt`.
  - `AutoSyncWorker.kt` & `AutoSyncScheduler` — Periodic background sync under optional Wi-Fi constraints.
- **`ui/theme/` & `ui/haptics/`**
  - `Color.kt`, `Theme.kt`, `Shape.kt`, `Type.kt` — All 12 Material 3 Expressive palettes (`Glacial Ice` default) + dynamic color fallback.
  - `IceMotion.kt` — Expressive spatial springs (`fastSpatial`, `defaultSpatial`, `slowSpatial`), non-overshooting effects springs (`fastEffects`, `defaultEffects`, `slowEffects`), system `ANIMATOR_DURATION_SCALE` observer, and `Modifier.expressivePress`.
  - `IceHaptics.kt` — `LocalIceHaptics` powered by `Vibrator` / `VibrationEffect.Composition` primitives scaled by `HapticIntensity` (`Subtle`, `Standard`, `Crisp`) with `View.performHapticFeedback` fallback.
- **`ui/components/` & `ui/navigation/`**
  - `ExpressiveShapes.kt` (`ExpressivePullToRefreshBox`, morphing `RoundedPolygon` loader, `ExpressivePagerIndicator`), `IceModalBottomSheet.kt`, `SettingsComponents.kt` (`ConnectedButtonGroup`, `SettingsNavRow`, `SettingsToggleRow`, `ExpressiveSwitch`), `AppHelpers.kt`.
  - `Routes.kt` (`IceRoutes`), `IceNavGraph.kt` (`IceAppShell`, 4 per-tab `NavHostController` backstacks).
- **`ui/dashboard/`**
  - `DashboardScreen.kt`, `DashboardViewModel.kt`, `ActivityHeatmap.kt`, `RatingProgressionChart.kt`, `RatingHeatmap.kt`, `PlatformInsightsScreen.kt`, `PlatformInsightsViewModel.kt`.
- **`ui/practice/`**
  - `PracticeScreen.kt` (`PracticeTabHost`), `PracticeViewModel.kt`, `PracticeUiState.kt`.
  - `problemset/` — `ProblemsetFilterModels.kt` (decoupled `DecoupledProblemsetFilters`), `ProblemsetSearchBar.kt` (synchronous `TextFieldValue` input).
  - `components/` — `PracticeTopBar.kt` (Headline + `SwapHoriz` button), `PracticeFilterSheet.kt`, `PracticeListView.kt`, `PracticeTableView.kt`, `ProblemPreviewSheet.kt`, `PracticeCommon.kt`.
  - `training/` — `PracticeModeContent.kt`, `PracticeTrainingViewModel.kt`, `PracticeQueueSelector.kt`, `PracticeSettingsScreen.kt`, `PracticeReportScreen.kt`.
  - `revisit/` — Saved problem review, mastery, grouping and filters.
- **`ui/contests/`**
  - `ContestsScreen.kt`, `ContestsViewModel.kt`, `SpotlightPalette.kt`.
- **`ui/settings/`**
  - `SettingsScreen.kt` (`SettingsTabHost`), `SettingsViewModel.kt`, `AboutSubScreen.kt` (with 7-tap Debug Version easter egg).

---

## 3. Architecture & Per-Tab Navigation Backstack

### App-Wide 4-Tab Independent `NavHostController` Architecture
Never revert navigation back to a single flat `NavHost` with `saveState = false`. `IceAppShell` (`ui/navigation/IceNavGraph.kt`) isolates each bottom tab into its own persistent navigation graph:

1. **Tab Controllers (`IceAppShell` level):** Four `rememberNavController()` instances (`dashboardNavController`, `practiceNavController`, `contestsNavController`, `settingsNavController`) live above `AnimatedContent` alongside `rememberSaveableStateHolder()`.
2. **Graph Reuse Invariant (Critical):** Inside child tab hosts (`PracticeTabHost`, `SettingsTabHost`) or root graphs (`dashboardGraph`, `contestsGraph`), ALWAYS reuse an already-attached graph via:
   ```kotlin
   val graph = remember(navController) {
       runCatching { navController.graph }.getOrElse {
           navController.createGraph(startDestination = ...) { ... }
       }
   }
   ```
   Re-running `createGraph` on tab re-entry would replace `navController.graph` and wipe inner backstack entries.
3. **Reactive State Inside `composable` Lambdas:** Collect `StateFlow`s (`collectAsStateWithLifecycle()`) *inside* each `composable(route) { ... }` body—never capture transient snapshot `uiState` values inside `createGraph { ... }`.
4. **Back Button & Tab Re-Tap Rules:**
   - Only the active tab's `NavHostController` has `enableOnBackPressed(true)`.
   - When at a secondary tab's root route (`!canPopActiveTab && selectedTab != IceDestination.Dashboard`), system Back returns to `Dashboard`.
   - Tapping the already-selected bottom bar tab calls `popBackStack(destination.rootRoute, inclusive = false)` to jump cleanly back to that tab's root.
   - Switching tabs preserves both the origin and destination tabs' backstacks, ViewModels, and scroll positions.
5. **Routes Breakdown (`IceRoutes`):**
   - **Dashboard:** `dashboard/root` → `dashboard/insights/{platform}`
   - **Practice:** `practice/root` → `practice/revisit` / `practice/report` / `practice/settings`
   - **Contests:** `contests/root`
   - **Settings:** `settings/root` → `settings/accounts`, `settings/appearance`, `settings/notifications`, `settings/practice_contests`, `settings/practice_generator`, `settings/data_sync`, `settings/about`, `settings/debug`

### Startup, Caching & Background Concurrency
- **Zero-Flash Cold Start:** `MainActivity` keeps the splash on screen until `StartupCaches.settingsSnapshotFlow` contains settings, preventing theme flicker on startup.
- **Eager Cache Warmup:** `IceApplication.onCreate()` triggers `StartupCaches.warmUpCaches()`, priming `dashboardDataFlow`, `upcomingContestsFlow`, and cached practice catalogs.
- **Shared Hot Flows:** `IceRepository` shares `settingsFlow`, `dashboardDataFlow`, `upcomingContestsFlow`, and `observePracticeContests(platform)` using `.flowOn(Dispatchers.Default).shareIn(appScope, SharingStarted.WhileSubscribed(..., Long.MAX_VALUE), replay = 1)`.
- **Catalogs:** Keep expensive catalog grouping and filtering out of composition and per-control UI updates.
- **Network Disk Cache & Room WAL:** The Hilt network and storage modules configure the shared 20 MB OkHttp cache and Room WAL.

---

## 4. Strict Material 3 Expressive Guardrails

Agents MUST satisfy all of the following rules on every UI change:

1. **Connected Button Groups Only:** Always use Material 3 Expressive `ConnectedButtonGroup` (`SettingsComponents.kt`) or compact `Surface(onClick = ...)` pill groups wrapped with `CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified)`. **NEVER** use deprecated `SegmentedButton` or `SingleChoiceSegmentedButtonRow`.
2. **Corner Radius Clamp & Non-Bouncy Springs:** Every animated `Dp` used in `RoundedCornerShape` (e.g., `animateDpAsState`) MUST use `Spring.DampingRatioNoBouncy` (or `IceMotion.fastEffects` / `defaultEffects`) and `.coerceAtLeast(0.dp)` to prevent `Corner size in Px can't be negative` crashes.
3. **Morphing Polygon Normalization:** Every `androidx.graphics.shapes.RoundedPolygon` (clovers, bursts, stars, circles) MUST call `.normalized()` before morphing via `Morph`.
4. **Bottom Sheets (`IceModalBottomSheet`):** Always use `IceModalBottomSheet` instead of raw `ModalBottomSheet` so expanded sheets morph top corners smoothly from `28.dp` to `0.dp` with status-bar clearance.
5. **Header & Navigation Bar Discipline:** Keep the **Dashboard** header and **Practice** top bar natural/non-blurred; preserve the frosted `Haze` blurred bottom `NavigationBar` cleanly.
6. **Non-Intercepting Touch Effects:** Use `MutableInteractionSource` + `collectIsPressedAsState()` (`Modifier.expressivePress`) on clickable controls—never intercept taps with custom `pointerInput` / `detectTapGestures` around clickable buttons.
7. **Motion & Haptics:** Respect `LocalIceMotionConfig` (`isReducedMotion` / `AnimationFeel`) and trigger `LocalIceHaptics` (`tick`, `click`, `longPress`, `pullThreshold`, `confirm`, `reject`) for state changes.
8. **Themes (`12` Palettes):** `Glacial Ice` is the first palette and fresh-install default (`dynamicColor = false`). Every palette in `Color.kt` provides full light and dark `ColorScheme` tokens + 3 swatch colors and must survive JSON backup/restore in `SettingsBackup`.

---

## 5. Practice Engine, Revisit & Problemset Rules

### Practice Mode (`PracticeModeContent` & `PracticeTrainingViewModel`)
- **Unified Practice UI:** Keep generation controls in `PracticeSettingsScreen`. Never add a mode pill switcher above the queue or reintroduce `"Random Roll"` or `"Random Unsolved"` labels. Contest Ladder was removed in `0.0.3-alpha`; legacy preference keys are not active features.
- **Smart Mix:** Use `PracticeQueueSelector.selectQueueProblems(...)` (1–10 problems, Both/CF/AC, difficulty auto-scale or manual range, skip attempted, include/exclude tags, Shuffle tile).
- **Pull-to-Refresh & Full Verification (`PracticeTrainingViewModel.refreshPractice()`):**
  - Refresh profiles, submissions and catalogs. Check the queue and Revisit items against judge data, record newly solved items in practice history and replenish an empty queue. Keep verification distinct from reversible Revisit mastery.

### Problemset Mode (`PracticeViewModel` & `ProblemsetSearchBar`)
- **Synchronous Search Text State:** Search fields MUST update local `TextFieldValue` synchronously (`ProblemsetSearchBar`) so IME composition and cursor position never jump back to offset `0`.
- **Search Clear on Exit:** Collapse and clear search both when switching `Problemset` → `Practice` and when navigating away from the Practice tab (`DisposableEffect`).
- **Decoupled `C` | `A` Filters:** `DecoupledProblemsetFilters` isolates Codeforces categories, `ALL_CODEFORCES_TAGS`, cached tags and inline tag search from AtCoder categories.

---

## 6. Force-English Network Interceptors & Database Reset

- **Language Enforcement (`data/remote/LanguageInterceptors.kt`):**
  - `CodeforcesEnglishInterceptor` appends `lang=en` and `Accept-Language: en-US,en;q=0.9` to every Codeforces request.
  - `EnglishHeaderInterceptor` sets `Accept-Language` on AtCoder & Kenkoooo requests; web URLs append `?lang=en`, and `chooseEnglishAtCoderTitle` prefers ASCII/English names when CJK titles appear.
  - `SettingsDataStore.CURRENT_PROBLEMSET_LANG_VERSION = 1` triggers one-time automatic catalog refresh on upgrades from pre-English caches.
- **Room Database:** Increment `@Database(version = ...)`, register an explicit migration in the Hilt storage module, and test the migration.

---

## 7. 6-Tier Notification System & Debug Tools

| Tier | Channel ID | Trigger / Worker | Behavior |
| :--- | :--- | :--- | :--- |
| **1. 24h Eligible Alert** | `ice_eligible_reminders` | `EligibleContestReminderWorker` (`TYPE_24H`) | Alerts 24h before rating-eligible contests |
| **2. Daily Digest** | `ice_daily_digest` | `DailyDigestWorker` | `InboxStyle` morning summary of today's eligible contests |
| **3. 30m Eligible Alert** | `ice_eligible_reminders` | `EligibleContestReminderWorker` (`TYPE_30M`) | Alerts 30m before rating-eligible contests |
| **4. Live Countdown** | `ice_live_countdown_v3` | Bell lead time via WorkManager and optional exact alarm | Android-managed chronometer or plain lead-time reminder |
| **5. Contest Started** | `ice_contest_started` | WorkManager and optional exact alarm | High-priority alert opening the contest page, with a 30-minute grace window for late work |
| **6. Daily Practice Reminder** | `ice_practice_reminders` | `PracticeReminderWorker` | Respects configured time & ISO weekdays (`1..7`), smart-skips if daily target is complete, deep-links to `Practice` tab |

- **Debug Tools Easter Egg:** Hidden from top-level Settings. Tap the **Version** card in **About ice** (`AboutSubScreen.kt`) **7 consecutive times** to navigate to `settings/debug` (`DebugSubScreen`) for simulated Live Contest Notification testing.

---

## 8. Unit Tests Overview

Run all tests via `./gradlew compileDebugKotlin testDebugUnitTest`:
- `SyncStoreTest`, `NotificationDeliveryTest`, `NotificationScheduleTest` — Transaction integrity, delivery and scheduling. See [Testing](docs/TESTING.md) for device migration tests.
- `PracticeQueueSelectorTest` — Tag/difficulty/scope filtering, auto-scale around rating, question count caps and verification. `RevisitGroupingTest` and `RevisitJudgeAndGroupingTest` cover the review deck.
- `DecoupledProblemsetFiltersTest` — Independent CF vs AC filter isolation and full 37-tag catalog verification.
- `DashboardViewModelTest` — Platform filter transitions (`All | C | A`) across tab pause/resume cycles.
- `PlatformInsightsCalculatorTest` — Timeframe windows (`1W`–`All`), percentiles, consistency streaks, and tag insights.
- `PracticeReminderLogicTest` — Type 6 smart-skip logic & weekday scheduling.
- `CodeforcesEnglishInterceptorTest` — Verifies `lang=en` injection and `Accept-Language` header.
- `SettingsBackupTest` & `SpotlightPaletteTest` — Settings backup JSON round-trip (including 12 palettes) and Spotlight color generation.
