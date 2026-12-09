package com.redwooddigital.callshield.screening

/**
 * Pure bookkeeping for "let repeat callers through". When a spam/mode rule (not
 * the user's own lists) blocks a number, we remember when; if the same number
 * calls again inside [WINDOW_MILLIS], [BlockDecider] lets that call ring. This is
 * the same idea as the phone's "repeated calls" exception in Do Not Disturb.
 *
 * No Android imports: [RepeatCallerTracker] persists the map this produces.
 */
object RepeatCallerPolicy {
    const val WINDOW_MILLIS: Long = 3 * 60 * 1000L
    const val WINDOW_MINUTES: Int = 3

    /** Formatting-independent key: digits only, NANP leading "1" dropped. */
    fun keyFor(rawNumber: String?): String? {
        val digits = rawNumber.orEmpty().filter { it.isDigit() }
        if (digits.isEmpty()) return null
        return if (digits.length == 11 && digits.startsWith("1")) digits.substring(1) else digits
    }

    fun isRepeat(lastRuleBlockAtMillis: Long?, nowMillis: Long): Boolean {
        if (lastRuleBlockAtMillis == null) return false
        val elapsed = nowMillis - lastRuleBlockAtMillis
        return elapsed in 0..WINDOW_MILLIS
    }

    /**
     * Next state of the remembered blocks after screening one call.
     *  - rule-based block -> remember this number now
     *  - let through as a repeat -> forget it (a third call starts a fresh cycle)
     *  - anything else -> unchanged
     * Expired entries are always pruned so the store never grows.
     */
    fun nextState(
        state: Map<String, Long>,
        rawNumber: String?,
        decision: BlockDecision,
        nowMillis: Long,
    ): Map<String, Long> {
        val pruned = state.filterValues { isRepeat(it, nowMillis) }
        val key = keyFor(rawNumber) ?: return pruned
        return when {
            decision.rule == BlockRule.REPEAT_CALLER -> pruned - key
            decision.shouldBlock && !decision.rule.isExplicitList -> pruned + (key to nowMillis)
            else -> pruned
        }
    }
}
