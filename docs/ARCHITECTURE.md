# Architecture & Engineering Deep Dive

This document explains how **Ice** is structured under the hood—covering its **Unidirectional Data Flow (UDF)** layers, **per-tab multi-backstack navigation**, **startup & RAM caching pipeline**, **Contest Ladder progression resolver**, and **6-tier notification engine**.

---

## 1. Layered UDF Architecture

Ice avoids heavy DI frameworks (Hilt/Dagger) in favor of an explicit, compile-time safe manual dependency graph in [`AppContainer`](../app/src/main/java/com/savagetomato/ice/di/AppContainer.kt) paired with immutable `StateFlow` ViewModels and Room + DataStore as the single source of truth.

```mermaid
flowchart TD
    UI["Jetpack Compose UI (Screens & Routes)"] -->|"Discrete User Events"| VM["ViewModels (StateFlow UI State + SharedFlow Feedback)"]
    VM -->|"Commands"| REPO["IceRepository & Domain Resolvers"]
    REPO -->|"Live Hot Flows (shareIn replay=1)"| VM
    REPO <-->|"SQLite WAL"| DB["Room IceDatabase (11 Entities)"]
    REPO <-->|"Typed Flows"| DS["DataStore Preferences"]
    REPO -->|"OkHttp + Disk Cache + lang=en Interceptors"| NET["Codeforces API / AtCoder / Kenkoooo / Jsoup"]
    WORK["WorkManager & LiveContestService"] --> REPO
```

---

## 2. App-Wide Per-Tab Navigation Backstack

Every bottom navigation destination (**Dashboard**, **Practice**, **Contests**, **Settings**) owns its own dedicated `NavHostController` managed by `IceAppShell` in [`IceNavGraph.kt`](../app/src/main/java/com/savagetomato/ice/ui/navigation/IceNavGraph.kt).

```mermaid
flowchart LR
    SHELL["IceAppShell + Frosted Haze NavigationBar"]
    SHELL --> T1["Dashboard NavHost"]
    SHELL --> T2["Practice NavHost"]
    SHELL --> T3["Contests NavHost"]
    SHELL --> T4["Settings NavHost"]

    T1 --> D1["dashboard/root"]
    D1 --> D2["dashboard/insights/{platform}"]

    T2 --> P1["practice/root (Practice | Problemset)"]
    P1 --> P2["practice/report"]
    P1 --> P3["practice/settings"]

    T3 --> C1["contests/root"]

    T4 --> S1["settings/root"]
    S1 --> S2["accounts / appearance / notifications / practice_contests / data_sync / about"]
    S2 --> S3["practice_generator / debug (7-tap)"]
```

### Key Behaviors
- **Preserved State Across Tabs:** Switching tabs wraps each tab inside `SaveableStateHolder.SaveableStateProvider` while keeping all 4 `NavHostController`s and their Activity/Graph ViewModels alive above `AnimatedContent`. Returning to a tab resumes cleanly at its last sub-page and scroll offset.
- **Graph Preservation Guarantee:** Each tab reuses `runCatching { navController.graph }.getOrElse { navController.createGraph(...) }` so tab re-attachment never resets an existing backstack.
- **Predictable Back & Tab Re-Tap:**
  - `enableOnBackPressed` is activated exclusively for the currently selected tab.
  - System **Back** pops inner pages inside the active tab; from any secondary tab's root, pressing **Back** returns to **Dashboard**.
  - Re-tapping an already selected bottom bar item pops back to that tab's root destination.

---

## 3. Caching & Fast Cold-Start Pipeline

Ice eliminates blank loading flashes and main-thread jank through four coordinated layers:

1. **Splash-Synchronized Settings (`MainActivity` + `AppContainer`):**
   - `AppContainer.settingsSnapshotFlow` eagerly loads DataStore preferences via `SharingStarted.Eagerly`.
   - `SplashScreen.setKeepOnScreenCondition { container.settingsSnapshotFlow.value == null }` waits (~5–15 ms) so Frame 1 immediately draws with the user's persisted theme palette, dark mode, blur setting, and handles.
2. **Application Background Warmup (`IceApplication`):**
   - `container.warmUpCaches()` runs in `appScope` on startup, pre-populating `dashboardDataFlow`, `upcomingContestsFlow`, and pre-parsing cached Codeforces/AtCoder practice catalogs into memory before the user taps **Practice** or **Problemset**.
3. **Hot Replaying Repository Flows (`IceRepository`):**
   - `settingsFlow`, `dashboardDataFlow`, `upcomingContestsFlow`, and `observePracticeContests(platform)` are backed by `shareIn(appScope, SharingStarted.WhileSubscribed(..., replayExpirationMillis = Long.MAX_VALUE), replay = 1)` on `Dispatchers.Default`.
4. **Heavy Computation Off-Main:**
   - Room operates in `WRITE_AHEAD_LOGGING` mode alongside a **20 MB OkHttp HTTP disk cache**.
   - `PracticeTrainingViewModel` pre-groups the 15,000+ catalog problems inside `ladderCatalogBundleFlow` (`Dispatchers.Default`) rather than re-grouping on UI clicks.
   - `PlatformInsightsViewModel` and `ContestsViewModel` run analytics and rating-range projections on `Dispatchers.Default`.

---

## 4. Contest Ladder & Verification Engine

In **Contest Ladder** mode, [`ContestProgressionResolver`](../app/src/main/java/com/savagetomato/ice/domain/practice/ContestProgressionResolver.kt) walks contests in chronological or reverse-chronological order from the user's per-category cursor (`Div. 1–4`, `Educational`, `Global`, `ABC`, `ARC`, `AGC`, `AHC`):

```mermaid
flowchart TD
    C["Candidate Contest in Category"] -->|"0 problems or 100% solved"| NEXT["Advance to Next Contest"]
    C -->|"User Participated Live?"| P{"ParticipatedContestPolicy"}
    P -->|SKIP_CONTEST| NEXT
    P -->|UNSOLVED_ONLY| F1["Show Unsolved Problems in Contest"]
    P -->|SHOW_ALL| F2["Show All Contest Problems"]
    C -->|"Not Participated Live"| PS{"Solved >= 1 problem?"}
    PS -->|Yes & SKIP_CONTEST| NEXT
    PS -->|"Otherwise"| HS{"hideSolvedInContestLadder?"}
    HS -->|ON| F1
    HS -->|OFF| F2
```

- **Full-Contest Scope:** Always serves **all** qualifying problems of the active contest (`questionCount` only applies to **Smart Mix**).
- **Pull-to-Refresh & Auto-Verify:** Refreshing Practice fetches fresh judge submissions + profiles + catalogs in parallel, then evaluates all pending **Smart Mix**, **Contest Ladder**, and **Revisit Deck** items via `PracticeQueueSelector.resolveQueueVerifications(...)`, logging verified completions into `PracticeHistoryEntity`.

---

## 5. 6-Tier Notification Pipeline

Scheduled by [`ContestNotificationScheduler`](../app/src/main/java/com/savagetomato/ice/notification/ContestNotificationScheduler.kt) and dispatched via [`IceNotificationManager`](../app/src/main/java/com/savagetomato/ice/notification/IceNotificationManager.kt):

1. **Type 1 (`ice_eligible_reminders`):** WorkManager 24-hour alert for rating-eligible contests.
2. **Type 2 (`ice_daily_digest`):** Daily `InboxStyle` morning digest summarizing that day's eligible contests.
3. **Type 3 (`ice_eligible_reminders`):** WorkManager 30-minute pre-contest alert.
4. **Type 4 (`ice_live_countdown_v3`):** `LiveCountdownStartWorker` launches `LiveContestService` foreground countdown notification (supporting Android 16+ `Notification.ProgressStyle` Live Updates).
5. **Type 5 (`ice_contest_started`):** High-priority alert when a belled contest goes live (`T = 0`).
6. **Type 6 (`ice_practice_reminders`):** Configurable daily reminder on selected ISO weekdays (`1..7`); smart-skips if the day's practice target is already solved and deep-links straight into **Practice**.
