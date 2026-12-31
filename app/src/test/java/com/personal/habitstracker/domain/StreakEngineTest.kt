package com.personal.habitstracker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StreakEngineTest {

    private val startDate = LocalDate.of(2024, 1, 1)

    private fun habit(
        id: Long = 1L,
        frequency: Frequency = Frequency.DAILY,
        grace: Int = 0,
        start: LocalDate = startDate
    ) = Habit(
        id = id,
        name = "Test",
        frequency = frequency,
        iconKey = "star",
        colorKey = "blue",
        startDate = start,
        graceLimit = grace
    )

    private fun completions(vararg dates: LocalDate, habitId: Long = 1L): List<Completion> =
        dates.map { Completion(habitId, it) }

    private fun calculate(
        habit: Habit,
        completions: List<Completion> = emptyList(),
        archiveIntervals: List<ArchiveInterval> = emptyList(),
        today: LocalDate
    ) = StreakEngine.calculate(habit, completions, archiveIntervals, today)

    @Test
    fun dailyNoMisses() {
        val today = LocalDate.of(2024, 1, 4)
        val comps = completions(
            LocalDate.of(2024, 1, 1),
            LocalDate.of(2024, 1, 2),
            LocalDate.of(2024, 1, 3),
            LocalDate.of(2024, 1, 4)
        )
        val result = calculate(habit(), comps, today = today)

        assertEquals(4, result.currentStreak)
        assertEquals(4, result.bestStreak)
        assertEquals(0, result.graceUsed)
        assertEquals(PeriodStatus.COMPLETED, result.periods.last().status)
    }

    @Test
    fun missesCoveredByGrace() {
        val today = LocalDate.of(2024, 1, 4)
        val comps = completions(
            LocalDate.of(2024, 1, 1),
            LocalDate.of(2024, 1, 3),
            LocalDate.of(2024, 1, 4)
        )
        val result = calculate(habit(grace = 1), comps, today = today)

        assertEquals(4, result.currentStreak)
        assertEquals(1, result.graceUsed)
        assertEquals(0, result.graceLeft)
        assertEquals(PeriodStatus.GRACE_COVERED, result.periods[1].status)
    }

    @Test
    fun graceExhaustedThenReset() {
        // grace=1, two consecutive misses after a completed period
        val today = LocalDate.of(2024, 1, 5)
        val comps = completions(
            LocalDate.of(2024, 1, 1),
            LocalDate.of(2024, 1, 4)
        )
        val result = calculate(habit(grace = 1), comps, today = today)

        // Jan1=COMPLETED, Jan2=GRACE_COVERED, Jan3=MISSED, Jan4=COMPLETED, Jan5=OPEN
        assertEquals(PeriodStatus.COMPLETED, result.periods[0].status)
        assertEquals(PeriodStatus.GRACE_COVERED, result.periods[1].status)
        assertEquals(PeriodStatus.MISSED, result.periods[2].status)
        assertEquals(PeriodStatus.COMPLETED, result.periods[3].status)
        assertEquals(1, result.currentStreak)
        assertEquals(2, result.bestStreak)
        assertEquals(1, result.graceUsed)
    }

    @Test
    fun leadingMissesUseGrace() {
        // No completions in the first two periods; grace covers them
        val today = LocalDate.of(2024, 1, 5)
        val comps = completions(
            LocalDate.of(2024, 1, 4),
            LocalDate.of(2024, 1, 5)
        )
        val result = calculate(habit(grace = 2), comps, today = today)

        // Jan1=GRACE, Jan2=GRACE, Jan3=MISSED, Jan4=COMPLETED, Jan5=OPEN→COMPLETED
        assertEquals(PeriodStatus.GRACE_COVERED, result.periods[0].status)
        assertEquals(PeriodStatus.GRACE_COVERED, result.periods[1].status)
        assertEquals(PeriodStatus.MISSED, result.periods[2].status)
        assertEquals(2, result.graceUsed)
        assertEquals(2, result.currentStreak)
    }

    @Test
    fun abandonedHabitGrowsByGraceThenResets() {
        // No completions, grace=2, 6 periods total
        val today = LocalDate.of(2024, 1, 6)
        val result = calculate(habit(grace = 2), today = today)

        // Jan1=GRACE, Jan2=GRACE, Jan3=MISSED, Jan4=MISSED, Jan5=MISSED, Jan6=OPEN
        assertEquals(PeriodStatus.GRACE_COVERED, result.periods[0].status)
        assertEquals(PeriodStatus.GRACE_COVERED, result.periods[1].status)
        assertEquals(PeriodStatus.MISSED, result.periods[2].status)
        assertEquals(0, result.currentStreak)
        assertEquals(2, result.bestStreak)
        assertEquals(2, result.graceUsed)
    }

    @Test
    fun currentPeriodOpenNotDone() {
        val today = LocalDate.of(2024, 1, 2)
        val comps = completions(LocalDate.of(2024, 1, 1))
        val result = calculate(habit(), comps, today = today)

        assertEquals(PeriodStatus.OPEN, result.periods.last().status)
        assertEquals(1, result.currentStreak)
    }

    @Test
    fun currentPeriodOpenAlreadyDone() {
        val today = LocalDate.of(2024, 1, 2)
        val comps = completions(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 2))
        val result = calculate(habit(), comps, today = today)

        assertEquals(PeriodStatus.COMPLETED, result.periods.last().status)
        assertEquals(2, result.currentStreak)
    }

    @Test
    fun weeklyHabit() {
        // Week 1: 2024-01-01..07, Week 2: 01-08..14, Week 3: 01-15..21 (open, today=01-21)
        val today = LocalDate.of(2024, 1, 21) // Sunday, still in week 3
        val comps = completions(
            LocalDate.of(2024, 1, 5),  // week 1
            LocalDate.of(2024, 1, 10)  // week 2
        )
        val result = calculate(habit(frequency = Frequency.WEEKLY), comps, today = today)

        assertEquals(3, result.periods.size)
        assertEquals(PeriodStatus.COMPLETED, result.periods[0].status)
        assertEquals(PeriodStatus.COMPLETED, result.periods[1].status)
        assertEquals(PeriodStatus.OPEN, result.periods[2].status)
        assertEquals(2, result.currentStreak)
    }

    @Test
    fun monthlyHabit() {
        // Jan, Feb, Mar 2024 (today = 2024-03-10, March is OPEN)
        val start = LocalDate.of(2024, 1, 15)
        val today = LocalDate.of(2024, 3, 10)
        val comps = completions(
            LocalDate.of(2024, 1, 20),
            LocalDate.of(2024, 2, 25)
        )
        val result = calculate(
            habit(frequency = Frequency.MONTHLY, start = start),
            comps,
            today = today
        )

        assertEquals(3, result.periods.size)
        assertEquals(PeriodStatus.COMPLETED, result.periods[0].status)
        assertEquals(PeriodStatus.COMPLETED, result.periods[1].status)
        assertEquals(PeriodStatus.OPEN, result.periods[2].status)
        assertEquals(2, result.currentStreak)
    }

    @Test
    fun archivePauseNoCompletionInOverlap() {
        // Jan 2 and Jan 3 are archived with no completions → both SKIPPED
        val today = LocalDate.of(2024, 1, 4)
        val comps = completions(LocalDate.of(2024, 1, 1))
        val intervals = listOf(
            ArchiveInterval(1L, LocalDate.of(2024, 1, 2), LocalDate.of(2024, 1, 3))
        )
        val result = calculate(habit(), comps, intervals, today)

        assertEquals(PeriodStatus.COMPLETED, result.periods[0].status)
        assertEquals(PeriodStatus.SKIPPED, result.periods[1].status)
        assertEquals(PeriodStatus.SKIPPED, result.periods[2].status)
        assertEquals(PeriodStatus.OPEN, result.periods[3].status)
        // streak from Jan 1 is maintained through skipped periods
        assertEquals(1, result.currentStreak)
    }

    @Test
    fun archivePauseWithCompletionInOverlap() {
        // Jan 2 is archived but HAS a completion → COMPLETED, not skipped
        val today = LocalDate.of(2024, 1, 4)
        val comps = completions(
            LocalDate.of(2024, 1, 1),
            LocalDate.of(2024, 1, 2)
        )
        val intervals = listOf(
            ArchiveInterval(1L, LocalDate.of(2024, 1, 2), LocalDate.of(2024, 1, 3))
        )
        val result = calculate(habit(), comps, intervals, today)

        assertEquals(PeriodStatus.COMPLETED, result.periods[0].status)
        assertEquals(PeriodStatus.COMPLETED, result.periods[1].status) // archived but completed
        assertEquals(PeriodStatus.SKIPPED, result.periods[2].status)
        assertEquals(2, result.currentStreak)
    }

    @Test
    fun graceRestoredAfterBackfillingMissedPeriod() {
        // Without Jan 1 completion: Jan1=GRACE_COVERED, Jan2=MISSED
        // After adding Jan 1 completion: Jan1=COMPLETED, Jan2=GRACE_COVERED (grace freed)
        val today = LocalDate.of(2024, 1, 4)

        val resultBefore = calculate(
            habit(grace = 1),
            completions(LocalDate.of(2024, 1, 3)),
            today = today
        )
        assertEquals(PeriodStatus.GRACE_COVERED, resultBefore.periods[0].status)
        assertEquals(PeriodStatus.MISSED, resultBefore.periods[1].status)

        val resultAfter = calculate(
            habit(grace = 1),
            completions(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 3)),
            today = today
        )
        assertEquals(PeriodStatus.COMPLETED, resultAfter.periods[0].status)
        assertEquals(PeriodStatus.GRACE_COVERED, resultAfter.periods[1].status)
    }

    @Test
    fun loweringGraceLimit() {
        val today = LocalDate.of(2024, 1, 4)

        // graceLimit=2: Jan1=GRACE, Jan2=GRACE, Jan3=MISSED
        val resultHighGrace = calculate(habit(grace = 2), today = today)
        assertEquals(PeriodStatus.GRACE_COVERED, resultHighGrace.periods[0].status)
        assertEquals(PeriodStatus.GRACE_COVERED, resultHighGrace.periods[1].status)
        assertEquals(PeriodStatus.MISSED, resultHighGrace.periods[2].status)

        // graceLimit=1: Jan1=GRACE, Jan2=MISSED, Jan3=MISSED
        val resultLowGrace = calculate(habit(grace = 1), today = today)
        assertEquals(PeriodStatus.GRACE_COVERED, resultLowGrace.periods[0].status)
        assertEquals(PeriodStatus.MISSED, resultLowGrace.periods[1].status)
        assertEquals(PeriodStatus.MISSED, resultLowGrace.periods[2].status)
        assertEquals(1, resultLowGrace.graceUsed)
        assertEquals(0, resultLowGrace.graceLeft)
    }

    @Test
    fun bestStreak() {
        val today = LocalDate.of(2024, 1, 10)
        val comps = completions(
            LocalDate.of(2024, 1, 1),
            LocalDate.of(2024, 1, 2),
            LocalDate.of(2024, 1, 3),
            // Jan 4 missed
            LocalDate.of(2024, 1, 5),
            LocalDate.of(2024, 1, 6)
        )
        val result = calculate(habit(), comps, today = today)

        // streak1=3 (Jan1-3), reset, streak2=2 (Jan5-6), then misses, today open
        assertEquals(3, result.bestStreak)
        assertEquals(0, result.currentStreak)
    }

    @Test
    fun completionRateNoEndedPeriod() {
        // Only one period (startDate = today), no completions → denominator = 0 → null
        val today = LocalDate.of(2024, 1, 1)
        val result = calculate(habit(start = today), today = today)

        assertNull(result.completionRate)
    }

    @Test
    fun blockedSecondMarkInPeriod() {
        // A weekly habit already has a completion on Jan 1; marking Jan 2 (same week) is blocked
        val startDate = LocalDate.of(2024, 1, 1) // Monday
        val today = LocalDate.of(2024, 1, 2)
        val existing = completions(LocalDate.of(2024, 1, 1))

        val error = HabitRules.canMarkDate(
            date = LocalDate.of(2024, 1, 2),
            startDate = startDate,
            today = today,
            existingCompletions = existing,
            frequency = Frequency.WEEKLY
        )

        assertNotNull(error)
    }
}
