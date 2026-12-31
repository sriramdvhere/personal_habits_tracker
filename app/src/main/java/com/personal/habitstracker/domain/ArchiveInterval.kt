package com.personal.habitstracker.domain

import java.time.LocalDate

data class ArchiveInterval(
    val habitId: Long,
    val from: LocalDate,
    val to: LocalDate? = null
)
