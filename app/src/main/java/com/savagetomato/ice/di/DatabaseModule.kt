package com.savagetomato.ice.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.savagetomato.ice.data.local.CatalogContestDao
import com.savagetomato.ice.data.local.IceDatabase
import com.savagetomato.ice.data.local.MIGRATION_1_2
import com.savagetomato.ice.data.local.PracticeHistoryDao
import com.savagetomato.ice.data.local.PracticeQueueDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): IceDatabase = Room.databaseBuilder(
        context,
        IceDatabase::class.java,
        "ice.db"
    )
        .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
        .addMigrations(MIGRATION_1_2)
        .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
        .build()

    @Provides
    fun practiceQueueDao(database: IceDatabase): PracticeQueueDao = database.practiceQueueDao()

    @Provides
    fun practiceHistoryDao(database: IceDatabase): PracticeHistoryDao = database.practiceHistoryDao()

    @Provides
    fun catalogContestDao(database: IceDatabase): CatalogContestDao = database.catalogContestDao()
}
