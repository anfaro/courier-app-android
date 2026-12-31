package com.anfaro.courier.feature.sessions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class SessionPickerTest {

    @Test
    fun monthGridAlignsFirstDayMondayStart() {
        // Dec 2026 starts on a Tuesday; Monday-start leaves 1 blank.
        val grid = buildMonthGrid(YearMonth.of(2026, 12), DayOfWeek.MONDAY)
        assertNull(grid[0])
        assertEquals(LocalDate.of(2026, 12, 1), grid[1])
        assertEquals(0, grid.size % 7)
        assertEquals(31, grid.count { it != null })
    }

    @Test
    fun monthGridAlignsSundayStart() {
        // Dec 2026 starts Tuesday; Sunday-start leaves 2 blanks.
        val grid = buildMonthGrid(YearMonth.of(2026, 12), DayOfWeek.SUNDAY)
        assertNull(grid[0])
        assertNull(grid[1])
        assertEquals(LocalDate.of(2026, 12, 1), grid[2])
    }

    @Test
    fun monthGridFebruaryNonLeap() {
        // Feb 2026 starts Sunday; Monday-start: 6 blanks + 28 days = 34 -> 35 cells.
        val grid = buildMonthGrid(YearMonth.of(2026, 2), DayOfWeek.MONDAY)
        assertEquals(35, grid.size)
        assertEquals(LocalDate.of(2026, 2, 1), grid[6])
        assertEquals(LocalDate.of(2026, 2, 28), grid[33])
        assertNull(grid[34])
    }

    @Test
    fun parseTimeFieldsPadsAndClamps() {
        val fallback = LocalTime.of(7, 6)
        assertEquals(LocalTime.of(7, 5), parseTimeFields("7", "5", fallback))
        assertEquals(LocalTime.of(23, 59), parseTimeFields("99", "99", fallback))
        assertEquals(LocalTime.of(0, 0), parseTimeFields("00", "00", fallback))
    }

    @Test
    fun parseTimeFieldsFallsBackOnBlankOrInvalid() {
        val fallback = LocalTime.of(7, 6)
        assertEquals(fallback, parseTimeFields("", "", fallback))
        assertEquals(LocalTime.of(7, 30), parseTimeFields("x", "30", fallback))
        assertTrue(parseTimeFields("24", "60", fallback).hour in 0..23)
    }
}
