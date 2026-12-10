package com.savagetomato.ice.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.savagetomato.ice.data.preferences.AnimationFeel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Immutable
data class IceMotionConfig(
    val expressiveAnimationsEnabled: Boolean = true,
    val animationFeel: AnimationFeel = AnimationFeel.EXPRESSIVE,
    val systemAnimatorScale: Float = 1f
) {
    val isReducedMotion: Boolean
        get() = systemAnimatorScale <= 0f || !expressiveAnimationsEnabled
}

val LocalIceMotionConfig = compositionLocalOf { IceMotionConfig() }

@Composable
fun rememberSystemAnimatorScale(): Float {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var scale by remember(context) {
        mutableFloatStateOf(readAnimatorDurationScale(context))
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scale = readAnimatorDurationScale(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return scale
}

fun readAnimatorDurationScale(context: Context): Float {
    return runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    }.getOrDefault(1f)
}

object IceMotion {
    // M3 Expressive Spatial Springs (may bounce subtly on position/scale)
    fun <T> fastSpatial(config: IceMotionConfig = IceMotionConfig()): FiniteAnimationSpec<T> {
        if (config.isReducedMotion) return snap()
        return when (config.animationFeel) {
            AnimationFeel.EXPRESSIVE -> spring(
                dampingRatio = 0.72f,
                stiffness = 3500f
            )
            AnimationFeel.SNAPPY -> spring(
                dampingRatio = 0.85f,
                stiffness = Spring.StiffnessHigh
            )
            AnimationFeel.MINIMAL -> spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 3500f
            )
        }
    }

    fun <T> defaultSpatial(config: IceMotionConfig = IceMotionConfig()): FiniteAnimationSpec<T> {
        if (config.isReducedMotion) return snap()
        return when (config.animationFeel) {
            AnimationFeel.EXPRESSIVE -> spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
            AnimationFeel.SNAPPY -> spring(
                dampingRatio = 0.88f,
                stiffness = Spring.StiffnessMedium
            )
            AnimationFeel.MINIMAL -> spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        }
    }

    fun <T> slowSpatial(config: IceMotionConfig = IceMotionConfig()): FiniteAnimationSpec<T> {
        if (config.isReducedMotion) return snap()
        return when (config.animationFeel) {
            AnimationFeel.EXPRESSIVE -> spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow
            )
            AnimationFeel.SNAPPY -> spring(
                dampingRatio = 0.9f,
                stiffness = Spring.StiffnessMediumLow
            )
            AnimationFeel.MINIMAL -> spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        }
    }

    // Strictly non-overshooting Effects Springs (safe for alpha, color, corner radius Dp)
    val FastEffects: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessHigh
    )

    val DefaultEffects: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val SlowEffects: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )

    fun <T> fastEffects(config: IceMotionConfig = IceMotionConfig()): FiniteAnimationSpec<T> {
        if (config.isReducedMotion) return snap()
        val stiffness = when (config.animationFeel) {
            AnimationFeel.EXPRESSIVE -> 3500f
            AnimationFeel.SNAPPY -> Spring.StiffnessHigh
            AnimationFeel.MINIMAL -> Spring.StiffnessHigh
        }
        return spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness)
    }

    fun <T> defaultEffects(config: IceMotionConfig = IceMotionConfig()): FiniteAnimationSpec<T> {
        if (config.isReducedMotion) return snap()
        val stiffness = when (config.animationFeel) {
            AnimationFeel.EXPRESSIVE -> Spring.StiffnessMedium
            AnimationFeel.SNAPPY -> 3500f
            AnimationFeel.MINIMAL -> 3500f
        }
        return spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness)
    }

    fun <T> slowEffects(config: IceMotionConfig = IceMotionConfig()): FiniteAnimationSpec<T> {
        if (config.isReducedMotion) return snap()
        return spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        )
    }

    val FastSpatial: FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.72f,
        stiffness = 3500f
    )

    val DefaultSpatial: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val SlowSpatial: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessLow
    )
}

/**
 * Tactile M3 Expressive press modifier:
 * - Scales down smoothly to [pressedScale] (default 0.97f) using spatial spring.
 * - Optionally morphs corner radius from [restingCorner] to [pressedCorner] using
 *   strictly non-overshooting [Spring.DampingRatioNoBouncy] and `.coerceAtLeast(0.dp)`.
 */
fun Modifier.expressivePress(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    restingCorner: Dp? = null,
    pressedCorner: Dp? = null
): Modifier = this then ExpressivePressElement(
    interactionSource = interactionSource,
    enabled = enabled,
    pressedScale = pressedScale,
    restingCorner = restingCorner,
    pressedCorner = pressedCorner
)

private data class ExpressivePressElement(
    val interactionSource: InteractionSource,
    val enabled: Boolean,
    val pressedScale: Float,
    val restingCorner: Dp?,
    val pressedCorner: Dp?
) : ModifierNodeElement<ExpressivePressNode>() {

    override fun create(): ExpressivePressNode = ExpressivePressNode(
        interactionSource = interactionSource,
        enabled = enabled,
        pressedScale = pressedScale,
        restingCorner = restingCorner,
        pressedCorner = pressedCorner
    )

    override fun update(node: ExpressivePressNode) {
        node.updateParams(
            interactionSource = interactionSource,
            enabled = enabled,
            pressedScale = pressedScale,
            restingCorner = restingCorner,
            pressedCorner = pressedCorner
        )
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "expressivePress"
        properties["enabled"] = enabled
        properties["pressedScale"] = pressedScale
        properties["restingCorner"] = restingCorner
        properties["pressedCorner"] = pressedCorner
    }
}

private class ExpressivePressNode(
    private var interactionSource: InteractionSource,
    private var enabled: Boolean,
    private var pressedScale: Float,
    private var restingCorner: Dp?,
    private var pressedCorner: Dp?
) : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {

    private val scaleAnim = Animatable(1f)
    private val cornerAnim = Animatable((restingCorner?.value ?: 0f).coerceAtLeast(0f))
    private var collectJob: Job? = null
    private var isPressed = false

    override fun onAttach() {
        startCollecting()
    }

    fun updateParams(
        interactionSource: InteractionSource,
        enabled: Boolean,
        pressedScale: Float,
        restingCorner: Dp?,
        pressedCorner: Dp?
    ) {
        val sourceChanged = this.interactionSource != interactionSource
        val enabledChanged = this.enabled != enabled
        this.interactionSource = interactionSource
        this.enabled = enabled
        this.pressedScale = pressedScale
        this.restingCorner = restingCorner
        this.pressedCorner = pressedCorner
        if (sourceChanged) {
            isPressed = false
            startCollecting()
        } else if (enabledChanged && !enabled) {
            isPressed = false
            animateToTarget(pressed = false)
        }
    }

    private fun startCollecting() {
        collectJob?.cancel()
        if (!isAttached) return
        collectJob = coroutineScope.launch {
            val activePresses = mutableListOf<PressInteraction.Press>()
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> activePresses.add(interaction)
                    is PressInteraction.Release -> activePresses.remove(interaction.press)
                    is PressInteraction.Cancel -> activePresses.remove(interaction.press)
                }
                val nowPressed = activePresses.isNotEmpty()
                if (nowPressed != isPressed) {
                    isPressed = nowPressed
                    animateToTarget(pressed = nowPressed)
                }
            }
        }
    }

    private fun animateToTarget(pressed: Boolean) {
        if (!isAttached) return
        val config = currentValueOf(LocalIceMotionConfig)
        val shouldAnimatePress = enabled && pressed && !config.isReducedMotion
        val targetScale = if (shouldAnimatePress) pressedScale else 1f
        coroutineScope.launch {
            scaleAnim.animateTo(
                targetValue = targetScale,
                animationSpec = IceMotion.fastSpatial(config)
            )
        }
        val resting = restingCorner
        val pressedC = pressedCorner
        if (resting != null && pressedC != null) {
            val targetCorner = (if (shouldAnimatePress) pressedC else resting).value.coerceAtLeast(0f)
            coroutineScope.launch {
                cornerAnim.animateTo(
                    targetValue = targetCorner,
                    animationSpec = IceMotion.fastEffects(config)
                )
            }
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        val hasCornerMorph = restingCorner != null && pressedCorner != null
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val scale = scaleAnim.value
                scaleX = scale
                scaleY = scale
                if (hasCornerMorph) {
                    clip = true
                    shape = RoundedCornerShape(cornerAnim.value.coerceAtLeast(0f).dp)
                }
            }
        }
    }

    override fun onDetach() {
        collectJob?.cancel()
        collectJob = null
        isPressed = false
    }
}
