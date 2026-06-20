package com.redwooddigital.callshield.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionPolicyTest {
    @Test
    fun animationsAreDisabledWhenSystemAnimatorScaleIsZero() {
        assertFalse(CallShieldMotionPolicy.animationsEnabled(0f))
        assertTrue(CallShieldMotionPolicy.animationsEnabled(0.5f))
        assertTrue(CallShieldMotionPolicy.animationsEnabled(1f))
    }

    @Test
    fun durationsCollapseWhenAnimationsAreDisabled() {
        assertEquals(0, CallShieldMotionPolicy.durationMillis(220, animationsEnabled = false))
        assertEquals(220, CallShieldMotionPolicy.durationMillis(220, animationsEnabled = true))
    }

    @Test
    fun staggerDelayAndPressedScaleRespectMotionPreference() {
        assertEquals(160L, CallShieldMotionPolicy.staggerDelayMillis(2, 80, animationsEnabled = true))
        assertEquals(0L, CallShieldMotionPolicy.staggerDelayMillis(2, 80, animationsEnabled = false))
        assertEquals(0.985f, CallShieldMotionPolicy.pressedScale(true, true, true), 0.0001f)
        assertEquals(1f, CallShieldMotionPolicy.pressedScale(true, true, false), 0.0001f)
        assertEquals(1f, CallShieldMotionPolicy.pressedScale(true, false, true), 0.0001f)
    }

    @Test
    fun heroCountStartsAtZeroOnlyWhenMotionIsEnabled() {
        assertEquals(0, CallShieldHeroMotionPolicy.countStartValue(12, animationsEnabled = true))
        assertEquals(12, CallShieldHeroMotionPolicy.countStartValue(12, animationsEnabled = false))
        assertEquals(0, CallShieldHeroMotionPolicy.countStartValue(0, animationsEnabled = true))
        assertEquals(0, CallShieldHeroMotionPolicy.countTargetValue(-4))
    }

    @Test
    fun heroShieldBreathesOnlyWhenProtectedAndMotionIsEnabled() {
        assertTrue(CallShieldHeroMotionPolicy.shouldBreathe(isProtected = true, animationsEnabled = true))
        assertFalse(CallShieldHeroMotionPolicy.shouldBreathe(isProtected = true, animationsEnabled = false))
        assertFalse(CallShieldHeroMotionPolicy.shouldBreathe(isProtected = false, animationsEnabled = true))

        assertEquals(0.25f, CallShieldHeroMotionPolicy.glowAlpha(true, true, 0.5f), 0.0001f)
        assertEquals(0.24f, CallShieldHeroMotionPolicy.glowAlpha(true, false, 0.5f), 0.0001f)
        assertEquals(0.10f, CallShieldHeroMotionPolicy.glowAlpha(false, true, 0.5f), 0.0001f)
        assertEquals(1.0175f, CallShieldHeroMotionPolicy.shieldScale(true, true, 0.5f), 0.0001f)
        assertEquals(1f, CallShieldHeroMotionPolicy.shieldScale(false, true, 0.5f), 0.0001f)
        assertEquals(0.92f, CallShieldHeroMotionPolicy.shieldAlpha(true), 0.0001f)
        assertEquals(0.37f, CallShieldHeroMotionPolicy.shieldAlpha(false), 0.0001f)
    }
}
