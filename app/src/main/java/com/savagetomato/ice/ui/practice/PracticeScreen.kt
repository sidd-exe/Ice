package com.savagetomato.ice.ui.practice

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savagetomato.ice.IceApplication
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.PracticeProblem
import com.savagetomato.ice.domain.model.PracticeViewMode
import com.savagetomato.ice.ui.components.ExpressivePullToRefreshBox
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.IceRoutes
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.navigation.LocalSnackbarHostState
import com.savagetomato.ice.ui.practice.components.PracticeContestTableRow
import com.savagetomato.ice.ui.practice.components.PracticeFilterSheet
import com.savagetomato.ice.ui.practice.components.PracticeProblemListItemRow
import com.savagetomato.ice.ui.practice.components.PracticeTopBar
import com.savagetomato.ice.ui.practice.components.PracticeTopMode
import com.savagetomato.ice.data.local.RevisitProblemEntity
import com.savagetomato.ice.data.preferences.RevisitViewOptions
import com.savagetomato.ice.ui.practice.revisit.RevisitScreen
import com.savagetomato.ice.ui.practice.components.ProblemPreviewSheet
import com.savagetomato.ice.ui.practice.components.contestPageUrl
import com.savagetomato.ice.ui.practice.training.PracticeModeContent
import com.savagetomato.ice.ui.practice.training.PracticeReportScreen
import com.savagetomato.ice.ui.practice.training.PracticeSettingsScreen
import com.savagetomato.ice.ui.practice.training.PracticeTrainingUiState
import com.savagetomato.ice.ui.practice.training.PracticeTrainingViewModel
import com.savagetomato.ice.ui.practice.training.TrainingFeedbackEvent
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig

private data class PreviewSelection(
    val problem: PracticeProblem,
    val contestTitle: String
)

private class PracticeHostControls(
    val showReminderTarget: Boolean,
    val onDismissReminderTarget: () -> Unit,
    val isSearchExpanded: Boolean,
    val onSearchExpandedChange: (Boolean) -> Unit,
)

private val LocalPracticeHostControls = staticCompositionLocalOf<PracticeHostControls> {
    error("PracticeTabHost is required")
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PracticeTabHost(
    navController: NavHostController,
    repository: IceRepository,
    showReminderTarget: Boolean,
    onDismissReminderTarget: () -> Unit,
) {
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as IceApplication).container
    }

    val problemsetViewModel: PracticeViewModel = viewModel(
        factory = PracticeViewModel.Factory(repository)
    )
    val trainingViewModel: PracticeTrainingViewModel = viewModel(
        factory = PracticeTrainingViewModel.Factory(container, repository)
    )

    val haptics = LocalIceHaptics.current
    val snackbarHostState = LocalSnackbarHostState.current
    var isSearchExpanded by remember { mutableStateOf(false) }
    DisposableEffect(problemsetViewModel) {
        onDispose { problemsetViewModel.onEvent(PracticeEvent.UpdateSearchQuery("")) }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val motionConfig = LocalIceMotionConfig.current

    DisposableEffect(lifecycleOwner, trainingViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                trainingViewModel.onResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(trainingViewModel) {
        trainingViewModel.feedbackEvents.collect { event ->
            when (event) {
                TrainingFeedbackEvent.VerifiedSuccess -> haptics.confirm()
                is TrainingFeedbackEvent.VerifiedRejected -> {
                    haptics.reject()
                    snackbarHostState.showSnackbar(event.message)
                }
                is TrainingFeedbackEvent.InfoMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    val practiceGraph = remember(navController) {
        runCatching { navController.graph }.getOrElse {
            navController.createGraph(startDestination = IceRoutes.PRACTICE_ROOT) {
                composable(IceRoutes.PRACTICE_ROOT) {
                    val uiState by problemsetViewModel.uiState.collectAsStateWithLifecycle()
                    val trainingUiState by trainingViewModel.uiState.collectAsStateWithLifecycle()
                    val controls = LocalPracticeHostControls.current
                    val showProblemset by trainingViewModel.showProblemset.collectAsStateWithLifecycle(initialValue = null)
                    val saved by trainingViewModel.savedRevisit.collectAsStateWithLifecycle(emptyList())
                    PracticeScreen(
                        showProblemset = if (controls.showReminderTarget) false else showProblemset,
                        onModeChanged = {
                            controls.onDismissReminderTarget()
                            trainingViewModel.setShowProblemset(it)
                        },
                        isSearchExpanded = controls.isSearchExpanded,
                        onSearchExpandedChange = controls.onSearchExpandedChange,
                        savedRevisitIds = saved.mapTo(hashSetOf()) { it.problemId },
                        onOpenRevisit = {
                            navController.navigate(IceRoutes.PRACTICE_REVISIT) { launchSingleTop = true }
                        },
                        uiState = uiState,
                        trainingUiState = trainingUiState,
                        onEvent = problemsetViewModel::onEvent,
                        trainingViewModel = trainingViewModel,
                        onOpenReport = {
                            navController.navigate(IceRoutes.PRACTICE_REPORT) {
                                launchSingleTop = true
                            }
                        },
                        onOpenSettings = {
                            navController.navigate(IceRoutes.PRACTICE_SETTINGS) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(IceRoutes.PRACTICE_REVISIT) {
                    val saved: List<RevisitProblemEntity>? by trainingViewModel.savedRevisit.collectAsStateWithLifecycle(null)
                    val contests by trainingViewModel.revisitContests.collectAsStateWithLifecycle(emptyList())
                    val options by trainingViewModel.revisitView.collectAsStateWithLifecycle(RevisitViewOptions())
                    val trainingUiState by trainingViewModel.uiState.collectAsStateWithLifecycle()
                    MaterialTheme(motionScheme = MotionScheme.expressive()) {
                        RevisitScreen(
                            saved = saved,
                            contests = contests,
                            options = options,
                            onApplyOptions = trainingViewModel::setRevisitView,
                            onRemove = trainingViewModel::removeRevisitForUndo,
                            onRestore = trainingViewModel::restoreRevisit,
                            onVerifyOrToggleMastery = trainingViewModel::verifyOrToggleRevisit,
                            onBack = { navController.popBackStack() },
                            solvedIds = trainingUiState.solvedProblemIds,
                            attemptedIds = trainingUiState.attemptedProblemIds,
                            verifyingIds = trainingUiState.verifyingIds,
                            isRefreshing = trainingUiState.isRefreshing,
                            onRefresh = trainingViewModel::refreshPractice,
                            snackbarHostState = snackbarHostState,
                        )
                    }
                }
                composable(IceRoutes.PRACTICE_SETTINGS) {
                    val trainingUiState by trainingViewModel.uiState.collectAsStateWithLifecycle()
                    PracticeSettingsScreen(
                        uiState = trainingUiState,
                        onBack = { navController.popBackStack() },
                        onApplyFilters = { updated ->
                            trainingViewModel.applyPracticeFilters(updated) {
                                navController.popBackStack()
                            }
                        },
                        onSetPracticeReminderEnabled = trainingViewModel::setPracticeReminderEnabled,
                        onSetPracticeReminderTime = trainingViewModel::setPracticeReminderTime,
                        onSetPracticeReminderDays = trainingViewModel::setPracticeReminderDays,
                    )
                }
                composable(IceRoutes.PRACTICE_REPORT) {
                    val trainingUiState by trainingViewModel.uiState.collectAsStateWithLifecycle()
                    PracticeReportScreen(
                        uiState = trainingUiState,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalPracticeHostControls provides PracticeHostControls(
            showReminderTarget, onDismissReminderTarget, isSearchExpanded, { isSearchExpanded = it }
        )
    ) {
        NavHost(
            navController = navController,
            graph = practiceGraph,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(IceMotion.fastEffects(motionConfig)) +
                    slideInHorizontally(IceMotion.defaultSpatial(motionConfig)) { it / 6 }
            },
            exitTransition = {
                fadeOut(IceMotion.fastEffects(motionConfig)) +
                    slideOutHorizontally(IceMotion.fastEffects(motionConfig)) { -it / 8 }
            },
            popEnterTransition = {
                fadeIn(IceMotion.fastEffects(motionConfig)) +
                    slideInHorizontally(IceMotion.defaultSpatial(motionConfig)) { -it / 6 }
            },
            popExitTransition = {
                fadeOut(IceMotion.fastEffects(motionConfig)) +
                    slideOutHorizontally(IceMotion.fastEffects(motionConfig)) { it / 6 }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PracticeScreen(
    showProblemset: Boolean?,
    onModeChanged: (Boolean) -> Unit,
    isSearchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    savedRevisitIds: Set<String>,
    onOpenRevisit: () -> Unit,
    uiState: PracticeUiState,
    trainingUiState: PracticeTrainingUiState,
    onEvent: (PracticeEvent) -> Unit,
    trainingViewModel: PracticeTrainingViewModel,
    onOpenReport: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalIceHaptics.current
    val linkOpenMode = LocalLinkOpenMode.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val snackbarHostState = LocalSnackbarHostState.current
    val motionConfig = LocalIceMotionConfig.current
    val listState = rememberLazyListState()

    if (showProblemset == null) return
    val topMode = if (showProblemset) PracticeTopMode.PROBLEMSET else PracticeTopMode.PRACTICE
    var showFilterSheet by remember { mutableStateOf(false) }
    var previewSelection by remember { mutableStateOf<PreviewSelection?>(null) }

    LaunchedEffect(uiState.errorMessage) {
        val error = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(error)
        onEvent(PracticeEvent.DismissError)
    }

    val filter = uiState.filter
    val activeCategoryLabel = when (filter.platform) {
        Platform.CODEFORCES -> filter.cfCategory.label
        Platform.ATCODER -> filter.acCategory.label
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            PracticeTopBar(
                mode = topMode,
                onModeChange = { next ->
                    onModeChanged(next == PracticeTopMode.PROBLEMSET)
                    if (next == PracticeTopMode.PRACTICE) {
                        onSearchExpandedChange(false)
                        onEvent(PracticeEvent.UpdateSearchQuery(""))
                    }
                },
                onOpenRevisit = onOpenRevisit,
                onOpenReport = onOpenReport,
                onOpenSettings = onOpenSettings,
                platform = filter.platform,
                searchQuery = filter.searchQuery,
                isSearchExpanded = isSearchExpanded,
                onSearchExpandedChange = onSearchExpandedChange,
                onSearchQueryChange = { onEvent(PracticeEvent.UpdateSearchQuery(it)) },
                onSelectPlatform = { onEvent(PracticeEvent.SelectPlatform(it)) }
            )

            AnimatedContent(
                targetState = topMode,
                transitionSpec = {
                    fadeIn(IceMotion.fastEffects(motionConfig)) togetherWith
                        fadeOut(IceMotion.fastEffects(motionConfig))
                },
                label = "practiceModeSwitch",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { mode ->
                when (mode) {
                    PracticeTopMode.PRACTICE -> {
                        PracticeModeContent(
                            uiState = trainingUiState,
                            onRefresh = trainingViewModel::refreshPractice,
                            onRerollUnsolved = trainingViewModel::rerollUnsolved,
                            onVerifyQueueItem = trainingViewModel::verifyQueueProblem,
                            onToggleBookmark = trainingViewModel::toggleBookmarkToRevisit,
                            onOpenSettings = onOpenSettings,
                        )
                    }

                    PracticeTopMode.PROBLEMSET -> {
                        ExpressivePullToRefreshBox(
                            isRefreshing = uiState.isLoading,
                            onRefresh = { onEvent(PracticeEvent.Refresh) },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 4.dp,
                                    bottom = bottomBarPadding + 88.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item(key = "categories") {
                                    CategoryFilterChipsRow(
                                        uiState = uiState,
                                        onSelectCf = { onEvent(PracticeEvent.SelectCfCategory(it)) },
                                        onSelectAc = { onEvent(PracticeEvent.SelectAcCategory(it)) }
                                    )
                                }

                                item(key = "progress_banner") {
                                    PracticeProgressBanner(
                                        categoryLabel = activeCategoryLabel,
                                        solvedCount = uiState.categorySolvedCount,
                                        totalCount = uiState.categoryTotalCount
                                    )
                                }

                                if (filter.viewMode == PracticeViewMode.TABLE) {
                                    if (uiState.contests.isEmpty() && !uiState.isLoading) {
                                        item(key = "empty_table") {
                                            EmptyPracticeCard()
                                        }
                                    } else {
                                        items(
                                            items = uiState.contests,
                                            key = { it.contestId }
                                        ) { contest ->
                                            PracticeContestTableRow(
                                                contest = contest,
                                                showDifficulty = filter.showDifficulty,
                                                onContestTitleClick = {
                                                    haptics.click()
                                                    openExternalUrl(context, contestPageUrl(contest), linkOpenMode)
                                                },
                                                onProblemClick = {
                                                    haptics.click()
                                                    openExternalUrl(context, it.url, linkOpenMode)
                                                },
                                                onProblemLongPress = { problem ->
                                                    haptics.longPress()
                                                    previewSelection = PreviewSelection(
                                                        problem = problem,
                                                        contestTitle = contest.title
                                                    )
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    if (uiState.flatProblems.isEmpty() && !uiState.isLoading) {
                                        item(key = "empty_list") {
                                            EmptyPracticeCard()
                                        }
                                    } else {
                                        items(
                                            items = uiState.flatProblems,
                                            key = { it.problem.id }
                                        ) { item ->
                                            PracticeProblemListItemRow(
                                                item = item,
                                                showDifficulty = filter.showDifficulty,
                                                onClick = {
                                                    haptics.click()
                                                    openExternalUrl(context, item.problem.url, linkOpenMode)
                                                },
                                                onLongPress = {
                                                    haptics.longPress()
                                                    previewSelection = PreviewSelection(
                                                        problem = item.problem,
                                                        contestTitle = item.contestTitle
                                                    )
                                                }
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

        if (topMode == PracticeTopMode.PROBLEMSET) {
            val showScrollToTop by remember {
                derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 200 }
            }
            val scope = rememberCoroutineScope()

            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = bottomBarPadding + 16.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedVisibility(
                    visible = showScrollToTop,
                    enter = scaleIn(IceMotion.fastSpatial(motionConfig)) + fadeIn(IceMotion.fastEffects(motionConfig)),
                    exit = scaleOut(IceMotion.fastSpatial(motionConfig)) + fadeOut(IceMotion.fastEffects(motionConfig))
                ) {
                    SmallFloatingActionButton(
                        onClick = {
                            haptics.click()
                            scope.launch {
                                listState.animateScrollToItem(0)
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Scroll to top"
                        )
                    }
                }

                FloatingActionButton(
                    onClick = { showFilterSheet = true },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    BadgedBox(
                        badge = {
                            if (filter.activeFilterCount > 0) {
                                Badge {
                                    Text(filter.activeFilterCount.toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Filters, view & sort"
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        PracticeFilterSheet(
            filter = uiState.filter,
            onDismiss = { showFilterSheet = false },
            onViewModeChange = { onEvent(PracticeEvent.SelectViewMode(it)) },
            onUpdateFilter = { onEvent(PracticeEvent.UpdateFilter(it)) },
            onReset = { onEvent(PracticeEvent.ResetFilters) }
        )
    }

    previewSelection?.let { selection ->
        val isInRevisit = selection.problem.id in savedRevisitIds
        ProblemPreviewSheet(
            problem = selection.problem,
            contestTitle = selection.contestTitle,
            isInRevisit = isInRevisit,
            onToggleRevisit = { trainingViewModel.toggleBookmarkProblem(selection.problem) },
            onDismiss = { previewSelection = null },
            onOpen = {
                previewSelection = null
                openExternalUrl(context, selection.problem.url, linkOpenMode)
            }
        )
    }
}

@Composable
private fun CategoryFilterChipsRow(
    uiState: PracticeUiState,
    onSelectCf: (com.savagetomato.ice.domain.model.CfCategory) -> Unit,
    onSelectAc: (com.savagetomato.ice.domain.model.AcCategory) -> Unit
) {
    val filter = uiState.filter
    if (filter.platform == Platform.CODEFORCES) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(uiState.cfCategoryOrder, key = { it.name }) { cat ->
                val selected = filter.cfCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCf(cat) },
                    label = { Text(cat.label) },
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
    } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(uiState.acCategoryOrder, key = { it.name }) { cat ->
                val selected = filter.acCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { onSelectAc(cat) },
                    label = { Text(cat.label) },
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

@Composable
private fun PracticeProgressBanner(
    categoryLabel: String,
    solvedCount: Int,
    totalCount: Int
) {
    val targetFraction = if (totalCount > 0) {
        (solvedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val motionConfig = LocalIceMotionConfig.current
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = IceMotion.defaultSpatial(motionConfig),
        label = "practiceCategoryProgress"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$categoryLabel • $solvedCount solved",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$totalCount problems",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { animatedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun EmptyPracticeCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No problems match the current filters. Pull down to sync or adjust filters.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
