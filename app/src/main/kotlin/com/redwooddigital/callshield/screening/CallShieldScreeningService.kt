package com.redwooddigital.callshield.screening

import android.telecom.Call
import android.telecom.CallScreeningService

/**
 * Core call interceptor. Android binds exactly one CallScreeningService per
 * profile (the role holder) and calls [onScreenCall] within a 5-second window
 * before the phone rings.
 *
 * The actual block/allow decision lives in [BlockDecider] (pure Kotlin, fully
 * unit-testable). This class is the thin Android shell that translates a
 * decision into a [CallResponse]. Keep logic OUT of here so it stays testable.
 */
class CallShieldScreeningService : CallScreeningService() {

    override fun onCreate() {
        super.onCreate()
        ScreeningRulesRefresher.refreshAsync(this)
    }

    override fun onScreenCall(callDetails: Call.Details) {
        ScreeningRulesRefresher.refreshBlocking(this)

        val number = callDetails.handle?.schemeSpecificPart
        val block = number != null && BlockDecider.shouldBlock(number)

        val response = CallResponse.Builder()
            .setDisallowCall(block)
            .setRejectCall(block)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()

        respondToCall(callDetails, response)
    }
}
