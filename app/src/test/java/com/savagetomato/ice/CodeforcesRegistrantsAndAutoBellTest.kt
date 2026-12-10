package com.savagetomato.ice

import com.savagetomato.ice.data.local.ContestEntity
import com.savagetomato.ice.data.local.mergeContestsPreservingReminders
import com.savagetomato.ice.data.remote.CodeforcesRegistrantsChecker
import com.savagetomato.ice.domain.model.Platform
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeforcesRegistrantsAndAutoBellTest {

    private fun registrantsHtml(
        contestId: Int,
        maxPage: Int,
        rows: List<Pair<String, String>>
    ): String = buildString {
        append("<html><body>")
        append("<table class=\"registrants\"><tbody>")
        rows.forEachIndexed { idx, (handle, rating) ->
            append("<tr><td>${idx + 1}</td><td><a href=\"/profile/$handle\">$handle</a></td><td>$rating</td></tr>")
        }
        append("</tbody></table>")
        if (maxPage > 1) {
            append("<div class=\"pagination\"><ul>")
            for (p in 1..maxPage) {
                append("<li><span class=\"page-index\" pageindex=\"$p\"><a href=\"/contestRegistrants/$contestId/page/$p\">$p</a></span></li>")
            }
            append("</ul></div>")
        }
        append("</body></html>")
    }

    private fun contestEntity(
        id: String,
        isRegistered: Boolean,
        isReminderScheduled: Boolean
    ) = ContestEntity(
        id = id,
        platform = Platform.CODEFORCES.name,
        name = "Round $id",
        startTimeSeconds = 2_000_000_000L,
        durationSeconds = 7200L,
        registerUrl = "https://codeforces.com/contestRegistration/2000",
        ratedRange = "Div. 2",
        isReminderScheduled = isReminderScheduled,
        isRegistered = isRegistered
    )

    @Test
    fun findsHandleOnMiddlePageUsingRatingBinarySearch() = runBlocking {
        val pages = mapOf(
            1 to registrantsHtml(2100, 10, listOf("tourist" to "3800", "benq" to "3400")),
            2 to registrantsHtml(2100, 10, listOf("u2" to "3200", "u2b" to "2900")),
            3 to registrantsHtml(2100, 10, listOf("u3" to "2800", "u3b" to "2500")),
            4 to registrantsHtml(2100, 10, listOf("u4" to "2400", "u4b" to "2100")),
            5 to registrantsHtml(2100, 10, listOf("u5" to "2000", "u5b" to "1800")),
            6 to registrantsHtml(2100, 10, listOf("u6" to "1700", "TargetUser" to "1520")),
            7 to registrantsHtml(2100, 10, listOf("u7" to "1450", "u7b" to "1300")),
            8 to registrantsHtml(2100, 10, listOf("u8" to "1250", "u8b" to "1000")),
            9 to registrantsHtml(2100, 10, listOf("u9" to "950", "u9b" to "700")),
            10 to registrantsHtml(2100, 10, listOf("u10" to "600", "unrated_guy" to "-"))
        )

        var fetchCount = 0
        val result = CodeforcesRegistrantsChecker.isUserRegistered(
            contestId = 2100,
            handle = "targetuser", // case-insensitive match
            cachedRating = 1520,
            fetchPageHtml = { page ->
                fetchCount++
                pages[page]
            }
        )

        assertEquals(true, result)
        assertTrue("Expected binary search to fetch far fewer than 10 pages, got $fetchCount", fetchCount <= 5)
    }

    @Test
    fun returnsFalseWhenValidPagesLoadedAndHandleAbsent() = runBlocking {
        val pages = mapOf(
            1 to registrantsHtml(2100, 2, listOf("tourist" to "3800")),
            2 to registrantsHtml(2100, 2, listOf("someone_else" to "1400"))
        )
        val result = CodeforcesRegistrantsChecker.isUserRegistered(
            contestId = 2100,
            handle = "absent_handle",
            cachedRating = 1400,
            fetchPageHtml = { page -> pages[page] }
        )
        assertEquals(false, result)
    }

    @Test
    fun returnsNullWhenHtmlInvalidOrBlocked() = runBlocking {
        val result = CodeforcesRegistrantsChecker.isUserRegistered(
            contestId = 2100,
            handle = "tourist",
            cachedRating = 3800,
            fetchPageHtml = { "<html><body>Just a moment...</body></html>" }
        )
        assertNull(result)
    }

    @Test
    fun autoBellEnablesNewlyRegisteredContestsButRespectsManualUnbellAndDisabledSetting() {
        val existing = listOf(
            contestEntity(id = "cf_1", isRegistered = true, isReminderScheduled = false), // manually un-belled
            contestEntity(id = "cf_2", isRegistered = false, isReminderScheduled = true)  // manually belled earlier
        )
        val incoming = listOf(
            contestEntity(id = "cf_1", isRegistered = true, isReminderScheduled = false),
            contestEntity(id = "cf_2", isRegistered = false, isReminderScheduled = false),
            contestEntity(id = "cf_3", isRegistered = true, isReminderScheduled = false), // newly registered!
            contestEntity(id = "cf_4", isRegistered = false, isReminderScheduled = false)
        )

        val autoBellOn = mergeContestsPreservingReminders(existing, incoming, autoBellRegistered = true)
            .associateBy { it.id }
        assertFalse(autoBellOn.getValue("cf_1").isReminderScheduled) // respects manual un-bell
        assertTrue(autoBellOn.getValue("cf_2").isReminderScheduled)  // preserves manual bell
        assertTrue(autoBellOn.getValue("cf_3").isReminderScheduled)  // auto-belled!
        assertFalse(autoBellOn.getValue("cf_4").isReminderScheduled)

        val autoBellOff = mergeContestsPreservingReminders(existing, incoming, autoBellRegistered = false)
            .associateBy { it.id }
        assertFalse(autoBellOff.getValue("cf_3").isReminderScheduled)
    }
}
