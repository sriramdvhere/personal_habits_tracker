package com.personal.habitstracker.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = Green800,
    onPrimary = White,
    primaryContainer = Green200,
    onPrimaryContainer = Green900,
    secondary = Teal800,
    onSecondary = White,
    secondaryContainer = Teal200,
    onSecondaryContainer = Teal900,
    background = Grey50,
    onBackground = Grey900,
    surface = White,
    onSurface = Grey900,
    surfaceVariant = Green100,
    onSurfaceVariant = Grey600,
    error = ErrorRed,
    onError = White
)

private val DarkColorScheme = darkColorScheme(
    primary = Green300,
    onPrimary = Green900,
    primaryContainer = Green800,
    onPrimaryContainer = Green200,
    secondary = Teal300,
    onSecondary = Teal900,
    secondaryContainer = Teal800,
    onSecondaryContainer = Teal200,
    background = DarkBackground,
    onBackground = Grey300,
    surface = DarkSurface,
    onSurface = Grey300,
    surfaceVariant = DarkGreenSurface,
    onSurfaceVariant = Grey400,
    error = ErrorPink,
    onError = Black
)

enum class AppTheme { SYSTEM, LIGHT, DARK }

class ThemePreference(context: Context) {
    private val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    var theme: AppTheme
        get() = AppTheme.valueOf(prefs.getString("theme", AppTheme.SYSTEM.name) ?: AppTheme.SYSTEM.name)
        set(value) = prefs.edit().putString("theme", value.name).apply()
}

@Composable
fun HabitsTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
