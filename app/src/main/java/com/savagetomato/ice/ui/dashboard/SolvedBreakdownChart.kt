package com.savagetomato.ice.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PlatformFilter
import com.savagetomato.ice.domain.model.RatingBucket
import com.savagetomato.ice.domain.model.SolvedProblem
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.RatingBlue
import com.savagetomato.ice.ui.theme.RatingBrown
import com.savagetomato.ice.ui.theme.RatingCyan
import com.savagetomato.ice.ui.theme.RatingGray
import com.savagetomato.ice.ui.theme.RatingGreen
import com.savagetomato.ice.ui.theme.RatingOrange
import com.savagetomato.ice.ui.theme.RatingRed
import com.savagetomato.ice.ui.theme.RatingViolet
import com.savagetomato.ice.ui.theme.RatingYellow

private data class SelectedBucketState(
    val platform: Platform,
    val bucket: RatingBucket,
    val maxCount: Int
)

@Composable
fun SolvedBreakdownCard(
    cfBuckets: List<RatingBucket>,
    acBuckets: List<RatingBucket>,
    solvedProblems: List<SolvedProblem>,
    selectedFilter: PlatformFilter,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val linkOpenMode = com.savagetomato.ice.ui.components.LocalLinkOpenMode.current
    val showCf = selectedFilter != PlatformFilter.ATCODER && cfBuckets.isNotEmpty()
    val showAc = selectedFilter != PlatformFilter.CODEFORCES && acBuckets.isNotEmpty()

    val motionConfig = LocalIceMotionConfig.current
    var selectedState by remember(selectedFilter, cfBuckets, acBuckets) {
        mutableStateOf<SelectedBucketState?>(null)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = IceMotion.defaultSpatial(motionConfig)
            ),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Problems by Rating",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (selectedState == null) {
                            "Tap a rating bar to inspect solved problems"
                        } else {
                            "${selectedState!!.platform.name.lowercase().replaceFirstChar { it.uppercase() }} • ${selectedState!!.bucket.label}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (selectedState != null) {
                    IconButton(
                        onClick = { selectedState = null },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Show all rating bars",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (!showCf && !showAc) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No solved problems with rating data yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                AnimatedContent(
                    targetState = selectedState,
                    transitionSpec = {
                        fadeIn(IceMotion.fastEffects(motionConfig)) togetherWith
                            fadeOut(IceMotion.fastEffects(motionConfig))
                    },
                    label = "breakdownExpansion"
                ) { active ->
                    if (active == null) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            if (showCf) {
                                val cfMax = cfBuckets.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
                                BucketSection(
                                    title = if (showAc) "Codeforces" else null,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    buckets = cfBuckets,
                                    maxCount = cfMax,
                                    platform = Platform.CODEFORCES,
                                    onSelectBucket = { bucket ->
                                        if (bucket.count > 0) {
                                            selectedState = SelectedBucketState(Platform.CODEFORCES, bucket, cfMax)
                                        }
                                    }
                                )
                            }

                            if (showAc) {
                                val acMax = acBuckets.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
                                BucketSection(
                                    title = if (showCf) "AtCoder" else null,
                                    accentColor = MaterialTheme.colorScheme.tertiary,
                                    buckets = acBuckets,
                                    maxCount = acMax,
                                    platform = Platform.ATCODER,
                                    onSelectBucket = { bucket ->
                                        if (bucket.count > 0) {
                                            selectedState = SelectedBucketState(Platform.ATCODER, bucket, acMax)
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        val matchingProblems = remember(active, solvedProblems) {
                            solvedProblems
                                .filter { p ->
                                    p.platform == active.platform &&
                                        p.rating != null &&
                                        p.rating in active.bucket.minRating..active.bucket.maxRating
                                }
                                .sortedByDescending { it.solvedAtSeconds }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            RatingBarRow(
                                bucket = active.bucket,
                                maxCount = active.maxCount,
                                platform = active.platform,
                                onClick = { selectedState = null }
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                matchingProblems.forEach { problem ->
                                    val barColor = bucketColor(active.platform, active.bucket.minRating)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                openSolvedProblemUrl(context, problem.problemUrl(), linkOpenMode)
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(barColor)
                                            )
                                            Text(
                                                text = problem.problemName,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (problem.rating != null) {
                                                Text(
                                                    text = problem.rating.toString(),
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                                contentDescription = "Open problem",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BucketSection(
    title: String?,
    accentColor: Color,
    buckets: List<RatingBucket>,
    maxCount: Int,
    platform: Platform,
    onSelectBucket: (RatingBucket) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        buckets.forEach { bucket ->
            RatingBarRow(
                bucket = bucket,
                maxCount = maxCount,
                platform = platform,
                onClick = { onSelectBucket(bucket) }
            )
        }
    }
}

@Composable
private fun RatingBarRow(
    bucket: RatingBucket,
    maxCount: Int,
    platform: Platform,
    onClick: () -> Unit
) {
    val motionConfig = LocalIceMotionConfig.current
    val targetFraction = if (bucket.count == 0) 0f else (bucket.count.toFloat() / maxCount.toFloat())
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = IceMotion.defaultSpatial(motionConfig),
        label = "barWidth_${platform.name}_${bucket.label}"
    )
    val barColor = bucketColor(platform, bucket.minRating)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = bucket.count > 0, onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = bucket.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(48.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(14.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            if (animatedFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedFraction.coerceIn(0.03f, 1f))
                        .clip(CircleShape)
                        .background(barColor)
                )
            }
        }

        Text(
            text = bucket.count.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFeatureSettings = "tnum"
            ),
            fontWeight = if (bucket.count > 0) FontWeight.SemiBold else FontWeight.Normal,
            color = if (bucket.count > 0) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            },
            textAlign = TextAlign.End,
            modifier = Modifier.width(36.dp)
        )
    }
}

private fun bucketColor(platform: Platform, minRating: Int): Color = when (platform) {
    Platform.CODEFORCES -> when {
        minRating < 1200 -> RatingGray
        minRating < 1400 -> RatingGreen
        minRating < 1600 -> RatingCyan
        minRating < 1900 -> RatingBlue
        minRating < 2100 -> RatingViolet
        minRating < 2400 -> RatingOrange
        else -> RatingRed
    }

    Platform.ATCODER -> when {
        minRating < 400 -> RatingGray
        minRating < 800 -> RatingBrown
        minRating < 1200 -> RatingGreen
        minRating < 1600 -> RatingCyan
        minRating < 2000 -> RatingBlue
        minRating < 2400 -> RatingYellow
        minRating < 2800 -> RatingOrange
        else -> RatingRed
    }
}
