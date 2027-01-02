# Building Ice for F-Droid

The GitHub and F-Droid flavors share the application ID `com.savagetomato.ice`. Android requires compatible signatures for an in-place upgrade. A build signed by F-Droid may require uninstalling a GitHub installation first. Uninstalling deletes local data, including practice history and reminders. A settings export only covers settings.

## Build from source

Use the [SDK setup](SETUP.md) with OpenJDK 25, Android platform 37.0 and Build Tools 36.0.0. Set `ANDROID_HOME` and `JAVA_HOME`. A clean checkout needs no signing secrets or local properties file.

```sh
./gradlew compileDebugKotlin testDebugUnitTest
./gradlew lintGithubDebug lintFdroidDebug lintGithubRelease lintFdroidRelease
./gradlew assembleFdroidRelease
./gradlew :app:dependencies --configuration fdroidReleaseRuntimeClasspath
```

Find the unsigned APK under `app/build/outputs/apk/fdroid/release/`. Use `assembleGithubRelease` for the [GitHub release process](RELEASING.md). The aggregate `assembleRelease` builds both.

Only [GitHub sources](../app/src/github/) include release discovery, download workers, installation code, update notifications and the update file provider. The [F-Droid sources](../app/src/fdroid/) keep diagnostics and explain where to obtain updates. Settings exports remain portable. Imported update preferences cannot trigger transfers on F-Droid.

## Submission draft

Prepare `metadata/com.savagetomato.ice.yml` in [fdroiddata](https://gitlab.com/fdroid/fdroiddata) after tagging a release containing the flavor. Replace the placeholders with the released version and its full commit hash. Confirm the license identifier, source asset rights, build server toolchain, service anti-features and version code before submission. The [store listing](../fastlane/metadata/android/en-US/) lives in this repository.

```yaml
Categories:
  - Science & Education
License: GPL-3.0-only
SourceCode: https://github.com/sidd-exe/Ice
IssueTracker: https://github.com/sidd-exe/Ice/issues
Changelog: https://github.com/sidd-exe/Ice/blob/main/CHANGELOG.md
RepoType: git
Repo: https://github.com/sidd-exe/Ice.git

Builds:
  - versionName: REPLACE_VERSION
    versionCode: REPLACE_CODE
    commit: REPLACE_COMMIT
    subdir: app
    gradle:
      - fdroid
```

Run F-Droid lint, source scanning and a clean server build against the tagged revision. Compare independent unsigned builds with the same toolchain before claiming [reproducibility](https://f-droid.org/en/docs/Reproducible_Builds/). For a build signed by F-Droid, leave upstream signing out of the recipe.
