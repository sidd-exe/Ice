# Contributing to Ice

Thank you for helping make **Ice** a faster, cleaner, and more expressive open-source companion for competitive programmers! Whether you are fixing a Compose glitch, adding unit tests, polishing Material 3 Expressive motion, or improving documentation, your contributions are welcome.

---

## 1. Prerequisites & Development Setup

- **Android Studio:** Latest stable release with SDK `platforms;android-37.0` (`minSdk = 36`)
- **JDK:** Use Java 25 for the Gradle daemon. The app targets Java 11 bytecode. Android Studio's embedded JBR can launch the wrapper; Gradle provisions the configured daemon JDK if necessary.
- **Emulator / Device:** Android 16+ (API 36+) recommended for testing Live Updates notifications and edge-to-edge UI

### Clone & Verify Locally

```bash
git clone https://github.com/sidd-exe/Ice.git
cd Ice
./gradlew compileDebugKotlin testDebugUnitTest
```

On Windows PowerShell:

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Android Studio\jbr"
.\gradlew.bat compileDebugKotlin testDebugUnitTest
```

GitHub Actions runs these checks on Linux. For notification changes, test with Ice backgrounded and with exact-alarm access disabled. Use `adb logcat -s IceNotifications` to see delivery and skip reasons.

Use `feat(scope):`, `fix(scope):`, `perf:`, `ci:`, `docs:` or `refactor:` in commit
and PR titles. Release preparation groups commits since the last tag and includes
curated `CHANGELOG.md` notes. See [Builds and releases](docs/RELEASING.md).

---

## 2. Project Primer

Before making changes, skim our engineering docs so your code fits seamlessly:

- [`AGENTS.md`](AGENTS.md) — Canonical engineering invariants, package map, Compose/M3 rules, and database contracts.
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — Visual architecture diagrams for UDF, per-tab multi-backstack navigation, caching, Contest Ladder, and the 6-tier notification pipeline.

---

## 3. Coding & Architecture Standards

### State Management & Concurrency
- **Unidirectional Data Flow (UDF):** Screens render immutable `StateFlow` UI models from ViewModels and emit discrete events/callbacks upward. Never run network requests, Room queries, or heavy sorting inside `@Composable` functions.
- **Keep Main Thread Free:** Heavy collection transforms (`groupBy`, analytics, heatmaps, catalog mapping) must run on `Dispatchers.Default` via `.flowOn(Dispatchers.Default)`.
- **Synchronous Input State:** Never debounce text updates *before* feeding text back into `TextField` / `BasicTextField`—update the displayed `TextFieldValue` synchronously so IME composition and cursor position never jump.
- **Decoupled Platform Filters:** Codeforces and AtCoder filter/category models (`CfCategory` vs `AcCategory`) stay strictly independent; mutating one platform's filter state must never reset the other.
- **Language-Safe Requests:** Codeforces requests automatically receive `lang=en` via `CodeforcesEnglishInterceptor`, and AtCoder/Kenkoooo requests receive English preference headers via `EnglishHeaderInterceptor`.

### Per-Tab Backstack Rules
- All 4 tabs (**Dashboard**, **Practice**, **Contests**, **Settings**) keep their own independent `NavHostController` in `IceAppShell`.
- Always reuse an existing attached graph via `runCatching { navController.graph }.getOrElse { navController.createGraph(...) }` and collect ViewModel `StateFlow`s *inside* each destination's `composable { ... }` lambda.

### Database & Schema Discipline
- `IceDatabase` is at `version = 1` for `v0.0.2-alpha` with upgrade and downgrade destructive fallbacks.
- For post-alpha schema changes:
  1. Increment `@Database(version = ...)`.
  2. Add an explicit `Migration(oldVersion, newVersion)` in `IceDatabase.Companion`.
  3. Register it in [`AppContainer.kt`](app/src/main/java/com/savagetomato/ice/di/AppContainer.kt).

---

## 4. Material 3 Expressive PR Checklist

Before opening a pull request that touches UI components, confirm every item below:

- [ ] **Connected Button Groups Only:** Uses M3 Expressive `ConnectedButtonGroup` or compact `Surface(onClick = ...)` pill groups wrapped in `LocalMinimumInteractiveComponentSize provides Dp.Unspecified` (never deprecated `SegmentedButton` or `SingleChoiceSegmentedButtonRow`).
- [ ] **Corner Clamping & Non-Bouncy Springs:** Every `animateDpAsState` driving `RoundedCornerShape` uses `Spring.DampingRatioNoBouncy` (or `IceMotion.fastEffects` / `defaultEffects`) and `.coerceAtLeast(0.dp)`.
- [ ] **Normalized Shapes:** Every `androidx.graphics.shapes.RoundedPolygon` calls `.normalized()` before `Morph`.
- [ ] **Bottom Sheets:** Uses `IceModalBottomSheet` rather than raw `ModalBottomSheet` for smooth edge-to-edge top corner morphing.
- [ ] **Motion & Haptics:** Animations use `IceMotion` specs respecting `LocalIceMotionConfig`; tactile interactions trigger `LocalIceHaptics` (`tick`, `click`, `longPress`, `pullThreshold`, `confirm`, `reject`).
- [ ] **Theme Completeness:** Any new palette or color surface maintains crisp WCAG contrast across both **Light** and **Dark** schemes (`Color.kt`) and preserves JSON backup compatibility (`SettingsBackup`).
- [ ] **Clean Top Bars:** Keep Dashboard header and Practice top bar non-blurred; keep the frosted `Haze` bottom `NavigationBar` intact.

---

## 5. Testing & Pull Request Workflow

### Commit Message Style
Use concise **Conventional Commits** scoped to the module:
- `feat(practice): ...`
- `fix(dashboard): ...`
- `ui(settings): ...`
- `perf(cache): ...`
- `docs(readme): ...`

### Pre-Submission Steps
1. Add or update JUnit unit tests under `app/src/test/java/com/savagetomato/ice/` for domain logic, ViewModels, filters, or interceptors.
2. Confirm zero warnings/errors on Kotlin compilation and unit tests:
   ```bash
   ./gradlew compileDebugKotlin testDebugUnitTest
   ```
3. Keep PRs focused—avoid mixing unrelated refactors with bug fixes.
4. For visual UI changes, attach before/after screenshots or updated previews in `docs/screenshots/`.

---

## License

By contributing to **Ice**, you agree that your contributions will be licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE) for full terms.
