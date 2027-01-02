<div align="center">

<img src="docs/branding/ice_logo.svg" width="100" alt="Ice logo">

# Ice

**An Android companion for Codeforces and AtCoder**

Track your solves, build a daily practice queue and catch the next round.

[![Download APK](docs/branding/download.svg)](https://github.com/sidd-exe/Ice/releases)
[![Developer docs](docs/branding/develop.svg)](docs/README.md)

![Android 16+](https://img.shields.io/badge/Android-16%2B-28745B?style=flat)
![Kotlin](https://img.shields.io/badge/Kotlin-7542B8?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-215785?logo=jetpackcompose&logoColor=white)
[![GPL v3](https://img.shields.io/badge/License-GPLv3-475569)](LICENSE)
[![Total downloads](https://img.shields.io/github/downloads/sidd-exe/Ice/total?label=Total%20downloads&color=28745B)](https://github.com/sidd-exe/Ice/releases)

[Features](#features) · [Installation](#installation) · [Changelog](CHANGELOG.md) · [Support](SUPPORT.md)

</div>

<p align="center">
  <a href="docs/screenshots/dashboard.png"><img src="docs/screenshots/dashboard.png" width="31%" alt="Dashboard with both judges’ ratings"></a>
  <a href="docs/screenshots/practice.png"><img src="docs/screenshots/practice.png" width="31%" alt="Daily practice queue"></a>
  <a href="docs/screenshots/contests.png"><img src="docs/screenshots/contests.png" width="31%" alt="Contest countdowns and reminder bells"></a>
</p>

<details>
<summary><strong>Show 6 more screenshots</strong> · Problems, insights, widgets and settings</summary>

**Problemset · Revisit · Insights**

<p>
  <a href="docs/screenshots/problemset.png"><img src="docs/screenshots/problemset.png" width="31%" alt="Codeforces rounds filtered by division"></a>
  <a href="docs/screenshots/revisit.png"><img src="docs/screenshots/revisit.png" width="31%" alt="Saved problems grouped by contest"></a>
  <a href="docs/screenshots/insights.png"><img src="docs/screenshots/insights.png" width="31%" alt="Monthly activity and rating changes"></a>
</p>

**Widgets · Appearance · Settings**

<p>
  <a href="docs/screenshots/widgets.jpg"><img src="docs/screenshots/widgets.jpg" width="31%" alt="Contest and activity widgets on the home screen"></a>
  <a href="docs/screenshots/appearance.png"><img src="docs/screenshots/appearance.png" width="31%" alt="Color palette previews"></a>
  <a href="docs/screenshots/settings.png"><img src="docs/screenshots/settings.png" width="31%" alt="Account, reminder and sync settings"></a>
</p>

</details>

## Features

- **Dashboard** tracks ratings and daily activity across both judges. Each AtCoder problem counts once, on the date of its first accepted submission, even after the contest ends.
- **Smart Mix** picks a daily queue from Codeforces, AtCoder or both. Tune the difficulty and queue size in Practice Settings.
- **Problemset** shows your progress by contest. Hide solved problems or focus on ones you’ve tried.
- **Revisit** keeps problems you bookmark for another attempt. Refresh to check your latest verdicts.
- **Contests** shows upcoming rounds and lets you set reminders. Add a widget to keep the next countdown on your home screen.

## Installation

A separate [F-Droid build](docs/FDROID.md) omits GitHub update checks and the APK installer. It is available to build from source pending catalog submission.

1. On **Android 16 or newer**, open [GitHub Releases](https://github.com/sidd-exe/Ice/releases) and download the APK under **Assets**.
2. Install Ice and open **Settings → Accounts**.
3. Add either public handle or both. You won’t need a judge password.

GitHub releases check for updates on each launch by default. Choose a release channel or disable **Check on startup** in **Settings → App updates**. See [update help](SUPPORT.md#app-updates) if installation fails.

## Development

Follow the [setup guide](docs/SETUP.md) for the JDK and Android SDK. Run the checks from the repository root.

```sh
./gradlew compileDebugKotlin testDebugUnitTest
```

On Windows, use `.\gradlew.bat`. Base contributions on `dev` and read the [contributing guide](CONTRIBUTING.md).

[Project map](docs/PROJECT_STRUCTURE.md) · [Architecture](docs/ARCHITECTURE.md) · [Testing](docs/TESTING.md) · [Roadmap](ROADMAP.md)

## License

Ice is an independent project licensed under [GPLv3](LICENSE). See [third-party credits](docs/THIRD_PARTY.md) and the [privacy policy](PRIVACY.md).
