package com.anfaro.courier.core.data.salary

import java.time.LocalDate
import java.time.DayOfWeek

/** A cutoff payroll window plus its expected payday (yyyy-MM-dd strings). */
data class SalaryPeriod(
    val start: String,
    val end: String,
    val payDate: String,
)

/**
 * Mirrors the backend cutoff rules (lib/earnings.ts + lib/salary.ts):
 * periods are 7th–20th and 21st–6th; payday is the 6th (for periods
 * starting on the 7th) or 20th (starting on the 21st) of the following
 * month, rolled back to Friday when it falls on a weekend.
 */
object SalaryPeriods {

    private fun fmt(d: LocalDate): String = d.toString()

    fun periodFor(date: LocalDate): SalaryPeriod {
        val start = when {
            date.dayOfMonth in 7..20 -> date.withDayOfMonth(7)
            date.dayOfMonth >= 21 -> date.withDayOfMonth(21)
            else -> date.minusMonths(1).withDayOfMonth(21)
        }
        return windowForStart(start)
    }

    fun windowForStart(start: LocalDate): SalaryPeriod {
        val end = if (start.dayOfMonth == 21) {
            start.plusMonths(1).withDayOfMonth(6)
        } else {
            start.withDayOfMonth(20)
        }
        return SalaryPeriod(fmt(start), fmt(end), expectedPayDate(start))
    }

    /** The [count] periods ending with the one containing [date], newest first. */
    fun recentPeriods(date: LocalDate, count: Int): List<SalaryPeriod> {
        val result = mutableListOf<SalaryPeriod>()
        var cursor = periodFor(date)
        repeat(count) {
            result += cursor
            cursor = shift(cursor, -1)
        }
        return result
    }

    fun shift(period: SalaryPeriod, direction: Int): SalaryPeriod {
        val start = LocalDate.parse(period.start)
        val nextStart = if (start.dayOfMonth == 7) {
            if (direction > 0) start.plusMonths(1).withDayOfMonth(21)
            else start.minusMonths(1).withDayOfMonth(21)
        } else {
            if (direction > 0) start.plusMonths(1).withDayOfMonth(7)
            else start.withDayOfMonth(7)
        }
        return windowForStart(nextStart)
    }

    fun expectedPayDate(periodStart: LocalDate): String {
        val payDay = if (periodStart.dayOfMonth == 21) 20 else 6
        var pay = periodStart.plusMonths(1).withDayOfMonth(payDay)
        while (pay.dayOfWeek == DayOfWeek.SATURDAY || pay.dayOfWeek == DayOfWeek.SUNDAY) {
            pay = pay.minusDays(1)
        }
        return fmt(pay)
    }
}
