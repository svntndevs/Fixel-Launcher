package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Smart-Launcher-style crisp tactile haptics gated by user settings.
 * Uses permission-free system View haptic constants so ticks, page snaps,
 * fast-scroll letters, and drag detents feel snappy and uniform.
 */
@Stable
class FixelHaptics(
    private val view: View,
    val enabled: Boolean
) {
    fun tick() {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun tap() {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun confirm() {
        if (!enabled) return
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            HapticFeedbackConstants.CONTEXT_CLICK
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(code)
    }

    fun longPress() {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

@Composable
fun rememberFixelHaptics(enabled: Boolean): FixelHaptics {
    val view = LocalView.current
    return remember(view, enabled) {
        FixelHaptics(view = view, enabled = enabled)
    }
}
