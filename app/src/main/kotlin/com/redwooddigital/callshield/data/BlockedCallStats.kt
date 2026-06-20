package com.redwooddigital.callshield.data

import com.redwooddigital.callshield.screening.ScreenedCallLogPolicy
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.max

data class BlockedCallStats(
    val totalBlocked: Int,
    val blockedThisWeek: Int,
    val blockedThisMonth: Int,
    val recentDays: List<BlockedCallDay>,
    val topOffenders: List<BlockedCaller>,
) {
    companion object {
        private val blockedDecisions = setOf(
            ScreenedCallLogPolicy.DECISION_REJECTED,
            ScreenedCallLogPolicy.DECISION_SILENCED,
        )

        fun from(
            entries: List<ScreenedCallLogEntry>,
            nowEpochMillis: Long,
            zoneId: ZoneId = ZoneOffset.UTC,
            topLimit: Int = 3,
            dayCount: Int = 7,
        ): BlockedCallStats {
            val blocked = entries.filter { it.decision in blockedDecisions }
            val boundedDayCount = max(1, dayCount)
            val today = localDate(nowEpochMillis, zoneId)
            val weekStart = today.minusDays(6)
            val monthStart = today.minusDays(29)
            val bucketDates = (0 until boundedDayCount).map { offset ->
                today.minusDays((boundedDayCount - 1 - offset).toLong())
            }
            val dayBuckets = bucketDates.associateWith { 0 }.toMutableMap()

            blocked.forEach { entry ->
                val date = localDate(entry.screenedAtEpochMillis, zoneId)
                dayBuckets[date]?.let { dayBuckets[date] = it + 1 }
            }

            return BlockedCallStats(
                totalBlocked = blocked.size,
                blockedThisWeek = blocked.count { it.isWithinLocalDayWindow(weekStart, today, zoneId) },
                blockedThisMonth = blocked.count { it.isWithinLocalDayWindow(monthStart, today, zoneId) },
                recentDays = dayBuckets.map { (date, count) ->
                    BlockedCallDay(
                        dayStartEpochMillis = date.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                        blockedCount = count,
                    )
                },
                topOffenders = blocked
                    .mapNotNull { entry ->
                        val number = entry.rawNumber ?: entry.normalizedNumber
                        number?.takeIf(String::isNotBlank)
                    }
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedWith(
                        compareByDescending<Map.Entry<String, Int>> { it.value }
                            .thenBy { it.key }
                    )
                    .take(topLimit)
                    .map { BlockedCaller(number = it.key, blockedCount = it.value) },
            )
        }

        private fun localDate(epochMillis: Long, zoneId: ZoneId): LocalDate =
            Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()

        private fun ScreenedCallLogEntry.isWithinLocalDayWindow(
            start: LocalDate,
            end: LocalDate,
            zoneId: ZoneId,
        ): Boolean {
            val date = localDate(screenedAtEpochMillis, zoneId)
            return !date.isBefore(start) && !date.isAfter(end)
        }
    }
}

data class BlockedCallDay(
    val dayStartEpochMillis: Long,
    val blockedCount: Int,
)

data class BlockedCaller(
    val number: String,
    val blockedCount: Int,
)
