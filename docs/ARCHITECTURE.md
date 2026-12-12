# Architecture & Engineering Deep Dive

This document explains how **Ice** is structured under the hood—covering its **Unidirectional Data Flow (UDF)** layers, **per-tab multi-backstack navigation**, **startup & RAM caching pipeline**, **Smart Mix and Revisit**, and **6-tier notification engine**.

---

## 1. Layered UDF Architecture

Ice uses [Hilt modules](../app/src/main/java/com/savagetomato/ice/di/) to build the dependency graph, paired with immutable `StateFlow` ViewModels and Room + DataStore as the single source of truth.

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

1. **Splash-Synchronized Settings (`MainActivity` + `StartupCaches`):**
   - `StartupCaches.settingsSnapshotFlow` eagerly loads DataStore preferences via `SharingStarted.Eagerly`.
   - `SplashScreen.setKeepOnScreenCondition { container.settingsSnapshotFlow.value == null }` waits (~5–15 ms) so Frame 1 immediately draws with the user's persisted theme palette, dark mode, blur setting, and handles.
2. **Application Background Warmup (`IceApplication`):**
   - `container.warmUpCaches()` runs in `appScope` on startup, pre-populating `dashboardDataFlow`, `upcomingContestsFlow`, and pre-parsing cached Codeforces/AtCoder practice catalogs into memory before the user taps **Practice** or **Problemset**.
3. **Hot Replaying Repository Flows (`IceRepository`):**
   - `settingsFlow`, `dashboardDataFlow`, `upcomingContestsFlow`, and `observePracticeContests(platform)` are backed by `shareIn(appScope, SharingStarted.WhileSubscribed(..., replayExpirationMillis = Long.MAX_VALUE), replay = 1)` on `Dispatchers.Default`.
4. **Heavy Computation Off-Main:**
   - Room operates in `WRITE_AHEAD_LOGGING` mode alongside a **20 MB OkHttp HTTP disk cache**.
   - `PlatformInsightsViewModel` and `ContestsViewModel` run analytics and rating-range projections on `Dispatchers.Default`.

---

## 4. Smart Mix and Revisit

- Smart Mix creates the daily practice queue from the cached catalog using platform, difficulty, and topic preferences.
- Practice refresh syncs profiles, catalog data and submissions, verifies queued and bookmarked problems, then fills an empty daily queue. Accepted completions go into practice history.
- Problemset and Practice share the Room Revisit collection. The Revisit page organizes saved questions using local contest metadata and stores its view preferences separately in DataStore.
- The Practice and Problemset toggle survives relaunch. A reminder temporarily opens Practice while preserving that preference.

---

## 5. 6-Tier Notification Pipeline

Scheduled by [`ContestNotificationScheduler`](../app/src/main/java/com/savagetomato/ice/notification/ContestNotificationScheduler.kt) and dispatched via [`IceNotificationManager`](../app/src/main/java/com/savagetomato/ice/notification/IceNotificationManager.kt):

1. **Type 1 (`ice_eligible_reminders`):** WorkManager 24-hour alert for rating-eligible contests.
2. **Type 2 (`ice_daily_digest`):** Daily `InboxStyle` morning digest summarizing that day's eligible contests.
3. **Type 3 (`ice_eligible_reminders`):** 30-minute pre-contest alert.
4. **Type 4 (`ice_live_countdown_v3`):** The bell schedules a lead-time reminder. Android renders the countdown chronometer and expires the notification at the start. The existing foreground-service simulation is available in Debug.
5. **Type 5 (`ice_contest_started`):** High-priority alert when a belled contest goes live (`T = 0`).
6. **Type 6 (`ice_practice_reminders`):** Configurable daily reminder on selected ISO weekdays (`1..7`); smart-skips if the day's practice target is already solved and deep-links straight into **Practice**.

The 30-minute, bell, and start alerts also use `AlarmManager` when Android grants exact-alarm access. Both paths share delivery checks and deduplication. WorkManager is persistent but may run late; expired pre-contest alerts are skipped and start alerts have a 30-minute grace window.

Room stores bells in `contest_reminders`, separately from the contest cache. The v1-to-v2 migration imports existing bells. Sync refreshes their metadata when the contest is still present. Daily digest and practice work schedule the next local calendar occurrence; time and time-zone changes trigger reconciliation.

Hilt provides application-scoped dependencies. Compose and WorkManager use Hilt's ViewModel and worker factories; Glance calls `WidgetEntryPoint`. The practice reminder worker receives the queue and history DAOs from `DatabaseModule`.

## 6. Failure recovery

`SyncStore` commits a platform's profile, rating history, solves, and attempts together. Catalog contests and problems also update in a single Room transaction. Failed requests and missing payloads must not be passed off as empty histories. Cache clearing invalidates DataStore timestamps before deleting Room cache rows, so an interruption leaves the cache eligible for refresh.

Background workers allow up to three attempts per occurrence for I/O failures, temporary database locks, HTTP 408/429, and server errors. Permission and channel blocks are logged without recording delivery. Calendar workers wait for WorkManager to persist their successor before finishing. Inspect `IceNotifications` and `IceBackground` in logcat.

Robolectric tests exercise Room rollback, bell persistence, and notification delivery on simulated Android API 36. Device testing is still needed for Doze timing and manufacturer-specific restrictions.
