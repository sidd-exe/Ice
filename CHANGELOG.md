# Changelog

Notable changes to Ice, newest first. Inspired by [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). See [Releases](https://github.com/sidd-exe/Ice/releases) for downloads and the [roadmap](ROADMAP.md) for planned work.

## Unreleased

## [0.1.3] - 2027-01-01

- Fix negative AtCoder difficulties in Problemset and use the corrected values for practice selection and solved statistics (#25).

### Changed

- Correct AtCoder difficulty estimates below 400
- bump androidx.core:core-ktx from 1.19.1 to 1.20.0
- bump com.google.devtools.ksp from 2.3.15 to 2.3.16
- bump gradle-wrapper from 9.6.0 to 9.9.4

## [0.1.2-alpha.1] - 2026-12-31

**Existing installations require a one-time reset.** In Android Settings, open **Apps → Ice → Storage → Clear data** before using this build. This permanently removes all local data, including bookmarks for both judges, practice history, reminders and settings. Clearing the cache alone is insufficient. Ice does not migrate or automatically erase your data.

- Restore AtCoder verdicts, progress, filters, bookmarks and mixed-platform practice.
- Keep Next Up and contest notification timers ticking after Ice leaves Recents using native Android countdowns. A delayed widget refresh can briefly show negative time.
- Show the Contest Lab simulation timeline in the app.

### Added

- expand Contest Lab and use native contest countdowns

## [0.1.1-alpha.1] - 2026-12-31

### Contests and accounts

- Keep the Next Up Contest countdown visible with or without exact alarms and advance to the next round at contest start.
- Schedule an idle-capable backup for contest bells without exact alarm access. Defer dashboard and practice cache warmup until the first activity opens.
- Add Contest Lab in Settings → Debug with timed simulations, individual widget and alert tests, notification progress updates and a reset that restores real contests.
- Count each AtCoder problem on its first acceptance, including post-contest solves and histories beyond 10,000 submissions.

### Fixed

- include practice solves in Dashboard and Problemset totals
- sync Ice Dev with the published 0.1.0 version and release notes
- improve reminder delivery, widget timing and AtCoder solve totals

### Added

- add Contest Lab and restore the Next Up countdown

### Documentation

- add a quick start and expandable screenshot gallery to the README
- streamline the Ice README around setup and a contest bell walkthrough

### Automation

- offer a manual PR link when Actions policy blocks creation

### Changed

- bump actions/upload-artifact from 6 to 7
- bump actions/download-artifact from 7 to 8
- bump actions/checkout from 5 to 7
- bump com.google.devtools.ksp from 2.3.13 to 2.3.15

## [0.1.0] - 2026-12-13

### Added

- Choose **Release** for regular updates or **Pre-release** to also receive early builds in **Settings → App updates**.
- Read what’s new before downloading. Track progress in Ice or Android notifications, cancel a download, or retry after an interruption.
- Turn on automatic downloads if you prefer. Wi-Fi only is on by default. Ice verifies the APK before Android asks you to confirm installation.
- Review crash reports when you reopen Ice or in **Settings → Diagnostics**. Reports stay on your device until you choose to share them. You can inspect, copy or delete a report, or open a GitHub issue draft.

### Changed

- Existing Stable preferences move to Release. Alpha, Beta and RC preferences move to Pre-release. Switching channels never downgrades Ice.
- GitHub releases now include a signed APK and its SHA-256 checksum for direct installation instead of also publishing an Android App Bundle.

### For contributors

- Updated the setup and release guides, app screenshots, issue forms and pull request checklists.
- Push and pull request checks run tests without publishing Ice Dev APKs. Android quality runs lint and unit-test coverage; device tests remain available manually.

## [0.0.4-alpha.1] - 2026-12-12

### Fixed

- Contest reminders survive contest-cache refreshes and preserve existing reminders during database upgrades.
- Countdown notifications use exact alarms when permitted, with WorkManager as a fallback. The daily digest and practice reminders follow local time.
- Sync saves related data together to prevent partial updates. Background workers limit retries and distinguish temporary failures from permanent ones.

### Added

- Ice Dev installs alongside Ice and keeps a separate set of app data.
- GitHub Actions builds debug APKs from `dev` and `main`, runs unit tests, and schedules lint, coverage, and Android 16 emulator checks.
- Version preparation updates the changelog; release tags trigger signed APK and AAB publication once signing is configured.

[Release](https://github.com/sidd-exe/Ice/releases/tag/v0.0.4-alpha.1) · [Compare](https://github.com/sidd-exe/Ice/compare/v0.0.3-alpha...v0.0.4-alpha.1)

## [0.0.3-alpha] - 2026-12-11

### Added

- Home screen widgets for upcoming contests, ratings and activity.
- A shortcut to return to the top of long Problemset lists.

### Changed

- Redesigned Revisit and added a draft stage for practice filters so you can adjust several choices before applying them.

### Removed

- Contest Ladder was removed from practice generation.

[Release](https://github.com/sidd-exe/Ice/releases/tag/v0.0.3-alpha) · [Compare](https://github.com/sidd-exe/Ice/compare/v0.0.2-alpha...v0.0.3-alpha)

## [0.0.2-alpha] - 2026-12-10

### Fixed

- Corrected adaptive launcher icon packaging and adjusted top-bar spacing.
- Improved the contrast of unselected controls in Contest Ladder setup.

[Release](https://github.com/sidd-exe/Ice/releases/tag/v0.0.2-alpha) · [Compare](https://github.com/sidd-exe/Ice/compare/v0.0.1-alpha...v0.0.2-alpha)

## [0.0.1-alpha] - 2026-12-09

### Added

- First Android alpha with Codeforces and AtCoder dashboards, practice queues, contest browsing and reminders.

[Release](https://github.com/sidd-exe/Ice/releases/tag/v0.0.1-alpha)
