package com.savagetomato.ice.ui.practice.training

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.data.local.PracticeQueueEntity
import com.savagetomato.ice.data.local.RevisitProblemEntity
import com.savagetomato.ice.data.preferences.ContestCategoryCursor
import com.savagetomato.ice.data.preferences.ContestLadderCategory
import com.savagetomato.ice.data.preferences.PartiallySolvedContestPolicy
import com.savagetomato.ice.data.preferences.ParticipatedContestPolicy
import com.savagetomato.ice.data.preferences.PracticeSourceMode
import com.savagetomato.ice.ui.components.ExpressivePullToRefreshBox
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.theme.expressivePress

@Composable
fun PracticeModeContent(
    uiState: PracticeTrainingUiState,
    onRerollUnsolved: () -> Unit,
    onVerifyQueueItem: (PracticeQueueEntity) -> Unit,
    onToggleBookmark: (PracticeQueueEntity) -> Unit,
    onVerifyRevisitItem: (RevisitProblemEntity) -> Unit,
    onRemoveRevisitItem: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit = {},
    onCycleContestCategory: () -> Unit = {},
    onAdvanceToNextContest: () -> Unit = {},
    onSaveContestSetup: (
        Set<ContestLadderCategory>,
        Map<ContestLadderCategory, ContestCategoryCursor>,
        ParticipatedContestPolicy,
        PartiallySolvedContestPolicy
    ) -> Unit = { _, _, _, _ -> }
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
    val streakDays = uiState.currentStreakDays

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
    val nextInteraction = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = contestTitle ?: "No remaining contests",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                if (activeCategory != null) {
                    Surface(
                        onClick = onCycleCategory,
                        enabled = hasMultipleCategories,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(activeCategory.label, Modifier.padding(horizontal = 12.dp))
                        }
                    }
                }
                if (totalProblemsCount > 0) {
                    Text(
                        text = "$solvedCount/$totalProblemsCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                TextButton(
                    onClick = onNextContest,
                    enabled = hasNextContest,
                    interactionSource = nextInteraction,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .expressivePress(interactionSource = nextInteraction)
                ) {
                    Text("Next")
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
