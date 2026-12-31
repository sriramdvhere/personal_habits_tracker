package com.personal.habitstracker.data

import com.personal.habitstracker.domain.ArchiveInterval
import com.personal.habitstracker.domain.Completion
import com.personal.habitstracker.domain.Habit
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface HabitRepository {
    fun getActiveHabits(): Flow<List<Habit>>
    fun getArchivedHabits(): Flow<List<Habit>>
    suspend fun getHabitById(id: Long): Habit?
    suspend fun insertHabit(habit: Habit): Long
    suspend fun updateHabit(habit: Habit)
    suspend fun deleteHabit(id: Long)
    suspend fun markCompletion(habitId: Long, date: LocalDate)
    suspend fun unmarkCompletion(habitId: Long, date: LocalDate)
    suspend fun archiveHabit(habitId: Long, today: LocalDate)
    suspend fun restoreHabit(habitId: Long, today: LocalDate)
    suspend fun getEarliestCompletionDate(habitId: Long): LocalDate?
    suspend fun getHabitWithHistory(habitId: Long): Triple<Habit, List<Completion>, List<ArchiveInterval>>
    suspend fun getAllHabitsWithHistory(): List<Triple<Habit, List<Completion>, List<ArchiveInterval>>>
    suspend fun replaceAll(habits: List<Habit>, completions: List<Completion>, archiveIntervals: List<ArchiveInterval>)
}
