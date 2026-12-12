package com.savagetomato.ice

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.room.Room
import com.savagetomato.ice.data.local.CatalogContestEntity
import com.savagetomato.ice.data.local.CatalogProblemEntity
import com.savagetomato.ice.data.local.ContestEntity
import com.savagetomato.ice.data.local.IceDatabase
import com.savagetomato.ice.data.local.MIGRATION_1_2
import com.savagetomato.ice.data.local.SyncStore
import com.savagetomato.ice.domain.model.Platform
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, manifest = Config.NONE)
class SyncStoreTest {
    private lateinit var db: IceDatabase

    @Before
    fun open() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), IceDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun close() = db.close()

    @Test
    fun upgradeValidatesRoomSchemaAndImportsOnlyEnabledBells() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val name = "upgrade-test.db"
        fun openDatabase() = Room.databaseBuilder(app, IceDatabase::class.java, name)
            .addMigrations(MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        val contest = ContestEntity("cf_1", "CODEFORCES", "Round", 1000, 7200, "", null, true)
        try {
            // Version 1 had the same tables except for the independent reminder snapshots.
            val original = openDatabase()
            try {
                original.contestDao().insertAll(listOf(contest, contest.copy(id = "cf_2", isReminderScheduled = false)))
                original.openHelper.writableDatabase.apply {
                    execSQL("DROP TABLE contest_reminders")
                    execSQL("DROP TABLE room_master_table")
                    version = 1
                }
            } finally {
                original.close()
            }
            val upgraded = openDatabase()
            try {
                val dao = upgraded.contestDao()
                assertEquals(2, dao.getAll().size)
                assertEquals(1000L, dao.getReminder("cf_1")?.startTimeSeconds)
                assertNull(dao.getReminder("cf_2"))
            } finally {
                upgraded.close()
            }
        } finally {
            app.deleteDatabase(name)
        }
    }

    @Test
    fun failedProblemInsertRollsBackContestAndProblemReplacements() = runBlocking {
        val platform = Platform.CODEFORCES
        val contest = CatalogContestEntity("cf_1", "1", platform.name, "First", 1000, "Div. 2")
        val problem = CatalogProblemEntity("cf_1_A", platform.name, "cf_1", "1", "A", "Old", 800, "", "")
        val store = SyncStore(db)
        store.replaceCatalog(platform, listOf(contest), listOf(problem))
        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER reject_insert BEFORE INSERT ON catalog_problems " +
                "BEGIN SELECT RAISE(ABORT, 'simulated write failure'); END"
        )

        val failure = runCatching {
            store.replaceCatalog(platform, listOf(contest.copy(title = "New")), listOf(problem.copy(title = "New")))
        }.exceptionOrNull()
        assertTrue("Expected SQLite failure, got $failure", failure is SQLiteException)
        assertEquals(listOf(contest), db.catalogContestDao().getAll())
        assertEquals(listOf(problem), db.catalogProblemDao().getAll())
    }

    @Test
    fun bellSurvivesCacheClearTracksPostponementAndStaysOffAfterRemoval() = runBlocking {
        val dao = db.contestDao()
        val contest = ContestEntity("cf_1", "CODEFORCES", "First", 1000, 7200, "", null, false)
        dao.insertAll(listOf(contest))
        dao.setReminder(contest, true)
        SyncStore(db).clearCache()
        assertNull(dao.getById(contest.id))
        assertEquals(1000L, dao.getReminder(contest.id)?.startTimeSeconds)
        dao.replacePreservingReminders(listOf(contest.copy(startTimeSeconds = 2000)), 500)
        assertEquals(2000L, dao.getReminder(contest.id)?.startTimeSeconds)
        val belled = checkNotNull(dao.getById(contest.id))
        assertTrue(belled.isReminderScheduled)
        dao.setReminder(belled, false)
        dao.replacePreservingReminders(listOf(belled), 600)
        assertNull(dao.getReminder(contest.id))
        assertEquals(false, dao.getById(contest.id)?.isReminderScheduled)
    }
}
