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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
import com.savagetomato.ice.data.local.PracticeHistoryEntity
import com.savagetomato.ice.data.local.PracticeQueueEntity
import com.savagetomato.ice.data.local.RevisitProblemEntity
import com.savagetomato.ice.data.preferences.ContestCategoryCursor
import com.savagetomato.ice.data.preferences.ContestLadderCategory
import com.savagetomato.ice.data.preferences.PartiallySolvedContestPolicy
import com.savagetomato.ice.data.preferences.ParticipatedContestPolicy
import com.savagetomato.ice.data.preferences.PracticeSourceMode
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.ui.components.ExpressivePullToRefreshBox
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.practice.components.DifficultyDot
import com.savagetomato.ice.ui.practice.components.ratingColorFor
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.expressivePress
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun PracticeModeContent(
    uiState: PracticeTrainingUiState,
    onRefresh: () -> Unit = {},
    onRerollUnsolved: () -> Unit,
    onVerifyQueueItem: (PracticeQueueEntity) -> Unit,
    onToggleBookmark: (PracticeQueueEntity) -> Unit,
    onVerifyRevisitItem: (RevisitProblemEntity) -> Unit,
    onRemoveRevisitItem: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onCycleContestCategory: () -> Unit = {},
    onAdvanceToNextContest: () -> Unit = {},
    onSaveContestSetup: (
        Set<ContestLadderCategory>,
        Map<ContestLadderCategory, ContestCategoryCursor>,
        ParticipatedContestPolicy,
        PartiallySolvedContestPolicy
    ) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val linkOpenMode = LocalLinkOpenMode.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val haptics = LocalIceHaptics.current

    var showSetupSheet by remember { mutableStateOf(false) }

    val sourceMode = uiState.contestLadderPrefs.sourceMode
    val isContestLadder = sourceMode == PracticeSourceMode.CONTEST_ORDER
    val needsContestSetup = isContestLadder && (
        !uiState.contestLadderPrefs.hasCompletedSetup ||
            uiState.contestLadderPrefs.selectedCategories.isEmpty()
        )

    val activeQueue = if (isContestLadder) {
        uiState.contestQueueItems
    } else {
        uiState.queueItems
    }
    val totalCount = activeQueue.size
    val completedCount = activeQueue.count { it.verified }
    val streakDays = remember(uiState.historyItems) {
        computeCurrentPracticeStreak(uiState.historyItems)
    }

    ExpressivePullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = bottomBarPadding + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        if (isContestLadder && !needsContestSetup) {
            item(key = "contest_context_ribbon") {
                ContestContextRibbon(
                    activeCategory = uiState.contestLadderPrefs.activeCategory,
                    hasMultipleCategories = uiState.contestLadderPrefs.selectedCategories.size > 1,
                    contestTitle = uiState.activeContestTitle,
                    solvedCount = uiState.activeContestSolvedCount,
                    totalProblemsCount = uiState.activeContestAllProblemsCount,
                    hasNextContest = uiState.hasNextContest,
                    onCycleCategory = {
                        haptics.tick()
                        onCycleContestCategory()
                    },
                    onNextContest = {
                        haptics.click()
                        onAdvanceToNextContest()
                    }
                )
            }
        }

        item(key = "daily_bento_header") {
            DailyGoalBentoHeader(
                queueItems = activeQueue,
                completedCount = completedCount,
                totalCount = totalCount,
                streakDays = streakDays,
                isContestLadder = isContestLadder,
                isGenerating = uiState.isGeneratingQueue,
                isAutoVerifying = uiState.isAutoVerifying,
                shuffleEnabled = if (isContestLadder) {
                    !needsContestSetup && uiState.hasNextContest
                } else {
                    !uiState.isGeneratingQueue && activeQueue.any { !it.verified }
                },
                onShuffle = {
                    haptics.click()
                    if (isContestLadder) {
                        onAdvanceToNextContest()
                    } else {
                        onRerollUnsolved()
                    }
                }
            )
        }

        if (needsContestSetup) {
            item(key = "contest_setup_prompt") {
                ContestLadderFirstTimeCard(
                    onOpenSetup = {
                        haptics.click()
                        showSetupSheet = true
                    }
                )
            }
        } else {
            if (activeQueue.isEmpty() && !uiState.isGeneratingQueue) {
                item(key = "empty_queue") {
                    if (isContestLadder) {
                        EmptyContestLadderCard(
                            onOpenSetup = {
                                haptics.click()
                                showSetupSheet = true
                            }
                        )
                    } else {
                        EmptyQueueCard(onOpenSettings = onOpenSettings)
                    }
                }
            } else if (activeQueue.isNotEmpty()) {
                item(key = "queue_stack") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        activeQueue.forEachIndexed { index, item ->
                            val isVerifying = item.id in uiState.verifyingIds
                            val isBookmarked = item.problemId in uiState.activeRevisitProblemIds
                            PracticeQueueSegmentedRow(
                                index = index,
                                totalCount = activeQueue.size,
                                item = item,
                                showDifficulty = uiState.showDifficulty,
                                isVerifying = isVerifying,
                                isBookmarked = isBookmarked,
                                onOpen = {
                                    haptics.click()
                                    openExternalUrl(context, item.url, linkOpenMode)
                                },
                                onVerify = {
                                    haptics.click()
                                    onVerifyQueueItem(item)
                                },
                                onToggleBookmark = {
                                    haptics.tick()
                                    onToggleBookmark(item)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (uiState.revisitPrefs.showRevisitSection) {
            item(key = "revisit_deck_header") {
                RevisitDeckHeader(
                    count = uiState.revisitItems.size,
                    sortLabel = uiState.revisitPrefs.revisitOrder.label
                )
            }

            if (uiState.revisitItems.isEmpty()) {
                item(key = "empty_revisit") {
                    EmptyRevisitCard()
                }
            } else {
                item(key = "revisit_carousel") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(
                            items = uiState.revisitItems,
                            key = { "revisit_${it.problemId}" }
                        ) { revisit ->
                            val isVerifying = revisit.problemId in uiState.verifyingIds
                            RevisitFlashcard(
                                item = revisit,
                                showDifficulty = uiState.showDifficulty,
                                isVerifying = isVerifying,
                                onOpen = {
                                    haptics.click()
                                    openExternalUrl(context, revisit.url, linkOpenMode)
                                },
                                onVerifyMastered = {
                                    haptics.click()
                                    onVerifyRevisitItem(revisit)
                                },
                                onRemove = {
                                    haptics.tick()
                                    onRemoveRevisitItem(revisit.problemId)
                                },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (showSetupSheet) {
        ContestLadderSetupSheet(
            initialPrefs = uiState.contestLadderPrefs,
            catalogContests = uiState.catalogContests,
            hasCfHandle = uiState.cfHandle.isNotBlank(),
            hasAcHandle = uiState.acHandle.isNotBlank(),
            onDismiss = { showSetupSheet = false },
            onSave = { categories, cursors, participated, partial ->
                showSetupSheet = false
                onSaveContestSetup(categories, cursors, participated, partial)
            }
        )
    }
}

@Composable
private fun ContestLadderFirstTimeCard(
    onOpenSetup: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Welcome to Contest Ladder",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "Pick your contest categories (Div. 2, Educational, ABC, ARC…), choose where to start, and let ice automatically skip contests you already completed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            )
            Button(
                onClick = onOpenSetup,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Configure Contest Ladder")
            }
        }
    }
}

@Composable
private fun ContestContextRibbon(
    activeCategory: ContestLadderCategory?,
    hasMultipleCategories: Boolean,
    contestTitle: String?,
    solvedCount: Int,
    totalProblemsCount: Int,
    hasNextContest: Boolean,
    onCycleCategory: () -> Unit,
    onNextContest: () -> Unit
) {
    val motionConfig = LocalIceMotionConfig.current
    val nextInteraction = remember { MutableInteractionSource() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (activeCategory != null) {
                Surface(
                    onClick = { if (hasMultipleCategories) onCycleCategory() },
                    enabled = hasMultipleCategories,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    AnimatedContent(
                        targetState = activeCategory.label,
                        transitionSpec = {
                            fadeIn(IceMotion.fastEffects(motionConfig)) togetherWith
                                fadeOut(IceMotion.fastEffects(motionConfig))
                        },
                        label = "ribbonCategory"
                    ) { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = contestTitle ?: "No remaining contests",
                transitionSpec = {
                    fadeIn(IceMotion.fastEffects(motionConfig)) togetherWith
                        fadeOut(IceMotion.fastEffects(motionConfig))
                },
                label = "ribbonContestTitle",
                modifier = Modifier.weight(1f)
            ) { title ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (totalProblemsCount > 0) {
                        Text(
                            text = "$solvedCount/$totalProblemsCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Surface(
                onClick = onNextContest,
                enabled = hasNextContest,
                interactionSource = nextInteraction,
                shape = CircleShape,
                color = if (hasNextContest) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier.expressivePress(
                    interactionSource = nextInteraction,
                    enabled = hasNextContest,
                    pressedScale = 0.94f
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = null,
                        tint = if (hasNextContest) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Next",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (hasNextContest) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyContestLadderCard(onOpenSetup: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "No eligible contests found",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Sync the Problemset catalog or adjust your Contest Ladder categories and skip rules.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilledTonalButton(
                onClick = onOpenSetup,
                shape = CircleShape
            ) {
                Text("Edit Contest Ladder")
            }
        }
    }
}

@Composable
private fun DailyGoalBentoHeader(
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
private fun PracticeQueueSegmentedRow(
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalIconToggleButton(
                    checked = isBookmarked,
                    onCheckedChange = { onToggleBookmark() },
                    colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove from Revisit" else "Bookmark to Revisit",
                        modifier = Modifier.size(18.dp)
                    )
                }

                FilledTonalIconButton(
                    onClick = onVerify,
                    enabled = !item.verified && !isVerifying,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (item.verified) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (item.verified) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        disabledContainerColor = if (item.verified) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        disabledContentColor = if (item.verified) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    ),
                    modifier = Modifier.size(36.dp)
                ) {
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

@Composable
private fun RevisitDeckHeader(
    count: Int,
    sortLabel: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Revisit Deck",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = sortLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RevisitFlashcard(
    item: RevisitProblemEntity,
    showDifficulty: Boolean,
    isVerifying: Boolean,
    onOpen: () -> Unit,
    onVerifyMastered: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val platform = runCatching { Platform.valueOf(item.platform) }.getOrDefault(Platform.CODEFORCES)
    val tags = remember(item.tagsCsv) {
        item.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(2)
    }

    Surface(
        onClick = onOpen,
        interactionSource = interactionSource,
        modifier = modifier
            .width(232.dp)
            .expressivePress(
                interactionSource = interactionSource,
                pressedScale = 0.97f
            ),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = if (platform == Platform.CODEFORCES) "CF ${item.contestId}${item.problemIndex}" else "AC",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (showDifficulty && item.difficulty != null) {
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
                                color = ratingColorFor(platform, item.difficulty)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove from Revisit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(44.dp)
            )

            if (tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tags.forEach { tag ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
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
            } else {
                Spacer(modifier = Modifier.height(18.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { if (!isVerifying) onVerifyMastered() },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isVerifying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = if (isVerifying) "Checking" else "Mastered",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyQueueCard(onOpenSettings: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "No matching unsolved problems",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Sync the Problemset catalog or adjust your difficulty & tag filters in Practice Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilledTonalButton(
                onClick = onOpenSettings,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Adjust Practice Settings")
            }
        }
    }
}

@Composable
private fun EmptyRevisitCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Text(
            text = "Bookmark any problem from Today's Queue or Problemset to build your Revisit Deck.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

private fun computeCurrentPracticeStreak(history: List<PracticeHistoryEntity>): Int {
    if (history.isEmpty()) return 0
    val completedDates = history.mapNotNull {
        runCatching { LocalDate.parse(it.completedDate) }.getOrNull()
    }.toSet()
    if (completedDates.isEmpty()) return 0
    val today = LocalDate.now()
    var cursor = if (today in completedDates) today else today.minusDays(1)
    var streak = 0
    while (cursor in completedDates) {
        streak++
        cursor = cursor.minusDays(1)
    }
    return streak
}
