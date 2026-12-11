package com.savagetomato.ice.ui.practice.training

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.data.local.PracticeQueueEntity
import com.savagetomato.ice.ui.components.ExpressivePullToRefreshBox
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding

@Composable
fun PracticeModeContent(
    uiState: PracticeTrainingUiState,
    onRerollUnsolved: () -> Unit,
    onVerifyQueueItem: (PracticeQueueEntity) -> Unit,
    onToggleBookmark: (PracticeQueueEntity) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit = {}
) {
    val context = LocalContext.current
    val linkOpenMode = LocalLinkOpenMode.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val haptics = LocalIceHaptics.current

    val activeQueue = uiState.queueItems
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
            item(key = "daily_bento_header") {
                DailyGoalBentoHeader(
                    queueItems = activeQueue,
                    completedCount = completedCount,
                    totalCount = totalCount,
                    streakDays = streakDays,
                    isGenerating = uiState.isGeneratingQueue,
                    isAutoVerifying = uiState.isAutoVerifying,
                    shuffleEnabled = !uiState.isGeneratingQueue && activeQueue.any { !it.verified },
                    onShuffle = {
                        haptics.click()
                        onRerollUnsolved()
                    }
                )
            }

            if (activeQueue.isEmpty() && !uiState.isGeneratingQueue) {
                item(key = "empty_queue") { EmptyQueueCard(onOpenSettings = onOpenSettings) }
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
