package com.savagetomato.ice.ui.components

import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.savagetomato.ice.ui.theme.IceMotion
import com.savagetomato.ice.ui.theme.LocalIceMotionConfig
import com.savagetomato.ice.ui.theme.expressivePress
import kotlinx.coroutines.launch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import com.savagetomato.ice.ui.haptics.LocalIceHaptics
import androidx.graphics.shapes.toPath

private val ExpressiveCircle: RoundedPolygon = RoundedPolygon.circle(numVertices = 12).normalized()

private val ExpressivePolygons: List<RoundedPolygon> = listOf(
    // 4-leaf clover
    RoundedPolygon.star(
        numVerticesPerRadius = 4,
        innerRadius = 0.48f,
        rounding = CornerRounding(0.45f),
        innerRounding = CornerRounding(0.25f)
    ).normalized(),
    // 6-sided cookie
    RoundedPolygon.star(
        numVerticesPerRadius = 6,
        innerRadius = 0.72f,
        rounding = CornerRounding(0.35f),
        innerRounding = CornerRounding(0.35f)
    ).normalized(),
    // Soft burst
    RoundedPolygon.star(
        numVerticesPerRadius = 8,
        innerRadius = 0.68f,
        rounding = CornerRounding(0.25f),
        innerRounding = CornerRounding(0.25f)
    ).normalized(),
    // Rounded pentagon
    RoundedPolygon(
        numVertices = 5,
        rounding = CornerRounding(0.35f)
    ).normalized(),
    // Pill-flower
    RoundedPolygon.star(
        numVerticesPerRadius = 5,
        innerRadius = 0.58f,
        rounding = CornerRounding(0.42f),
        innerRounding = CornerRounding(0.30f)
    ).normalized()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressivePullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    indicatorTopOffset: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val state = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            if (isRefreshing || state.distanceFraction > 0.02f) {
                ExpressivePullToRefreshIndicator(
                    state = state,
                    isRefreshing = isRefreshing,
                    topOffset = indicatorTopOffset,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        },
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpressivePullToRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
    topOffset: Dp = 0.dp
) {
    val haptics = LocalIceHaptics.current
    val visible = isRefreshing || state.distanceFraction > 0.02f
    if (!visible) return

    val thresholdCrossed = !isRefreshing && state.distanceFraction >= 1f
    LaunchedEffect(thresholdCrossed) {
        if (thresholdCrossed) {
            haptics.pullThreshold()
        }
    }

    var shapeSequence by remember { mutableStateOf(ExpressivePolygons.shuffled()) }
    var activeIdx by remember { mutableIntStateOf(0) }
    var wasPulling by remember { mutableStateOf(false) }

    // Pick a fresh random shape sequence on each new pull-to-refresh gesture
    val isPullingNow = !isRefreshing && state.distanceFraction > 0.02f
    LaunchedEffect(isPullingNow) {
        if (isPullingNow && !wasPulling) {
            shapeSequence = ExpressivePolygons.shuffled()
            activeIdx = 0
        }
        wasPulling = isPullingNow
    }

    val morphProgress = remember { Animatable(0f) }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            while (true) {
                morphProgress.snapTo(0f)
                morphProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
                activeIdx = (activeIdx + 1) % shapeSequence.size
            }
        } else {
            morphProgress.snapTo(0f)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ptrRotate")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ptrSpin"
    )

    val pullFraction = state.distanceFraction.coerceIn(0f, 1.35f)
    val yOffset = (pullFraction * 52f).coerceIn(12f, 72f)
    val shapeColor = MaterialTheme.colorScheme.primary
    val badgeBg = MaterialTheme.colorScheme.primaryContainer

    val androidPath = remember { android.graphics.Path() }
    val matrix = remember { Matrix() }
    val rectF = remember { RectF() }

    Surface(
        modifier = modifier
            .padding(top = topOffset + yOffset.dp)
            .size(46.dp),
        shape = CircleShape,
        color = badgeBg,
        shadowElevation = 4.dp,
        tonalElevation = 3.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(32.dp)) {
                val morph = if (isRefreshing) {
                    val from = shapeSequence[activeIdx]
                    val to = shapeSequence[(activeIdx + 1) % shapeSequence.size]
                    Morph(from, to)
                } else {
                    Morph(ExpressiveCircle, shapeSequence.first())
                }
                val progress = if (isRefreshing) morphProgress.value else pullFraction.coerceIn(0f, 1f)
                val scale = if (isRefreshing) 1f else (0.45f + 0.55f * pullFraction.coerceIn(0f, 1f))
                val rotation = if (isRefreshing) spinAngle else pullFraction * 180f

                val composePath = buildCenteredPath(
                    morph = morph,
                    progress = progress,
                    shapeSize = size.minDimension * scale,
                    centerX = center.x,
                    centerY = center.y,
                    androidPath = androidPath,
                    matrix = matrix,
                    rectF = rectF
                )
                rotate(degrees = rotation, pivot = center) {
                    drawPath(path = composePath, color = shapeColor)
                }
            }
        }
    }
}

@Composable
fun ExpressivePagerIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    val rotationAngle by animateFloatAsState(
        targetValue = currentPage * 72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "pagerIndicatorRotation"
    )

    val androidPath = remember { android.graphics.Path() }
    val matrix = remember { Matrix() }
    val rectF = remember { RectF() }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isActive = index == currentPage
            val sizeDp: Dp by animateDpAsState(
                targetValue = if (isActive) 14.dp else 6.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "pagerDotSize_$index"
            )
            val morphFraction by animateFloatAsState(
                targetValue = if (isActive) 1f else 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "pagerDotMorph_$index"
            )

            Box(
                modifier = Modifier
                    .height(14.dp)
                    .width(sizeDp.coerceAtLeast(0.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (!isActive && morphFraction < 0.05f) {
                    Box(
                        modifier = Modifier
                            .size(sizeDp.coerceAtLeast(0.dp))
                            .clip(CircleShape)
                            .background(inactiveColor)
                    )
                } else {
                    val targetShape = ExpressivePolygons[index % ExpressivePolygons.size]
                    Canvas(modifier = Modifier.size(sizeDp.coerceAtLeast(0.dp))) {
                        val morph = Morph(ExpressiveCircle, targetShape)
                        val composePath = buildCenteredPath(
                            morph = morph,
                            progress = morphFraction.coerceIn(0f, 1f),
                            shapeSize = size.minDimension,
                            centerX = center.x,
                            centerY = center.y,
                            androidPath = androidPath,
                            matrix = matrix,
                            rectF = rectF
                        )
                        rotate(degrees = rotationAngle, pivot = center) {
                            drawPath(
                                path = composePath,
                                color = if (isActive) activeColor else inactiveColor
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun buildCenteredPath(
    morph: Morph,
    progress: Float,
    shapeSize: Float,
    centerX: Float,
    centerY: Float,
    androidPath: android.graphics.Path,
    matrix: Matrix,
    rectF: RectF
): Path {
    androidPath.reset()
    morph.toPath(progress = progress, path = androidPath)
    return transformBoundsToCenter(shapeSize, centerX, centerY, androidPath, matrix, rectF)
}

internal fun buildCenteredPolygonPath(
    polygon: RoundedPolygon,
    shapeSize: Float,
    centerX: Float,
    centerY: Float,
    androidPath: android.graphics.Path,
    matrix: Matrix,
    rectF: RectF
): Path {
    androidPath.reset()
    polygon.toPath(androidPath)
    return transformBoundsToCenter(shapeSize, centerX, centerY, androidPath, matrix, rectF)
}

private fun transformBoundsToCenter(
    shapeSize: Float,
    centerX: Float,
    centerY: Float,
    androidPath: android.graphics.Path,
    matrix: Matrix,
    rectF: RectF
): Path {
    androidPath.computeBounds(rectF, true)
    val maxDim = maxOf(rectF.width(), rectF.height()).coerceAtLeast(1e-4f)
    val scaleFactor = shapeSize / maxDim
    matrix.reset()
    matrix.postTranslate(-rectF.centerX(), -rectF.centerY())
    matrix.postScale(scaleFactor, scaleFactor)
    matrix.postTranslate(centerX, centerY)
    androidPath.transform(matrix)
    return androidPath.asComposePath()
}

private val ExpressiveCloverPolygon: RoundedPolygon = RoundedPolygon.star(
    numVerticesPerRadius = 4,
    innerRadius = 0.72f,
    rounding = CornerRounding(0.45f),
    innerRounding = CornerRounding(0.32f)
).normalized()

@Composable
internal fun ExpressiveCloverActionTile(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    spinTargetDegrees: Float = 180f,
) {
    val colors = MaterialTheme.colorScheme
    val motionConfig = LocalIceMotionConfig.current
    val scope = rememberCoroutineScope()
    val spinRotation = remember { Animatable(0f) }
    val interactionSource = remember { MutableInteractionSource() }
    val androidPath = remember { android.graphics.Path() }
    val matrix = remember { Matrix() }
    val rectF = remember { RectF() }

    val tileBg = if (enabled) colors.tertiaryContainer else colors.surfaceContainerHigh
    val tileFg = if (enabled) colors.onTertiaryContainer else colors.onSurfaceVariant

    Surface(
        onClick = {
            if (enabled) {
                if (!motionConfig.isReducedMotion) {
                    scope.launch {
                        spinRotation.snapTo(0f)
                        spinRotation.animateTo(
                            targetValue = spinTargetDegrees,
                            animationSpec = IceMotion.defaultSpatial(motionConfig),
                        )
                    }
                }
                onClick()
            }
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent,
        modifier = modifier.expressivePress(
            interactionSource = interactionSource,
            enabled = enabled,
            pressedScale = 0.94f,
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val composePath = buildCenteredPolygonPath(
                    polygon = ExpressiveCloverPolygon,
                    shapeSize = size.minDimension * 0.96f,
                    centerX = center.x,
                    centerY = center.y,
                    androidPath = androidPath,
                    matrix = matrix,
                    rectF = rectF,
                )
                drawPath(
                    path = composePath,
                    color = if (enabled) tileBg else tileBg.copy(alpha = 0.6f),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (enabled) tileFg else tileFg.copy(alpha = 0.55f),
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = spinRotation.value },
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (enabled) tileFg else tileFg.copy(alpha = 0.55f),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
