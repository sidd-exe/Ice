# Ice roadmap

[Open milestones](https://github.com/sidd-exe/Ice/milestones) · [Issues](https://github.com/sidd-exe/Ice/issues) · [Pull requests](https://github.com/sidd-exe/Ice/pulls) · [Projects](https://github.com/sidd-exe/Ice/projects)

Ice is in **alpha**. [Releases](https://github.com/sidd-exe/Ice/releases) are the installable builds. The [changelog](CHANGELOG.md) separates shipped changes from work on `dev`.

## v0.1.0 — First stable release

Track accepted work in the [v0.1.0 milestone](https://github.com/sidd-exe/Ice/milestone/1). The checks below are suggestions for testing Ice on your device. Use the linked issue searches to share your results.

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
