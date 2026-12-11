package com.savagetomato.ice.ui.practice.revisit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.data.preferences.RevisitAttemptFilter
import com.savagetomato.ice.data.preferences.RevisitGrouping
import com.savagetomato.ice.data.preferences.RevisitLayout
import com.savagetomato.ice.data.preferences.RevisitMastery
import com.savagetomato.ice.data.preferences.RevisitPlatform
import com.savagetomato.ice.data.preferences.RevisitSort
import com.savagetomato.ice.data.preferences.RevisitViewOptions
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.IceModalBottomSheet
import com.savagetomato.ice.ui.haptics.LocalIceHaptics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RevisitOptionsSheet(
    options: RevisitViewOptions,
    topics: List<String>,
    onDismiss: () -> Unit,
    onApply: (RevisitViewOptions) -> Unit,
) {
    val haptics = LocalIceHaptics.current
    var draft by remember(options) { mutableStateOf(options) }
    var search by rememberSaveable { mutableStateOf("") }
    val matchingTopics = remember(topics, search) {
        topics.filter { it.contains(search.trim(), ignoreCase = true) }
    }

    IceModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                "Filters & layout",
                Modifier.padding(start = 4.dp, bottom = 12.dp).semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
            )
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OptionsPanel("Topics") {
                    if (topics.isEmpty()) {
                        Text("Tags appear here when you save tagged problems.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            label = { Text("Find a topic") },
                            shape = MaterialTheme.shapes.large,
                        )
                        if (draft.topics.isNotEmpty()) {
                            TextButton(onClick = {
                                haptics.tick()
                                draft = draft.copy(topics = emptySet())
                            }) {
                                Text("Clear ${draft.topics.size} selected")
                            }
                        }
                        if (matchingTopics.isEmpty()) {
                            Text("No matching topics", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                matchingTopics.forEach { topic ->
                                    TopicChip(topic, topic in draft.topics) {
                                        haptics.tick()
                                        val nextTopics = if (topic in draft.topics) draft.topics - topic else draft.topics + topic
                                        draft = draft.copy(topics = nextTopics)
                                    }
                                }
                            }
                        }
                    }
                }

                OptionsPanel("Show problems") {
                    Text("Review status", style = MaterialTheme.typography.labelMedium)
                    ConnectedButtonGroup(
                        RevisitMastery.entries.zip(listOf("All", "To review", "Mastered")),
                        draft.mastery,
                        { draft = draft.copy(mastery = it) },
                        showCheckIcon = false,
                    )
                    Text("Judge status", style = MaterialTheme.typography.labelMedium)
                    ConnectedButtonGroup(
                        RevisitAttemptFilter.entries.zip(listOf("All", "Solved", "Tried", "Untried")),
                        draft.attemptFilter,
                        { draft = draft.copy(attemptFilter = it) },
                        showCheckIcon = false,
                    )
                    Text("Platform", style = MaterialTheme.typography.labelMedium)
                    ConnectedButtonGroup(
                        RevisitPlatform.entries.zip(listOf("All", "CF", "AC")),
                        draft.platform,
                        { draft = draft.copy(platform = it) },
                        showCheckIcon = false,
                    )
                }

                OptionsPanel("Display") {
                    Text("Group by", style = MaterialTheme.typography.labelMedium)
                    ConnectedButtonGroup(
                        RevisitGrouping.entries.zip(listOf("Contest", "Rating", "Tag")),
                        draft.grouping,
                        { draft = draft.copy(grouping = it) },
                        showCheckIcon = false,
                    )
                    Text("Sort within groups", style = MaterialTheme.typography.labelMedium)
                    ConnectedButtonGroup(
                        RevisitSort.entries.zip(listOf("Newest", "Difficulty")),
                        draft.sort,
                        { draft = draft.copy(sort = it) },
                        showCheckIcon = false,
                    )
                    Text("Layout", style = MaterialTheme.typography.labelMedium)
                    ConnectedButtonGroup(
                        RevisitLayout.entries.zip(listOf("Cards", "List")),
                        draft.layout,
                        { draft = draft.copy(layout = it) },
                        showCheckIcon = false,
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = {
                    haptics.tick()
                    draft = RevisitViewOptions()
                    search = ""
                }) { Text("Reset") }
                Button(onClick = { onApply(draft) }) { Text("Apply") }
            }
        }
    }
}

@Composable
private fun OptionsPanel(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainer,
        contentColor = colors.onSurface,
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
