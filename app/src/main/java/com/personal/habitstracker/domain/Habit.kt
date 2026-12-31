package com.personal.habitstracker.domain

import java.time.LocalDate
import java.time.LocalTime

data class Habit(
    val id: Long = 0,
    val name: String,
    val frequency: Frequency,
    val iconKey: String,
    val colorKey: String,
    val startDate: LocalDate,
    val reminderTime: LocalTime? = null,
    val graceLimit: Int = 0,
    val archived: Boolean = false
)
