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
}
