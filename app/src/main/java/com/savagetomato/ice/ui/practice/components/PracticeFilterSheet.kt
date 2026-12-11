package com.savagetomato.ice.ui.practice.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PracticeSortOrder
import com.savagetomato.ice.domain.model.PracticeViewMode
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.IceModalBottomSheet
import com.savagetomato.ice.ui.components.rememberIceSheetState
import com.savagetomato.ice.ui.components.rememberControlledRangeSliderState
import com.savagetomato.ice.ui.components.SettingsToggleRow
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.practice.PracticeFilterState
import com.savagetomato.ice.ui.practice.problemset.ALL_CODEFORCES_TAGS
import com.savagetomato.ice.ui.practice.problemset.AcContestTypeFilter
import com.savagetomato.ice.ui.practice.problemset.AcDifficultyTier
import com.savagetomato.ice.ui.practice.problemset.DecoupledProblemsetFilters
import kotlin.math.roundToInt

/**
 * Backward-compatible [PracticeFilterSheet] accepting [PracticeFilterState].
 */
@Composable
fun PracticeFilterSheet(
    filter: PracticeFilterState,
    onDismiss: () -> Unit,
    onViewModeChange: (PracticeViewMode) -> Unit,
    onUpdateFilter: ((PracticeFilterState) -> PracticeFilterState) -> Unit,
    onReset: () -> Unit,
    availableTags: List<String> = if (filter.platform == Platform.CODEFORCES) {
        ALL_CODEFORCES_TAGS
    } else {
        emptyList()
    }
) {
    val decoupled = remember(filter) {
        DecoupledProblemsetFilters().withLegacyFilterUpdate(filter)
    }
    PracticeFilterSheetContent(
        platform = filter.platform,
        viewMode = filter.viewMode,
        showDifficulty = filter.showDifficulty,
        hideSolved = filter.hideSolved,
        hideCompletedContests = filter.hideCompletedContests,
        attemptedOnly = filter.attemptedOnly,
        minRating = filter.minRating,
        maxRating = filter.maxRating,
        sortOrder = filter.sortOrder,
        selectedTags = filter.selectedTags,
        availableCfTags = if (filter.platform == Platform.CODEFORCES) availableTags else ALL_CODEFORCES_TAGS,
        availableAcTags = if (filter.platform == Platform.ATCODER) availableTags else emptyList(),
        selectedAcContestTypes = emptySet(),
        selectedAcDifficultyTiers = emptySet(),
        showAcExtraFilters = false,
        onDismiss = onDismiss,
        onViewModeChange = onViewModeChange,
        onShowDifficultyChange = { checked -> onUpdateFilter { it.copy(showDifficulty = checked) } },
        onHideSolvedChange = { checked -> onUpdateFilter { it.copy(hideSolved = checked) } },
        onHideCompletedContestsChange = { checked -> onUpdateFilter { it.copy(hideCompletedContests = checked) } },
        onAttemptedOnlyChange = { checked -> onUpdateFilter { it.copy(attemptedOnly = checked) } },
        onRatingRangeChange = { minVal, maxVal ->
            onUpdateFilter { it.copy(minRating = minVal, maxRating = maxVal) }
        },
        onSortOrderChange = { order -> onUpdateFilter { it.copy(sortOrder = order) } },
        onToggleTag = { tag ->
            onUpdateFilter { state ->
                val next = if (tag in state.selectedTags) state.selectedTags - tag else state.selectedTags + tag
                state.copy(selectedTags = next)
            }
        },
        onClearTags = { onUpdateFilter { it.copy(selectedTags = emptySet()) } },
        onToggleAcContestType = {},
        onToggleAcDifficultyTier = {},
        onReset = onReset
    )
}

/**
 * Decoupled [PracticeFilterSheet] operating on [DecoupledProblemsetFilters] so Codeforces (`C`)
 * and AtCoder (`A`) filter states remain completely isolated.
 */
@Composable
fun PracticeFilterSheet(
    platform: Platform,
    filters: DecoupledProblemsetFilters,
    onDismiss: () -> Unit,
    onViewModeChange: (PracticeViewMode) -> Unit,
    onUpdateFilters: ((DecoupledProblemsetFilters) -> DecoupledProblemsetFilters) -> Unit,
    onReset: () -> Unit,
    availableCfTags: List<String> = ALL_CODEFORCES_TAGS,
    availableAcTags: List<String> = emptyList()
) {
    val isCf = platform == Platform.CODEFORCES
    val hideSolved = if (isCf) filters.cf.hideSolved else filters.ac.hideSolved
    val hideCompletedContests = if (isCf) filters.cf.hideCompletedContests else filters.ac.hideCompletedContests
    val attemptedOnly = if (isCf) filters.cf.attemptedOnly else filters.ac.attemptedOnly
    val minRating = if (isCf) filters.cf.minRating else filters.ac.minRating
    val maxRating = if (isCf) filters.cf.maxRating else filters.ac.maxRating
    val sortOrder = if (isCf) filters.cf.sortOrder else filters.ac.sortOrder
    val selectedTags = if (isCf) filters.cf.selectedTags else filters.ac.selectedTags

    PracticeFilterSheetContent(
        platform = platform,
        viewMode = filters.viewMode,
        showDifficulty = filters.showDifficulty,
        hideSolved = hideSolved,
        hideCompletedContests = hideCompletedContests,
        attemptedOnly = attemptedOnly,
        minRating = minRating,
        maxRating = maxRating,
        sortOrder = sortOrder,
        selectedTags = selectedTags,
        availableCfTags = availableCfTags,
        availableAcTags = availableAcTags,
        selectedAcContestTypes = filters.ac.selectedContestTypes,
        selectedAcDifficultyTiers = filters.ac.selectedDifficultyTiers,
        showAcExtraFilters = !isCf,
        onDismiss = onDismiss,
        onViewModeChange = onViewModeChange,
        onShowDifficultyChange = { checked ->
            onUpdateFilters { it.copy(showDifficulty = checked) }
        },
        onHideSolvedChange = { checked ->
            onUpdateFilters {
                if (isCf) it.copy(cf = it.cf.copy(hideSolved = checked))
                else it.copy(ac = it.ac.copy(hideSolved = checked))
            }
        },
        onHideCompletedContestsChange = { checked ->
            onUpdateFilters {
                if (isCf) it.copy(cf = it.cf.copy(hideCompletedContests = checked))
                else it.copy(ac = it.ac.copy(hideCompletedContests = checked))
            }
        },
        onAttemptedOnlyChange = { checked ->
            onUpdateFilters {
                if (isCf) it.copy(cf = it.cf.copy(attemptedOnly = checked))
                else it.copy(ac = it.ac.copy(attemptedOnly = checked))
            }
        },
        onRatingRangeChange = { minVal, maxVal ->
            onUpdateFilters {
                if (isCf) it.copy(cf = it.cf.copy(minRating = minVal, maxRating = maxVal))
                else it.copy(ac = it.ac.copy(minRating = minVal, maxRating = maxVal))
            }
        },
        onSortOrderChange = { order ->
            onUpdateFilters {
                if (isCf) it.copy(cf = it.cf.copy(sortOrder = order))
                else it.copy(ac = it.ac.copy(sortOrder = order))
            }
        },
        onToggleTag = { tag ->
            onUpdateFilters { state ->
                if (isCf) {
                    val next = if (tag in state.cf.selectedTags) state.cf.selectedTags - tag else state.cf.selectedTags + tag
                    state.copy(cf = state.cf.copy(selectedTags = next))
                } else {
                    val next = if (tag in state.ac.selectedTags) state.ac.selectedTags - tag else state.ac.selectedTags + tag
                    state.copy(ac = state.ac.copy(selectedTags = next))
                }
            }
        },
        onClearTags = {
            onUpdateFilters { state ->
                if (isCf) state.copy(cf = state.cf.copy(selectedTags = emptySet()))
                else state.copy(ac = state.ac.copy(selectedTags = emptySet()))
            }
        },
        onToggleAcContestType = { contestType ->
            onUpdateFilters { state ->
                val current = state.ac.selectedContestTypes
                val next = if (contestType in current) current - contestType else current + contestType
                state.copy(ac = state.ac.copy(selectedContestTypes = next))
            }
        },
        onToggleAcDifficultyTier = { tier ->
            onUpdateFilters { state ->
                val current = state.ac.selectedDifficultyTiers
                val next = if (tier in current) current - tier else current + tier
                state.copy(ac = state.ac.copy(selectedDifficultyTiers = next))
            }
        },
        onReset = onReset
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PracticeFilterSheetContent(
    platform: Platform,
    viewMode: PracticeViewMode,
    showDifficulty: Boolean,
    hideSolved: Boolean,
    hideCompletedContests: Boolean,
    attemptedOnly: Boolean,
    minRating: Int?,
    maxRating: Int?,
    sortOrder: PracticeSortOrder,
    selectedTags: Set<String>,
    availableCfTags: List<String>,
    availableAcTags: List<String>,
    selectedAcContestTypes: Set<AcContestTypeFilter>,
    selectedAcDifficultyTiers: Set<AcDifficultyTier>,
    showAcExtraFilters: Boolean,
    onDismiss: () -> Unit,
    onViewModeChange: (PracticeViewMode) -> Unit,
    onShowDifficultyChange: (Boolean) -> Unit,
    onHideSolvedChange: (Boolean) -> Unit,
    onHideCompletedContestsChange: (Boolean) -> Unit,
    onAttemptedOnlyChange: (Boolean) -> Unit,
    onRatingRangeChange: (Int?, Int?) -> Unit,
    onSortOrderChange: (PracticeSortOrder) -> Unit,
    onToggleTag: (String) -> Unit,
    onClearTags: () -> Unit,
    onToggleAcContestType: (AcContestTypeFilter) -> Unit,
    onToggleAcDifficultyTier: (AcDifficultyTier) -> Unit,
    onReset: () -> Unit
) {
    val haptics = LocalIceHaptics.current
    val sheetState = rememberIceSheetState()
    val maxBound = if (platform == Platform.CODEFORCES) 3500f else 3200f
    val minBound = if (platform == Platform.CODEFORCES) 800f else 0f
    val sliderStart = (minRating?.toFloat() ?: minBound).coerceIn(minBound, maxBound)
    val sliderEnd = (maxRating?.toFloat() ?: maxBound).coerceIn(sliderStart, maxBound)

    IceModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (platform == Platform.CODEFORCES) {
                        "Filter & Sort • Codeforces"
                    } else {
                        "Filter & Sort • AtCoder"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = {
                        haptics.click()
                        onReset()
                    }
                ) {
                    Text("Reset")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "View Mode",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                ConnectedButtonGroup(
                    options = listOf(
                        PracticeViewMode.TABLE to "Table View",
                        PracticeViewMode.LIST to "List View"
                    ),
                    selected = viewMode,
                    onSelect = { mode ->
                        haptics.click()
                        onViewModeChange(mode)
                    },
                    leadingIconFor = { mode ->
                        when (mode) {
                            PracticeViewMode.TABLE -> Icons.Rounded.GridView
                            PracticeViewMode.LIST -> Icons.AutoMirrored.Rounded.ViewList
                        }
                    }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Display & Status",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsToggleRow(
                        title = "Show Difficulty",
                        subtitle = "Display difficulty dots and rating pills",
                        checked = showDifficulty,
                        onCheckedChange = onShowDifficultyChange,
                        shape = groupedCardShape(index = 0, count = 4)
                    )
                    SettingsToggleRow(
                        title = "Hide Solved Problems",
                        subtitle = "Filter out problems you already solved",
                        checked = hideSolved,
                        onCheckedChange = onHideSolvedChange,
                        shape = groupedCardShape(index = 1, count = 4)
                    )
                    SettingsToggleRow(
                        title = "Hide Completed Contests",
                        subtitle = "Hide contests where every problem is solved",
                        checked = hideCompletedContests,
                        onCheckedChange = onHideCompletedContestsChange,
                        shape = groupedCardShape(index = 2, count = 4)
                    )
                    SettingsToggleRow(
                        title = "Attempted Only",
                        subtitle = "Focus on problems with unsolved submissions",
                        checked = attemptedOnly,
                        onCheckedChange = onAttemptedOnlyChange,
                        shape = groupedCardShape(index = 3, count = 4)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Difficulty Range",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RatingBoundPill(value = sliderStart.roundToInt())
                        Text(
                            text = "–",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        RatingBoundPill(value = sliderEnd.roundToInt())
                    }
                }
                RangeSlider(
                    state = rememberControlledRangeSliderState(sliderStart..sliderEnd, minBound..maxBound),
                    onValueChange = { range ->
                        val minVal = range.start.roundToInt()
                        val maxVal = range.endInclusive.roundToInt()
                        onRatingRangeChange(
                            if (minVal <= minBound.toInt()) null else minVal,
                            if (maxVal >= maxBound.toInt()) null else maxVal
                        )
                    },
                )
            }

            if (platform == Platform.ATCODER && showAcExtraFilters) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Contest Types",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AcContestTypeFilter.entries.forEach { contestType ->
                            val selected = contestType in selectedAcContestTypes
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptics.click()
                                    onToggleAcContestType(contestType)
                                },
                                label = { Text(contestType.label) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                                        )
                                    }
                                } else {
                                    null
                                },
                                shape = CircleShape
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Difficulty Tiers",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AcDifficultyTier.entries.forEach { tier ->
                            val selected = tier in selectedAcDifficultyTiers
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptics.click()
                                    onToggleAcDifficultyTier(tier)
                                },
                                label = { Text(tier.label) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                                        )
                                    }
                                } else {
                                    null
                                },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Sort Order",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PracticeSortOrder.entries.forEach { order ->
                        val selected = sortOrder == order
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptics.click()
                                onSortOrderChange(order)
                            },
                            label = { Text(order.label) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                                    )
                                }
                            } else {
                                null
                            },
                            shape = CircleShape
                        )
                    }
                }
            }

            val platformTags = if (platform == Platform.CODEFORCES) availableCfTags else availableAcTags
            if (platformTags.isNotEmpty()) {
                TagFilterSection(
                    title = if (platform == Platform.CODEFORCES) {
                        "Tags (${platformTags.size})"
                    } else {
                        "Categories & Tags (${platformTags.size})"
                    },
                    tags = platformTags,
                    selectedTags = selectedTags,
                    onToggleTag = { tag ->
                        haptics.click()
                        onToggleTag(tag)
                    },
                    onClearTags = {
                        haptics.click()
                        onClearTags()
                    }
                )
            }

            Button(
                onClick = {
                    haptics.click()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Text(
                    text = "Apply",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagFilterSection(
    title: String,
    tags: List<String>,
    selectedTags: Set<String>,
    onToggleTag: (String) -> Unit,
    onClearTags: () -> Unit
) {
    var tagSearchValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    val query = tagSearchValue.text.trim()
    val filteredTags = remember(tags, query) {
        if (query.isEmpty()) {
            tags
        } else {
            tags.filter { it.contains(query, ignoreCase = true) }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (selectedTags.isNotEmpty()) {
                TextButton(
                    onClick = onClearTags,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Clear (${selectedTags.size})")
                }
            }
        }

        OutlinedTextField(
            value = tagSearchValue,
            onValueChange = { tagSearchValue = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = CircleShape,
            placeholder = {
                Text(
                    text = "Filter tags...",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (tagSearchValue.text.isNotEmpty()) {
                    IconButton(onClick = { tagSearchValue = TextFieldValue("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear tag filter",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        )

        if (filteredTags.isEmpty()) {
            Text(
                text = "No tags match \"$query\"",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filteredTags.forEach { tag ->
                    val selected = tag in selectedTags
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleTag(tag) },
                        label = { Text(tag) },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                                )
                            }
                        } else {
                            null
                        },
                        shape = CircleShape
                    )
                }
            }
        }
    }
}

@Composable
private fun RatingBoundPill(value: Int) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
