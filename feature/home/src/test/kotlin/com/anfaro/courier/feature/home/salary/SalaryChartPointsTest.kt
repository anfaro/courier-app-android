package com.anfaro.courier.feature.home.salary

import com.anfaro.courier.core.data.salary.SalaryPeriods
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SalaryChartPointsTest {

    @Test
    fun periodsAreZeroFilledAndChronological() {
        val period = SalaryPeriods.windowForStart(LocalDate.of(2026, 12, 7))
        val days = listOf(
            SalaryDayRow("2026-12-09", delivered = 5, earnings = 7_500L),
            SalaryDayRow("2026-12-07", delivered = 3, earnings = 4_500L),
        )
        val points = buildSalaryChartPoints(period, days)
        assertEquals(14, points.size)
        assertEquals(LocalDate.of(2026, 12, 7), points.first().date)
        assertEquals(LocalDate.of(2026, 12, 20), points.last().date)
        assertEquals(4_500L, points[0].earnings)
        assertEquals(0L, points[1].earnings)
        assertEquals(7_500L, points[2].earnings)
        assertEquals(5, points[2].delivered)
        assertTrue(points.zipWithNext().all { (a, b) -> b.date == a.date.plusDays(1) })
    }

    @Test
    fun secondHalfPeriodCrossesYearBoundary() {
        val period = SalaryPeriods.windowForStart(LocalDate.of(2026, 12, 21))
        val points = buildSalaryChartPoints(period, emptyList())
        // Future dates past today are truncated (no flat zero tail).
        val expectedLast = minOf(LocalDate.of(2027, 1, 6), LocalDate.now())
        assertEquals(expectedLast, points.last().date)
        assertTrue(points.all { it.earnings == 0L })
        assertTrue(points.zipWithNext().all { (a, b) -> b.date == a.date.plusDays(1) })
    }
}
