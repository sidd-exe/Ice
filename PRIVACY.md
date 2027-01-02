# Privacy

[Ice](README.md) / Privacy

## Where your data goes

| When you… | What happens |
| --- | --- |
| Add a handle or sync | Ice requests public profile, contest, submission and problem data from Codeforces, AtCoder and AtCoder Problems as applicable. Those services see ordinary connection details such as your IP address and, for user lookups, the relevant handle. |
| Use practice and reminders | Room stores cached data, the queue, history, bookmarks and contest bells on the device. Preferences include handles and notification settings. Ice records delivery information to avoid duplicate alerts. |
| Open a problem or contest | Ice hands the URL to a browser or Custom Tab. That browser manages website sign-in and cookies. |
| Place a widget or enable alerts | Stats and contest details may be visible to someone looking at your home or lock screen. Android controls lock-screen visibility. |
| Check for updates | F-Droid builds leave updates to F-Droid. GitHub releases contact GitHub on each launch by default. Manual checks and channel changes also contact GitHub. Ice saves release details privately outside backups. Disable startup checks in **Settings → App updates**. |
| Download an update | Automatic downloads are off by default. GitHub and its download hosts see connection details and the requested release. The APK stays in private cache. Android may display version, progress and errors on the lock screen if notifications are allowed. Installations require your confirmation. |
| Experience a crash | After settings load, Ice can save an uncaught JVM exception’s class, code locations, time, app build, Android version and device make/model. It omits exception messages, file paths, system logs and account data. **Settings → Diagnostics** lets you disable capture, delete individual reports or clear all reports. Dismissal keeps a report for later. Ice keeps up to five in private, non-backed-up storage, removing reports older than seven days on launch. |
| Report a crash | **Copy report** writes to the clipboard. **Copy & report on GitHub** also sends the draft fields to GitHub through your browser, where the URL may enter browser history. You decide whether to submit the public issue. Ice never uploads crashes automatically. |

**Settings → Data & Sync** controls scheduled refreshes. Manual mode still allows network requests when you choose to refresh, verify a solve or open a link.

## Backup and deletion

- **Export Settings (JSON)** writes a readable file to a destination you choose. It can include both handles, saved filters, theme, sync and reminder preferences. Treat it as private. **Import Settings (JSON)** restores preferences, not a copy of the database.
- Android may back up settings according to device policy. Ice excludes its Room database and notification delivery history from [cloud backup and device transfer](app/src/main/res/xml/data_extraction_rules.xml).
- **Clear Local Cache** removes cached judge data. It keeps settings, local practice records and individual reminders. Clearing Android app storage or uninstalling removes local app data. Delete separate exports yourself. These operations don't change your public judge profiles.

See the [export schema](app/src/main/java/com/savagetomato/ice/domain/model/SettingsBackup.kt), [service credits](docs/THIRD_PARTY.md) and [private reporting instructions](SECURITY.md).
