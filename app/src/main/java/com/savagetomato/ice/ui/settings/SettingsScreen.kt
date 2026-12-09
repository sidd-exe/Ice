package com.savagetomato.ice.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Reorder
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savagetomato.ice.IceApplication
import com.savagetomato.ice.data.preferences.AnimationFeel
import com.savagetomato.ice.data.preferences.HapticIntensity
import com.savagetomato.ice.data.repository.IceRepository
import com.savagetomato.ice.domain.model.AcCategory
import com.savagetomato.ice.domain.model.AutoSyncFrequency
import com.savagetomato.ice.domain.model.CfCategory
import com.savagetomato.ice.domain.model.LinkOpenMode
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.domain.model.ReminderLeadTime
import com.savagetomato.ice.domain.model.SyncMode
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.domain.model.ThemePalette
import com.savagetomato.ice.domain.model.TimeFormatPreference
import com.savagetomato.ice.notification.ContestNotificationScheduler
import com.savagetomato.ice.notification.IceNotificationManager
import com.savagetomato.ice.notification.LiveContestService
import com.savagetomato.ice.notifications.AutoSyncScheduler
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.ExpressivePagerIndicator
import com.savagetomato.ice.ui.components.ExpressiveSwitch
import com.savagetomato.ice.ui.components.IceModalBottomSheet
import com.savagetomato.ice.ui.components.LocalTimeFormatPreference
import com.savagetomato.ice.ui.components.SettingsNavRow
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.SettingsToggleRow
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.formatClockTime
import com.savagetomato.ice.ui.components.formatDetailedSyncTimestamp
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.components.resolveIs24Hour
import com.savagetomato.ice.di.AppContainer
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.IceRoutes
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.navigation.LocalSnackbarHostState
import com.savagetomato.ice.ui.practice.training.PracticeSettingsRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.IcePalettes
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.PaletteSpec
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsTabHost(
    navController: NavHostController,
    container: AppContainer,
    repository: IceRepository
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val settingsDataStore = container.settingsDataStore
    val notificationScheduler = remember(appContext) {
        ContestNotificationScheduler(appContext)
    }
    val autoSyncScheduler = remember(appContext) {
        AutoSyncScheduler(appContext)
    }
    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            repository = repository,
            notificationScheduler = notificationScheduler,
            autoSyncScheduler = autoSyncScheduler,
            settingsDataStore = settingsDataStore
        )
    )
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
                        isTransitionRunning = false,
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
                        container = container,
                        repository = repository,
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
                composable(IceRoutes.SETTINGS_ABOUT) {
                    AboutSubScreen(
                        onBack = { navController.popBackStack() },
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
            SettingsNavRow(
                icon = Icons.Outlined.Info,
                title = "About ice",
                subtitle = "Version, source code, license & credits",
                shape = groupedCardShape(index = 0, count = 1),
                onClick = { onOpenRoute(IceRoutes.SETTINGS_ABOUT) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountsSubScreen(
    uiState: SettingsUiState,
    isTransitionRunning: Boolean,
    onBack: () -> Unit,
    onOpenHandleModal: (Platform) -> Unit,
    onModalHandleChange: (String) -> Unit,
    onDismissHandleModal: () -> Unit,
    onSaveModalHandle: () -> Unit
) {
    val bottomBarPadding = LocalBottomBarPadding.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showHandleDialogPlatform by remember { mutableStateOf<Platform?>(null) }

    LaunchedEffect(uiState.editingPlatform) {
        if (uiState.editingPlatform == null) {
            showHandleDialogPlatform = null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            showHandleDialogPlatform = null
            onDismissHandleModal()
        }
    }

    val openPlatformModalGuarded: (Platform) -> Unit = { platform ->
        if (
            !isTransitionRunning &&
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        ) {
            showHandleDialogPlatform = platform
            onOpenHandleModal(platform)
        }
    }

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
        SubScreenTopBar(title = "Accounts", onBack = onBack)

        Spacer(modifier = Modifier.height(2.dp))
        SettingsSectionHeader(title = "Connected Profiles")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsNavRow(
                icon = Icons.Outlined.Person,
                title = "Codeforces",
                subtitle = uiState.savedCfHandle.ifBlank { "Not set" },
                shape = groupedCardShape(index = 0, count = 2),
                onClick = { openPlatformModalGuarded(Platform.CODEFORCES) }
            )
            SettingsNavRow(
                icon = Icons.Outlined.Badge,
                title = "AtCoder",
                subtitle = uiState.savedAcHandle.ifBlank { "Not set" },
                shape = groupedCardShape(index = 1, count = 2),
                onClick = { openPlatformModalGuarded(Platform.ATCODER) }
            )
        }
    }

    val editingPlatform = showHandleDialogPlatform
    if (editingPlatform != null && uiState.editingPlatform == editingPlatform) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        val platformName = if (editingPlatform == Platform.CODEFORCES) "Codeforces" else "AtCoder"
        val placeholder = if (editingPlatform == Platform.CODEFORCES) "e.g. tourist" else "e.g. rng_58"

        val closeSheetCleanly: () -> Unit = {
            showHandleDialogPlatform = null
            scope.launch {
                runCatching { sheetState.hide() }
            }.invokeOnCompletion {
                onDismissHandleModal()
            }
        }

        IceModalBottomSheet(
            onDismissRequest = closeSheetCleanly,
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "$platformName Handle",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = uiState.modalHandleInput,
                    onValueChange = onModalHandleChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !uiState.isSavingHandles,
                    label = { Text("$platformName Handle") },
                    placeholder = { Text(placeholder) },
                    isError = uiState.modalError != null,
                    supportingText = uiState.modalError?.let { errorText ->
                        { Text(errorText) }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (editingPlatform == Platform.CODEFORCES) {
                                Icons.Outlined.Person
                            } else {
                                Icons.Outlined.Badge
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    shape = RoundedCornerShape(16.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = closeSheetCleanly,
                        modifier = Modifier.weight(1f),
                        shape = CircleShape
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = onSaveModalHandle,
                        enabled = !uiState.isSavingHandles,
                        modifier = Modifier.weight(1.4f),
                        shape = CircleShape,
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        if (uiState.isSavingHandles) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Validating...")
                        } else {
                            Text("Save & Sync")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceSubScreen(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onThemePaletteChange: (ThemePalette) -> Unit,
    onExpressiveAnimationsChange: (Boolean) -> Unit,
    onAnimationFeelChange: (AnimationFeel) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onHapticIntensityChange: (HapticIntensity) -> Unit,
    onBlurredNavBarChange: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val iceHaptics = LocalIceHaptics.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val pages = remember { IcePalettes.chunked(3) }
    val pagerState = rememberPagerState(pageCount = { pages.size })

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
        SubScreenTopBar(title = "Appearance", onBack = onBack)

        SettingsSectionHeader(title = "Theme & Colors")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = 0, count = 2),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Color Palette",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (uiState.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Text(
                                text = "Dynamic active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth()
                    ) { pageIndex ->
                        val chunk = pages[pageIndex]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            chunk.forEach { spec ->
                                val isSelected = spec.palette == uiState.themePalette &&
                                    !(uiState.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                                CircularPaletteSwatch(
                                    spec = spec,
                                    selected = isSelected,
                                    onClick = {
                                        if (uiState.hapticsEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onDynamicColorChange(false)
                                        onThemePaletteChange(spec.palette)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    ExpressivePagerIndicator(
                        pageCount = pages.size,
                        currentPage = pagerState.currentPage,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            SettingsToggleRow(
                title = "Dynamic colors",
                subtitle = "Match your Android wallpaper palette",
                checked = uiState.dynamicColor,
                onCheckedChange = onDynamicColorChange,
                shape = groupedCardShape(index = 1, count = 2)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        SettingsSectionHeader(title = "Display")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = 0, count = 2),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Dark theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ConnectedButtonGroup(
                        options = listOf(
                            ThemeMode.SYSTEM to "System",
                            ThemeMode.LIGHT to "Light",
                            ThemeMode.DARK to "Dark"
                        ),
                        selected = uiState.themeMode,
                        onSelect = onThemeModeChange
                    )
                }
            }

            SettingsToggleRow(
                title = "Blurred Navigation Bar",
                subtitle = "Frosted glass effect behind bottom bar",
                checked = uiState.blurredNavBar,
                onCheckedChange = onBlurredNavBarChange,
                shape = groupedCardShape(index = 1, count = 2)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        SettingsSectionHeader(title = "Motion & Feedback")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsToggleRow(
                title = "Expressive Animations",
                subtitle = "Spring physics and fluid shared-element motion",
                checked = uiState.expressiveAnimationsEnabled,
                onCheckedChange = onExpressiveAnimationsChange,
                shape = groupedCardShape(index = 0, count = 4)
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = 1, count = 4),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Animation Feel",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ConnectedButtonGroup(
                        options = AnimationFeel.entries.map { it to it.label },
                        selected = uiState.animationFeel,
                        onSelect = onAnimationFeelChange
                    )
                }
            }

            SettingsToggleRow(
                title = "Haptic Feedback",
                subtitle = "Tactile feedback on interactions",
                checked = uiState.hapticsEnabled,
                onCheckedChange = onHapticsChange,
                shape = groupedCardShape(index = 2, count = 4)
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = 3, count = 4),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Haptic Intensity",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ConnectedButtonGroup(
                        options = HapticIntensity.entries.map { it to it.label },
                        selected = uiState.hapticIntensity,
                        onSelect = { intensity ->
                            onHapticIntensityChange(intensity)
                            iceHaptics.click()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PracticeContestsSubScreen(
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Move up",
                        tint = if (canMoveUp) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outlineVariant
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(34.dp)) {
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

@Composable
private fun CircularPaletteSwatch(
    spec: PaletteSpec,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (selected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = spec.swatchPrimary,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true
                    )
                    drawArc(
                        color = spec.swatchSecondary,
                        startAngle = 90f,
                        sweepAngle = 90f,
                        useCenter = true
                    )
                    drawArc(
                        color = spec.swatchTertiary,
                        startAngle = 0f,
                        sweepAngle = 90f,
                        useCenter = true
                    )
                }
                if (selected) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = spec.palette.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationsSubScreen(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onReminderLeadTimeChange: (ReminderLeadTime) -> Unit,
    onLiveNotificationsChange: (Boolean) -> Unit,
    onLiveUpdatesChange: (Boolean) -> Unit,
    onEligible24hChange: (Boolean) -> Unit,
    onEligible30mChange: (Boolean) -> Unit,
    onDailyDigestChange: (Boolean) -> Unit,
    onDailyDigestTimeChange: (Int, Int) -> Unit,
    onContestStartedAlertChange: (Boolean) -> Unit,
    onPracticeReminderEnabledChange: (Boolean) -> Unit,
    onPracticeReminderTimeChange: (Int, Int) -> Unit,
    onPracticeReminderDaysChange: (Set<Int>) -> Unit,
    onRescheduleNotifications: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val timeFormatPref = LocalTimeFormatPreference.current
    val notifManager = remember(context) { IceNotificationManager(context) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    var canPostPromoted by remember {
        mutableStateOf(notifManager.canPostPromotedNotifications())
    }

    DisposableEffect(lifecycleOwner, notifManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
                canPostPromoted = notifManager.canPostPromotedNotifications()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            onRescheduleNotifications()
        }
    }

    var showDigestTimeDialog by remember { mutableStateOf(false) }
    var showPracticeReminderTimeDialog by remember { mutableStateOf(false) }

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
        SubScreenTopBar(title = "Notifications", onBack = onBack)

        AnimatedVisibility(
            visible = !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Notifications Disabled",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "Grant permission so reminders, daily digests, and live countdowns can appear.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text("Enable")
                    }
                }
            }
        }

        SettingsSectionHeader(title = "Contest Discovery")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsToggleRow(
                title = "24-Hour Reminder",
                subtitle = "Alert 24 hours before eligible Codeforces or AtCoder contests",
                checked = uiState.eligible24hReminderEnabled,
                onCheckedChange = onEligible24hChange,
                shape = groupedCardShape(index = 0, count = 4)
            )

            SettingsToggleRow(
                title = "30-Minute Reminder",
                subtitle = "Urgent alert 30 minutes before eligible contests start",
                checked = uiState.eligible30mReminderEnabled,
                onCheckedChange = onEligible30mChange,
                shape = groupedCardShape(index = 1, count = 4)
            )

            SettingsToggleRow(
                title = "Daily Contest Digest",
                subtitle = "Morning summary of today's eligible contests",
                checked = uiState.dailyDigestEnabled,
                onCheckedChange = onDailyDigestChange,
                shape = groupedCardShape(index = 2, count = 4)
            )

            val formattedDigestTime = remember(
                uiState.dailyDigestHour,
                uiState.dailyDigestMinute,
                timeFormatPref
            ) {
                formatClockTime(
                    context = context,
                    hour24 = uiState.dailyDigestHour,
                    minute = uiState.dailyDigestMinute,
                    preference = timeFormatPref
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(groupedCardShape(index = 3, count = 4))
                    .clickable(enabled = uiState.dailyDigestEnabled) {
                        if (uiState.hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        showDigestTimeDialog = true
                    },
                shape = groupedCardShape(index = 3, count = 4),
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
                            text = "Daily Digest Time",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.dailyDigestEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            }
                        )
                        Text(
                            text = "Tap to choose when the morning digest is sent",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.dailyDigestEnabled) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (uiState.dailyDigestEnabled) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        Text(
                            text = formattedDigestTime,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (uiState.dailyDigestEnabled) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        SettingsSectionHeader(title = "Belled Contests & Live Countdown")

        val showPromotionPermissionRow = Build.VERSION.SDK_INT >= 36 && !canPostPromoted
        val belledGroupCount = if (showPromotionPermissionRow) 5 else 4
        var belledItemIdx = 0

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsToggleRow(
                title = "Live Contest Notification",
                subtitle = "Pinned live countdown bar before belled contests start",
                checked = uiState.liveNotificationsEnabled,
                onCheckedChange = onLiveNotificationsChange,
                shape = groupedCardShape(index = belledItemIdx++, count = belledGroupCount)
            )

            SettingsToggleRow(
                title = "Promoted Live Updates (Now Bar / Status Chip)",
                subtitle = "Show live contest countdown in the status bar chip & Samsung Now Bar (Android 16+)",
                checked = uiState.liveUpdatesEnabled,
                onCheckedChange = onLiveUpdatesChange,
                shape = groupedCardShape(index = belledItemIdx++, count = belledGroupCount)
            )

            if (showPromotionPermissionRow) {
                val promoShape = groupedCardShape(index = belledItemIdx++, count = belledGroupCount)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(promoShape)
                        .clickable {
                            if (uiState.hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                    shape = promoShape,
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Allow Live Updates in System Settings",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Grant promoted notification access for status bar chips & Now Bar",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.error
                        ) {
                            Text(
                                text = "Allow",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = belledItemIdx++, count = belledGroupCount),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Live Countdown Lead Time",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "How early the live countdown starts before a belled contest",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ConnectedButtonGroup(
                        options = ReminderLeadTime.entries.map { lead ->
                            val shortLabel = when (lead) {
                                ReminderLeadTime.FIFTEEN_MIN -> "15m"
                                ReminderLeadTime.THIRTY_MIN -> "30m"
                                ReminderLeadTime.ONE_HOUR -> "1h"
                                ReminderLeadTime.THREE_HOURS -> "3h"
                            }
                            lead to shortLabel
                        },
                        selected = uiState.reminderLeadTime,
                        onSelect = onReminderLeadTimeChange
                    )
                }
            }

            SettingsToggleRow(
                title = "Contest Started Alert",
                subtitle = "High-priority notification when a belled contest begins",
                checked = uiState.contestStartedAlertEnabled,
                onCheckedChange = onContestStartedAlertChange,
                shape = groupedCardShape(index = belledItemIdx, count = belledGroupCount)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        SettingsSectionHeader(title = "Practice Reminders")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsToggleRow(
                title = "Daily Practice Reminder",
                subtitle = "Nudge when today's daily Practice queue isn't finished yet",
                checked = uiState.practiceReminderEnabled,
                onCheckedChange = onPracticeReminderEnabledChange,
                shape = groupedCardShape(index = 0, count = 3)
            )

            val formattedPracticeTime = remember(
                uiState.practiceReminderHour,
                uiState.practiceReminderMinute,
                timeFormatPref
            ) {
                formatClockTime(
                    context = context,
                    hour24 = uiState.practiceReminderHour,
                    minute = uiState.practiceReminderMinute,
                    preference = timeFormatPref
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(groupedCardShape(index = 1, count = 3))
                    .clickable(enabled = uiState.practiceReminderEnabled) {
                        if (uiState.hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        showPracticeReminderTimeDialog = true
                    },
                shape = groupedCardShape(index = 1, count = 3),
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
                            text = "Reminder Time",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.practiceReminderEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            }
                        )
                        Text(
                            text = "Smart-skips automatically if today's goal is already complete",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.practiceReminderEnabled) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (uiState.practiceReminderEnabled) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        Text(
                            text = formattedPracticeTime,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (uiState.practiceReminderEnabled) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = 2, count = 3),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Active Days",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (uiState.practiceReminderEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val dayLabels = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
                        dayLabels.forEach { (isoDay, label) ->
                            val selected = isoDay in uiState.practiceReminderDays
                            Surface(
                                onClick = {
                                    if (!uiState.practiceReminderEnabled) return@Surface
                                    if (uiState.hapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    val next = if (selected && uiState.practiceReminderDays.size > 1) {
                                        uiState.practiceReminderDays - isoDay
                                    } else {
                                        uiState.practiceReminderDays + isoDay
                                    }
                                    onPracticeReminderDaysChange(next)
                                },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                color = when {
                                    !uiState.practiceReminderEnabled -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    selected -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = when {
                                            !uiState.practiceReminderEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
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

    if (showPracticeReminderTimeDialog) {
        val practiceTimePickerState = rememberTimePickerState(
            initialHour = uiState.practiceReminderHour.coerceIn(0, 23),
            initialMinute = uiState.practiceReminderMinute.coerceIn(0, 59),
            is24Hour = resolveIs24Hour(context, timeFormatPref)
        )
        AlertDialog(
            onDismissRequest = { showPracticeReminderTimeDialog = false },
            title = { Text("Practice Reminder Time") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = practiceTimePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPracticeReminderTimeDialog = false
                        onPracticeReminderTimeChange(practiceTimePickerState.hour, practiceTimePickerState.minute)
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPracticeReminderTimeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDigestTimeDialog) {
        val timePickerState = rememberTimePickerState(
            initialHour = uiState.dailyDigestHour.coerceIn(0, 23),
            initialMinute = uiState.dailyDigestMinute.coerceIn(0, 59),
            is24Hour = resolveIs24Hour(context, timeFormatPref)
        )
        AlertDialog(
            onDismissRequest = { showDigestTimeDialog = false },
            title = { Text("Daily Digest Time") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDigestTimeDialog = false
                        onDailyDigestTimeChange(timePickerState.hour, timePickerState.minute)
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDigestTimeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DataSyncSubScreen(
    uiState: SettingsUiState,
    onBack: () -> Unit,
    onSyncModeChange: (SyncMode) -> Unit,
    onAutoSyncFrequencyChange: (AutoSyncFrequency) -> Unit,
    onSyncWifiOnlyChange: (Boolean) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onSyncNow: () -> Unit,
    onClearCache: () -> Unit
) {
    val context = LocalContext.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val timeFormatPref = LocalTimeFormatPreference.current

    var showClearCacheDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackup(uri)
        }
    }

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
        SubScreenTopBar(title = "Data & Sync", onBack = onBack)

        SettingsSectionHeader(title = "Sync")

        val syncGroupCount = if (uiState.syncMode == SyncMode.AUTO) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = 0, count = syncGroupCount),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Sync Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ConnectedButtonGroup(
                        options = SyncMode.entries.map { it to it.label },
                        selected = uiState.syncMode,
                        onSelect = onSyncModeChange
                    )
                }
            }

            if (uiState.syncMode == SyncMode.AUTO) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = groupedCardShape(index = 1, count = syncGroupCount),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Auto-Sync Frequency",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ConnectedButtonGroup(
                            options = AutoSyncFrequency.entries.map { it to it.label },
                            selected = uiState.autoSyncFrequency,
                            onSelect = onAutoSyncFrequencyChange,
                            showCheckIcon = false
                        )
                    }
                }
            }

            SettingsToggleRow(
                title = "Sync on Wi-Fi Only",
                subtitle = "Run scheduled background sync only on unmetered Wi-Fi",
                checked = uiState.syncWifiOnly,
                onCheckedChange = onSyncWifiOnlyChange,
                shape = groupedCardShape(index = syncGroupCount - 1, count = syncGroupCount)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        SettingsSectionHeader(title = "Backup & Restore")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsNavRow(
                icon = Icons.Outlined.UploadFile,
                title = "Export Settings (JSON)",
                subtitle = "Save handles, theme, category order & alerts",
                shape = groupedCardShape(index = 0, count = 2),
                onClick = { exportLauncher.launch("ice-settings-backup.json") }
            )
            SettingsNavRow(
                icon = Icons.Outlined.Download,
                title = "Import Settings (JSON)",
                subtitle = "Restore preferences from a JSON backup file",
                shape = groupedCardShape(index = 1, count = 2),
                onClick = {
                    importLauncher.launch(
                        arrayOf("application/json", "text/plain", "application/octet-stream")
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        SettingsSectionHeader(title = "Storage")

        val lastSyncedLabel = remember(uiState.lastSyncedMillis, timeFormatPref) {
            formatDetailedSyncTimestamp(context, uiState.lastSyncedMillis, timeFormatPref)
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = 0, count = 2),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudSync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Sync Now",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lastSyncedLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onSyncNow,
                        enabled = !uiState.isSyncing && !uiState.isSavingHandles,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        if (uiState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Syncing")
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync")
                        }
                    }
                }
            }

            SettingsNavRow(
                icon = Icons.Outlined.DeleteOutline,
                title = "Clear Local Cache",
                subtitle = "Remove cached contests, problems & stats",
                shape = groupedCardShape(index = 1, count = 2),
                onClick = {
                    if (!uiState.isSyncing && !uiState.isSavingHandles) {
                        showClearCacheDialog = true
                    }
                }
            )
        }
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text("Clear Local Cache?") },
            text = {
                Text(
                    "This removes locally cached profiles, submissions, problem catalogs, and contest schedules. Your handles and preferences are kept."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearCacheDialog = false
                        onClearCache()
                    }
                ) {
                    Text("Clear Cache")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DebugSubScreen(
    liveUpdatesEnabled: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val snackbarHostState = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    var isTestNotificationActive by rememberSaveable { mutableStateOf(false) }
    var totalSeconds by rememberSaveable { mutableStateOf(120) }
    var elapsedSeconds by rememberSaveable { mutableStateOf(30) }

    fun showDebugSnackbar(message: String) {
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    fun formatMmSs(sec: Int): String {
        val m = sec / 60
        val s = sec % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun launchTestLiveNotification() {
        val safeTotal = totalSeconds.coerceAtLeast(10)
        val safeElapsed = elapsedSeconds.coerceIn(0, safeTotal - 5)
        val nowMillis = System.currentTimeMillis()
        val remainingSec = (safeTotal - safeElapsed).toLong()
        val startMillis = nowMillis + (remainingSec * 1000L)
        val alertStartMillis = nowMillis - (safeElapsed * 1000L)

        val intent = Intent(context, LiveContestService::class.java).apply {
            action = LiveContestService.ACTION_START
            putExtra(LiveContestService.EXTRA_CONTEST_ID, DEBUG_TEST_CONTEST_ID)
            putExtra(LiveContestService.EXTRA_CONTEST_NAME, "Ice Test Round (Simulated)")
            putExtra(LiveContestService.EXTRA_PLATFORM_NAME, "Codeforces")
            putExtra(LiveContestService.EXTRA_START_TIME_SECONDS, startMillis / 1000L)
            putExtra(LiveContestService.EXTRA_START_TIME_MILLIS, startMillis)
            putExtra(LiveContestService.EXTRA_ALERT_START_MILLIS, alertStartMillis)
            putExtra(LiveContestService.EXTRA_REGISTER_URL, "https://codeforces.com/contests")
            putExtra(LiveContestService.EXTRA_CONTEST_PAGE_URL, "https://codeforces.com/contests")
            putExtra(LiveContestService.EXTRA_IS_DEBUG_TEST, true)
            putExtra(LiveContestService.EXTRA_LIVE_UPDATES_ENABLED, liveUpdatesEnabled)
        }
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }.onSuccess {
            isTestNotificationActive = true
            showDebugSnackbar("Live notification started (${formatMmSs(safeElapsed)} / ${formatMmSs(safeTotal)}).")
        }.onFailure { err ->
            showDebugSnackbar(err.message ?: "Failed to start live test notification.")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchTestLiveNotification()
        } else {
            showDebugSnackbar("Notification permission denied.")
        }
    }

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
        SubScreenTopBar(title = "Debug", onBack = onBack)

        SettingsSectionHeader(title = "Live Contest Notification")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedCardShape(index = 0, count = 3),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Time",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${formatMmSs(totalSeconds)} (${totalSeconds}s)",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = totalSeconds.toFloat(),
                        onValueChange = { raw ->
                            val nextTotal = raw.roundToInt().coerceIn(15, 600)
                            totalSeconds = nextTotal
                            if (elapsedSeconds >= nextTotal - 5) {
                                elapsedSeconds = (nextTotal - 5).coerceAtLeast(0)
                            }
                        },
                        valueRange = 15f..600f
                    )

                    val maxElapsed = (totalSeconds - 5).coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Time Passed (Initial Elapsed)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${formatMmSs(elapsedSeconds)} (${elapsedSeconds}s)",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = elapsedSeconds.coerceIn(0, maxElapsed).toFloat(),
                        onValueChange = { raw ->
                            elapsedSeconds = raw.roundToInt().coerceIn(0, maxElapsed)
                        },
                        valueRange = 0f..maxElapsed.toFloat()
                    )
                }
            }

            SettingsNavRow(
                icon = Icons.Outlined.NotificationsActive,
                title = "Start Test Live Notification",
                subtitle = "Launch at ${formatMmSs(elapsedSeconds)} / ${formatMmSs(totalSeconds)} progress",
                shape = groupedCardShape(index = 1, count = 3),
                onClick = {
                    val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        launchTestLiveNotification()
                    } else {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )

            SettingsNavRow(
                icon = Icons.Outlined.NotificationsOff,
                title = "Cancel Active Test Notification",
                subtitle = if (isTestNotificationActive) "Stop the running test countdown" else "No active test notification tracked",
                shape = groupedCardShape(index = 2, count = 3),
                onClick = {
                    val cancelIntent = Intent(context, LiveContestService::class.java).apply {
                        action = LiveContestService.ACTION_CANCEL
                        putExtra(LiveContestService.EXTRA_CONTEST_ID, DEBUG_TEST_CONTEST_ID)
                    }
                    runCatching { context.startService(cancelIntent) }
                    isTestNotificationActive = false
                    showDebugSnackbar("Test notification cancelled.")
                }
            )
        }
    }
}

private const val DEBUG_TEST_CONTEST_ID = "debug_test_contest"
