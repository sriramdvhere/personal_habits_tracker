package com.personal.habitstracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.personal.habitstracker.HabitsTrackerApp
import com.personal.habitstracker.ui.ViewModelFactory
import com.personal.habitstracker.ui.archived.ArchivedHabitsScreen
import com.personal.habitstracker.ui.archived.ArchivedHabitsViewModel
import com.personal.habitstracker.ui.detail.HabitDetailScreen
import com.personal.habitstracker.ui.detail.HabitDetailViewModel
import com.personal.habitstracker.ui.habit.AddEditHabitScreen
import com.personal.habitstracker.ui.habit.AddEditHabitViewModel
import com.personal.habitstracker.ui.home.HomeScreen
import com.personal.habitstracker.ui.home.HomeViewModel
import com.personal.habitstracker.ui.settings.ExportScreen
import com.personal.habitstracker.ui.settings.ImportScreen
import com.personal.habitstracker.ui.settings.SettingsScreen
import com.personal.habitstracker.ui.theme.AppTheme
import com.personal.habitstracker.ui.theme.ThemePreference

@Composable
fun HabitsTrackerNavGraph(
    navController: NavHostController,
    onThemeChange: (AppTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = NavRoute.Home.route,
        modifier = modifier
    ) {
        composable(NavRoute.Home.route) {
            val app = LocalContext.current.applicationContext as HabitsTrackerApp
            val factory = ViewModelFactory(app.container.repository, app.container.context)
            val vm: HomeViewModel = viewModel(factory = factory)
            HomeScreen(
                viewModel = vm,
                onAddHabit = { navController.navigate(NavRoute.AddHabit.route) },
                onHabitClick = { id -> navController.navigate(NavRoute.HabitDetail(id).withId(id)) },
                onSettings = { navController.navigate(NavRoute.Settings.route) }
            )
        }
        composable(NavRoute.AddHabit.route) {
            val app = LocalContext.current.applicationContext as HabitsTrackerApp
            val vm: AddEditHabitViewModel = viewModel(
                factory = AddEditHabitViewModel.factory(
                    app.container.repository,
                    null,
                    app.container.reminderScheduler
                )
            )
            AddEditHabitScreen(
                habitId = null,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
                viewModel = vm
            )
        }
        composable(
            route = NavRoute.EditHabit().route,
            arguments = listOf(navArgument(NavRoute.EditHabit.ARG) { type = NavType.LongType })
        ) { backStackEntry ->
            val habitId = backStackEntry.arguments?.getLong(NavRoute.EditHabit.ARG)
            val app = LocalContext.current.applicationContext as HabitsTrackerApp
            val vm: AddEditHabitViewModel = viewModel(
                factory = AddEditHabitViewModel.factory(
                    app.container.repository,
                    habitId,
                    app.container.reminderScheduler
                )
            )
            AddEditHabitScreen(
                habitId = habitId,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
                viewModel = vm
            )
        }
        composable(
            route = NavRoute.HabitDetail().route,
            arguments = listOf(navArgument(NavRoute.HabitDetail.ARG) { type = NavType.LongType })
        ) { backStackEntry ->
            val habitId = backStackEntry.arguments!!.getLong(NavRoute.HabitDetail.ARG)
            val app = LocalContext.current.applicationContext as HabitsTrackerApp
            val vm: HabitDetailViewModel = viewModel(
                factory = HabitDetailViewModel.factory(
                    app.container.repository,
                    habitId,
                    app.container.reminderScheduler
                )
            )
            HabitDetailScreen(
                viewModel = vm,
                onEdit = { id -> navController.navigate(NavRoute.EditHabit().withId(id)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoute.Settings.route) {
            val context = LocalContext.current
            SettingsScreen(
                currentTheme = ThemePreference(context).theme,
                onThemeChange = onThemeChange,
                onNavigateToArchivedHabits = { navController.navigate(NavRoute.ArchivedHabits.route) },
                onNavigateToExport = { navController.navigate(NavRoute.Export.route) },
                onNavigateToImport = { navController.navigate(NavRoute.Import.route) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoute.ArchivedHabits.route) {
            val app = LocalContext.current.applicationContext as HabitsTrackerApp
            val factory = ViewModelFactory(app.container.repository, app.container.context)
            val vm: ArchivedHabitsViewModel = viewModel(factory = factory)
            ArchivedHabitsScreen(viewModel = vm, onBack = { navController.popBackStack() })
        }
        composable(NavRoute.Export.route) {
            val app = LocalContext.current.applicationContext as HabitsTrackerApp
            ExportScreen(
                onBack = { navController.popBackStack() },
                repository = app.container.repository
            )
        }
        composable(NavRoute.Import.route) {
            val app = LocalContext.current.applicationContext as HabitsTrackerApp
            ImportScreen(
                onBack = { navController.popBackStack() },
                repository = app.container.repository,
                reminderScheduler = app.container.reminderScheduler
            )
        }
    }
}
