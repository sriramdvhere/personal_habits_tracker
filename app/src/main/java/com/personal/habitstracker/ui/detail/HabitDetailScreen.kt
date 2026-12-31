package com.personal.habitstracker.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.personal.habitstracker.domain.EngineResult
import com.personal.habitstracker.domain.Habit
import com.personal.habitstracker.ui.components.ConfirmDialog
import com.personal.habitstracker.ui.components.habitColorByKey
import com.personal.habitstracker.ui.components.habitIconByKey
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailScreen(
    viewModel: HabitDetailViewModel,
    onEdit: (Long) -> Unit,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarHostState) {
        viewModel.snackbarMessage.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.deleted.collect { onBack() }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.load()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState?.habit?.name ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    var expanded by remember { mutableStateOf(false) }
                    IconButton(onClick = { expanded = true }) {
                        Icon(imageVector = Icons.Filled.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                expanded = false
                                uiState?.let { onEdit(it.habit.id) }
                            }
                        )
                        if (uiState?.habit?.archived == true) {
                            DropdownMenuItem(
                                text = { Text("Restore") },
                                onClick = {
                                    expanded = false
                                    viewModel.restore()
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Archive") },
                                onClick = {
                                    expanded = false
                                    showArchiveDialog = true
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                expanded = false
                                showDeleteDialog = true
                            }
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->

    if (showArchiveDialog) {
        ConfirmDialog(
            title = "Archive habit?",
            message = "The habit will be hidden. You can restore it later.",
            confirmLabel = "Archive",
            onConfirm = {
                showArchiveDialog = false
                viewModel.archive()
            },
            onDismiss = { showArchiveDialog = false }
        )
    }

    if (showDeleteDialog) {
        ConfirmDialog(
            title = "Delete habit?",
            message = "This will permanently delete the habit and all its history. This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteDialog = false
                viewModel.delete()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
        when (val state = uiState) {
            null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    HabitHeader(habit = state.habit)

                    Spacer(modifier = Modifier.height(16.dp))

                    StatsRow(engineResult = state.engineResult)

                    if (state.habit.graceLimit > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        GraceRow(
                            graceLeft = state.engineResult.graceLeft,
                            graceLimit = state.habit.graceLimit
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    HabitHeatmap(
                        habit = state.habit,
                        completions = state.completions,
                        archiveIntervals = state.archiveIntervals,
                        periodResults = state.engineResult.periods,
                        today = LocalDate.now(),
                        onDayClick = { date -> viewModel.toggleDate(date) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitHeader(habit: Habit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = habitIconByKey(habit.iconKey),
            contentDescription = "${habit.name} icon",
            tint = habitColorByKey(habit.colorKey),
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(
                text = habit.name,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = habit.frequency.name
                    .lowercase()
                    .replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatsRow(engineResult: EngineResult) {
    val completionText = engineResult.completionRate
        ?.let { "${(it * 100).toInt()}%" }
        ?: "—"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatCard(
            label = "Current streak",
            value = engineResult.currentStreak.toString(),
            modifier = Modifier.weight(1f),
            semanticsLabel = "Current streak: ${engineResult.currentStreak} days"
        )
        StatCard(
            label = "Best streak",
            value = engineResult.bestStreak.toString(),
            modifier = Modifier.weight(1f),
            semanticsLabel = "Best streak: ${engineResult.bestStreak} days"
        )
        StatCard(
            label = "Completion",
            value = completionText,
            modifier = Modifier.weight(1f),
            semanticsLabel = "Completion rate: $completionText"
        )
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    semanticsLabel: String? = null
) {
    val cardModifier = if (semanticsLabel != null) {
        val desc = semanticsLabel
        modifier.semantics(mergeDescendants = true) { contentDescription = desc }
    } else {
        modifier
    }
    Card(modifier = cardModifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GraceRow(graceLeft: Int, graceLimit: Int) {
    Text(
        text = "Grace left: $graceLeft of $graceLimit",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
