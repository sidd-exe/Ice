package com.savagetomato.ice.ui.practice.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PracticeProblem
import com.savagetomato.ice.domain.model.ProblemStatus
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.ui.components.IceModalBottomSheet
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.IceTheme
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.expressivePress
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProblemPreviewSheet(
    problem: PracticeProblem,
    contestTitle: String?,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    isInRevisit: Boolean = false,
    onToggleRevisit: (() -> Unit)? = null,
) {
    IceModalBottomSheet(onDismissRequest = onDismiss) {
        MaterialTheme(motionScheme = MotionScheme.expressive()) {
            ProblemPreviewSheetContent(
                problem = problem,
                contestTitle = contestTitle,
                onDismiss = onDismiss,
                onOpen = onOpen,
                isInRevisit = isInRevisit,
                onToggleRevisit = onToggleRevisit,
            )
        }
    }
}

@Composable
internal fun ProblemPreviewSheetContent(
    problem: PracticeProblem,
    contestTitle: String?,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    isInRevisit: Boolean,
    onToggleRevisit: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalIceHaptics.current
    val linkMode = LocalLinkOpenMode.current
    val motionConfig = LocalIceMotionConfig.current

    var copied by remember(problem.id) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1_400L)
            copied = false
        }
    }

    val destinations = remember(problem) { buildDestinations(problem) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ProblemIdentityHero(
            problem = problem,
            contestTitle = contestTitle,
            modifier = Modifier.sheetEntrance(0),
        )

        if (destinations.isNotEmpty()) {
            ProblemDestinationStrip(
                destinations = destinations,
                onSelect = { dest ->
                    haptics.click()
                    onDismiss()
                    openExternalUrl(context, dest.url, linkMode)
                },
                modifier = Modifier.sheetEntrance(1),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sheetEntrance(2),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onToggleRevisit != null) {
                val revisitInteraction = remember { MutableInteractionSource() }
                val containerColor by animateColorAsState(
                    targetValue = if (isInRevisit) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    animationSpec = IceMotion.fastEffects(motionConfig),
                    label = "revisitButtonColor",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isInRevisit) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    animationSpec = IceMotion.fastEffects(motionConfig),
                    label = "revisitButtonContentColor",
                )
                val corner by animateDpAsState(
                    targetValue = if (isInRevisit) 25.dp else 18.dp,
                    animationSpec = IceMotion.fastEffects(motionConfig),
                    label = "revisitButtonCorner",
                )

                Surface(
                    onClick = {
                        haptics.click()
                        onToggleRevisit()
                    },
                    interactionSource = revisitInteraction,
                    shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
                    color = containerColor,
                    contentColor = contentColor,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .expressivePress(interactionSource = revisitInteraction, pressedScale = 0.97f)
                        .semantics {
                            role = Role.Checkbox
                            selected = isInRevisit
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isInRevisit) {
                                Icons.Rounded.BookmarkAdded
                            } else {
                                Icons.Rounded.BookmarkAdd
                            },
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isInRevisit) "Saved in Revisit" else "Save to Revisit",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            SheetUtilityIconButton(
                icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                contentDescription = "Copy problem link",
                highlighted = copied,
                onClick = {
                    haptics.confirm()
                    copyProblemText(context, problem.title, problem.url)
                    copied = true
                },
            )

            SheetUtilityIconButton(
                icon = Icons.Rounded.Share,
                contentDescription = "Share problem",
                highlighted = false,
                onClick = {
                    haptics.click()
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, problem.title)
                        putExtra(Intent.EXTRA_TEXT, "${problem.title}\n${problem.url}")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, problem.title))
                },
            )
        }

        val openInteraction = remember { MutableInteractionSource() }
        Button(
            onClick = {
                haptics.click()
                onOpen()
            },
            interactionSource = openInteraction,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .expressivePress(interactionSource = openInteraction, pressedScale = 0.98f)
                .sheetEntrance(3),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Open problem",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProblemIdentityHero(
    problem: PracticeProblem,
    contestTitle: String?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ratingColor = problem.rating?.let { ratingColorFor(problem.platform, it) } ?: colors.outline
    val (statusContainer, statusContent) = statusColors(problem.status)
    val badgeShape = when (problem.status) {
        ProblemStatus.SOLVED -> MaterialShapes.Cookie9Sided.toShape()
        ProblemStatus.ATTEMPTED -> MaterialShapes.Clover4Leaf.toShape()
        ProblemStatus.UNSOLVED -> MaterialShapes.Cookie7Sided.toShape()
    }
    val badgeBg = when (problem.status) {
        ProblemStatus.SOLVED -> statusContainer
        else -> ratingColor.copy(alpha = 0.18f)
    }
    val badgeFg = when (problem.status) {
        ProblemStatus.SOLVED -> statusContent
        else -> if (problem.rating != null) ratingColor else colors.onSurfaceVariant
    }

    val codeLabel = remember(problem) {
        when (problem.platform) {
            Platform.CODEFORCES -> "${problem.rawContestId} ${problem.problemIndex}".trim()
            Platform.ATCODER -> problem.id.removePrefix("ac_").uppercase()
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(72.dp),
                    shape = badgeShape,
                    color = badgeBg,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = problem.rating?.toString() ?: "—",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = badgeFg,
                        )
                        Text(
                            text = if (problem.rating != null) "DIFF" else "UNRATED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = badgeFg.copy(alpha = 0.78f),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryContainer,
                        ) {
                            Text(
                                text = codeLabel,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = colors.onSecondaryContainer,
                            )
                        }
                        ProblemStatusPill(status = problem.status)
                    }

                    Text(
                        text = problem.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )

                    if (!contestTitle.isNullOrBlank()) {
                        Text(
                            text = contestTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (problem.tags.isNotEmpty()) {
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    problem.tags.forEach { tag ->
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceContainerHighest,
                        ) {
                            Text(
                                text = tag,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProblemStatusPill(status: ProblemStatus) {
    val (container, content) = statusColors(status)
    val (label, icon) = when (status) {
        ProblemStatus.SOLVED -> "Solved" to Icons.Rounded.CheckCircle
        ProblemStatus.ATTEMPTED -> "Attempted" to Icons.Rounded.Schedule
        ProblemStatus.UNSOLVED -> "Unsolved" to Icons.Rounded.RadioButtonUnchecked
    }
    Surface(shape = CircleShape, color = container) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = content)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = content,
            )
        }
    }
}

private data class ProblemDestination(
    val label: String,
    val icon: ImageVector,
    val url: String,
)

private fun buildDestinations(problem: PracticeProblem): List<ProblemDestination> {
    if (problem.rawContestId.isBlank()) return emptyList()
    val isAtCoder = problem.platform == Platform.ATCODER
    val contestBase = when (problem.platform) {
        Platform.CODEFORCES -> {
            "https://codeforces.com/${if ("/gym/" in problem.url) "gym" else "contest"}/${problem.rawContestId}"
        }
        Platform.ATCODER -> "https://atcoder.jp/contests/${problem.rawContestId}"
    }
    return buildList {
        add(
            ProblemDestination(
                label = "Contest",
                icon = Icons.Rounded.EmojiEvents,
                url = if (isAtCoder) "$contestBase?lang=en" else contestBase,
            )
        )
        add(
            ProblemDestination(
                label = "Submissions",
                icon = Icons.Rounded.History,
                url = if (isAtCoder) "$contestBase/submissions?lang=en" else "$contestBase/status",
            )
        )
        if (isAtCoder) {
            add(
                ProblemDestination(
                    label = "Editorial",
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    url = "$contestBase/editorial?lang=en",
                )
            )
        }
    }
}

@Composable
private fun ProblemDestinationStrip(
    destinations: List<ProblemDestination>,
    onSelect: (ProblemDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        destinations.forEachIndexed { index, dest ->
            val startCorner = if (index == 0) 20.dp else 6.dp
            val endCorner = if (index == destinations.lastIndex) 20.dp else 6.dp
            val shape = RoundedCornerShape(
                topStart = startCorner,
                bottomStart = startCorner,
                topEnd = endCorner,
                bottomEnd = endCorner,
            )
            val interactionSource = remember { MutableInteractionSource() }
            Surface(
                onClick = { onSelect(dest) },
                interactionSource = interactionSource,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .expressivePress(interactionSource = interactionSource, pressedScale = 0.97f),
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetUtilityIconButton(
    icon: ImageVector,
    contentDescription: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val motionConfig = LocalIceMotionConfig.current
    val container by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = IceMotion.fastEffects(motionConfig),
        label = "sheetUtilityBg",
    )
    val tint by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = IceMotion.fastEffects(motionConfig),
        label = "sheetUtilityFg",
    )

    val utilityInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = utilityInteraction,
        modifier = Modifier
            .size(width = 56.dp, height = 50.dp)
            .expressivePress(interactionSource = utilityInteraction, pressedScale = 0.94f),
        shape = RoundedCornerShape(18.dp),
        color = container,
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = {
                    fadeIn(IceMotion.fastEffects(motionConfig)) togetherWith
                        fadeOut(IceMotion.fastEffects(motionConfig))
                },
                label = "sheetUtilityIcon",
            ) { currentIcon ->
                Icon(
                    imageVector = currentIcon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(20.dp),
                    tint = tint,
                )
            }
        }
    }
}

private fun copyProblemText(context: Context, label: String, value: String) {
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(label, value))
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Modifier.sheetEntrance(section: Int): Modifier {
    val reducedMotion = LocalIceMotionConfig.current.isReducedMotion
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val progress = remember(reducedMotion) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(progress, section) {
        if (!reducedMotion) {
            delay(section * 35L)
            progress.animateTo(1f, spec)
        }
    }
    return graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * 12.dp.toPx()
    }
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun ProblemPreviewSheetPreview() {
    IceTheme(themeMode = ThemeMode.DARK) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(modifier = Modifier.padding(top = 16.dp)) {
                ProblemPreviewSheetContent(
                    problem = PracticeProblem(
                        id = "cf_622_C",
                        platform = Platform.CODEFORCES,
                        contestId = "cf_622",
                        rawContestId = "622",
                        problemIndex = "C",
                        title = "Not Equal on a Segment",
                        rating = 1700,
                        tags = listOf("data structures", "implementation"),
                        url = "https://codeforces.com/contest/622/problem/C",
                        status = ProblemStatus.UNSOLVED,
                    ),
                    contestTitle = "Educational Codeforces Round 7",
                    onDismiss = {},
                    onOpen = {},
                    isInRevisit = false,
                    onToggleRevisit = {},
                )
            }
        }
    }
}
