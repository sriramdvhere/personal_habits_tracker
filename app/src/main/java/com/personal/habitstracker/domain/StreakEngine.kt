package com.personal.habitstracker.domain

import java.time.LocalDate

enum class PeriodStatus { COMPLETED, GRACE_COVERED, MISSED, SKIPPED, OPEN }

data class PeriodResult(
    val period: ClosedRange<LocalDate>,
    val status: PeriodStatus,
    val graceUsedSoFar: Int
)

data class EngineResult(
    val periods: List<PeriodResult>,
    val currentStreak: Int,
    val bestStreak: Int,
    val graceUsed: Int,
    val graceLeft: Int,
    val completionRate: Double?
)

object StreakEngine {

    fun calculate(
        habit: Habit,
        completions: List<Completion>,
        archiveIntervals: List<ArchiveInterval>,
        today: LocalDate
    ): EngineResult {
        val periods = PeriodCalculator.periodsFrom(habit.startDate, today, habit.frequency)

        if (periods.isEmpty()) {
            return EngineResult(
                periods = emptyList(),
                currentStreak = 0,
                bestStreak = 0,
                graceUsed = 0,
                graceLeft = habit.graceLimit,
                completionRate = null
            )
        }

        val habitCompletions = completions.filter { it.habitId == habit.id }
        val habitIntervals = archiveIntervals.filter { it.habitId == habit.id }

        var currentStreak = 0
        var bestStreak = 0
        var graceUsed = 0
        var endedCompleted = 0
        var endedGraceCovered = 0
        var endedMissed = 0

        val periodResults = mutableListOf<PeriodResult>()

        for ((index, period) in periods.withIndex()) {
            val isOpenPeriod = index == periods.lastIndex
            val hasCompletion = habitCompletions.any { it.date in period }

            val status: PeriodStatus

            if (isOpenPeriod) {
                status = if (hasCompletion) PeriodStatus.COMPLETED else PeriodStatus.OPEN
                if (hasCompletion) {
                    currentStreak++
                    if (currentStreak > bestStreak) bestStreak = currentStreak
                }
            } else {
                val skipped = PeriodCalculator.isSkipped(period, habitIntervals, habitCompletions)
                status = when {
                    skipped -> PeriodStatus.SKIPPED
                    hasCompletion -> PeriodStatus.COMPLETED
                    graceUsed < habit.graceLimit -> PeriodStatus.GRACE_COVERED
                    else -> PeriodStatus.MISSED
                }

                when (status) {
                    PeriodStatus.COMPLETED -> {
                        currentStreak++
                        if (currentStreak > bestStreak) bestStreak = currentStreak
                        endedCompleted++
                    }
                    PeriodStatus.GRACE_COVERED -> {
                        graceUsed++
                        currentStreak++
                        if (currentStreak > bestStreak) bestStreak = currentStreak
                        endedGraceCovered++
                    }
                    PeriodStatus.MISSED -> {
                        currentStreak = 0
                        endedMissed++
                    }
                    PeriodStatus.SKIPPED -> { }
                    PeriodStatus.OPEN -> { }
                }
            }

            periodResults.add(PeriodResult(period, status, graceUsed))
        }

        val denominator = endedCompleted + endedGraceCovered + endedMissed
        val completionRate = if (denominator == 0) null
        else (endedCompleted + endedGraceCovered).toDouble() / denominator

        return EngineResult(
            periods = periodResults,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            graceUsed = graceUsed,
            graceLeft = maxOf(0, habit.graceLimit - graceUsed),
            completionRate = completionRate
        )
    }
}
