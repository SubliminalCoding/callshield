package com.redwooddigital.callshield.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockedCallChartDataTest {
    private val day = 86_400_000L

    @Test
    fun emptyDaysProduceFlatInactiveChart() {
        val chart = BlockedCallChartData.from(emptyList())

        assertTrue(chart.points.isEmpty())
        assertEquals(1, chart.axisMax)
        assertEquals(0, chart.total)
        assertEquals(0, chart.peak)
        assertFalse(chart.hasActivity)
    }

    @Test
    fun spreadsPointsEvenlyAcrossTheXAxis() {
        val chart = BlockedCallChartData.from(
            listOf(
                BlockedCallDay(0 * day, 0),
                BlockedCallDay(1 * day, 0),
                BlockedCallDay(2 * day, 0),
                BlockedCallDay(3 * day, 0),
                BlockedCallDay(4 * day, 0),
            )
        )

        assertEquals(listOf(0f, 0.25f, 0.5f, 0.75f, 1f), chart.points.map { it.xFraction })
    }

    @Test
    fun singleDayDoesNotDivideByZero() {
        val chart = BlockedCallChartData.from(listOf(BlockedCallDay(0, 3)))

        assertEquals(1, chart.points.size)
        assertEquals(0f, chart.points.single().xFraction)
    }

    @Test
    fun normalizesHeightAgainstNiceCeilingLeavingHeadroom() {
        val chart = BlockedCallChartData.from(
            listOf(
                BlockedCallDay(0 * day, 1),
                BlockedCallDay(1 * day, 3),
            )
        )

        // peak 3 -> ceiling 4, so the tallest point sits at 0.75, never the top edge.
        assertEquals(4, chart.axisMax)
        assertEquals(0.25f, chart.points[0].yFraction)
        assertEquals(0.75f, chart.points[1].yFraction)
        assertEquals(4, chart.total)
        assertEquals(3, chart.peak)
        assertTrue(chart.hasActivity)
    }

    @Test
    fun niceCeilingLeavesHeadroomAtEveryScale() {
        assertEquals(1, BlockedCallChartData.niceCeil(0))
        assertEquals(2, BlockedCallChartData.niceCeil(1))
        assertEquals(4, BlockedCallChartData.niceCeil(3))
        assertEquals(6, BlockedCallChartData.niceCeil(5))
        assertEquals(10, BlockedCallChartData.niceCeil(6))
        assertEquals(15, BlockedCallChartData.niceCeil(12))
        assertEquals(20, BlockedCallChartData.niceCeil(15))
    }
}
