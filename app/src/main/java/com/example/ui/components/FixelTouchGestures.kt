package com.example.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import kotlin.coroutines.cancellation.CancellationException

/**
 * Shared hold-timing and drag-promotion thresholds for Fixel Launcher items.
 * Holding past [DEFAULT_HOLD_TO_DRAG_READY_MS] enables immediate drag once the pointer moves
 * beyond drag slop; remaining stationary until [DEFAULT_HOLD_TO_MENU_MS] (1 second) opens
 * the item's option menu while the finger is still down rather than waiting for release.
 * Widgets use slightly faster thresholds ([WIDGET_HOLD_TO_DRAG_READY_MS] / [WIDGET_HOLD_TO_MENU_MS])
 * so the resize frame and action menu feel snappy.
 */
object FixelGestureTimings {
    const val DEFAULT_HOLD_TO_DRAG_READY_MS: Long = 350L
    const val DEFAULT_HOLD_TO_MENU_MS: Long = 1000L
    const val DRAWER_HOLD_TO_DRAG_READY_MS: Long = 650L
    const val DRAWER_HOLD_TO_MENU_MS: Long = 1150L
    const val WIDGET_HOLD_TO_DRAG_READY_MS: Long = 220L
    const val WIDGET_HOLD_TO_MENU_MS: Long = 620L
}

suspend fun PointerInputScope.detectFixelItemGestures(
    dragEnabled: Boolean,
    holdToDragReadyMs: Long = FixelGestureTimings.DEFAULT_HOLD_TO_DRAG_READY_MS,
    holdToMenuMs: Long = FixelGestureTimings.DEFAULT_HOLD_TO_MENU_MS,
    dragSlopPx: Float,
    touchSlopPx: Float = viewConfiguration.touchSlop,
    blockChildClicksAfterHoldReady: Boolean = false,
    toWindowOffset: (Offset) -> Offset = { it },
    onHoldReady: (() -> Unit)? = null,
    onHoldCancelled: (() -> Unit)? = null,
    onOptionMenuHold: () -> Unit,
    onDragStart: ((Offset) -> Unit)? = null,
    onDragMove: ((Offset) -> Unit)? = null,
    onDragEnd: ((Offset) -> Unit)? = null,
    onDragCancel: (() -> Unit)? = null
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val pointerId = down.id
        val downLocal = down.position
        var dragStarted = false
        var lastWinPos = toWindowOffset(downLocal)

        // Phase 1: Confirm stationary hold past holdToDragReadyMs before claiming the gesture.
        var phase1Aborted = false
        val reachedHoldReady = withTimeoutOrNull(holdToDragReadyMs) {
            while (true) {
                val event = awaitPointerEvent()
                val pressedCount = event.changes.count { it.pressed }
                val change = event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
                if (change == null || !change.pressed || change.changedToUpIgnoreConsumed() || change.isConsumed || pressedCount > 1) {
                    phase1Aborted = true
                    break
                }
                if ((change.position - downLocal).getDistance() > touchSlopPx) {
                    phase1Aborted = true
                    break
                }
            }
            false
        } ?: true

        if (phase1Aborted || !reachedHoldReady) {
            return@awaitEachGesture
        }

        // Phase 2: Wait up to holdToMenuMs total hold while watching for drag movement.
        // When blockChildClicksAfterHoldReady is enabled (e.g. Calendar/widgets with inner clickables),
        // intercept in PointerEventPass.Initial so child clickables never fire on release.
        val interceptPass = if (blockChildClicksAfterHoldReady) {
            PointerEventPass.Initial
        } else {
            PointerEventPass.Main
        }
        onHoldReady?.invoke()
        val remainingMenuMs = (holdToMenuMs - holdToDragReadyMs).coerceAtLeast(100L)
        var endedBeforeMenu = false
        val reachedMenuThreshold = try {
            withTimeoutOrNull(remainingMenuMs) {
                while (true) {
                    val event = awaitPointerEvent(pass = interceptPass)
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
                    if (change == null || !change.pressed || change.changedToUpIgnoreConsumed()) {
                        if (blockChildClicksAfterHoldReady) {
                            event.changes.forEach { it.consume() }
                        } else {
                            change?.consume()
                        }
                        endedBeforeMenu = true
                        break
                    }
                    val distance = (change.position - downLocal).getDistance()
                    if (dragEnabled && distance >= dragSlopPx) {
                        dragStarted = true
                        lastWinPos = toWindowOffset(change.position)
                        if (blockChildClicksAfterHoldReady) {
                            event.changes.forEach { it.consume() }
                        } else {
                            change.consume()
                        }
                        onDragStart?.invoke(lastWinPos)
                        break
                    } else if (!dragEnabled && distance > touchSlopPx) {
                        endedBeforeMenu = true
                        break
                    }
                }
                false
            } ?: true
        } catch (cancel: CancellationException) {
            onHoldCancelled?.invoke()
            throw cancel
        }

        if (endedBeforeMenu) {
            onHoldCancelled?.invoke()
            return@awaitEachGesture
        }

        if (reachedMenuThreshold && !dragStarted) {
            // Stationary hold threshold reached: show option menu immediately before release
            // and drain remaining events on Initial pass so inner child clickables cannot fire.
            onHoldCancelled?.invoke()
            onOptionMenuHold()
            while (true) {
                val event = awaitPointerEvent(pass = interceptPass)
                var anyPressed = false
                for (c in event.changes) {
                    c.consume()
                    if (c.pressed) anyPressed = true
                }
                if (!anyPressed) break
            }
            return@awaitEachGesture
        }

        // Phase 3: Active drag tracking until release or cancellation.
        if (dragStarted) {
            try {
                while (true) {
                    val event = awaitPointerEvent(pass = interceptPass)
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
                    if (change == null) {
                        onDragCancel?.invoke()
                        break
                    }
                    if (!change.pressed || change.changedToUpIgnoreConsumed()) {
                        lastWinPos = toWindowOffset(change.position)
                        change.consume()
                        onDragEnd?.invoke(lastWinPos)
                        break
                    }
                    change.consume()
                    lastWinPos = toWindowOffset(change.position)
                    onDragMove?.invoke(lastWinPos)
                }
            } catch (cancel: CancellationException) {
                onDragCancel?.invoke()
                throw cancel
            }
        }
    }
}
