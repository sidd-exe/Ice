package com.savagetomato.ice.data.remote

import android.net.Uri
import androidx.core.net.toUri
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.parseAtCoderRatingRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.io.IOException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class AtCoderContestScraper(
    private val okHttpClient: OkHttpClient
) {
    private val timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ssZ", Locale.US)

    suspend fun fetchUpcomingContests(): List<Contest> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://atcoder.jp/contests/?lang=en")
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            )
            .build()

        val html = okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("AtCoder contests page returned HTTP ${response.code}")
            }
            response.body?.string().orEmpty()
        }

        val doc = Jsoup.parse(html, "https://atcoder.jp")
        val rows = doc.select("#contest-table-upcoming tbody tr")
        rows.mapNotNull { row ->
            val cells = row.select("td")
            if (cells.size < 4) return@mapNotNull null

            val startText = cells[0].text().trim()
            val startTimeSeconds = runCatching {
                ZonedDateTime.parse(startText, timeFormatter).toEpochSecond()
            }.getOrNull() ?: return@mapNotNull null

            val link = cells[1].selectFirst("a") ?: return@mapNotNull null
            val name = link.text().trim()
            val href = link.attr("href").trim()
            if (name.isBlank() || href.isBlank()) return@mapNotNull null

            val slug = href.substringAfterLast('/').ifBlank { name }
            val durationSeconds = parseDurationSeconds(cells[2].text().trim())
            val rawRatedRange = cells[3].text().trim()
            val ratedRange = parseAtCoderRatingRange(rawRatedRange).label

            val rawUrl = if (href.startsWith("http")) href else "https://atcoder.jp$href"
            val englishUrl = rawUrl.toUri().buildUpon()
                .appendQueryParameter("lang", "en")
                .build()
                .toString()

            Contest(
                id = "ac_$slug",
                platform = Platform.ATCODER,
                name = name,
                startTimeSeconds = startTimeSeconds,
                durationSeconds = durationSeconds,
                registerUrl = englishUrl,
                ratedRange = ratedRange,
                isReminderScheduled = false
            )
        }
    }

    suspend fun userExists(handle: String): Boolean = withContext(Dispatchers.IO) {
        val encodedHandle = Uri.encode(handle.trim())
        val request = Request.Builder()
            .url("https://atcoder.jp/users/$encodedHandle")
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            )
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            when {
                response.isSuccessful -> true
                response.code == 404 -> false
                else -> throw IOException("Could not verify AtCoder account (HTTP ${response.code})")
            }
        }
    }

    private fun parseDurationSeconds(text: String): Long {
        val parts = text.split(":")
        if (parts.size != 2) return 0L
        val hours = parts[0].toLongOrNull() ?: 0L
        val minutes = parts[1].toLongOrNull() ?: 0L
        return (hours * 3600L) + (minutes * 60L)
    }
}
