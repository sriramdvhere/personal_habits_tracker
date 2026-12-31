package com.personal.habitstracker.ui.detail

import com.personal.habitstracker.data.HabitRepository
import com.personal.habitstracker.domain.Completion
import com.personal.habitstracker.domain.Frequency
import com.personal.habitstracker.domain.Habit
import com.personal.habitstracker.domain.MarkDoneUseCase
import com.personal.habitstracker.reminder.ReminderScheduler
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HabitDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: HabitRepository = mockk()
    private val markDoneUseCase: MarkDoneUseCase = mockk()
    private val scheduler: ReminderScheduler = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun habit(
        id: Long = 1L,
        startDate: LocalDate = LocalDate.now()
    ) = Habit(
        id = id,
        name = "Test habit",
        frequency = Frequency.DAILY,
        iconKey = "star",
        colorKey = "blue",
        startDate = startDate
    )

    @Test
    fun loadPopulatesUiState() = runTest(testDispatcher) {
        val h = habit()
        val completion = Completion(habitId = 1L, date = LocalDate.now())
        coEvery { repository.getHabitWithHistory(1L) } returns Triple(h, listOf(completion), emptyList())

        val vm = HabitDetailViewModel(repository, markDoneUseCase, 1L, scheduler)
        advanceUntilIdle()

        assertNotNull(vm.uiState.value)
        assertEquals(h, vm.uiState.value?.habit)
        assertEquals(1, vm.uiState.value?.completions?.size)
    }

    @Test
    fun toggleDateCallsMarkDoneUseCase() = runTest(testDispatcher) {
        val h = habit()
        coEvery { repository.getHabitWithHistory(1L) } returns Triple(h, emptyList(), emptyList())
        coEvery { markDoneUseCase.toggle(1L, any()) } returns null

        val vm = HabitDetailViewModel(repository, markDoneUseCase, 1L, scheduler)
        advanceUntilIdle()

        val date = LocalDate.now()
        vm.toggleDate(date)
        advanceUntilIdle()

        coVerify(exactly = 1) { markDoneUseCase.toggle(1L, date) }
    }

    @Test
    fun toggleDateErrorEmitsSnackbar() = runTest(testDispatcher) {
        val h = habit()
        coEvery { repository.getHabitWithHistory(1L) } returns Triple(h, emptyList(), emptyList())
        coEvery { markDoneUseCase.toggle(1L, any()) } returns "Cannot mark this date"

        val vm = HabitDetailViewModel(repository, markDoneUseCase, 1L, scheduler)
        advanceUntilIdle()

        val messages = mutableListOf<String>()
        val collectJob = launch { vm.snackbarMessage.collect { messages.add(it) } }

        vm.toggleDate(LocalDate.now())
        advanceUntilIdle()

        assertTrue(messages.isNotEmpty())
        assertEquals("Cannot mark this date", messages.first())

        collectJob.cancel()
    }

    @Test
    fun toggleDateSuccessReloads() = runTest(testDispatcher) {
        val h = habit()
        coEvery { repository.getHabitWithHistory(1L) } returns Triple(h, emptyList(), emptyList())
        coEvery { markDoneUseCase.toggle(1L, any()) } returns null

        val vm = HabitDetailViewModel(repository, markDoneUseCase, 1L, scheduler)
        advanceUntilIdle()

        vm.toggleDate(LocalDate.now())
        advanceUntilIdle()

        // init calls getHabitWithHistory once; toggle success calls load() again
        coVerify(exactly = 2) { repository.getHabitWithHistory(1L) }
    }
}
