package com.savagetomato.ice.data.remote

import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup

internal data class CodeforcesRegistrantsPage(
    val hasValidTable: Boolean,
    val foundTargetHandle: Boolean,
    val maxPage: Int,
    val maxRating: Int?,
    val minRating: Int?
)

internal object CodeforcesRegistrantsChecker {

    private const val MAX_PAGE_FETCHES = 12

    fun parsePage(html: String, targetHandle: String): CodeforcesRegistrantsPage {
        val trimmedTarget = targetHandle.trim()
        if (html.isBlank()) {
            return CodeforcesRegistrantsPage(
                hasValidTable = false,
                foundTargetHandle = false,
                maxPage = 1,
                maxRating = null,
                minRating = null
            )
        }

        val doc = Jsoup.parse(html, "https://codeforces.com")
        val table = doc.selectFirst("table.registrants") ?: doc.selectFirst(".datatable table")
            ?: return CodeforcesRegistrantsPage(
                hasValidTable = false,
                foundTargetHandle = false,
                maxPage = 1,
                maxRating = null,
                minRating = null
            )

        var found = false
        var maxRating: Int? = null
        var minRating: Int? = null

        val rows = table.select("tr")
        for (row in rows) {
            val cells = row.select("td")
            if (cells.isEmpty()) continue

            val profileLink = row.selectFirst("a[href*=\"/profile/\"]")
            val rowHandle = profileLink
                ?.attr("href")
                ?.substringAfter("/profile/")
                ?.substringBefore("?")
                ?.substringBefore("/")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: profileLink?.text()?.trim().orEmpty()

            if (rowHandle.equals(trimmedTarget, ignoreCase = true)) {
                found = true
            }

            // Codeforces sorts registrant rows descending by rating; unrated cells ("-" or blank) sit at the bottom (0).
            val rawRating = cells.lastOrNull()?.text()?.trim().orEmpty()
            val rowRating = rawRating.toIntOrNull() ?: 0
            maxRating = maxRating?.let { maxOf(it, rowRating) } ?: rowRating
            minRating = minRating?.let { minOf(it, rowRating) } ?: rowRating
        }

        val maxPage = doc.select("div.pagination [pageindex], div.pagination a[href*=\"/page/\"]")
            .mapNotNull { el ->
                el.attr("pageindex").toIntOrNull()
                    ?: el.attr("href").substringAfterLast("/page/", "").substringBefore("?").toIntOrNull()
                    ?: el.text().trim().toIntOrNull()
            }
            .maxOrNull()
            ?.coerceAtLeast(1)
            ?: 1

        return CodeforcesRegistrantsPage(
            hasValidTable = true,
            foundTargetHandle = found,
            maxPage = maxPage,
            maxRating = maxRating,
            minRating = minRating
        )
    }

    suspend fun isUserRegistered(
        contestId: Int,
        handle: String,
        cachedRating: Int?,
        okHttpClient: OkHttpClient
    ): Boolean? = isUserRegistered(
        contestId = contestId,
        handle = handle,
        cachedRating = cachedRating,
        fetchPageHtml = { page ->
            val url = if (page <= 1) {
                "https://codeforces.com/contestRegistrants/$contestId"
            } else {
                "https://codeforces.com/contestRegistrants/$contestId/page/$page"
            }
            val request = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                )
                .build()
            runCatching {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    response.body?.string()
                }
            }.getOrNull()
        }
    )

    internal suspend fun isUserRegistered(
        contestId: Int,
        handle: String,
        cachedRating: Int?,
        fetchPageHtml: suspend (Int) -> String?
    ): Boolean? {
        val trimmedHandle = handle.trim()
        if (trimmedHandle.isBlank()) return false

        val visited = mutableMapOf<Int, CodeforcesRegistrantsPage>()
        suspend fun load(page: Int): CodeforcesRegistrantsPage? {
            visited[page]?.let { return it }
            if (visited.size >= MAX_PAGE_FETCHES) return null
            val html = fetchPageHtml(page) ?: return null
            val parsed = parsePage(html, trimmedHandle)
            if (!parsed.hasValidTable) return null
            visited[page] = parsed
            return parsed
        }

        val page1 = load(1) ?: return null
        if (page1.foundTargetHandle) return true

        val maxPage = page1.maxPage
        if (maxPage <= 1) return false

        // Small/medium registrant list: scan remaining pages directly
        if (maxPage <= 4) {
            for (page in 2..maxPage) {
                val p = load(page) ?: return null
                if (p.foundTargetHandle) return true
            }
            return false
        }

        // Large list sorted descending by rating: binary search to the target rating band, then check adjacent tie pages
        val targetRating = (cachedRating ?: 0).coerceAtLeast(0)
        var low = 2
        var high = maxPage
        var matchedBandPage: Int? = null
        var anyFetchFailed = false

        while (low <= high && visited.size < MAX_PAGE_FETCHES) {
            val mid = low + (high - low) / 2
            val midPage = load(mid)
            if (midPage == null) {
                anyFetchFailed = true
                break
            }
            if (midPage.foundTargetHandle) return true

            val pageMax = midPage.maxRating ?: 0
            val pageMin = midPage.minRating ?: 0

            when {
                targetRating > pageMax -> high = mid - 1
                targetRating < pageMin -> low = mid + 1
                else -> {
                    matchedBandPage = mid
                    break
                }
            }
        }

        val anchor = matchedBandPage ?: low.coerceIn(2, maxPage)
        val neighbors = listOf(anchor, anchor - 1, anchor + 1, anchor - 2, anchor + 2)
            .filter { it in 2..maxPage }
            .distinct()

        for (page in neighbors) {
            if (page in visited) continue
            if (visited.size >= MAX_PAGE_FETCHES) break
            val p = load(page)
            if (p == null) {
                anyFetchFailed = true
                continue
            }
            if (p.foundTargetHandle) return true
        }

        return if (anyFetchFailed) null else false
    }
}
