# Testing Ice

[Docs](README.md) / Development / Testing

## Start with the smallest useful check

After [setting up the SDK](SETUP.md), run `./gradlew compileDebugKotlin testDebugUnitTest` from the repository root. On Windows use `.\gradlew.bat compileDebugKotlin testDebugUnitTest`. Open `app/build/reports/tests/testDebugUnitTest/index.html` to see individual cases.

For a focused run while developing:

```sh
./gradlew :app:testDebugUnitTest --tests '*PracticeQueueSelectorTest'
```

| Change | Start with these [test classes](../app/src/test/java/com/savagetomato/ice/) | Check manually |
| --- | --- | --- |
| Queue or filters | `PracticeQueueSelectorTest`, `DecoupledProblemsetFiltersTest`, `RevisitGroupingTest` | Change platform, type a query, clear it and switch tabs. |
| Sync and persistence | `SyncStoreTest`, `BackgroundFailureTest`, `DashboardDataForHandlesTest` | Interrupt a refresh and reopen the previous profile. |
| Notifications | `NotificationDeliveryTest`, `NotificationScheduleTest`, `PracticeReminderLogicTest` | Deny permission, change time zone, then restore permission and set a future bell. |
| Contest Lab | `ContestLabTest`, `NotificationDeliveryTest` | Run both progress styles, reset mid-countdown twice, then confirm the real widget returns and no simulated start alert appears. |
| Contest boundaries | `ContestBoundariesTest` | Check that Next Up skips rounds already underway and AtCoder profile totals count each problem once across contests and practice. |
| Dashboard and widgets | `DashboardViewModelTest`, `PlatformInsightsCalculatorTest`, `WidgetHeatmapTest` | Compare a platform card and widget after syncing. |
| Preferences and themes | `SettingsBackupTest`, `SpotlightPaletteTest` | Export, change palette, restore and relaunch. |
| Updates and diagnostics | `UpdateTest`, `SettingsBackupTest` | On signed builds, switch Release/Pre-release, expand notes, skip a version, interrupt Wi-Fi, cancel, retry, deny notifications and verify progress in-app. Tap a completion notification after process death, deny then allow installer access. Check that a crash sheet takes priority; inspect, dismiss, copy and delete a report and verify the GitHub draft without submitting. |

For new tests, use a fixed date, explicit time zone and seeded random source where relevant. Test the observable outcome, including empty and failure cases. Avoid live judge requests and real user data.

## Android-specific checks

Robolectric runs Android behavior on the JVM. It doesn't reproduce Doze, launcher behavior or manufacturer-specific notification restrictions.

Android quality runs lint and unit-test coverage only. Its hosted emulator job has been removed; passing CI does not establish device compatibility. Connected tests and manual device checks remain available below.

- **Device tests:** On an Android 16+ test device, check `adb devices`, then run `./gradlew connectedDebugAndroidTest`. The [migration test](../app/src/androidTest/java/com/savagetomato/ice/ContestReminderMigrationTest.kt) checks that an existing bell survives both upgrade and deletion of cached contests.
- **Lint and coverage:** `./gradlew --continue -PiceCoverage=true lintDebug createDebugUnitTestCoverageReport` generates reports under `app/build/reports/`. Review uncovered behavior rather than relying on a percentage alone.
- **Notification diagnostics:** `adb logcat -s IceNotifications IceBackground` shows delivery and retry decisions. Remove private data before sharing. Seven taps on the version card under **Settings → About ice** open debug tools. A simulated countdown tests presentation, not real scheduling.

## Before distributing an update

- [ ] On a test device, upgrade the previous signed APK in place. Check the version, saved preferences, bookmarks and bells.
- [ ] Open with and without connectivity. Switch between both platforms, navigate into a detail page and return after changing tabs.
- [ ] In **Settings → Debug**, check notification health, run **Background notification** and lock the phone. Check the countdown and start alert, then reset the tests. See [notification diagnostics](NOTIFICATIONS.md).
- [ ] Verify a solve and check reminders with the app backgrounded, including the fallback without exact-alarm access.
- [ ] Check light/dark mode, larger text, reduced motion and TalkBack labels for changed controls.

Record device model, Android version, variant and what you actually tested. See [CI reports](CI_CD.md) for where the runner uploads results.
