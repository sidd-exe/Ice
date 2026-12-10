package com.savagetomato.ice.ui.practice.training

import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.savagetomato.ice.data.local.PracticeQueueEntity
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.practice.components.DifficultyDot
import com.savagetomato.ice.ui.practice.components.ratingColorFor
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.expressivePress
import kotlinx.coroutines.launch

@Composable
internal fun DailyGoalBentoHeader(
    queueItems: List<PracticeQueueEntity>,
    completedCount: Int,
    totalCount: Int,
    streakDays: Int,
    isContestLadder: Boolean,
    isGenerating: Boolean,
    isAutoVerifying: Boolean,
    shuffleEnabled: Boolean,
    onShuffle: () -> Unit
) {
    val motionConfig = LocalIceMotionConfig.current
    val scope = rememberCoroutineScope()
    val shuffleRotation = remember { Animatable(0f) }
    val shuffleInteraction = remember { MutableInteractionSource() }

    val cloverPolygon = remember {
        RoundedPolygon.star(
            numVerticesPerRadius = 4,
            innerRadius = 0.72f,
            rounding = CornerRounding(0.45f),
            innerRounding = CornerRounding(0.32f)
        ).normalized()
    }
    val androidPath = remember { android.graphics.Path() }
    val matrix = remember { Matrix() }
    val rectF = remember { RectF() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Tile (~72%): Daily Progress Showcase
        Surface(
            modifier = Modifier
                .weight(0.72f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedContent(
                            targetState = "$completedCount / $totalCount",
                            transitionSpec = {
                                fadeIn(IceMotion.fastEffects(motionConfig)) togetherWith
                                    fadeOut(IceMotion.fastEffects(motionConfig))
                            },
                            label = "dailyRatio"
                        ) { ratio ->
                            Text(
                                text = ratio,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = when {
                                isAutoVerifying -> "checking…"
                                isContestLadder -> "solved in contest"
                                else -> "solved today"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${streakDays}d",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Segmented expressive progress bar for <= 8 items; smooth linear bar for larger contests
                if (queueItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f))
                    )
                } else if (queueItems.size <= 8) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        queueItems.forEach { item ->
                            val segColor by animateColorAsState(
                                targetValue = if (item.verified) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f)
                                },
                                animationSpec = IceMotion.fastEffects(motionConfig),
                                label = "queueSegColor_${item.id}"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(segColor)
                            )
                        }
                    }
                } else {
                    val progressFraction = if (totalCount > 0) {
                        completedCount.toFloat() / totalCount.toFloat()
                    } else {
                        0f
                    }
                    val animatedProgress by animateFloatAsState(
                        targetValue = progressFraction,
                        animationSpec = IceMotion.defaultEffects(motionConfig),
                        label = "contestGoalProgress"
                    )
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f)
                    )
                }
            }
        }

        // Right Tile (~28%): Sculptural Shuffle Tile
        val tileBg = MaterialTheme.colorScheme.tertiaryContainer
        val tileFg = MaterialTheme.colorScheme.onTertiaryContainer

        Surface(
            onClick = {
                if (!isGenerating && shuffleEnabled) {
                    scope.launch {
                        shuffleRotation.snapTo(0f)
                        shuffleRotation.animateTo(
                            targetValue = 360f,
                            animationSpec = IceMotion.defaultSpatial(motionConfig)
                        )
                    }
                    onShuffle()
                }
            },
            enabled = !isGenerating && shuffleEnabled,
            interactionSource = shuffleInteraction,
            shape = RoundedCornerShape(28.dp),
            color = Color.Transparent,
            modifier = Modifier
                .weight(0.28f)
                .fillMaxHeight()
                .expressivePress(
                    interactionSource = shuffleInteraction,
                    enabled = !isGenerating && shuffleEnabled,
                    pressedScale = 0.94f
                )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    androidPath.reset()
                    cloverPolygon.toPath(androidPath)
                    androidPath.computeBounds(rectF, true)
                    matrix.reset()
                    val targetSize = size.minDimension * 0.96f
                    val scaleX = if (rectF.width() > 0f) targetSize / rectF.width() else 1f
                    val scaleY = if (rectF.height() > 0f) targetSize / rectF.height() else 1f
                    matrix.postTranslate(-rectF.centerX(), -rectF.centerY())
                    matrix.postScale(scaleX, scaleY)
                    matrix.postTranslate(size.width / 2f, size.height / 2f)
                    androidPath.transform(matrix)
                    drawPath(
                        path = androidPath.asComposePath(),
                        color = if (shuffleEnabled) tileBg else tileBg.copy(alpha = 0.55f)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(8.dp)
                ) {
                    Icon(
                        imageVector = if (isContestLadder) Icons.Rounded.SkipNext else Icons.Rounded.Shuffle,
                        contentDescription = if (isContestLadder) "Next contest" else "Shuffle practice problems",
                        tint = if (shuffleEnabled) tileFg else tileFg.copy(alpha = 0.5f),
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                if (!isContestLadder) {
                                    rotationZ = shuffleRotation.value
                                }
                            }
                    )
                    Text(
                        text = if (isContestLadder) "Next" else "Shuffle",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (shuffleEnabled) tileFg else tileFg.copy(alpha = 0.5f),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PracticeQueueSegmentedRow(
    index: Int,
    totalCount: Int,
    item: PracticeQueueEntity,
    showDifficulty: Boolean,
    isVerifying: Boolean,
    isBookmarked: Boolean,
    onOpen: () -> Unit,
    onVerify: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val motionConfig = LocalIceMotionConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = groupedCardShape(index = index, count = totalCount)
    val platform = runCatching { Platform.valueOf(item.platform) }.getOrDefault(Platform.CODEFORCES)
    val tags = remember(item.tagsCsv) {
        item.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(3)
    }

    val containerColor by animateColorAsState(
        targetValue = if (item.verified) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = IceMotion.fastEffects(motionConfig),
        label = "queueRowBg_${item.id}"
    )

    Surface(
        onClick = onOpen,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .expressivePress(
                interactionSource = interactionSource,
                pressedScale = 0.985f
            ),
        shape = shape,
        color = containerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Leading Morphing Number -> 4-Leaf Clover Checkmark Badge
            MorphingQueueBadge(
                number = index + 1,
                verified = item.verified
            )

            // Center Editorial Stack
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val codeLabel = if (platform == Platform.CODEFORCES) {
                        "CF ${item.contestId}${item.problemIndex}"
                    } else {
                        "AC ${item.contestId.uppercase()} ${item.problemIndex}"
                    }
                    Text(
                        text = codeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )

                    if (showDifficulty && item.difficulty != null) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            DifficultyDot(platform = platform, rating = item.difficulty)
                            Text(
                                text = item.difficulty.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = ratingColorFor(platform, item.difficulty),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                if (tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tags.forEach { tag ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Trailing Compact Action Pair
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconToggleButton(
                    checked = isBookmarked,
                    onCheckedChange = { onToggleBookmark() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        color = if (isBookmarked) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (isBookmarked) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = if (isBookmarked) "Remove from Revisit" else "Bookmark to Revisit",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onVerify,
                    enabled = !item.verified && !isVerifying,
                    modifier = Modifier.size(48.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        color = if (item.verified) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = when {
                            item.verified && isVerifying -> MaterialTheme.colorScheme.primary
                            item.verified -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                isVerifying -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                                item.verified -> {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Verified AC",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Verify AC on Judge",
                                        modifier = Modifier.size(18.dp)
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

@Composable
private fun MorphingQueueBadge(
    number: Int,
    verified: Boolean
) {
    val motionConfig = LocalIceMotionConfig.current
    val morphFraction by animateFloatAsState(
        targetValue = if (verified) 1f else 0f,
        animationSpec = IceMotion.defaultSpatial(motionConfig),
        label = "badgeMorph_$number"
    )
    val badgeColor by animateColorAsState(
        targetValue = if (verified) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = IceMotion.fastEffects(motionConfig),
        label = "badgeColor_$number"
    )

    val circlePoly = remember { RoundedPolygon.circle(numVertices = 8).normalized() }
    val cloverPoly = remember {
        RoundedPolygon.star(
            numVerticesPerRadius = 4,
            innerRadius = 0.68f,
            rounding = CornerRounding(0.42f),
            innerRounding = CornerRounding(0.30f)
        ).normalized()
    }
    val morph = remember(circlePoly, cloverPoly) { Morph(circlePoly, cloverPoly) }
    val androidPath = remember { android.graphics.Path() }
    val matrix = remember { Matrix() }
    val rectF = remember { RectF() }

    Box(
        modifier = Modifier.size(40.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            androidPath.reset()
            morph.toPath(morphFraction.coerceIn(0f, 1f), androidPath)
            androidPath.computeBounds(rectF, true)
            matrix.reset()
            val targetSize = size.minDimension * 0.94f
            val scaleX = if (rectF.width() > 0f) targetSize / rectF.width() else 1f
            val scaleY = if (rectF.height() > 0f) targetSize / rectF.height() else 1f
            matrix.postTranslate(-rectF.centerX(), -rectF.centerY())
            matrix.postScale(scaleX, scaleY)
            matrix.postTranslate(size.width / 2f, size.height / 2f)
            androidPath.transform(matrix)
            drawPath(path = androidPath.asComposePath(), color = badgeColor)
        }

        if (verified) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Solved",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Text(
                text = number.toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
