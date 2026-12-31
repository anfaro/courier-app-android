package com.anfaro.courier.feature.sessions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class SessionPickerTest {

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
