package com.savagetomato.ice.ui.practice.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.PracticeContestRow
import com.savagetomato.ice.domain.model.PracticeProblem
import com.savagetomato.ice.domain.model.ProblemStatus
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.theme.expressivePress
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PracticeContestTableRow(
    contest: PracticeContestRow,
    showDifficulty: Boolean,
    onContestTitleClick: () -> Unit,
    onProblemClick: (PracticeProblem) -> Unit,
    onProblemLongPress: (PracticeProblem) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalIceHaptics.current
    val dateText = remember(contest.startTimeSeconds) {
        if (contest.startTimeSeconds > 0L) {
            Instant.ofEpochSecond(contest.startTimeSeconds)
                .atZone(ZoneId.systemDefault())
                .format(CONTEST_DATE_FORMATTER)
        } else {
            ""
        }
    }
    val solvedCount = remember(contest.problems) {
        contest.problems.count { it.status == ProblemStatus.SOLVED }
    }
    val totalCount = contest.problems.size
    val allSolved = totalCount > 0 && solvedCount == totalCount

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            haptics.click()
                            onContestTitleClick()
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = contest.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = "Open contest",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                        modifier = Modifier.size(13.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (dateText.isNotEmpty()) {
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (allSolved) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    ) {
                        Text(
                            text = "$solvedCount/$totalCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (allSolved) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                contest.problems.forEach { problem ->
                    PracticeProblemTile(
                        problem = problem,
                        showDifficulty = showDifficulty,
                        onClick = { onProblemClick(problem) },
                        onLongClick = { onProblemLongPress(problem) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PracticeProblemTile(
    problem: PracticeProblem,
    showDifficulty: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val haptics = LocalIceHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val (cellBg, cellFg) = statusColors(problem.status)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cellBg,
        tonalElevation = if (problem.status == ProblemStatus.UNSOLVED) 1.dp else 0.dp,
        modifier = Modifier
            .widthIn(min = 84.dp, max = 148.dp)
            .expressivePress(
                interactionSource = interactionSource,
                restingCorner = 16.dp,
                pressedCorner = 10.dp
            )
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    haptics.click()
                    onClick()
                },
                onLongClick = {
                    haptics.longPress()
                    onLongClick()
                }
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (showDifficulty) {
                    DifficultyDot(
                        platform = problem.platform,
                        rating = problem.rating
                    )
                }
                Text(
                    text = problem.problemIndex,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cellFg
                )
                if (showDifficulty && problem.rating != null) {
                    Surface(
                        shape = CircleShape,
                        color = cellFg.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = problem.rating.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = cellFg,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                if (problem.status == ProblemStatus.SOLVED) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Solved",
                        tint = cellFg,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Text(
                text = problem.title,
                style = MaterialTheme.typography.labelSmall,
                color = cellFg.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private val CONTEST_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM yyyy")
