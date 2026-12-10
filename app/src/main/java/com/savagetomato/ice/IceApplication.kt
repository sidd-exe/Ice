package com.savagetomato.ice

import android.app.Application
import android.content.res.Configuration
import com.savagetomato.ice.di.AppContainer
import com.savagetomato.ice.widget.WidgetUpdates

class IceApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.warmUpCaches()
        WidgetUpdates.onConfigurationChanged(resources.configuration)
        WidgetUpdates.observe(this, container)
    }
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        WidgetUpdates.onConfigurationChanged(newConfig)
    }
}