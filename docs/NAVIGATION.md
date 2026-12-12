# Navigation and saved state

[Developer docs](README.md) / [Architecture](ARCHITECTURE.md) / Navigation

[IceAppShell](../app/src/main/java/com/savagetomato/ice/ui/navigation/IceNavGraph.kt) owns a controller per bottom tab above `AnimatedContent`. A saveable state holder retains destination UI state while another tab is visible. Only the active controller handles system Back.

```mermaid
flowchart TD
    Shell[IceAppShell] --> D[Dashboard]
    Shell --> P[Practice]
    Shell --> C[Contests]
    Shell --> S[Settings]
    D --> I[Platform insights]
    P --> R[Revisit]
    P --> Report[Report]
    P --> Prefs[Practice settings]
    S --> Sub[Settings pages]
    Sub --> About[About and debug tools]
```

Practice and Problemset share a root. Changing the mode is different from navigating to Revisit. Keep search input local and clear it on mode or tab exit, while preserving the surrounding back stack.

## Add a destination

1. Add a stable route in [IceRoutes](../app/src/main/java/com/savagetomato/ice/ui/navigation/Routes.kt). For an argument, follow `platformInsights(platform)` and pass a stable identifier instead of a mutable object.
2. Register the destination in its owner: [PracticeTabHost](../app/src/main/java/com/savagetomato/ice/ui/practice/PracticeScreen.kt), [SettingsTabHost](../app/src/main/java/com/savagetomato/ice/ui/settings/SettingsScreen.kt) or the dashboard/contest graph wired from [MainActivity](../app/src/main/java/com/savagetomato/ice/MainActivity.kt).
3. Reuse an attached graph. Recreating it on tab re-entry discards nested entries. Collect changing state **inside** the destination, not while constructing the remembered graph.

```kotlin
// Pattern inside a tab host; rootRoute and screen are supplied by the host.
val graph = remember(navController) {
    runCatching { navController.graph }.getOrElse {
        navController.createGraph(startDestination = rootRoute) {
            composable(rootRoute) {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                screen(state)
            }
        }
    }
}
```

## External entry points

`MainActivity` reads `EXTRA_NAV_DESTINATION` and optionally `EXTRA_DASHBOARD_CARD`. It passes a pending destination to the shell and clears it after consumption. A [widget](WIDGETS.md) can target a dashboard card; a [practice reminder](NOTIFICATIONS.md) targets Practice. Keep producer and consumer constants aligned. A contest website link belongs in the browser rather than a tab route.

## Regression path

Open Revisit, switch to Settings, open Accounts and return to Practice. Expect Revisit. Tap Practice again and expect its root. Back from that root should return to Dashboard. Repeat after rotation, then open a widget on a cold and a warm app; a consumed intent should not replay on recomposition. See [testing](TESTING.md).
