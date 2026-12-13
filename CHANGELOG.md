# Changelog

Notable changes to Ice, newest first. Inspired by [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). See [Releases](https://github.com/sidd-exe/Ice/releases) for downloads and the [roadmap](ROADMAP.md) for planned work.

## Unreleased

## [0.1.0] - 2026-12-13

### Repository maintenance

- Expand reusable issue and pull request templates, including integration and release checklists.
- Remove hosted emulator checks from Android quality while retaining lint, unit coverage and manual device tests.

### Added

- Choose Release or Pre-release in **Settings → App updates**, read formatted release notes and download verified APKs with progress, cancellation, retries and optional Android notifications.
- Review local crash reports on reopening Ice or in **Settings → Diagnostics**, expand technical details, delete individual reports and prepare a GitHub issue.

### Changed

- Migrate previous Stable preferences to Release and Alpha, Beta and RC preferences to Pre-release.
- Future releases publish a signed APK and SHA-256 checksum for direct installation. Previously published assets remain available.
- Push and PR checks run tests without publishing Ice Dev APKs.
- Added guides for first-time users, contributors and release maintainers.

### Added

- simplify release channels and redesign downloads and crash reports
- add in-app updates, scheduled nightly builds and crash reporting

### Automation

- expand GitHub templates and remove hosted emulator checks
- publish APK only, without Play bundle
- let emulator runner manage Android 16 boot

### Changed

- simplify Kotlin null handling and share Compose and Glance preview inspections

### Documentation

- focus AGENTS.md on coding rules and link the developer handbook
- align first stable release roadmap with v0.1.0 milestone
- showcase Ice with real screenshots and map the app for contributors
- refresh Ice guides, release history and GitHub contribution forms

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
