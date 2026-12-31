package com.personal.habitstracker.domain

import com.personal.habitstracker.data.HabitRepository
import java.time.LocalDate

class ArchiveUseCase(private val repository: HabitRepository) {
    suspend fun archive(habitId: Long) {
        repository.archiveHabit(habitId, LocalDate.now())
    }
    suspend fun restore(habitId: Long) {
        repository.restoreHabit(habitId, LocalDate.now())
    }
}
