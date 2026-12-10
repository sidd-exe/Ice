package com.savagetomato.ice.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Reorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.AcCategory
import com.savagetomato.ice.domain.model.CfCategory
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.TimeFormatPreference
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.IceModalBottomSheet
import com.savagetomato.ice.ui.components.SettingsNavRow
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.SettingsToggleRow
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PracticeContestsSubScreen(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onRememberPracticeFiltersChange: (Boolean) -> Unit,
    onShowProblemDifficultyByDefaultChange: (Boolean) -> Unit,
    onLinkOpenModeChange: (LinkOpenMode) -> Unit,
    onTimeFormatPreferenceChange: (TimeFormatPreference) -> Unit,
    onCfCategoryOrderChange: (List<CfCategory>) -> Unit,
    onAcCategoryOrderChange: (List<AcCategory>) -> Unit,
    onResetCategoryOrders: () -> Unit,
    onNavigateToPracticeSettings: () -> Unit
) {
    val bottomBarPadding = LocalBottomBarPadding.current
    var showReorderSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomBarPadding + 20.dp
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SubScreenTopBar(title = "Practice & Contests", onBack = onBack)

        SettingsSectionHeader(title = "Practice")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsToggleRow(
                title = "Remember Practice Filters",
                subtitle = "Persist platform, category, sort & filter toggles",
                checked = uiState.rememberPracticeFilters,
                onCheckedChange = onRememberPracticeFiltersChange,
                shape = groupedCardShape(index = 0, count = 4)
            )

            SettingsNavRow(
                icon = Icons.Outlined.Reorder,
                title = "Reorder Contest Category Chips",
                subtitle = "Customize chip order for Codeforces & AtCoder",
                shape = groupedCardShape(index = 1, count = 4),
                onClick = { showReorderSheet = true }
            )

            SettingsToggleRow(
                title = "Show Problem Difficulty by Default",
                subtitle = "Display problem ratings when opening Practice",
                checked = uiState.showProblemDifficultyByDefault,
                onCheckedChange = onShowProblemDifficultyByDefaultChange,
                shape = groupedCardShape(index = 2, count = 4)
            )

            SettingsNavRow(
                icon = Icons.Outlined.AutoAwesome,
                title = "Practice Queue & Revisit Settings",
                subtitle = "Question count, difficulty range, tags & reminders",
                shape = groupedCardShape(index = 3, count = 4),
                onClick = onNavigateToPracticeSettings
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        SettingsSectionHeader(title = "Contests & Links")

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = groupedCardShape(index = 0, count = 1),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Open Links In",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Choose how contest, problem, and repository links open",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ConnectedButtonGroup(
                    options = listOf(
                        LinkOpenMode.IN_APP_TAB to "In-App Tab",
                        LinkOpenMode.EXTERNAL_BROWSER to "External Browser"
                    ),
                    selected = uiState.linkOpenMode,
                    onSelect = onLinkOpenModeChange
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        SettingsSectionHeader(title = "Time & Format")

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = groupedCardShape(index = 0, count = 1),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Time Format",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Applied across contest start times and sync timestamps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ConnectedButtonGroup(
                    options = listOf(
                        TimeFormatPreference.SYSTEM to "System",
                        TimeFormatPreference.HOUR_12 to "12-hour",
                        TimeFormatPreference.HOUR_24 to "24-hour"
                    ),
                    selected = uiState.timeFormatPreference,
                    onSelect = onTimeFormatPreferenceChange
                )
            }
        }
    }

    if (showReorderSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var activePlatform by remember { mutableStateOf(Platform.CODEFORCES) }

        IceModalBottomSheet(
            onDismissRequest = { showReorderSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Reorder Categories",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = onResetCategoryOrders) {
                        Text("Reset to Default")
                    }
                }

                ConnectedButtonGroup(
                    options = listOf(
                        Platform.CODEFORCES to "Codeforces",
                        Platform.ATCODER to "AtCoder"
                    ),
                    selected = activePlatform,
                    onSelect = { activePlatform = it },
                    showCheckIcon = false
                )

                if (activePlatform == Platform.CODEFORCES) {
                    val list = uiState.cfCategoryOrder
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        list.forEachIndexed { idx, cat ->
                            ReorderCategoryRow(
                                label = cat.label,
                                shape = groupedCardShape(idx, list.size),
                                canMoveUp = idx > 0,
                                canMoveDown = idx < list.lastIndex,
                                onMoveUp = {
                                    val mutable = list.toMutableList()
                                    mutable[idx] = mutable[idx - 1].also { mutable[idx - 1] = mutable[idx] }
                                    onCfCategoryOrderChange(mutable)
                                },
                                onMoveDown = {
                                    val mutable = list.toMutableList()
                                    mutable[idx] = mutable[idx + 1].also { mutable[idx + 1] = mutable[idx] }
                                    onCfCategoryOrderChange(mutable)
                                }
                            )
                        }
                    }
                } else {
                    val list = uiState.acCategoryOrder
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        list.forEachIndexed { idx, cat ->
                            ReorderCategoryRow(
                                label = cat.label,
                                shape = groupedCardShape(idx, list.size),
                                canMoveUp = idx > 0,
                                canMoveDown = idx < list.lastIndex,
                                onMoveUp = {
                                    val mutable = list.toMutableList()
                                    mutable[idx] = mutable[idx - 1].also { mutable[idx - 1] = mutable[idx] }
                                    onAcCategoryOrderChange(mutable)
                                },
                                onMoveDown = {
                                    val mutable = list.toMutableList()
                                    mutable[idx] = mutable[idx + 1].also { mutable[idx + 1] = mutable[idx] }
                                    onAcCategoryOrderChange(mutable)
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
private fun ReorderCategoryRow(
    label: String,
    shape: RoundedCornerShape,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Move up",
                        tint = if (canMoveUp) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outlineVariant
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Move down",
                        tint = if (canMoveDown) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
        }
    }
}
