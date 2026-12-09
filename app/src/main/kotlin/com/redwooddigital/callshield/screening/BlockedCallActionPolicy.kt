package com.redwooddigital.callshield.screening

/** A one-tap fix offered on a blocked-call notification. */
enum class BlockedCallQuickAction(val label: String, val doneMessage: String) {
    /** Remove from the blocklist (if there) and add to the allow list. */
    ALLOW("Allow", "Calls from this number will ring."),

    /** Put a rule-blocked number on the user's own blocklist for good. */
    ALWAYS_BLOCK("Always block", "This number is now on your blocklist."),
}

/**
 * Pure choice of which buttons a blocked-call notification carries.
 *  - No number (hidden caller) -> nothing to allow or block.
 *  - Already on the blocklist -> only "Allow" (undo a mistake).
 *  - Blocked by a spam/mode rule -> "Allow" or "Always block".
 */
object BlockedCallActionPolicy {
    fun actionsFor(rawNumber: String?, rule: BlockRule): List<BlockedCallQuickAction> {
        if (BlockDecider.normalize(rawNumber.orEmpty()).isEmpty()) return emptyList()
        return when (rule) {
            BlockRule.NONE, BlockRule.ALLOWLIST, BlockRule.REPEAT_CALLER -> emptyList()
            BlockRule.NUMBER_LIST, BlockRule.PREFIX -> listOf(BlockedCallQuickAction.ALLOW)
            else -> listOf(BlockedCallQuickAction.ALLOW, BlockedCallQuickAction.ALWAYS_BLOCK)
        }
    }
}
