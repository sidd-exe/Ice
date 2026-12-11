package com.savagetomato.ice.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberIceSheetState(): SheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
)

/**
 * Material 3 ModalBottomSheet wrapper that animates top corner radii to 0.dp and adds
 * status-bar clearance when expanded to the top of the screen, eliminating corner gaps
 * while smoothly restoring 28.dp rounded corners when dragged back down.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IceModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberIceSheetState(),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = contentColorFor(containerColor),
    showDragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current
    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val statusBarTopPx = with(density) { statusBarTopDp.toPx() }

    val isFullScreen by remember(sheetState, statusBarTopPx) {
        derivedStateOf {
            val offset = runCatching { sheetState.requireOffset() }.getOrNull()
            offset != null && offset <= maxOf(statusBarTopPx, 12f)
        }
    }

    val topCornerRadius by animateDpAsState(
        targetValue = if (isFullScreen) 0.dp else 28.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "iceSheetTopCornerRadius"
    )
    val topStatusPadding by animateDpAsState(
        targetValue = if (isFullScreen) statusBarTopDp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "iceSheetTopStatusPadding"
    )
    val safeCornerRadius = topCornerRadius.coerceAtLeast(0.dp)
    val safeTopStatusPadding = topStatusPadding.coerceAtLeast(0.dp)
    val sheetShape = RoundedCornerShape(
        topStart = safeCornerRadius,
        topEnd = safeCornerRadius
    )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = containerColor,
        contentColor = contentColor,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        dragHandle = if (showDragHandle) {
            {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = safeTopStatusPadding),
                    contentAlignment = Alignment.Center
                ) {
                    BottomSheetDefaults.DragHandle()
                }
            }
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!showDragHandle) Modifier.padding(top = safeTopStatusPadding) else Modifier)
                .navigationBarsPadding()
                .imePadding()
        ) {
            content()
        }
    }
}
