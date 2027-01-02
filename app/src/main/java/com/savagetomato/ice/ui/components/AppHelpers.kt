package com.savagetomato.ice.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat as AndroidDateFormat
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.compositionLocalOf
import androidx.core.net.toUri
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.domain.model.TimeFormatPreference
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val LocalLinkOpenMode = compositionLocalOf { LinkOpenMode.IN_APP_TAB }
val LocalTimeFormatPreference = compositionLocalOf { TimeFormatPreference.SYSTEM }

fun openExternalUrl(
    context: Context,
    url: String,
    linkOpenMode: LinkOpenMode = LinkOpenMode.IN_APP_TAB
) {
    if (url.isBlank()) return
    val uri = url.toUri()
    when (linkOpenMode) {
        LinkOpenMode.IN_APP_TAB -> {
            runCatching {
                CustomTabsIntent.Builder().build().launchUrl(context, uri)
            }.onFailure {
                launchExternalBrowser(context, uri)
            }
        }
        LinkOpenMode.EXTERNAL_BROWSER -> {
            launchExternalBrowser(context, uri)
        }
    }
}

private fun launchExternalBrowser(context: Context, uri: Uri) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    } catch (_: android.content.ActivityNotFoundException) {
        // A device can have no browser installed.
    } catch (_: SecurityException) {
        // The selected handler may be restricted by a work profile.
    }
}

fun resolveIs24Hour(context: Context, preference: TimeFormatPreference): Boolean = when (preference) {
    TimeFormatPreference.SYSTEM -> AndroidDateFormat.is24HourFormat(context)
    TimeFormatPreference.HOUR_12 -> false
    TimeFormatPreference.HOUR_24 -> true
}

fun formatContestStartDateTime(
    context: Context,
    epochSeconds: Long,
    preference: TimeFormatPreference
): String {
    val pattern = if (resolveIs24Hour(context, preference)) {
        "EEE, MMM d • HH:mm"
    } else {
        "EEE, MMM d • h:mm a"
    }
    val formatter = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())
    return Instant.ofEpochSecond(epochSeconds)
        .atZone(ZoneId.systemDefault())
        .format(formatter)
}

fun formatShortSyncTimestamp(
    context: Context,
    millis: Long,
    preference: TimeFormatPreference
): String {
    val pattern = if (resolveIs24Hour(context, preference)) {
        "MMM d, HH:mm"
    } else {
        "MMM d, h:mm a"
    }
    val formatter = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())
    return Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(formatter)
}

fun formatDetailedSyncTimestamp(
    context: Context,
    millis: Long?,
    preference: TimeFormatPreference
): String {
    if (millis == null) return "Never synced"
    val pattern = if (resolveIs24Hour(context, preference)) {
        "MMM d, yyyy • HH:mm"
    } else {
        "MMM d, yyyy • h:mm a"
    }
    val formatter = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())
    val formatted = Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(formatter)
    return "Last synced: $formatted"
}

fun formatClockTime(
    context: Context,
    hour24: Int,
    minute: Int,
    preference: TimeFormatPreference
): String {
    val time = LocalTime.of(hour24.coerceIn(0, 23), minute.coerceIn(0, 59))
    val pattern = if (resolveIs24Hour(context, preference)) "HH:mm" else "hh:mm a"
    return time.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
}
