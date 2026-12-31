package com.personal.habitstracker.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.personal.habitstracker.domain.Habit
import com.personal.habitstracker.domain.ReminderFunctions
import java.time.ZonedDateTime

class ReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(habit: Habit) {
        val reminderTime = habit.reminderTime ?: return
        val now = ZonedDateTime.now()
        val triggerTime = ReminderFunctions.nextTriggerTime(now, reminderTime)
        val triggerMillis = triggerTime.toInstant().toEpochMilli()

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerMillis,
            buildPendingIntent(habit.id)
        )
    }

    fun cancel(habitId: Long) {
        alarmManager.cancel(buildPendingIntent(habitId))
    }

    fun cancelNotification(habitId: Long) {
        NotificationManagerCompat.from(context).cancel(habitId.toInt())
    }

    fun reschedule(habit: Habit) {
        cancel(habit.id)
        schedule(habit)
    }

    fun rescheduleAll(habits: List<Habit>) {
        habits.forEach { reschedule(it) }
    }

    private fun buildPendingIntent(habitId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_HABIT_ID, habitId)
        }
        return PendingIntent.getBroadcast(
            context,
            habitId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val EXTRA_HABIT_ID = "habit_id"
    }
}
