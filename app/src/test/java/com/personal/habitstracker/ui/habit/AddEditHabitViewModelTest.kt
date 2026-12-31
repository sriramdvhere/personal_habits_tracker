package com.personal.habitstracker.ui.habit

import com.personal.habitstracker.data.HabitRepository
import com.personal.habitstracker.domain.Frequency
import com.personal.habitstracker.domain.Habit
import com.personal.habitstracker.reminder.ReminderScheduler
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AddEditHabitViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: HabitRepository = mockk()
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
        name: String = "Exercise",
        graceLimit: Int = 0,
        startDate: LocalDate = LocalDate.now()
    ) = Habit(
        id = id,
        name = name,
        frequency = Frequency.DAILY,
        iconKey = "fitness",
        colorKey = "blue",
        startDate = startDate,
        graceLimit = graceLimit
    )

    @Test
    fun blankNameBlocksSave() = runTest(testDispatcher) {
        val vm = AddEditHabitViewModel(repository, null, scheduler)
        vm.name = "  "
        vm.save()
        advanceUntilIdle()

        assertNotNull(vm.nameError)
        coVerify(exactly = 0) { repository.insertHabit(any()) }
    }

    @Test
    fun validHabitInsertedOnSave() = runTest(testDispatcher) {
        coEvery { repository.insertHabit(any()) } returns 1L

        val vm = AddEditHabitViewModel(repository, null, scheduler)
        vm.name = "Exercise"
        vm.save()
        advanceUntilIdle()

        assertNull(vm.nameError)
        coVerify(exactly = 1) { repository.insertHabit(any()) }
    }

    @Test
    fun editLoadsExistingHabit() = runTest(testDispatcher) {
        val h = habit(id = 1L, name = "Exercise", graceLimit = 2)
        coEvery { repository.getHabitWithHistory(1L) } returns Triple(h, emptyList(), emptyList())

        val vm = AddEditHabitViewModel(repository, 1L, scheduler)
        advanceUntilIdle()

        assertEquals("Exercise", vm.name)
        assertEquals(Frequency.DAILY, vm.frequency)
        assertEquals(2, vm.graceLimit)
    }

    @Test
    fun startDateAfterTodayShowsError() = runTest(testDispatcher) {
        val vm = AddEditHabitViewModel(repository, null, scheduler)
        vm.onStartDateChange(LocalDate.now().plusDays(1))

        assertNotNull(vm.startDateError)
    }
}
