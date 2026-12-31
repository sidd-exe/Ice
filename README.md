<img align="right" src="docs/branding/ice_logo.svg" width="84" alt="">

# Ice

A native Android companion for **Codeforces** and **AtCoder**. Build a practice queue, follow upcoming rounds and see how your ratings change across both judges.

[Download APK](https://github.com/sidd-exe/Ice/releases) · [Developer handbook](docs/README.md) · [Changelog](CHANGELOG.md) · [Support](SUPPORT.md)

## Run Ice

On **Android 16+**, open a [release](https://github.com/sidd-exe/Ice/releases), expand **Assets** and install the APK. Add either public handle under **Settings → Accounts**. No judge password is required.

<p>
  <img src="docs/screenshots/dashboard.png" width="31%" alt="Dashboard with both judges’ ratings">
  <img src="docs/screenshots/practice.png" width="31%" alt="Daily practice queue with three unsolved problems">
  <img src="docs/screenshots/contests.png" width="31%" alt="Upcoming rounds with countdowns and reminder bells">
</p>

- **Before a round**, check eligibility, set a reminder and put the next start time on your home screen.
- **Between rounds**, let Smart Mix pick problems near your rating or filter past contests in Problemset.
- **After a solve**, refresh your verdicts and use Revisit to keep tricky problems in rotation.

## Run the checks

Follow the [setup guide](docs/SETUP.md) for JDK 25, Android SDK 37 and Build Tools 36.0.0. From the repository root, compile Kotlin and run the unit tests without a device.

```sh
./gradlew compileDebugKotlin testDebugUnitTest
```

On Windows, use `.\gradlew.bat` in place of `./gradlew`.

## Trace a feature

Ice uses Kotlin and Jetpack Compose. A good first trip through the code is to follow a tap on a contest bell.

| Question | Start here |
| --- | --- |
| Where does the tap go? | [Project map](docs/PROJECT_STRUCTURE.md) · [Architecture](docs/ARCHITECTURE.md) |
| What survives a restart? | [Data flow](docs/DATA_FLOW.md) · [Room and DataStore](docs/DATABASE.md) |
| What wakes the phone? | [Reminder scheduling](docs/NOTIFICATIONS.md) · [Widget timing](docs/WIDGETS.md) |
| How do I test it? | [Unit tests and device checks](docs/TESTING.md) |

Base contributions on `dev`. Read the [contributing guide](CONTRIBUTING.md) or [report an issue](https://github.com/sidd-exe/Ice/issues/new/choose).

---

Ice is an independent project. [GPLv3](LICENSE) · [Third-party credits](docs/THIRD_PARTY.md) · [Privacy](PRIVACY.md) · [Roadmap](ROADMAP.md)
