package com.personal.habitstracker.domain

import com.personal.habitstracker.data.HabitRepository
import java.time.LocalDate

class MarkDoneUseCase(private val repository: HabitRepository) {

    // Returns null on success, or an error message string
    suspend fun toggle(habitId: Long, date: LocalDate): String? {
        val habit = repository.getHabitById(habitId) ?: return "Habit not found"
        val (_, completions, _) = repository.getHabitWithHistory(habitId)
        val period = PeriodCalculator.periodOf(date, habit.frequency)
        val existingInPeriod = completions.filter { it.date in period }

        return if (existingInPeriod.isEmpty()) {
            val error = HabitRules.canMarkDate(date, habit.startDate, LocalDate.now(), completions, habit.frequency)
            if (error != null) return error
            repository.markCompletion(habitId, date)
            null
        } else {
            repository.unmarkCompletion(habitId, existingInPeriod.first().date)
            null
        }
    }
}
