package com.redwooddigital.callshield.data

import com.redwooddigital.callshield.screening.ScreenedCallLogPolicy
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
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
    fun groupsTopOffenderByNormalizedNumberAcrossRawFormats() {
        // Regression for callshield-1jz: the same caller logged with different raw
        // caller-ID formats but one normalized number must count as one offender.
        val stats = BlockedCallStats.from(
            entries = listOf(
                entry(raw = "+1 (555) 123-4567", normalized = "+15551234567"),
                entry(raw = "555-123-4567", normalized = "+15551234567"),
            ),
            nowEpochMillis = now,
        )

        assertEquals(listOf(BlockedCaller("+15551234567", 2)), stats.topOffenders)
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

    @Test
    fun bucketsByLocalCalendarDayNotUtc() {
        // Regression for callshield-snf. Zone UTC-8: a call at 23:00 local on
        // Jun 19 is 07:00 UTC on Jun 20. UTC bucketing would file it under "today"
        // (Jun 20); local-day bucketing must file it under Jun 19.
        val zone = ZoneOffset.ofHours(-8)
        val entryAt = LocalDateTime.of(2026, 6, 19, 23, 0).toInstant(zone).toEpochMilli()
        val nowAt = LocalDateTime.of(2026, 6, 20, 12, 0).toInstant(zone).toEpochMilli()

        val stats = BlockedCallStats.from(
            entries = listOf(entry(at = entryAt)),
            nowEpochMillis = nowAt,
            zoneId = zone,
            dayCount = 2,
        )

        // [Jun 19, Jun 20] -> the evening call belongs to Jun 19, not today.
        assertEquals(listOf(1, 0), stats.recentDays.map { it.blockedCount })
    }

    @Test
    fun weekCountUsesSameLocalDayWindowAsSevenRecentBuckets() {
        val zone = ZoneId.of("America/Los_Angeles")
        val nowAt = LocalDateTime.of(2026, 6, 20, 12, 0).atZone(zone).toInstant().toEpochMilli()
        val firstIncludedDay = LocalDateTime.of(2026, 6, 14, 1, 0).atZone(zone).toInstant().toEpochMilli()
        val previousDay = LocalDateTime.of(2026, 6, 13, 23, 0).atZone(zone).toInstant().toEpochMilli()

        val stats = BlockedCallStats.from(
            entries = listOf(entry(at = firstIncludedDay), entry(at = previousDay)),
            nowEpochMillis = nowAt,
            zoneId = zone,
            dayCount = 7,
        )

        assertEquals(1, stats.blockedThisWeek)
        assertEquals(1, stats.recentDays.sumOf { it.blockedCount })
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
