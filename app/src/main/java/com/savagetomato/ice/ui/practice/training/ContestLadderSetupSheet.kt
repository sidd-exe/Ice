package com.savagetomato.ice.ui.practice.training

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.data.local.CatalogContestEntity
import com.savagetomato.ice.data.preferences.ContestCategoryCursor
import com.savagetomato.ice.data.preferences.ContestLadderCategory
import com.savagetomato.ice.data.preferences.ContestLadderPreferences
import com.savagetomato.ice.data.preferences.ContestStartDirection
import com.savagetomato.ice.data.preferences.PartiallySolvedContestPolicy
import com.savagetomato.ice.data.preferences.ParticipatedContestPolicy
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.practice.ContestProgressionResolver
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.IceModalBottomSheet
import com.savagetomato.ice.ui.haptics.LocalIceHaptics

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContestLadderSetupSheet(
    initialPrefs: ContestLadderPreferences,
    catalogContests: List<CatalogContestEntity>,
    hasCfHandle: Boolean,
    hasAcHandle: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        categories: Set<ContestLadderCategory>,
        cursors: Map<ContestLadderCategory, ContestCategoryCursor>,
        participatedPolicy: ParticipatedContestPolicy,
        partiallySolvedPolicy: PartiallySolvedContestPolicy
    ) -> Unit
) {
    val haptics = LocalIceHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val defaultCategories = remember(initialPrefs.selectedCategories, hasCfHandle, hasAcHandle) {
        if (initialPrefs.selectedCategories.isNotEmpty()) {
            initialPrefs.selectedCategories
        } else {
            buildSet {
                if (hasCfHandle || !hasAcHandle) {
                    add(ContestLadderCategory.CF_DIV_2)
                }
                if (hasAcHandle) {
                    add(ContestLadderCategory.AC_ABC)
                }
            }
        }
    }

    var selectedCategories by remember { mutableStateOf(defaultCategories) }
    var cursors by remember { mutableStateOf(initialPrefs.categoryCursors) }
    var participatedPolicy by remember { mutableStateOf(initialPrefs.participatedPolicy) }
    var partiallySolvedPolicy by remember { mutableStateOf(initialPrefs.partiallySolvedPolicy) }
    var pickingContestForCategory by remember { mutableStateOf<ContestLadderCategory?>(null) }

    IceModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Set Up Contest Ladder",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Train sequentially through contests in your favorite categories with smart skipping.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Contest Categories grouped by platform
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Codeforces Categories",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ContestLadderCategory.entries
                        .filter { it.platform == Platform.CODEFORCES }
                        .forEach { cat ->
                            val selected = cat in selectedCategories
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptics.tick()
                                    selectedCategories = if (selected) {
                                        selectedCategories - cat
                                    } else {
                                        selectedCategories + cat
                                    }
                                },
                                label = { Text(cat.displayName) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                }

                Text(
                    text = "AtCoder Categories",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ContestLadderCategory.entries
                        .filter { it.platform == Platform.ATCODER }
                        .forEach { cat ->
                            val selected = cat in selectedCategories
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptics.tick()
                                    selectedCategories = if (selected) {
                                        selectedCategories - cat
                                    } else {
                                        selectedCategories + cat
                                    }
                                },
                                label = { Text(cat.displayName) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }
                }
            }

            // 2. Starting Point per selected category
            if (selectedCategories.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Starting Point",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    selectedCategories.forEach { cat ->
                        val cursor = cursors[cat] ?: ContestCategoryCursor()
                        val chosenContestTitle = remember(cursor.currentContestId, catalogContests) {
                            cursor.currentContestId?.let { id ->
                                catalogContests.find { it.id == id }?.title
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${if (cat.platform == Platform.CODEFORCES) "CF" else "AC"} • ${cat.displayName}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                ConnectedButtonGroup(
                                    options = listOf(
                                        ContestStartDirection.NEWEST_TO_OLDEST to "Latest Contests",
                                        ContestStartDirection.OLDEST_TO_NEWEST to "From Beginning"
                                    ),
                                    selected = cursor.direction,
                                    onSelect = { dir ->
                                        haptics.tick()
                                        cursors = cursors.toMutableMap().apply {
                                            put(cat, cursor.copy(direction = dir, currentContestId = null))
                                        }
                                    },
                                    showCheckIcon = false,
                                    unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    unselectedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                                )

                                OutlinedButton(
                                    onClick = {
                                        haptics.click()
                                        pickingContestForCategory = cat
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = chosenContestTitle?.let { "Start: $it" } ?: "Choose Specific Contest",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Smart Skip Rules
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Smart Skip Rules",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Contests You Participated In",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ConnectedButtonGroup(
                    options = ParticipatedContestPolicy.entries.map { it to it.label },
                    selected = participatedPolicy,
                    onSelect = {
                        haptics.tick()
                        participatedPolicy = it
                    },
                    showCheckIcon = false
                )

                Text(
                    text = "Partially Solved Contests (1+ solved)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ConnectedButtonGroup(
                    options = PartiallySolvedContestPolicy.entries.map { it to it.label },
                    selected = partiallySolvedPolicy,
                    onSelect = {
                        haptics.tick()
                        partiallySolvedPolicy = it
                    },
                    showCheckIcon = false
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.click()
                        onDismiss()
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        haptics.confirm()
                        onSave(selectedCategories, cursors, participatedPolicy, partiallySolvedPolicy)
                    },
                    enabled = selectedCategories.isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Start Ladder")
                }
            }
        }
    }

    pickingContestForCategory?.let { targetCat ->
        val direction = (cursors[targetCat] ?: ContestCategoryCursor()).direction
        val categoryContests = remember(catalogContests, targetCat, direction) {
            ContestProgressionResolver.orderedContestsForCategory(
                contests = catalogContests,
                category = targetCat,
                direction = direction
            )
        }
        ContestPickerDialog(
            categoryName = targetCat.displayName,
            contests = categoryContests,
            onDismiss = { pickingContestForCategory = null },
            onSelectContest = { contest ->
                haptics.tick()
                val prev = cursors[targetCat] ?: ContestCategoryCursor()
                cursors = cursors.toMutableMap().apply {
                    put(targetCat, prev.copy(currentContestId = contest.id))
                }
                pickingContestForCategory = null
            }
        )
    }
}

@Composable
fun ContestPickerDialog(
    categoryName: String,
    contests: List<CatalogContestEntity>,
    onDismiss: () -> Unit,
    onSelectContest: (CatalogContestEntity) -> Unit
) {
    var searchState by remember { mutableStateOf(TextFieldValue("")) }
    val query = searchState.text.trim().lowercase()
    val filtered = remember(contests, query) {
        if (query.isEmpty()) {
            contests.take(120)
        } else {
            contests.filter {
                it.title.lowercase().contains(query) || it.rawContestId.lowercase().contains(query)
            }.take(120)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start $categoryName From") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchState,
                    onValueChange = { searchState = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = CircleShape,
                    placeholder = { Text("Search contest name or ID") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchState.text.isNotEmpty()) {
                            IconButton(onClick = { searchState = TextFieldValue("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                )

                if (filtered.isEmpty()) {
                    Text(
                        text = if (contests.isEmpty()) {
                            "No cached contests in this category yet. Sync Problemset first."
                        } else {
                            "No contests match \"$query\"."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filtered, key = { it.id }) { contest ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectContest(contest) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = contest.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "#${contest.rawContestId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
