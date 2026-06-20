package com.redwooddigital.callshield.data

import kotlin.math.max

/**
 * Pure geometry for the blocked-calls trend chart. Converts the daily buckets
 * from [BlockedCallStats] into normalized plot points (x and y both in 0..1)
 * plus a friendly axis ceiling, so the Compose Canvas layer stays dumb and this
 * stays JVM-unit-testable. No Android imports.
 */
data class BlockedCallChartData(
    val points: List<ChartPoint>,
    val axisMax: Int,
    val total: Int,
    val peak: Int,
) {
    val hasActivity: Boolean get() = total > 0

    companion object {
        fun from(days: List<BlockedCallDay>): BlockedCallChartData {
            if (days.isEmpty()) {
                return BlockedCallChartData(points = emptyList(), axisMax = 1, total = 0, peak = 0)
            }
            val peak = days.maxOf { it.blockedCount }
            val axisMax = niceCeil(peak)
            val lastIndex = max(1, days.size - 1)
            val points = days.mapIndexed { index, day ->
                ChartPoint(
                    xFraction = index.toFloat() / lastIndex,
                    yFraction = day.blockedCount.toFloat() / axisMax,
                    count = day.blockedCount,
                    dayStartEpochMillis = day.dayStartEpochMillis,
                )
            }
            return BlockedCallChartData(
                points = points,
                axisMax = axisMax,
                total = days.sumOf { it.blockedCount },
                peak = peak,
            )
        }

        /**
         * Round the peak up to a friendly axis ceiling so the tallest point always
         * leaves headroom under the top edge — a chart that kisses its own ceiling
         * looks clipped, not confident. Small counts get a single unit of headroom;
         * larger counts round up to the next multiple of five.
         */
        internal fun niceCeil(peak: Int): Int {
            if (peak <= 0) return 1
            if (peak <= 5) return peak + 1
            return ((peak / 5) + 1) * 5
        }
    }
}

data class ChartPoint(
    val xFraction: Float,
    val yFraction: Float,
    val count: Int,
    val dayStartEpochMillis: Long,
)
