package com.savagetomato.ice.di

import android.content.Context
import com.savagetomato.ice.data.local.SettingsDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SettingsModule {
    @Provides
    @Singleton
    fun settings(@ApplicationContext context: Context): SettingsDataStore = SettingsDataStore(context)
}
