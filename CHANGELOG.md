# Changelog

## Unreleased

- Persist contest reminders independently of the upcoming contest cache; existing bells migrate with the database upgrade.
- Preserve delayed work through contest syncs, and post countdowns without starting a background service.
- Use exact alarms when Android grants access, with WorkManager as a fallback. Schedule the daily digest and practice reminders using local calendar time.
- Adopt Hilt for app dependencies and add CI for Kotlin compilation and unit tests.
