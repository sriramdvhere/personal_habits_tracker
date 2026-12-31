package com.personal.habitstracker.reminder

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.personal.habitstracker.HabitsTrackerApp
import com.personal.habitstracker.MainActivity
import com.personal.habitstracker.R
import com.personal.habitstracker.domain.Frequency
import com.personal.habitstracker.domain.Habit
import com.personal.habitstracker.domain.ReminderFunctions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1L)
        if (habitId == -1L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as HabitsTrackerApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val (habit, completions, archiveIntervals) =
                    app.container.repository.getHabitWithHistory(habitId)
                val today = LocalDate.now()

                if (ReminderFunctions.shouldFire(habit, completions, archiveIntervals, today)) {
                    postNotification(context, habit)
                }

                app.container.reminderScheduler.schedule(habit)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postNotification(context: Context, habit: Habit) {
        val frequencyLabel = when (habit.frequency) {
            Frequency.DAILY -> "Daily habit"
            Frequency.WEEKLY -> "Weekly habit"
            Frequency.MONTHLY -> "Monthly habit"
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to_habit", habit.id)
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context, habit.id.toInt(), tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markDoneIntent = Intent(context, MarkDoneReceiver::class.java).apply {
            putExtra(ReminderScheduler.EXTRA_HABIT_ID, habit.id)
        }
        val markDonePendingIntent = PendingIntent.getBroadcast(
            context, (habit.id + 10000).toInt(), markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, HabitsTrackerApp.REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(habit.name)
            .setContentText(frequencyLabel)
            .setContentIntent(tapPendingIntent)
            .addAction(R.drawable.ic_notification, "Mark done", markDonePendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(habit.id.toInt(), notification)
    }
}
