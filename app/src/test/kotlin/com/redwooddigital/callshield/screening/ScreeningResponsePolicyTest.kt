package com.redwooddigital.callshield.screening

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreeningResponsePolicyTest {
    @Test
    fun allowedCallsDoNotSetBlockingFlags() {
        val flags = ScreeningResponsePolicy.flagsFor(
            block = false,
            settings = CallHandlingSettings(
                blockedCallAction = BlockedCallAction.SILENCE,
                skipBlockedCallLog = true,
                skipBlockedCallNotification = true,
            )
        )

        assertFalse(flags.disallowCall)
        assertFalse(flags.rejectCall)
        assertFalse(flags.silenceCall)
        assertFalse(flags.skipCallLog)
        assertFalse(flags.skipNotification)
    }

    @Test
    fun defaultsRejectBlockedCallsAndKeepLogAndNotification() {
        val flags = ScreeningResponsePolicy.flagsFor(
            block = true,
            settings = CallHandlingSettings(),
        )

        assertTrue(flags.disallowCall)
        assertTrue(flags.rejectCall)
        assertFalse(flags.silenceCall)
        assertFalse(flags.skipCallLog)
        assertFalse(flags.skipNotification)
    }

    @Test
    fun silenceModeSilencesBlockedCallsWithoutDisallowingOrRejecting() {
        val flags = ScreeningResponsePolicy.flagsFor(
            block = true,
            settings = CallHandlingSettings(blockedCallAction = BlockedCallAction.SILENCE),
        )

        assertFalse(flags.disallowCall)
        assertFalse(flags.rejectCall)
        assertTrue(flags.silenceCall)
    }

    @Test
    fun skipTogglesApplyToRejectedBlockedCalls() {
        val flags = ScreeningResponsePolicy.flagsFor(
            block = true,
            settings = CallHandlingSettings(
                skipBlockedCallLog = true,
                skipBlockedCallNotification = true,
            )
        )

        assertTrue(flags.skipCallLog)
        assertTrue(flags.skipNotification)
    }

    @Test
    fun skipTogglesDoNotApplyToSilencedCalls() {
        val flags = ScreeningResponsePolicy.flagsFor(
            block = true,
            settings = CallHandlingSettings(
                blockedCallAction = BlockedCallAction.SILENCE,
                skipBlockedCallLog = true,
                skipBlockedCallNotification = true,
            )
        )

        assertFalse(flags.skipCallLog)
        assertFalse(flags.skipNotification)
    }
}
