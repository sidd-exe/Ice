package com.savagetomato.ice.data.remote

import android.net.Uri
import androidx.core.net.toUri
import com.savagetomato.ice.domain.model.Contest
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.parseAtCoderRatingRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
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

        val html = request.read { response ->
            if (!response.isSuccessful) {
                throw IOException("AtCoder contests page returned HTTP ${response.code}")
            }
            response.body.string()
        }

        parseUpcoming(html)
    }

    internal fun parseUpcoming(html: String): List<Contest> {
        val doc = Jsoup.parse(html, "https://atcoder.jp")
        val body = doc.selectFirst("#contest-table-upcoming tbody")
            ?: throw IOException("Missing AtCoder upcoming contests table")
        return body.children().map { row ->
            val cells = row.select("td")
            if (cells.size < 4) throw IOException("Malformed AtCoder contest row")

            val startText = cells[0].text().trim()
            val startTimeSeconds = runCatching {
                ZonedDateTime.parse(startText, timeFormatter).toEpochSecond()
            }.getOrNull() ?: throw IOException("Malformed AtCoder contest row")

            val link = cells[1].selectFirst("a") ?: throw IOException("Malformed AtCoder contest row")
            val name = link.text().trim()
            val href = link.attr("href").trim()
            if (name.isBlank() || href.isBlank()) throw IOException("Malformed AtCoder contest row")

            val slug = href.substringBefore('?').trimEnd('/').substringAfterLast('/')
            if (slug.isBlank()) throw IOException("Missing AtCoder contest ID")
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
        request.read { response ->
            when {
                response.isSuccessful -> true
                response.code == 404 -> false
                else -> throw IOException("Could not verify AtCoder account (HTTP ${response.code})")
            }
        }
    }

    private fun parseDurationSeconds(text: String): Long {
        val (hours, minutes) = Regex("""([0-9]{1,9}):([0-5][0-9])""")
            .matchEntire(text)?.destructured ?: throw IOException("Invalid AtCoder duration")
        return (hours.toLong() * 3600 + minutes.toLong() * 60).takeIf { it > 0 }
            ?: throw IOException("Empty AtCoder duration")
    }

    private suspend fun <T> Request.read(decode: (Response) -> T): T =
        suspendCancellableCoroutine { continuation ->
            val call = okHttpClient.newCall(this)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) = continuation.resumeWithException(e)

                override fun onResponse(call: Call, response: Response) {
                    val value = try {
                        response.use(decode)
                    } catch (e: Exception) {
                        continuation.resumeWithException(e)
                        return
                    }
                    continuation.resume(value)
                }
            })
        }
}
