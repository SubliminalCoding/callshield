package com.redwooddigital.callshield.screening

/** Human-readable outcome of running a number through [BlockDecider] in the diagnostics screen. */
data class TestNumberOutcome(
    val wouldBlock: Boolean,
    val headline: String,
    val detail: String,
)

/**
 * Maps a [BlockDecision] to the diagnostics "Test a number" display copy. Pure
 * (no Android) and deliberately does NOT re-run any matching — it only describes
 * a decision already produced by [BlockDecider], so the two can never drift.
 */
object TestNumberOutcomePolicy {

    fun describe(decision: BlockDecision): TestNumberOutcome {
        val headline = if (decision.shouldBlock) {
            "Would block this call"
        } else {
            "Would let this call ring"
        }
        val detail = when (decision.rule) {
            BlockRule.NUMBER_LIST -> "Matches a number on your blocklist."
            BlockRule.PREFIX -> "Matches a blocked area or country code."
            BlockRule.WITHHELD -> "Hidden caller — blocked by your spam rules."
            BlockRule.NEIGHBOR_SPOOF -> "Looks like a lookalike local number."
            BlockRule.FAILED_VERIFICATION -> "Failed the carrier's caller-ID check."
            BlockRule.QUIET_HOURS -> "Blocked by your quiet-hours schedule."
            BlockRule.CONTACTS_ONLY -> "Not in your contacts (contacts-only mode is on)."
            BlockRule.INTERNATIONAL -> "Calling from outside your country."
            BlockRule.REPEAT_CALLER -> "Called again within ${RepeatCallerPolicy.WINDOW_MINUTES} minutes, so it rings."
            BlockRule.ALLOWLIST -> "Always allowed — it's on your allow list."
            BlockRule.NONE -> "No rule matched, so it would ring normally."
        }
        return TestNumberOutcome(
            wouldBlock = decision.shouldBlock,
            headline = headline,
            detail = detail,
        )
    }
}
