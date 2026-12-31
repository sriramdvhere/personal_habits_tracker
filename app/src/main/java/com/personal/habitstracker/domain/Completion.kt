package com.personal.habitstracker.domain

import java.time.LocalDate

data class Completion(
    val habitId: Long,
    val date: LocalDate
)
