package com.redwooddigital.callshield.screening

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepeatCallerPolicyTest {

    private val now = 1_000_000_000L
    private val ruleBlock = BlockDecision.block(BlockRule.CONTACTS_ONLY, 50)
    private val listBlock = BlockDecision.block(BlockRule.NUMBER_LIST, 100)

    @Test
    fun keyIgnoresFormattingAndNanpCountryCode() {
        assertEquals("2405550199", RepeatCallerPolicy.keyFor("+1 (240) 555-0199"))
        assertEquals("2405550199", RepeatCallerPolicy.keyFor("240-555-0199"))
        assertEquals("442079460111", RepeatCallerPolicy.keyFor("+44 20 7946 0111"))
        assertNull(RepeatCallerPolicy.keyFor(""))
        assertNull(RepeatCallerPolicy.keyFor(null))
    }

    @Test
    fun repeatOnlyInsideTheWindow() {
        assertFalse(RepeatCallerPolicy.isRepeat(null, now))
        assertTrue(RepeatCallerPolicy.isRepeat(now - 60_000, now))
        assertTrue(RepeatCallerPolicy.isRepeat(now - RepeatCallerPolicy.WINDOW_MILLIS, now))
        assertFalse(RepeatCallerPolicy.isRepeat(now - RepeatCallerPolicy.WINDOW_MILLIS - 1, now))
        assertFalse(RepeatCallerPolicy.isRepeat(now + 5_000, now)) // clock went backwards
    }

    @Test
    fun ruleBlockIsRemembered() {
        val next = RepeatCallerPolicy.nextState(emptyMap(), "+12405550199", ruleBlock, now)
        assertEquals(mapOf("2405550199" to now), next)
    }

    @Test
    fun ownListBlockAndAllowedCallsAreNotRemembered() {
        assertEquals(emptyMap<String, Long>(), RepeatCallerPolicy.nextState(emptyMap(), "+12405550199", listBlock, now))
        assertEquals(
            emptyMap<String, Long>(),
            RepeatCallerPolicy.nextState(emptyMap(), "+12405550199", BlockDecision.ALLOWED, now),
        )
    }

    @Test
    fun letThroughClearsTheEntrySoTheNextCycleStartsFresh() {
        val state = mapOf("2405550199" to now - 30_000)
        val next = RepeatCallerPolicy.nextState(state, "2405550199", BlockDecision.REPEAT_CALLER, now)
        assertEquals(emptyMap<String, Long>(), next)
    }

    @Test
    fun expiredEntriesArePruned() {
        val state = mapOf(
            "1111111111" to now - RepeatCallerPolicy.WINDOW_MILLIS - 10,
            "2222222222" to now - 10,
        )
        val next = RepeatCallerPolicy.nextState(state, null, BlockDecision.ALLOWED, now)
        assertEquals(mapOf("2222222222" to now - 10), next)
    }

    @Test
    fun endToEndSecondCallWithinWindowRings() {
        var state = emptyMap<String, Long>()
        val number = "+44 20 7946 0111"
        fun call(at: Long): BlockDecision {
            val decision = BlockDecider.decide(
                rawNumber = number,
                ruleSets = ScreeningRuleSets.EMPTY,
                blockInternationalCalls = true,
                homeCountryCode = "1",
                letRepeatCallersThrough = true,
                isRepeatCall = RepeatCallerPolicy.isRepeat(state[RepeatCallerPolicy.keyFor(number)], at),
            )
            state = RepeatCallerPolicy.nextState(state, number, decision, at)
            return decision
        }

        assertTrue(call(now).shouldBlock)
        assertFalse(call(now + 90_000).shouldBlock)     // second try, 90 s later: rings
        assertTrue(call(now + 200_000).shouldBlock)     // third try starts a fresh cycle
        assertTrue(call(now + 200_000 + RepeatCallerPolicy.WINDOW_MILLIS + 1).shouldBlock) // too late
    }
}
