# Home screen widgets

[Developer docs](README.md) / Android integrations

Widgets run through launcher-managed instances. They can't depend on a screen ViewModel being alive. [WidgetEntryPoint](../app/src/main/java/com/savagetomato/ice/di/WidgetEntryPoint.kt) exposes the application repository, scheduler and coroutine scope through `Context.widgetDependencies()`.

## Find a provider

[IceWidget.kt](../app/src/main/java/com/savagetomato/ice/widget/IceWidget.kt) pairs each `GlanceAppWidgetReceiver` with a widget and dispatches rendering by `WidgetKind`. Android discovers receivers via the [manifest](../app/src/main/AndroidManifest.xml).

| Receiver | Kind | Provider metadata |
| --- | --- | --- |
| `NextContestReceiver` | `NEXT` | [Next contest](../app/src/main/res/xml/widget_next_contest.xml) |
| `RatingsSummaryReceiver` | `SUMMARY` | [Summary](../app/src/main/res/xml/widget_ratings_summary.xml) |
| `ActivityHeatmapReceiver` | `ACTIVITY` | [Activity](../app/src/main/res/xml/widget_activity_heatmap.xml) |
| `RatingsChartReceiver` | `RATINGS` | [Ratings](../app/src/main/res/xml/widget_ratings_chart.xml) |
| `RatingHeatmapReceiver` | `DIFFICULTY` | [Difficulty](../app/src/main/res/xml/widget_rating_heatmap.xml) |

## Follow an update

```mermaid
flowchart LR
    Dashboard[Dashboard data] --> Stats[Refresh installed profile widgets after 700 ms]
    Contests[Contest data] --> Next
    Stats --> IDs
    Theme[Appearance or system night mode] --> Refresh
    Refresh --> IDs[Resolve launcher IDs to Glance IDs]
    IDs --> View[Widget update]
    Worker[ContestWidgetRolloverWorker] --> Next[Refresh next contest]
    Alarm[Widget alarm] --> Next
    Next --> View
```

[WidgetUpdates.observe](../app/src/main/java/com/savagetomato/ice/widget/WidgetUpdates.kt) first checks for installed providers and guards against duplicate observers. Appearance changes have a separate path from debounced data updates. The application can have multiple instances of one provider. If a launcher ID no longer maps to a Glance ID, the refresh skips that instance.

`IceWidget.provideGlance` uses `SizeMode.Exact`. Read `LocalSize` when adapting content. [WidgetCharts](../app/src/main/java/com/savagetomato/ice/widget/WidgetCharts.kt) renders bitmaps for heatmaps, rating plots and medallions. Separate data aggregation from drawing so date buckets and empty states can be tested without a launcher.

The Next Up Contest widget counts down to the nearest future start, including when exact alarms are unavailable. A short Glance session renders the final five seconds as text bounded at zero. At start, the widget skips every started round and shows the next contest or the empty state. WorkManager backs up the start alarm. Without exact access, the widget requests an earlier inexact refresh to allow time for the transition. If Android delays the transition itself, the launcher Chronometer can still run past zero until Ice gets a chance to redraw.

In [Contest Lab](NOTIFICATIONS.md#contest-lab), select a duration for a single round, two rounds 30 seconds apart or an empty widget. All Next Up instances share the preview. After the last start, the widget stays empty for 30 seconds. Reset cancels the separate preview alarms and tagged work and refreshes real contests.

## Taps and reminders

`widgetIntent` carries the destination and optional dashboard card to [MainActivity](NAVIGATION.md#external-entry-points). `WidgetReminderAction` reads the contest ID and intended bell state, looks up a still-upcoming cached contest within a three-second timeout and delegates to `setContestReminder`. It updates that widget instance afterward. If a stale card appears unresponsive, check its cached start time before debugging [notification delivery](NOTIFICATIONS.md).

## Add a provider

1. Add the kind, widget, receiver and rendering branch. Reuse existing repository state or add an explicit observed input.
2. Add provider XML and a [launcher label](../app/src/main/res/values/widget_strings.xml), register the receiver in the manifest and include the receiver/widget pair in `WidgetUpdates.providers`.
3. Extend `WidgetHeatmapTest` for aggregation changes. On a device, add two instances, resize one, change theme, sync, remove one and check the survivor. Test empty data and opening a destination after process death.

[Testing](TESTING.md) · [Design system](DESIGN_SYSTEM.md)
