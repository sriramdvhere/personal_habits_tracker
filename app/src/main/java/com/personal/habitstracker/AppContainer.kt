package com.personal.habitstracker

import android.content.Context
import androidx.room.Room
import com.personal.habitstracker.data.HabitRepository
import com.personal.habitstracker.data.HabitRepositoryImpl
import com.personal.habitstracker.data.HabitsDatabase
import com.personal.habitstracker.reminder.ReminderScheduler

class AppContainer(context: Context) {
    val context: Context = context.applicationContext

    val database: HabitsDatabase = Room.databaseBuilder(
        this.context,
        HabitsDatabase::class.java,
        "habits_tracker.db"
    ).build()

    val repository: HabitRepository = HabitRepositoryImpl(
        database.habitDao(),
        database.completionDao(),
        database.archiveIntervalDao(),
        database.importDao()
    )

    val reminderScheduler = ReminderScheduler(this.context)
}
