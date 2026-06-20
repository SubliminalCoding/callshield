package com.redwooddigital.callshield.data

import android.content.Context
import com.redwooddigital.callshield.screening.BlockedCallAction
import com.redwooddigital.callshield.screening.CallHandlingSettings

class CallHandlingSettingsRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun currentSettings(): CallHandlingSettings =
        CallHandlingSettings(
            blockedCallAction = blockedCallAction(),
            skipBlockedCallLog = prefs.getBoolean(KEY_SKIP_CALL_LOG, false),
            skipBlockedCallNotification = prefs.getBoolean(KEY_SKIP_NOTIFICATION, false),
            autoBlockFailedVerification = prefs.getBoolean(KEY_AUTO_BLOCK_FAILED_VERIFICATION, false),
            blockWithheldNumbers = prefs.getBoolean(KEY_BLOCK_WITHHELD_NUMBERS, false),
            blockNeighborSpoofNumbers = prefs.getBoolean(KEY_BLOCK_NEIGHBOR_SPOOF_NUMBERS, false),
            ownNumber = prefs.getString(KEY_OWN_NUMBER, "") ?: "",
            blockedCallAlertsEnabled = prefs.getBoolean(KEY_BLOCKED_CALL_ALERTS, true),
        )

    fun setBlockedCallAction(action: BlockedCallAction) {
        prefs.edit().putString(KEY_BLOCKED_CALL_ACTION, action.name).apply()
    }

    fun setSkipBlockedCallLog(skip: Boolean) {
        prefs.edit().putBoolean(KEY_SKIP_CALL_LOG, skip).apply()
    }

    fun setSkipBlockedCallNotification(skip: Boolean) {
        prefs.edit().putBoolean(KEY_SKIP_NOTIFICATION, skip).apply()
    }

    fun setAutoBlockFailedVerification(autoBlock: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_BLOCK_FAILED_VERIFICATION, autoBlock).apply()
    }

    fun setBlockWithheldNumbers(block: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCK_WITHHELD_NUMBERS, block).apply()
    }

    fun setBlockNeighborSpoofNumbers(block: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCK_NEIGHBOR_SPOOF_NUMBERS, block).apply()
    }

    fun setOwnNumber(rawNumber: String) {
        prefs.edit().putString(KEY_OWN_NUMBER, rawNumber).apply()
    }

    fun setBlockedCallAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCKED_CALL_ALERTS, enabled).apply()
    }

    private fun blockedCallAction(): BlockedCallAction {
        val persisted = prefs.getString(KEY_BLOCKED_CALL_ACTION, null) ?: return BlockedCallAction.REJECT
        return BlockedCallAction.entries.firstOrNull { it.name == persisted } ?: BlockedCallAction.REJECT
    }

    companion object {
        private const val PREFS_NAME = "call_handling_settings"
        private const val KEY_BLOCKED_CALL_ACTION = "blocked_call_action"
        private const val KEY_SKIP_CALL_LOG = "skip_call_log"
        private const val KEY_SKIP_NOTIFICATION = "skip_notification"
        private const val KEY_AUTO_BLOCK_FAILED_VERIFICATION = "auto_block_failed_verification"
        private const val KEY_BLOCK_WITHHELD_NUMBERS = "block_withheld_numbers"
        private const val KEY_BLOCK_NEIGHBOR_SPOOF_NUMBERS = "block_neighbor_spoof_numbers"
        private const val KEY_OWN_NUMBER = "own_number"
        private const val KEY_BLOCKED_CALL_ALERTS = "blocked_call_alerts"
    }
}
