package com.savagetomato.ice.ui.haptics

import android.content.Context
import android.os.Build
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

@Immutable
class IceHaptics(
    private val view: View?,
    private val vibrator: Vibrator?,
    private val enabled: Boolean,
    private val intensity: HapticIntensity
) {
    fun tick() {
        if (!enabled) return
        if (!playPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f * intensity.scale)) {
            view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun click() {
        if (!enabled) return
        if (!playPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.75f * intensity.scale)) {
            view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    fun longPress() {
        if (!enabled) return
        if (!playPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.85f * intensity.scale)) {
            view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    fun pullThreshold() {
        if (!enabled) return
        if (!playPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.7f * intensity.scale)) {
            view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun confirm() {
        if (!enabled) return
        val played = playComposition {
            addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.65f * intensity.scale)
            addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f * intensity.scale, 45)
        }
        if (!played) {
            view?.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        }
    }

    fun reject() {
        if (!enabled) return
        val played = playComposition {
            addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.85f * intensity.scale)
            addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.65f * intensity.scale, 55)
        }
        if (!played) {
            view?.performHapticFeedback(HapticFeedbackConstants.REJECT)
        }
    }

    private fun playPrimitive(primitiveId: Int, scale: Float): Boolean {
        return playComposition {
            addPrimitive(primitiveId, scale.coerceIn(0.1f, 1.0f))
        }
    }

    private fun playComposition(block: VibrationEffect.Composition.() -> Unit): Boolean {
        val vib = vibrator ?: return false
        if (!vib.hasVibrator()) return false
        return runCatching {
            val composition = VibrationEffect.startComposition()
            composition.block()
            vib.vibrate(composition.compose())
            true
        }.getOrDefault(false)
    }

    companion object {
        val NoOp = IceHaptics(
            view = null,
            vibrator = null,
            enabled = false,
            intensity = HapticIntensity.STANDARD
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
    val view = LocalView.current
    val vibrator = remember(context) { resolveVibrator(context) }
    return remember(view, vibrator, enabled, intensity) {
        IceHaptics(
            view = view,
            vibrator = vibrator,
            enabled = enabled,
            intensity = intensity
        )
    }
}

private fun resolveVibrator(context: Context): Vibrator? {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()
}
