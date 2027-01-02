package com.savagetomato.ice.ui.settings

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.ui.theme.IceTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import com.savagetomato.ice.ui.components.SettingsNavRow
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.navigation.IceRoutes
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.navigation.LocalSnackbarHostState
import com.savagetomato.ice.ui.practice.training.PracticeSettingsRoute
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig

@Composable
fun SettingsTabHost(
    navController: NavHostController
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val viewModel: SettingsViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = LocalSnackbarHostState.current
    val motionConfig = LocalIceMotionConfig.current

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.dismissStatus()
    }

    val settingsGraph = remember(navController) {
        runCatching { navController.graph }.getOrElse {
            navController.createGraph(startDestination = IceRoutes.SETTINGS_ROOT) {
                composable(IceRoutes.SETTINGS_ROOT) {
                    SettingsHubContent(
                        onOpenRoute = { route ->
                            navController.navigate(route) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(IceRoutes.SETTINGS_ACCOUNTS) {
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    AccountsSubScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onOpenHandleModal = viewModel::openHandleModal,
                        onModalHandleChange = viewModel::onModalHandleChange,
                        onDismissHandleModal = viewModel::dismissHandleModal,
                        onSaveModalHandle = viewModel::saveModalHandle
                    )
                }
                composable(IceRoutes.SETTINGS_APPEARANCE) {
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    AppearanceSubScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onThemeModeChange = viewModel::setThemeMode,
                        onDynamicColorChange = viewModel::setDynamicColor,
                        onThemePaletteChange = viewModel::setThemePalette,
                        onExpressiveAnimationsChange = viewModel::setExpressiveAnimationsEnabled,
                        onAnimationFeelChange = viewModel::setAnimationFeel,
                        onHapticsChange = viewModel::setHapticsEnabled,
                        onHapticIntensityChange = viewModel::setHapticIntensity,
                        onBlurredNavBarChange = viewModel::setBlurredNavBar
                    )
                }
                composable(IceRoutes.SETTINGS_NOTIFICATIONS) {
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    NotificationsSubScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onReminderLeadTimeChange = viewModel::setReminderLeadTime,
                        onLiveNotificationsChange = viewModel::setLiveNotificationsEnabled,
                        onLiveUpdatesChange = viewModel::setLiveUpdatesEnabled,
                        onEligible24hChange = viewModel::setEligible24hReminderEnabled,
                        onEligible30mChange = viewModel::setEligible30mReminderEnabled,
                        onDailyDigestChange = viewModel::setDailyDigestEnabled,
                        onDailyDigestTimeChange = viewModel::setDailyDigestTime,
                        onContestStartedAlertChange = viewModel::setContestStartedAlertEnabled,
                        onPracticeReminderEnabledChange = viewModel::setPracticeReminderEnabled,
                        onPracticeReminderTimeChange = viewModel::setPracticeReminderTime,
                        onPracticeReminderDaysChange = viewModel::setPracticeReminderDays,
                        onRescheduleNotifications = viewModel::rescheduleNotifications
                    )
                }
                composable(IceRoutes.SETTINGS_PRACTICE_CONTESTS) {
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    PracticeContestsSubScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onRememberPracticeFiltersChange = viewModel::setRememberPracticeFilters,
                        onShowProblemDifficultyByDefaultChange = viewModel::setShowProblemDifficultyByDefault,
                        onLinkOpenModeChange = viewModel::setLinkOpenMode,
                        onTimeFormatPreferenceChange = viewModel::setTimeFormatPreference,
                        onCfCategoryOrderChange = viewModel::setCfCategoryOrder,
                        onAcCategoryOrderChange = viewModel::setAcCategoryOrder,
                        onResetCategoryOrders = viewModel::resetCategoryOrders,
                        onNavigateToPracticeSettings = {
                            navController.navigate(IceRoutes.SETTINGS_PRACTICE_GENERATOR) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(IceRoutes.SETTINGS_PRACTICE_GENERATOR) {
                    PracticeSettingsRoute(
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(IceRoutes.SETTINGS_DATA_SYNC) {
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    DataSyncSubScreen(
                        uiState = state,
                        onBack = { navController.popBackStack() },
                        onSyncModeChange = viewModel::setSyncMode,
                        onAutoSyncFrequencyChange = viewModel::setAutoSyncFrequency,
                        onSyncWifiOnlyChange = viewModel::setSyncWifiOnly,
                        onExportBackup = { uri -> viewModel.exportBackupToUri(appContext.contentResolver, uri) },
                        onImportBackup = { uri -> viewModel.importBackupFromUri(appContext.contentResolver, uri) },
                        onSyncNow = viewModel::syncNow,
                        onClearCache = viewModel::clearCache
                    )
                }
                composable(IceRoutes.SETTINGS_UPDATES) {
                    AppUpdatesSubScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(IceRoutes.SETTINGS_DIAGNOSTICS) {
                    DiagnosticsSubScreen { navController.popBackStack() }
                }
                composable(IceRoutes.SETTINGS_ABOUT) {
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    AboutSubScreen(
                        onBack = { navController.popBackStack() },
                        debugToolsUnlocked = state.debugToolsUnlocked,
                        onUnlockDebugTools = { viewModel.setDebugToolsUnlocked(true) },
                        onOpenDebug = {
                            navController.navigate(IceRoutes.SETTINGS_DEBUG) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(IceRoutes.SETTINGS_DEBUG) {
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    DebugSubScreen(
                        liveUpdatesEnabled = state.liveUpdatesEnabled,
                        debugToolsUnlocked = state.debugToolsUnlocked,
                        onDebugToolsUnlockedChange = viewModel::setDebugToolsUnlocked,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }

    NavHost(
        navController = navController,
        graph = settingsGraph,
        modifier = Modifier.fillMaxSize(),
        enterTransition = {
            fadeIn(IceMotion.defaultEffects(motionConfig)) +
                slideInHorizontally(IceMotion.defaultSpatial(motionConfig)) { it / 5 }
        },
        exitTransition = {
            fadeOut(IceMotion.fastEffects(motionConfig)) +
                slideOutHorizontally(IceMotion.defaultSpatial(motionConfig)) { -it / 5 }
        },
        popEnterTransition = {
            fadeIn(IceMotion.defaultEffects(motionConfig)) +
                slideInHorizontally(IceMotion.defaultSpatial(motionConfig)) { -it / 5 }
        },
        popExitTransition = {
            fadeOut(IceMotion.fastEffects(motionConfig)) +
                slideOutHorizontally(IceMotion.fastEffects(motionConfig)) { it / 5 }
        }
    )
}

@Composable
private fun SettingsHubContent(
    onOpenRoute: (String) -> Unit
) {
    val bottomBarPadding = LocalBottomBarPadding.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomBarPadding + 20.dp
            )
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))
        SettingsSectionHeader(title = "Personalization & Alerts")
        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsNavRow(
                icon = Icons.Outlined.Person,
                title = "Accounts",
                subtitle = "Manage Codeforces & AtCoder handles",
                shape = groupedCardShape(index = 0, count = 3),
                onClick = { onOpenRoute(IceRoutes.SETTINGS_ACCOUNTS) }
            )
            SettingsNavRow(
                icon = Icons.Outlined.Palette,
                title = "Appearance",
                subtitle = "Theme palette, dark mode, blur & haptics",
                shape = groupedCardShape(index = 1, count = 3),
                onClick = { onOpenRoute(IceRoutes.SETTINGS_APPEARANCE) }
            )
            SettingsNavRow(
                icon = Icons.Outlined.Notifications,
                title = "Notifications",
                subtitle = "Eligible alerts, daily digest & live countdown",
                shape = groupedCardShape(index = 2, count = 3),
                onClick = { onOpenRoute(IceRoutes.SETTINGS_NOTIFICATIONS) }
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
        SettingsSectionHeader(title = "Behavior & Data")
        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsNavRow(
                icon = Icons.Outlined.Tune,
                title = "Practice & Contests",
                subtitle = "Filters, category order, browser & display",
                shape = groupedCardShape(index = 0, count = 2),
                onClick = { onOpenRoute(IceRoutes.SETTINGS_PRACTICE_CONTESTS) }
            )
            SettingsNavRow(
                icon = Icons.Outlined.Storage,
                title = "Data & Sync",
                subtitle = "Auto-sync schedule, backup & cache",
                shape = groupedCardShape(index = 1, count = 2),
                onClick = { onOpenRoute(IceRoutes.SETTINGS_DATA_SYNC) }
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
        SettingsSectionHeader(title = "Application")
        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsNavRow(Icons.Outlined.SystemUpdate, "App updates",
                if (com.savagetomato.ice.BuildConfig.FLAVOR == "fdroid") "Managed by F-Droid" else "Release channel & downloads",
                groupedCardShape(0, 3), { onOpenRoute(IceRoutes.SETTINGS_UPDATES) })
            SettingsNavRow(Icons.Outlined.BugReport, "Diagnostics", "Local crash reports & bug reporting",
                groupedCardShape(1, 3), { onOpenRoute(IceRoutes.SETTINGS_DIAGNOSTICS) })
            SettingsNavRow(
                icon = Icons.Outlined.Info,
                title = "About ice",
                subtitle = "Version, source code, license & credits",
                shape = groupedCardShape(index = 2, count = 3),
                onClick = { onOpenRoute(IceRoutes.SETTINGS_ABOUT) }
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 820)
@Composable
private fun SettingsScreenPreview() {
    IceTheme(themeMode = ThemeMode.DARK) {
        SettingsHubContent(
            onOpenRoute = {}
        )
    }
}
