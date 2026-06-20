package com.redwooddigital.callshield.data

import com.redwooddigital.callshield.screening.ScreenedCallLogPolicy
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

class BlockedCallStatsTest {
    private val day = TimeUnit.DAYS.toMillis(1)
    private val now = 40 * day

    @Test
    fun countsOnlyBlockedCallsAcrossTotalWeekAndMonth() {
        val stats = BlockedCallStats.from(
            entries = listOf(
                entry(decision = ScreenedCallLogPolicy.DECISION_REJECTED, at = now),
                entry(decision = ScreenedCallLogPolicy.DECISION_SILENCED, at = now - (6 * day)),
                entry(decision = ScreenedCallLogPolicy.DECISION_REJECTED, at = now - (20 * day)),
                entry(decision = ScreenedCallLogPolicy.DECISION_REJECTED, at = now - (31 * day)),
                entry(decision = ScreenedCallLogPolicy.DECISION_ALLOWED, at = now),
            ),
            nowEpochMillis = now,
        )

        assertEquals(4, stats.totalBlocked)
        assertEquals(2, stats.blockedThisWeek)
        assertEquals(3, stats.blockedThisMonth)
    }

    @Test
    fun buildsRecentDailyBucketsIncludingZeroDays() {
        val stats = BlockedCallStats.from(
            entries = listOf(
                entry(decision = ScreenedCallLogPolicy.DECISION_REJECTED, at = now),
                entry(decision = ScreenedCallLogPolicy.DECISION_REJECTED, at = now),
                entry(decision = ScreenedCallLogPolicy.DECISION_REJECTED, at = now - (2 * day)),
                entry(decision = ScreenedCallLogPolicy.DECISION_REJECTED, at = now - (8 * day)),
                entry(decision = ScreenedCallLogPolicy.DECISION_ALLOWED, at = now - day),
            ),
            nowEpochMillis = now,
            dayCount = 4,
        )

        assertEquals(listOf(0, 1, 0, 2), stats.recentDays.map { it.blockedCount })
        assertEquals(listOf(37L * day, 38L * day, 39L * day, 40L * day), stats.recentDays.map { it.dayStartEpochMillis })
    }

    @Test
    fun ranksTopBlockedCallersByCountThenNumber() {
        val stats = BlockedCallStats.from(
            entries = listOf(
                entry("+15550000003"),
                entry("+15550000002"),
                entry("+15550000002"),
                entry("+15550000001"),
                entry("+15550000001"),
                entry("+15550000004"),
                entry("+15550000004"),
                entry("+15550000004"),
                entry("+15550000005", decision = ScreenedCallLogPolicy.DECISION_ALLOWED),
            ),
            nowEpochMillis = now,
            topLimit = 3,
        )

        assertEquals(
            listOf(
                BlockedCaller("+15550000004", 3),
                BlockedCaller("+15550000001", 2),
                BlockedCaller("+15550000002", 2),
            ),
            stats.topOffenders,
        )
    }

    @Test
    fun usesNormalizedNumberWhenRawNumberIsMissing() {
        val stats = BlockedCallStats.from(
            entries = listOf(
                entry(raw = null, normalized = "+15550000001"),
                entry(raw = null, normalized = "+15550000001"),
                entry(raw = null, normalized = null),
            ),
            nowEpochMillis = now,
        )

        assertEquals(listOf(BlockedCaller("+15550000001", 2)), stats.topOffenders)
    }

    private fun entry(
        raw: String? = "+15550000000",
        normalized: String? = raw,
        decision: String = ScreenedCallLogPolicy.DECISION_REJECTED,
        at: Long = now,
    ): ScreenedCallLogEntry = ScreenedCallLogEntry(
        rawNumber = raw,
        normalizedNumber = normalized,
        screenedAtEpochMillis = at,
        decision = decision,
        rule = ScreenedCallLogPolicy.RULE_NUMBER_LIST,
        skipCallLog = false,
    )
}
