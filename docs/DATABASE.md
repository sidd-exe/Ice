# Persistence and migrations

[Developer docs](README.md) / [Architecture](ARCHITECTURE.md) / Storage

Use **Room** for collections, transactions and observations, **DataStore** for preference values and freshness markers, and the **settings JSON** for portable preferences. A database upgrade does not update a user's exported file.

## Room schema

[IceDatabase](../app/src/main/java/com/savagetomato/ice/data/local/IceDatabase.kt) registers the entities and DAO accessors. [DatabaseModule](../app/src/main/java/com/savagetomato/ice/di/DatabaseModule.kt) opens `ice.db` with write-ahead logging and registers migrations. Read [Entities.kt](../app/src/main/java/com/savagetomato/ice/data/local/Entities.kt) for column types and [IceDaos.kt](../app/src/main/java/com/savagetomato/ice/data/local/IceDaos.kt) for query ordering and replacement rules.

```mermaid
erDiagram
    profiles ||..o{ rating_points : platform
    profiles ||..o{ solved_problems : platform
    profiles ||..o{ attempted_problems : platform
    catalog_contests ||..o{ catalog_problems : contestId
    catalog_problems o|..o{ practice_queue : problemId
    catalog_problems o|..o{ practice_history : problemId
    catalog_problems o|..o| revisit_problems : problemId
    contests o|..o| contest_reminders : id
```

These are logical associations, not SQLite foreign keys. Saved problems and reminders must still be usable after catalog rows disappear. `problem_difficulties` is a separate lookup by `problemId`.

| Tables | Primary key | Additional indexed columns |
| --- | --- | --- |
| `profiles` | `platform` (one current profile per judge) | None |
| `rating_points`, `solved_problems`, `contests`, `contest_reminders` | `id` | None |
| `problem_difficulties` | `problemId` | None |
| `catalog_contests`, `attempted_problems` | `id` | `platform` |
| `catalog_problems` | `id` | `platform`, `contestId` |
| `practice_queue` | `id` | `assignedDate`, `platform` |
| `practice_history` | `id` | `completedDate`, `platform`, `source` |
| `revisit_problems` | `problemId` | `platform`, `mastered` |

## Write boundaries

- [SyncStore.replaceUser](../app/src/main/java/com/savagetomato/ice/data/local/SyncStore.kt) updates ratings, solves, attempts and the profile together for a platform. Fetch and validate the full response **before** entering the transaction. A failed request must not look like a valid empty collection.
- `ContestDao.setReminder` maintains the bell and its durable snapshot. `replacePreservingReminders` restores flags when replacing the upcoming list. If a contest vanishes, inspect `contest_reminders` before treating the bell as lost.
- `SyncStore.clearCache()` drops cached judge, difficulty and catalog data. It leaves practice queue, history, bookmarks and reminders intact. Don't attach cascading deletes from those records to replaceable rows.

To investigate a missing bell in Database Inspector, start from the durable side:

```sql
SELECT r.id, r.startTimeSeconds, c.isReminderScheduled
FROM contest_reminders AS r
LEFT JOIN contests AS c ON c.id = r.id
ORDER BY r.startTimeSeconds;
```

A null flag means there's no corresponding cached contest. Check [delivery](NOTIFICATIONS.md) separately.

## Change the schema

1. Update the entity, DAO and `IceDatabase` registration. Increment the database version. Provide an accessor and a Hilt binding if injecting the DAO directly.
2. Implement and register an explicit migration. `MIGRATION_1_2` creates `contest_reminders` and copies previously scheduled contests. Preserve old rows and verify default values, nullability and index names.
3. Extend the [device migration test](../app/src/androidTest/java/com/savagetomato/ice/ContestReminderMigrationTest.kt) with representative old rows and assert the result after upgrading and clearing replaceable cache data. Cover fresh creation as well. Use `SyncStoreTest` for transaction failures.

## Change a preference

Start in [UserSettings](../app/src/main/java/com/savagetomato/ice/domain/model/UserSettings.kt) and [SettingsDataStore](../app/src/main/java/com/savagetomato/ice/data/local/SettingsDataStore.kt). Define behavior for an absent key, expose the update through the appropriate ViewModel and test a relaunch. For portable values, update both conversions in [SettingsBackup](../app/src/main/java/com/savagetomato/ice/domain/model/SettingsBackup.kt) and round-trip an older export in `SettingsBackupTest`. Check [backup exclusions](../app/src/main/res/xml/data_extraction_rules.xml) when adding a file.

[Testing](TESTING.md) · [Privacy](../PRIVACY.md)
