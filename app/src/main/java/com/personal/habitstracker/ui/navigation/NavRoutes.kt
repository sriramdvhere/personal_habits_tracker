package com.personal.habitstracker.ui.navigation

sealed class NavRoute(val route: String) {
    object Home : NavRoute("home")
    object AddHabit : NavRoute("add_habit")
    data class EditHabit(val id: Long = 0L) : NavRoute("edit_habit/{habitId}") {
        fun withId(habitId: Long) = "edit_habit/$habitId"
        companion object { const val ARG = "habitId" }
    }
    data class HabitDetail(val id: Long = 0L) : NavRoute("habit_detail/{habitId}") {
        fun withId(habitId: Long) = "habit_detail/$habitId"
        companion object { const val ARG = "habitId" }
    }
    object Settings : NavRoute("settings")
    object ArchivedHabits : NavRoute("archived_habits")
    object Export : NavRoute("export")
    object Import : NavRoute("import")
}
