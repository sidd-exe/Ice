package com.savagetomato.ice

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.savagetomato.ice.data.local.MIGRATION_1_2
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContestReminderMigrationTest {
    @Test
    fun existingBellsSurviveCacheRemovalAfterUpgrade() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "reminder-migration-${UUID.randomUUID()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        fun open(callback: SupportSQLiteOpenHelper.Callback) = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(callback).build()
        )

        try {
            open(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE contests (
                            id TEXT NOT NULL PRIMARY KEY, platform TEXT NOT NULL, name TEXT NOT NULL,
                            startTimeSeconds INTEGER NOT NULL, durationSeconds INTEGER NOT NULL,
                            registerUrl TEXT NOT NULL, ratedRange TEXT, isReminderScheduled INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL("INSERT INTO contests VALUES ('cf_1','CODEFORCES','Round',1000,7200,'',NULL,1)")
                    db.execSQL("INSERT INTO contests VALUES ('cf_2','CODEFORCES','Other',2000,7200,'',NULL,0)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).use { it.writableDatabase }

            open(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) = error("Expected an upgrade")

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    MIGRATION_1_2.migrate(db)
                }
            }).use { helper ->
                val db = helper.writableDatabase
                db.execSQL("DELETE FROM contests")
                db.query("SELECT id, startTimeSeconds FROM contest_reminders").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("cf_1", cursor.getString(0))
                    assertEquals(1000L, cursor.getLong(1))
                    assertFalse(cursor.moveToNext())
                }
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
