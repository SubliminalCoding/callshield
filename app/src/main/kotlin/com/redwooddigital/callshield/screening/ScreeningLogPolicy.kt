package com.redwooddigital.callshield.screening

object ScreeningLogPolicy {
    fun infoMessage(
        handle: Any?,
        number: String?,
        callerVerificationStatus: CallerVerificationStatus,
        decision: BlockDecision,
        ruleSummary: String,
        includeCallerIdentifiers: Boolean,
    ): String {
        val callerDetails = if (includeCallerIdentifiers) {
            "handle=$handle number=$number "
        } else {
            ""
        }
        return "onScreenCall ${callerDetails}verstat=$callerVerificationStatus " +
            "block=${decision.shouldBlock} rule=${decision.rule} | $ruleSummary"
    }
}
