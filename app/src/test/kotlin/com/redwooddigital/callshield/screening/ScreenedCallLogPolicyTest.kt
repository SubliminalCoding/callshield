package com.redwooddigital.callshield.screening

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenedCallLogPolicyTest {
    @Test
    fun allowedCallsAreRecordedWithNoRule() {
        val pending = ScreenedCallLogPolicy.pendingLog(
            rawNumber = "+1 (555) 123-4567",
            flags = ScreeningResponsePolicy.flagsFor(false, CallHandlingSettings()),
            nowEpochMillis = 123L,
        )

        requireNotNull(pending)
        assertEquals(ScreenedCallLogPolicy.DECISION_ALLOWED, pending.decision)
        assertEquals(ScreenedCallLogPolicy.RULE_NONE, pending.rule)
        assertEquals("+15551234567", pending.normalizedNumber)
        assertEquals(123L, pending.screenedAtEpochMillis)
    }

    @Test
    fun rejectedBlockedCallsAreRecordedWithNumberListRule() {
        val pending = ScreenedCallLogPolicy.pendingLog(
            rawNumber = "+15551234567",
            flags = ScreeningResponsePolicy.flagsFor(true, CallHandlingSettings()),
            nowEpochMillis = 123L,
        )

        requireNotNull(pending)
        assertEquals(ScreenedCallLogPolicy.DECISION_REJECTED, pending.decision)
        assertEquals(ScreenedCallLogPolicy.RULE_NUMBER_LIST, pending.rule)
    }

    @Test
    fun rejectedSpamCallsRecordSpecificRule() {
        val pending = ScreenedCallLogPolicy.pendingLog(
            rawNumber = "+15551234567",
            flags = ScreeningResponsePolicy.flagsFor(true, CallHandlingSettings()),
            rule = BlockRule.FAILED_VERIFICATION,
            nowEpochMillis = 123L,
        )

        requireNotNull(pending)
        assertEquals(ScreenedCallLogPolicy.DECISION_REJECTED, pending.decision)
        assertEquals(BlockRule.FAILED_VERIFICATION.logKey, pending.rule)
    }

    @Test
    fun silencedBlockedCallsAreRecordedAsSilenced() {
        val pending = ScreenedCallLogPolicy.pendingLog(
            rawNumber = "+15551234567",
            flags = ScreeningResponsePolicy.flagsFor(
                true,
                CallHandlingSettings(blockedCallAction = BlockedCallAction.SILENCE),
            ),
            nowEpochMillis = 123L,
        )

        requireNotNull(pending)
        assertEquals(ScreenedCallLogPolicy.DECISION_SILENCED, pending.decision)
        assertEquals(ScreenedCallLogPolicy.RULE_NUMBER_LIST, pending.rule)
    }

    @Test
    fun skippedCallLogReturnsNoPendingLog() {
        val pending = ScreenedCallLogPolicy.pendingLog(
            rawNumber = "+15551234567",
            flags = ScreeningResponsePolicy.flagsFor(
                true,
                CallHandlingSettings(skipBlockedCallLog = true),
            ),
            nowEpochMillis = 123L,
        )

        assertNull(pending)
    }
}
