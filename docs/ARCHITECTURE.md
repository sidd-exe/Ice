# How Ice works

[Docs](README.md) / Development / Architecture

Ice has one Android [app module](../app/build.gradle.kts). Compose renders state; ViewModels handle events. Hilt wires the repository, local stores and background workers. The examples below follow data across those boundaries.

```mermaid
flowchart LR
    UI[Compose screen] -->|event| VM[ViewModel]
    VM -->|refresh| Repo[IceRepository]
    Repo -->|request| HTTP[Judge services]
    Repo -->|snapshot| Store[SyncStore]
    Store -->|transaction| DB[(Room)]
    DB -->|observed rows| Repo
    Repo -->|shared flows| VM
    Prefs[(DataStore)] -->|settings| VM
    VM -->|screen state| UI
    Work[Workers] --> Repo
    Widgets[Glance widgets] -->|Hilt entry point| Repo
    Training[PracticeTrainingViewModel] -->|queue and history DAOs| DB
    Repo -->|preferences| Prefs
```

## Construction and lifetimes

The [app update and diagnostics flow](DATA_FLOW.md#updates-and-diagnostics) belongs to the activity, so Settings and startup sheets observe the same state. WorkManager owns APK downloads across navigation and process changes. Neither release metadata nor private crash reports are stored in the judge database.

```mermaid
flowchart TD
    App[IceApplication] --> Graph[Hilt application graph]
    Graph --> Clients[Retrofit services and scraper]
    Graph --> Storage[Room and DataStore]
    Graph --> Scope[Application coroutine scope]
    Clients --> Repo[IceRepository]
    Storage --> Repo
    Scope --> Repo
    Repo --> VM[Screen ViewModels]
    Repo --> Workers[Hilt workers]
    Repo --> Entry[WidgetEntryPoint]
    VM --> UI[Compose destinations]
```

The arrows here show dependency provision. The first diagram shows calls and data. Start in [RepositoryModule](../app/src/main/java/com/savagetomato/ice/di/RepositoryModule.kt) to see the concrete inputs. [CoroutineModule](../app/src/main/java/com/savagetomato/ice/di/CoroutineModule.kt) provides an application scope with a `SupervisorJob` and `Dispatchers.IO`. Use a ViewModel's scope for screen operations, the application scope for process-wide observation, and WorkManager for scheduled work that must survive process death.

## Startup and navigation

[IceApplication](../app/src/main/java/com/savagetomato/ice/IceApplication.kt) sets up Hilt's worker factory and initializes the settings snapshot. [StartupCaches](../app/src/main/java/com/savagetomato/ice/StartupCaches.kt) collects settings immediately. The first activity launch starts dashboard, contest and catalog warmup once per process, so background alarms can skip those reads. [MainActivity](../app/src/main/java/com/savagetomato/ice/MainActivity.kt) holds the splash until settings are available so the first frame uses the saved theme.

[IceAppShell](../app/src/main/java/com/savagetomato/ice/ui/navigation/IceNavGraph.kt) owns four controllers above the animated tab content. Each reuses its attached graph and saves screen state. Collect flows inside destination lambdas so the graph doesn't capture a stale state snapshot.

| Tab | Destinations and state |
| --- | --- |
| Dashboard | Overview and platform insights |
| Practice | Practice or Problemset, Revisit, report and practice settings |
| Contests | Upcoming rounds and reminder actions |
| Settings | Accounts, appearance, notifications, practice preferences, sync, about and debug tools |

Switching tabs preserves the page. Selecting the current tab again returns to its root. Back pops the active stack, then returns to Dashboard from a secondary root. Keep notification and widget intents aligned with [Routes.kt](../app/src/main/java/com/savagetomato/ice/ui/navigation/Routes.kt).

## Follow a refresh

1. [IceRepository](../app/src/main/java/com/savagetomato/ice/data/repository/IceRepository.kt) coordinates requests and local data. The [network module](../app/src/main/java/com/savagetomato/ice/di/NetworkModule.kt) configures Retrofit, OkHttp's 20 MiB disk cache and English-language preferences. AtCoder contest discovery also parses HTML.
2. Fetch and validate before replacing cached rows. Treat a missing payload differently from a successful empty response. [SyncStore](../app/src/main/java/com/savagetomato/ice/data/local/SyncStore.kt) replaces a platform's profile, ratings, solves and attempts in one transaction. Catalog contests and problems use a separate transaction. There is no single transaction spanning both judges.
3. Room changes feed shared repository flows with replay. Keep expensive mapping off the UI thread. Clearing cache invalidates freshness timestamps before deleting cached rows, so interrupted clearing remains eligible for a refresh.
4. [Glance widgets](../app/src/main/java/com/savagetomato/ice/widget/) use a [Hilt entry point](../app/src/main/java/com/savagetomato/ice/di/WidgetEntryPoint.kt) outside the Compose screen lifecycle.

## Practice and Revisit

[PracticeQueueSelector](../app/src/main/java/com/savagetomato/ice/ui/practice/training/PracticeQueueSelector.kt) filters the cached catalog by platform, solve and attempt state, rating and topics. It accepts a random source for deterministic tests. [PracticeTrainingViewModel](../app/src/main/java/com/savagetomato/ice/ui/practice/training/PracticeTrainingViewModel.kt) coordinates refresh, judge checks and local history through the repository and DAOs.

Keep queue verification distinct from bookmark mastery. Revisit items can be moved back to review. [Problemset](../app/src/main/java/com/savagetomato/ice/ui/practice/problemset/) owns independent platform filters and synchronous input state; expensive search work can lag behind the displayed text, never the cursor.

## Reminders and recovery

```mermaid
flowchart TD
    Bell[Contest bell] --> Rows[(Room reminders)]
    Rows --> Scheduler[ContestNotificationScheduler]
    Scheduler --> WM[WorkManager]
    Scheduler -->|when allowed| Alarm[Exact alarm]
    Scheduler -->|bells and starts without exact access| Backup[Inexact idle alarm]
    Backup --> Check
    Alarm --> Check[ContestAlertDelivery]
    WM --> Check
    Check -->|eligible and timely| Notify[IceNotificationManager]
    Calendar[Digest and practice workers] --> Notify
```

The [scheduler and delivery code](../app/src/main/java/com/savagetomato/ice/notification/) distinguishes eligible 24-hour and 30-minute alerts, a daily digest, a bell lead-time countdown, a contest-start alert and a daily practice reminder. The 30-minute, bell and start paths can also use exact alarms. Delivery checks guard against duplicate and late work. Start alerts have a 30-minute grace window. Android renders both widget and notification countdowns. Contest Lab uses the shared notification builder and start scheduler.

Calendar work uses local dates and schedules its successor. Device boot and clock changes trigger reconciliation. [BackgroundWork](../app/src/main/java/com/savagetomato/ice/notification/BackgroundWork.kt) propagates cancellation and limits transient failures to three attempts per occurrence (I/O, database locks, HTTP 408, 429 and 5xx).

## Changing storage

[IceDatabase](../app/src/main/java/com/savagetomato/ice/data/local/IceDatabase.kt) uses schema v2. `MIGRATION_1_2` copies existing bells into `contest_reminders`, separate from the replaceable contest cache. Increment the schema version, register an explicit migration in [DatabaseModule](../app/src/main/java/com/savagetomato/ice/di/DatabaseModule.kt) and [test an upgrade](TESTING.md) before merging future schema changes.

Preferences use DataStore. The [export format](../app/src/main/java/com/savagetomato/ice/domain/model/SettingsBackup.kt) has its own schema version. A settings import is not a Room migration.

[Trace an operation](DATA_FLOW.md) · [Storage contracts](DATABASE.md) · [Navigation](NAVIGATION.md) · [Developer index](README.md)
