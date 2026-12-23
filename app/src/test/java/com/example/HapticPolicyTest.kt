package com.example

import com.example.ui.components.FixelHapticEvent
import com.example.ui.components.HapticPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticPolicyTest {

    @Test
    fun `allowed events trigger when both app toggle and system touch feedback are enabled`() {
        val expectedAllowed = listOf(
            FixelHapticEvent.SWIPE_OPEN_DRAWER,
            FixelHapticEvent.LONG_PRESS_EMPTY_HOME,
            FixelHapticEvent.LONG_PRESS_HOME_ITEM,
            FixelHapticEvent.LONG_PRESS_WIDGET,
            FixelHapticEvent.LONG_PRESS_ANYWHERE,
            FixelHapticEvent.ENTER_DRAG_OR_EDIT_MODE
        )
        expectedAllowed.forEach { event ->
            assertTrue(
                "Expected $event to be allowed",
                HapticPolicy.shouldTrigger(
                    event = event,
                    appHapticsEnabled = true,
                    systemTouchFeedbackEnabled = true
                )
            )
        }
    }

    @Test
    fun `blocked UI interactions never trigger regardless of settings`() {
        val expectedBlocked = listOf(
            FixelHapticEvent.SWIPE_TO_FEED,
            FixelHapticEvent.SWIPE_PREVIOUS_HOME_PAGE,
            FixelHapticEvent.APP_LAUNCH_TAP,
            FixelHapticEvent.ORDINARY_BUTTON_TAP,
            FixelHapticEvent.ORDINARY_SCROLL,
            FixelHapticEvent.ORDINARY_SWIPE,
            FixelHapticEvent.SETTINGS_INTERACTION,
            FixelHapticEvent.DRAG_POINTER_MOVE
        )
        expectedBlocked.forEach { event ->
            assertFalse(HapticPolicy.isEventAllowed(event))
            assertFalse(
                "Blocked event $event must not trigger",
                HapticPolicy.shouldTrigger(
                    event = event,
                    appHapticsEnabled = true,
                    systemTouchFeedbackEnabled = true
                )
            )
        }
    }

    @Test
    fun `disabling launcher toggle or system touch feedback suppresses all haptics`() {
        FixelHapticEvent.entries.forEach { event ->
            assertFalse(
                HapticPolicy.shouldTrigger(
                    event = event,
                    appHapticsEnabled = false,
                    systemTouchFeedbackEnabled = true
                )
            )
            assertFalse(
                HapticPolicy.shouldTrigger(
                    event = event,
                    appHapticsEnabled = true,
                    systemTouchFeedbackEnabled = false
                )
            )
        }
    }
}
