package com.redwooddigital.callshield.screening

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockedCallActionPolicyTest {

    @Test
    fun hiddenCallerGetsNoButtons() {
        assertEquals(emptyList<BlockedCallQuickAction>(), BlockedCallActionPolicy.actionsFor(null, BlockRule.WITHHELD))
        assertEquals(emptyList<BlockedCallQuickAction>(), BlockedCallActionPolicy.actionsFor("  ", BlockRule.CONTACTS_ONLY))
    }

    @Test
    fun blocklistedNumberOnlyOffersAllow() {
        assertEquals(
            listOf(BlockedCallQuickAction.ALLOW),
            BlockedCallActionPolicy.actionsFor("+12405550199", BlockRule.NUMBER_LIST),
        )
        assertEquals(
            listOf(BlockedCallQuickAction.ALLOW),
            BlockedCallActionPolicy.actionsFor("+12405550199", BlockRule.PREFIX),
        )
    }

    @Test
    fun ruleBlockedNumberOffersAllowAndAlwaysBlock() {
        listOf(
            BlockRule.CONTACTS_ONLY,
            BlockRule.INTERNATIONAL,
            BlockRule.QUIET_HOURS,
            BlockRule.NEIGHBOR_SPOOF,
            BlockRule.FAILED_VERIFICATION,
        ).forEach { rule ->
            assertEquals(
                listOf(BlockedCallQuickAction.ALLOW, BlockedCallQuickAction.ALWAYS_BLOCK),
                BlockedCallActionPolicy.actionsFor("+12405550199", rule),
            )
        }
    }

    @Test
    fun alertMentionsRepeatCallOnlyForRuleBlocks() {
        val flags = ScreeningResponseFlags(
            disallowCall = true,
            rejectCall = true,
            silenceCall = false,
            skipCallLog = false,
            skipNotification = false,
        )
        val ruleAlert = BlockedCallAlertPolicy.alertFor(
            rawNumber = "+442079460111",
            flags = flags,
            rule = BlockRule.INTERNATIONAL,
            alertsEnabled = true,
            repeatCallersCanRetry = true,
        )!!
        assertTrue(ruleAlert.body.contains("outside your country"))
        assertTrue(ruleAlert.body.contains("call again within 3 minutes"))

        val listAlert = BlockedCallAlertPolicy.alertFor(
            rawNumber = "+442079460111",
            flags = flags,
            rule = BlockRule.NUMBER_LIST,
            alertsEnabled = true,
            repeatCallersCanRetry = true,
        )!!
        assertFalse(listAlert.body.contains("call again"))
    }
}
