package com.redwooddigital.callshield.screening

import android.telecom.Call
import android.telecom.CallScreeningService
import com.redwooddigital.callshield.data.CallHandlingSettingsRepository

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
        val settings = CallHandlingSettingsRepository(this).currentSettings()
        respondToCall(callDetails, buildResponseForScreenedNumber(number, settings))
    }

    companion object {
        fun buildResponseForScreenedNumber(
            number: String?,
            settings: CallHandlingSettings,
        ): CallResponse {
            val block = number != null && BlockDecider.shouldBlock(number)
            val flags = ScreeningResponsePolicy.flagsFor(
                block = block,
                settings = settings,
            )

            return CallResponse.Builder()
                .setDisallowCall(flags.disallowCall)
                .setRejectCall(flags.rejectCall)
                .setSilenceCall(flags.silenceCall)
                .setSkipCallLog(flags.skipCallLog)
                .setSkipNotification(flags.skipNotification)
                .build()
        }
    }
}
