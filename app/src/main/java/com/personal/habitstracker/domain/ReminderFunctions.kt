package com.personal.habitstracker.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

object ReminderFunctions {

    /**
     * Returns the next LocalDateTime when a reminder should fire for [reminderTime]
     * in the system default zone. If [reminderTime] today is still in the future,
     * returns today at [reminderTime]; otherwise returns tomorrow at [reminderTime].
     * This is safe across DST changes because we work in LocalTime + system zone.
     */
    fun nextTriggerTime(now: ZonedDateTime, reminderTime: LocalTime): ZonedDateTime {
        val todayAtTime = now.toLocalDate().atTime(reminderTime).atZone(now.zone)
        return if (todayAtTime.isAfter(now)) todayAtTime
               else todayAtTime.plusDays(1)
    }

    /**
     * Returns true if the reminder should fire for this habit right now.
     * Does NOT fire if:
     * - habit has no reminderTime
     * - habit is archived
     * - the habit's current period is already completed
     */
    fun shouldFire(
        habit: Habit,
        completions: List<Completion>,
        archiveIntervals: List<ArchiveInterval>,
        today: LocalDate
    ): Boolean {
        if (habit.reminderTime == null) return false
        if (habit.archived) return false
        val period = PeriodCalculator.periodOf(today, habit.frequency)
        val isDone = completions.any { it.date in period }
        return !isDone
    }
}
