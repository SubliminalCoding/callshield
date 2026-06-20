package com.redwooddigital.callshield.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityCallbackGateTest {
    @Test
    fun callbacksRunBeforeDestroyAndAreSkippedAfterDestroy() {
        val gate = ActivityCallbackGate()
        var callbackCount = 0

        assertTrue(gate.isAlive)
        assertTrue(gate.runIfAlive { callbackCount++ })

        gate.markDestroyed()

        assertFalse(gate.isAlive)
        assertFalse(gate.runIfAlive { callbackCount++ })
        assertEquals(1, callbackCount)
    }
}
