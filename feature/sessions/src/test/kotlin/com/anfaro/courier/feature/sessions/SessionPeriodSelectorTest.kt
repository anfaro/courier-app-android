package com.anfaro.courier.feature.sessions

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SessionPeriodSelectorTest {

    @Test
    fun offsetZeroIsCurrentPeriod() {
        assertEquals(
            LocalDate.of(2026, 12, 7) to LocalDate.of(2026, 12, 20),
            periodRangeForOffset(0, LocalDate.of(2026, 12, 10)),
        )
    }

    @Test
    fun negativeOffsetsStepBackPeriodByPeriod() {
        val today = LocalDate.of(2026, 12, 10)
        assertEquals(
            LocalDate.of(2026, 11, 21) to LocalDate.of(2026, 12, 6),
            periodRangeForOffset(-1, today),
        )
        assertEquals(
            LocalDate.of(2026, 11, 7) to LocalDate.of(2026, 11, 20),
            periodRangeForOffset(-2, today),
        )
    }

    @Test
    fun offsetsCrossYearBoundary() {
        // Today sits in 21 Dec 2026 – 6 Jan 2027; one back is 7–20 Dec 2026.
        assertEquals(
            LocalDate.of(2026, 12, 7) to LocalDate.of(2026, 12, 20),
            periodRangeForOffset(-1, LocalDate.of(2027, 1, 3)),
        )
    }

    @Test
    fun positiveOffsetsClampAtCurrentPeriod() {
        val today = LocalDate.of(2026, 12, 10)
        assertEquals(periodRangeForOffset(0, today), periodRangeForOffset(3, today))
    }
}
