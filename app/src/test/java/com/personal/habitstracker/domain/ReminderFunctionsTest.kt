package com.personal.habitstracker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderFunctionsTest {

    private val zone = ZoneId.of("UTC")

    private fun habit(
        reminderTime: LocalTime? = LocalTime.of(9, 0),
        archived: Boolean = false,
        frequency: Frequency = Frequency.DAILY
    ) = Habit(
        id = 1L,
        name = "Test",
        frequency = frequency,
        iconKey = "star",
        colorKey = "blue",
        startDate = LocalDate.of(2024, 1, 1),
        reminderTime = reminderTime,
        archived = archived
    )

    @Test
    fun nextTriggerTimeReturnsTodayWhenReminderIsStillFuture() {
        val reminderTime = LocalTime.of(20, 0)
        val now = ZonedDateTime.of(2024, 1, 15, 10, 0, 0, 0, zone)
        val result = ReminderFunctions.nextTriggerTime(now, reminderTime)

        assertEquals(now.toLocalDate(), result.toLocalDate())
        assertEquals(reminderTime, result.toLocalTime())
    }

    @Test
    fun nextTriggerTimeReturnsTomorrowWhenReminderHasPassed() {
        val reminderTime = LocalTime.of(8, 0)
        val now = ZonedDateTime.of(2024, 1, 15, 10, 0, 0, 0, zone)
        val result = ReminderFunctions.nextTriggerTime(now, reminderTime)

        assertEquals(now.toLocalDate().plusDays(1), result.toLocalDate())
        assertEquals(reminderTime, result.toLocalTime())
    }

    @Test
    fun shouldFireReturnsFalseWhenNoReminderTime() {
        val h = habit(reminderTime = null)
        assertFalse(ReminderFunctions.shouldFire(h, emptyList(), emptyList(), LocalDate.now()))
    }

    @Test
    fun shouldFireReturnsFalseWhenHabitArchived() {
        val h = habit(archived = true)
        assertFalse(ReminderFunctions.shouldFire(h, emptyList(), emptyList(), LocalDate.now()))
    }

    @Test
    fun shouldFireReturnsFalseWhenPeriodAlreadyDone() {
        val today = LocalDate.now()
        val h = habit()
        val completion = Completion(habitId = 1L, date = today)
        assertFalse(ReminderFunctions.shouldFire(h, listOf(completion), emptyList(), today))
    }

    @Test
    fun shouldFireReturnsTrueWhenPeriodNotDone() {
        val today = LocalDate.now()
        val h = habit()
        assertTrue(ReminderFunctions.shouldFire(h, emptyList(), emptyList(), today))
    }
}
