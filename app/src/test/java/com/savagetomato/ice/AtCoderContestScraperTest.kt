package com.savagetomato.ice

import android.app.Application
import com.savagetomato.ice.data.remote.AtCoderContestScraper
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class, manifest = Config.NONE)
class AtCoderContestScraperTest {
    private val scraper = AtCoderContestScraper(OkHttpClient())
    private val row = """<tr><td>2026-01-01 18:00:00+0900</td>
        <td><a href="/contests/abc123">ABC 123</a></td><td>01:40</td><td>All</td></tr>"""
    private fun table(rows: String) = """<table id="contest-table-upcoming"><tbody>$rows</tbody></table>"""

    @Test fun acceptsEmptyTableAndEnglishContestLink() {
        assertEquals(0, scraper.parseUpcoming(table("")).size)
        val contest = scraper.parseUpcoming(table(row)).single()
        assertEquals(6000L, contest.durationSeconds)
        assertEquals("https://atcoder.jp/contests/abc123?lang=en", contest.registerUrl)
    }

    @Test fun rejectsUnexpectedAndPartiallyMalformedPages() {
        for (html in listOf("<html>Unavailable</html>", table(row + "<tr></tr>"),
            table(row.replace("01:40", "01:61")), table(row.replace("2026", "bad")))) {
            assertThrows(IOException::class.java) { scraper.parseUpcoming(html) }
        }
    }
}
