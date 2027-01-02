# Development setup

[Developer docs](README.md) / Setup

## What to install

| Tool | Why |
| --- | --- |
| Git and Android Studio with Android SDK Manager | Clone the project, install SDK components and run on a device |
| JDK 25 | Runs the [Gradle daemon](../gradle/gradle-daemon-jvm.properties). The Java source and target level of 11 is separate. |
| Android SDK platform `platforms;android-37.0`, Build Tools `36.0.0`, platform tools | Match the [CI setup](../.github/actions/android/action.yml). API 37 is the compile target; API 36 is the minimum device version. |
| Android 16+ device or emulator | Needed for interactive and instrumented tests only |

Use the checked-in [Gradle wrapper](../gradle/wrapper/gradle-wrapper.properties) and [version catalog](../gradle/libs.versions.toml). No separate Gradle installation, judge credentials or release signing key are needed for development.

## Compile and test

For an upstream checkout:

```sh
git clone --branch dev https://github.com/sidd-exe/Ice.git
cd Ice
```

If you plan to send a patch, follow the [fork instructions](../CONTRIBUTING.md) instead. Open the project root in Android Studio. Select JDK 25 under **Settings → Build, Execution, Deployment → Build Tools → Gradle** and sync. For a terminal build, point `JAVA_HOME` at that JDK and `ANDROID_HOME` at your SDK.

**macOS / Linux**

```sh
./gradlew compileDebugKotlin testDebugUnitTest
```

**Windows PowerShell** (adjust the installation paths; check that the bundled JBR is JDK 25)

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
& "$env:JAVA_HOME\bin\java.exe" -version
.\gradlew.bat compileDebugKotlin testDebugUnitTest
```

The first run downloads dependencies. Look for `BUILD SUCCESSFUL`, then open `app/build/reports/tests/testGithubDebugUnitTest/index.html` and `app/build/reports/tests/testFdroidDebugUnitTest/index.html`. These tasks compile and run JVM tests; they don't produce an installable APK.

## Run on Android

Select **app** and the debug variant in Android Studio, then choose your device and **Run**. Alternatively run `./gradlew installGithubDebug` with one device connected. Use `./gradlew assembleGithubDebug` for a local APK under `app/build/outputs/apk/github/debug/`. Substitute `.\gradlew.bat` in PowerShell.

The debug ID is `com.savagetomato.ice.debug`. A local debug key can differ from CI's key, so Android may refuse to update one Ice Dev build with the other. The signed release uses `com.savagetomato.ice`.

## Common setup failures

| Symptom | First check |
| --- | --- |
| SDK location not found | Check `ANDROID_HOME` or Studio's `sdk.dir` in the untracked `local.properties`. |
| `sdkmanager` not found | Install SDK Command-line Tools and use `cmdline-tools/latest/bin/sdkmanager` under the SDK directory (`sdkmanager.bat` on Windows). |
| Plugin or dependency not found | Check connectivity, proxy settings and Gradle offline mode. Retry with `--info --stacktrace` before changing pinned versions. |
| Wrong Java version | Compare `./gradlew --version` with the Studio Gradle JDK and `JAVA_HOME`. |

## First debugging session

Set a breakpoint in `refresh()` in [DashboardViewModel](../app/src/main/java/com/savagetomato/ice/ui/dashboard/DashboardViewModel.kt). Pull down on Dashboard and follow `syncAllAction(true)` into the repository. In Studio's **App Inspection → Database Inspector**, select the debug process and compare `profiles` with `rating_points` after a successful refresh. Use a test handle and keep database exports out of Git.

If the device is missing, run `adb devices`. For `unauthorized`, unlock the device and accept the USB debugging prompt. If multiple targets are online, select the intended device in Studio before debugging.

[Project map](PROJECT_STRUCTURE.md) · [Testing](TESTING.md) · [Architecture](ARCHITECTURE.md) · [Automation](CI_CD.md)
