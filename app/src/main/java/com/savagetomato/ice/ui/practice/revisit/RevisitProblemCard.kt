package com.savagetomato.ice.ui.practice.revisit

import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.savagetomato.ice.data.local.RevisitProblemEntity
import com.savagetomato.ice.data.preferences.RevisitLayout
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.ProblemStatus
import com.savagetomato.ice.ui.components.buildCenteredPath
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.practice.components.DifficultyDot
import com.savagetomato.ice.ui.practice.components.ratingColorFor
import com.savagetomato.ice.ui.practice.components.statusColors
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.expressivePress

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RevisitProblemCard(
    item: RevisitProblemEntity,
    judgeStatus: ProblemStatus,
    isVerifying: Boolean,
    layout: RevisitLayout,
    shape: RoundedCornerShape,
    onOpen: () -> Unit,
    onVerifyOrToggleMastery: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalIceHaptics.current
    val motionConfig = LocalIceMotionConfig.current
    val colors = MaterialTheme.colorScheme
    val platform = remember(item.platform) {
        Platform.entries.firstOrNull { it.name == item.platform } ?: Platform.CODEFORCES
    }
    val platformTag = if (platform == Platform.CODEFORCES) "CF" else "AC"
    val topics = remember(item.tagsCsv) { item.topics() }
    val rowInteraction = remember { MutableInteractionSource() }

    val cardColor by animateColorAsState(
        targetValue = if (item.mastered) {
            colors.primaryContainer.copy(alpha = 0.34f)
        } else {
            colors.surfaceContainer
        },
        animationSpec = IceMotion.fastEffects(motionConfig),
        label = "revisitCardBg",
    )

    val dismissState = rememberSwipeToDismissBoxState()
    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                if (item.mastered) haptics.tick() else haptics.click()
                onVerifyOrToggleMastery()
                dismissState.reset()
            }
            SwipeToDismissBoxValue.EndToStart -> {
                haptics.tick()
                onRemove()
            }
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.clip(shape),
        backgroundContent = {
            SwipeActionBackground(
                direction = dismissState.dismissDirection,
                mastered = item.mastered,
                shape = shape,
            )
        },
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .expressivePress(interactionSource = rowInteraction, pressedScale = 0.985f)
                .clickable(
                    interactionSource = rowInteraction,
                    indication = androidx.compose.material3.ripple(),
                    onClick = {
                        haptics.click()
                        onOpen()
                    },
                ),
            shape = shape,
            color = cardColor,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MorphingMasteryBadge(
                    indexLabel = item.problemIndex.ifBlank { platformTag },
                    mastered = item.mastered,
                    platform = platform,
                    rating = item.difficulty,
                    onClick = {
                        if (item.mastered) haptics.tick() else haptics.click()
                        onVerifyOrToggleMastery()
                    },
                )

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (item.mastered) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (item.mastered) colors.onSurfaceVariant else colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val code = item.contestId.removePrefix("cf_").removePrefix("ac_")
                        val codeLabel = if (code.isNotBlank() && platform == Platform.CODEFORCES) {
                            "$platformTag $code${item.problemIndex}"
                        } else {
                            platformTag
                        }
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceContainerHighest,
                        ) {
                            Text(
                                text = codeLabel,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            DifficultyDot(platform = platform, rating = item.difficulty)
                            val ratingText = item.difficulty?.toString() ?: "Unrated"
                            val ratingTint = item.difficulty?.let { ratingColorFor(platform, it) }
                                ?: colors.onSurfaceVariant
                            Text(
                                text = ratingText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = ratingTint,
                                maxLines = 1,
                            )
                        }

                        if (judgeStatus != ProblemStatus.UNSOLVED) {
                            JudgeStatusChip(status = judgeStatus)
                        }
                    }

                    if (layout == RevisitLayout.CARDS && topics.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            topics.take(3).forEach { topic ->
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = topic,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (topics.size > 3) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfaceContainerHigh,
                                ) {
                                    Text(
                                        text = "+${topics.size - 3}",
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                IconButton(
                    onClick = {
                        if (item.mastered) haptics.tick() else haptics.click()
                        onVerifyOrToggleMastery()
                    },
                    enabled = !isVerifying,
                    modifier = Modifier.size(48.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        color = when {
                            item.mastered -> colors.primaryContainer
                            judgeStatus == ProblemStatus.SOLVED -> statusColors(ProblemStatus.SOLVED).first
                            else -> colors.surfaceContainerHigh
                        },
                        contentColor = when {
                            item.mastered -> colors.primary
                            judgeStatus == ProblemStatus.SOLVED -> statusColors(ProblemStatus.SOLVED).second
                            else -> colors.onSurface
                        },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = Triple(isVerifying, item.mastered, judgeStatus),
                                transitionSpec = {
                                    fadeIn(IceMotion.fastEffects(motionConfig)) togetherWith
                                        fadeOut(IceMotion.fastEffects(motionConfig))
                                },
                                label = "revisitVerifyIcon",
                            ) { (checking, mastered, _) ->
                                when {
                                    checking -> CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    mastered -> Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Mastered — tap to move to review",
                                        modifier = Modifier.size(18.dp),
                                    )
                                    else -> Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Verify submission on judge",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                IconButton(
                    onClick = {
                        haptics.tick()
                        onRemove()
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove from Revisit",
                        modifier = Modifier.size(18.dp),
                        tint = colors.onSurfaceVariant.copy(alpha = 0.78f),
                    )
                }
            }
        }
    }
}

@Composable
private fun JudgeStatusChip(status: ProblemStatus) {
    val (bg, fg) = statusColors(status)
    val (label, icon) = when (status) {
        ProblemStatus.SOLVED -> "Solved" to Icons.Rounded.CheckCircle
        ProblemStatus.ATTEMPTED -> "Tried" to Icons.Rounded.Schedule
        ProblemStatus.UNSOLVED -> return
    }
    Surface(shape = CircleShape, color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(12.dp), tint = fg)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SwipeActionBackground(
    direction: SwipeToDismissBoxValue,
    mastered: Boolean,
    shape: RoundedCornerShape,
) {
    val colors = MaterialTheme.colorScheme
    val isRemove = direction == SwipeToDismissBoxValue.EndToStart
    val isToggle = direction == SwipeToDismissBoxValue.StartToEnd
    val container = when {
        isRemove -> colors.errorContainer
        isToggle -> colors.primaryContainer
        else -> Color.Transparent
    }
    val tint = when {
        isRemove -> colors.onErrorContainer
        isToggle -> colors.onPrimaryContainer
        else -> Color.Transparent
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = shape,
        color = container,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentAlignment = if (isRemove) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            if (isRemove) {
                Icon(Icons.Rounded.BookmarkRemove, contentDescription = null, tint = tint)
            } else if (isToggle) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = if (mastered) "Mark to review" else "Verify solve",
                    tint = tint,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MorphingMasteryBadge(
    indexLabel: String,
    mastered: Boolean,
    platform: Platform,
    rating: Int?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motionConfig = LocalIceMotionConfig.current
    val interactionSource = remember { MutableInteractionSource() }

    val morphProgress by animateFloatAsState(
        targetValue = if (mastered) 1f else 0f,
        animationSpec = IceMotion.defaultSpatial(motionConfig),
        label = "revisitBadgeMorph",
    )
    val accentColor = remember(platform, rating, colors) {
        rating?.let { ratingColorFor(platform, it) }
    }
    val badgeBg by animateColorAsState(
        targetValue = when {
            mastered -> colors.primary
            accentColor != null -> accentColor.copy(alpha = 0.16f)
            else -> colors.secondaryContainer
        },
        animationSpec = IceMotion.fastEffects(motionConfig),
        label = "revisitBadgeBg",
    )
    val badgeFg by animateColorAsState(
        targetValue = when {
            mastered -> colors.onPrimary
            accentColor != null -> accentColor
            else -> colors.onSecondaryContainer
        },
        animationSpec = IceMotion.fastEffects(motionConfig),
        label = "revisitBadgeFg",
    )

    val morph = remember {
        Morph(
            MaterialShapes.Circle.normalized(),
            MaterialShapes.Cookie7Sided.normalized(),
        )
    }
    val androidPath = remember { android.graphics.Path() }
    val matrix = remember { Matrix() }
    val bounds = remember { RectF() }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .expressivePress(interactionSource = interactionSource, pressedScale = 0.9f)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Checkbox,
                onClick = onClick,
            )
            .semantics {
                contentDescription = if (mastered) "Mastered" else "Problem $indexLabel"
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val composePath = buildCenteredPath(
                    morph = morph,
                    progress = morphProgress.coerceIn(0f, 1f),
                    shapeSize = size.minDimension,
                    centerX = center.x,
                    centerY = center.y,
                    androidPath = androidPath,
                    matrix = matrix,
                    rectF = bounds,
                )
                drawPath(path = composePath, color = badgeBg)
            }

            if (mastered) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                    tint = badgeFg,
                )
            } else {
                Text(
                    text = indexLabel.take(3),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = badgeFg,
                    maxLines = 1,
                )
            }
        }
    }
}
