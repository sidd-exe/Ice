# Troubleshooting

[Docs](README.md) / Troubleshooting

Start with **Settings → About ice**. Note the version, build number and whether you're using Ice Dev. Try the smallest fix first.

## Installation

- **The file won't open:** Extract a CI artifact ZIP first. For normal installs, choose the signed `.apk` from [Releases](https://github.com/sidd-exe/Ice/releases), not a source archive. Check for Android 16 or later and enough free space.
- **Update rejected:** Check whether you're installing an older build or a different signing certificate. A development APK signed with a temporary key may not update a previous debug installation. Keep the old install until you've considered [what uninstalling removes](PRIVACY.md#backup-and-deletion).

## Sync and profiles

1. Check the spelling and platform in **Settings → Accounts**. Open the public profile in a browser to confirm it exists.
2. On a working connection, use **Settings → Data & Sync → Sync Now**. If a judge is rate-limiting requests, wait before retrying.
3. If manual sync works but background refresh doesn't, check **Auto Sync**, **Sync on Wi-Fi Only** and Android battery restrictions.
4. For persistently stale data, use **Clear Local Cache** and sync again while online. This removes cached profiles, contests and problem catalogs. It isn't the same as clearing Android app storage.

## Practice

- **Empty or short queue:** Check the platform, widen the difficulty range, remove required topics and turn off **Skip Attempted**. Refresh and try **Shuffle**.
- **AC not recognized:** Confirm the exact problem and handle on the judge. Check that the verdict is accepted rather than pending. Give upstream services time to catch up, then refresh Practice.
- **Missing bookmark:** Open Revisit and clear the status and topic filters. Check which app variant you saved it in.

## Notifications

1. Identify the missing alert. For a specific contest, check its bell. For discovery reminders, check the rating range. For practice, check today's goal, weekday and reminder time.
2. In **Settings → Notifications**, check the corresponding switch. In Android's app settings, check notification permission and the individual notification channel.
3. Check device time, time zone, Do Not Disturb and battery restrictions. If Android offers **Alarms & reminders** access, it can improve timing. WorkManager is the fallback.
4. Test with a future contest. Note the expected and actual time, time zone and whether the app was open. A missing status chip and a missing notification are different symptoms.

## Widgets

If a widget looks empty, open the matching app, sync and check its dashboard first. Try resizing the widget or adding it again. A home screen widget can't display fresh data if the source profile hasn't synced.

Still stuck? [Report a reproducible issue](../SUPPORT.md) with the steps you tried. Redact handles, device identifiers and unrelated notifications from screenshots.
