# Ice developer handbook

[Repository](../README.md) · [Contributing](../CONTRIBUTING.md) · [F-Droid builds](FDROID.md) · [Open issues](https://github.com/sidd-exe/Ice/issues) · [Milestones](https://github.com/sidd-exe/Ice/milestones)

**First checkout?** [Set up the Android project](SETUP.md), then trace [a dashboard refresh](DATA_FLOW.md#dashboard-refresh) from a Compose event to the database and back. The [project map](PROJECT_STRUCTURE.md) links each task to the files you'll edit.

## Choose a starting point

| Question | Read |
| --- | --- |
| What runs at startup, and who owns state? | [Architecture](ARCHITECTURE.md) · [Tools and libraries](TECH_STACK.md) |
| How do requests turn into screen updates? | [Data flow](DATA_FLOW.md) · [Networking](NETWORKING.md) · [Database](DATABASE.md) |
| How do I add a screen or reusable control? | [Navigation](NAVIGATION.md) · [Design system](DESIGN_SYSTEM.md) |
| Why did a particular problem enter the queue? | [Practice engine](PRACTICE_ENGINE.md) |
| What happens when someone taps a contest bell? | [Notifications](NOTIFICATIONS.md) · [Widgets](WIDGETS.md) |
| What should I run before opening a PR? | [Testing](TESTING.md) · [GitHub Actions](CI_CD.md) |
| How does a change reach a signed release? | [Release runbook](RELEASING.md) · [Changelog](../CHANGELOG.md) |

## Before changing a contract

- **Public data:** Check [service ownership](THIRD_PARTY.md) and [privacy disclosures](../PRIVACY.md) before introducing a network destination or exporting a new field.
- **Stored data:** A Room migration, a DataStore preference default and a JSON backup change solve different compatibility problems. Start with [storage boundaries](DATABASE.md).
- **UI behavior:** Check the [engineering rules](../AGENTS.md) and test an existing back stack, not just a fresh launch.

Paths and examples follow the branch you're reading. Use GitHub's tag picker to inspect an older build.
