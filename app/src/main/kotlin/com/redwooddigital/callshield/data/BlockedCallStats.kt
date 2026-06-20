package com.redwooddigital.callshield.data

import com.redwooddigital.callshield.screening.ScreenedCallLogPolicy
import java.util.concurrent.TimeUnit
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
        private val dayMillis = TimeUnit.DAYS.toMillis(1)
        private val weekMillis = TimeUnit.DAYS.toMillis(7)
        private val monthMillis = TimeUnit.DAYS.toMillis(30)

        fun from(
            entries: List<ScreenedCallLogEntry>,
            nowEpochMillis: Long,
            topLimit: Int = 3,
            dayCount: Int = 7,
        ): BlockedCallStats {
            val blocked = entries.filter { it.decision in blockedDecisions }
            val boundedDayCount = max(1, dayCount)
            val todayStart = startOfUtcDay(nowEpochMillis)
            val oldestStart = todayStart - ((boundedDayCount - 1) * dayMillis)
            val dayBuckets = (0 until boundedDayCount).associate { offset ->
                val start = oldestStart + (offset * dayMillis)
                start to 0
            }.toMutableMap()

            blocked.forEach { entry ->
                val dayStart = startOfUtcDay(entry.screenedAtEpochMillis)
                if (dayStart in oldestStart..todayStart) {
                    dayBuckets[dayStart] = dayBuckets.getValue(dayStart) + 1
                }
            }

            return BlockedCallStats(
                totalBlocked = blocked.size,
                blockedThisWeek = blocked.count { it.screenedAtEpochMillis >= nowEpochMillis - weekMillis },
                blockedThisMonth = blocked.count { it.screenedAtEpochMillis >= nowEpochMillis - monthMillis },
                recentDays = dayBuckets.map { (start, count) ->
                    BlockedCallDay(dayStartEpochMillis = start, blockedCount = count)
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

        private fun startOfUtcDay(epochMillis: Long): Long =
            Math.floorDiv(epochMillis, dayMillis) * dayMillis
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
