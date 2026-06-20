package com.redwooddigital.callshield.screening

import java.time.DayOfWeek
import java.time.LocalDateTime

data class CallHandlingSettings(
    val blockedCallAction: BlockedCallAction = BlockedCallAction.REJECT,
    val skipBlockedCallLog: Boolean = false,
    val skipBlockedCallNotification: Boolean = false,
    val autoBlockFailedVerification: Boolean = false,
    val blockWithheldNumbers: Boolean = false,
    val blockNeighborSpoofNumbers: Boolean = false,
    val ownNumber: String = "",
    val blockedCallAlertsEnabled: Boolean = true,
    val quietHoursSchedule: QuietHoursSchedule = QuietHoursSchedule(),
)

enum class BlockedCallAction {
    REJECT,
    SILENCE,
}

data class QuietHoursSchedule(
    val enabled: Boolean = false,
    val policy: QuietHoursPolicy = QuietHoursPolicy.BLOCK_UNKNOWN_CALLERS,
    val windows: List<QuietHoursWindow> = emptyList(),
) {
    val blocksNonContacts: Boolean
        get() = enabled && windows.isNotEmpty() && policy == QuietHoursPolicy.BLOCK_UNKNOWN_CALLERS

    fun isActiveAt(currentTime: LocalDateTime): Boolean =
        enabled && windows.any { it.isActiveAt(currentTime) }
}

data class QuietHoursWindow(
    val days: Set<DayOfWeek> = emptySet(),
    val startMinuteOfDay: Int = 22 * 60,
    val endMinuteOfDay: Int = 7 * 60,
) {
    init {
        require(startMinuteOfDay in 0 until MINUTES_PER_DAY)
        require(endMinuteOfDay in 0 until MINUTES_PER_DAY)
    }

    val spansMidnight: Boolean
        get() = startMinuteOfDay > endMinuteOfDay

    fun isActiveAt(currentTime: LocalDateTime): Boolean {
        if (days.isEmpty()) return false
        val minute = currentTime.hour * 60 + currentTime.minute

        if (startMinuteOfDay == endMinuteOfDay) return false
        if (startMinuteOfDay < endMinuteOfDay) {
            return currentTime.dayOfWeek in days &&
                minute >= startMinuteOfDay &&
                minute < endMinuteOfDay
        }

        val previousDay = currentTime.dayOfWeek.previousDay()
        return (currentTime.dayOfWeek in days && minute >= startMinuteOfDay) ||
            (previousDay in days && minute < endMinuteOfDay)
    }

    companion object {
        const val MINUTES_PER_DAY = 24 * 60
    }
}

enum class QuietHoursPolicy {
    BLOCK_UNKNOWN_CALLERS,
    BLOCK_EVERYONE_EXCEPT_ALLOWLIST,
}

private fun DayOfWeek.previousDay(): DayOfWeek =
    if (this == DayOfWeek.MONDAY) DayOfWeek.SUNDAY else minus(1L)
