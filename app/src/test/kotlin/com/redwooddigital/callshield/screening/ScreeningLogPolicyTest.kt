package com.redwooddigital.callshield.screening

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreeningLogPolicyTest {
    @Test
    fun releaseInfoMessageOmitsCallerIdentifiers() {
        val message = ScreeningLogPolicy.infoMessage(
            handle = "tel:+15551234567",
            number = "+15551234567",
            callerVerificationStatus = CallerVerificationStatus.UNKNOWN,
            decision = BlockDecision.ALLOWED,
            ruleSummary = "blocked=0",
            includeCallerIdentifiers = false,
        )

        assertFalse(message.contains("+15551234567"))
        assertFalse(message.contains("handle="))
        assertFalse(message.contains("number="))
        assertTrue(message.contains("block=false"))
    }

    @Test
    fun debugInfoMessageCanIncludeCallerIdentifiers() {
        val message = ScreeningLogPolicy.infoMessage(
            handle = "tel:+15551234567",
            number = "+15551234567",
            callerVerificationStatus = CallerVerificationStatus.UNKNOWN,
            decision = BlockDecision.ALLOWED,
            ruleSummary = "blocked=0",
            includeCallerIdentifiers = true,
        )

        assertTrue(message.contains("handle=tel:+15551234567"))
        assertTrue(message.contains("number=+15551234567"))
    }
}
