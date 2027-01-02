package com.savagetomato.ice.domain.model

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId

internal data class ContestTime<T>(val data: T, val now: Long, val zone: ZoneId)

// Index event times once per input. Countdown ticks only need a binary search.
internal fun <T> Flow<T>.atContestBoundaries(
    clock: Flow<Long>,
    events: (T) -> List<Long>
): Flow<ContestTime<T>> = map { it to events(it).distinct().sorted() }
    .combine(clock) { (data, times), now ->
        val zone = ZoneId.systemDefault()
        val day = Instant.ofEpochSecond(now).atZone(zone).toLocalDate()
        val index = times.binarySearch(now).let { if (it < 0) -it - 1 else it + 1 }
        ContestTime(data, now, zone) to (day to index)
    }
    .distinctUntilChangedBy { (time, boundary) -> Triple(time.data, time.zone, boundary) }
    .map { it.first }
