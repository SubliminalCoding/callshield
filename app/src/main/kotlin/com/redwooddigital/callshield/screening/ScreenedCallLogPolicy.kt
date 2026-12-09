package com.redwooddigital.callshield.screening

data class PendingScreenedCallLog(
    val rawNumber: String?,
    val normalizedNumber: String?,
    val screenedAtEpochMillis: Long,
    val decision: String,
    val rule: String,
    val skipCallLog: Boolean,
)

object ScreenedCallLogPolicy {
    const val DECISION_ALLOWED = "allowed"
    const val DECISION_REJECTED = "blocked_rejected"
    const val DECISION_SILENCED = "blocked_silenced"
    const val RULE_NONE = "none"
    const val RULE_NUMBER_LIST = "number_list"

    fun pendingLog(
        rawNumber: String?,
        flags: ScreeningResponseFlags,
        rule: BlockRule = BlockRule.NUMBER_LIST,
        nowEpochMillis: Long,
    ): PendingScreenedCallLog? {
        if (flags.skipCallLog) return null

        val normalized = rawNumber?.let(BlockDecider::normalize)?.ifEmpty { null }
        val decision = when {
            flags.rejectCall -> DECISION_REJECTED
            flags.silenceCall -> DECISION_SILENCED
            else -> DECISION_ALLOWED
        }
        val logRule = when {
            decision == DECISION_REJECTED || decision == DECISION_SILENCED -> rule.logKey
            // Keep the reason a would-be-blocked repeat caller was let through.
            rule == BlockRule.REPEAT_CALLER -> rule.logKey
            else -> RULE_NONE
        }

        return PendingScreenedCallLog(
            rawNumber = rawNumber,
            normalizedNumber = normalized,
            screenedAtEpochMillis = nowEpochMillis,
            decision = decision,
            rule = logRule,
            skipCallLog = false,
        )
    }
}
