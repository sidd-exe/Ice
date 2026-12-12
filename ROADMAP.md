# Ice roadmap

[Open milestones](https://github.com/sidd-exe/Ice/milestones) · [Issues](https://github.com/sidd-exe/Ice/issues) · [Pull requests](https://github.com/sidd-exe/Ice/pulls) · [Projects](https://github.com/sidd-exe/Ice/projects)

Ice is in **alpha**. [Releases](https://github.com/sidd-exe/Ice/releases) are the installable builds. The [changelog](CHANGELOG.md) separates shipped changes from work on `dev`.

## What would make Ice ready for daily use?

These are proposed checks for the first stable release. Follow the linked issue searches to see reported problems and contribute results from your device.

| Area | A useful result |
| --- | --- |
| [Contest reminders](https://github.com/sidd-exe/Ice/issues?q=is%3Aissue+reminder) | A bell survives an update and fires once, including after a time-zone change. |
| [Sync](https://github.com/sidd-exe/Ice/issues?q=is%3Aissue+sync) | A failed refresh leaves the last complete profile usable. Switching handles doesn't show the previous user's data. |
| [Practice](https://github.com/sidd-exe/Ice/issues?q=is%3Aissue+practice) | A short daily session works on either judge, from picking a problem to verifying the solve. |
| [Accessibility](https://github.com/sidd-exe/Ice/issues?q=is%3Aissue+accessibility) | Practice, contest bells and setup work with large text, TalkBack and reduced motion. |

## How to follow a release

1. [File a focused issue](https://github.com/sidd-exe/Ice/issues/new/choose) or add reproduction details to an existing one.
2. Maintainers group accepted work under a [milestone](https://github.com/sidd-exe/Ice/milestones). Open it to see the remaining issues and PRs. A project board can show work in progress across milestones.
3. Check the [difference between the main and development branches](https://github.com/sidd-exe/Ice/compare/main...dev). After testing, maintainers [prepare a version and publish a signed APK](docs/RELEASING.md).

The [first stable release milestone](https://github.com/sidd-exe/Ice/milestone/1) was named `v0.0.1`. That number predates the current alpha series. Treat it as a planning label; the release workflow requires a version newer than the highest published tag.
