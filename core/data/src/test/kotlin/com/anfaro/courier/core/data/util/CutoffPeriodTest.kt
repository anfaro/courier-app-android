package com.anfaro.courier.core.data.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CutoffPeriodTest {

    @Test
    fun periodContainingDate() {
        assertEquals(
            LocalDate.of(2026, 12, 7) to LocalDate.of(2026, 12, 20),
            cutoffPeriod(LocalDate.of(2026, 12, 10)),
        )
        assertEquals(
            LocalDate.of(2026, 12, 21) to LocalDate.of(2027, 1, 6),
            cutoffPeriod(LocalDate.of(2026, 12, 25)),
        )
        assertEquals(
            LocalDate.of(2026, 12, 21) to LocalDate.of(2027, 1, 6),
            cutoffPeriod(LocalDate.of(2027, 1, 3)),
        )
        assertEquals(
            LocalDate.of(2026, 11, 21) to LocalDate.of(2026, 12, 6),
            cutoffPeriod(LocalDate.of(2026, 12, 6)),
        )
    }

    @Test
    fun shiftBackAndForthAcrossYearBoundary() {
        val decSecondHalf = LocalDate.of(2026, 12, 21) to LocalDate.of(2027, 1, 6)
        val decFirstHalf = LocalDate.of(2026, 12, 7) to LocalDate.of(2026, 12, 20)
        val novSecondHalf = LocalDate.of(2026, 11, 21) to LocalDate.of(2026, 12, 6)

        assertEquals(decFirstHalf, shiftPeriod(decSecondHalf.first, -1))
        assertEquals(novSecondHalf, shiftPeriod(decFirstHalf.first, -1))
        assertEquals(decSecondHalf, shiftPeriod(decFirstHalf.first, 1))
        assertEquals(
            LocalDate.of(2027, 1, 7) to LocalDate.of(2027, 1, 20),
            shiftPeriod(decSecondHalf.first, 1),
        )
    }
}
