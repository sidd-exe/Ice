package com.savagetomato.ice.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.createGraph
import androidx.navigation.navArgument
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.TimeFormatPreference
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.LocalTimeFormatPreference
import com.savagetomato.ice.ui.haptics.IceHaptics
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

val LocalBottomBarPadding = compositionLocalOf { 0.dp }
val LocalHapticsEnabled = compositionLocalOf { true }
val LocalSnackbarHostState = compositionLocalOf<SnackbarHostState> {
    error("LocalSnackbarHostState not provided")
}

@Composable
fun rememberPlatformCardSharedModifier(
    @Suppress("UNUSED_PARAMETER") platform: Platform
): Modifier = Modifier

enum class IceDestination(
    val rootRoute: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    Dashboard(
        rootRoute = IceRoutes.DASHBOARD_ROOT,
        label = "Dashboard",
        icon = Icons.Outlined.Dashboard,
        selectedIcon = Icons.Filled.Dashboard
    ),
    Practice(
        rootRoute = IceRoutes.PRACTICE_ROOT,
        label = "Practice",
        icon = Icons.Outlined.Code,
        selectedIcon = Icons.Filled.Code
    ),
    Contests(
        rootRoute = IceRoutes.CONTESTS_ROOT,
        label = "Contests",
        icon = Icons.Outlined.EmojiEvents,
        selectedIcon = Icons.Filled.EmojiEvents
    ),
    Settings(
        rootRoute = IceRoutes.SETTINGS_ROOT,
        label = "Settings",
        icon = Icons.Outlined.Settings,
        selectedIcon = Icons.Filled.Settings
    );
}

@Composable
fun IceAppShell(
    blurredNavBar: Boolean = true,
    hapticsEnabled: Boolean = true,
    linkOpenMode: LinkOpenMode = LinkOpenMode.IN_APP_TAB,
    timeFormatPreference: TimeFormatPreference = TimeFormatPreference.SYSTEM,
    deepLinkDestination: IceDestination? = null,
    onDeepLinkConsumed: () -> Unit = {},
    dashboardRootContent: @Composable (
        onNavigateToTab: (IceDestination) -> Unit,
        onOpenPlatformInsights: (Platform) -> Unit
    ) -> Unit,
    platformInsightsContent: @Composable (platform: Platform, onBack: () -> Unit) -> Unit,
    practiceTabContent: @Composable (NavHostController) -> Unit,
    contestsRootContent: @Composable () -> Unit,
    settingsTabContent: @Composable (NavHostController) -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(IceDestination.Dashboard) }
    val dashboardNavController = rememberNavController()
    val practiceNavController = rememberNavController()
    val contestsNavController = rememberNavController()
    val settingsNavController = rememberNavController()
    val saveableStateHolder = rememberSaveableStateHolder()

    val hazeState = remember { HazeState() }
    val haptic = LocalHapticFeedback.current
    val iceHaptics = LocalIceHaptics.current
    val motionConfig = LocalIceMotionConfig.current
    val currentMotionConfig by rememberUpdatedState(motionConfig)
    val snackbarHostState = remember { SnackbarHostState() }
    val density = LocalDensity.current
    var navBarHeightPx by remember { mutableIntStateOf(0) }
    val showBottomBar = true

    val latestDashboardRoot by rememberUpdatedState(dashboardRootContent)
    val latestPlatformInsights by rememberUpdatedState(platformInsightsContent)
    val latestPracticeTab by rememberUpdatedState(practiceTabContent)
    val latestContestsRoot by rememberUpdatedState(contestsRootContent)
    val latestSettingsTab by rememberUpdatedState(settingsTabContent)

    val activeTabNavController = when (selectedTab) {
        IceDestination.Dashboard -> dashboardNavController
        IceDestination.Practice -> practiceNavController
        IceDestination.Contests -> contestsNavController
        IceDestination.Settings -> settingsNavController
    }
    val activeBackStackEntry by activeTabNavController.currentBackStackEntryAsState()
    val canPopActiveTab = activeBackStackEntry != null &&
        activeTabNavController.previousBackStackEntry != null

    LaunchedEffect(selectedTab) {
        dashboardNavController.enableOnBackPressed(selectedTab == IceDestination.Dashboard)
        practiceNavController.enableOnBackPressed(selectedTab == IceDestination.Practice)
        contestsNavController.enableOnBackPressed(selectedTab == IceDestination.Contests)
        settingsNavController.enableOnBackPressed(selectedTab == IceDestination.Settings)
    }

    BackHandler(enabled = !canPopActiveTab && selectedTab != IceDestination.Dashboard) {
        selectedTab = IceDestination.Dashboard
    }

    val navigateToDestination: (IceDestination) -> Unit = { destination ->
        if (destination == selectedTab) {
            val controller = when (destination) {
                IceDestination.Dashboard -> dashboardNavController
                IceDestination.Practice -> practiceNavController
                IceDestination.Contests -> contestsNavController
                IceDestination.Settings -> settingsNavController
            }
            controller.popBackStack(destination.rootRoute, inclusive = false)
        } else {
            selectedTab = destination
        }
    }

    LaunchedEffect(deepLinkDestination) {
        if (deepLinkDestination != null) {
            selectedTab = deepLinkDestination
            val controller = when (deepLinkDestination) {
                IceDestination.Dashboard -> dashboardNavController
                IceDestination.Practice -> practiceNavController
                IceDestination.Contests -> contestsNavController
                IceDestination.Settings -> settingsNavController
            }
            controller.popBackStack(deepLinkDestination.rootRoute, inclusive = false)
            onDeepLinkConsumed()
        }
    }

    val dashboardGraph = remember(dashboardNavController) {
        dashboardNavController.createGraph(startDestination = IceRoutes.DASHBOARD_ROOT) {
            composable(IceRoutes.DASHBOARD_ROOT) {
                latestDashboardRoot(
                    { destination -> navigateToDestination(destination) },
                    { platform ->
                        dashboardNavController.navigate(IceRoutes.platformInsights(platform)) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(
                route = IceRoutes.PLATFORM_INSIGHTS,
                arguments = listOf(navArgument("platform") { type = NavType.StringType })
            ) { backStackEntry ->
                val platformName = backStackEntry.arguments?.getString("platform")
                val platform = Platform.entries.firstOrNull { it.name == platformName }
                    ?: Platform.CODEFORCES
                latestPlatformInsights(platform) {
                    dashboardNavController.popBackStack()
                }
            }
        }
    }

    val contestsGraph = remember(contestsNavController) {
        contestsNavController.createGraph(startDestination = IceRoutes.CONTESTS_ROOT) {
            composable(IceRoutes.CONTESTS_ROOT) {
                latestContestsRoot()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showBottomBar) {
                    val navBarModifier = if (blurredNavBar) {
                        Modifier
                            .onSizeChanged { navBarHeightPx = it.height }
                            .hazeEffect(
                                state = hazeState,
                                style = HazeDefaults.style(
                                    backgroundColor = MaterialTheme.colorScheme.surfaceContainer,
                                    blurRadius = 24.dp
                                )
                            )
                    } else {
                        Modifier.onSizeChanged { navBarHeightPx = it.height }
                    }
                    NavigationBar(
                        modifier = navBarModifier,
                        containerColor = if (blurredNavBar) {
                            Color.Transparent
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        IceDestination.entries.forEach { destination ->
                            val selected = selectedTab == destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (hapticsEnabled) {
                                        if (iceHaptics !== IceHaptics.NoOp) {
                                            iceHaptics.click()
                                        } else {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    navigateToDestination(destination)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.icon,
                                        contentDescription = destination.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = destination.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val bottomOverlayPadding = if (blurredNavBar) innerPadding.calculateBottomPadding() else 0.dp
            val contentModifier = if (blurredNavBar) {
                Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
                    .hazeSource(state = hazeState)
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            }
            CompositionLocalProvider(
                LocalBottomBarPadding provides bottomOverlayPadding,
                LocalHapticsEnabled provides hapticsEnabled,
                LocalLinkOpenMode provides linkOpenMode,
                LocalTimeFormatPreference provides timeFormatPreference,
                LocalSnackbarHostState provides snackbarHostState
            ) {
                Box(modifier = contentModifier) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            (fadeIn(animationSpec = IceMotion.fastEffects(motionConfig)) +
                                slideInHorizontally(animationSpec = IceMotion.defaultEffects(motionConfig)) { fullWidth ->
                                    direction * (fullWidth / 12)
                                }) togetherWith
                                (fadeOut(animationSpec = IceMotion.fastEffects(motionConfig)) +
                                    slideOutHorizontally(animationSpec = IceMotion.fastEffects(motionConfig)) { fullWidth ->
                                        -direction * (fullWidth / 12)
                                    })
                        },
                        label = "perTabSwitch",
                        modifier = Modifier.fillMaxSize()
                    ) { tab ->
                        saveableStateHolder.SaveableStateProvider(key = tab.name) {
                            when (tab) {
                                IceDestination.Dashboard -> {
                                    NavHost(
                                        navController = dashboardNavController,
                                        graph = dashboardGraph,
                                        modifier = Modifier.fillMaxSize(),
                                        enterTransition = {
                                            fadeIn(IceMotion.defaultEffects(currentMotionConfig)) +
                                                slideInHorizontally(IceMotion.defaultSpatial(currentMotionConfig)) { it / 6 }
                                        },
                                        exitTransition = {
                                            fadeOut(IceMotion.fastEffects(currentMotionConfig)) +
                                                slideOutHorizontally(IceMotion.fastEffects(currentMotionConfig)) { -it / 8 }
                                        },
                                        popEnterTransition = {
                                            fadeIn(IceMotion.defaultEffects(currentMotionConfig)) +
                                                slideInHorizontally(IceMotion.defaultSpatial(currentMotionConfig)) { -it / 6 }
                                        },
                                        popExitTransition = {
                                            fadeOut(IceMotion.fastEffects(currentMotionConfig)) +
                                                slideOutHorizontally(IceMotion.fastEffects(currentMotionConfig)) { it / 6 }
                                        }
                                    )
                                }

                                IceDestination.Practice -> {
                                    latestPracticeTab(practiceNavController)
                                }

                                IceDestination.Contests -> {
                                    NavHost(
                                        navController = contestsNavController,
                                        graph = contestsGraph,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                IceDestination.Settings -> {
                                    latestSettingsTab(settingsNavController)
                                }
                            }
                        }
                    }
                }
            }
        }

        val navBarHeightDp = with(density) { navBarHeightPx.toDp() }
        val systemNavBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val imeBottomDp = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val isPracticeRootVisible = selectedTab == IceDestination.Practice &&
            activeBackStackEntry?.destination?.route == IceRoutes.PRACTICE_ROOT
        val fabClearance = if (showBottomBar && isPracticeRootVisible) 16.dp else 0.dp
        val baseBottomOffset = if (showBottomBar) {
            val effectiveNavBarHeight = if (navBarHeightDp > 0.dp) {
                navBarHeightDp
            } else {
                80.dp + systemNavBottomDp
            }
            effectiveNavBarHeight + 12.dp + fabClearance
        } else {
            systemNavBottomDp + 12.dp
        }
        val snackbarBottomPadding = maxOf(baseBottomOffset, imeBottomDp + 12.dp)

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = snackbarBottomPadding)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(20.dp),
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                actionColor = MaterialTheme.colorScheme.inversePrimary,
                dismissActionContentColor = MaterialTheme.colorScheme.inverseOnSurface
            )
        }
    }
}
