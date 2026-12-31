package com.personal.habitstracker.data

import com.personal.habitstracker.domain.ArchiveInterval
import com.personal.habitstracker.domain.Completion
import com.personal.habitstracker.domain.Frequency
import com.personal.habitstracker.domain.Habit
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime

object BackupSerializer {
    private const val BACKUP_VERSION = 1

    fun serialize(
        habits: List<Habit>,
        completions: List<Completion>,
        archiveIntervals: List<ArchiveInterval>
    ): String {
        val root = JSONObject()
        root.put("version", BACKUP_VERSION)

        val habitsArray = JSONArray()
        habits.forEach { habit ->
            val h = JSONObject()
            h.put("id", habit.id)
            h.put("name", habit.name)
            h.put("frequency", habit.frequency.name)
            h.put("iconKey", habit.iconKey)
            h.put("colorKey", habit.colorKey)
            h.put("startDate", habit.startDate.toString())
            h.put("reminderTime", habit.reminderTime?.toString())
            h.put("graceLimit", habit.graceLimit)
            h.put("archived", habit.archived)

            val habitCompletions = JSONArray()
            completions.filter { it.habitId == habit.id }.forEach { c ->
                habitCompletions.put(c.date.toString())
            }
            h.put("completions", habitCompletions)

            val habitIntervals = JSONArray()
            archiveIntervals.filter { it.habitId == habit.id }.forEach { i ->
                val interval = JSONObject()
                interval.put("from", i.from.toString())
                interval.put("to", i.to?.toString())
                habitIntervals.put(interval)
            }
            h.put("archiveIntervals", habitIntervals)

            habitsArray.put(h)
        }
        root.put("habits", habitsArray)
        return root.toString(2)
    }

    data class ParseResult(
        val habits: List<Habit>,
        val completions: List<Completion>,
        val archiveIntervals: List<ArchiveInterval>
    )

    fun parse(json: String): ParseResult {
        val root = JSONObject(json)
        val version = root.getInt("version")
        if (version > BACKUP_VERSION) {
            throw IllegalArgumentException("Backup file version $version is newer than this app supports (max $BACKUP_VERSION).")
        }

        val habitsArray = root.getJSONArray("habits")
        val habits = mutableListOf<Habit>()
        val completions = mutableListOf<Completion>()
        val archiveIntervals = mutableListOf<ArchiveInterval>()

        for (i in 0 until habitsArray.length()) {
            val h = habitsArray.getJSONObject(i)
            val habitId = h.getLong("id")
            val habit = Habit(
                id = habitId,
                name = h.getString("name").also {
                    require(it.isNotBlank()) { "Habit name must not be blank" }
                    require(it.length <= 50) { "Habit name too long" }
                },
                frequency = Frequency.valueOf(h.getString("frequency")),
                iconKey = h.getString("iconKey"),
                colorKey = h.getString("colorKey"),
                startDate = LocalDate.parse(h.getString("startDate")),
                reminderTime = if (h.isNull("reminderTime")) null
                               else LocalTime.parse(h.getString("reminderTime")),
                graceLimit = h.getInt("graceLimit"),
                archived = h.getBoolean("archived")
            )
            habits.add(habit)

            val habCompletions = h.getJSONArray("completions")
            for (j in 0 until habCompletions.length()) {
                completions.add(Completion(habitId, LocalDate.parse(habCompletions.getString(j))))
            }

            val habIntervals = h.getJSONArray("archiveIntervals")
            for (j in 0 until habIntervals.length()) {
                val interval = habIntervals.getJSONObject(j)
                archiveIntervals.add(
                    ArchiveInterval(
                        habitId = habitId,
                        from = LocalDate.parse(interval.getString("from")),
                        to = if (interval.isNull("to")) null
                             else LocalDate.parse(interval.getString("to"))
                    )
                )
            }
        }

        return ParseResult(habits, completions, archiveIntervals)
    }
}
