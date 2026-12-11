package com.savagetomato.ice.ui.practice.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.practice.problemset.ProblemsetSearchBar
import com.savagetomato.ice.ui.theme.IceTheme

enum class PracticeTopMode(val label: String) {
    PRACTICE("Practice"),
    PROBLEMSET("Problemset")
}

@Composable
fun PracticeTopBar(
    mode: PracticeTopMode,
    onModeChange: (PracticeTopMode) -> Unit,
    onOpenRevisit: () -> Unit,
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
    val colors = MaterialTheme.colorScheme
    val isProblemset = mode == PracticeTopMode.PROBLEMSET
    val titleStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val titleWidth = measurer.measure(mode.label, titleStyle, softWrap = false).size.width
    val platformLabelStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
    val platformSwitchWidth = if (isProblemset) {
        with(density) {
            listOf("C", "A").fold(2.dp) { width, label ->
                val labelWidth = measurer.measure(label, platformLabelStyle, softWrap = false).size.width.toDp()
                width + maxOf(38.dp, labelWidth + 26.dp)
            }
        }
    } else {
        0.dp
    }

    Surface(modifier.fillMaxWidth(), color = colors.background) {
        Column {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                val titleWidthDp = with(density) { titleWidth.toDp() }
                val titleGap = 12.dp
                val reservedActionsWidth = if (isProblemset) 96.dp + platformSwitchWidth else 192.dp
                val inlineActions = maxWidth >= titleWidthDp + titleGap + reservedActionsWidth
                val title: @Composable () -> Unit = {
                    Text(mode.label, Modifier.semantics { heading() }, style = titleStyle)
                }
                val switchMode: @Composable () -> Unit = {
                    HeaderAction(
                        icon = Icons.Rounded.SwapHoriz,
                        label = if (isProblemset) "Switch to Practice" else "Switch to Problemset",
                        container = colors.primaryContainer,
                        content = colors.onPrimaryContainer,
                    ) {
                        haptics.click()
                        onModeChange(if (isProblemset) PracticeTopMode.PRACTICE else PracticeTopMode.PROBLEMSET)
                    }
                }
                val actions: @Composable () -> Unit = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isProblemset) {
                            HeaderAction(
                                icon = if (isSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                label = if (isSearchExpanded) "Close search" else "Search problems",
                                container = colors.surfaceContainerHighest,
                                content = colors.onSurface,
                            ) {
                                haptics.click()
                                if (isSearchExpanded) onSearchQueryChange("")
                                onSearchExpandedChange(!isSearchExpanded)
                            }
                            PlatformSwitch(platform, onSelectPlatform)
                        } else {
                            HeaderAction(
                                icon = Icons.Rounded.Bookmark,
                                label = "Open Revisit",
                                container = colors.secondaryContainer,
                                content = colors.onSecondaryContainer,
                                squared = true,
                            ) {
                                haptics.click()
                                onOpenRevisit()
                            }
                            HeaderAction(
                                icon = Icons.Rounded.Insights,
                                label = "Practice report",
                                container = colors.tertiaryContainer,
                                content = colors.onTertiaryContainer,
                                squared = true,
                            ) {
                                haptics.click()
                                onOpenReport()
                            }
                            HeaderAction(
                                icon = Icons.Rounded.Tune,
                                label = "Practice settings",
                                container = colors.surfaceContainerHighest,
                                content = colors.onSurface,
                            ) {
                                haptics.click()
                                onOpenSettings()
                            }
                        }
                    }
                }

                if (inlineActions) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        title()
                        Spacer(Modifier.width(titleGap))
                        switchMode()
                        Spacer(Modifier.weight(1f))
                        actions()
                    }
                } else if (maxWidth >= titleWidthDp + titleGap + 48.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            title()
                            Spacer(Modifier.width(titleGap))
                            switchMode()
                        }
                        Box(Modifier.align(Alignment.End)) { actions() }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        title()
                        FlowRow(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            switchMode()
                            actions()
                        }
                    }
                }
            }

            ProblemsetSearchBar(
                isSearchVisible = isProblemset && isSearchExpanded,
                onQueryChange = onSearchQueryChange,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                initialQuery = searchQuery,
                placeholder = if (platform == Platform.CODEFORCES) "Search e.g. 1950C or Two Pointers" else "Search e.g. ABC350",
                onClose = {
                    onSearchQueryChange("")
                    onSearchExpandedChange(false)
                },
            )
        }
    }
}

@Composable
private fun HeaderAction(
    icon: ImageVector,
    label: String,
    container: Color,
    content: Color,
    squared: Boolean = false,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Box(
            modifier = Modifier.size(43.dp, 36.dp).background(
                color = container,
                shape = if (squared) RoundedCornerShape(12.dp) else CircleShape,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, label, Modifier.size(19.dp), tint = content)
        }
    }
}

@Composable
private fun PlatformSwitch(platform: Platform, onSelectPlatform: (Platform) -> Unit) {
    ConnectedButtonGroup(
        options = listOf(Platform.CODEFORCES to "C", Platform.ATCODER to "A"),
        selected = platform,
        onSelect = onSelectPlatform,
        showCheckIcon = false,
        compact = true,
    )
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun PracticeTopBarPracticePreview() {
    IceTheme(themeMode = ThemeMode.DARK) {
        PracticeTopBar(
            mode = PracticeTopMode.PRACTICE,
            onModeChange = {},
            onOpenRevisit = {},
            onOpenReport = {},
            onOpenSettings = {},
            platform = Platform.CODEFORCES,
            searchQuery = "",
            isSearchExpanded = false,
            onSearchExpandedChange = {},
            onSearchQueryChange = {},
            onSelectPlatform = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun PracticeTopBarProblemsetPreview() {
    IceTheme(themeMode = ThemeMode.DARK) {
        PracticeTopBar(
            mode = PracticeTopMode.PROBLEMSET,
            onModeChange = {},
            onOpenRevisit = {},
            onOpenReport = {},
            onOpenSettings = {},
            platform = Platform.CODEFORCES,
            searchQuery = "",
            isSearchExpanded = false,
            onSearchExpandedChange = {},
            onSearchQueryChange = {},
            onSelectPlatform = {},
        )
    }
}
