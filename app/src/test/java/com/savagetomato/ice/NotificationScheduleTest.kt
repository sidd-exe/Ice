package com.savagetomato.ice

import androidx.work.workDataOf
import com.savagetomato.ice.notification.ContestAlert
import com.savagetomato.ice.notification.ContestNotificationScheduler
import com.savagetomato.ice.notification.matchesReminderOccurrence
import com.savagetomato.ice.notification.nextReminderOccurrence
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationScheduleTest {
    @Test
    fun `daily wall clock skips a nonexistent time without drifting the following day`() {
        val zone = ZoneId.of("America/New_York")
        val now = ZonedDateTime.of(2026, 3, 7, 12, 0, 0, 0, zone)
        val springForward = nextReminderOccurrence(now, 2, 30, (1..7).toSet())!!
        assertEquals(ZonedDateTime.of(2026, 3, 8, 3, 30, 0, 0, zone), springForward)
        assertEquals(
            ZonedDateTime.of(2026, 3, 9, 2, 30, 0, 0, zone),
            nextReminderOccurrence(springForward, 2, 30, (1..7).toSet())
        )
    }

    @Test
    fun `pending calendar work is valid only for its configured local occurrence`() {
        val now = ZonedDateTime.parse("2026-12-12T19:30:00Z")
        val input = workDataOf(
            ContestNotificationScheduler.KEY_LOCAL_DATE to "2026-12-12",
            ContestNotificationScheduler.KEY_ZONE to "Z",
            ContestNotificationScheduler.KEY_HOUR to 19,
            ContestNotificationScheduler.KEY_MINUTE to 0
        )
        assertTrue(input.matchesReminderOccurrence(now, 19, 0))
        assertFalse(input.matchesReminderOccurrence(now.minusHours(1), 19, 0))
        assertFalse(input.matchesReminderOccurrence(now.plusDays(1), 19, 0))
        assertFalse(input.matchesReminderOccurrence(now, 20, 0))
        assertFalse(input.matchesReminderOccurrence(now.withZoneSameInstant(ZoneId.of("Europe/Paris")), 19, 0))
    }

    @Test
    fun `late contest alerts only deliver within their useful windows`() {
        assertFalse(ContestAlert.ELIGIBLE_30M.isInWindow(1801))
        assertTrue(ContestAlert.ELIGIBLE_30M.isInWindow(1800))
        assertFalse(ContestAlert.ELIGIBLE_30M.isInWindow(0))
        assertTrue(ContestAlert.BELLED.isInWindow(1, leadMinutes = 30))
        assertFalse(ContestAlert.BELLED.isInWindow(0, leadMinutes = 30))
        assertFalse(ContestAlert.STARTED.isInWindow(1))
        assertTrue(ContestAlert.STARTED.isInWindow(0))
        assertTrue(ContestAlert.STARTED.isInWindow(-1800))
        assertFalse(ContestAlert.STARTED.isInWindow(-1801))
    }
}
