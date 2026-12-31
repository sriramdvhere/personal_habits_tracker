package com.personal.habitstracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.compose.rememberNavController
import com.personal.habitstracker.ui.navigation.HabitsTrackerNavGraph
import com.personal.habitstracker.ui.theme.AppTheme
import com.personal.habitstracker.ui.theme.HabitsTrackerTheme
import com.personal.habitstracker.ui.theme.ThemePreference

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var currentTheme by remember { mutableStateOf(ThemePreference(this).theme) }
            HabitsTrackerTheme(darkTheme = when (currentTheme) {
                AppTheme.SYSTEM -> isSystemInDarkTheme()
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
            }) {
                HabitsTrackerNavGraph(
                    navController = rememberNavController(),
                    onThemeChange = { newTheme ->
                        currentTheme = newTheme
                        ThemePreference(this).theme = newTheme
                    }
                )
            }
        }
    }
}
