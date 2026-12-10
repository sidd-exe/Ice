package com.savagetomato.ice.ui.practice.training

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savagetomato.ice.data.preferences.ContestCategoryCursor
import com.savagetomato.ice.data.preferences.ContestLadderCategory
import com.savagetomato.ice.data.preferences.ContestStartDirection
import com.savagetomato.ice.data.preferences.PartiallySolvedContestPolicy
import com.savagetomato.ice.data.preferences.ParticipatedContestPolicy
import com.savagetomato.ice.data.preferences.PracticePlatformScope
import com.savagetomato.ice.data.preferences.PracticeSourceMode
import com.savagetomato.ice.data.preferences.RevisitOrder
import com.savagetomato.ice.domain.practice.ContestProgressionResolver
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.di.AppContainer
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.IceModalBottomSheet
import com.savagetomato.ice.ui.components.SettingsNavRow
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.SettingsToggleRow
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.practice.problemset.ALL_CODEFORCES_TAGS
import java.util.Locale
import kotlin.math.roundToInt

private enum class TagSheetMode(val title: String) {
    INCLUDE("Include CF Tags"),
    EXCLUDE("Exclude CF Tags")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PracticeSettingsScreen(
    uiState: PracticeTrainingUiState,
    onBack: () -> Unit,
    onSetQuestionCount: (Int) -> Unit,
    onSetPlatformScope: (PracticePlatformScope) -> Unit,
    onSetDifficultyRange: (Int, Int) -> Unit,
    onSetAutoScaleToRating: (Boolean) -> Unit,
    onSetSkipAttempted: (Boolean) -> Unit,
    onSetIncludedTags: (Set<String>) -> Unit,
    onSetExcludedTags: (Set<String>) -> Unit,
    onSetShowRevisitSection: (Boolean) -> Unit,
    onSetRevisitCount: (Int) -> Unit,
    onSetRevisitDifficultyRange: (Int, Int) -> Unit,
    onSetRevisitOrder: (RevisitOrder) -> Unit,
    onSetPracticeReminderEnabled: (Boolean) -> Unit,
    onSetPracticeReminderTime: (Int, Int) -> Unit,
    onSetPracticeReminderDays: (Set<Int>) -> Unit,
    modifier: Modifier = Modifier,
    onSetPracticeSourceMode: (PracticeSourceMode) -> Unit = {},
    onSetContestLadderCategories: (Set<ContestLadderCategory>) -> Unit = {},
    onSetContestCategoryCursor: (ContestLadderCategory, ContestCategoryCursor) -> Unit = { _, _ -> },
    onSetParticipatedContestPolicy: (ParticipatedContestPolicy) -> Unit = {},
    onSetPartiallySolvedContestPolicy: (PartiallySolvedContestPolicy) -> Unit = {},
    onSetHideSolvedInContestLadder: (Boolean) -> Unit = {},
    onResetContestLadderProgress: () -> Unit = {},
    onSaveContestLadderSetup: (
        Set<ContestLadderCategory>,
        Map<ContestLadderCategory, ContestCategoryCursor>,
        ParticipatedContestPolicy,
        PartiallySolvedContestPolicy
    ) -> Unit = { _, _, _, _ -> }
) {
    val bottomBarPadding = LocalBottomBarPadding.current
    val haptics = LocalIceHaptics.current

    val gen = uiState.generatorPrefs
    val rev = uiState.revisitPrefs
    val rem = uiState.reminderPrefs

    var activeTagSheet by remember { mutableStateOf<TagSheetMode?>(null) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showLadderSetupSheet by remember { mutableStateOf(false) }
    var pickerCategory by remember { mutableStateOf<ContestLadderCategory?>(null) }

    val minBound = if (gen.platformScope == PracticePlatformScope.AC) 0f else 800f
    val maxBound = if (gen.platformScope == PracticePlatformScope.AC) 3200f else 3500f
    var genSliderRange by remember(gen.minDifficulty, gen.maxDifficulty, gen.platformScope) {
        val start = gen.minDifficulty.toFloat().coerceIn(minBound, maxBound)
        val end = gen.maxDifficulty.toFloat().coerceIn(start, maxBound)
        mutableStateOf(start..end)
    }

    var revisitSliderRange by remember(rev.revisitMinDifficulty, rev.revisitMaxDifficulty) {
        val start = rev.revisitMinDifficulty.toFloat().coerceIn(0f, 3500f)
        val end = rev.revisitMaxDifficulty.toFloat().coerceIn(start, 3500f)
        mutableStateOf(start..end)
    }

    Column(modifier = modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "Practice Settings",
            onBack = {
                haptics.click()
                onBack()
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomBarPadding + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header_contest_ladder") {
                SettingsSectionHeader(title = "Contest Ladder")
            }

            item(key = "contest_ladder_cards") {
                val ladder = uiState.contestLadderPrefs
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = groupedCardShape(0, 6),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Practice Source Mode",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            ConnectedButtonGroup(
                                options = PracticeSourceMode.entries.map { it to it.label },
                                selected = ladder.sourceMode,
                                onSelect = {
                                    haptics.tick()
                                    onSetPracticeSourceMode(it)
                                },
                                showCheckIcon = false
                            )
                        }
                    }

                    SettingsNavRow(
                        icon = Icons.Rounded.Schedule,
                        title = "Categories & Starting Contests",
                        subtitle = if (ladder.selectedCategories.isEmpty()) {
                            "Tap to select contest categories"
                        } else {
                            ladder.selectedCategories.joinToString(", ") { it.displayName }
                        },
                        shape = groupedCardShape(1, 6),
                        onClick = {
                            haptics.click()
                            showLadderSetupSheet = true
                        }
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = groupedCardShape(2, 6),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Participated Contests",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            ConnectedButtonGroup(
                                options = ParticipatedContestPolicy.entries.map { it to it.label },
                                selected = ladder.participatedPolicy,
                                onSelect = {
                                    haptics.tick()
                                    onSetParticipatedContestPolicy(it)
                                },
                                showCheckIcon = false
                            )
                        }
                    }

                    SettingsToggleRow(
                        title = "Hide Already Solved Problems",
                        subtitle = "Exclude problems solved outside the contest",
                        checked = ladder.hideSolvedInContestLadder,
                        onCheckedChange = onSetHideSolvedInContestLadder,
                        shape = groupedCardShape(3, 6)
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = groupedCardShape(4, 6),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Partially Solved Contests",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            ConnectedButtonGroup(
                                options = listOf(
                                    PartiallySolvedContestPolicy.UNSOLVED_ONLY,
                                    PartiallySolvedContestPolicy.SKIP_CONTEST
                                ).map { it to it.label },
                                selected = if (ladder.partiallySolvedPolicy == PartiallySolvedContestPolicy.SKIP_CONTEST) {
                                    PartiallySolvedContestPolicy.SKIP_CONTEST
                                } else {
                                    PartiallySolvedContestPolicy.UNSOLVED_ONLY
                                },
                                onSelect = {
                                    haptics.tick()
                                    onSetPartiallySolvedContestPolicy(it)
                                },
                                showCheckIcon = false
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = groupedCardShape(5, 6),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.click()
                                    onResetContestLadderProgress()
                                }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Reset Contest Ladder Progress",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "Clears per-category starting cursors",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item(key = "header_queue") {
                SettingsSectionHeader(title = "Smart Mix Filters")
            }

            item(key = "queue_cards") {
                val isSmartMix = uiState.contestLadderPrefs.sourceMode == PracticeSourceMode.RANDOM_UNSOLVED
                val queueCardCount = if (isSmartMix) 5 else 4
                var cardIdx = 0
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (isSmartMix) {
                        StepperRowCard(
                            title = "Number of Questions",
                            subtitle = "Problems generated per day",
                            value = gen.questionCount,
                            min = 1,
                            max = 10,
                            shape = groupedCardShape(cardIdx++, queueCardCount),
                            onValueChange = {
                                haptics.tick()
                                onSetQuestionCount(it)
                            }
                        )
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = groupedCardShape(cardIdx++, queueCardCount),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Platform Scope",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            ConnectedButtonGroup(
                                options = listOf(
                                    PracticePlatformScope.BOTH to "Both",
                                    PracticePlatformScope.CF to "CF",
                                    PracticePlatformScope.AC to "AC"
                                ),
                                selected = gen.platformScope,
                                onSelect = {
                                    haptics.click()
                                    onSetPlatformScope(it)
                                }
                            )
                        }
                    }

                    SettingsToggleRow(
                        title = "Auto-Scale Around My Rating",
                        subtitle = buildString {
                            append("Targets -200 to +300 around cached rating")
                            val cf = uiState.cfRating
                            val ac = uiState.acRating
                            if (cf != null || ac != null) {
                                append(" (")
                                if (cf != null) append("CF $cf")
                                if (cf != null && ac != null) append(", ")
                                if (ac != null) append("AC $ac")
                                append(")")
                            }
                        },
                        checked = gen.autoScaleToRating,
                        onCheckedChange = onSetAutoScaleToRating,
                        shape = groupedCardShape(cardIdx++, queueCardCount)
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = groupedCardShape(cardIdx++, queueCardCount),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Difficulty Range",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${genSliderRange.start.roundToInt()} – ${genSliderRange.endInclusive.roundToInt()}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            RangeSlider(
                                value = genSliderRange,
                                onValueChange = { range ->
                                    val snappedStart = ((range.start / 100f).roundToInt() * 100f)
                                        .coerceIn(minBound, maxBound)
                                    val snappedEnd = ((range.endInclusive / 100f).roundToInt() * 100f)
                                        .coerceIn(snappedStart, maxBound)
                                    genSliderRange = snappedStart..snappedEnd
                                },
                                onValueChangeFinished = {
                                    onSetDifficultyRange(
                                        genSliderRange.start.roundToInt(),
                                        genSliderRange.endInclusive.roundToInt()
                                    )
                                },
                                valueRange = minBound..maxBound,
                                enabled = !gen.autoScaleToRating
                            )
                        }
                    }

                    SettingsToggleRow(
                        title = "Skip Attempted",
                        subtitle = "Exclude problems with failed attempts",
                        checked = gen.skipAttempted,
                        onCheckedChange = onSetSkipAttempted,
                        shape = groupedCardShape(cardIdx, queueCardCount)
                    )
                }
            }

            item(key = "header_tags") {
                Spacer(modifier = Modifier.height(4.dp))
                SettingsSectionHeader(title = "Topic Filters (CF)")
            }

            item(key = "tag_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsNavRow(
                        icon = Icons.AutoMirrored.Rounded.Label,
                        title = "Include Tags",
                        subtitle = if (gen.includedTags.isEmpty()) {
                            "Any tag (tap to choose from ${ALL_CODEFORCES_TAGS.size} tags)"
                        } else {
                            "${gen.includedTags.size} selected: ${gen.includedTags.take(3).joinToString(", ")}"
                        },
                        shape = groupedCardShape(0, 2),
                        onClick = { activeTagSheet = TagSheetMode.INCLUDE }
                    )
                    SettingsNavRow(
                        icon = Icons.Rounded.Block,
                        title = "Exclude Tags",
                        subtitle = if (gen.excludedTags.isEmpty()) {
                            "None excluded"
                        } else {
                            "${gen.excludedTags.size} excluded: ${gen.excludedTags.take(3).joinToString(", ")}"
                        },
                        shape = groupedCardShape(1, 2),
                        onClick = { activeTagSheet = TagSheetMode.EXCLUDE }
                    )
                }
            }

            item(key = "header_revisit") {
                Spacer(modifier = Modifier.height(4.dp))
                SettingsSectionHeader(title = "Revisit Queue")
            }

            item(key = "revisit_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsToggleRow(
                        title = "Show Revisit Section",
                        subtitle = "Display bookmarked revisit problems on Practice",
                        checked = rev.showRevisitSection,
                        onCheckedChange = onSetShowRevisitSection,
                        shape = groupedCardShape(0, 4)
                    )

                    StepperRowCard(
                        title = "Revisit Display Count",
                        subtitle = "Maximum active revisit cards shown",
                        value = rev.revisitCount,
                        min = 1,
                        max = 10,
                        shape = groupedCardShape(1, 4),
                        onValueChange = {
                            haptics.tick()
                            onSetRevisitCount(it)
                        }
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = groupedCardShape(2, 4),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Revisit Difficulty Range",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${revisitSliderRange.start.roundToInt()} – ${revisitSliderRange.endInclusive.roundToInt()}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            RangeSlider(
                                value = revisitSliderRange,
                                onValueChange = { range ->
                                    val snappedStart = ((range.start / 100f).roundToInt() * 100f)
                                        .coerceIn(0f, 3500f)
                                    val snappedEnd = ((range.endInclusive / 100f).roundToInt() * 100f)
                                        .coerceIn(snappedStart, 3500f)
                                    revisitSliderRange = snappedStart..snappedEnd
                                },
                                onValueChangeFinished = {
                                    onSetRevisitDifficultyRange(
                                        revisitSliderRange.start.roundToInt(),
                                        revisitSliderRange.endInclusive.roundToInt()
                                    )
                                },
                                valueRange = 0f..3500f
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = groupedCardShape(3, 4),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Revisit Order",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            ConnectedButtonGroup(
                                options = listOf(
                                    RevisitOrder.OLDEST to "Oldest",
                                    RevisitOrder.HARDEST to "Hardest",
                                    RevisitOrder.RANDOM to "Random"
                                ),
                                selected = rev.revisitOrder,
                                onSelect = {
                                    haptics.click()
                                    onSetRevisitOrder(it)
                                }
                            )
                        }
                    }
                }
            }

            item(key = "header_reminder") {
                Spacer(modifier = Modifier.height(4.dp))
                SettingsSectionHeader(title = "Practice Reminder")
            }

            item(key = "reminder_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val timeFormatted = String.format(Locale.US, "%02d:%02d", rem.hour, rem.minute)
                    val cardCount = if (rem.enabled) 3 else 1

                    SettingsToggleRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Daily Practice Reminder",
                        subtitle = if (rem.enabled) {
                            "Scheduled at $timeFormatted (${rem.days.size} days/week)"
                        } else {
                            "Off"
                        },
                        checked = rem.enabled,
                        onCheckedChange = onSetPracticeReminderEnabled,
                        shape = groupedCardShape(0, cardCount)
                    )

                    AnimatedVisibility(visible = rem.enabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SettingsNavRow(
                                icon = Icons.Rounded.Schedule,
                                title = "Reminder Time",
                                subtitle = timeFormatted,
                                shape = groupedCardShape(1, 3),
                                onClick = { showTimePicker = true }
                            )

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = groupedCardShape(2, 3),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Active Days",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val dayLabels = listOf(
                                        1 to "Mon",
                                        2 to "Tue",
                                        3 to "Wed",
                                        4 to "Thu",
                                        5 to "Fri",
                                        6 to "Sat",
                                        7 to "Sun"
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        dayLabels.forEach { (dayInt, dayName) ->
                                            val selected = dayInt in rem.days
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    haptics.tick()
                                                    val next = if (selected && rem.days.size > 1) {
                                                        rem.days - dayInt
                                                    } else {
                                                        rem.days + dayInt
                                                    }
                                                    onSetPracticeReminderDays(next)
                                                },
                                                label = { Text(dayName) },
                                                shape = CircleShape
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

    activeTagSheet?.let { mode ->
        val selectedTags = if (mode == TagSheetMode.INCLUDE) gen.includedTags else gen.excludedTags
        CfTagSelectorSheet(
            title = mode.title,
            selectedTags = selectedTags,
            onDismiss = { activeTagSheet = null },
            onSelectionChange = { next ->
                if (mode == TagSheetMode.INCLUDE) {
                    onSetIncludedTags(next)
                } else {
                    onSetExcludedTags(next)
                }
            }
        )
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = rem.hour,
            initialMinute = rem.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Practice Reminder Time") },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.click()
                        onSetPracticeReminderTime(timePickerState.hour, timePickerState.minute)
                        showTimePicker = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
    if (showLadderSetupSheet) {
        ContestLadderSetupSheet(
            initialPrefs = uiState.contestLadderPrefs,
            catalogContests = uiState.catalogContests,
            hasCfHandle = uiState.cfHandle.isNotBlank(),
            hasAcHandle = uiState.acHandle.isNotBlank(),
            onDismiss = { showLadderSetupSheet = false },
            onSave = { categories, cursors, participated, partial ->
                showLadderSetupSheet = false
                onSaveContestLadderSetup(categories, cursors, participated, partial)
            }
        )
    }

    pickerCategory?.let { targetCat ->
        val cursor = uiState.contestLadderPrefs.categoryCursors[targetCat] ?: ContestCategoryCursor()
        val ordered = remember(uiState.catalogContests, targetCat, cursor.direction) {
            ContestProgressionResolver.orderedContestsForCategory(
                contests = uiState.catalogContests,
                category = targetCat,
                direction = cursor.direction
            )
        }
        ContestPickerDialog(
            categoryName = targetCat.displayName,
            contests = ordered,
            onDismiss = { pickerCategory = null },
            onSelectContest = { contest ->
                onSetContestCategoryCursor(targetCat, cursor.copy(currentContestId = contest.id))
                pickerCategory = null
            }
        )
    }
}

@Composable
private fun StepperRowCard(
    title: String,
    subtitle: String,
    value: Int,
    min: Int,
    max: Int,
    shape: RoundedCornerShape,
    onValueChange: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = { if (value > min) onValueChange(value - 1) },
                    enabled = value > min,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease",
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(24.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                FilledTonalIconButton(
                    onClick = { if (value < max) onValueChange(value + 1) },
                    enabled = value < max,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PracticeSettingsRoute(
    container: AppContainer,
    repository: IceRepository,
    onBack: () -> Unit
) {
    val viewModel: PracticeTrainingViewModel = viewModel(
        factory = PracticeTrainingViewModel.Factory(container, repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PracticeSettingsScreen(
        uiState = uiState,
        onBack = onBack,
        onSetQuestionCount = viewModel::setQuestionCount,
        onSetPlatformScope = viewModel::setPlatformScope,
        onSetDifficultyRange = viewModel::setDifficultyRange,
        onSetAutoScaleToRating = viewModel::setAutoScaleToRating,
        onSetSkipAttempted = viewModel::setSkipAttempted,
        onSetIncludedTags = viewModel::setIncludedTags,
        onSetExcludedTags = viewModel::setExcludedTags,
        onSetShowRevisitSection = viewModel::setShowRevisitSection,
        onSetRevisitCount = viewModel::setRevisitCount,
        onSetRevisitDifficultyRange = viewModel::setRevisitDifficultyRange,
        onSetRevisitOrder = viewModel::setRevisitOrder,
        onSetPracticeReminderEnabled = viewModel::setPracticeReminderEnabled,
        onSetPracticeReminderTime = viewModel::setPracticeReminderTime,
        onSetPracticeReminderDays = viewModel::setPracticeReminderDays,
        onSetPracticeSourceMode = viewModel::setPracticeSourceMode,
        onSetContestLadderCategories = viewModel::setContestLadderCategories,
        onSetContestCategoryCursor = viewModel::setContestCategoryCursor,
        onSetParticipatedContestPolicy = viewModel::setParticipatedContestPolicy,
        onSetPartiallySolvedContestPolicy = viewModel::setPartiallySolvedContestPolicy,
        onSetHideSolvedInContestLadder = viewModel::setHideSolvedInContestLadder,
        onResetContestLadderProgress = viewModel::resetContestLadderProgress,
        onSaveContestLadderSetup = viewModel::saveContestLadderSetup
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CfTagSelectorSheet(
    title: String,
    selectedTags: Set<String>,
    onDismiss: () -> Unit,
    onSelectionChange: (Set<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalIceHaptics.current
    var search by remember { mutableStateOf("") }

    val filteredTags = remember(search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) ALL_CODEFORCES_TAGS else ALL_CODEFORCES_TAGS.filter { it.lowercase().contains(q) }
    }

    IceModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selectedTags.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            haptics.click()
                            onSelectionChange(emptySet())
                        }
                    ) {
                        Text("Clear (${selectedTags.size})")
                    }
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search ${ALL_CODEFORCES_TAGS.size} Codeforces tags...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                shape = CircleShape
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(
                    items = filteredTags,
                    key = { it }
                ) { tag ->
                    val isSelected = tag in selectedTags
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptics.tick()
                                val next = if (isSelected) selectedTags - tag else selectedTags + tag
                                onSelectionChange(next)
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape
            ) {
                Text("Done")
            }
        }
    }
}
