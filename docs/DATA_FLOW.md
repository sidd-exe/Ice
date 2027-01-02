# Follow a change through Ice

[Developer docs](README.md) / [Architecture](ARCHITECTURE.md) / Data flow

Commands and observations travel separately. A successful HTTP response tells you the request completed. To explain the value on a screen, trace the persisted rows, selected handle and active UI filter.

Contest screens use an index of start and end times to regroup only at boundaries, midnight, zone changes or data changes. Dashboard also tracks the 48-hour banner window. Only visible countdown rows need second-by-second updates.

## Cold start

```mermaid
sequenceDiagram
    participant App as IceApplication
    participant Cache as StartupCaches
    participant Prefs as DataStore
    participant Activity as MainActivity
    participant UI as IceAppShell
    App->>Cache: Initialize settings snapshot
    Cache->>Prefs: Collect settingsFlow
    Activity->>Cache: warmUpCaches() once per process
    Activity->>Cache: Is settingsSnapshotFlow still null?
    Prefs-->>Cache: UserSettings
    Cache-->>Activity: Saved theme and preferences
    Activity->>UI: Compose themed destinations
```

[StartupCaches](../app/src/main/java/com/savagetomato/ice/StartupCaches.kt) primes repository flows on the first activity launch so a background alarm can skip loading practice catalogs and dashboard history. The splash condition in [MainActivity](../app/src/main/java/com/savagetomato/ice/MainActivity.kt) waits for saved settings. If the first frame uses the wrong palette, inspect the settings snapshot before investigating networking.

## Updates and diagnostics

In the GitHub flavor, the activity-scoped [AppUpdatesViewModel](../app/src/github/java/com/savagetomato/ice/ui/settings/AppUpdatesViewModel.kt) reads private crash reports and update preferences independently of the splash condition. A fresh crash report takes priority over an automatic update sheet. Notification taps reopen the shared sheet. The last matching release snapshot allows the app to reconnect to unique download work and verified files after recreation, even when startup checks are disabled. Older settings and exports map Stable to Release and Alpha/Beta/RC to Pre-release.

## Dashboard refresh

```mermaid
sequenceDiagram
    participant Screen as Dashboard
    participant VM as DashboardViewModel
    participant Repo as IceRepository
    participant Web as Judge clients
    participant DB as Room
    Screen->>VM: refresh()
    VM->>Repo: syncAll(force = true)
    Repo->>Web: Fetch profiles, submissions and contests
    Web-->>Repo: Independent results
    Repo->>DB: Commit complete platform snapshots
    DB-->>Repo: Observed rows
    Repo-->>VM: dashboardDataFlow
    VM-->>Screen: Filtered screen state
```

1. [DashboardViewModel](../app/src/main/java/com/savagetomato/ice/ui/dashboard/DashboardViewModel.kt) invokes `syncAllAction(true)`. The function parameter allows tests to supply a fake sync.
2. [IceRepository.syncAll](../app/src/main/java/com/savagetomato/ice/data/repository/IceRepository.kt) runs Codeforces, AtCoder and contest tasks under supervision. A blank handle clears that platform's user snapshot. Each successful platform can commit even if another fails. The first recorded failure prevents advancing the overall freshness timestamp.
3. [SyncStore](../app/src/main/java/com/savagetomato/ice/data/local/SyncStore.kt) groups related writes. [dashboardDataForHandles](../app/src/main/java/com/savagetomato/ice/data/repository/DashboardDataForHandles.kt) matches cached data to configured handles. The ViewModel applies the platform filter and computes visible statistics.

AtCoder counts each problem once at its earliest accepted submission, including practice and upsolving. Missing difficulty does not exclude a solve. Dashboard derives the AtCoder count from all stored solves for the matching account, including those older than the heatmap. A contest-only cache bypasses the freshness check on the next permitted sync. The combined total adds both platform totals.

**Debugging example:** If only one platform is stale, compare its saved handle with `profiles.handle`, inspect that platform's request result, then check the selected filter. A successful refresh of the other platform doesn't establish that both completed.

## Other event paths

| Event | Follow the command | Observe the result |
| --- | --- | --- |
| Save a handle | [SettingsViewModel.saveModalHandle](../app/src/main/java/com/savagetomato/ice/ui/settings/SettingsViewModel.kt) → `saveAndValidateHandles` | Inspect the settings flow and matching platform profile separately. Test switching accounts when the new sync fails. |
| Select a palette | `setThemePalette` → repository → [SettingsDataStore](../app/src/main/java/com/savagetomato/ice/data/local/SettingsDataStore.kt) | [IceTheme](../app/src/main/java/com/savagetomato/ice/ui/theme/Theme.kt) resolves colors. Check dynamic color and dark mode before comparing palette tokens. |
| Start a practice day | [Training ViewModel](../app/src/main/java/com/savagetomato/ice/ui/practice/training/PracticeTrainingViewModel.kt) → `ensureTodayQueueGenerated` → `computeQueueResizePlan` | Compare the assigned date and existing verified rows before examining the [selector](PRACTICE_ENGINE.md). |
| Check an answer | `verifyQueueProblem` → `verifyProblemAgainstJudge` | Inspect verification and history separately. A judge lookup failure is different from a successful lookup without AC. |
| Bookmark a problem | `toggleBookmarkProblem` or `toggleBookmarkToRevisit` → [RevisitProblemDao](../app/src/main/java/com/savagetomato/ice/data/local/IceDaos.kt) | Look up `problemId` before applying status, topic and grouping rules. |
| Tap a bell | [Scheduler](NOTIFICATIONS.md) → durable reminder → scheduled work | Inspect the saved start, then the delivery window. A scheduled worker is not proof that a notification was posted. |
| Refresh a widget | Repository emission → [WidgetUpdates](WIDGETS.md) → installed Glance IDs | Check the provider and launcher instance independently from the activity lifecycle. |

[Network freshness](NETWORKING.md) · [Database invariants](DATABASE.md) · [Regression tests](TESTING.md)
