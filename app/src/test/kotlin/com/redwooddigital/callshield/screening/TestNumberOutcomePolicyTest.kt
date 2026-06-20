package com.redwooddigital.callshield.screening

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TestNumberOutcomePolicyTest {

    @Test
    fun blocklistMatch_describesBlock() {
        val outcome = TestNumberOutcomePolicy.describe(BlockDecision.block(BlockRule.NUMBER_LIST, 100))

        assertTrue(outcome.wouldBlock)
        assertEquals("Would block this call", outcome.headline)
        assertEquals("Matches a number on your blocklist.", outcome.detail)
    }

    @Test
    fun prefixMatch_describesBlock() {
        val outcome = TestNumberOutcomePolicy.describe(BlockDecision.block(BlockRule.PREFIX, 80))

        assertTrue(outcome.wouldBlock)
        assertEquals("Matches a blocked area or country code.", outcome.detail)
    }

    @Test
    fun withheldRule_describesSpamBlock() {
        val outcome = TestNumberOutcomePolicy.describe(BlockDecision.block(BlockRule.WITHHELD, 70))

        assertTrue(outcome.wouldBlock)
        assertEquals("Hidden caller — blocked by your spam rules.", outcome.detail)
    }

    @Test
    fun neighborSpoofRule_describesBlock() {
        val outcome = TestNumberOutcomePolicy.describe(BlockDecision.block(BlockRule.NEIGHBOR_SPOOF, 60))

        assertEquals("Looks like a lookalike local number.", outcome.detail)
    }

    @Test
    fun failedVerificationRule_describesBlock() {
        val outcome = TestNumberOutcomePolicy.describe(BlockDecision.block(BlockRule.FAILED_VERIFICATION, 60))

        assertEquals("Failed the carrier's caller-ID check.", outcome.detail)
    }

    @Test
    fun contactsOnlyRule_describesBlock() {
        val outcome = TestNumberOutcomePolicy.describe(BlockDecision.block(BlockRule.CONTACTS_ONLY, 50))

        assertTrue(outcome.wouldBlock)
        assertEquals("Not in your contacts (contacts-only mode is on).", outcome.detail)
    }

    @Test
    fun quietHoursRule_describesBlock() {
        val outcome = TestNumberOutcomePolicy.describe(BlockDecision.block(BlockRule.QUIET_HOURS, 55))

        assertTrue(outcome.wouldBlock)
        assertEquals("Blocked by your quiet-hours schedule.", outcome.detail)
    }

    @Test
    fun allowlist_describesRing() {
        val outcome = TestNumberOutcomePolicy.describe(BlockDecision.ALLOWLIST)

        assertFalse(outcome.wouldBlock)
        assertEquals("Would let this call ring", outcome.headline)
        assertEquals("Always allowed — it's on your allow list.", outcome.detail)
    }

    @Test
    fun noMatch_describesRing() {
        val outcome = TestNumberOutcomePolicy.describe(BlockDecision.ALLOWED)

        assertFalse(outcome.wouldBlock)
        assertEquals("Would let this call ring", outcome.headline)
        assertEquals("No rule matched, so it would ring normally.", outcome.detail)
    }
}
