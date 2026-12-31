package com.personal.habitstracker.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.personal.habitstracker.ui.components.EmptyState
import com.personal.habitstracker.ui.components.habitColorByKey
import com.personal.habitstracker.ui.components.habitIconByKey
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddHabit: () -> Unit,
    onHabitClick: (Long) -> Unit,
    onSettings: () -> Unit
) {
    val habits by viewModel.habits.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Collect snackbar messages and show Undo action when applicable
    LaunchedEffect(snackbarHostState) {
        viewModel.snackbarMessage.collectLatest { message ->
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (message.endsWith("Undo?")) "Undo" else null
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoLastToggle()
            }
        }
    }

    // Refresh when the app resumes to catch a date rollover across midnight
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshForDateChange()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Habits") },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(imageVector = Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddHabit) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = "Add habit")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (habits.isEmpty()) {
            EmptyState(
                message = "No habits yet",
                actionLabel = "Add habit",
                onAction = onAddHabit,
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 8.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(habits, key = { it.habit.id }) { cardState ->
                    HabitCard(
                        cardState = cardState,
                        onCardClick = { onHabitClick(cardState.habit.id) },
                        onToggle = { viewModel.toggleDone(cardState.habit.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitCard(
    cardState: HabitCardUiState,
    onCardClick: () -> Unit,
    onToggle: () -> Unit
) {
    val habit = cardState.habit
    val streak = cardState.engineResult.currentStreak

    ElevatedCard(
        onClick = onCardClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = habitIconByKey(habit.iconKey),
                contentDescription = null,
                tint = habitColorByKey(habit.colorKey),
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            HabitInfo(
                name = habit.name,
                streak = streak,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            FilledIconToggleButton(
                checked = cardState.isDoneToday,
                onCheckedChange = { onToggle() }
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = if (cardState.isDoneToday)
                        "Mark ${habit.name} as not done"
                    else
                        "Mark ${habit.name} as done"
                )
            }
        }
    }
}

@Composable
private fun HabitInfo(
    name: String,
    streak: Int,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Whatshot,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = "$streak day streak",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
