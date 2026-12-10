package com.savagetomato.ice.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.data.preferences.AnimationFeel
import com.savagetomato.ice.data.preferences.HapticIntensity
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.domain.model.ThemePalette
import com.savagetomato.ice.ui.components.ConnectedButtonGroup
import com.savagetomato.ice.ui.components.ExpressivePagerIndicator
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.SettingsToggleRow
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.theme.IcePalettes
import com.savagetomato.ice.ui.theme.PaletteSpec
import com.savagetomato.ice.ui.theme.expressivePress

@Composable
internal fun AppearanceSubScreen(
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
                        if (uiState.dynamicColor) {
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
                                val isSelected = spec.palette == uiState.themePalette && !uiState.dynamicColor
                                CircularPaletteSwatch(
                                    spec = spec,
                                    selected = isSelected,
                                    onClick = {
                                        iceHaptics.click()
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

@Composable
private fun CircularPaletteSwatch(
    spec: PaletteSpec,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .expressivePress(interactionSource = interactionSource, pressedScale = 0.96f)
            .semantics {
                this.selected = selected
                role = Role.RadioButton
            },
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
