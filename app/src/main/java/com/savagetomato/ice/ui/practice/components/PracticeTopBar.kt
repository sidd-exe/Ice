package com.savagetomato.ice.ui.practice.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.practice.problemset.ProblemsetSearchBar
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig

enum class PracticeTopMode(val label: String) {
    PRACTICE("Practice"),
    PROBLEMSET("Problemset")
}

@Composable
fun PracticeTopBar(
    mode: PracticeTopMode,
    onModeChange: (PracticeTopMode) -> Unit,
    onOpenReport: () -> Unit,
    onOpenSettings: () -> Unit,
    platform: Platform,
    searchQuery: String,
    isSearchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectPlatform: (Platform) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalIceHaptics.current
    val motionConfig = LocalIceMotionConfig.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val toggleNextMode = {
                    val next = if (mode == PracticeTopMode.PRACTICE) {
                        PracticeTopMode.PROBLEMSET
                    } else {
                        PracticeTopMode.PRACTICE
                    }
                    haptics.click()
                    onModeChange(next)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedContent(
                        targetState = mode,
                        transitionSpec = {
                            fadeIn(IceMotion.fastEffects(motionConfig)) togetherWith
                                fadeOut(IceMotion.fastEffects(motionConfig))
                        },
                        label = "practiceTopBarTitle"
                    ) { activeMode ->
                        Text(
                            text = activeMode.label,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { toggleNextMode() }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }

                    val toggleSelected = mode == PracticeTopMode.PROBLEMSET
                    IconToggleButton(
                        checked = toggleSelected,
                        onCheckedChange = { toggleNextMode() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(34.dp),
                            shape = CircleShape,
                            color = if (toggleSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = if (toggleSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        ) {
                            androidx.compose.foundation.layout.Box(
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Switch between Practice and Problemset",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                AnimatedContent(
                    targetState = mode,
                    transitionSpec = {
                        fadeIn(IceMotion.fastEffects(motionConfig)) togetherWith
                            fadeOut(IceMotion.fastEffects(motionConfig))
                    },
                    label = "practiceTopBarActions"
                ) { activeMode ->
                    when (activeMode) {
                        PracticeTopMode.PRACTICE -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.click()
                                        onOpenReport()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Insights,
                                        contentDescription = "Practice Report",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.click()
                                        onOpenSettings()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Practice Settings",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        PracticeTopMode.PROBLEMSET -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.click()
                                        if (isSearchExpanded) {
                                            onSearchQueryChange("")
                                            onSearchExpandedChange(false)
                                        } else {
                                            onSearchExpandedChange(true)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = if (isSearchExpanded) "Close search" else "Search problems",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                ConnectedButtonGroup(
                                    options = listOf(
                                        Platform.CODEFORCES to "C",
                                        Platform.ATCODER to "A"
                                    ),
                                    selected = platform,
                                    onSelect = onSelectPlatform,
                                    showCheckIcon = false,
                                    compact = true,
                                    fillWidth = false
                                )
                            }
                        }
                    }
                }
            }

            ProblemsetSearchBar(
                isSearchVisible = mode == PracticeTopMode.PROBLEMSET && isSearchExpanded,
                onQueryChange = onSearchQueryChange,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                initialQuery = searchQuery,
                placeholder = if (platform == Platform.CODEFORCES) {
                    "Search e.g. 1950C or Two Pointers"
                } else {
                    "Search e.g. ABC350"
                },
                onClose = {
                    onSearchQueryChange("")
                    onSearchExpandedChange(false)
                }
            )
        }
    }
}
