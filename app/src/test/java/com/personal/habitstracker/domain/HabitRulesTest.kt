package com.personal.habitstracker.domain

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class HabitRulesTest {

    // --- validateName ---

    @Test
    fun blankNameIsInvalid() {
        assertNotNull(HabitRules.validateName("   "))
        assertNotNull(HabitRules.validateName(""))
    }

    @Test
    fun nameTooLong() {
        val name = "a".repeat(51)
        assertNotNull(HabitRules.validateName(name))
    }

    @Test
    fun validNameAccepted() {
        assertNull(HabitRules.validateName("Morning run"))
        assertNull(HabitRules.validateName("a".repeat(50)))
    }

    // --- validateGraceLimit ---

    @Test
    fun graceLimitZeroIsValid() {
        assertNull(HabitRules.validateGraceLimit(0))
    }

    @Test
    fun graceLimitNegativeIsInvalid() {
        assertNotNull(HabitRules.validateGraceLimit(-1))
    }

    @Test
    fun graceLimitAbove99IsInvalid() {
        assertNotNull(HabitRules.validateGraceLimit(100))
    }

    // --- canMarkDate ---

    @Test
    fun canMarkTodayNoExistingCompletion() {
        val today = LocalDate.of(2024, 1, 5)
        val result = HabitRules.canMarkDate(
            date = today,
            startDate = LocalDate.of(2024, 1, 1),
            today = today,
            existingCompletions = emptyList(),
            frequency = Frequency.DAILY
        )
        assertNull(result)
    }

    @Test
    fun cannotMarkBeforeStartDate() {
        val startDate = LocalDate.of(2024, 1, 5)
        val today = LocalDate.of(2024, 1, 10)
        val result = HabitRules.canMarkDate(
            date = LocalDate.of(2024, 1, 4),
            startDate = startDate,
            today = today,
            existingCompletions = emptyList(),
            frequency = Frequency.DAILY
        )
        assertNotNull(result)
    }

    @Test
    fun cannotMarkFutureDate() {
        val today = LocalDate.of(2024, 1, 10)
        val result = HabitRules.canMarkDate(
            date = LocalDate.of(2024, 1, 11),
            startDate = LocalDate.of(2024, 1, 1),
            today = today,
            existingCompletions = emptyList(),
            frequency = Frequency.DAILY
        )
        assertNotNull(result)
    }

    @Test
    fun cannotMarkSecondTimeInPeriod() {
        val today = LocalDate.of(2024, 1, 10)
        val existing = listOf(Completion(1L, LocalDate.of(2024, 1, 8)))
        // Weekly habit — Jan 8 and Jan 9 are in the same week (Jan 8=Mon..Jan 14=Sun)
        val result = HabitRules.canMarkDate(
            date = LocalDate.of(2024, 1, 9),
            startDate = LocalDate.of(2024, 1, 1),
            today = today,
            existingCompletions = existing,
            frequency = Frequency.WEEKLY
        )
        assertNotNull(result)
    }

    // --- validateStartDateChange ---

    @Test
    fun startDateChangeBeforeEarliestCompletion() {
        // newStart is before the earliest completion → should be valid
        val today = LocalDate.of(2024, 1, 10)
        val earliest = LocalDate.of(2024, 1, 5)
        val result = HabitRules.validateStartDateChange(
            newStart = LocalDate.of(2024, 1, 3),
            today = today,
            earliestCompletion = earliest
        )
        assertNull(result)
    }

    @Test
    fun startDateChangeAfterToday() {
        val today = LocalDate.of(2024, 1, 10)
        val result = HabitRules.validateStartDateChange(
            newStart = LocalDate.of(2024, 1, 11),
            today = today,
            earliestCompletion = null
        )
        assertNotNull(result)
    }
}
