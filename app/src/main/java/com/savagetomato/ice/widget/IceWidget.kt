package com.savagetomato.ice.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.glance.action.Action
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.unit.ColorProvider
import com.savagetomato.ice.domain.model.PlatformProfile
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.layout.Row
import kotlinx.coroutines.withTimeoutOrNull
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.ColorFilter
import androidx.glance.layout.ContentScale
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.savagetomato.ice.MainActivity
import com.savagetomato.ice.R
import com.savagetomato.ice.di.widgetDependencies
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.DashboardData
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.domain.model.UserSettings
import com.savagetomato.ice.domain.model.resolveRatingRange
import com.savagetomato.ice.ui.navigation.IceRoutes
import com.savagetomato.ice.ui.theme.paletteSpecFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class WidgetKind(val title: String) {
    NEXT("Next Up Contest"), SUMMARY("Ratings Summary"), ACTIVITY("Activity"),
    RATINGS("Ratings"), DIFFICULTY("Rating Heatmap")
}

class NextContestReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = NextContestWidget()
}
class RatingsSummaryReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = RatingsSummaryWidget()
}
class ActivityHeatmapReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = ActivityHeatmapWidget()
}
class RatingsChartReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = RatingsChartWidget()
}
class RatingHeatmapReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = RatingHeatmapWidget()
}

class NextContestWidget : IceWidget(WidgetKind.NEXT)
class RatingsSummaryWidget : IceWidget(WidgetKind.SUMMARY)
class ActivityHeatmapWidget : IceWidget(WidgetKind.ACTIVITY)
class RatingsChartWidget : IceWidget(WidgetKind.RATINGS)
class RatingHeatmapWidget : IceWidget(WidgetKind.DIFFICULTY)

// Glance uses the concrete widget class when resolving provider IDs for updates.
sealed class IceWidget(private val kind: WidgetKind) : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dependencies = context.widgetDependencies()
        val repository = dependencies.repository()
        WidgetUpdates.observe(context.applicationContext, repository, dependencies.applicationScope())
        val card = when (kind) {
            WidgetKind.ACTIVITY -> "activity_heatmap"
            WidgetKind.RATINGS -> "rating_progression"
            WidgetKind.DIFFICULTY -> "rating_heatmap"
            else -> null
        }
        val open = widgetIntent(context, if (kind == WidgetKind.NEXT) IceRoutes.DEST_CONTESTS else IceRoutes.DEST_DASHBOARD, card)
        provideContent {
            val settings by repository.settingsFlow.collectAsState(UserSettings())
            val systemDark by WidgetUpdates.systemDark.collectAsState()
            val dark = when (settings.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemDark
            }
            val palette = paletteSpecFor(settings.themePalette)
            val scheme = when {
                settings.dynamicColor && dark -> dynamicDarkColorScheme(context)
                settings.dynamicColor -> dynamicLightColorScheme(context)
                dark -> palette.dark
                else -> palette.light
            }
            val background = scheme.surfaceContainerLow
            GlanceTheme(colors = ColorProviders(light = scheme, dark = scheme)) {
                Column(
                    GlanceModifier.fillMaxSize().background(ColorProvider(background))
                        .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                        .padding(14.dp).clickable(actionStartActivity(open))
                ) {
                    when (kind) {
                        WidgetKind.NEXT -> {
                            val contests by repository.upcomingContestsFlow.collectAsState(emptyList())
                            val revision by WidgetUpdates.rollover.collectAsState()
                            val now = Instant.now().epochSecond
                            val preview = ContestWidgetSchedule.preview(context, now)
                            val contest = upcomingContest(preview?.first ?: contests, now)
                            val boundary = contest?.startTimeSeconds ?: preview?.second
                            LaunchedEffect(boundary, revision) {
                                if (boundary == null) return@LaunchedEffect
                                ContestWidgetSchedule.schedule(context, boundary, preview != null)
                                val wait = boundary * 1000L - System.currentTimeMillis()
                                if (wait <= 45_000L) {
                                    kotlinx.coroutines.delay(wait)
                                    WidgetUpdates.tick()
                                }
                            }
                            key(boundary, revision) {
                                ContestContent(context, contest, scheme)
                            }
                        }
                        else -> {
                            val dashboard = repository.dashboardDataFlow.collectAsState(null).value
                            if (dashboard == null || dashboard.cfHandle != settings.cfHandle ||
                                dashboard.acHandle != settings.acHandle
                            ) {
                                Label(kind.title, 19, true)
                                Gap(5)
                                Label("Loading saved data", color = GlanceTheme.colors.onSurfaceVariant)
                            } else {
                                key(dashboard.cfHandle, dashboard.acHandle) {
                                    if (kind == WidgetKind.SUMMARY) SummaryContent(context, dashboard, scheme)
                                    else ChartContent(context, kind, dashboard, scheme)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun Label(
    text: String,
    size: Int = 13,
    bold: Boolean = false,
    color: ColorProvider = GlanceTheme.colors.onSurface,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text,
        maxLines = maxLines,
        style = TextStyle(color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    )
}

@Composable
private fun Badge(text: String, fill: ColorProvider, ink: ColorProvider) {
    Box(GlanceModifier.background(fill).cornerRadius(100.dp).padding(horizontal = 8.dp, vertical = 4.dp)) {
        Label(text, 11, true, ink, maxLines = 1)
    }
}

@Composable
private fun Gap(size: Int) = Spacer(GlanceModifier.height(size.dp))




@Composable
private fun ContestContent(context: Context, contest: Contest?, scheme: ColorScheme) {
    val colors = GlanceTheme.colors
    if (contest == null) {
        Label("Next contest", 19, true)
        Gap(6)
        Label("No upcoming contests", color = colors.onSurfaceVariant)
        return
    }

    val size = LocalSize.current
    val wide = size.width >= 282.dp
    val compact = size.height < if (wide) 176.dp else 202.dp
    val tall = size.height >= 252.dp
    val start = Instant.ofEpochSecond(contest.startTimeSeconds)
    val localStart = start.atZone(ZoneId.systemDefault())
    val platform = if (contest.platform == Platform.CODEFORCES) "Codeforces" else "AtCoder"
    val ticketFront = GlanceModifier.fillMaxWidth()
    val frontModifier = when {
        wide && size.height >= 195.dp -> ticketFront.height(size.height - 99.dp)
        tall -> ticketFront.height(size.height - 142.dp)
        else -> ticketFront
    }

    Row(
        frontModifier.background(colors.secondaryContainer)
            .cornerRadius(if (tall) 24.dp else 17.dp)
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 5.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(GlanceModifier.defaultWeight()) {
            if (!compact || wide) {
                Label(platform, 10, true, colors.onSecondaryContainer, maxLines = 1)
                Gap(3)
            }
            Label(
                contest.name,
                if (tall) 21 else if (compact) 14 else 17,
                true, colors.onSecondaryContainer, maxLines = if (compact && !wide) 1 else 2
            )
            if (!compact) {
                Gap(4)
                val time = localStart.format(DateTimeFormatter.ofPattern("HH:mm"))
                Label("$time · ${contest.durationSeconds / 60} min", 11, color = colors.onSecondaryContainer, maxLines = 1)
                if (tall && wide) {
                    Gap(7)
                    Badge(contest.resolveRatingRange().label, colors.surface, colors.onSurfaceVariant)
                }
            }
        }
        if (wide || !compact) {
            Spacer(GlanceModifier.width(8.dp))
            Column(
                GlanceModifier.width(if (tall) 53.dp else 44.dp).background(colors.surface)
                    .cornerRadius(12.dp).padding(vertical = if (compact) 4.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Label(localStart.format(DateTimeFormatter.ofPattern("MMM")), 10, true, colors.onSurfaceVariant)
                Label(localStart.dayOfMonth.toString(), if (tall) 27 else 20, true, colors.primary)
            }
        }
    }

    Image(
        ImageProvider(R.drawable.widget_ticket_perforation),
        contentDescription = null,
        modifier = GlanceModifier.fillMaxWidth().height(if (compact) 7.dp else 11.dp),
        contentScale = ContentScale.FillBounds,
        colorFilter = ColorFilter.tint(ColorProvider(scheme.outlineVariant))
    )

    val width = size.width.value - 28
    val showActions = size.height >= if (wide) 176.dp else 240.dp
    if (wide && showActions) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ContestClock(context, start, scheme, width - 112, tall, GlanceModifier.defaultWeight())
            Spacer(GlanceModifier.width(6.dp))
            ContestActions(contest)
        }
    } else {
        ContestClock(context, start, scheme, width, tall, GlanceModifier.fillMaxWidth())
        if (showActions) {
            Gap(5)
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(GlanceModifier.defaultWeight()) {
                    Label(contest.resolveRatingRange().label, 10, true, colors.onSurfaceVariant, maxLines = 2)
                }
                Spacer(GlanceModifier.width(4.dp))
                ContestActions(contest)
            }
        } else if (compact && !wide) {
            Gap(4)
            Label(localStart.format(DateTimeFormatter.ofPattern("MMM d · HH:mm")), 10, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun ContestClock(
    context: Context,
    start: Instant,
    scheme: ColorScheme,
    width: Float,
    tall: Boolean,
    modifier: GlanceModifier
) {
    val remaining = (start.toEpochMilli() - System.currentTimeMillis()).coerceAtLeast(0L)
    val clockSize = countdownTextSize(context, width - 8, remaining, if (tall) 31 else 23)
    val label by produceState(ContestWidgetSchedule.finalLabel(remaining), start) {
        while (true) {
            val left = start.toEpochMilli() - System.currentTimeMillis()
            value = ContestWidgetSchedule.finalLabel(left)
            if (left <= 0L || left > 45_000L) break
            val next = if (left > ContestWidgetSchedule.HANDOFF_MS) {
                left - ContestWidgetSchedule.HANDOFF_MS
            } else {
                (left - 1L) % 1000L + 1L
            }
            kotlinx.coroutines.delay(next)
        }
    }
    val text = ContestWidgetSchedule.finalLabel(remaining) ?: label
    val layout = if (text == null) R.layout.widget_countdown else R.layout.widget_countdown_text
    val views = RemoteViews(context.packageName, layout).apply {
        if (text == null) {
            setChronometerCountDown(R.id.widget_clock, true)
            setChronometer(R.id.widget_clock, SystemClock.elapsedRealtime() + remaining, null, true)
        } else {
            setTextViewText(R.id.widget_clock, text)
        }
        setTextColor(R.id.widget_clock, scheme.primary.toArgb())
        setTextViewTextSize(R.id.widget_clock, TypedValue.COMPLEX_UNIT_SP, clockSize)
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Label("Starts in", 10, color = GlanceTheme.colors.onSurfaceVariant)
        AndroidRemoteViews(views, modifier = GlanceModifier.fillMaxWidth())
    }
}

@Composable
private fun ContestActions(contest: Contest) {
    val colors = GlanceTheme.colors
    val scheduled = contest.isReminderScheduled
    Row(verticalAlignment = Alignment.CenterVertically) {
        TicketAction(
            R.drawable.widget_open_registration, "Open contest registration",
            colors.primary, colors.onPrimary, 18,
            actionStartActivity(Intent(Intent.ACTION_VIEW, contest.registerUrl.toUri()))
        )
        Spacer(GlanceModifier.width(4.dp))
        TicketAction(
            if (scheduled) R.drawable.widget_reminder_on else R.drawable.widget_reminder_off,
            if (scheduled) "Turn off contest reminder" else "Set contest reminder",
            if (scheduled) colors.tertiaryContainer else colors.surfaceVariant,
            if (scheduled) colors.onTertiaryContainer else colors.onSurface, 24,
            actionRunCallback<WidgetReminderAction>(actionParametersOf(contestIdKey to contest.id, reminderKey to !scheduled))
        )
    }
}

@Composable
private fun TicketAction(
    icon: Int,
    description: String,
    fill: ColorProvider,
    ink: ColorProvider,
    radius: Int,
    action: Action
) {
    Box(
        GlanceModifier.size(48.dp).background(fill).cornerRadius(radius.dp).clickable(action),
        contentAlignment = Alignment.Center
    ) {
        Image(ImageProvider(icon), description, GlanceModifier.size(22.dp), colorFilter = ColorFilter.tint(ink))
    }
}

private fun countdownTextSize(context: Context, widthDp: Float, remainingMillis: Long, preferredSp: Int): Float {
    val metrics = context.resources.displayMetrics
    val maxWidth = widthDp.coerceAtLeast(1f) * metrics.density
    val hours = (remainingMillis / 3_600_000).coerceAtLeast(10)
    val sample = "$hours:00:00"
    val paint = Paint().apply { typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
    for (size in preferredSp downTo 12) {
        paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, size.toFloat(), metrics)
        if (paint.measureText(sample) <= maxWidth) return size.toFloat()
    }
    return 12f
}

@Composable
private fun SummaryContent(context: Context, data: DashboardData, scheme: ColorScheme) {
    val profiles = listOfNotNull(data.cfProfile, data.acProfile)
    val size = LocalSize.current
    val sideBySide = profiles.size == 2 && size.width >= 290.dp
    val compact = size.height < 180.dp
    if (!compact || profiles.isEmpty()) {
        Label("Ratings", 19, true)
        Gap(7)
    }
    if (profiles.isEmpty()) {
        RatingEmptyState(data)
        return
    }
    if (profiles.size == 1) {
        val chartHeight = (size.height.value - if (compact) 116 else 146).toInt().coerceIn(22, 220)
        RatingTile(
            context, data, profiles.single(), scheme,
            width = size.width.value - 50,
            chartHeight = chartHeight,
            modifier = GlanceModifier.fillMaxWidth()
        )
    } else if (sideBySide) {
        val innerWidth = (size.width.value - 58) / 2
        val chartHeight = (size.height.value - if (compact) 90 else 136).toInt().coerceIn(0, 96)
        Row(GlanceModifier.fillMaxWidth()) {
            profiles.forEachIndexed { index, profile ->
                if (index > 0) Spacer(GlanceModifier.width(6.dp))
                RatingTile(context, data, profile, scheme, innerWidth, chartHeight, GlanceModifier.defaultWeight())
            }
        }
    } else {
        val innerWidth = size.width.value - 52
        val rows = profiles.size
        val rowHeight = ((size.height.value - if (compact) 28 else 58) / rows).toInt()
        profiles.forEachIndexed { index, profile ->
            if (index > 0) Gap(5)
            RatingStrip(context, data, profile, scheme, innerWidth, rowHeight)
        }
    }
}

@Composable
private fun RatingEmptyState(data: DashboardData) {
    val message = when {
        data.cfHandle.isBlank() && data.acHandle.isBlank() -> "Add a Codeforces or AtCoder handle in Ice Settings"
        data.cfProfile == null && data.acProfile == null -> "Open Ice to sync your account data"
        else -> "No rated contests yet"
    }
    Label(message, color = GlanceTheme.colors.onSurfaceVariant)
}

@Composable
private fun RatingTile(
    context: Context, data: DashboardData, profile: PlatformProfile, scheme: ColorScheme,
    width: Float, chartHeight: Int, modifier: GlanceModifier
) {
    val cf = profile.platform == Platform.CODEFORCES
    val fill = if (cf) scheme.primaryContainer else scheme.tertiaryContainer
    val ink = ColorProvider(if (cf) scheme.onPrimaryContainer else scheme.onTertiaryContainer)
    val points = data.ratingHistory.filter { it.platform == profile.platform }
    val latest = points.maxByOrNull { it.timestampSeconds }
    Column(
        modifier.background(ColorProvider(fill)).cornerRadius(if (cf) 24.dp else 17.dp).padding(11.dp)
            .clickable(actionStartActivity(widgetIntent(context, IceRoutes.DEST_DASHBOARD, profile.platform.name)))
    ) {
        Label(if (cf) "CODEFORCES" else "ATCODER", 9, true, ink, maxLines = 1)
        Gap(3)
        RatingValue(profile, latest?.let { it.newRating - it.oldRating }, ink)
        if (points.isNotEmpty() && chartHeight >= 20) {
            Gap(4)
            WidgetGraphic("Rating trend", chartHeight, points, scheme, width) {
                ratingBitmap(context, it, chartHeight, points, false, scheme)
            }
        }
        val rank = listOfNotNull(profile.rank, profile.maxRating?.let { "Peak $it" }).joinToString(" · ")
        Gap(4)
        Label(rank.ifEmpty { "@${profile.handle}" }, 11, color = ink, maxLines = 1)
    }
}

@Composable
private fun RatingStrip(
    context: Context, data: DashboardData, profile: PlatformProfile,
    scheme: ColorScheme, width: Float, rowHeight: Int
) {
    val cf = profile.platform == Platform.CODEFORCES
    val colors = GlanceTheme.colors
    val ink = if (cf) colors.onPrimaryContainer else colors.onTertiaryContainer
    val points = data.ratingHistory.filter { it.platform == profile.platform }
    val latest = points.maxByOrNull { it.timestampSeconds }
    Row(
        GlanceModifier.fillMaxWidth()
            .background(if (cf) colors.primaryContainer else colors.tertiaryContainer)
            .cornerRadius(if (cf) 21.dp else 15.dp).padding(horizontal = 10.dp, vertical = 6.dp)
            .clickable(actionStartActivity(widgetIntent(context, IceRoutes.DEST_DASHBOARD, profile.platform.name))),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(GlanceModifier.defaultWeight()) {
            Label(if (cf) "CODEFORCES" else "ATCODER", 9, true, ink, maxLines = 1)
            RatingValue(profile, latest?.let { it.newRating - it.oldRating }, ink)
            if (rowHeight >= 75) {
                Label(profile.rank ?: "@${profile.handle}", 10, color = ink, maxLines = 1)
            }
        }
        if (points.isNotEmpty() && width >= 160) {
            Spacer(GlanceModifier.width(5.dp))
            val chartWidth = (width * 0.33f).coerceAtMost(108f)
            val chartHeight = (rowHeight - 19).coerceIn(22, 48)
            Box(GlanceModifier.width(chartWidth.dp)) {
                WidgetGraphic("Rating trend", chartHeight, points, scheme, chartWidth) {
                    ratingBitmap(context, it, chartHeight, points, false, scheme)
                }
            }
        }
    }
}

@Composable
private fun RatingValue(profile: PlatformProfile, delta: Int?, ink: ColorProvider) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Label(profile.rating?.toString() ?: "Unrated", 24, true, ink, maxLines = 1)
        if (delta != null) {
            Spacer(GlanceModifier.width(4.dp))
            Label(if (delta > 0) "+$delta" else "$delta", 10, true, ink, maxLines = 1)
        }
    }
}

@Composable
private fun ChartContent(context: Context, kind: WidgetKind, data: DashboardData, scheme: ColorScheme) {
    val size = LocalSize.current
    val wide = size.width >= 340.dp && size.height < 230.dp
    val compact = size.height < 165.dp
    if (data.cfProfile == null && data.acProfile == null) {
        Label(kind.title, 19, true)
        Gap(5)
        RatingEmptyState(data)
        return
    }
    val hasCfHistory = data.ratingHistory.any { it.platform == Platform.CODEFORCES }
    val hasAcHistory = data.ratingHistory.any { it.platform == Platform.ATCODER }
    val railWidth = if (wide) (size.width.value * 0.29f).toInt().coerceIn(100, 148) else 0
    val chartWidth = size.width.value - 28 - if (wide) railWidth + 10 else 0
    val isRatings = kind == WidgetKind.RATINGS
    val isActivity = kind == WidgetKind.ACTIVITY
    val days by produceState<Map<java.time.LocalDate, Int>>(emptyMap(), kind, data) {
        value = if (isRatings) emptyMap() else withContext(Dispatchers.Default) { heatmapDays(kind, data) }
    }
    val count = if (isRatings) data.ratingHistory.size else days.size
    val subtitle = when (kind) {
        WidgetKind.RATINGS -> "rated contests"
        WidgetKind.ACTIVITY -> "active days · past year"
        else -> "days with rated solves"
    }
    val overhead = 28 + (if (wide) 0 else (if (compact) 44 else 53) + 5) + (if (isActivity || isRatings) 16 else 0)
    val chartHeight = (size.height.value - overhead).toInt().coerceIn(40, 320)
    val graphic: @Composable () -> Unit = {
        when {
            isRatings && data.ratingHistory.isEmpty() ->
                RatingEmptyState(data)
            isRatings -> WidgetGraphic(
                when {
                    hasCfHistory && hasAcHistory -> "Codeforces and AtCoder rating history"
                    hasCfHistory -> "Codeforces rating history"
                    else -> "AtCoder rating history"
                },
                chartHeight, data.ratingHistory, scheme, chartWidth
            ) {
                ratingBitmap(context, it, chartHeight, data.ratingHistory, true, scheme)
            }
            else -> WidgetGraphic(kind.title + " calendar", chartHeight, days, scheme, chartWidth) {
                heatmapBitmap(context, it, chartHeight, days, kind, scheme)
            }
        }
        if (isRatings && data.ratingHistory.isNotEmpty()) {
            Gap(3)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hasCfHistory) Label("● CF", 10, true, GlanceTheme.colors.primary)
                if (hasCfHistory && hasAcHistory) Spacer(GlanceModifier.width(8.dp))
                if (hasAcHistory) Label("● AC", 10, true, GlanceTheme.colors.tertiary)
            }
        } else if (isActivity) {
            Gap(3)
            ActivityLegend(scheme)
        }
    }
    if (wide) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.width(railWidth.dp)) {
                CountMedallion(context, kind, count, scheme, if (compact) 44 else 54)
                Gap(4)
                Label(kind.title, 17, true)
                Label(subtitle, 11, color = GlanceTheme.colors.onSurfaceVariant)
            }
            Spacer(GlanceModifier.width(10.dp))
            Column(GlanceModifier.defaultWeight()) { graphic() }
        }
    } else {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight()) {
                Label(kind.title, if (compact) 16 else 19, true)
                Label(subtitle, 11, color = GlanceTheme.colors.onSurfaceVariant)
            }
            Spacer(GlanceModifier.width(8.dp))
            CountMedallion(context, kind, count, scheme, if (compact) 44 else 53)
        }
        Gap(5)
        graphic()
    }
}

@Composable
private fun CountMedallion(context: Context, kind: WidgetKind, count: Int, scheme: ColorScheme, size: Int) {
    val fill = when (kind) {
        WidgetKind.ACTIVITY -> scheme.primaryContainer
        WidgetKind.RATINGS -> scheme.secondaryContainer
        else -> scheme.tertiaryContainer
    }
    val ink = when (kind) {
        WidgetKind.ACTIVITY -> scheme.onPrimaryContainer
        WidgetKind.RATINGS -> scheme.onSecondaryContainer
        else -> scheme.onTertiaryContainer
    }
    val artwork by produceState<Bitmap?>(null, kind, fill, size) {
        value = withContext(Dispatchers.Default) { medallionBitmap(context, kind, size, fill.toArgb()) }
    }
    Box(GlanceModifier.size(size.dp), contentAlignment = Alignment.Center) {
        artwork?.let { Image(ImageProvider(it), null, GlanceModifier.fillMaxSize()) }
        Label(count.toString(), if (count >= 1000 || size < 48) 17 else 21, true, ColorProvider(ink), maxLines = 1)
    }
}

@Composable
private fun ActivityLegend(scheme: ColorScheme) {
    val muted = GlanceTheme.colors.onSurfaceVariant
    Row(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.End, verticalAlignment = Alignment.CenterVertically) {
        Label("Less", 10, color = muted)
        for (color in activityColors(scheme)) {
            Spacer(GlanceModifier.width(3.dp))
            Box(GlanceModifier.size(9.dp).background(ColorProvider(color)).cornerRadius(3.dp)) {}
        }
        Spacer(GlanceModifier.width(4.dp))
        Label("More", 10, color = muted)
    }
}

private val contestIdKey = ActionParameters.Key<String>("contest-id")
private val reminderKey = ActionParameters.Key<Boolean>("reminder")

class WidgetReminderAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val contestId = parameters[contestIdKey] ?: return
        val scheduled = parameters[reminderKey] ?: return
        val dependencies = context.widgetDependencies()
        val repository = dependencies.repository()
        val contest = withTimeoutOrNull(3000) {
            repository.getCachedContestById(contestId)?.takeIf { it.startTimeSeconds > Instant.now().epochSecond }
        }
        if (contest != null) {
            dependencies.scheduler().setContestReminder(contest, scheduled)
        }
        NextContestWidget().update(context, glanceId)
    }
}
@Composable
private fun WidgetGraphic(
    description: String,
    height: Int,
    data: Any,
    scheme: ColorScheme,
    width: Float,
    draw: (Float) -> Bitmap
) {
    val chart by produceState<Bitmap?>(null, width, height, data, scheme) {
        value = withContext(Dispatchers.Default) { draw(width) }
    }
    val modifier = GlanceModifier.fillMaxWidth().height(height.dp)
    val image = chart
    if (image == null) Spacer(modifier) else Image(ImageProvider(image), description, modifier)
}
private fun widgetIntent(context: Context, destination: String, card: String? = null): Intent =
    Intent(context, MainActivity::class.java)
        .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .setData(Uri.Builder().scheme("ice").authority("widget").appendPath(destination).apply {
            if (card != null) appendPath(card)
        }.build())
        .putExtra(IceRoutes.EXTRA_NAV_DESTINATION, destination)
        .putExtra(IceRoutes.EXTRA_DASHBOARD_CARD, card)
internal fun upcomingContest(contests: List<Contest>, now: Long): Contest? =
    contests.asSequence().filter { it.startTimeSeconds > now }.minByOrNull { it.startTimeSeconds }
