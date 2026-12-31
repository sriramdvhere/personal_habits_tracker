package com.personal.habitstracker.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.personal.habitstracker.HabitsTrackerApp
import com.personal.habitstracker.domain.MarkDoneUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class MarkDoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1L)
        if (habitId == -1L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as HabitsTrackerApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val markDoneUseCase = MarkDoneUseCase(app.container.repository)
                markDoneUseCase.toggle(habitId, LocalDate.now())
                NotificationManagerCompat.from(context).cancel(habitId.toInt())
            } finally {
                pendingResult.finish()
            }
        }
    }
}
