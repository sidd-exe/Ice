# Changelog

## Unreleased

## [0.0.4-alpha.1] - 2026-12-12

### Reliability

- Contest reminders survive contest-cache refreshes and preserve existing reminders during database upgrades.
- Countdown notifications use exact alarms when permitted, with WorkManager as a fallback. The daily digest and practice reminders follow local time.
- Sync saves related data together to prevent partial updates. Background workers limit retries and distinguish temporary failures from permanent ones.

### Development and releases

- Ice Dev installs alongside Ice and keeps a separate set of app data.
- GitHub Actions builds debug APKs from `dev` and `main`, runs unit tests, and schedules lint, coverage, and Android 16 emulator checks.
- Version preparation updates the changelog; release tags trigger signed APK and AAB publication once signing is configured.
