package com.savagetomato.ice.ui.contests

import java.time.Instant
import java.time.ZoneId

internal enum class TimelineBucket(val title: String) {
    LIVE_NOW("Live Now"),
    TODAY("Today"),
    THIS_WEEK("This Week"),
    UPCOMING("Upcoming")
}

internal data class TimelineSection(
    val bucket: TimelineBucket,
    val items: List<ContestItemUiModel>
)

internal data class ContestTimeline(
    val spotlight: ContestItemUiModel? = null,
    val sections: List<TimelineSection> = emptyList()
)

internal fun contestTimeline(items: List<ContestItemUiModel>, now: Long, zone: ZoneId): ContestTimeline {
    val visible = items.filter { it.contest.startTimeSeconds + it.contest.durationSeconds > now }
    return ContestTimeline(visible.firstOrNull(), groupSections(visible, now, zone))
}

private fun groupSections(
    visibleContests: List<ContestItemUiModel>,
    nowSeconds: Long,
    zone: ZoneId
): List<TimelineSection> {
    val remaining = visibleContests.drop(1)
    return if (remaining.isEmpty()) {
        emptyList()
    } else {
        val today = Instant.ofEpochSecond(nowSeconds).atZone(zone).toLocalDate()
        val weekEnd = today.plusDays(7)
        val grouped = remaining.groupBy { item ->
            val startSec = item.contest.startTimeSeconds
            if (startSec <= nowSeconds) {
                TimelineBucket.LIVE_NOW
            } else {
                val date = Instant.ofEpochSecond(startSec).atZone(zone).toLocalDate()
                when {
                    !date.isAfter(today) -> TimelineBucket.TODAY
                    !date.isAfter(weekEnd) -> TimelineBucket.THIS_WEEK
                    else -> TimelineBucket.UPCOMING
                }
            }
        }
        TimelineBucket.entries.mapNotNull { bucket ->
            val items = grouped[bucket].orEmpty()
            if (items.isEmpty()) null else TimelineSection(bucket, items)
        }
    }
}
