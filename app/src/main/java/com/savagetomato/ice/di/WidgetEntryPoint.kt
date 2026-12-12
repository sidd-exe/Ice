package com.savagetomato.ice.di

import android.content.Context
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.notification.ContestNotificationScheduler
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun repository(): IceRepository
    fun scheduler(): ContestNotificationScheduler
    @ApplicationScope fun applicationScope(): CoroutineScope
}

internal fun Context.widgetDependencies(): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(this, WidgetEntryPoint::class.java)
