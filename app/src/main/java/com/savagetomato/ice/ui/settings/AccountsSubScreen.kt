package com.savagetomato.ice.ui.settings

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.savagetomato.ice.ui.components.SettingsNavRow
import com.savagetomato.ice.ui.components.SettingsSectionHeader
import com.savagetomato.ice.ui.components.SubScreenTopBar
import com.savagetomato.ice.ui.components.groupedCardShape
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import kotlinx.coroutines.launch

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
