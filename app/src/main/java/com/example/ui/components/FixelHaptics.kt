package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import java.util.EnumSet

/**
 * Exhaustive set of launcher haptic triggers and explicitly suppressed UI events.
 * Only events present in [HapticPolicy.ALLOWED_EVENTS] may trigger tactile feedback.
 */
enum class FixelHapticEvent {
    // Allowed intentional gesture / edit triggers
    SWIPE_OPEN_DRAWER,
    LONG_PRESS_EMPTY_HOME,
    LONG_PRESS_HOME_ITEM,
    LONG_PRESS_WIDGET,
    LONG_PRESS_ANYWHERE,
    ENTER_DRAG_OR_EDIT_MODE,

    // Explicitly blocked high-frequency / ordinary interactions
    SWIPE_TO_FEED,
    SWIPE_PREVIOUS_HOME_PAGE,
    APP_LAUNCH_TAP,
    ORDINARY_BUTTON_TAP,
    ORDINARY_SCROLL,
    ORDINARY_SWIPE,
    SETTINGS_INTERACTION,
    DRAG_POINTER_MOVE
}

enum class HapticFeedbackKind {
    SUBTLE_TICK,
    DETENT,
    LONG_PRESS
}

object HapticPolicy {
    val ALLOWED_EVENTS: Set<FixelHapticEvent> = EnumSet.of(
        FixelHapticEvent.SWIPE_OPEN_DRAWER,
        FixelHapticEvent.LONG_PRESS_EMPTY_HOME,
        FixelHapticEvent.LONG_PRESS_HOME_ITEM,
        FixelHapticEvent.LONG_PRESS_WIDGET,
        FixelHapticEvent.LONG_PRESS_ANYWHERE,
        FixelHapticEvent.ENTER_DRAG_OR_EDIT_MODE
    )

    fun isEventAllowed(event: FixelHapticEvent): Boolean = event in ALLOWED_EVENTS

    fun shouldTrigger(
        event: FixelHapticEvent,
        appHapticsEnabled: Boolean,
        systemTouchFeedbackEnabled: Boolean
    ): Boolean = appHapticsEnabled && systemTouchFeedbackEnabled && isEventAllowed(event)

    fun kindFor(event: FixelHapticEvent): HapticFeedbackKind? = when (event) {
        FixelHapticEvent.SWIPE_OPEN_DRAWER -> HapticFeedbackKind.SUBTLE_TICK
        FixelHapticEvent.ENTER_DRAG_OR_EDIT_MODE -> HapticFeedbackKind.DETENT
        FixelHapticEvent.LONG_PRESS_EMPTY_HOME,
        FixelHapticEvent.LONG_PRESS_HOME_ITEM,
        FixelHapticEvent.LONG_PRESS_WIDGET,
        FixelHapticEvent.LONG_PRESS_ANYWHERE -> HapticFeedbackKind.LONG_PRESS
        else -> null
    }
}

fun isSystemTouchFeedbackEnabled(context: Context): Boolean {
    return runCatching {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.HAPTIC_FEEDBACK_ENABLED,
            1
        ) != 0
    }.getOrDefault(true)
}

internal object FixelLongPressVibrationThrottle {
    @Volatile
    private var lastLongPressMs: Long = 0L

    fun tryClaim(windowMs: Long = 180L): Boolean {
        val now = SystemClock.uptimeMillis()
        if (now - lastLongPressMs < windowMs) return false
        lastLongPressMs = now
        return true
    }
}

fun performShortLongPressVibrate(context: Context, view: View? = null): Boolean {
    if (!FixelLongPressVibrationThrottle.tryClaim()) return false
    val vibrated = runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(18L, 155))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(18L)
            }
            true
        } else {
            false
        }
    }.getOrDefault(false)
    val viewFallback = view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) == true
    return vibrated || viewFallback
}

/**
 * Policy-gated tactile feedback controller.
 * Respects both the launcher's master haptic toggle and Android system touch-feedback settings,
 * never passing FLAG_IGNORE_VIEW_SETTING.
 */
@Stable
class FixelHaptics(
    private val view: View,
    val enabled: Boolean
) {
    fun trigger(event: FixelHapticEvent): Boolean {
        val systemEnabled = isSystemTouchFeedbackEnabled(view.context)
        if (!HapticPolicy.shouldTrigger(event, enabled, systemEnabled)) return false
        return when (HapticPolicy.kindFor(event)) {
            HapticFeedbackKind.SUBTLE_TICK ->
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            HapticFeedbackKind.DETENT -> {
                val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    HapticFeedbackConstants.CONTEXT_CLICK
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                }
                view.performHapticFeedback(constant)
            }
            HapticFeedbackKind.LONG_PRESS ->
                performShortLongPressVibrate(view.context, view)
            null -> false
        }
    }
}

@Composable
fun rememberFixelHaptics(enabled: Boolean): FixelHaptics {
    val view = LocalView.current
    return remember(view, enabled) {
        FixelHaptics(view = view, enabled = enabled)
    }
}

/**
 * Passive root-level observer that triggers a crisp short vibration when the user
 * holds a stationary touch anywhere on screen past [ViewConfiguration.longPressTimeoutMillis],
 * without consuming any pointer events or interfering with clicks, scrolls, or drags.
 */
fun Modifier.observeGlobalLongPressVibrate(enabled: Boolean): Modifier = composed {
    val haptics = rememberFixelHaptics(enabled)
    val latestEnabled by rememberUpdatedState(enabled)
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            if (!latestEnabled) return@awaitEachGesture
            val downId = down.id
            val downPos = down.position
            val touchSlopSq = viewConfiguration.touchSlop * viewConfiguration.touchSlop
            val deadlineMs = SystemClock.uptimeMillis() + viewConfiguration.longPressTimeoutMillis
            var triggered = false

            while (!triggered) {
                val remaining = deadlineMs - SystemClock.uptimeMillis()
                if (remaining <= 0L) {
                    haptics.trigger(FixelHapticEvent.LONG_PRESS_ANYWHERE)
                    triggered = true
                    break
                }
                val nextEvent = withTimeoutOrNull(remaining) {
                    awaitPointerEvent(PointerEventPass.Final)
                }
                if (nextEvent == null) {
                    haptics.trigger(FixelHapticEvent.LONG_PRESS_ANYWHERE)
                    triggered = true
                    break
                }
                val pressedChanges = nextEvent.changes.filter { it.pressed }
                if (pressedChanges.size != 1) break
                val primary = pressedChanges.firstOrNull { it.id == downId } ?: break
                val delta = primary.position - downPos
                if ((delta.x * delta.x + delta.y * delta.y) > touchSlopSq) {
                    break
                }
            }
        }
    }
}
