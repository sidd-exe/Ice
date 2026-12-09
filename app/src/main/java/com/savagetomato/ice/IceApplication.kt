package com.savagetomato.ice

import android.app.Application
import com.savagetomato.ice.di.AppContainer

class IceApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.warmUpCaches()
    }
}
