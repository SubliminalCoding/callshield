package com.redwooddigital.callshield.ui.diagnostics

import com.redwooddigital.callshield.screening.BlockDecision
import com.redwooddigital.callshield.screening.BlockDecider
import com.redwooddigital.callshield.screening.BlockRule
import com.redwooddigital.callshield.screening.CallHandlingSettings
import com.redwooddigital.callshield.screening.CallerVerificationStatus
import com.redwooddigital.callshield.screening.ScreeningRuleSets
import java.time.LocalDateTime

data class DiagnosticNumberOutcome(
    val normalizedNumber: String,
    val decision: BlockDecision,
    val headline: String,
    val detail: String,
)

object DiagnosticNumberTester {
    fun test(
        rawNumber: String,
        ruleSets: ScreeningRuleSets,
        settings: CallHandlingSettings,
        callerVerificationStatus: CallerVerificationStatus = CallerVerificationStatus.UNKNOWN,
        currentTime: LocalDateTime? = null,
    ): DiagnosticNumberOutcome {
        val normalized = BlockDecider.normalize(rawNumber)
        val decision = BlockDecider.decide(
            rawNumber = rawNumber,
            ruleSets = ruleSets,
            callerVerificationStatus = callerVerificationStatus,
            autoBlockFailedVerification = settings.autoBlockFailedVerification,
            blockWithheldNumbers = settings.blockWithheldNumbers,
            blockNeighborSpoofNumbers = settings.blockNeighborSpoofNumbers,
            ownNumber = settings.ownNumber,
            quietHoursSchedule = settings.quietHoursSchedule,
            currentTime = currentTime,
            blockInternationalCalls = settings.blockInternationalCalls,
            homeCountryCode = settings.homeCountryCode,
        )
        return DiagnosticNumberOutcome(
            normalizedNumber = normalized,
            decision = decision,
            headline = if (decision.shouldBlock) "Would BLOCK" else "Would RING",
            detail = ruleDetail(decision.rule),
        )
    }

    fun ruleDetail(rule: BlockRule): String =
        when (rule) {
            BlockRule.NONE -> "not matched"
            BlockRule.ALLOWLIST -> "matches allowlist"
            BlockRule.NUMBER_LIST -> "matches blocklist (number)"
            BlockRule.PREFIX -> "matches blocklist (area or country code)"
            BlockRule.WITHHELD -> "hidden or unknown caller"
            BlockRule.NEIGHBOR_SPOOF -> "matches lookalike local-number rule"
            BlockRule.FAILED_VERIFICATION -> "failed caller-ID check"
            BlockRule.QUIET_HOURS -> "matches quiet-hours schedule"
            BlockRule.CONTACTS_ONLY -> "not in contacts"
            BlockRule.INTERNATIONAL -> "calling from outside your country"
            BlockRule.REPEAT_CALLER -> "repeat call let through"
        }
}
