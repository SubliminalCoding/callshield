package com.redwooddigital.callshield.ui

import com.redwooddigital.callshield.screening.QuietHoursPolicy
import com.redwooddigital.callshield.screening.QuietHoursSchedule
import com.redwooddigital.callshield.screening.QuietHoursWindow
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Test

class QuietHoursUiPolicyTest {
    @Test
    fun disabledPolicyChangeGetsPolicySavedMessage() {
        val previous = QuietHoursSchedule(
            enabled = false,
            policy = QuietHoursPolicy.BLOCK_UNKNOWN_CALLERS,
        )
        val updated = previous.copy(policy = QuietHoursPolicy.BLOCK_EVERYONE_EXCEPT_ALLOWLIST)

        assertEquals("Quiet-hours policy saved.", QuietHoursUiPolicy.saveMessage(previous, updated))
    }

    @Test
    fun disabledWindowChangeGetsScheduleSavedMessage() {
        val previous = QuietHoursSchedule(enabled = false)
        val updated = previous.copy(windows = listOf(window()))

        assertEquals("Quiet-hours schedule saved.", QuietHoursUiPolicy.saveMessage(previous, updated))
    }

    @Test
    fun turningEnabledScheduleOffGetsTurnedOffMessage() {
        val previous = QuietHoursSchedule(enabled = true, windows = listOf(window()))
        val updated = previous.copy(enabled = false)

        assertEquals("Quiet hours turned off.", QuietHoursUiPolicy.saveMessage(previous, updated))
    }

    @Test
    fun enabledEmptyScheduleSubtitleIsExplicit() {
        val schedule = QuietHoursSchedule(enabled = true, windows = emptyList())

        assertEquals("On - no windows", QuietHoursUiPolicy.subtitle(schedule))
    }

    @Test
    fun disabledScheduleSubtitleIsOff() {
        val schedule = QuietHoursSchedule(enabled = false, windows = listOf(window()))

        assertEquals("Off", QuietHoursUiPolicy.subtitle(schedule))
    }

    @Test
    fun activeSingleWindowSubtitleIncludesTimes() {
        val schedule = QuietHoursSchedule(enabled = true, windows = listOf(window()))

        assertEquals("On - 22:00-07:00", QuietHoursUiPolicy.subtitle(schedule))
    }

    private fun window(): QuietHoursWindow =
        QuietHoursWindow(
            days = setOf(DayOfWeek.MONDAY),
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 7 * 60,
        )
}
