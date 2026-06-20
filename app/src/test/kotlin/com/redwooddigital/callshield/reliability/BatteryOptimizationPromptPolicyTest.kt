package com.redwooddigital.callshield.reliability

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryOptimizationPromptPolicyTest {
    @Test
    fun promptsWhenAppIsNotExempt() {
        assertTrue(BatteryOptimizationPromptPolicy.shouldPrompt(isIgnoringBatteryOptimizations = false))
    }

    @Test
    fun doesNotPromptWhenAppIsAlreadyExempt() {
        assertFalse(BatteryOptimizationPromptPolicy.shouldPrompt(isIgnoringBatteryOptimizations = true))
    }
}
