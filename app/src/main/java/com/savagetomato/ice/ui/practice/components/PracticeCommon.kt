package com.savagetomato.ice.ui.practice.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PracticeContestRow
import com.savagetomato.ice.domain.model.ProblemStatus
import com.savagetomato.ice.ui.theme.RatingBlue
import com.savagetomato.ice.ui.theme.RatingBrown
import com.savagetomato.ice.ui.theme.RatingCyan
import com.savagetomato.ice.ui.theme.RatingGray
import com.savagetomato.ice.ui.theme.RatingGreen
import com.savagetomato.ice.ui.theme.RatingOrange
import com.savagetomato.ice.ui.theme.RatingRed
import com.savagetomato.ice.ui.theme.RatingViolet
import com.savagetomato.ice.ui.theme.RatingYellow

val CommonCfTags = listOf(
    "dp",
    "graphs",
    "greedy",
    "math",
    "binary search",
    "trees",
    "strings",
    "data structures",
    "implementation",
    "constructive algorithms",
    "number theory",
    "sortings"
)

@Composable
fun DifficultyDot(
    platform: Platform,
    rating: Int?,
    modifier: Modifier = Modifier
) {
    if (rating == null) {
        Box(
            modifier = modifier
                .size(10.dp)
                .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
        )
    } else {
        val color = ratingColorFor(platform, rating)
        Box(
            modifier = modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun statusColors(status: ProblemStatus): Pair<Color, Color> {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (status) {
        ProblemStatus.SOLVED -> {
            if (isDark) {
                Color(0xFF193822) to Color(0xFFA7E3B0)
            } else {
                Color(0xFFD6F3DC) to Color(0xFF114D22)
            }
        }
        ProblemStatus.ATTEMPTED -> {
            if (isDark) {
                Color(0xFF422716) to Color(0xFFFFCA85)
            } else {
                Color(0xFFFFE5CC) to Color(0xFF6B3400)
            }
        }
        ProblemStatus.UNSOLVED -> {
            MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurface
        }
    }
}

fun ratingColorFor(platform: Platform, rating: Int): Color = when (platform) {
    Platform.CODEFORCES -> when {
        rating < 1200 -> RatingGray
        rating < 1400 -> RatingGreen
        rating < 1600 -> RatingCyan
        rating < 1900 -> RatingBlue
        rating < 2100 -> RatingViolet
        rating < 2400 -> RatingOrange
        else -> RatingRed
    }
    Platform.ATCODER -> when {
        rating < 400 -> RatingGray
        rating < 800 -> RatingBrown
        rating < 1200 -> RatingGreen
        rating < 1600 -> RatingCyan
        rating < 2000 -> RatingBlue
        rating < 2400 -> RatingYellow
        rating < 2800 -> RatingOrange
        else -> RatingRed
    }
}

fun contestPageUrl(contest: PracticeContestRow): String = when (contest.platform) {
    Platform.CODEFORCES -> "https://codeforces.com/contest/${contest.rawContestId}"
    Platform.ATCODER -> "https://atcoder.jp/contests/${contest.rawContestId}?lang=en"
}
