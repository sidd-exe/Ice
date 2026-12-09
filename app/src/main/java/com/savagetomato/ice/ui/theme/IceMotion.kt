package com.savagetomato.ice.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.data.preferences.AnimationFeel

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
    return remember(context) {
        readAnimatorDurationScale(context)
    }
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
    // Legacy aliases preserved for existing callers
    val ExpressiveSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow
    )

    val ExpressiveIntOffsetSpring = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow
    )

    val ExpressiveDpSpring = spring<Dp>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow
    )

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
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    restingCorner: Dp? = null,
    pressedCorner: Dp? = null
): Modifier = composed {
    val config = LocalIceMotionConfig.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val targetScale = if (enabled && isPressed && !config.isReducedMotion) pressedScale else 1f
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = IceMotion.fastSpatial(config),
        label = "expressive_press_scale"
    )

    val base = if (restingCorner != null && pressedCorner != null) {
        val targetCorner = if (enabled && isPressed && !config.isReducedMotion) pressedCorner else restingCorner
        val animatedCorner by animateDpAsState(
            targetValue = targetCorner.coerceAtLeast(0.dp),
            animationSpec = IceMotion.fastEffects(config),
            label = "expressive_press_corner"
        )
        this.clip(RoundedCornerShape(animatedCorner.coerceAtLeast(0.dp)))
    } else {
        this
    }

    base.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
