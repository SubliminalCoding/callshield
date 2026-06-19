package com.redwooddigital.callshield.screening

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockDeciderTest {

    @After
    fun reset() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets.EMPTY)
    }

    @Test
    fun blocksKnownNumberIgnoringFormatting() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets(blockedNumbers = setOf("+15551234567")))
        assertTrue(BlockDecider.shouldBlock("+1 (555) 123-4567"))
    }

    @Test
    fun allowsUnknownNumber() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets(blockedNumbers = setOf("+15551234567")))
        assertFalse(BlockDecider.shouldBlock("+15559999999"))
    }

    @Test
    fun allowsWhenBlocklistEmpty() {
        assertFalse(BlockDecider.shouldBlock("+15551234567"))
    }

    @Test
    fun normalizeStripsFormatting() {
        assertEquals("+15551234567", BlockDecider.normalize("+1 (555) 123-4567"))
    }

    @Test
    fun allowlistEntryWinsOverBlockedEntry() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = setOf("+15551234567"),
                allowedNumbers = setOf("+1 (555) 123-4567"),
            )
        )

        assertFalse(BlockDecider.shouldBlock("+15551234567"))
    }

    @Test
    fun ruleSetsAreNormalizedBeforeMatching() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(blockedNumbers = setOf("+1 (555) 123-4567"))
        )

        assertTrue(BlockDecider.shouldBlock("+15551234567"))
    }
}
