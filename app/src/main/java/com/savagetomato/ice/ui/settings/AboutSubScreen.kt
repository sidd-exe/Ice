package com.savagetomato.ice.ui.settings

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.BuildConfig
import com.savagetomato.ice.R
import com.savagetomato.ice.domain.model.AppLinks
import com.savagetomato.ice.ui.components.IceModalBottomSheet
import com.savagetomato.ice.ui.components.rememberIceSheetState
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.SettingsNavRow
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.navigation.LocalSnackbarHostState
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.expressivePress
import kotlinx.coroutines.launch

private data class ThirdPartyLibraryNotice(
    val name: String,
    val detail: String,
    val license: String
)

private val ThirdPartyLibraries = listOf(
    ThirdPartyLibraryNotice("Jetpack Compose", "Declarative UI toolkit for Android", "Apache 2.0"),
    ThirdPartyLibraryNotice("Material 3", "Material Design 3 & Expressive components", "Apache 2.0"),
    ThirdPartyLibraryNotice("Haze", "Real-time frosted glass blur effects", "Apache 2.0"),
    ThirdPartyLibraryNotice("Retrofit", "Type-safe HTTP client for Android", "Apache 2.0"),
    ThirdPartyLibraryNotice("OkHttp", "HTTP client & network interceptor stack", "Apache 2.0"),
    ThirdPartyLibraryNotice("Room", "SQLite persistence & reactive DAOs", "Apache 2.0"),
    ThirdPartyLibraryNotice("Jsoup", "HTML parsing for contest schedule scraping", "MIT"),
    ThirdPartyLibraryNotice("Kotlinx Serialization", "Multiplatform JSON encoding & decoding", "Apache 2.0"),
    ThirdPartyLibraryNotice("WorkManager", "Constraints-aware background scheduling", "Apache 2.0")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutSubScreen(
    onBack: () -> Unit,
    debugToolsUnlocked: Boolean = false,
    onUnlockDebugTools: () -> Unit = {},
    onOpenDebug: () -> Unit = {}
) {
    val context = LocalContext.current
    val linkOpenMode = LocalLinkOpenMode.current
    val bottomBarPadding = LocalBottomBarPadding.current
    val haptics = LocalIceHaptics.current
    val motion = LocalIceMotionConfig.current
    val snackbarHostState = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()

    var showLicenseDialog by remember { mutableStateOf(false) }
    var showLibrariesSheet by remember { mutableStateOf(false) }
    var versionTapCount by remember { mutableIntStateOf(0) }

    val versionTag = remember { "v${BuildConfig.VERSION_NAME}" }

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
        SubScreenTopBar(title = "About ice", onBack = onBack)

        // Centered Hero Header Card (M3 Expressive 28.dp container)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_splash_cube),
                        contentDescription = "ice isometric cube logo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = versionTag,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = "Open-source competitive programming tracker for Codeforces & AtCoder.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        SettingsSectionHeader(title = "Application")

        val versionInteraction = remember { MutableInteractionSource() }
        val versionBottomCorner by animateDpAsState(
            targetValue = if (debugToolsUnlocked) 4.dp else 24.dp,
            animationSpec = IceMotion.fastEffects(motion),
            label = "versionBottomCorner"
        )
        val versionShape = RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp,
            bottomStart = versionBottomCorner.coerceAtLeast(0.dp),
            bottomEnd = versionBottomCorner.coerceAtLeast(0.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Surface(
                onClick = {
                    if (debugToolsUnlocked) {
                        haptics.tick()
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar("Developer tools are already unlocked")
                        }
                    } else {
                        val nextTaps = versionTapCount + 1
                        if (nextTaps >= 7) {
                            versionTapCount = 0
                            haptics.confirm()
                            onUnlockDebugTools()
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar("Developer tools unlocked")
                            }
                        } else {
                            versionTapCount = nextTaps
                            haptics.tick()
                            if (nextTaps >= 4) {
                                val remaining = 7 - nextTaps
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(
                                        "You are $remaining ${if (remaining == 1) "tap" else "taps"} away from Developer tools"
                                    )
                                }
                            }
                        }
                    }
                },
                interactionSource = versionInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .expressivePress(interactionSource = versionInteraction, pressedScale = 0.985f),
                shape = versionShape,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Version",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = BuildConfig.BUILD_TYPE.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = debugToolsUnlocked,
                enter = expandVertically(IceMotion.defaultEffects(motion)) + fadeIn(IceMotion.defaultEffects(motion)),
                exit = shrinkVertically(IceMotion.fastEffects(motion)) + fadeOut(IceMotion.fastEffects(motion))
            ) {
                SettingsNavRow(
                    icon = Icons.Outlined.Science,
                    title = "Developer tools",
                    subtitle = "Contest Lab, alert & widget simulations",
                    shape = groupedCardShape(index = 1, count = 2),
                    onClick = onOpenDebug
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        SettingsSectionHeader(title = "Open Source & Community")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsNavRow(
                icon = Icons.Outlined.Code,
                title = "Source Code",
                subtitle = "View repository on GitHub",
                shape = groupedCardShape(index = 0, count = 3),
                onClick = { openExternalUrl(context, AppLinks.GITHUB_REPO_URL, linkOpenMode) }
            )
            SettingsNavRow(
                icon = Icons.Outlined.BugReport,
                title = "Report a Bug / Feature Request",
                subtitle = "Open an issue on GitHub",
                shape = groupedCardShape(index = 1, count = 3),
                onClick = { openExternalUrl(context, AppLinks.GITHUB_ISSUES_URL, linkOpenMode) }
            )
            SettingsNavRow(
                icon = Icons.Outlined.Gavel,
                title = "License",
                subtitle = "GNU GPL v3.0",
                shape = groupedCardShape(index = 2, count = 3),
                onClick = { showLicenseDialog = true }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        SettingsSectionHeader(title = "Credits & Attribution")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SettingsNavRow(
                icon = Icons.Outlined.Public,
                title = "Codeforces API",
                subtitle = "Public contest, rating & problemset data",
                shape = groupedCardShape(index = 0, count = 3),
                onClick = { openExternalUrl(context, AppLinks.CODEFORCES_API_URL, linkOpenMode) }
            )
            SettingsNavRow(
                icon = Icons.Outlined.Analytics,
                title = "AtCoder & Kenkoooo",
                subtitle = "AtCoder Problems API & difficulty models",
                shape = groupedCardShape(index = 1, count = 3),
                onClick = { openExternalUrl(context, AppLinks.KENKOOOO_ATCODER_URL, linkOpenMode) }
            )
            SettingsNavRow(
                icon = Icons.AutoMirrored.Outlined.LibraryBooks,
                title = "Open-Source Libraries",
                subtitle = "View third-party notices",
                shape = groupedCardShape(index = 2, count = 3),
                onClick = { showLibrariesSheet = true }
            )
        }
    }

    if (showLicenseDialog) {
        AlertDialog(
            onDismissRequest = { showLicenseDialog = false },
            title = { Text("GNU General Public License v3.0") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "ice is free and open-source software licensed under the GNU GPL v3.0.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "• Run the program for any purpose.\n" +
                            "• Study how the program works and adapt it.\n" +
                            "• Redistribute copies to help others.\n" +
                            "• Distribute modified versions under the same GPL v3.0 license.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicenseDialog = false }) {
                    Text("Close")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLicenseDialog = false
                        openExternalUrl(context, AppLinks.GPL_V3_LICENSE_URL, linkOpenMode)
                    }
                ) {
                    Text("Read Full License")
                }
            }
        )
    }

    if (showLibrariesSheet) {
        val sheetState = rememberIceSheetState()
        IceModalBottomSheet(
            onDismissRequest = { showLibrariesSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Open-Source Libraries",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Text(
                    text = "Third-party dependencies powering ice:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ThirdPartyLibraries.forEachIndexed { index, lib ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = groupedCardShape(index = index, count = ThirdPartyLibraries.size),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${lib.name}  •  ${lib.license}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = lib.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
