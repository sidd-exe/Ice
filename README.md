# <img src="docs/branding/showcase.png" width="100%" alt="Ice — Find your next challenge. Codeforces and AtCoder together on Android.">

<div align="center">

**Two judges. One practice routine.**<br>
Track both ratings, pick problems at your level and get a reminder before the next round.

<a href="https://github.com/sidd-exe/Ice/releases"><img src="docs/branding/download.svg" alt="Download APK" width="190"></a>
&nbsp;
<a href="docs/README.md"><img src="docs/branding/develop.svg" alt="Developer docs" width="190"></a>

[![Latest release including alphas](https://img.shields.io/github/v/release/sidd-exe/Ice?include_prereleases&color=006493)](https://github.com/sidd-exe/Ice/releases)
[![Downloads](https://img.shields.io/github/downloads/sidd-exe/Ice/total?color=00796b)](https://github.com/sidd-exe/Ice/releases)
[![Android 16+](https://img.shields.io/badge/Android-16%2B-006B5A?logo=android&logoColor=white)](#install-ice)
[![Android CI](https://github.com/sidd-exe/Ice/actions/workflows/android-ci.yml/badge.svg?branch=main)](https://github.com/sidd-exe/Ice/actions/workflows/android-ci.yml)
[![License: GPL v3](https://img.shields.io/badge/license-GPLv3-6750A4)](LICENSE)

</div>

## What should I solve today?

**Smart Mix** builds a daily queue around your rating. Browse past rounds in **Problemset**, bookmark the problems that stumped you and bring them back in **Revisit**. After you submit on the judge, check your accepted verdict in Ice.

<p align="center">
  <a href="docs/screenshots/practice.png"><img src="docs/screenshots/practice.png" width="30%" alt="Practice: three unsolved questions and a Shuffle button"></a>
  &nbsp;
  <a href="docs/screenshots/problemset.png"><img src="docs/screenshots/problemset.png" width="30%" alt="Problemset: Codeforces rounds filtered by division"></a>
  &nbsp;
  <a href="docs/screenshots/revisit.png"><img src="docs/screenshots/revisit.png" width="30%" alt="Revisit: two saved problems grouped by contest"></a>
</p>

## From one round to the next

**Look back.** Compare rating changes, streaks and solves across both judges. Open a platform card to see how this month compares with your last six.

**Look ahead.** Check rating ranges, open registration or tap the bell for a countdown. Put the next contest and your activity calendar on your home screen.

<p align="center">
  <a href="docs/screenshots/insights.png"><img src="docs/screenshots/insights.png" width="30%" alt="Codeforces insights with monthly activity and rating changes"></a>
  &nbsp;
  <a href="docs/screenshots/contests.png"><img src="docs/screenshots/contests.png" width="30%" alt="Upcoming contests with a countdown and reminder bell"></a>
  &nbsp;
  <a href="docs/screenshots/widgets.jpg"><img src="docs/screenshots/widgets.jpg" width="30%" alt="Next contest and activity widgets on an Android home screen"></a>
</p>

<details>
<summary><b>Make it yours</b> · Dashboard, settings and 12 Material 3 palettes</summary>

Choose a palette or match your wallpaper. Adjust motion, haptics and navigation blur independently.

<p align="center">
  <img src="docs/screenshots/dashboard.png" width="30%" alt="Dashboard combining Codeforces and AtCoder ratings">
  &nbsp;
  <img src="docs/screenshots/appearance.png" width="30%" alt="Glacial Ice, Aurora Mint and Violet Nebula palette previews">
  &nbsp;
  <img src="docs/screenshots/settings.png" width="30%" alt="Settings for accounts, notifications, practice and sync">
</p>
</details>

## Install Ice

1. On **Android 16 or newer**, open [GitHub Releases](https://github.com/sidd-exe/Ice/releases) and choose a numbered release. Ice is currently in alpha.
2. Expand **Assets**, download the `.apk` and open it to install or update. If prompted, allow installation from your browser or file manager.
3. Go to **Settings → Accounts** and add a public Codeforces or AtCoder handle. No judge password required.

**Settings → App updates** checks GitHub on startup and lets you choose Stable, Release candidate, Beta or Alpha. Each channel includes more stable releases, and changing channels never downgrades Ice. Automatic APK downloads are optional. Tap **Install update** and confirm in Android. If asked, allow installs from Ice and tap **Install update** again.

### Try Ice Nightly

[Download Ice Nightly](https://github.com/sidd-exe/Ice/releases/tag/nightly) · [Nightly workflow](https://github.com/sidd-exe/Ice/actions/workflows/nightly.yml)

Open **Settings → App updates → Ice Nightly** or download `Ice-Nightly-YYYYMMDD-<commit>.apk` from the link above. Open that APK to install it. Nightly (`com.savagetomato.ice.nightly`) runs alongside Ice with separate settings, history and updates. It may contain unfinished features. To leave Nightly, open the regular Ice app and uninstall Nightly if desired.

At **00:00 UTC** each day, GitHub Actions checks `dev`. Only new commits since the last published build trigger a scheduled build. The date and commit in versions like `0.0.4-nightly.20261213+a0965e3` identify the source. The first download becomes available after maintainers [configure signing](docs/RELEASING.md#nightly-signing) and publish a build.

### Report a crash

If Ice closes unexpectedly, reopen it to review the saved report, or go to **Settings → Diagnostics**. **Copy & report on GitHub** opens a public issue draft. Paste the clipboard contents into the report field if the trace is too long. Add reproduction steps and review before submitting. [Privacy details](PRIVACY.md).

## Build with us

Found a rough edge? [Open an issue](https://github.com/sidd-exe/Ice/issues/new/choose). Want to contribute? [Set up Ice](docs/SETUP.md) and [find the code behind a feature](docs/PROJECT_STRUCTURE.md).

<div align="center">

[What's new](CHANGELOG.md) · [Roadmap](ROADMAP.md) · [Contribute](CONTRIBUTING.md) · [Support](SUPPORT.md) · [Privacy](PRIVACY.md)

Ice is an independent [GPLv3](LICENSE) project built with [open-source libraries and public judge data](docs/THIRD_PARTY.md).

</div>
