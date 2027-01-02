package com.savagetomato.ice

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.savagetomato.ice.domain.model.UserSettings
import com.savagetomato.ice.notification.IceNotificationManager
import com.savagetomato.ice.ui.contests.ContestsRoute
import com.savagetomato.ice.ui.dashboard.DashboardRoute
import com.savagetomato.ice.ui.dashboard.PlatformInsightsRoute
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.haptics.rememberIceHaptics
import com.savagetomato.ice.ui.navigation.IceAppShell
import com.savagetomato.ice.ui.navigation.IceDestination
import com.savagetomato.ice.ui.navigation.IceRoutes
import com.savagetomato.ice.ui.practice.PracticeTabHost
import com.savagetomato.ice.ui.settings.SettingsTabHost
import com.savagetomato.ice.ui.settings.AppUpdatesViewModel
import com.savagetomato.ice.ui.settings.LocalUpdates
import com.savagetomato.ice.ui.settings.StartupSheets
import com.savagetomato.ice.ui.settings.OPEN_UPDATE
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.savagetomato.ice.ui.theme.IceMotionConfig
import com.savagetomato.ice.ui.theme.IceTheme
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.rememberSystemAnimatorScale
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var startupCaches: StartupCaches

    private var pendingDeepLink by mutableStateOf<IceDestination?>(null)

    private var pendingDashboardCard by mutableStateOf<String?>(null)
    private var pendingUpdate by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        startupCaches.warmUpCaches()
        enableEdgeToEdge()
        handleNavigationIntent(intent)

        splashScreen.setKeepOnScreenCondition {
            startupCaches.settingsSnapshotFlow.value == null
        }

        setContent {
            val loadedSettings by startupCaches.settingsSnapshotFlow.collectAsStateWithLifecycle()
            val settings = loadedSettings ?: UserSettings()
            val motionConfig = IceMotionConfig(
                expressiveAnimationsEnabled = settings.expressiveAnimationsEnabled,
                animationFeel = settings.animationFeel,
                systemAnimatorScale = rememberSystemAnimatorScale()
            )
            val iceHaptics = rememberIceHaptics(
                enabled = settings.hapticsEnabled,
                intensity = settings.hapticIntensity
            )
            IceTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                themePalette = settings.themePalette
            ) {
                val updates: AppUpdatesViewModel = hiltViewModel()
                LaunchedEffect(pendingUpdate) {
                    if (pendingUpdate) {
                        updates.prompt = true
                        pendingUpdate = false
                    }
                }
                CompositionLocalProvider(
                    LocalUpdates provides updates,
                    LocalIceMotionConfig provides motionConfig,
                    LocalIceHaptics provides iceHaptics
                ) {
                    if (loadedSettings != null) StartupSheets(settings.linkOpenMode)
                    IceAppShell(
                        blurredNavBar = settings.blurredNavBar,
                        linkOpenMode = settings.linkOpenMode,
                        timeFormatPreference = settings.timeFormatPreference,
                        deepLinkDestination = pendingDeepLink,
                        onDeepLinkConsumed = { pendingDeepLink = null },
                        dashboardRootContent = { onNavigateToTab, onOpenPlatformInsights ->
                            DashboardRoute(
                                onNavigateToSettings = { onNavigateToTab(IceDestination.Settings) },
                                onNavigateToContests = { onNavigateToTab(IceDestination.Contests) },
                                onOpenPlatformInsights = onOpenPlatformInsights,
                                widgetCard = pendingDashboardCard,
                                onWidgetCardConsumed = { pendingDashboardCard = null }
                            )
                        },
                        platformInsightsContent = { platform, onBack ->
                            PlatformInsightsRoute(
                                platform = platform,
                                onBack = onBack
                            )
                        },
                        practiceTabContent = { practiceNavController, showReminderTarget, onDismissReminderTarget ->
                            PracticeTabHost(
                                navController = practiceNavController,
                                showReminderTarget = showReminderTarget,
                                onDismissReminderTarget = onDismissReminderTarget
                            )
                        },
                        contestsRootContent = {
                            ContestsRoute()
                        },
                        settingsTabContent = { settingsNavController ->
                            SettingsTabHost(
                                navController = settingsNavController
                            )
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavigationIntent(intent)
    }

    private fun handleNavigationIntent(intent: Intent?) {
        if (BuildConfig.FLAVOR == "github" && intent?.action == OPEN_UPDATE) {
            pendingUpdate = true
            intent.action = null
            return
        }
        val dest = intent?.getStringExtra(IceRoutes.EXTRA_NAV_DESTINATION)
            ?: intent?.getStringExtra(IceNotificationManager.EXTRA_NAV_DESTINATION)
        when (dest) {
            IceRoutes.DEST_DASHBOARD -> {
                pendingDashboardCard = intent?.getStringExtra(IceRoutes.EXTRA_DASHBOARD_CARD)
                pendingDeepLink = IceDestination.Dashboard
            }
            IceRoutes.DEST_PRACTICE -> pendingDeepLink = IceDestination.Practice
            IceRoutes.DEST_CONTESTS,
            IceNotificationManager.NAV_CONTESTS -> pendingDeepLink = IceDestination.Contests
        }
    }
}
