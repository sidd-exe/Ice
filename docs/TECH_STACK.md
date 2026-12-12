# Tools and libraries

[Developer docs](README.md) / Technology choices

The [version catalog](../gradle/libs.versions.toml) defines available coordinates. Check [app/build.gradle.kts](../app/build.gradle.kts) to see which aliases the app consumes and whether they run in production, during compilation or only in tests.

## From checkout to process

| Tool | What it does here | Where to look first |
| --- | --- | --- |
| [Gradle](https://docs.gradle.org/current/userguide/gradle_wrapper.html) and Android Gradle Plugin | The wrapper selects Gradle. AGP configures SDK levels, debug/release variants, resources, compilation and test tasks. | [Wrapper](../gradle/wrapper/gradle-wrapper.properties), [root plugins](../build.gradle.kts), [setup](SETUP.md) |
| [Kotlin](https://kotlinlang.org/docs/home.html) and [KSP](https://kotlinlang.org/docs/ksp-overview.html) | Kotlin is the app language. KSP runs processors for Room and Hilt. Fix the annotated source when generated code fails. | [App plugins and dependencies](../app/build.gradle.kts) |
| [Hilt](https://developer.android.com/training/dependency-injection/hilt-android) | Provides the database, HTTP clients, settings and repository. Qualifiers distinguish objects of the same type. | [Modules](../app/src/main/java/com/savagetomato/ice/di/), [application](../app/src/main/java/com/savagetomato/ice/IceApplication.kt) |
| [Coroutines and Flow](https://kotlinlang.org/docs/flow.html) | Suspend functions perform work. Observed rows, settings and UI choices combine into screen state. | [Data flow](DATA_FLOW.md) |

## Runtime boundaries

| Layer | Tools and connections |
| --- | --- |
| UI | [Compose](https://developer.android.com/develop/ui/compose) renders lifecycle-aware state. Navigation Compose retains destinations. Material 3 Expressive, Graphics Shapes and Haze provide controls, morphs and navigation blur. See [navigation](NAVIGATION.md) and [design](DESIGN_SYSTEM.md). |
| Persistence | [Room](https://developer.android.com/training/data-storage/room) turns DAO queries into SQLite operations and observable results. [DataStore](https://developer.android.com/topic/libraries/architecture/datastore) stores small preferences. Kotlinx Serialization handles the portable settings JSON. See [database](DATABASE.md). |
| Transport | [Retrofit](https://square.github.io/retrofit/) describes endpoints, [OkHttp](https://square.github.io/okhttp/) executes requests, Kotlinx Serialization decodes DTOs and [jsoup](https://jsoup.org/) parses HTML. Custom Tabs open judge links outside this API pipeline. See [networking](NETWORKING.md). |
| Background | [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager) persists scheduled tasks. AlarmManager can trigger time-sensitive work. Delivery checks precede Android notification posting. See [notifications](NOTIFICATIONS.md). |
| Home screen | [Glance](https://developer.android.com/develop/ui/compose/glance) translates widget content for the launcher. Its controls and update lifecycle differ from the activity's Compose tree. See [widgets](WIDGETS.md). |
| Verification | JUnit covers deterministic logic, Robolectric provides Android behavior on the JVM and Android instrumentation exercises a real SQLite upgrade. [Testing](TESTING.md) maps features to suites. |

## When a dependency changes

Trace the alias from the catalog into the module, then check its consumers. For example, an OkHttp change affects both qualified clients and HTML requests; a Compose BOM update may leave explicitly versioned libraries on their own versions. Review the resolved graph with `./gradlew :app:dependencyInsight --dependency okhttp --configuration debugRuntimeClasspath`. Compare with the [CI toolchain](../.github/actions/android/action.yml) before changing local SDK settings.

[Architecture](ARCHITECTURE.md) · [Library credits](THIRD_PARTY.md)
