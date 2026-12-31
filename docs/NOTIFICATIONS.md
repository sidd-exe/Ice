# Notification scheduling and delivery

[Developer docs](README.md) / Background work

Separate three questions when debugging an alert: **was it requested, was it still valid when work ran, and did Android display it?** A scheduled request can legitimately produce no notification.

## App updates

[UpdateNotifications](../app/src/main/java/com/savagetomato/ice/update/UpdateNotifications.kt) uses `ice_app_updates` for available, downloading, verifying, ready and failed states. Progress is silent and cancellable. A tap opens the update sheet, never an unattended install. If permission or the channel is disabled, progress and recovery actions remain in **Settings → App updates**. This flow runs independently of contest and practice schedules.

## Six scheduled alert types

| Alert | Policy at delivery | Android channel |
| --- | --- | --- |
| Eligible, day ahead | Unbelled eligible contest with 22–24 hours remaining | `ice_eligible_reminders` |
| Daily contest digest | Local daily occurrence, today's eligible contests | `ice_daily_digest` |
| Eligible, half hour | Unbelled eligible contest with 1–1800 seconds remaining | `ice_eligible_reminders` |
| Bell lead time | Saved reminder, matching lead, at least one second remaining and within the configured lead | `ice_live_countdown_v3` |
| Contest started | Saved reminder, start alerts enabled, from start through 30 minutes after | `ice_contest_started` |
| Daily practice | Configured local time and weekdays, unless the daily goal is complete | `ice_practice_reminders` |

The two eligibility alerts share a channel. Disabling it in Android affects both. A bell replaces eligibility alerts for that contest. Turning off live presentation can still leave a plain lead-time reminder.

## Follow a bell

```mermaid
sequenceDiagram
    participant UI as App or widget
    participant S as ContestNotificationScheduler
    participant DB as Room
    participant OS as WorkManager or alarm
    participant D as ContestAlertDelivery
    participant N as IceNotificationManager
    UI->>S: setContestReminder(contest, true)
    S->>DB: Save snapshot and flag
    S->>OS: Schedule lead and enabled start work
    OS->>D: Deliver scheduled occurrence
    D->>DB: Read current reminder through repository
    D->>D: Check start, lead, settings and time window
    D->>N: Post if still valid
    N->>N: Check occurrence key and notification access
```

1. [ContestNotificationScheduler](../app/src/main/java/com/savagetomato/ice/notification/ContestNotificationScheduler.kt) coordinates the [durable snapshot](DATABASE.md) and named work. `rescheduleAll()` serializes reconciliation. Check both schedule and cancellation paths when changing work names.
2. [ContestAlarmScheduler](../app/src/main/java/com/savagetomato/ice/notification/ContestAlarmScheduler.kt) adds exact alarms for the half-hour, bell and start events when allowed. Without access, bells and starts use inexact alarms that can run while idle. WorkManager stays scheduled in both cases. Android can defer delivery under battery and idle restrictions.
3. [ContestAlertDelivery](../app/src/main/java/com/savagetomato/ice/notification/ContestAlertDelivery.kt) loads the current reminder for bell/start events or the current contest for eligibility events. It drops stale start times, removed reminders and events outside `ContestAlert.isInWindow`. Eligibility uses the current handles and ratings.
4. [IceNotificationManager](../app/src/main/java/com/savagetomato/ice/notification/IceNotificationManager.kt) posts through Android channels. Its delivery key includes notification ID and occurrence so the alarm and worker can refer to the same event. The countdown uses Android's chronometer. Don't introduce a per-second worker.

## Calendar work and recovery

[DailyDigestWorker.kt](../app/src/main/java/com/savagetomato/ice/notification/DailyDigestWorker.kt) also contains eligibility, countdown and start workers. [PracticeReminderWorker](../app/src/main/java/com/savagetomato/ice/notification/PracticeReminderWorker.kt) skips when history reaches the target **or** a nonempty queue is fully verified. An empty queue alone is not completion.

`nextReminderOccurrence` and `matchesReminderOccurrence` handle local scheduling. Test a daylight-saving transition rather than assuming tomorrow is exactly 24 hours away. [NotificationScheduleReceiver](../app/src/main/java/com/savagetomato/ice/notification/NotificationScheduleReceiver.kt) handles system changes. [BackgroundWork](../app/src/main/java/com/savagetomato/ice/notification/BackgroundWork.kt) propagates coroutine cancellation and bounds retries for transient failures.

## Diagnose a missing alert

Check the saved occurrence, device clock, exact-alarm access, notification permission and channel. Inspect `adb logcat -s IceNotifications IceBackground` for stale work and retries. Exercise both a late start and a removed bell, then test the [destination](NAVIGATION.md) on a warm app.

In **Settings → Debug**, check notification health, then run **Test background notification** and lock the phone. The scheduled test uses a private simulated contest, a one-minute lead and a start two minutes after scheduling. **Test contest start** uses the same delivery path with a start 30 seconds away. Both force the countdown and start presentation for the test, respect Android permissions and replace the previous scheduled test. **Reset all tests** also stops the separate live presentation preview. Force-stopping the app prevents Android from delivering scheduled work.

Run `NotificationDeliveryTest`, `NotificationScheduleTest`, `PracticeReminderLogicTest` and `BackgroundFailureTest`. For persistence changes also run the [device migration test](TESTING.md).
