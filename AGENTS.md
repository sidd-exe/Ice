# Ice: instructions for coding agents

These rules apply throughout the repository. Use the [developer handbook](docs/README.md) for architecture and the [project map](docs/PROJECT_STRUCTURE.md) to locate the code and tests for a change.

## Before editing

- Check `git status` and preserve unrelated work. Keep the diff focused on the request.
- Read the relevant guide and implementation together. If behavior changes, update the guide. Keep dependency versions in the [version catalog](gradle/libs.versions.toml) and build settings in [app/build.gradle.kts](app/build.gradle.kts).
- Follow [CONTRIBUTING.md](CONTRIBUTING.md) for user-visible changes. Leave version bumps and release tags to the [release process](docs/RELEASING.md).

## Verification

**After every code edit**, run the following from the repository root. **Never build or package an APK unless explicitly requested.**

```sh
./gradlew compileDebugKotlin testDebugUnitTest
```

Windows PowerShell with Android Studio's bundled JDK:

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Android Studio\jbr"
.\gradlew.bat compileDebugKotlin testDebugUnitTest
```

See [setup](docs/SETUP.md) and [testing](docs/TESTING.md) for prerequisites and targeted checks. Report failures and any device checks you couldn't run. For documentation changes, verify relative links and Markdown rendering.

## Architecture and navigation

- [Startup and data flow](docs/DATA_FLOW.md): Keep the splash until the saved settings snapshot is available. Preserve cache warmup and shared repository flows. Keep expensive catalog processing off the UI thread and out of composition.
- [Navigation](docs/NAVIGATION.md): Keep one controller per tab above animated content. Reuse each attached graph and preserve saved state, scroll positions and ViewModels. Collect reactive state inside destination lambdas.
- Only the active tab handles Back. Back at a secondary root returns to Dashboard. Re-selecting the active tab pops to its root; switching tabs preserves both stacks.

## Material 3 Expressive

Reuse the [design system](docs/DESIGN_SYSTEM.md) and shared components.

- Use `ConnectedButtonGroup` or compact clickable `Surface` pills with `LocalMinimumInteractiveComponentSize` set to `Dp.Unspecified` for the group. Never use deprecated segmented buttons.
- Use non-bouncy effects springs for animated corner radii and clamp with `.coerceAtLeast(0.dp)`. Call `.normalized()` on both polygons before constructing a `Morph`.
- Use `IceModalBottomSheet`. Keep Dashboard and Practice headers clear and preserve the configurable Haze bottom bar.
- Share a `MutableInteractionSource` between the clickable control and `expressivePress`. Never wrap clickable buttons in competing tap detectors. Respect `LocalIceMotionConfig` and `LocalIceHaptics`.
- Keep Glacial Ice first and the fresh-install default, with dynamic color off. Each palette needs complete light and dark schemes, three swatches and a settings backup round-trip test.

## Data and feature contracts

- [Networking](docs/NETWORKING.md): Preserve English request headers, Codeforces `lang=en` and English title selection. Propagate coroutine cancellation. Distinguish failed requests from valid empty results.
- [Storage](docs/DATABASE.md): Fetch and validate before opening Room transactions. Replace related rows atomically. Cache clearing must preserve reminders, practice history and bookmarks. For schema changes, increment the version, register an explicit migration in `DatabaseModule` and test the upgrade. Keep older settings exports readable.
- [Practice](docs/PRACTICE_ENGINE.md): Keep Smart Mix controls in Practice Settings, not above the queue. Preserve verified assignments on shuffle and resize. Refresh both queue and Revisit against judge data; keep mastery reversible and avoid duplicate history.
- **Problemset:** Isolate Codeforces and AtCoder filters. Update local `TextFieldValue` synchronously to preserve IME composition and cursor position. Collapse and clear search on mode or tab exit.
- [Notifications](docs/NOTIFICATIONS.md): Keep WorkManager coverage when exact alarms are unavailable. Recheck current settings, occurrence and delivery window before posting. Prevent duplicate alerts and respect local calendar changes.
- [Widgets](docs/WIDGETS.md): Use the application entry point and shared scheduler. Keep widget updates independent of activity and screen ViewModel lifetimes.
