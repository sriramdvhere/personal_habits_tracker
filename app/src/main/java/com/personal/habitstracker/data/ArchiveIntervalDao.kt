package com.personal.habitstracker.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ArchiveIntervalDao {
    @Query("SELECT * FROM archive_intervals WHERE habitId = :habitId ORDER BY fromDate ASC")
    suspend fun getIntervalsForHabit(habitId: Long): List<ArchiveIntervalEntity>

    @Insert
    suspend fun insertInterval(interval: ArchiveIntervalEntity)

    @Query("UPDATE archive_intervals SET toDate = :toDate WHERE habitId = :habitId AND toDate IS NULL")
    suspend fun closeOpenInterval(habitId: Long, toDate: Long)
}
