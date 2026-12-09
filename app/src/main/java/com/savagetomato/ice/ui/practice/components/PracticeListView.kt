package com.savagetomato.ice.ui.practice.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.ProblemStatus
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.practice.PracticeProblemListItem
import com.savagetomato.ice.ui.theme.expressivePress

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun PracticeProblemListItemRow(
    item: PracticeProblemListItem,
    showDifficulty: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalIceHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val problem = item.problem
    val (bgColor, fgColor) = statusColors(problem.status)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .expressivePress(
                interactionSource = interactionSource,
                restingCorner = 20.dp,
                pressedCorner = 12.dp
            )
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    haptics.click()
                    onClick()
                },
                onLongClick = {
                    haptics.longPress()
                    onLongPress()
                }
            ),
        shape = RoundedCornerShape(20.dp),
        color = bgColor
    ) {
        ListItem(
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = fgColor,
                supportingColor = fgColor.copy(alpha = 0.78f),
                leadingIconColor = fgColor,
                trailingIconColor = fgColor
            ),
            leadingContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showDifficulty) {
                        DifficultyDot(platform = problem.platform, rating = problem.rating)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = fgColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = problem.problemIndex,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = fgColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            },
            headlineContent = {
                Text(
                    text = problem.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            supportingContent = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${problem.rawContestId.uppercase()} • ${item.contestTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (problem.tags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            problem.tags.take(3).forEach { tag ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            trailingContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (showDifficulty && problem.rating != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = problem.rating.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    when (problem.status) {
                        ProblemStatus.SOLVED -> Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Solved",
                            tint = fgColor,
                            modifier = Modifier.size(18.dp)
                        )
                        ProblemStatus.ATTEMPTED -> Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Attempted",
                            tint = fgColor,
                            modifier = Modifier.size(18.dp)
                        )
                        ProblemStatus.UNSOLVED -> Unit
                    }
                }
            }
        )
    }
}
