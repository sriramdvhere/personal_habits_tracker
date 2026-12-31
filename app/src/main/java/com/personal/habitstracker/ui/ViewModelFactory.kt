package com.personal.habitstracker.ui

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.personal.habitstracker.data.HabitRepository
import com.personal.habitstracker.domain.MarkDoneUseCase
import com.personal.habitstracker.ui.archived.ArchivedHabitsViewModel
import com.personal.habitstracker.ui.home.HomeViewModel

class ViewModelFactory(
    private val repository: HabitRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    private val markDoneUseCase = MarkDoneUseCase(repository)

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(HomeViewModel::class.java) ->
            HomeViewModel(repository, markDoneUseCase, cancelNotification = { id -> NotificationManagerCompat.from(context).cancel(id) }) as T
        modelClass.isAssignableFrom(ArchivedHabitsViewModel::class.java) ->
            ArchivedHabitsViewModel(repository) as T
        else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
