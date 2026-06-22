package com.redwooddigital.callshield.screening

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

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

    // --- Cross-format matching: carriers deliver caller ID inconsistently, so a
    // number stored one way must still block when it arrives in another format. ---

    @Test
    fun blocksWhenStoredE164ButIncomingHasNoCountryCode() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets(blockedNumbers = setOf("+12405550199")))
        assertTrue(BlockDecider.shouldBlock("2405550199"))      // national, no +1
        assertTrue(BlockDecider.shouldBlock("12405550199"))     // no leading +
        assertTrue(BlockDecider.shouldBlock("+1 240-555-0199")) // formatted E.164
    }

    @Test
    fun blocksWhenStoredNationalButIncomingE164() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets(blockedNumbers = setOf("2405550199")))
        assertTrue(BlockDecider.shouldBlock("+12405550199"))
        assertTrue(BlockDecider.shouldBlock("12405550199"))
    }

    @Test
    fun blocksInternationalNumberAcrossFormats() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets(blockedNumbers = setOf("+442079460111")))
        assertTrue(BlockDecider.shouldBlock("442079460111"))
    }

    @Test
    fun doesNotMatchDifferentNumberWithSharedPrefix() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets(blockedNumbers = setOf("+12405550199")))
        assertFalse(BlockDecider.shouldBlock("+12405550200"))
    }

    @Test
    fun numbersMatchHelperHandlesCountryCodeVariants() {
        assertTrue(BlockDecider.numbersMatch("+12405550199", "2405550199"))
        assertTrue(BlockDecider.numbersMatch("2405550199", "+1 (240) 555-0199"))
        assertFalse(BlockDecider.numbersMatch("+12405550199", "+12405550200"))
        assertFalse(BlockDecider.numbersMatch("", "2405550199"))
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
    fun defaultDebugRuleSummaryReportsCountsOnly() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = setOf("+15551234567"),
                allowedNumbers = setOf("+15557654321"),
                blockedPrefixes = setOf("+44"),
                allowedPrefixes = setOf("+4420"),
                contactsOnlyMode = true,
                contactNumbers = setOf("+15559876543"),
            )
        )

        val summary = BlockDecider.debugRuleSummary()

        assertEquals(
            "blocked=1 allowed=1 blockedPrefix=1 allowedPrefix=1 contacts=1 contactsOnly=true",
            summary,
        )
        assertFalse(summary.contains("+15551234567"))
        assertFalse(summary.contains("+15557654321"))
    }

    @Test
    fun debugRuleSummaryCanUseFreshRuleSnapshot() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets(blockedNumbers = emptySet()))
        val freshRules = ScreeningRuleSets(
            blockedNumbers = setOf("+15551234567"),
            allowedNumbers = setOf("+15557654321"),
        )

        val summary = BlockDecider.debugRuleSummary(freshRules)

        assertEquals(
            "blocked=1 allowed=1 blockedPrefix=0 allowedPrefix=0 contacts=0 contactsOnly=false",
            summary,
        )
    }

    @Test
    fun verboseDebugRuleSummaryIsExplicitOptIn() {
        BlockDecider.replaceRuleSets(ScreeningRuleSets(blockedNumbers = setOf("+15551234567")))

        val summary = BlockDecider.debugRuleSummary(includeRuleDetails = true)

        assertTrue(summary.contains("blockedRules=[+15551234567]"))
    }

    @Test
    fun blockedEntryWinsOverAllowlistEntry() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = setOf("+15551234567"),
                allowedNumbers = setOf("+1 (555) 123-4567"),
            )
        )

        // For a call blocker, an explicit block of a specific number wins over an
        // allowlist entry on the same number (decided 2026-06-20).
        assertTrue(BlockDecider.shouldBlock("+15551234567"))
    }

    @Test
    fun ruleSetsAreNormalizedBeforeMatching() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(blockedNumbers = setOf("+1 (555) 123-4567"))
        )

        assertTrue(BlockDecider.shouldBlock("+15551234567"))
    }

    @Test
    fun contactsOnlyModeBlocksUnknownNonContact() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = emptySet(),
                contactsOnlyMode = true,
                contactNumbers = setOf("+15551234567"),
            )
        )

        assertTrue(BlockDecider.shouldBlock("+15559999999"))
    }

    @Test
    fun contactsOnlyModeAllowsKnownContactIgnoringFormatting() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = emptySet(),
                contactsOnlyMode = true,
                contactNumbers = setOf("+1 (555) 123-4567"),
            )
        )

        assertFalse(BlockDecider.shouldBlock("+15551234567"))
    }

    @Test
    fun contactsOnlyModeAllowsExplicitAllowlistEvenWhenNotAContact() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = emptySet(),
                allowedNumbers = setOf("+15558887777"),
                contactsOnlyMode = true,
                contactNumbers = emptySet(),
            )
        )

        assertFalse(BlockDecider.shouldBlock("+15558887777"))
    }

    @Test
    fun contactsOnlyModeStillBlocksExplicitlyBlockedContact() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = setOf("+15551234567"),
                contactsOnlyMode = true,
                contactNumbers = setOf("+15551234567"),
            )
        )

        assertTrue(BlockDecider.shouldBlock("+15551234567"))
    }

    @Test
    fun contactsOnlyModeBlocksWithheldOrUnknownCaller() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = emptySet(),
                contactsOnlyMode = true,
                contactNumbers = setOf("+15551234567"),
            )
        )

        assertTrue(BlockDecider.shouldBlock(""))
    }

    @Test
    fun contactsOnlyModeOffIgnoresContactsAndAllowsUnknown() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = emptySet(),
                contactsOnlyMode = false,
                contactNumbers = setOf("+15551234567"),
            )
        )

        assertFalse(BlockDecider.shouldBlock("+15559999999"))
    }

    @Test
    fun failedVerificationIsAllowedWhenAutoBlockIsOff() {
        assertFalse(
            BlockDecider.shouldBlock(
                rawNumber = "+15559999999",
                callerVerificationStatus = CallerVerificationStatus.FAILED,
                autoBlockFailedVerification = false,
            )
        )
    }

    @Test
    fun failedVerificationBlocksWhenAutoBlockIsOn() {
        assertTrue(
            BlockDecider.shouldBlock(
                rawNumber = "+15559999999",
                callerVerificationStatus = CallerVerificationStatus.FAILED,
                autoBlockFailedVerification = true,
            )
        )
    }

    @Test
    fun allowlistWinsOverFailedVerificationAutoBlock() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = emptySet(),
                allowedNumbers = setOf("+15559999999"),
            )
        )

        assertFalse(
            BlockDecider.shouldBlock(
                rawNumber = "+15559999999",
                callerVerificationStatus = CallerVerificationStatus.FAILED,
                autoBlockFailedVerification = true,
            )
        )
    }

    @Test
    fun passedVerificationDoesNotBlockByItself() {
        assertFalse(
            BlockDecider.shouldBlock(
                rawNumber = "+15559999999",
                callerVerificationStatus = CallerVerificationStatus.PASSED,
                autoBlockFailedVerification = true,
            )
        )
    }

    @Test
    fun notVerifiedAndUnknownVerificationDoNotBlockByThemselves() {
        assertFalse(
            BlockDecider.shouldBlock(
                rawNumber = "+15559999999",
                callerVerificationStatus = CallerVerificationStatus.NOT_VERIFIED,
                autoBlockFailedVerification = true,
            )
        )
        assertFalse(
            BlockDecider.shouldBlock(
                rawNumber = "+15559999999",
                callerVerificationStatus = CallerVerificationStatus.UNKNOWN,
                autoBlockFailedVerification = true,
            )
        )
    }

    @Test
    fun allowedPrefixWinsOverFailedVerificationAutoBlock() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = emptySet(),
                allowedPrefixes = setOf("+1555"),
            )
        )

        val decision = BlockDecider.decide(
            rawNumber = "+15559999999",
            callerVerificationStatus = CallerVerificationStatus.FAILED,
            autoBlockFailedVerification = true,
        )

        assertFalse(decision.shouldBlock)
        assertEquals(BlockRule.ALLOWLIST, decision.rule)
    }

    @Test
    fun withheldCallerIsAllowedWhenToggleIsOff() {
        assertFalse(BlockDecider.shouldBlock(rawNumber = "", blockWithheldNumbers = false))
    }

    @Test
    fun withheldCallerBlocksWhenToggleIsOn() {
        assertTrue(BlockDecider.shouldBlock(rawNumber = "", blockWithheldNumbers = true))
    }

    @Test
    fun withheldToggleDoesNotBlockKnownNumberByItself() {
        assertFalse(BlockDecider.shouldBlock(rawNumber = "+15559999999", blockWithheldNumbers = true))
    }

    @Test
    fun quietHoursPrecedesWithheldCallerRule() {
        val decision = BlockDecider.decide(
            rawNumber = "",
            ruleSets = ScreeningRuleSets(blockedNumbers = emptySet()),
            blockWithheldNumbers = true,
            quietHoursSchedule = quietHours(days = setOf(DayOfWeek.MONDAY)),
            currentTime = quietTime(DayOfWeek.MONDAY, 22 * 60 + 30),
        )

        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.QUIET_HOURS, decision.rule)
    }

    @Test
    fun neighborSpoofBlocksSameAreaCodeAndPrefixWhenEnabled() {
        assertTrue(
            BlockDecider.shouldBlock(
                rawNumber = "+15551239999",
                blockNeighborSpoofNumbers = true,
                ownNumber = "+15551234567",
            )
        )
    }

    @Test
    fun neighborSpoofAllowsDifferentPrefix() {
        assertFalse(
            BlockDecider.shouldBlock(
                rawNumber = "+15559879999",
                blockNeighborSpoofNumbers = true,
                ownNumber = "+15551234567",
            )
        )
    }

    @Test
    fun neighborSpoofRequiresOptInAndOwnNumber() {
        assertFalse(
            BlockDecider.shouldBlock(
                rawNumber = "+15551239999",
                blockNeighborSpoofNumbers = false,
                ownNumber = "+15551234567",
            )
        )
        assertFalse(
            BlockDecider.shouldBlock(
                rawNumber = "+15551239999",
                blockNeighborSpoofNumbers = true,
                ownNumber = "",
            )
        )
    }

    @Test
    fun neighborSpoofUsesNanpDigitsWithOptionalCountryCode() {
        assertTrue(
            BlockDecider.shouldBlock(
                rawNumber = "(555) 123-9999",
                blockNeighborSpoofNumbers = true,
                ownNumber = "+1 (555) 123-4567",
            )
        )
    }

    @Test
    fun neighborSpoofDoesNotBlockSameSubscriberOrNonNanpNumbers() {
        assertFalse(
            BlockDecider.shouldBlock(
                rawNumber = "+15551234567",
                blockNeighborSpoofNumbers = true,
                ownNumber = "+15551234567",
            )
        )
        assertFalse(
            BlockDecider.shouldBlock(
                rawNumber = "+442071234567",
                blockNeighborSpoofNumbers = true,
                ownNumber = "+15551234567",
            )
        )
        assertFalse(
            BlockDecider.shouldBlock(
                rawNumber = "+15551239999",
                blockNeighborSpoofNumbers = true,
                ownNumber = "+442071234567",
            )
        )
    }

    @Test
    fun blockedPrefixBlocksMatchingNumber() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = emptySet(),
                blockedPrefixes = setOf("+44"),
            )
        )

        assertTrue(BlockDecider.shouldBlock("+442071234567"))
    }

    @Test
    fun allowedPrefixWinsOverBlockedPrefix() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = emptySet(),
                blockedPrefixes = setOf("+44"),
                allowedPrefixes = setOf("+4420"),
            )
        )

        assertFalse(BlockDecider.shouldBlock("+442071234567"))
        assertTrue(BlockDecider.shouldBlock("+441612345678"))
    }

    @Test
    fun exactBlockedNumberWinsOverAllowedPrefix() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = setOf("+442071234567"),
                allowedPrefixes = setOf("+4420"),
            )
        )

        assertTrue(BlockDecider.shouldBlock("+442071234567"))
    }

    @Test
    fun decisionIdentifiesNumberListRuleAndScore() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(blockedNumbers = setOf("+15551234567"))
        )

        val decision = BlockDecider.decide("+15551234567")

        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.NUMBER_LIST, decision.rule)
        assertEquals(100, decision.score)
    }

    @Test
    fun decisionIdentifiesPrefixRuleAndScore() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = emptySet(),
                blockedPrefixes = setOf("+44"),
            )
        )

        val decision = BlockDecider.decide("+441612345678")

        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.PREFIX, decision.rule)
        assertEquals(80, decision.score)
    }

    @Test
    fun decisionIdentifiesFailedVerificationRuleAndScore() {
        val decision = BlockDecider.decide(
            rawNumber = "+15559999999",
            callerVerificationStatus = CallerVerificationStatus.FAILED,
            autoBlockFailedVerification = true,
        )

        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.FAILED_VERIFICATION, decision.rule)
        assertEquals(60, decision.score)
    }

    @Test
    fun decisionIdentifiesContactsOnlyRuleAndScore() {
        BlockDecider.replaceRuleSets(
            ScreeningRuleSets(
                blockedNumbers = emptySet(),
                contactsOnlyMode = true,
                contactNumbers = emptySet(),
            )
        )

        val decision = BlockDecider.decide("+15559999999")

        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.CONTACTS_ONLY, decision.rule)
        assertEquals(50, decision.score)
    }

    @Test
    fun quietHoursBlocksNonContactInsideWindow() {
        val decision = BlockDecider.decide(
            rawNumber = "+15559999999",
            ruleSets = ScreeningRuleSets(
                blockedNumbers = emptySet(),
                contactNumbers = setOf("+15551234567"),
            ),
            quietHoursSchedule = quietHours(
                days = setOf(DayOfWeek.MONDAY),
                start = 22 * 60,
                end = 23 * 60,
            ),
            currentTime = quietTime(DayOfWeek.MONDAY, 22 * 60 + 30),
        )

        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.QUIET_HOURS, decision.rule)
        assertEquals(55, decision.score)
    }

    @Test
    fun quietHoursAllowsContactForNonContactPolicy() {
        val decision = BlockDecider.decide(
            rawNumber = "+1 (555) 123-4567",
            ruleSets = ScreeningRuleSets(
                blockedNumbers = emptySet(),
                contactNumbers = setOf("+15551234567"),
            ),
            quietHoursSchedule = quietHours(days = setOf(DayOfWeek.MONDAY)),
            currentTime = quietTime(DayOfWeek.MONDAY, 22 * 60 + 30),
        )

        assertFalse(decision.shouldBlock)
    }

    @Test
    fun quietHoursAllowsOutsideWindow() {
        val decision = BlockDecider.decide(
            rawNumber = "+15559999999",
            ruleSets = ScreeningRuleSets(blockedNumbers = emptySet()),
            quietHoursSchedule = quietHours(
                days = setOf(DayOfWeek.MONDAY),
                start = 22 * 60,
                end = 23 * 60,
            ),
            currentTime = quietTime(DayOfWeek.MONDAY, 21 * 60 + 59),
        )

        assertFalse(decision.shouldBlock)
    }

    @Test
    fun quietHoursHonorsMidnightSpanningWindow() {
        val decision = BlockDecider.decide(
            rawNumber = "+15559999999",
            ruleSets = ScreeningRuleSets(blockedNumbers = emptySet()),
            quietHoursSchedule = quietHours(
                days = setOf(DayOfWeek.MONDAY),
                start = 22 * 60,
                end = 7 * 60,
            ),
            currentTime = quietTime(DayOfWeek.TUESDAY, 2 * 60),
        )

        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.QUIET_HOURS, decision.rule)
    }

    @Test
    fun quietHoursHonorsSelectedDays() {
        val decision = BlockDecider.decide(
            rawNumber = "+15559999999",
            ruleSets = ScreeningRuleSets(blockedNumbers = emptySet()),
            quietHoursSchedule = quietHours(
                days = setOf(DayOfWeek.MONDAY),
                start = 22 * 60,
                end = 23 * 60,
            ),
            currentTime = quietTime(DayOfWeek.TUESDAY, 22 * 60 + 30),
        )

        assertFalse(decision.shouldBlock)
    }

    @Test
    fun quietHoursAllowlistOnlyBlocksContactsToo() {
        val decision = BlockDecider.decide(
            rawNumber = "+15551234567",
            ruleSets = ScreeningRuleSets(
                blockedNumbers = emptySet(),
                contactNumbers = setOf("+15551234567"),
            ),
            quietHoursSchedule = quietHours(
                policy = QuietHoursPolicy.BLOCK_EVERYONE_EXCEPT_ALLOWLIST,
                days = setOf(DayOfWeek.MONDAY),
            ),
            currentTime = quietTime(DayOfWeek.MONDAY, 22 * 60 + 30),
        )

        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.QUIET_HOURS, decision.rule)
    }

    @Test
    fun quietHoursRunsBeforeOtherSpamHeuristics() {
        val decision = BlockDecider.decide(
            rawNumber = "+15559999999",
            ruleSets = ScreeningRuleSets(blockedNumbers = emptySet()),
            callerVerificationStatus = CallerVerificationStatus.FAILED,
            autoBlockFailedVerification = true,
            quietHoursSchedule = quietHours(days = setOf(DayOfWeek.MONDAY)),
            currentTime = quietTime(DayOfWeek.MONDAY, 22 * 60 + 30),
        )

        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.QUIET_HOURS, decision.rule)
    }

    @Test
    fun explicitAllowlistWinsOverQuietHours() {
        val decision = BlockDecider.decide(
            rawNumber = "+15559999999",
            ruleSets = ScreeningRuleSets(
                blockedNumbers = emptySet(),
                allowedNumbers = setOf("+15559999999"),
            ),
            quietHoursSchedule = quietHours(
                policy = QuietHoursPolicy.BLOCK_EVERYONE_EXCEPT_ALLOWLIST,
                days = setOf(DayOfWeek.MONDAY),
            ),
            currentTime = quietTime(DayOfWeek.MONDAY, 22 * 60 + 30),
        )

        assertFalse(decision.shouldBlock)
        assertEquals(BlockRule.ALLOWLIST, decision.rule)
    }

    @Test
    fun explicitBlocklistWinsOverQuietHours() {
        val decision = BlockDecider.decide(
            rawNumber = "+15559999999",
            ruleSets = ScreeningRuleSets(
                blockedNumbers = setOf("+15559999999"),
            ),
            quietHoursSchedule = quietHours(
                policy = QuietHoursPolicy.BLOCK_EVERYONE_EXCEPT_ALLOWLIST,
                days = setOf(DayOfWeek.MONDAY),
            ),
            currentTime = quietTime(DayOfWeek.MONDAY, 22 * 60 + 30),
        )

        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.NUMBER_LIST, decision.rule)
    }

    @Test
    fun explicitAllowedPrefixWinsOverQuietHours() {
        val decision = BlockDecider.decide(
            rawNumber = "+442071234567",
            ruleSets = ScreeningRuleSets(
                blockedNumbers = emptySet(),
                allowedPrefixes = setOf("+4420"),
            ),
            quietHoursSchedule = quietHours(
                policy = QuietHoursPolicy.BLOCK_EVERYONE_EXCEPT_ALLOWLIST,
                days = setOf(DayOfWeek.MONDAY),
            ),
            currentTime = quietTime(DayOfWeek.MONDAY, 22 * 60 + 30),
        )

        assertFalse(decision.shouldBlock)
        assertEquals(BlockRule.ALLOWLIST, decision.rule)
    }

    @Test
    fun explicitBlockedPrefixWinsOverQuietHours() {
        val decision = BlockDecider.decide(
            rawNumber = "+442071234567",
            ruleSets = ScreeningRuleSets(
                blockedNumbers = emptySet(),
                blockedPrefixes = setOf("+44"),
            ),
            quietHoursSchedule = quietHours(
                policy = QuietHoursPolicy.BLOCK_EVERYONE_EXCEPT_ALLOWLIST,
                days = setOf(DayOfWeek.MONDAY),
            ),
            currentTime = quietTime(DayOfWeek.MONDAY, 22 * 60 + 30),
        )

        assertTrue(decision.shouldBlock)
        assertEquals(BlockRule.PREFIX, decision.rule)
    }

    @Test
    fun quietHoursRequiresInjectedTime() {
        val decision = BlockDecider.decide(
            rawNumber = "+15559999999",
            ruleSets = ScreeningRuleSets(blockedNumbers = emptySet()),
            quietHoursSchedule = quietHours(days = setOf(DayOfWeek.MONDAY)),
            currentTime = null,
        )

        assertFalse(decision.shouldBlock)
    }

    @Test
    fun quietHoursWindowStartIsInclusiveAndEndIsExclusive() {
        val schedule = quietHours(
            days = setOf(DayOfWeek.MONDAY),
            start = 22 * 60,
            end = 23 * 60,
        )

        assertTrue(schedule.isActiveAt(quietTime(DayOfWeek.MONDAY, 22 * 60)))
        assertFalse(schedule.isActiveAt(quietTime(DayOfWeek.MONDAY, 23 * 60)))
    }

    @Test
    fun quietHoursWindowWithEmptyDaysOrEqualTimesIsInactive() {
        assertFalse(
            quietHours(days = emptySet())
                .isActiveAt(quietTime(DayOfWeek.MONDAY, 22 * 60 + 30))
        )
        assertFalse(
            quietHours(days = setOf(DayOfWeek.MONDAY), start = 22 * 60, end = 22 * 60)
                .isActiveAt(quietTime(DayOfWeek.MONDAY, 22 * 60))
        )
    }

    private fun quietHours(
        policy: QuietHoursPolicy = QuietHoursPolicy.BLOCK_UNKNOWN_CALLERS,
        days: Set<DayOfWeek>,
        start: Int = 22 * 60,
        end: Int = 7 * 60,
    ): QuietHoursSchedule =
        QuietHoursSchedule(
            enabled = true,
            policy = policy,
            windows = listOf(
                QuietHoursWindow(
                    days = days,
                    startMinuteOfDay = start,
                    endMinuteOfDay = end,
                )
            ),
        )

    private fun quietTime(day: DayOfWeek, minuteOfDay: Int): LocalDateTime =
        LocalDateTime.of(2026, 6, 22, 0, 0)
            .plusDays((day.value - DayOfWeek.MONDAY.value).toLong())
            .plusMinutes(minuteOfDay.toLong())
}
