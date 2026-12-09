package com.savagetomato.ice.domain.model

data class Contest(
    val id: String,
    val platform: Platform,
    val name: String,
    val startTimeSeconds: Long,
    val durationSeconds: Long,
    val registerUrl: String,
    val ratedRange: String? = null,
    val isReminderScheduled: Boolean = false,
    val isRegistered: Boolean = false
)

data class ContestRatingRange(
    val label: String,
    val minRating: Int?,
    val maxRating: Int?,
    val isUnrated: Boolean = false,
    val isAllRatings: Boolean = false
)

fun Contest.resolveRatingRange(): ContestRatingRange = when (platform) {
    Platform.CODEFORCES -> inferCodeforcesRatingRange(name)
    Platform.ATCODER -> parseAtCoderRatingRange(ratedRange)
}

fun Contest.contestPageUrl(): String = when (platform) {
    Platform.CODEFORCES -> {
        val numericId = id.removePrefix("cf_")
        if (numericId.isNotBlank()) "https://codeforces.com/contest/$numericId" else registerUrl
    }
    Platform.ATCODER -> registerUrl
}

fun Contest.isEligibleForUser(
    cfHandle: String,
    acHandle: String,
    cfRating: Int?,
    acRating: Int?
): Boolean {
    val hasHandle = when (platform) {
        Platform.CODEFORCES -> cfHandle.isNotBlank()
        Platform.ATCODER -> acHandle.isNotBlank()
    }
    if (!hasHandle) return false
    val range = resolveRatingRange()
    if (range.isUnrated) return false
    if (range.isAllRatings) return true
    val userRating = when (platform) {
        Platform.CODEFORCES -> cfRating
        Platform.ATCODER -> acRating
    } ?: return false
    val meetsMin = range.minRating == null || userRating >= range.minRating
    val meetsMax = range.maxRating == null || userRating <= range.maxRating
    return meetsMin && meetsMax
}

fun inferCodeforcesRatingRange(title: String): ContestRatingRange {
    val lower = title.lowercase()
    val hasDiv1 = lower.contains("div. 1") || lower.contains("div.1")
    val hasDiv2 = lower.contains("div. 2") || lower.contains("div.2")
    val hasDiv3 = lower.contains("div. 3") || lower.contains("div.3")
    val hasDiv4 = lower.contains("div. 4") || lower.contains("div.4")

    return when {
        (hasDiv1 && hasDiv2) || lower.contains("global") -> ContestRatingRange(
            label = "All Ratings",
            minRating = 0,
            maxRating = null,
            isAllRatings = true
        )
        hasDiv1 -> ContestRatingRange(
            label = "1900+",
            minRating = 1900,
            maxRating = null
        )
        hasDiv2 || lower.contains("educational") -> ContestRatingRange(
            label = "0 – 2099",
            minRating = 0,
            maxRating = 2099
        )
        hasDiv3 -> ContestRatingRange(
            label = "0 – 1599",
            minRating = 0,
            maxRating = 1599
        )
        hasDiv4 -> ContestRatingRange(
            label = "0 – 1399",
            minRating = 0,
            maxRating = 1399
        )
        else -> ContestRatingRange(
            label = "All Ratings",
            minRating = 0,
            maxRating = null,
            isAllRatings = true
        )
    }
}

fun parseAtCoderRatingRange(raw: String?): ContestRatingRange {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty() || trimmed == "-" || trimmed.equals("Unrated", ignoreCase = true)) {
        return ContestRatingRange(
            label = "Unrated",
            minRating = null,
            maxRating = null,
            isUnrated = true
        )
    }
    if (trimmed.equals("All", ignoreCase = true) || trimmed.equals("All Ratings", ignoreCase = true)) {
        return ContestRatingRange(
            label = "All Ratings",
            minRating = 0,
            maxRating = null,
            isAllRatings = true
        )
    }
    if (trimmed.endsWith("+")) {
        val minVal = trimmed.dropLast(1).trim().toIntOrNull()
        if (minVal != null) {
            return ContestRatingRange(
                label = "${minVal}+",
                minRating = minVal,
                maxRating = null
            )
        }
    }
    val separator = when {
        trimmed.contains("–") -> "–"
        trimmed.contains("-") -> "-"
        else -> null
    }
    if (separator != null) {
        val parts = trimmed.split(separator, limit = 2)
        val left = parts.getOrNull(0)?.trim()?.toIntOrNull()
        val right = parts.getOrNull(1)?.trim()?.toIntOrNull()
        return when {
            left == null && right != null -> ContestRatingRange(
                label = "0 – $right",
                minRating = 0,
                maxRating = right
            )
            left != null && right == null -> ContestRatingRange(
                label = "${left}+",
                minRating = left,
                maxRating = null
            )
            left != null && right != null -> ContestRatingRange(
                label = "$left – $right",
                minRating = left,
                maxRating = right
            )
            else -> ContestRatingRange(
                label = "Unrated",
                minRating = null,
                maxRating = null,
                isUnrated = true
            )
        }
    }
    return ContestRatingRange(
        label = trimmed,
        minRating = null,
        maxRating = null,
        isUnrated = true
    )
}
