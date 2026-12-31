package com.personal.habitstracker.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

object PeriodCalculator {

    fun periodOf(date: LocalDate, frequency: Frequency): ClosedRange<LocalDate> {
        return when (frequency) {
            Frequency.DAILY -> date..date
            Frequency.WEEKLY -> {
                val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val sunday = date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                monday..sunday
            }
            Frequency.MONTHLY -> {
                val first = date.withDayOfMonth(1)
                val last = date.withDayOfMonth(date.lengthOfMonth())
                first..last
            }
        }
    }

    fun periodsFrom(
        startDate: LocalDate,
        today: LocalDate,
        frequency: Frequency
    ): List<ClosedRange<LocalDate>> {
        val todayPeriodStart = periodOf(today, frequency).start
        val periods = mutableListOf<ClosedRange<LocalDate>>()
        var current = periodOf(startDate, frequency)

        while (!current.start.isAfter(todayPeriodStart)) {
            periods.add(current)
            if (current.start == todayPeriodStart) break
            current = periodOf(current.endInclusive.plusDays(1), frequency)
        }

        return periods
    }

    fun isSkipped(
        period: ClosedRange<LocalDate>,
        archiveIntervals: List<ArchiveInterval>,
        completions: List<Completion>
    ): Boolean {
        val overlapsArchive = archiveIntervals.any { interval ->
            val intervalEnd = interval.to ?: LocalDate.MAX
            !period.start.isAfter(intervalEnd) && !period.endInclusive.isBefore(interval.from)
        }
        if (!overlapsArchive) return false
        return completions.none { it.date in period }
    }
}
