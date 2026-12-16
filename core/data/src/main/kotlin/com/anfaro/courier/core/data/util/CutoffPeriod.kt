package com.anfaro.courier.core.data.util

import java.time.LocalDate

/**
 * Shared cutoff-period logic (mirrors web `lib/earnings.ts`):
 * periods run 7th–20th and 21st–6th of the following month.
 */
fun cutoffPeriod(today: LocalDate): Pair<LocalDate, LocalDate> {
    val day = today.dayOfMonth
    return when {
        day in 7..20 -> today.withDayOfMonth(7) to today.withDayOfMonth(20)
        day >= 21 -> today.withDayOfMonth(21) to today.plusMonths(1).withDayOfMonth(6)
        else -> today.minusMonths(1).withDayOfMonth(21) to today.withDayOfMonth(6)
    }
}

fun shiftPeriod(start: LocalDate, direction: Int): Pair<LocalDate, LocalDate> {
    return if (start.dayOfMonth == 7) {
        if (direction < 0) {
            start.minusMonths(1).withDayOfMonth(21) to start.withDayOfMonth(6)
        } else {
            start.withDayOfMonth(21) to start.plusMonths(1).withDayOfMonth(6)
        }
    } else {
        if (direction < 0) {
            start.withDayOfMonth(7) to start.withDayOfMonth(20)
        } else {
            start.plusMonths(1).withDayOfMonth(7) to start.plusMonths(1).withDayOfMonth(20)
        }
    }
}
