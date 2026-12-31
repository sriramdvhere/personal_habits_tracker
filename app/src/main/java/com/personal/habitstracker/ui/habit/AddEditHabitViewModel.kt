package com.personal.habitstracker.ui.habit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personal.habitstracker.data.HabitRepository
import com.personal.habitstracker.domain.Frequency
import com.personal.habitstracker.domain.Habit
import com.personal.habitstracker.domain.HabitRules
import com.personal.habitstracker.domain.StreakEngine
import com.personal.habitstracker.reminder.ReminderScheduler
import com.personal.habitstracker.ui.components.HabitColorPalette
import com.personal.habitstracker.ui.components.HabitIconRegistry
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

class AddEditHabitViewModel(
    private val repository: HabitRepository,
    private val habitId: Long?,
    private val scheduler: ReminderScheduler
) : ViewModel() {

    var name by mutableStateOf("")
    var frequency by mutableStateOf(Frequency.DAILY)
    var iconKey by mutableStateOf(HabitIconRegistry.first().key)
    var colorKey by mutableStateOf(HabitColorPalette.first().key)
    var startDate by mutableStateOf(LocalDate.now())
    var reminderTime by mutableStateOf<LocalTime?>(null)
    var graceLimit by mutableStateOf(0)

    var nameError by mutableStateOf<String?>(null)
    var graceLimitError by mutableStateOf<String?>(null)
    var startDateError by mutableStateOf<String?>(null)
    var graceLimitWarning by mutableStateOf<String?>(null)

    private var earliestCompletion: LocalDate? = null
    private var originalHabit: Habit? = null

    private val _saved = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val saved: SharedFlow<Long> = _saved.asSharedFlow()

    init {
        if (habitId != null) {
            viewModelScope.launch {
                val (habit, completions, _) = repository.getHabitWithHistory(habitId)
                originalHabit = habit
                name = habit.name
                frequency = habit.frequency
                iconKey = habit.iconKey
                colorKey = habit.colorKey
                startDate = habit.startDate
                reminderTime = habit.reminderTime
                graceLimit = habit.graceLimit
                earliestCompletion = completions.minOfOrNull { it.date }

                val engineResult = StreakEngine.calculate(
                    habit, completions, emptyList(), LocalDate.now()
                )
                updateGraceLimitWarning(habit.graceLimit, engineResult.graceUsed)
            }
        }
    }

    fun onGraceLimitChange(value: Int) {
        graceLimit = value
        graceLimitError = HabitRules.validateGraceLimit(value)
        viewModelScope.launch {
            if (habitId != null) {
                val (habit, completions, _) = repository.getHabitWithHistory(habitId)
                val used = StreakEngine.calculate(habit, completions, emptyList(), LocalDate.now()).graceUsed
                updateGraceLimitWarning(value, used)
            }
        }
    }

    private fun updateGraceLimitWarning(limit: Int, used: Int) {
        graceLimitWarning = if (limit < used)
            "Grace limit is lower than grace already used ($used). Some covered periods will become missed."
        else null
    }

    fun onStartDateChange(date: LocalDate) {
        startDate = date
        startDateError = HabitRules.validateStartDateChange(date, LocalDate.now(), earliestCompletion)
    }

    fun save() {
        nameError = HabitRules.validateName(name)
        graceLimitError = HabitRules.validateGraceLimit(graceLimit)
        startDateError = HabitRules.validateStartDateChange(startDate, LocalDate.now(), earliestCompletion)
        if (nameError != null || graceLimitError != null || startDateError != null) return

        viewModelScope.launch {
            val id = if (habitId == null) {
                val habit = Habit(
                    name = name.trim(),
                    frequency = frequency,
                    iconKey = iconKey,
                    colorKey = colorKey,
                    startDate = startDate,
                    reminderTime = reminderTime,
                    graceLimit = graceLimit
                )
                val newId = repository.insertHabit(habit)
                if (reminderTime != null) scheduler.schedule(habit.copy(id = newId))
                newId
            } else {
                val updatedHabit = originalHabit!!.copy(
                    name = name.trim(),
                    frequency = frequency,
                    iconKey = iconKey,
                    colorKey = colorKey,
                    startDate = startDate,
                    reminderTime = reminderTime,
                    graceLimit = graceLimit
                )
                repository.updateHabit(updatedHabit)
                if (updatedHabit.reminderTime != null) scheduler.reschedule(updatedHabit)
                else scheduler.cancel(habitId)
                habitId
            }
            _saved.emit(id)
        }
    }

    companion object {
        fun factory(
            repository: HabitRepository,
            habitId: Long?,
            scheduler: ReminderScheduler
        ) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AddEditHabitViewModel(repository, habitId, scheduler) as T
        }
    }
}
