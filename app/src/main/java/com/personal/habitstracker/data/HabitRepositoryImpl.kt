package com.personal.habitstracker.data

import com.personal.habitstracker.domain.ArchiveInterval
import com.personal.habitstracker.domain.Completion
import com.personal.habitstracker.domain.Habit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime

class HabitRepositoryImpl(
    private val habitDao: HabitDao,
    private val completionDao: CompletionDao,
    private val archiveIntervalDao: ArchiveIntervalDao,
    private val importDao: ImportDao
) : HabitRepository {

    override fun getActiveHabits(): Flow<List<Habit>> =
        habitDao.getActiveHabits().map { list -> list.map { it.toDomain() } }

    override fun getArchivedHabits(): Flow<List<Habit>> =
        habitDao.getArchivedHabits().map { list -> list.map { it.toDomain() } }

    override suspend fun getHabitById(id: Long): Habit? =
        habitDao.getHabitById(id)?.toDomain()

    override suspend fun insertHabit(habit: Habit): Long =
        habitDao.insertHabit(habit.toEntity())

    override suspend fun updateHabit(habit: Habit) =
        habitDao.updateHabit(habit.toEntity())

    override suspend fun deleteHabit(id: Long) {
        val entity = habitDao.getHabitById(id) ?: return
        habitDao.deleteHabit(entity)
    }

    override suspend fun markCompletion(habitId: Long, date: LocalDate) =
        completionDao.insertCompletion(CompletionEntity(habitId, date.toEpochDay()))

    override suspend fun unmarkCompletion(habitId: Long, date: LocalDate) =
        completionDao.deleteCompletion(habitId, date.toEpochDay())

    override suspend fun archiveHabit(habitId: Long, today: LocalDate) {
        val entity = habitDao.getHabitById(habitId) ?: return
        archiveIntervalDao.insertInterval(
            ArchiveIntervalEntity(habitId = habitId, fromDate = today.toEpochDay(), toDate = null)
        )
        habitDao.updateHabit(entity.copy(archived = true))
    }

    override suspend fun restoreHabit(habitId: Long, today: LocalDate) {
        val entity = habitDao.getHabitById(habitId) ?: return
        archiveIntervalDao.closeOpenInterval(habitId, today.toEpochDay())
        habitDao.updateHabit(entity.copy(archived = false))
    }

    override suspend fun getEarliestCompletionDate(habitId: Long): LocalDate? =
        completionDao.getEarliestDate(habitId)?.let { LocalDate.ofEpochDay(it) }

    override suspend fun getHabitWithHistory(
        habitId: Long
    ): Triple<Habit, List<Completion>, List<ArchiveInterval>> {
        val habit = requireNotNull(habitDao.getHabitById(habitId)) {
            "Habit $habitId not found"
        }.toDomain()
        val completions = completionDao.getCompletionsForHabit(habitId).map { it.toDomain() }
        val intervals = archiveIntervalDao.getIntervalsForHabit(habitId).map { it.toDomain() }
        return Triple(habit, completions, intervals)
    }

    override suspend fun getAllHabitsWithHistory(): List<Triple<Habit, List<Completion>, List<ArchiveInterval>>> {
        val allEntities = habitDao.getActiveHabits().first() + habitDao.getArchivedHabits().first()
        return allEntities.map { entity ->
            val habit = entity.toDomain()
            val completions = completionDao.getCompletionsForHabit(entity.id).map { it.toDomain() }
            val intervals = archiveIntervalDao.getIntervalsForHabit(entity.id).map { it.toDomain() }
            Triple(habit, completions, intervals)
        }
    }

    override suspend fun replaceAll(
        habits: List<Habit>,
        completions: List<Completion>,
        archiveIntervals: List<ArchiveInterval>
    ) {
        importDao.replaceAll(
            habits = habits.map { it.toEntity() },
            completions = completions.map { CompletionEntity(it.habitId, it.date.toEpochDay()) },
            archiveIntervals = archiveIntervals.map {
                ArchiveIntervalEntity(
                    habitId = it.habitId,
                    fromDate = it.from.toEpochDay(),
                    toDate = it.to?.toEpochDay()
                )
            }
        )
    }

    private fun HabitEntity.toDomain(): Habit = Habit(
        id = id,
        name = name,
        frequency = frequency,
        iconKey = iconKey,
        colorKey = colorKey,
        startDate = LocalDate.ofEpochDay(startDate),
        reminderTime = reminderTime?.let { LocalTime.ofSecondOfDay(it.toLong()) },
        graceLimit = graceLimit,
        archived = archived
    )

    private fun Habit.toEntity(): HabitEntity = HabitEntity(
        id = id,
        name = name,
        frequency = frequency,
        iconKey = iconKey,
        colorKey = colorKey,
        startDate = startDate.toEpochDay(),
        reminderTime = reminderTime?.toSecondOfDay(),
        graceLimit = graceLimit,
        archived = archived
    )

    private fun CompletionEntity.toDomain(): Completion =
        Completion(habitId = habitId, date = LocalDate.ofEpochDay(date))

    private fun ArchiveIntervalEntity.toDomain(): ArchiveInterval =
        ArchiveInterval(
            habitId = habitId,
            from = LocalDate.ofEpochDay(fromDate),
            to = toDate?.let { LocalDate.ofEpochDay(it) }
        )
}
