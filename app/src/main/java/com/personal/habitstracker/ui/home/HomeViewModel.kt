package com.personal.habitstracker.ui.home

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.habitstracker.data.HabitRepository
import com.personal.habitstracker.domain.EngineResult
import com.personal.habitstracker.domain.Habit
import com.personal.habitstracker.domain.MarkDoneUseCase
import com.personal.habitstracker.domain.PeriodCalculator
import com.personal.habitstracker.domain.StreakEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HabitCardUiState(
    val habit: Habit,
    val engineResult: EngineResult,
    val isDoneToday: Boolean
)

class HomeViewModel(
    private val repository: HabitRepository,
    private val markDoneUseCase: MarkDoneUseCase,
    private val context: Context
) : ViewModel() {

    private val _habits = MutableStateFlow<List<HabitCardUiState>>(emptyList())
    val habits: StateFlow<List<HabitCardUiState>> = _habits.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private var lastToggled: Pair<Long, LocalDate>? = null

    init {
        observeHabits()
    }

    private fun observeHabits() {
        viewModelScope.launch {
            repository.getActiveHabits().collect { habits ->
                _habits.value = buildUiStates(habits)
            }
        }
    }

    private suspend fun buildUiStates(habits: List<Habit>): List<HabitCardUiState> {
        val today = LocalDate.now()
        return habits.map { habit ->
            val (_, completions, archiveIntervals) = repository.getHabitWithHistory(habit.id)
            val engineResult = StreakEngine.calculate(habit, completions, archiveIntervals, today)
            val todayPeriod = PeriodCalculator.periodOf(today, habit.frequency)
            val isDoneToday = completions.any { it.date in todayPeriod }
            HabitCardUiState(habit, engineResult, isDoneToday)
        }
    }

    fun toggleDone(habitId: Long) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val error = markDoneUseCase.toggle(habitId, today)
            if (error != null) {
                _snackbarMessage.emit(error)
            } else {
                NotificationManagerCompat.from(context).cancel(habitId.toInt())
                lastToggled = habitId to today
                _snackbarMessage.emit("Habit updated. Undo?")
            }
        }
    }

    fun undoLastToggle() {
        viewModelScope.launch {
            val (id, date) = lastToggled ?: return@launch
            markDoneUseCase.toggle(id, date)
            lastToggled = null
        }
    }

    fun refreshForDateChange() {
        viewModelScope.launch {
            val habits = repository.getActiveHabits().first()
            _habits.value = buildUiStates(habits)
        }
    }
}
