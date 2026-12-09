package com.redwooddigital.callshield.data

import android.content.Context
import com.redwooddigital.callshield.screening.BlockedCallAction
import com.redwooddigital.callshield.screening.CallHandlingSettings
import com.redwooddigital.callshield.screening.QuietHoursPolicy
import com.redwooddigital.callshield.screening.QuietHoursSchedule
import com.redwooddigital.callshield.screening.QuietHoursWindow
import java.time.DayOfWeek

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
            quietHoursSchedule = quietHoursSchedule(),
            letRepeatCallersThrough = prefs.getBoolean(KEY_LET_REPEAT_CALLERS_THROUGH, true),
            blockInternationalCalls = prefs.getBoolean(KEY_BLOCK_INTERNATIONAL_CALLS, false),
            homeCountryCode = prefs.getString(KEY_HOME_COUNTRY_CODE, "") ?: "",
        )

    fun setLetRepeatCallersThrough(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LET_REPEAT_CALLERS_THROUGH, enabled).apply()
    }

    fun setBlockInternationalCalls(block: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCK_INTERNATIONAL_CALLS, block).apply()
    }

    fun setHomeCountryCode(code: String) {
        prefs.edit().putString(KEY_HOME_COUNTRY_CODE, code.filter { it.isDigit() }).apply()
    }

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

    fun setQuietHoursSchedule(schedule: QuietHoursSchedule) {
        prefs.edit()
            .putBoolean(KEY_QUIET_HOURS_ENABLED, schedule.enabled)
            .putString(KEY_QUIET_HOURS_POLICY, schedule.policy.name)
            .putString(KEY_QUIET_HOURS_WINDOWS, serializeWindows(schedule.windows))
            .apply()
    }

    private fun blockedCallAction(): BlockedCallAction {
        val persisted = prefs.getString(KEY_BLOCKED_CALL_ACTION, null) ?: return BlockedCallAction.REJECT
        return BlockedCallAction.entries.firstOrNull { it.name == persisted } ?: BlockedCallAction.REJECT
    }

    private fun quietHoursSchedule(): QuietHoursSchedule {
        val policyName = prefs.getString(KEY_QUIET_HOURS_POLICY, null)
        val policy = QuietHoursPolicy.entries.firstOrNull { it.name == policyName }
            ?: QuietHoursPolicy.BLOCK_UNKNOWN_CALLERS
        val windows = if (prefs.contains(KEY_QUIET_HOURS_WINDOWS)) {
            parseWindows(prefs.getString(KEY_QUIET_HOURS_WINDOWS, "") ?: "")
        } else {
            listOf(legacyQuietHoursWindow())
        }

        return QuietHoursSchedule(
            enabled = prefs.getBoolean(KEY_QUIET_HOURS_ENABLED, false),
            policy = policy,
            windows = windows,
        )
    }

    private fun legacyQuietHoursWindow(): QuietHoursWindow {
        val start = prefs.getInt(KEY_QUIET_HOURS_START, DEFAULT_QUIET_HOURS_START)
            .coerceIn(0, QuietHoursWindow.MINUTES_PER_DAY - 1)
        val end = prefs.getInt(KEY_QUIET_HOURS_END, DEFAULT_QUIET_HOURS_END)
            .coerceIn(0, QuietHoursWindow.MINUTES_PER_DAY - 1)
        val days = decodeDays(prefs.getInt(KEY_QUIET_HOURS_DAYS, encodeDays(DayOfWeek.values().toSet())))
        return QuietHoursWindow(
            days = days,
            startMinuteOfDay = start,
            endMinuteOfDay = end,
        )
    }

    private fun serializeWindows(windows: List<QuietHoursWindow>): String =
        windows.joinToString(";") { window ->
            val days = encodeDays(window.days)
            "$days|${window.startMinuteOfDay}|${window.endMinuteOfDay}"
        }

    private fun parseWindows(serialized: String?): List<QuietHoursWindow> =
        serialized.orEmpty()
            .split(";")
            .mapNotNull { rawWindow ->
                if (rawWindow.isBlank()) return@mapNotNull null
                val parts = rawWindow.split("|")
                if (parts.size != 3) return@mapNotNull null
                val days = decodeDays(parts[0].toIntOrNull() ?: return@mapNotNull null)
                val start = parts[1].toIntOrNull() ?: return@mapNotNull null
                val end = parts[2].toIntOrNull() ?: return@mapNotNull null
                runCatching {
                    QuietHoursWindow(
                        days = days,
                        startMinuteOfDay = start,
                        endMinuteOfDay = end,
                    )
                }.getOrNull()
            }

    private fun encodeDays(days: Set<DayOfWeek>): Int =
        days.fold(0) { mask, day -> mask or (1 shl day.value) }

    private fun decodeDays(mask: Int): Set<DayOfWeek> =
        DayOfWeek.values().filterTo(mutableSetOf()) { day -> mask and (1 shl day.value) != 0 }

    companion object {
        private const val DEFAULT_QUIET_HOURS_START = 22 * 60
        private const val DEFAULT_QUIET_HOURS_END = 7 * 60
        private const val PREFS_NAME = "call_handling_settings"
        private const val KEY_BLOCKED_CALL_ACTION = "blocked_call_action"
        private const val KEY_SKIP_CALL_LOG = "skip_call_log"
        private const val KEY_SKIP_NOTIFICATION = "skip_notification"
        private const val KEY_AUTO_BLOCK_FAILED_VERIFICATION = "auto_block_failed_verification"
        private const val KEY_BLOCK_WITHHELD_NUMBERS = "block_withheld_numbers"
        private const val KEY_BLOCK_NEIGHBOR_SPOOF_NUMBERS = "block_neighbor_spoof_numbers"
        private const val KEY_OWN_NUMBER = "own_number"
        private const val KEY_BLOCKED_CALL_ALERTS = "blocked_call_alerts"
        private const val KEY_QUIET_HOURS_ENABLED = "quiet_hours_enabled"
        private const val KEY_QUIET_HOURS_START = "quiet_hours_start"
        private const val KEY_QUIET_HOURS_END = "quiet_hours_end"
        private const val KEY_QUIET_HOURS_DAYS = "quiet_hours_days"
        private const val KEY_QUIET_HOURS_POLICY = "quiet_hours_policy"
        private const val KEY_QUIET_HOURS_WINDOWS = "quiet_hours_windows"
        private const val KEY_LET_REPEAT_CALLERS_THROUGH = "let_repeat_callers_through"
        private const val KEY_BLOCK_INTERNATIONAL_CALLS = "block_international_calls"
        private const val KEY_HOME_COUNTRY_CODE = "home_country_code"
    }
}
