# Your first session with Ice

[Docs](README.md) / Getting started

You'll need **Android 16 (API 36) or newer**, an internet connection for the first sync and a public Codeforces or AtCoder handle for personal statistics.

## Install or update

1. Open [Ice releases](https://github.com/sidd-exe/Ice/releases). Read the notes for the newest version you're comfortable testing. A **Pre-release** may still have rough edges.
2. Expand **Assets** and download the `.apk` on your phone. The source ZIP contains code, not an installer. If the release includes `SHA256SUMS.txt`, you can [check the file](#check-a-download) before installing.
3. Open the downloaded file. If Android asks, allow this browser or file manager to install unknown apps. You can turn that permission off again after installation.
4. For an update, choose **Update** over the existing Ice app. If Android refuses, [check the installation](TROUBLESHOOTING.md#installation) before uninstalling. Uninstalling clears local data.

> [!TIP]
> **Ice Dev** is the test app from GitHub Actions. It can live alongside Ice, but uses separate handles, reminders, bookmarks and settings. Check which one you're opening before reporting a missing profile.

## Connect your first profile

1. Go to **Settings → Accounts** and select **Codeforces** or **AtCoder**.
2. Enter the handle as it appears on the judge, without the profile URL. Tap **Save & Sync**. Repeat for the other platform if you use both.
3. Open **Dashboard**. Check the handle and last update time. An unrated account may have submissions but no rating graph yet.

Ice reads public data. Submit code and manage your contest registrations on the judge's own website.

## Try one problem

Open **Practice**. If you see **Problemset**, use the swap button beside the title. Open Practice settings, choose the platform you connected and set **Number of Questions** to one. Start with a broad difficulty range.

Open a problem, solve it on the judge and return to Ice. After an accepted verdict, tap the check mark or pull down to refresh. To save a problem for another day, use its bookmark and open **Revisit**.

## Choose your alerts

Open **Contests**, pick a round and tap its bell. Allow notifications when prompted. Under **Settings → Notifications**, choose whether you want a countdown, a start alert or general discovery reminders. **Register** opens the contest website; setting a bell doesn't register you.

## Check a download

Download the APK and the checksum file from the **same release**. In the downloads folder, substitute your actual filename:

```powershell
Get-FileHash .\Ice-v0.0.4-alpha.1.apk -Algorithm SHA256
```

On Linux run `sha256sum -c SHA256SUMS.txt` with the listed files present. On macOS use `shasum -a 256 Ice-v0.0.4-alpha.1.apk`. Compare the result with the APK line, ignoring letter case. If it differs, discard the download and fetch it again.

[Choose a practice routine](FEATURES.md) · [Troubleshoot setup](TROUBLESHOOTING.md) · [What Ice stores](PRIVACY.md)
