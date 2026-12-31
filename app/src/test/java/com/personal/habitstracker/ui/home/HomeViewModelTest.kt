package com.personal.habitstracker.ui.home

import android.app.NotificationManager
import android.content.Context
import com.personal.habitstracker.data.HabitRepository
import com.personal.habitstracker.domain.Completion
import com.personal.habitstracker.domain.Frequency
import com.personal.habitstracker.domain.Habit
import com.personal.habitstracker.domain.MarkDoneUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: HabitRepository = mockk()
    private val markDoneUseCase: MarkDoneUseCase = mockk()
    private val notificationManager: NotificationManager = mockk(relaxed = true)
    private val context: Context = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { context.getSystemService(any<String>()) } returns notificationManager
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun habit(
        id: Long = 1L,
        name: String = "Test",
        frequency: Frequency = Frequency.DAILY,
        startDate: LocalDate = LocalDate.now()
    ) = Habit(
        id = id,
        name = name,
        frequency = frequency,
        iconKey = "star",
        colorKey = "blue",
        startDate = startDate
    )

    @Test
    fun emptyRepositoryShowsEmptyList() = runTest(testDispatcher) {
        every { repository.getActiveHabits() } returns flowOf(emptyList())

        val vm = HomeViewModel(repository, markDoneUseCase, context)
        advanceUntilIdle()

        assertTrue(vm.habits.value.isEmpty())
    }

    @Test
    fun activeHabitsAreMappedToUiState() = runTest(testDispatcher) {
        val today = LocalDate.now()
        val h = habit(startDate = today)
        val completion = Completion(habitId = 1L, date = today)

        every { repository.getActiveHabits() } returns flowOf(listOf(h))
        coEvery { repository.getHabitWithHistory(1L) } returns Triple(h, listOf(completion), emptyList())

        val vm = HomeViewModel(repository, markDoneUseCase, context)
        advanceUntilIdle()

        val states = vm.habits.value
        assertEquals(1, states.size)
        assertTrue(states[0].isDoneToday)
        assertEquals(1, states[0].engineResult.currentStreak)
    }

    @Test
    fun toggleDoneEmitsSnackbar() = runTest(testDispatcher) {
        every { repository.getActiveHabits() } returns flowOf(emptyList())
        coEvery { markDoneUseCase.toggle(any(), any()) } returns null

        val vm = HomeViewModel(repository, markDoneUseCase, context)

        val messages = mutableListOf<String>()
        val collectJob = launch { vm.snackbarMessage.collect { messages.add(it) } }

        vm.toggleDone(1L)
        advanceUntilIdle()

        assertTrue(messages.isNotEmpty())
        assertTrue(messages.first().contains("Habit updated"))

        collectJob.cancel()
    }

    @Test
    fun undoLastToggleCallsToggleAgain() = runTest(testDispatcher) {
        every { repository.getActiveHabits() } returns flowOf(emptyList())
        coEvery { markDoneUseCase.toggle(any(), any()) } returns null

        val vm = HomeViewModel(repository, markDoneUseCase, context)

        vm.toggleDone(1L)
        advanceUntilIdle()
        vm.undoLastToggle()
        advanceUntilIdle()

        coVerify(exactly = 2) { markDoneUseCase.toggle(1L, any()) }
    }
}
