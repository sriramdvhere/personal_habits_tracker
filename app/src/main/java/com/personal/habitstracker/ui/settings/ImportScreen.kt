package com.personal.habitstracker.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.personal.habitstracker.data.BackupSerializer
import com.personal.habitstracker.data.HabitRepository
import com.personal.habitstracker.reminder.ReminderScheduler
import com.personal.habitstracker.ui.components.ConfirmDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(
    onBack: () -> Unit,
    repository: HabitRepository,
    reminderScheduler: ReminderScheduler
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<BackupSerializer.ParseResult?>(null) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            try {
                val json = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.readText()
                    ?: throw IllegalArgumentException("Could not read file.")
                val parsed = BackupSerializer.parse(json)
                withContext(Dispatchers.Main) {
                    pendingImport = parsed
                    showConfirmDialog = true
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { statusMessage = "Invalid backup file: ${e.message}" }
            }
        }
    }

    if (showConfirmDialog) {
        ConfirmDialog(
            title = "Replace all data?",
            message = "This will replace all your current habits with the backup. This cannot be undone.",
            confirmLabel = "Import",
            onConfirm = {
                showConfirmDialog = false
                scope.launch(Dispatchers.IO) {
                    try {
                        val data = pendingImport ?: return@launch
                        repository.replaceAll(data.habits, data.completions, data.archiveIntervals)
                        reminderScheduler.rescheduleAll(
                            data.habits.filter { it.reminderTime != null && !it.archived }
                        )
                        withContext(Dispatchers.Main) {
                            pendingImport = null
                            statusMessage = "Import successful."
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) { statusMessage = "Import failed: ${e.message}" }
                    }
                }
            },
            onDismiss = {
                showConfirmDialog = false
                pendingImport = null
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Import backup") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Importing a backup will replace ALL current habits and history. This cannot be undone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = {
                importLauncher.launch(arrayOf("application/json"))
            }) {
                Text("Choose backup file")
            }
            if (statusMessage != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
