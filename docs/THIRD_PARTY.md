# Third-party software

Ice is an independent [GPLv3](../LICENSE) app. The services below operate separately and retain their own terms, names and marks.

## Data sources

| Service | How Ice uses it |
| --- | --- |
| [Codeforces API](https://codeforces.com/apiHelp) | Public profiles, ratings, submissions, problems and contests |
| [AtCoder](https://atcoder.jp/) | Public user history, contest pages and links to tasks and registration |
| [AtCoder Problems](https://github.com/kenkoooo/AtCoderProblems) | Problem catalog, difficulty estimates and submission data |

See [Privacy](PRIVACY.md) for request details and [remote clients](../app/src/main/java/com/savagetomato/ice/data/remote/) for implementation.

## Selected libraries

Dependencies retain their own licenses. See the [version catalog](../gradle/libs.versions.toml) and [app dependencies](../app/build.gradle.kts) for versions and build scopes.

| Dependency | License |
|---|---|
| [AndroidX / Jetpack](https://github.com/androidx/androidx) | Apache-2.0 |
| [Dagger / Hilt](https://github.com/google/dagger) | Apache-2.0 |
| [Kotlin Coroutines](https://github.com/Kotlin/kotlinx.coroutines) and [Serialization](https://github.com/Kotlin/kotlinx.serialization) | Apache-2.0 |
| [OkHttp](https://github.com/square/okhttp) and [Retrofit](https://github.com/square/retrofit) | Apache-2.0 |
| [jsoup](https://github.com/jhy/jsoup) | MIT |
| [Haze](https://github.com/chrisbanes/haze) | Apache-2.0 |
| [JUnit 4](https://github.com/junit-team/junit4) (tests) | EPL-1.0 |
| [Robolectric](https://github.com/robolectric/robolectric) (tests) | MIT |
