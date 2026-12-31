<img align="right" src="docs/branding/ice_logo.svg" width="84" alt="">

# Ice

A native Android companion for **Codeforces** and **AtCoder**. Build a practice queue, follow upcoming rounds and see how your ratings change across both judges.

[Download APK](https://github.com/sidd-exe/Ice/releases) · [Developer handbook](docs/README.md) · [Changelog](CHANGELOG.md) · [Support](SUPPORT.md)

## Get started

1. On **Android 16+**, choose a [release](https://github.com/sidd-exe/Ice/releases), expand **Assets** and install the APK.
2. Open **Settings → Accounts** and add your public Codeforces or AtCoder handle, or both. No judge password is required.
3. Open **Practice** for today’s problems or tap the bell beside an upcoming round in **Contests**.

<p>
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

## Plan your practice

- **Before a round**, check eligibility, set a reminder and put the next start time on your home screen.
- **Between rounds**, let Smart Mix pick problems near your rating or filter past contests in Problemset.
- **After a solve**, refresh your verdicts and use Revisit to keep tricky problems in rotation.

Choose a palette in **Settings → Appearance** or match your wallpaper. For new builds, choose a release channel under **Settings → App updates**. [Update help](SUPPORT.md#app-updates)

## For developers

### Run the checks

Follow the [setup guide](docs/SETUP.md) for JDK 25, Android SDK 37 and Build Tools 36.0.0. From the repository root, compile Kotlin and run the unit tests without a device.

```sh
./gradlew compileDebugKotlin testDebugUnitTest
```

On Windows, use `.\gradlew.bat` in place of `./gradlew`.

### Trace a feature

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
