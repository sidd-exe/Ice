package com.savagetomato.ice.ui.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.savagetomato.ice.ui.components.*
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import com.savagetomato.ice.ui.navigation.LocalBottomBarPadding
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.expressivePress

@Composable
internal fun SettingsPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = LocalBottomBarPadding.current + 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SubScreenTopBar(title, onBack)
        content()
    }
}

@Composable
internal fun PrimaryAction(label: String, icon: ImageVector, action: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val haptics = LocalIceHaptics.current
    Button(
        onClick = { haptics.click(); action() }, interactionSource = source,
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).expressivePress(source)
    ) {
        Icon(icon, null, Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun SheetContent(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StatusEmblem(
    icon: ImageVector, busy: Boolean = false, percent: Int? = null,
    problem: Boolean = false, diagnostic: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val motion = LocalIceMotionConfig.current
    val fill = when {
        problem -> colors.errorContainer
        diagnostic -> colors.tertiaryContainer
        else -> colors.primaryContainer
    }
    val ink = when {
        problem -> colors.onErrorContainer
        diagnostic -> colors.onTertiaryContainer
        else -> colors.onPrimaryContainer
    }
    val morph = remember(diagnostic) {
        val flower = if (diagnostic) MaterialShapes.Clover4Leaf else MaterialShapes.Cookie9Sided
        Morph(MaterialShapes.Circle.normalized(), flower.normalized())
    }
    val path = remember { android.graphics.Path() }
    val matrix = remember { android.graphics.Matrix() }
    val bounds = remember { android.graphics.RectF() }
    val shape by animateFloatAsState(if (busy || percent != null) 0f else 1f,
        IceMotion.defaultSpatial(motion), label = "statusFlower")
    Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawPath(buildCenteredPath(morph, shape.coerceIn(0f, 1f), size.minDimension * .92f,
                center.x, center.y, path, matrix, bounds), fill)
        }
        when {
            busy && !motion.isReducedMotion -> LoadingIndicator(modifier = Modifier.size(52.dp), color = ink)
            percent != null && percent in 0..99 -> {
                CircularProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxSize(),
                    strokeWidth = 5.dp)
                Text("$percent%", style = MaterialTheme.typography.titleMedium, color = ink)
            }
            else -> Icon(icon, null, Modifier.size(44.dp), tint = ink)
        }
    }
}

@Composable
internal fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center)
}
