package com.personal.habitstracker.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PeriodCalculatorTest {

    @Test
    fun dailyPeriodIsSingleDay() {
        val date = LocalDate.of(2024, 3, 15)
        val period = PeriodCalculator.periodOf(date, Frequency.DAILY)
        assertEquals(date, period.start)
        assertEquals(date, period.endInclusive)
    }

    @Test
    fun weeklyPeriodIsMonToSun() {
        // Wednesday 2024-03-13 → Monday 2024-03-11 .. Sunday 2024-03-17
        val date = LocalDate.of(2024, 3, 13)
        val period = PeriodCalculator.periodOf(date, Frequency.WEEKLY)
        assertEquals(LocalDate.of(2024, 3, 11), period.start)
        assertEquals(LocalDate.of(2024, 3, 17), period.endInclusive)
    }

    @Test
    fun weeklyPeriodCrossingMonthBoundary() {
        // Wednesday 2024-05-01 → the week spans April 29 .. May 5
        val date = LocalDate.of(2024, 5, 1)
        val period = PeriodCalculator.periodOf(date, Frequency.WEEKLY)
        assertEquals(LocalDate.of(2024, 4, 29), period.start)
        assertEquals(LocalDate.of(2024, 5, 5), period.endInclusive)
    }

    @Test
    fun weeklyPeriodCrossingYearEnd() {
        // Wednesday 2025-01-01 → the week spans 2024-12-30 (Mon) .. 2025-01-05 (Sun)
        val date = LocalDate.of(2025, 1, 1)
        val period = PeriodCalculator.periodOf(date, Frequency.WEEKLY)
        assertEquals(LocalDate.of(2024, 12, 30), period.start)
        assertEquals(LocalDate.of(2025, 1, 5), period.endInclusive)
    }

    @Test
    fun monthlyPeriodFor28DayFebruary() {
        val date = LocalDate.of(2023, 2, 15)
        val period = PeriodCalculator.periodOf(date, Frequency.MONTHLY)
        assertEquals(LocalDate.of(2023, 2, 1), period.start)
        assertEquals(LocalDate.of(2023, 2, 28), period.endInclusive)
    }

    @Test
    fun monthlyPeriodFor29DayLeapFebruary() {
        val date = LocalDate.of(2024, 2, 15)
        val period = PeriodCalculator.periodOf(date, Frequency.MONTHLY)
        assertEquals(LocalDate.of(2024, 2, 1), period.start)
        assertEquals(LocalDate.of(2024, 2, 29), period.endInclusive)
    }

    @Test
    fun monthlyPeriodFor30DayMonth() {
        val date = LocalDate.of(2024, 4, 15)
        val period = PeriodCalculator.periodOf(date, Frequency.MONTHLY)
        assertEquals(LocalDate.of(2024, 4, 1), period.start)
        assertEquals(LocalDate.of(2024, 4, 30), period.endInclusive)
    }

    @Test
    fun monthlyPeriodFor31DayMonth() {
        val date = LocalDate.of(2024, 1, 15)
        val period = PeriodCalculator.periodOf(date, Frequency.MONTHLY)
        assertEquals(LocalDate.of(2024, 1, 1), period.start)
        assertEquals(LocalDate.of(2024, 1, 31), period.endInclusive)
    }

    @Test
    fun periodsFromIncludesFullFirstPeriod() {
        // startDate is mid-week; the first period should be the full week containing it
        val startDate = LocalDate.of(2024, 1, 3) // Wednesday
        val today = LocalDate.of(2024, 1, 10)    // next Wednesday
        val periods = PeriodCalculator.periodsFrom(startDate, today, Frequency.WEEKLY)

        // First period should start on Monday 2024-01-01, not on 2024-01-03
        assertEquals(LocalDate.of(2024, 1, 1), periods.first().start)
        assertEquals(LocalDate.of(2024, 1, 7), periods.first().endInclusive)
        assertEquals(2, periods.size)
    }

    @Test
    fun periodsFromEndsPeriodContainingToday() {
        // today = Wednesday 2024-01-17; last period should be the full week Mon..Sun containing it
        val startDate = LocalDate.of(2024, 1, 1) // Monday
        val today = LocalDate.of(2024, 1, 17)    // Wednesday
        val periods = PeriodCalculator.periodsFrom(startDate, today, Frequency.WEEKLY)

        assertEquals(LocalDate.of(2024, 1, 15), periods.last().start)
        assertEquals(LocalDate.of(2024, 1, 21), periods.last().endInclusive)
        assertEquals(3, periods.size)
    }
}
