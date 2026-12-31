package com.anfaro.courier.core.designsystem.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CourierPickersTest {

    @Test
    fun monthGridAlignsFirstDayMondayStart() {
        val grid = buildMonthGrid(YearMonth.of(2026, 12), DayOfWeek.MONDAY)
        assertNull(grid[0])
        assertEquals(LocalDate.of(2026, 12, 1), grid[1])
        assertEquals(0, grid.size % 7)
        assertEquals(31, grid.count { it != null })
    }

    @Test
    fun monthGridAlignsSundayStart() {
        val grid = buildMonthGrid(YearMonth.of(2026, 12), DayOfWeek.SUNDAY)
        assertNull(grid[0])
        assertNull(grid[1])
        assertEquals(LocalDate.of(2026, 12, 1), grid[2])
    }

    @Test
    fun monthGridFebruaryNonLeap() {
        val grid = buildMonthGrid(YearMonth.of(2026, 2), DayOfWeek.MONDAY)
        assertEquals(35, grid.size)
        assertEquals(LocalDate.of(2026, 2, 1), grid[6])
        assertEquals(LocalDate.of(2026, 2, 28), grid[33])
        assertNull(grid[34])
    }
}
