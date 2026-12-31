package com.personal.habitstracker.ui

import android.content.Context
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
            HomeViewModel(repository, markDoneUseCase, context) as T
        modelClass.isAssignableFrom(ArchivedHabitsViewModel::class.java) ->
            ArchivedHabitsViewModel(repository) as T
        else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
