package com.redwooddigital.callshield.ui

import com.redwooddigital.callshield.screening.QuietHoursSchedule
import com.redwooddigital.callshield.screening.QuietHoursWindow
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpamProtectionSummaryPolicyTest {
    @Test
    fun quietHoursWithoutWindowsDoesNotCountAsActive() {
        val count = SpamProtectionSummaryPolicy.activeRuleCount(
            autoBlockFailedVerification = false,
            blockWithheldNumbers = false,
            blockNeighborSpoofNumbers = false,
            quietHoursSchedule = QuietHoursSchedule(enabled = true),
            blockedPrefixCount = 0,
            allowedPrefixCount = 0,
        )

        assertEquals(0, count)
    }

    @Test
    fun quietHoursWithWindowCountsAsActive() {
        val count = SpamProtectionSummaryPolicy.activeRuleCount(
            autoBlockFailedVerification = false,
            blockWithheldNumbers = false,
            blockNeighborSpoofNumbers = false,
            quietHoursSchedule = QuietHoursSchedule(
                enabled = true,
                windows = listOf(
                    QuietHoursWindow(
                        days = setOf(DayOfWeek.MONDAY),
                        startMinuteOfDay = 22 * 60,
                        endMinuteOfDay = 7 * 60,
                    )
                ),
            ),
            blockedPrefixCount = 0,
            allowedPrefixCount = 0,
        )

        assertEquals(1, count)
    }

    @Test
    fun quietHoursCanOnlyBeEnabledWhenAWindowExists() {
        assertFalse(SpamProtectionSummaryPolicy.canEnableQuietHours(QuietHoursSchedule()))
        assertTrue(
            SpamProtectionSummaryPolicy.canEnableQuietHours(
                QuietHoursSchedule(
                    windows = listOf(
                        QuietHoursWindow(
                            days = setOf(DayOfWeek.MONDAY),
                            startMinuteOfDay = 22 * 60,
                            endMinuteOfDay = 7 * 60,
                        )
                    ),
                )
            )
        )
    }
}
