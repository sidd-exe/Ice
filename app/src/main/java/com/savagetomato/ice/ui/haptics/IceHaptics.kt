package com.savagetomato.ice.ui.haptics

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.savagetomato.ice.data.preferences.HapticIntensity
import java.lang.ref.WeakReference

private fun interface ViewHapticFallback {
    fun perform(feedbackConstant: Int)
}

private data class HapticPrimitive(
    val id: Int,
    val scale: Float,
    val delayMs: Int = 0
)

@Immutable
class IceHaptics private constructor(
    private val viewFallback: ViewHapticFallback?,
    private val vibrator: Vibrator?,
    private val enabled: Boolean,
    private val intensity: HapticIntensity
) {
    fun tick() {
        if (!enabled) return
        if (!playPrimitives(HapticPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f * intensity.scale))) {
            viewFallback?.perform(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun click() {
        if (!enabled) return
        if (!playPrimitives(HapticPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.75f * intensity.scale))) {
            viewFallback?.perform(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    fun longPress() {
        if (!enabled) return
        if (!playPrimitives(HapticPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.85f * intensity.scale))) {
            viewFallback?.perform(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    fun pullThreshold() {
        if (!enabled) return
        if (!playPrimitives(HapticPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.7f * intensity.scale))) {
            viewFallback?.perform(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun confirm() {
        if (!enabled) return
        val played = playPrimitives(
            HapticPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.65f * intensity.scale),
            HapticPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f * intensity.scale, delayMs = 45)
        )
        if (!played) {
            viewFallback?.perform(HapticFeedbackConstants.CONFIRM)
        }
    }

    fun reject() {
        if (!enabled) return
        val played = playPrimitives(
            HapticPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.85f * intensity.scale),
            HapticPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.65f * intensity.scale, delayMs = 55)
        )
        if (!played) {
            viewFallback?.perform(HapticFeedbackConstants.REJECT)
        }
    }

    private fun playPrimitives(vararg primitives: HapticPrimitive): Boolean {
        val vib = vibrator ?: return false
        if (!vib.hasVibrator() || primitives.isEmpty()) return false
        val primitiveIds = IntArray(primitives.size) { primitives[it].id }
        return runCatching {
            @Suppress("WrongConstant")
            if (!vib.areAllPrimitivesSupported(*primitiveIds)) {
                return@runCatching false
            }
            val composition = VibrationEffect.startComposition()
            primitives.forEach { primitive ->
                val clampedScale = primitive.scale.coerceIn(0.1f, 1.0f)
                if (primitive.delayMs > 0) {
                    composition.addPrimitive(primitive.id, clampedScale, primitive.delayMs)
                } else {
                    composition.addPrimitive(primitive.id, clampedScale)
                }
            }
            vib.vibrate(composition.compose())
            true
        }.getOrDefault(false)
    }

    companion object {
        val NoOp = IceHaptics(
            viewFallback = null,
            vibrator = null,
            enabled = false,
            intensity = HapticIntensity.STANDARD
        )

        internal fun create(
            viewRef: WeakReference<View>,
            vibrator: Vibrator?,
            enabled: Boolean,
            intensity: HapticIntensity
        ): IceHaptics = IceHaptics(
            viewFallback = ViewHapticFallback { constant ->
                viewRef.get()?.performHapticFeedback(constant)
            },
            vibrator = vibrator,
            enabled = enabled,
            intensity = intensity
        )
    }
}

val LocalIceHaptics = compositionLocalOf { IceHaptics.NoOp }

@Composable
fun rememberIceHaptics(
    enabled: Boolean,
    intensity: HapticIntensity
): IceHaptics {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val view = LocalView.current
    val viewRef = remember(view) { WeakReference(view) }
    val vibrator = remember(appContext) { resolveVibrator(appContext) }
    return remember(viewRef, vibrator, enabled, intensity) {
        IceHaptics.create(
            viewRef = viewRef,
            vibrator = vibrator,
            enabled = enabled,
            intensity = intensity
        )
    }
}

private fun resolveVibrator(appContext: Context): Vibrator? {
    return runCatching {
        val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    }.getOrNull()
}
