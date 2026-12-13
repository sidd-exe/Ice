# GitHub Actions in Ice

[Docs](README.md) / Automation · [All runs](https://github.com/sidd-exe/Ice/actions)

## Which check should I open?

| Workflow | Trigger | Result |
| --- | --- | --- |
| [Android CI](../.github/workflows/android-ci.yml) | Any branch push, PR or manual dispatch | `verify` compiles Kotlin and runs JVM tests. |
| [Ice Nightly](../.github/workflows/nightly.yml) | Daily 00:00 UTC or manual on `main` | Compare `dev` to `nightly`, then test, build and publish a signed prerelease if changed. |
| [Android quality](../.github/workflows/quality.yml) | Monday 04:23 UTC on the default branch, or manually | Debug lint, JVM tests and unit-test coverage; no hosted emulator job |
| [Plan milestone](../.github/workflows/milestone.yml) | Manual, `main` only | Creates missing labels and a milestone for the supplied title and goal. An existing title is reused, even if closed. |
| [Prepare release](../.github/workflows/release-prepare.yml) | Manual, `main` only | Tests the version bump and opens `release/<tag>` → `main` for review. |
| [Publish Ice](../.github/workflows/android-release.yml) | Push a `v*` tag | Validates the source, runs tests and release lint, then signs and publishes an APK with checksums. |

```mermaid
flowchart LR
    PR[Pull request] --> Verify[Compile and test]
    Push[Push to dev or main] --> Verify
    Schedule[00:00 UTC] -->|new dev commits| Nightly[Test and sign Ice Nightly]
    Nightly --> Rolling[Rolling nightly prerelease]
    Main[Reviewed main] -->|manual| Prepare[Version PR]
    Prepare -->|merge and tag| Validate[Check tag and run release tests]
    Validate -->|production| Sign[Sign and verify APK]
    Sign --> Release[GitHub Release]
```

**Two CI runs for one change?** A branch push tests that branch. A PR run checks the proposed merge. They have different Git refs; a newer CI run cancels only an older run for the same ref. Scheduled quality checks are separate. [Dependabot](../.github/dependabot.yml) checks Gradle and GitHub Actions dependencies weekly.

## Find a build or report

Sign into GitHub, open [Actions](https://github.com/sidd-exe/Ice/actions), select the workflow and match the branch and commit. Open the run summary, scroll to **Artifacts**, download and extract the ZIP.

| Artifact | Retention | Contents |
| --- | ---: | --- |
| `nightly-mapping` | 30 days | Nightly mapping for deobfuscating stack traces |
| `debug-unit-tests` | 14 days | Open `index.html` for individual JVM results. |
| `android-quality` | 30 days | Debug lint, tests and unit coverage reports |
| `unsigned-release` | 1 day | Intermediate APK and release notes for the signing job |
| `release-diagnostics` | 30 days | Release diagnostics for maintainers |

For normal installation use the signed APK under [Releases](https://github.com/sidd-exe/Ice/releases). For Nightly and production credentials see [Release setup](RELEASING.md).

## Diagnose a failure

- **Compilation or tests:** Open the first failed step, then [reproduce locally](TESTING.md). A failure before tests start can leave no report to upload.
- **Device and startup checks:** CI does not run connected emulator tests. Run the [manual Android checks](TESTING.md#android-specific-checks) when relevant. The optional [emulator script](../.github/scripts/emulator-quality.sh) remains available for a connected local test device/emulator; it builds and installs an APK, runs connected tests and samples startup. In Bash, set `GITHUB_STEP_SUMMARY` to a writable file outside the repository before invoking it. It is not invoked by Android quality.
- **Publication:** Check ancestry, version fields, release notes and the `production` environment in that order. Follow the [release runbook](RELEASING.md) before retrying.
