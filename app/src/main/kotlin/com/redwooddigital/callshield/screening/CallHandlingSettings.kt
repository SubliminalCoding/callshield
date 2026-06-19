package com.redwooddigital.callshield.screening

data class CallHandlingSettings(
    val blockedCallAction: BlockedCallAction = BlockedCallAction.REJECT,
    val skipBlockedCallLog: Boolean = false,
    val skipBlockedCallNotification: Boolean = false,
    val autoBlockFailedVerification: Boolean = false,
    val blockWithheldNumbers: Boolean = false,
)

enum class BlockedCallAction {
    REJECT,
    SILENCE,
}
