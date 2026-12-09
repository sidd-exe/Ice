# AGENTS.md — Canonical Engineering Guide for Ice

> **Repository:** `ice` (`com.savagetomato.ice`) — `v0.0.1-alpha` (`versionCode = 1`)  
> **Scope:** Authoritative architectural reference, conventions, and non-negotiable guardrails for AI coding agents and engineers working inside this repository.

---

## 1. Tech Stack, Tooling & Verification Commands

| Layer | Technology / Contract |
| :--- | :--- |
| **Language & JVM** | Kotlin `2.2.10` (JVM target `11`) |
| **Build System** | Android Gradle Plugin `9.5.3` (`compileSdk = 37`, `minSdk = 36`, `targetSdk = 37`) |
| **UI & Styling** | Jetpack Compose (BOM `2026.02.01`), **Material 3 Expressive**, `androidx.graphics.shapes` `1.0.1`, `dev.chrisbanes.haze` `1.5.1` |
| **Navigation** | `androidx.navigation:navigation-compose` `2.9.0` (Per-Tab `NavHostController` architecture) |
| **Persistence** | Room `2.7.1` (KSP `2.3.13`, `JournalMode.WRITE_AHEAD_LOGGING`), DataStore Preferences `1.1.7` |
| **Networking** | Retrofit `2.11.0`, OkHttp `4.12.0` (with 20 MB disk HTTP `Cache`), `kotlinx-serialization-json` `1.8.1`, Jsoup `1.19.1` |
| **Background Work** | WorkManager `2.10.1` + Foreground `LiveContestService` + `ContestNotificationScheduler` |
| **Splash / Browser** | `androidx.core:core-splashscreen` `1.0.1`, Chrome Custom Tabs (`androidx.browser` `1.8.0`) |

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
  - `IceApplication.kt` — Instantiates `AppContainer` and runs `container.warmUpCaches()` on launch.
  - `MainActivity.kt` — Configures edge-to-edge UI, SplashScreen DataStore wait condition (`settingsSnapshotFlow`), `IceMotionConfig`, `IceHaptics`, deep-link intent parsing (`EXTRA_NAV_DESTINATION`), and hosts `IceAppShell`.
- **`di/`**
  - `AppContainer.kt` — Manual DI container (NO Hilt/Dagger): `appScope`, 20 MB OkHttp disk `Cache`, `CodeforcesEnglishInterceptor` client, `EnglishHeaderInterceptor` client, Retrofit services, WAL-enabled `IceDatabase`, `SettingsDataStore`, eagerly cached `settingsSnapshotFlow`, `ContestNotificationScheduler`, and `IceRepository`.
- **`data/local/`**
  - `IceDatabase.kt` — `@Database(version = 1)` containing 11 entities: `ProfileEntity`, `RatingPointEntity`, `SolvedProblemEntity`, `ContestEntity`, `ProblemDifficultyEntity`, `CatalogContestEntity`, `CatalogProblemEntity`, `AttemptedProblemEntity`, `PracticeQueueEntity`, `PracticeHistoryEntity`, `RevisitProblemEntity`.
  - `Entities.kt`, `IceDaos.kt` — Room entities, indices, and `@Transaction` DAOs.
  - `SettingsDataStore.kt` — Preferences DataStore backing `UserSettings`, Contest Ladder category cursors JSON, backup restore, and language cache versioning (`CURRENT_PROBLEMSET_LANG_VERSION`).
- **`data/preferences/`**
  - `IcePreferencesContracts.kt` — Typed contracts for `PracticeSourceMode`, `ParticipatedContestPolicy`, `PartiallySolvedContestPolicy`, `ContestLadderCategory`, `ContestCategoryCursor`, `PracticeGeneratorPreferences`, `RevisitPreferences`, `PracticeReminderPreferences`, `MotionHapticsPreferences`, and `IcePreferenceKeys`.
- **`data/remote/`**
  - `CodeforcesApi.kt`, `CodeforcesDtos.kt` — Codeforces API service & DTOs.
  - `AtCoderApi.kt`, `AtCoderDtos.kt`, `KenkooooApi.kt` — AtCoder user history & Kenkoooo problems/submissions APIs.
  - `AtCoderContestScraper.kt` — Jsoup scraper for upcoming AtCoder contests & handle existence checks.
  - `LanguageInterceptors.kt` — `CodeforcesEnglishInterceptor` (`lang=en` query + `Accept-Language`) and `EnglishHeaderInterceptor`.
- **`data/repository/`**
  - `IceRepository.kt` — Single source of truth coordinating Room, DataStore, and remote APIs. Shares `settingsFlow`, `dashboardDataFlow`, `upcomingContestsFlow`, and `observePracticeContests(platform)` via hot `shareIn(..., replay = 1)` flows on `Dispatchers.Default`.
- **`domain/`**
  - `domain/model/` — `Platform.kt` (including all 12 `ThemePalette` values), `Contest.kt`, `PracticeModels.kt`, `UserSettings.kt`, `UserStats.kt`, `SettingsBackup.kt`, `AppLinks.kt`.
  - `domain/practice/ContestProgressionResolver.kt` — Deterministic sequential **Contest Ladder** engine evaluating category order, direction, live participation, out-of-contest solve hiding, and partially solved contest policies.
- **`notification/` & `notifications/`**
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
  - `DashboardScreen.kt`, `DashboardViewModel.kt`, `ActivityHeatmap.kt`, `RatingProgressionChart.kt`, `RatingHeatmap.kt`, `SolvedBreakdownChart.kt`, `PlatformInsightsScreen.kt`, `PlatformInsightsViewModel.kt`.
- **`ui/practice/`**
  - `PracticeScreen.kt` (`PracticeTabHost`), `PracticeViewModel.kt`, `PracticeUiState.kt`.
  - `problemset/` — `ProblemsetFilterModels.kt` (decoupled `DecoupledProblemsetFilters`), `ProblemsetSearchBar.kt` (synchronous `TextFieldValue` input).
  - `components/` — `PracticeTopBar.kt` (Headline + `SwapHoriz` button), `PracticeFilterSheet.kt`, `PracticeListView.kt`, `PracticeTableView.kt`, `ProblemPreviewSheet.kt`, `PracticeCommon.kt`.
  - `training/` — `PracticeModeContent.kt`, `PracticeTrainingViewModel.kt`, `PracticeQueueSelector.kt` (includes `ALL_CF_TAGS` and `resolveQueueVerifications`), `ContestLadderSetupSheet.kt`, `PracticeSettingsScreen.kt`, `PracticeReportScreen.kt`.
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
   - **Practice:** `practice/root` → `practice/report` / `practice/settings`
   - **Contests:** `contests/root`
   - **Settings:** `settings/root` → `settings/accounts`, `settings/appearance`, `settings/notifications`, `settings/practice_contests`, `settings/practice_generator`, `settings/data_sync`, `settings/about`, `settings/debug`

### Startup, Caching & Background Concurrency
- **Zero-Flash Cold Start:** `MainActivity` installs `SplashScreen` with `setKeepOnScreenCondition { container.settingsSnapshotFlow.value == null }`, eliminating theme/palette flicker on Frame 1.
- **Eager Cache Warmup:** `IceApplication.onCreate()` triggers `container.warmUpCaches()`, priming `dashboardDataFlow`, `upcomingContestsFlow`, and pre-parsing cached Codeforces/AtCoder practice catalogs into `IceRepository.practiceContestsFlowCache`.
- **Shared Hot Flows:** `IceRepository` shares `settingsFlow`, `dashboardDataFlow`, `upcomingContestsFlow`, and `observePracticeContests(platform)` using `.flowOn(Dispatchers.Default).shareIn(appScope, SharingStarted.WhileSubscribed(..., Long.MAX_VALUE), replay = 1)`.
- **Pre-Grouped Catalogs:** `PracticeTrainingViewModel` computes `problems.groupBy { it.contestId }`, `solvedIds`, and `participatedContestIds` inside `ladderCatalogBundleFlow` (never inside per-spinner/UI `combine` blocks).
- **Network Disk Cache & Room WAL:** `AppContainer` enables a 20 MB OkHttp `Cache` (`ice_http_cache`) and `RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING`.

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

## 5. Practice Engine, Contest Ladder & Problemset Rules

### Practice Mode (`PracticeModeContent` & `PracticeTrainingViewModel`)
- **Unified Practice UI:** Source selection (`Contest Ladder` | `Smart Mix`) lives **exclusively in `PracticeSettingsScreen`**—never add a mode pill switcher above the Practice queue. Do not reintroduce `"Random Roll"` or `"Random Unsolved"` labels.
- **`Contest Ladder` (`CONTEST_ORDER`):**
  - Powered by `ContestProgressionResolver.resolveActiveContest(...)`.
  - Loads **100% of qualifying problems** from the single active contest in sequence (`A, B, C...`) — **ignore `questionCount` and never spill over into multiple contests**.
  - `PracticeSettingsScreen` hides `"Number of Questions"` (`1–10`) whenever `Contest Ladder` is selected.
  - Exposes three orthogonal conditions:
    1. `ParticipatedContestPolicy`: `SKIP_CONTEST` (`Skip Contest`) | `UNSOLVED_ONLY` (`Upsolve Remaining`, default) | `SHOW_ALL` (`Show All`)
    2. `hideSolvedInContestLadder`: Boolean toggle (default `true`) excluding problems already solved out-of-contest
    3. `PartiallySolvedContestPolicy`: `UNSOLVED_ONLY` (`Remaining Unsolved`, default) | `SKIP_CONTEST` (`Skip Contest`)
  - Fully completed contests automatically advance to the next eligible contest in the category cursor.
  - Top bar shows `ContestContextRibbon` directly **above** `DailyGoalBentoHeader` (`X / M solved in contest`, segmented pills for `<= 8` items or smooth `LinearProgressIndicator` for `> 8` items, sculptural `RoundedPolygon` clover `Next` tile).
- **`Smart Mix` (`RANDOM_UNSOLVED`):** Uses `PracticeQueueSelector.selectQueueProblems(...)` (`1–10` problems, `Both`/`CF`/`AC`, difficulty auto-scale or manual `RangeSlider`, `skipAttempted`, CF include/exclude tags from `ALL_CF_TAGS`, clover `Shuffle` tile).
- **Pull-to-Refresh & Full Verification (`PracticeTrainingViewModel.refreshPractice()`):**
  - Pull-to-refresh on Practice mode syncs user data/ratings/submissions (`syncAll(force = true)`) + CF/AC catalogs in parallel, checks **Smart Mix queue**, **active Contest Ladder items**, and **Revisit Deck** items via `PracticeQueueSelector.resolveQueueVerifications(...)` + live judge submissions, records newly solved items into `PracticeHistoryEntity`, and tops up an empty `Smart Mix` queue.

### Problemset Mode (`PracticeViewModel` & `ProblemsetSearchBar`)
- **Synchronous Search Text State:** Search fields MUST update local `TextFieldValue` synchronously (`ProblemsetSearchBar`) so IME composition and cursor position never jump back to offset `0`.
- **Search Clear on Exit:** Collapse and clear search both when switching `Problemset` → `Practice` and when navigating away from the Practice tab (`DisposableEffect`).
- **Decoupled `C` | `A` Filters:** `DecoupledProblemsetFilters` isolates Codeforces (`CfCategory` + full **37-tag `ALL_CF_TAGS` catalog unioned with cached tags** + inline tag search) from AtCoder (`AcCategory`, no CF tag leakage).

---

## 6. Force-English Network Interceptors & Database Reset

- **Language Enforcement (`data/remote/LanguageInterceptors.kt`):**
  - `CodeforcesEnglishInterceptor` appends `lang=en` and `Accept-Language: en-US,en;q=0.9` to every Codeforces request.
  - `EnglishHeaderInterceptor` sets `Accept-Language` on AtCoder & Kenkoooo requests; web URLs append `?lang=en`, and `chooseEnglishAtCoderTitle` prefers ASCII/English names when CJK titles appear.
  - `SettingsDataStore.CURRENT_PROBLEMSET_LANG_VERSION = 1` triggers one-time automatic catalog refresh on upgrades from pre-English caches.
- **Room Database (`v1` Alpha Policy):**
  - `IceDatabase` is cleanly reset at `version = 1`.
  - `AppContainer` registers both `.fallbackToDestructiveMigration(dropAllTables = true)` and `.fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)`.
  - Post-alpha schema changes MUST increment `@Database(version = ...)`, add an explicit `Migration(old, new)`, and test the migration.

---

## 7. 6-Tier Notification System & Debug Tools

| Tier | Channel ID | Trigger / Worker | Behavior |
| :--- | :--- | :--- | :--- |
| **1. 24h Eligible Alert** | `ice_eligible_reminders` | `EligibleContestReminderWorker` (`TYPE_24H`) | Alerts 24h before rating-eligible contests |
| **2. Daily Digest** | `ice_daily_digest` | `DailyDigestWorker` | `InboxStyle` morning summary of today's eligible contests |
| **3. 30m Eligible Alert** | `ice_eligible_reminders` | `EligibleContestReminderWorker` (`TYPE_30M`) | Alerts 30m before rating-eligible contests |
| **4. Live Countdown** | `ice_live_countdown_v3` | `LiveCountdownStartWorker` → `LiveContestService` | Persistent live progress foreground service (Android 16+ `ProgressStyle`) |
| **5. Contest Started** | `ice_contest_started` | `ContestStartedWorker` | High-priority alert at `T = 0` opening contest page |
| **6. Daily Practice Reminder** | `ice_practice_reminders` | `PracticeReminderWorker` | Respects configured time & ISO weekdays (`1..7`), smart-skips if daily target is complete, deep-links to `Practice` tab |

- **Debug Tools Easter Egg:** Hidden from top-level Settings. Tap the **Version** card in **About ice** (`AboutSubScreen.kt`) **7 consecutive times** to navigate to `settings/debug` (`DebugSubScreen`) for simulated Live Contest Notification testing.

---

## 8. Unit Tests Overview

Run all tests via `./gradlew compileDebugKotlin testDebugUnitTest`:
- `ContestProgressionResolverTest` — Category sorting, direction, `ParticipatedContestPolicy`, `PartiallySolvedContestPolicy`, full-contest display ignoring `questionCount`, and `hideSolvedProblems` toggle.
- `PracticeQueueSelectorTest` — Tag/difficulty/scope filtering, auto-scale around rating, question count caps, and `resolveQueueVerifications` across Smart Mix, Contest Ladder, and Revisit Deck.
- `DecoupledProblemsetFiltersTest` — Independent CF vs AC filter isolation and full 37-tag catalog verification.
- `DashboardViewModelTest` — Platform filter transitions (`All | C | A`) across tab pause/resume cycles.
- `PlatformInsightsCalculatorTest` — Timeframe windows (`1W`–`All`), percentiles, consistency streaks, and tag insights.
- `PracticeReminderLogicTest` — Type 6 smart-skip logic & weekday scheduling.
- `CodeforcesEnglishInterceptorTest` — Verifies `lang=en` injection and `Accept-Language` header.
- `SettingsBackupTest` & `SpotlightPaletteTest` — Settings backup JSON round-trip (including 12 palettes) and Spotlight color generation.
