# Changelog

## Unreleased

- Install Ice Dev alongside Ice and download debug APKs from successful `dev` and `main` builds.
- Prepare version and changelog PRs, track milestones and publish signed builds from release tags.
- Persist contest reminders independently of the upcoming contest cache; existing bells migrate with the database upgrade.
- Preserve delayed work through contest syncs, and post countdowns without starting a background service.
- Use exact alarms when Android grants access, with WorkManager as a fallback. Schedule the daily digest and practice reminders using local calendar time.
- Adopt Hilt for app dependencies and add CI for Kotlin compilation and unit tests.
