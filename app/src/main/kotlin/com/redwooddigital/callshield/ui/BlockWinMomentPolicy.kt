package com.redwooddigital.callshield.ui

enum class BlockWinMomentTrigger {
    NEW_BLOCKED_NUMBER,
    RECENT_CALL_BLOCKED,
    EDITED_BLOCKED_NUMBER,
    PREFIX_BLOCKED,
}

/** Pure policy for the brief "you blocked it" UI moment. */
object BlockWinMomentPolicy {
    fun shouldCelebrate(trigger: BlockWinMomentTrigger, saved: Boolean): Boolean =
        saved && when (trigger) {
            BlockWinMomentTrigger.NEW_BLOCKED_NUMBER,
            BlockWinMomentTrigger.RECENT_CALL_BLOCKED -> true
            BlockWinMomentTrigger.EDITED_BLOCKED_NUMBER,
            BlockWinMomentTrigger.PREFIX_BLOCKED -> false
        }

    fun shouldPulse(animationsEnabled: Boolean, celebrate: Boolean): Boolean =
        animationsEnabled && celebrate

    fun shouldHaptic(celebrate: Boolean, hapticsEnabled: Boolean): Boolean =
        celebrate && hapticsEnabled
}

data class BlockWinMoment(
    val id: Long,
    val trigger: BlockWinMomentTrigger,
)
