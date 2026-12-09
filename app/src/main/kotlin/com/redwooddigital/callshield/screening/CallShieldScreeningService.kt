package com.redwooddigital.callshield.screening

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.Connection
import android.util.Log
import com.redwooddigital.callshield.BuildConfig
import com.redwooddigital.callshield.data.CallHandlingSettingsRepository
import java.time.LocalDateTime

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
        ScreeningRulesRefresher.refreshBlocking(this)
    }

    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart
        val settings = CallHandlingSettingsRepository(this).currentSettings()
        val callerVerificationStatus = callerVerificationStatusFor(callDetails)
        val nowMillis = System.currentTimeMillis()
        val repeatCallers = RepeatCallerTracker(this)
        val decision = decisionForScreenedNumber(
            number = number,
            settings = settings,
            callerVerificationStatus = callerVerificationStatus,
            currentTime = LocalDateTime.now(),
            isRepeatCall = repeatCallers.isRepeat(number, nowMillis),
        )
        repeatCallers.record(number, decision, nowMillis)
        val flags = ScreeningResponsePolicy.flagsFor(
            block = decision.shouldBlock,
            settings = settings,
        )

        // Diagnostic: shows exactly what the OS hands us vs. what we have loaded.
        // `adb logcat -s CallShield` while a test call comes in pinpoints any
        // caller-number / rule-loading mismatch (incl. GrapheneOS-specific behavior).
        Log.i(
            TAG,
            ScreeningLogPolicy.infoMessage(
                handle = callDetails.handle,
                number = number,
                callerVerificationStatus = callerVerificationStatus,
                decision = decision,
                ruleSummary = BlockDecider.debugRuleSummary(),
                includeCallerIdentifiers = BuildConfig.DEBUG,
            ),
        )

        ScreenedCallLogger.recordAsync(this, number, flags, decision.rule)

        respondToCall(callDetails, buildResponse(flags))

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Loaded rule details | ${BlockDecider.debugRuleSummary(includeRuleDetails = true)}")
        }

        // Posted AFTER responding so it never eats into the 5s screening window.
        // The policy decides whether anything shows; this is a no-op for allowed
        // calls, when alerts are off, or when the user suppressed notifications.
        BlockedCallNotifier.notifyBlocked(
            context = this,
            rawNumber = number,
            flags = flags,
            rule = decision.rule,
            alertsEnabled = settings.blockedCallAlertsEnabled,
            repeatCallersCanRetry = settings.letRepeatCallersThrough,
        )
    }

    companion object {
        private const val TAG = "CallShield"

        fun decisionForScreenedNumber(
            number: String?,
            settings: CallHandlingSettings,
            callerVerificationStatus: CallerVerificationStatus = CallerVerificationStatus.UNKNOWN,
            currentTime: LocalDateTime? = null,
            isRepeatCall: Boolean = false,
        ): BlockDecision =
            BlockDecider.decide(
                rawNumber = number.orEmpty(),
                callerVerificationStatus = callerVerificationStatus,
                autoBlockFailedVerification = settings.autoBlockFailedVerification,
                blockWithheldNumbers = settings.blockWithheldNumbers,
                blockNeighborSpoofNumbers = settings.blockNeighborSpoofNumbers,
                ownNumber = settings.ownNumber,
                quietHoursSchedule = settings.quietHoursSchedule,
                currentTime = currentTime,
                blockInternationalCalls = settings.blockInternationalCalls,
                homeCountryCode = settings.homeCountryCode,
                letRepeatCallersThrough = settings.letRepeatCallersThrough,
                isRepeatCall = isRepeatCall,
            )

        fun flagsForScreenedNumber(
            number: String?,
            settings: CallHandlingSettings,
            callerVerificationStatus: CallerVerificationStatus = CallerVerificationStatus.UNKNOWN,
            currentTime: LocalDateTime? = null,
        ): ScreeningResponseFlags {
            val block = decisionForScreenedNumber(
                number = number,
                settings = settings,
                callerVerificationStatus = callerVerificationStatus,
                currentTime = currentTime,
            ).shouldBlock
            return ScreeningResponsePolicy.flagsFor(
                block = block,
                settings = settings,
            )
        }

        fun buildResponseForScreenedNumber(
            number: String?,
            settings: CallHandlingSettings,
        ): CallResponse {
            return buildResponse(flagsForScreenedNumber(number, settings))
        }

        private fun callerVerificationStatusFor(callDetails: Call.Details): CallerVerificationStatus =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                when (callDetails.callerNumberVerificationStatus) {
                    Connection.VERIFICATION_STATUS_FAILED -> CallerVerificationStatus.FAILED
                    Connection.VERIFICATION_STATUS_PASSED -> CallerVerificationStatus.PASSED
                    Connection.VERIFICATION_STATUS_NOT_VERIFIED -> CallerVerificationStatus.NOT_VERIFIED
                    else -> CallerVerificationStatus.UNKNOWN
                }
            } else {
                CallerVerificationStatus.UNKNOWN
            }

        private fun buildResponse(flags: ScreeningResponseFlags): CallResponse =
            CallResponse.Builder()
                .setDisallowCall(flags.disallowCall)
                .setRejectCall(flags.rejectCall)
                .setSilenceCall(flags.silenceCall)
                .setSkipCallLog(flags.skipCallLog)
                .setSkipNotification(flags.skipNotification)
                .build()
    }
}
