package com.redwooddigital.callshield.screening

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallShieldScreeningServiceTest {

    @After
    fun reset() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets.EMPTY)
    }

    @Test
    fun blockedNumberBuildsRejectingCallResponse() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(blockedNumbers = setOf("+15551234567"))
        )

        val response = CallShieldScreeningService.buildResponseForScreenedNumber(
            number = "+1 (555) 123-4567",
            settings = CallHandlingSettings(),
        )

        assertTrue(response.getDisallowCall())
        assertTrue(response.getRejectCall())
        assertFalse(response.getSilenceCall())
        assertFalse(response.getSkipCallLog())
        assertFalse(response.getSkipNotification())
    }

    @Test
    fun allowedNumberBuildsNonBlockingCallResponse() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(blockedNumbers = setOf("+15551234567"))
        )

        val response = CallShieldScreeningService.buildResponseForScreenedNumber(
            number = "+15559999999",
            settings = CallHandlingSettings(
                blockedCallAction = BlockedCallAction.SILENCE,
                skipBlockedCallLog = true,
                skipBlockedCallNotification = true,
            ),
        )

        assertFalse(response.getDisallowCall())
        assertFalse(response.getRejectCall())
        assertFalse(response.getSilenceCall())
        assertFalse(response.getSkipCallLog())
        assertFalse(response.getSkipNotification())
    }

    @Test
    fun failedVerificationBuildsRejectingCallResponseWhenOptedIn() {
        val flags = CallShieldScreeningService.flagsForScreenedNumber(
            number = "+15559999999",
            settings = CallHandlingSettings(autoBlockFailedVerification = true),
            callerVerificationStatus = CallerVerificationStatus.FAILED,
        )

        assertTrue(flags.disallowCall)
        assertTrue(flags.rejectCall)
        assertFalse(flags.silenceCall)
    }

    @Test
    fun withheldNumberBuildsRejectingCallResponseWhenOptedIn() {
        val flags = CallShieldScreeningService.flagsForScreenedNumber(
            number = null,
            settings = CallHandlingSettings(blockWithheldNumbers = true),
        )

        assertTrue(flags.disallowCall)
        assertTrue(flags.rejectCall)
        assertFalse(flags.silenceCall)
    }

    @Test
    fun neighborSpoofBuildsRejectingCallResponseWhenOptedIn() {
        val flags = CallShieldScreeningService.flagsForScreenedNumber(
            number = "+15551239999",
            settings = CallHandlingSettings(
                blockNeighborSpoofNumbers = true,
                ownNumber = "+15551234567",
            ),
        )

        assertTrue(flags.disallowCall)
        assertTrue(flags.rejectCall)
        assertFalse(flags.silenceCall)
    }
}
