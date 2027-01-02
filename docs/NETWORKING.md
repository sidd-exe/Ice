# Judge clients and synchronization

[Developer docs](README.md) / [Data flow](DATA_FLOW.md) / Networking

## Pick the upstream source

| Client | Data | Important distinction |
| --- | --- | --- |
| [CodeforcesApi](../app/src/main/java/com/savagetomato/ice/data/remote/CodeforcesApi.kt) | `user.info`, `user.rating`, `user.status`, `contest.list`, `problemset.problems` | Validate the Codeforces response envelope as well as HTTP status. |
| [AtCoderApi](../app/src/main/java/com/savagetomato/ice/data/remote/AtCoderApi.kt) | `users/{handle}/history/json` | Rated history alone cannot establish that an unrated handle is invalid. |
| [AtCoderContestScraper](../app/src/main/java/com/savagetomato/ice/data/remote/AtCoderContestScraper.kt) | Upcoming contests and profile existence | Parses website responses. Inspect the returned HTML when selectors stop matching. |
| [KenkooooApi](../app/src/main/java/com/savagetomato/ice/data/remote/KenkooooApi.kt) | AtCoder Problems submissions, contest catalog, merged problems and difficulty models | Model estimates can be absent. Keep unknown difficulty distinct from zero. |

## Request path

[UpdateRepository](../app/src/github/java/com/savagetomato/ice/update/UpdateRepository.kt) uses the English client independently of judge synchronization. GitHub builds check on every launch unless disabled. A snapshot keyed by installed code and channel restores downloads offline. Manual checks also revalidate with GitHub. Ignore drafts and unrecognized tags. **Release** excludes `prerelease: true`; **Pre-release** includes both. Compare versions numerically, using suffixes for ordering within a version.

[UpdateDownloadWorker](../app/src/github/java/com/savagetomato/ice/update/UpdateDownloadWorker.kt) streams the APK to a temporary file in private cache, enforces the advertised size and a 256 MiB cap, and verifies GitHub’s SHA-256 asset digest, package ID, version, increasing code and installed signer set before promoting the file. Ice repeats verification before granting the Android installer read access. Transient network failures use WorkManager backoff for up to two retries. Transfers restart from zero. Missing assets, failed verification and insufficient storage require user action.

[NetworkModule](../app/src/main/java/com/savagetomato/ice/di/NetworkModule.kt) builds an OkHttp client with a 20 MiB disk cache, then derives qualified clients. [LanguageInterceptors](../app/src/main/java/com/savagetomato/ice/data/remote/LanguageInterceptors.kt) sets English headers and adds `lang=en` to Codeforces requests. Retrofit uses the appropriate base URL and Kotlinx Serialization converter. The scraper uses the English client directly.

```mermaid
flowchart LR
    R[IceRepository] --> API[Retrofit service]
    API --> HTTP[Qualified OkHttp client]
    R --> HTML[AtCoder scraper]
    HTML --> HTTP
    HTTP -->|JSON| DTO[Serializable DTOs]
    HTTP -->|HTML| Parse[jsoup]
    Parse --> Map[Validate and map]
    DTO --> Map
    Map --> DB[Local snapshot]
```

Contest refreshes share a mutex across workers and screens. Each refresh checks freshness after acquiring it. A partial success preserves the failed judge’s rows and clears contest freshness so the next request can retry. AtCoder must return a recognizable upcoming table. An empty body is valid, while malformed rows fail the response. Cancelling a scrape also cancels its HTTP call.

## Why doesn't a refresh make a request?

[IceRepository](../app/src/main/java/com/savagetomato/ice/data/repository/IceRepository.kt) checks **application freshness** independently from OkHttp's response cache.

| Operation | Normal reuse window | What to inspect |
| --- | --- | --- |
| `syncAll`, `syncContestCache` | 15 minutes | Overall and contest timestamps are distinct. A forced refresh bypasses these age checks. |
| `syncPracticeCatalog` | 24 hours | Check the requested platform, cached rows and language migration state. |
| `getProblemDifficultyMap` | 24 hours | Check whether a nonempty local model map is available. |

`syncAll` can force a catalog language refresh after a settings version change. This is a data refresh, not a Room schema migration. A repository force flag alone does not disable HTTP caching.

`fetchAtCoderHistory` scans batches of 500 from epoch zero. Full pages overlap at the last second to include simultaneous submissions. A short page completes the scan. A stalled cursor or failed request aborts the refresh before replacing cached data. Keep the first acceptance regardless of contest time and keep attempts only for unsolved problems. [Practice verification](PRACTICE_ENGINE.md) checks both judges.

## Adding an endpoint

1. Put the request in the appropriate service, next to its DTOs. For a new host, wire the base URL and client in `NetworkModule`. Don't pass an activity into the client.
2. Map optional fields and IDs before writing. Keep seconds and milliseconds explicit. Decide what a legitimate empty result means and which existing data should survive a failure.
3. Use [cancellation-safe helpers](../app/src/main/java/com/savagetomato/ice/domain/util/CoroutineSafety.kt) in suspending error paths. Keep retries bounded in [background work](../app/src/main/java/com/savagetomato/ice/notification/BackgroundWork.kt).
4. Exercise a valid response, a missing field, malformed input and cancellation with local fixtures. Check `CodeforcesEnglishInterceptorTest`, `SyncStoreTest` and `BackgroundFailureTest` for related coverage. Document any new data destination in [Privacy](../PRIVACY.md).
