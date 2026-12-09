package com.redwooddigital.callshield.screening

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

/** Repeat callers, only-my-country, and community-list precedence (0.1.1). */
class NewRulesBlockDeciderTest {

    private val empty = ScreeningRuleSets.EMPTY

    // --- Only ring calls from my country ---

    @Test
    fun internationalDetectionHandlesPlusAndExitPrefixes() {
        assertTrue(BlockDecider.isInternational("+44 20 7946 0111", "1"))
        assertTrue(BlockDecider.isInternational("011 44 20 7946 0111", "1"))
        assertTrue(BlockDecider.isInternational("0033 1 23 45 67 89", "44"))
        assertFalse(BlockDecider.isInternational("+1 240 555 0199", "1"))
        assertFalse(BlockDecider.isInternational("(240) 555-0199", "1"))
        assertFalse(BlockDecider.isInternational("12405550199", "1"))
        assertFalse(BlockDecider.isInternational("020 7946 0111", "44"))
        assertFalse(BlockDecider.isInternational("+44 20 7946 0111", "+44"))
    }

    @Test
    fun unknownHomeCountryNeverCountsAsInternational() {
        assertFalse(BlockDecider.isInternational("+44 20 7946 0111", ""))
        val decision = BlockDecider.decide(
            rawNumber = "+442079460111",
            ruleSets = empty,
            blockInternationalCalls = true,
            homeCountryCode = "",
        )
        assertFalse(decision.shouldBlock)
    }

    @Test
    fun blocksForeignCallerWhenEnabled() {
        val decision = BlockDecider.decide(
            rawNumber = "+442079460111",
            ruleSets = empty,
            blockInternationalCalls = true,
            homeCountryCode = "1",
        )
        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.INTERNATIONAL, decision.rule)
    }

    @Test
    fun foreignCallerRingsWhenRuleIsOff() {
        val decision = BlockDecider.decide(
            rawNumber = "+442079460111",
            ruleSets = empty,
            blockInternationalCalls = false,
            homeCountryCode = "1",
        )
        assertFalse(decision.shouldBlock)
    }

    @Test
    fun savedContactAbroadStillRings() {
        val rules = ScreeningRuleSets(blockedNumbers = emptySet(), contactNumbers = setOf("+442079460111"))
        val decision = BlockDecider.decide(
            rawNumber = "+44 20 7946 0111",
            ruleSets = rules,
            blockInternationalCalls = true,
            homeCountryCode = "1",
        )
        assertFalse(decision.shouldBlock)
    }

    @Test
    fun allowedCountryCodeBeatsInternationalRule() {
        val rules = ScreeningRuleSets(blockedNumbers = emptySet(), allowedPrefixes = setOf("+44"))
        val decision = BlockDecider.decide(
            rawNumber = "+442079460111",
            ruleSets = rules,
            blockInternationalCalls = true,
            homeCountryCode = "1",
        )
        assertFalse(decision.shouldBlock)
        assertEquals(BlockRule.ALLOWLIST, decision.rule)
    }

    // --- Repeat callers ---

    @Test
    fun repeatCallBypassesRuleBasedBlock() {
        val first = BlockDecider.decide(
            rawNumber = "+442079460111",
            ruleSets = empty,
            blockInternationalCalls = true,
            homeCountryCode = "1",
            letRepeatCallersThrough = true,
            isRepeatCall = false,
        )
        assertTrue(first.shouldBlock)

        val second = BlockDecider.decide(
            rawNumber = "+442079460111",
            ruleSets = empty,
            blockInternationalCalls = true,
            homeCountryCode = "1",
            letRepeatCallersThrough = true,
            isRepeatCall = true,
        )
        assertFalse(second.shouldBlock)
        assertEquals(BlockRule.REPEAT_CALLER, second.rule)
    }

    @Test
    fun repeatCallBypassesContactsOnlyAndQuietHours() {
        val contactsOnly = ScreeningRuleSets(blockedNumbers = emptySet(), contactsOnlyMode = true)
        assertFalse(
            BlockDecider.decide(
                rawNumber = "+12405550199",
                ruleSets = contactsOnly,
                letRepeatCallersThrough = true,
                isRepeatCall = true,
            ).shouldBlock
        )

        val quiet = QuietHoursSchedule(
            enabled = true,
            policy = QuietHoursPolicy.BLOCK_EVERYONE_EXCEPT_ALLOWLIST,
            windows = listOf(QuietHoursWindow(days = DayOfWeek.values().toSet(), startMinuteOfDay = 0, endMinuteOfDay = 1439)),
        )
        assertFalse(
            BlockDecider.decide(
                rawNumber = "+12405550199",
                ruleSets = empty,
                quietHoursSchedule = quiet,
                currentTime = LocalDateTime.of(2026, 12, 9, 12, 0),
                letRepeatCallersThrough = true,
                isRepeatCall = true,
            ).shouldBlock
        )
    }

    @Test
    fun repeatCallNeverBypassesTheUsersOwnLists() {
        val blocked = ScreeningRuleSets(blockedNumbers = setOf("+12405550199"))
        val viaNumber = BlockDecider.decide(
            rawNumber = "+12405550199",
            ruleSets = blocked,
            letRepeatCallersThrough = true,
            isRepeatCall = true,
        )
        assertTrue(viaNumber.shouldBlock)
        assertEquals(BlockRule.NUMBER_LIST, viaNumber.rule)

        val prefix = ScreeningRuleSets(blockedNumbers = emptySet(), blockedPrefixes = setOf("+1240"))
        assertTrue(
            BlockDecider.decide(
                rawNumber = "+12405550199",
                ruleSets = prefix,
                letRepeatCallersThrough = true,
                isRepeatCall = true,
            ).shouldBlock
        )

        val community = ScreeningRuleSets(blockedNumbers = emptySet(), communityBlockedNumbers = setOf("+12405550199"))
        assertTrue(
            BlockDecider.decide(
                rawNumber = "+12405550199",
                ruleSets = community,
                letRepeatCallersThrough = true,
                isRepeatCall = true,
            ).shouldBlock
        )
    }

    @Test
    fun repeatCallIgnoredWhenSettingIsOff() {
        val contactsOnly = ScreeningRuleSets(blockedNumbers = emptySet(), contactsOnlyMode = true)
        assertTrue(
            BlockDecider.decide(
                rawNumber = "+12405550199",
                ruleSets = contactsOnly,
                letRepeatCallersThrough = false,
                isRepeatCall = true,
            ).shouldBlock
        )
    }

    @Test
    fun hiddenCallerCanNeverBeARepeatCaller() {
        val decision = BlockDecider.decide(
            rawNumber = "",
            ruleSets = empty,
            blockWithheldNumbers = true,
            letRepeatCallersThrough = true,
            isRepeatCall = true,
        )
        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.WITHHELD, decision.rule)
    }

    // --- Community list ranks below the user's own allowlist ---

    @Test
    fun communityListBlocksButAllowlistOverridesIt() {
        val community = ScreeningRuleSets(blockedNumbers = emptySet(), communityBlockedNumbers = setOf("+12405550199"))
        val blocked = BlockDecider.decide(rawNumber = "2405550199", ruleSets = community)
        assertTrue(blocked.shouldBlock)
        assertEquals(BlockRule.NUMBER_LIST, blocked.rule)

        val allowed = BlockDecider.decide(
            rawNumber = "2405550199",
            ruleSets = community.copy(allowedNumbers = setOf("+12405550199")),
        )
        assertFalse(allowed.shouldBlock)
        assertEquals(BlockRule.ALLOWLIST, allowed.rule)
    }

    @Test
    fun ownBlocklistStillBeatsAllowlist() {
        val rules = ScreeningRuleSets(
            blockedNumbers = setOf("+12405550199"),
            allowedNumbers = setOf("+12405550199"),
        )
        assertTrue(BlockDecider.decide(rawNumber = "+12405550199", ruleSets = rules).shouldBlock)
    }
}
