package com.personal.habitstracker.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.personal.habitstracker.HabitsTrackerApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_TIME_CHANGED) return

        val pendingResult = goAsync()
        val app = context.applicationContext as HabitsTrackerApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val habits = app.container.repository.getAllHabitsWithHistory()
                    .map { (habit, _, _) -> habit }
                    .filter { it.reminderTime != null && !it.archived }
                app.container.reminderScheduler.rescheduleAll(habits)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
