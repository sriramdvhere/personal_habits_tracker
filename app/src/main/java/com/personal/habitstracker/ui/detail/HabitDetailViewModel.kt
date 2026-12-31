package com.personal.habitstracker.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personal.habitstracker.data.HabitRepository
import com.personal.habitstracker.domain.ArchiveInterval
import com.personal.habitstracker.domain.ArchiveUseCase
import com.personal.habitstracker.domain.Completion
import com.personal.habitstracker.domain.EngineResult
import com.personal.habitstracker.domain.Habit
import com.personal.habitstracker.domain.MarkDoneUseCase
import com.personal.habitstracker.domain.StreakEngine
import com.personal.habitstracker.reminder.ReminderScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HabitDetailUiState(
    val habit: Habit,
    val engineResult: EngineResult,
    val completions: List<Completion>,
    val archiveIntervals: List<ArchiveInterval>
)

class HabitDetailViewModel(
    private val repository: HabitRepository,
    private val markDoneUseCase: MarkDoneUseCase,
    val habitId: Long,
    private val scheduler: ReminderScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow<HabitDetailUiState?>(null)
    val uiState: StateFlow<HabitDetailUiState?> = _uiState.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _deleted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val deleted: SharedFlow<Unit> = _deleted.asSharedFlow()

    private val archiveUseCase = ArchiveUseCase(repository)

    init { load() }

    fun load() {
        viewModelScope.launch {
            val (habit, completions, intervals) = repository.getHabitWithHistory(habitId)
            val engineResult = StreakEngine.calculate(habit, completions, intervals, LocalDate.now())
            _uiState.value = HabitDetailUiState(habit, engineResult, completions, intervals)
        }
    }

    fun toggleDate(date: LocalDate) {
        viewModelScope.launch {
            val error = markDoneUseCase.toggle(habitId, date)
            if (error != null) _snackbarMessage.emit(error)
            else {
                scheduler.cancelNotification(habitId)
                load()
            }
        }
    }

    fun archive() {
        viewModelScope.launch {
            archiveUseCase.archive(habitId)
            scheduler.cancel(habitId)
            _deleted.emit(Unit)
        }
    }

    fun restore() {
        viewModelScope.launch {
            archiveUseCase.restore(habitId)
            val habit = repository.getHabitById(habitId)
            if (habit?.reminderTime != null) scheduler.schedule(habit)
            load()
        }
    }

    fun delete() {
        viewModelScope.launch {
            scheduler.cancel(habitId)
            repository.deleteHabit(habitId)
            _deleted.emit(Unit)
        }
    }

    companion object {
        fun factory(
            repository: HabitRepository,
            habitId: Long,
            scheduler: ReminderScheduler
        ) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HabitDetailViewModel(
                    repository,
                    MarkDoneUseCase(repository),
                    habitId,
                    scheduler
                ) as T
        }
    }
}
