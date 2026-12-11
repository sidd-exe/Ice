package com.savagetomato.ice.ui.practice.revisit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.data.local.CatalogContestEntity
import com.savagetomato.ice.data.local.RevisitProblemEntity
import com.savagetomato.ice.data.preferences.RevisitAttemptFilter
import com.savagetomato.ice.data.preferences.RevisitGrouping
import com.savagetomato.ice.data.preferences.RevisitLayout
import com.savagetomato.ice.data.preferences.RevisitMastery
import com.savagetomato.ice.data.preferences.RevisitPlatform
import com.savagetomato.ice.data.preferences.RevisitSort
import com.savagetomato.ice.data.preferences.RevisitViewOptions
import com.savagetomato.ice.domain.model.ProblemStatus
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.ExpressiveCloverActionTile
import com.savagetomato.ice.ui.components.ExpressivePullToRefreshBox
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.IceTheme
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import kotlinx.coroutines.launch

@Composable
internal fun RevisitScreen(
    saved: List<RevisitProblemEntity>?,
    contests: List<CatalogContestEntity>,
    options: RevisitViewOptions,
    onApplyOptions: (RevisitViewOptions) -> Unit,
    onRemove: suspend (String) -> RevisitProblemEntity?,
    onRestore: suspend (RevisitProblemEntity) -> Unit,
    onVerifyOrToggleMastery: (RevisitProblemEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    solvedIds: Set<String> = emptySet(),
    attemptedIds: Set<String> = emptySet(),
    verifyingIds: Set<String> = emptySet(),
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
) {
    val context = LocalContext.current
    val linkMode = LocalLinkOpenMode.current
    val haptics = LocalIceHaptics.current
    val motionConfig = LocalIceMotionConfig.current
    val bottomPadding = LocalBottomBarPadding.current
    val scope = rememberCoroutineScope()
    var showOptions by rememberSaveable { mutableStateOf(false) }
    val collapsed = remember { mutableStateMapOf<String, Boolean>() }

    val loaded = saved ?: emptyList()
    val grouped = remember(loaded, contests, options, solvedIds, attemptedIds) {
        groupRevisitProblems(loaded, contests, options, solvedIds, attemptedIds)
    }
    val pending = remember(grouped) { pendingRevisitProblems(grouped.values) }
    val topicCounts = remember(loaded) {
        buildMap {
            loaded.forEach { problem ->
                problem.topics().forEach { topic -> put(topic, (get(topic) ?: 0) + 1) }
            }
        }
    }
    val judgeCounts = remember(loaded, solvedIds, attemptedIds) {
        var solved = 0
        var tried = 0
        var untried = 0
        loaded.forEach { problem ->
            when (revisitProblemStatus(problem.problemId, solvedIds, attemptedIds)) {
                ProblemStatus.SOLVED -> solved++
                ProblemStatus.ATTEMPTED -> tried++
                ProblemStatus.UNSOLVED -> untried++
            }
        }
        Triple(solved, tried, untried)
    }
    val activeFilters = remember(options) {
        listOf(
            options.grouping != RevisitGrouping.CONTEST,
            options.platform != RevisitPlatform.ALL,
            options.attemptFilter != RevisitAttemptFilter.ALL,
            options.sort != RevisitSort.RECENT,
            options.layout != RevisitLayout.CARDS,
            options.topics.isNotEmpty(),
        ).count { it }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "Revisit",
            onBack = {
                haptics.click()
                onBack()
            },
            actions = {
                FilledTonalIconButton(
                    onClick = {
                        haptics.click()
                        showOptions = true
                    },
                    modifier = Modifier.padding(end = 8.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    BadgedBox(
                        badge = {
                            if (activeFilters > 0) {
                                Badge { Text(activeFilters.toString()) }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Revisit filters & layout",
                        )
                    }
                }
            },
        )

        ExpressivePullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (saved == null) {
                Box(Modifier.fillMaxSize())
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = bottomPadding + 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (loaded.isNotEmpty()) {
                        item(key = "revisit_bento_hero") {
                            RevisitBentoHero(
                                mastered = loaded.count { it.mastered },
                                total = loaded.size,
                                solvedOnJudge = judgeCounts.first,
                                triedOnJudge = judgeCounts.second,
                                canPickRandom = pending.isNotEmpty(),
                                onPickRandom = {
                                    val pick = pending.randomOrNull() ?: return@RevisitBentoHero
                                    haptics.click()
                                    openExternalUrl(context, pick.url, linkMode)
                                },
                            )
                        }

                        item(key = "revisit_mastery_filter") {
                            ConnectedButtonGroup(
                                options = listOf(
                                    RevisitMastery.ALL to "All",
                                    RevisitMastery.TO_REVISIT to "To review",
                                    RevisitMastery.MASTERED to "Mastered",
                                ),
                                selected = options.mastery,
                                onSelect = { selected ->
                                    haptics.tick()
                                    onApplyOptions(options.copy(mastery = selected))
                                },
                                showCheckIcon = false,
                                compact = true,
                            )
                        }

                        item(key = "revisit_judge_status_chips") {
                            val (solvedCount, triedCount, untriedCount) = judgeCounts
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item(key = "judge_all") {
                                    TopicChip(
                                        label = "All status",
                                        selected = options.attemptFilter == RevisitAttemptFilter.ALL,
                                        onClick = {
                                            haptics.tick()
                                            onApplyOptions(options.copy(attemptFilter = RevisitAttemptFilter.ALL))
                                        },
                                    )
                                }
                                item(key = "judge_solved") {
                                    JudgeFilterChip(
                                        label = "Solved • $solvedCount",
                                        icon = Icons.Rounded.CheckCircle,
                                        selected = options.attemptFilter == RevisitAttemptFilter.SOLVED,
                                        onClick = {
                                            haptics.tick()
                                            val next = if (options.attemptFilter == RevisitAttemptFilter.SOLVED) {
                                                RevisitAttemptFilter.ALL
                                            } else {
                                                RevisitAttemptFilter.SOLVED
                                            }
                                            onApplyOptions(options.copy(attemptFilter = next))
                                        },
                                    )
                                }
                                item(key = "judge_tried") {
                                    JudgeFilterChip(
                                        label = "Tried • $triedCount",
                                        icon = Icons.Rounded.Schedule,
                                        selected = options.attemptFilter == RevisitAttemptFilter.ATTEMPTED,
                                        onClick = {
                                            haptics.tick()
                                            val next = if (options.attemptFilter == RevisitAttemptFilter.ATTEMPTED) {
                                                RevisitAttemptFilter.ALL
                                            } else {
                                                RevisitAttemptFilter.ATTEMPTED
                                            }
                                            onApplyOptions(options.copy(attemptFilter = next))
                                        },
                                    )
                                }
                                item(key = "judge_untried") {
                                    TopicChip(
                                        label = "Untried • $untriedCount",
                                        selected = options.attemptFilter == RevisitAttemptFilter.UNTRIED,
                                        onClick = {
                                            haptics.tick()
                                            val next = if (options.attemptFilter == RevisitAttemptFilter.UNTRIED) {
                                                RevisitAttemptFilter.ALL
                                            } else {
                                                RevisitAttemptFilter.UNTRIED
                                            }
                                            onApplyOptions(options.copy(attemptFilter = next))
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (topicCounts.isNotEmpty()) {
                        item(key = "revisit_topic_chips") {
                            val entries = remember(topicCounts) {
                                topicCounts.entries.sortedByDescending { it.value }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item(key = "all_topics") {
                                    TopicChip(
                                        label = "All topics",
                                        selected = options.topics.isEmpty(),
                                        onClick = {
                                            haptics.tick()
                                            onApplyOptions(options.copy(topics = emptySet()))
                                        },
                                    )
                                }
                                items(entries, key = { it.key }) { (topic, count) ->
                                    val selected = topic in options.topics
                                    TopicChip(
                                        label = "$topic • $count",
                                        selected = selected,
                                        onClick = {
                                            haptics.tick()
                                            val updated = if (selected) {
                                                options.topics - topic
                                            } else {
                                                options.topics + topic
                                            }
                                            onApplyOptions(options.copy(topics = updated))
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (grouped.isEmpty()) {
                        item(key = "revisit_empty") {
                            RevisitEmptyState(
                                hasSaved = loaded.isNotEmpty(),
                                onResetFilters = {
                                    haptics.click()
                                    onApplyOptions(RevisitViewOptions())
                                },
                            )
                        }
                    } else {
                        grouped.forEach { (section, problems) ->
                            val isExpanded = collapsed[section.key] != true
                            item(key = "section_${section.key}") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RevisitSectionHeader(
                                        section = section,
                                        problems = problems,
                                        expanded = isExpanded,
                                        onToggle = {
                                            haptics.tick()
                                            collapsed[section.key] = isExpanded
                                        },
                                    )

                                    AnimatedVisibility(
                                        visible = isExpanded,
                                        enter = expandVertically(IceMotion.defaultSpatial(motionConfig)) +
                                            fadeIn(IceMotion.fastEffects(motionConfig)),
                                        exit = shrinkVertically(IceMotion.fastEffects(motionConfig)) +
                                            fadeOut(IceMotion.fastEffects(motionConfig)),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            problems.forEachIndexed { index, problem ->
                                                val status = revisitProblemStatus(
                                                    problemId = problem.problemId,
                                                    solvedIds = solvedIds,
                                                    attemptedIds = attemptedIds,
                                                )
                                                RevisitProblemCard(
                                                    item = problem,
                                                    judgeStatus = status,
                                                    isVerifying = problem.problemId in verifyingIds,
                                                    layout = options.layout,
                                                    shape = groupedCardShape(index, problems.size),
                                                    onOpen = {
                                                        openExternalUrl(context, problem.url, linkMode)
                                                    },
                                                    onVerifyOrToggleMastery = {
                                                        onVerifyOrToggleMastery(problem)
                                                    },
                                                    onRemove = {
                                                        scope.launch {
                                                            val removed = onRemove(problem.problemId)
                                                            if (removed != null && snackbarHostState != null) {
                                                                val res = snackbarHostState.showSnackbar(
                                                                    message = "Removed ${removed.title}",
                                                                    actionLabel = "Undo",
                                                                    duration = SnackbarDuration.Short,
                                                                )
                                                                if (res == SnackbarResult.ActionPerformed) {
                                                                    onRestore(removed)
                                                                }
                                                            }
                                                        }
                                                    },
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

    if (showOptions) {
        RevisitOptionsSheet(
            options = options,
            topics = topicCounts.keys.sorted(),
            onDismiss = { showOptions = false },
            onApply = { updated ->
                showOptions = false
                onApplyOptions(updated)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RevisitBentoHero(
    mastered: Int,
    total: Int,
    solvedOnJudge: Int,
    triedOnJudge: Int,
    canPickRandom: Boolean,
    onPickRandom: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motionConfig = LocalIceMotionConfig.current

    val progress by animateFloatAsState(
        targetValue = if (total > 0) mastered / total.toFloat() else 0f,
        animationSpec = IceMotion.defaultSpatial(motionConfig),
        label = "revisitMasteryProgress",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier
                .weight(0.68f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(28.dp),
            color = colors.primaryContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularWavyProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxSize(),
                        color = colors.primary,
                        trackColor = colors.onPrimaryContainer.copy(alpha = 0.16f),
                    )
                    Text(
                        text = if (total > 0) "${(progress * 100).toInt()}%" else "0%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.onPrimaryContainer,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "$mastered / $total",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.onPrimaryContainer,
                        maxLines = 1,
                    )
                    Text(
                        text = "$solvedOnJudge solved • $triedOnJudge tried",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.onPrimaryContainer.copy(alpha = 0.84f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        ExpressiveCloverActionTile(
            icon = Icons.Rounded.Shuffle,
            label = "Random",
            contentDescription = "Open random problem",
            enabled = canPickRandom,
            onClick = onPickRandom,
            modifier = Modifier
                .weight(0.32f)
                .fillMaxHeight(),
        )
    }
}

@Composable
private fun RevisitSectionHeader(
    section: RevisitSection,
    problems: List<RevisitProblemEntity>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motionConfig = LocalIceMotionConfig.current
    val mastered = problems.count { it.mastered }
    val allDone = problems.isNotEmpty() && mastered == problems.size
    val chevron by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = IceMotion.fastSpatial(motionConfig),
        label = "revisitSectionChevron",
    )
    val badgeBg by animateColorAsState(
        targetValue = if (allDone) colors.primaryContainer else colors.surfaceContainerHigh,
        animationSpec = IceMotion.fastEffects(motionConfig),
        label = "sectionCounterBg",
    )
    val badgeFg by animateColorAsState(
        targetValue = if (allDone) colors.onPrimaryContainer else colors.onSurfaceVariant,
        animationSpec = IceMotion.fastEffects(motionConfig),
        label = "sectionCounterFg",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (!section.label.isNullOrBlank()) {
                Text(
                    text = section.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.primary,
                    maxLines = 1,
                )
            }
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
        }

        Surface(
            shape = CircleShape,
            color = badgeBg,
        ) {
            Text(
                text = "$mastered/${problems.size}",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = badgeFg,
            )
        }

        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Collapse section" else "Expand section",
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = chevron },
            tint = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun RevisitEmptyState(
    hasSaved: Boolean,
    onResetFilters: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                color = colors.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                        tint = colors.onPrimaryContainer,
                    )
                }
            }
            Text(
                text = if (hasSaved) "Nothing matches filters" else "Your Revisit deck is empty",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
            )
            Text(
                text = if (hasSaved) {
                    "Try clearing your judge status, topic, or mastery filters to view saved problems."
                } else {
                    "Bookmark tricky problems from Practice or long-press in Problemset to review them later."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (hasSaved) {
                TextButton(onClick = onResetFilters) {
                    Text("Clear filters")
                }
            }
        }
    }
}

@Composable
internal fun TopicChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            }
        } else {
            null
        },
        shape = CircleShape,
    )
}

@Composable
private fun JudgeFilterChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        leadingIcon = {
            Icon(
                imageVector = if (selected) Icons.Rounded.Check else icon,
                contentDescription = null,
                modifier = Modifier.size(FilterChipDefaults.IconSize),
            )
        },
        shape = CircleShape,
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 820)
@Composable
private fun RevisitScreenPreview() {
    val sampleProblems = listOf(
        RevisitProblemEntity(
            problemId = "cf_622_D",
            platform = "CODEFORCES",
            contestId = "cf_622",
            problemIndex = "D",
            title = "Optimal Number Permutation",
            difficulty = 1900,
            tagsCsv = "constructive algorithms",
            url = "https://codeforces.com/contest/622/problem/D",
            addedAtMillis = 1_700_000_000_000L,
            mastered = false,
        ),
        RevisitProblemEntity(
            problemId = "cf_622_C",
            platform = "CODEFORCES",
            contestId = "cf_622",
            problemIndex = "C",
            title = "Not Equal on a Segment",
            difficulty = 1700,
            tagsCsv = "data structures,implementation",
            url = "https://codeforces.com/contest/622/problem/C",
            addedAtMillis = 1_699_000_000_000L,
            mastered = true,
        ),
        RevisitProblemEntity(
            problemId = "cf_2271_C",
            platform = "CODEFORCES",
            contestId = "cf_2271",
            problemIndex = "C",
            title = "XOR Problem",
            difficulty = 1400,
            tagsCsv = "bitmasks,constructive algorithms,graphs",
            url = "https://codeforces.com/contest/2271/problem/C",
            addedAtMillis = 1_701_000_000_000L,
            mastered = false,
        ),
    )
    val sampleContests = listOf(
        CatalogContestEntity(
            id = "cf_622",
            rawContestId = "622",
            platform = "CODEFORCES",
            title = "Educational Codeforces Round 7",
            startTimeSeconds = 1_455_000_000L,
            category = "EDUCATIONAL",
        ),
        CatalogContestEntity(
            id = "cf_2271",
            rawContestId = "2271",
            platform = "CODEFORCES",
            title = "DeepInfra Round 1 (Codeforces Round 1126, Div. 1 + Div. 2)",
            startTimeSeconds = 1_700_000_000L,
            category = "DIV_1_2",
        ),
    )
    IceTheme(themeMode = ThemeMode.DARK) {
        Surface(color = MaterialTheme.colorScheme.background) {
            RevisitScreen(
                saved = sampleProblems,
                contests = sampleContests,
                options = RevisitViewOptions(),
                onApplyOptions = {},
                onRemove = { null },
                onRestore = {},
                onVerifyOrToggleMastery = {},
                onBack = {},
                solvedIds = setOf("cf_622_C"),
                attemptedIds = setOf("cf_2271_C"),
            )
        }
    }
}
