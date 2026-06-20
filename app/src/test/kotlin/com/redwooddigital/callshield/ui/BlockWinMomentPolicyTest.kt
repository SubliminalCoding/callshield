package com.redwooddigital.callshield.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockWinMomentPolicyTest {
    @Test
    fun celebratesOnlySuccessfulNewNumberOrRecentCallBlocks() {
        assertTrue(BlockWinMomentPolicy.shouldCelebrate(BlockWinMomentTrigger.NEW_BLOCKED_NUMBER, saved = true))
        assertTrue(BlockWinMomentPolicy.shouldCelebrate(BlockWinMomentTrigger.RECENT_CALL_BLOCKED, saved = true))

        assertFalse(BlockWinMomentPolicy.shouldCelebrate(BlockWinMomentTrigger.NEW_BLOCKED_NUMBER, saved = false))
        assertFalse(BlockWinMomentPolicy.shouldCelebrate(BlockWinMomentTrigger.EDITED_BLOCKED_NUMBER, saved = true))
        assertFalse(BlockWinMomentPolicy.shouldCelebrate(BlockWinMomentTrigger.PREFIX_BLOCKED, saved = true))
    }

    @Test
    fun pulseRespectsReducedMotion() {
        assertTrue(BlockWinMomentPolicy.shouldPulse(animationsEnabled = true, celebrate = true))
        assertFalse(BlockWinMomentPolicy.shouldPulse(animationsEnabled = false, celebrate = true))
        assertFalse(BlockWinMomentPolicy.shouldPulse(animationsEnabled = true, celebrate = false))
    }

    @Test
    fun hapticRequiresCelebrationAndEnabledPreference() {
        assertTrue(BlockWinMomentPolicy.shouldHaptic(celebrate = true, hapticsEnabled = true))
        assertFalse(BlockWinMomentPolicy.shouldHaptic(celebrate = true, hapticsEnabled = false))
        assertFalse(BlockWinMomentPolicy.shouldHaptic(celebrate = false, hapticsEnabled = true))
    }
}
