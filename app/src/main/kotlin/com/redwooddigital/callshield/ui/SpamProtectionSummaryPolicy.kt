package com.redwooddigital.callshield.ui

import com.redwooddigital.callshield.screening.QuietHoursSchedule

object SpamProtectionSummaryPolicy {
    fun activeRuleCount(
        autoBlockFailedVerification: Boolean,
        blockWithheldNumbers: Boolean,
        blockNeighborSpoofNumbers: Boolean,
        quietHoursSchedule: QuietHoursSchedule,
        blockedPrefixCount: Int,
        allowedPrefixCount: Int,
        blockInternationalCalls: Boolean = false,
    ): Int {
        var count = 0
        if (blockInternationalCalls) count++
        if (autoBlockFailedVerification) count++
        if (blockWithheldNumbers) count++
        if (blockNeighborSpoofNumbers) count++
        if (isQuietHoursActive(quietHoursSchedule)) count++
        count += blockedPrefixCount.coerceAtLeast(0)
        count += allowedPrefixCount.coerceAtLeast(0)
        return count
    }

    fun canEnableQuietHours(schedule: QuietHoursSchedule): Boolean =
        schedule.windows.isNotEmpty()

    fun isQuietHoursActive(schedule: QuietHoursSchedule): Boolean =
        schedule.enabled && canEnableQuietHours(schedule)
}
