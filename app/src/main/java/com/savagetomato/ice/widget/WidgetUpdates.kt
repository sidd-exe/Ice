package com.savagetomato.ice.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.savagetomato.ice.data.repository.IceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

internal object WidgetUpdates {
    val rollover = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val systemDark = MutableStateFlow(false)
    private val observing = java.util.concurrent.atomic.AtomicBoolean()
    private val providers = mapOf(
        NextContestReceiver::class.java to NextContestWidget(),
        RatingsSummaryReceiver::class.java to RatingsSummaryWidget(),
        ActivityHeatmapReceiver::class.java to ActivityHeatmapWidget(),
        RatingsChartReceiver::class.java to RatingsChartWidget(),
        RatingHeatmapReceiver::class.java to RatingHeatmapWidget()
    )

    private fun installedIds(context: Context, provider: Class<out GlanceAppWidgetReceiver>): IntArray =
        AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, provider))

    @OptIn(FlowPreview::class)
    fun observe(context: Context, repository: IceRepository, appScope: CoroutineScope) {
        if (providers.keys.none { installedIds(context, it).isNotEmpty() } || !observing.compareAndSet(false, true)) return
        appScope.launch {
            combine(
                repository.settingsFlow.map { Triple(it.themeMode, it.themePalette, it.dynamicColor) }
                    .distinctUntilChanged(),
                systemDark
            ) { appearance, dark -> appearance to dark }.collect {
                refresh(context)
            }
        }
        appScope.launch {
            combine(repository.dashboardDataFlow, repository.upcomingContestsFlow, repository.settingsFlow) {
                _, _, _ -> Unit
            }.debounce(700).collect {
                refresh(context)
            }
        }
    }
    fun onConfigurationChanged(configuration: Configuration) {
        systemDark.value = configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    suspend fun refreshNextContest(context: Context) {
        val provider = NextContestReceiver::class.java
        refreshProvider(context, provider, providers.getValue(provider))
    }

    private suspend fun refreshProvider(
        context: Context,
        provider: Class<out GlanceAppWidgetReceiver>,
        widget: IceWidget
    ) {
        val manager = GlanceAppWidgetManager(context)
        for (id in installedIds(context, provider)) {
            // The launcher owns this mapping, including IDs installed by older app versions.
            val glanceId = try {
                manager.getGlanceIdBy(id)
            } catch (_: IllegalArgumentException) {
                continue
            }
            widget.update(context, glanceId)
        }
    }

    private suspend fun refresh(context: Context) {
        for ((provider, widget) in providers) {
            refreshProvider(context, provider, widget)
        }
    }
}

class ContestWidgetRolloverWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        WidgetUpdates.rollover.value = java.time.Instant.now().epochSecond
        WidgetUpdates.refreshNextContest(applicationContext)
        return Result.success()
    }
}
