package com.redwooddigital.callshield.ui.diagnostics

import com.redwooddigital.callshield.screening.BlockRule
import com.redwooddigital.callshield.screening.BlockDecider
import com.redwooddigital.callshield.screening.CallHandlingSettings
import com.redwooddigital.callshield.screening.CallerVerificationStatus
import com.redwooddigital.callshield.screening.QuietHoursSchedule
import com.redwooddigital.callshield.screening.QuietHoursWindow
import com.redwooddigital.callshield.screening.ScreeningRuleSets
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

class DiagnosticNumberTesterTest {
    @After
    fun reset() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets.EMPTY)
    }

    @Test
    fun usesSuppliedRuleSnapshotInsteadOfGlobalCache() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets.EMPTY)

        val outcome = DiagnosticNumberTester.test(
            rawNumber = "+15551234567",
            ruleSets = ScreeningRuleSets(blockedNumbers = setOf("+15551234567")),
            settings = CallHandlingSettings(),
        )

        assertTrue(outcome.decision.shouldBlock)
        assertEquals(BlockRule.NUMBER_LIST, outcome.decision.rule)
    }

    @Test
    fun formatsBlockedNumberOutcome() {
        val outcome = DiagnosticNumberTester.test(
            rawNumber = "(555) 123-4567",
            ruleSets = ScreeningRuleSets(blockedNumbers = setOf("+15551234567")),
            settings = CallHandlingSettings(),
        )

        assertTrue(outcome.decision.shouldBlock)
        assertEquals(BlockRule.NUMBER_LIST, outcome.decision.rule)
        assertEquals("5551234567", outcome.normalizedNumber)
        assertEquals("Would BLOCK", outcome.headline)
        assertEquals("matches blocklist (number)", outcome.detail)
    }

    @Test
    fun blockedNumberBeatsAllowlist() {
        // Block-wins precedence (decided 2026-06-20): a number on BOTH lists blocks.
        val outcome = DiagnosticNumberTester.test(
            rawNumber = "+1 555 123 4567",
            ruleSets = ScreeningRuleSets(
                blockedNumbers = setOf("+15551234567"),
                allowedNumbers = setOf("5551234567"),
            ),
            settings = CallHandlingSettings(),
        )

        assertTrue(outcome.decision.shouldBlock)
        assertEquals(BlockRule.NUMBER_LIST, outcome.decision.rule)
        assertEquals("Would BLOCK", outcome.headline)
        assertEquals("matches blocklist (number)", outcome.detail)
    }

    @Test
    fun unmatchedNumberRings() {
        val outcome = DiagnosticNumberTester.test(
            rawNumber = "+15559876543",
            ruleSets = ScreeningRuleSets(blockedNumbers = setOf("+15551234567")),
            settings = CallHandlingSettings(),
        )

        assertFalse(outcome.decision.shouldBlock)
        assertEquals(BlockRule.NONE, outcome.decision.rule)
        assertEquals("not matched", outcome.detail)
    }

    @Test
    fun prefixRuleExplainsBlock() {
        val outcome = DiagnosticNumberTester.test(
            rawNumber = "+44 20 7946 0111",
            ruleSets = ScreeningRuleSets(
                blockedNumbers = emptySet(),
                blockedPrefixes = setOf("+44"),
            ),
            settings = CallHandlingSettings(),
        )

        assertTrue(outcome.decision.shouldBlock)
        assertEquals(BlockRule.PREFIX, outcome.decision.rule)
        assertEquals("matches blocklist (area or country code)", outcome.detail)
    }

    @Test
    fun failedVerificationUsesSettings() {
        val outcome = DiagnosticNumberTester.test(
            rawNumber = "+15559876543",
            ruleSets = ScreeningRuleSets.EMPTY,
            settings = CallHandlingSettings(autoBlockFailedVerification = true),
            callerVerificationStatus = CallerVerificationStatus.FAILED,
        )

        assertTrue(outcome.decision.shouldBlock)
        assertEquals(BlockRule.FAILED_VERIFICATION, outcome.decision.rule)
        assertEquals("failed caller-ID check", outcome.detail)
    }

    @Test
    fun quietHoursRuleExplainsBlock() {
        val outcome = DiagnosticNumberTester.test(
            rawNumber = "+15559876543",
            ruleSets = ScreeningRuleSets.EMPTY,
            settings = CallHandlingSettings(
                quietHoursSchedule = QuietHoursSchedule(
                    enabled = true,
                    windows = listOf(
                        QuietHoursWindow(
                            days = setOf(DayOfWeek.MONDAY),
                            startMinuteOfDay = 22 * 60,
                            endMinuteOfDay = 7 * 60,
                        )
                    ),
                )
            ),
            currentTime = LocalDateTime.of(2026, 6, 22, 23, 0),
        )

        assertTrue(outcome.decision.shouldBlock)
        assertEquals(BlockRule.QUIET_HOURS, outcome.decision.rule)
        assertEquals("matches quiet-hours schedule", outcome.detail)
    }
}
