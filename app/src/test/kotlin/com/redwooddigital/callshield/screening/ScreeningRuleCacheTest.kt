package com.redwooddigital.callshield.screening

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreeningRuleCacheTest {
    @After
    fun reset() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets.EMPTY)
    }

    @Test
    fun refreshFromEditMakesBlockDecisionImmediatelyAvailable() {
        var storedRules = ScreeningRuleSets.EMPTY

        storedRules = ScreeningRuleSets(blockedNumbers = setOf("+1 (555) 123-4567"))
        ScreeningRuleCache.refreshFrom { storedRules }

        assertTrue(BlockDecider.shouldBlock("+15551234567"))
    }

    @Test
    fun refreshFromStartupSnapshotWarmsDeciderBeforeScreeningDecision() {
        val startupRules = ScreeningRuleSets(blockedNumbers = setOf("+12405550199"))

        ScreeningRuleCache.refreshFrom { startupRules }

        assertTrue(BlockDecider.shouldBlock("2405550199"))
        assertFalse(BlockDecider.shouldBlock("+12405550200"))
    }
}
