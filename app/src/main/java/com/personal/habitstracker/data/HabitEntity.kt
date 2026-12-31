package com.personal.habitstracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.personal.habitstracker.domain.Frequency

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val frequency: Frequency,
    val iconKey: String,
    val colorKey: String,
    val startDate: Long,
    val reminderTime: Int?,
    val graceLimit: Int,
    val archived: Boolean
)
