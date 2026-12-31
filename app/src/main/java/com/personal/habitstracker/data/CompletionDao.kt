package com.personal.habitstracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CompletionDao {
    @Query("SELECT * FROM completions WHERE habitId = :habitId ORDER BY date ASC")
    suspend fun getCompletionsForHabit(habitId: Long): List<CompletionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(completion: CompletionEntity)

    @Query("DELETE FROM completions WHERE habitId = :habitId AND date = :date")
    suspend fun deleteCompletion(habitId: Long, date: Long)

    @Query("SELECT MIN(date) FROM completions WHERE habitId = :habitId")
    suspend fun getEarliestDate(habitId: Long): Long?
}
