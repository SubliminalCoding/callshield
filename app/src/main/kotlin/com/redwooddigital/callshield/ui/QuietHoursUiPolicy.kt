package com.redwooddigital.callshield.ui

import com.redwooddigital.callshield.screening.QuietHoursSchedule
import com.redwooddigital.callshield.screening.QuietHoursWindow

object QuietHoursUiPolicy {
    fun saveMessage(previous: QuietHoursSchedule, updated: QuietHoursSchedule): String =
        when {
            previous.enabled && !updated.enabled -> "Quiet hours turned off."
            updated.enabled -> "Quiet hours saved."
            previous.policy != updated.policy -> "Quiet-hours policy saved."
            previous.windows != updated.windows -> "Quiet-hours schedule saved."
            else -> "Quiet hours saved."
        }

    fun subtitle(schedule: QuietHoursSchedule): String =
        when {
            schedule.enabled && schedule.windows.isEmpty() -> "On - no windows"
            !SpamProtectionSummaryPolicy.isQuietHoursActive(schedule) -> "Off"
            schedule.windows.size == 1 -> {
                val window = schedule.windows.first()
                "On - ${formatQuietTime(window.startMinuteOfDay)}-${formatQuietTime(window.endMinuteOfDay)}"
            }
            else -> "On - ${schedule.windows.size} windows"
        }

    fun formatQuietTime(minuteOfDay: Int): String {
        val normalized = minuteOfDay.coerceIn(0, QuietHoursWindow.MINUTES_PER_DAY - 1)
        val hour = normalized / 60
        val minute = normalized % 60
        return hour.toString().padStart(2, '0') + ":" + minute.toString().padStart(2, '0')
    }
}
