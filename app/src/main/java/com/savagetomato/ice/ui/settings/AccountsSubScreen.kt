package com.savagetomato.ice.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.theme.expressivePress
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.savagetomato.ice.domain.model.Platform
import com.savagetomato.ice.ui.components.IceModalBottomSheet
import com.savagetomato.ice.ui.components.rememberIceSheetState
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import kotlinx.coroutines.launch

@Composable
private fun ProfileCard(platform: Platform, handle: String, onClick: () -> Unit) {
    val ac = platform == Platform.ATCODER
    val connected = handle.isNotBlank()
    val colors = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val haptics = LocalIceHaptics.current
    Surface(
        onClick = { haptics.click(); onClick() },
        interactionSource = source,
        shape = if (ac) groupedCardShape(0, 2) else RoundedCornerShape(28.dp),
        color = when {
            !connected -> colors.surfaceContainer
            ac -> colors.tertiaryContainer
            else -> colors.primaryContainer
        },
        modifier = Modifier.fillMaxWidth().expressivePress(source, pressedScale = 0.985f)
    ) {
        Row(
            Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = if (ac) CircleShape else RoundedCornerShape(16.dp),
                color = if (ac) colors.tertiary else colors.primary
            ) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(if (ac) Icons.Outlined.Badge else Icons.Outlined.Person, null)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (ac) "AtCoder" else "Codeforces", style = MaterialTheme.typography.labelLarge)
                Text(if (connected) handle else "Add handle", style = MaterialTheme.typography.titleLarge)
                if (connected) Text("Connected", style = MaterialTheme.typography.bodySmall)
            }
            Icon(if (connected) Icons.Outlined.Edit else Icons.Outlined.Add,
                if (connected) "Edit handle" else null)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountsSubScreen(
    uiState: SettingsUiState,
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
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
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
        SettingsSectionHeader(title = "Contest profiles")
        ProfileCard(Platform.CODEFORCES, uiState.savedCfHandle) {
            openPlatformModalGuarded(Platform.CODEFORCES)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ProfileCard(Platform.ATCODER, uiState.savedAcHandle) {
                openPlatformModalGuarded(Platform.ATCODER)
            }
            Surface(
                shape = groupedCardShape(1, 2),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Text(
                    "Your AtCoder total counts only problems solved during contests. Practice solves still appear in your activity.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
        }
    }

    val editingPlatform = showHandleDialogPlatform
    if (editingPlatform != null && uiState.editingPlatform == editingPlatform) {
        val sheetState = rememberIceSheetState()
        val scope = rememberCoroutineScope()
        val platformName = if (editingPlatform == Platform.CODEFORCES) "Codeforces" else "AtCoder"
        val placeholder = if (editingPlatform == Platform.CODEFORCES) "e.g. tourist" else "e.g. rng_58"

        val closeSheetCleanly: () -> Unit = {
            showHandleDialogPlatform = null
            scope.launch {
                runCatching { sheetState.hide() }.getOrNull()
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
