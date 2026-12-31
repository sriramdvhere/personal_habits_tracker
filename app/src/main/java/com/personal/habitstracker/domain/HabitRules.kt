package com.personal.habitstracker.domain

import java.time.LocalDate

object HabitRules {

    fun validateName(name: String): String? {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return "Name is required"
        if (trimmed.length > 50) return "Name must be 50 characters or fewer"
        return null
    }

    fun validateGraceLimit(limit: Int): String? {
        if (limit < 0) return "Grace limit cannot be negative"
        if (limit > 99) return "Grace limit cannot exceed 99"
        return null
    }

    fun canMarkDate(
        date: LocalDate,
        startDate: LocalDate,
        today: LocalDate,
        existingCompletions: List<Completion>,
        frequency: Frequency
    ): String? {
        if (date.isBefore(startDate)) return "Cannot mark a date before the habit's start date"
        if (date.isAfter(today)) return "Cannot mark a future date"
        val period = PeriodCalculator.periodOf(date, frequency)
        if (existingCompletions.any { it.date in period }) return "This period already has a completion"
        return null
    }

    fun validateStartDateChange(
        newStart: LocalDate,
        today: LocalDate,
        earliestCompletion: LocalDate?
    ): String? {
        if (newStart.isAfter(today)) return "Start date cannot be in the future"
        if (earliestCompletion != null && newStart.isAfter(earliestCompletion)) {
            return "Start date cannot be later than the earliest completion"
        }
        return null
    }

    fun validateIconKey(key: String, validKeys: Set<String>): String? {
        if (key !in validKeys) return "Invalid icon key"
        return null
    }

    fun validateColorKey(key: String, validKeys: Set<String>): String? {
        if (key !in validKeys) return "Invalid color key"
        return null
    }
}
