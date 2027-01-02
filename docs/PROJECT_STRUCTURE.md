# Where to make a change

[Developer docs](README.md) / Project map

Ice has one [Android application module](../app/). Production Kotlin starts in [`com.savagetomato.ice`](../app/src/main/java/com/savagetomato/ice/). Start with the event you're changing, then follow its state owner and storage boundary.

| Task | Entry point | Follow through to |
| --- | --- | --- |
| Check releases and handle downloads | [AppUpdatesSubScreen](../app/src/github/java/com/savagetomato/ice/ui/settings/AppUpdatesSubScreen.kt) | [ViewModel](../app/src/github/java/com/savagetomato/ice/ui/settings/AppUpdatesViewModel.kt), [release filtering, worker and alerts](../app/src/github/java/com/savagetomato/ice/update/) |
| Review a crash | [DiagnosticsSubScreen](../app/src/main/java/com/savagetomato/ice/ui/settings/DiagnosticsSubScreen.kt) | [Private crash storage](../app/src/main/java/com/savagetomato/ice/diagnostics/CrashReports.kt), [GitHub issue form](../.github/ISSUE_TEMPLATE/crash_report.yml) |
| Change startup or handle an incoming intent | [MainActivity](../app/src/main/java/com/savagetomato/ice/MainActivity.kt) | [StartupCaches](../app/src/main/java/com/savagetomato/ice/StartupCaches.kt), [tab shell](../app/src/main/java/com/savagetomato/ice/ui/navigation/IceNavGraph.kt) |
| Adjust rating or activity calculations | [DashboardViewModel](../app/src/main/java/com/savagetomato/ice/ui/dashboard/DashboardViewModel.kt) | [Handle matching](../app/src/main/java/com/savagetomato/ice/data/repository/DashboardDataForHandles.kt), [platform insights](../app/src/main/java/com/savagetomato/ice/ui/dashboard/PlatformInsightsViewModel.kt) |
| Change suggested problems | [PracticeQueueSelector](../app/src/main/java/com/savagetomato/ice/ui/practice/training/PracticeQueueSelector.kt) | [Training ViewModel](../app/src/main/java/com/savagetomato/ice/ui/practice/training/PracticeTrainingViewModel.kt), [practice engine](PRACTICE_ENGINE.md) |
| Change search or review grouping | [Problemset filters](../app/src/main/java/com/savagetomato/ice/ui/practice/problemset/ProblemsetFilterModels.kt) or [RevisitGrouping](../app/src/main/java/com/savagetomato/ice/ui/practice/revisit/RevisitGrouping.kt) | [PracticeViewModel](../app/src/main/java/com/savagetomato/ice/ui/practice/PracticeViewModel.kt), [Revisit UI](../app/src/main/java/com/savagetomato/ice/ui/practice/revisit/) |
| Test a simulated contest | [Debug screen](../app/src/main/java/com/savagetomato/ice/ui/settings/DebugSubScreen.kt) | [Test state and reset](../app/src/main/java/com/savagetomato/ice/ui/settings/DebugViewModel.kt), [Contest Lab](NOTIFICATIONS.md#contest-lab) |
| Adjust eligibility or reminders | [Contest model](../app/src/main/java/com/savagetomato/ice/domain/model/Contest.kt) | [ContestsViewModel](../app/src/main/java/com/savagetomato/ice/ui/contests/ContestsViewModel.kt), [delivery rules](NOTIFICATIONS.md) |
| Add an endpoint | [Remote services and DTOs](../app/src/main/java/com/savagetomato/ice/data/remote/) | [NetworkModule](../app/src/main/java/com/savagetomato/ice/di/NetworkModule.kt), [IceRepository](../app/src/main/java/com/savagetomato/ice/data/repository/IceRepository.kt) |
| Add a table | [Entities](../app/src/main/java/com/savagetomato/ice/data/local/Entities.kt) | [DAOs](../app/src/main/java/com/savagetomato/ice/data/local/IceDaos.kt), [migration procedure](DATABASE.md#change-the-schema) |
| Add a preference | [UserSettings](../app/src/main/java/com/savagetomato/ice/domain/model/UserSettings.kt) | [SettingsDataStore](../app/src/main/java/com/savagetomato/ice/data/local/SettingsDataStore.kt), [SettingsViewModel](../app/src/main/java/com/savagetomato/ice/ui/settings/SettingsViewModel.kt), [export schema](../app/src/main/java/com/savagetomato/ice/domain/model/SettingsBackup.kt) |
| Add a palette or control | [Theme](../app/src/main/java/com/savagetomato/ice/ui/theme/) or [components](../app/src/main/java/com/savagetomato/ice/ui/components/) | [Design system](DESIGN_SYSTEM.md), [appearance settings](../app/src/main/java/com/savagetomato/ice/ui/settings/AppearanceSubScreen.kt) |
| Add a launcher widget | [IceWidget](../app/src/main/java/com/savagetomato/ice/widget/IceWidget.kt) | [Provider resources](../app/src/main/res/xml/), [registration and updates](WIDGETS.md) |

## Outside the Kotlin package

- [Manifest](../app/src/main/AndroidManifest.xml): Android entry points, receivers, permissions and application configuration. Check it when code compiles but Android never invokes a component.
- [Resources](../app/src/main/res/): launcher graphics, XML provider metadata, strings and backup rules.
- [JVM tests](../app/src/test/java/com/savagetomato/ice/) and [device tests](../app/src/androidTest/java/com/savagetomato/ice/): choose the smallest suite that exercises the boundary you changed.
- [GitHub workflows](../.github/workflows/) and [scripts](../.github/scripts/): build checks, artifact summaries, quality runs and release preparation.

[Setup](SETUP.md) · [Trace a refresh](DATA_FLOW.md) · [Review checklist](../CONTRIBUTING.md)
