package com.redwooddigital.callshield.screening

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockedCallAlertPolicyTest {

    private fun flags(
        rejectCall: Boolean = false,
        silenceCall: Boolean = false,
        skipNotification: Boolean = false,
    ) = ScreeningResponseFlags(
        disallowCall = rejectCall,
        rejectCall = rejectCall,
        silenceCall = silenceCall,
        skipCallLog = false,
        skipNotification = skipNotification,
    )

    @Test
    fun rejectedBlocklistCall_postsBlocklistAlert() {
        val alert = BlockedCallAlertPolicy.alertFor(
            rawNumber = "+15551234567",
            flags = flags(rejectCall = true),
            rule = BlockRule.NUMBER_LIST,
            alertsEnabled = true,
        )

        assertEquals(BlockedCallAlertPolicy.TITLE, alert?.title)
        assertEquals(
            "+15551234567 is on your blocklist. Ignore any voicemail from them.",
            alert?.body,
        )
    }

    @Test
    fun silencedCall_alsoCountsAsBlockedAndAlerts() {
        val alert = BlockedCallAlertPolicy.alertFor(
            rawNumber = "+15551234567",
            flags = flags(silenceCall = true),
            rule = BlockRule.NUMBER_LIST,
            alertsEnabled = true,
        )

        assertTrue(alert != null)
    }

    @Test
    fun spamRuleBlock_usesSpamCopy() {
        val alert = BlockedCallAlertPolicy.alertFor(
            rawNumber = "+15557654321",
            flags = flags(rejectCall = true),
            rule = BlockRule.NEIGHBOR_SPOOF,
            alertsEnabled = true,
        )

        assertEquals(
            "+15557654321 was blocked by your spam rules. Ignore any voicemail from them.",
            alert?.body,
        )
    }

    @Test
    fun allowedCall_returnsNull() {
        val alert = BlockedCallAlertPolicy.alertFor(
            rawNumber = "+15551234567",
            flags = flags(),
            rule = BlockRule.NONE,
            alertsEnabled = true,
        )

        assertNull(alert)
    }

    @Test
    fun alertsDisabled_returnsNull() {
        val alert = BlockedCallAlertPolicy.alertFor(
            rawNumber = "+15551234567",
            flags = flags(rejectCall = true),
            rule = BlockRule.NUMBER_LIST,
            alertsEnabled = false,
        )

        assertNull(alert)
    }

    @Test
    fun skipNotificationSuppressesAlert() {
        val alert = BlockedCallAlertPolicy.alertFor(
            rawNumber = "+15551234567",
            flags = flags(rejectCall = true, skipNotification = true),
            rule = BlockRule.NUMBER_LIST,
            alertsEnabled = true,
        )

        assertNull(alert)
    }

    @Test
    fun blankOrMissingNumber_fallsBackToThisCaller() {
        val blank = BlockedCallAlertPolicy.alertFor(
            rawNumber = "  ",
            flags = flags(rejectCall = true),
            rule = BlockRule.WITHHELD,
            alertsEnabled = true,
        )
        val missing = BlockedCallAlertPolicy.alertFor(
            rawNumber = null,
            flags = flags(rejectCall = true),
            rule = BlockRule.WITHHELD,
            alertsEnabled = true,
        )

        assertEquals(
            "This caller was blocked by your spam rules. Ignore any voicemail from them.",
            blank?.body,
        )
        assertEquals(missing?.body, blank?.body)
    }
}
