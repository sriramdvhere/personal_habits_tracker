package com.personal.habitstracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class ImportDao {
    @Query("DELETE FROM completions") protected abstract suspend fun clearCompletions()
    @Query("DELETE FROM archive_intervals") protected abstract suspend fun clearArchiveIntervals()
    @Query("DELETE FROM habits") protected abstract suspend fun clearHabits()

    @Insert protected abstract suspend fun insertHabits(habits: List<HabitEntity>)
    @Insert protected abstract suspend fun insertCompletions(completions: List<CompletionEntity>)
    @Insert protected abstract suspend fun insertArchiveIntervals(intervals: List<ArchiveIntervalEntity>)

    @Transaction
    open suspend fun replaceAll(
        habits: List<HabitEntity>,
        completions: List<CompletionEntity>,
        archiveIntervals: List<ArchiveIntervalEntity>
    ) {
        clearCompletions()
        clearArchiveIntervals()
        clearHabits()
        insertHabits(habits)
        insertCompletions(completions)
        insertArchiveIntervals(archiveIntervals)
    }
}
