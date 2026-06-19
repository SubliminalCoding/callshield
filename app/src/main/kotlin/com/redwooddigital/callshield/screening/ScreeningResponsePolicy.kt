package com.redwooddigital.callshield.screening

data class ScreeningResponseFlags(
    val disallowCall: Boolean,
    val rejectCall: Boolean,
    val silenceCall: Boolean,
    val skipCallLog: Boolean,
    val skipNotification: Boolean,
)

object ScreeningResponsePolicy {
    fun flagsFor(block: Boolean, settings: CallHandlingSettings): ScreeningResponseFlags {
        if (!block) {
            return ScreeningResponseFlags(
                disallowCall = false,
                rejectCall = false,
                silenceCall = false,
                skipCallLog = false,
                skipNotification = false,
            )
        }

        val disallowCall = settings.blockedCallAction == BlockedCallAction.REJECT
        return ScreeningResponseFlags(
            disallowCall = disallowCall,
            rejectCall = disallowCall,
            silenceCall = settings.blockedCallAction == BlockedCallAction.SILENCE,
            skipCallLog = disallowCall && settings.skipBlockedCallLog,
            skipNotification = disallowCall && settings.skipBlockedCallNotification,
        )
    }
}
