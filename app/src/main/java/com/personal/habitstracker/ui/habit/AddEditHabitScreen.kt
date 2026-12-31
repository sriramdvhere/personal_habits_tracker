package com.personal.habitstracker.ui.habit

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.personal.habitstracker.ui.components.ColorPicker
import com.personal.habitstracker.ui.components.DatePickerField
import com.personal.habitstracker.ui.components.FrequencySelector
import com.personal.habitstracker.ui.components.IconPicker
import com.personal.habitstracker.ui.components.TimePickerField

// Amber used for the grace limit warning (not an error, just cautionary)
private val AmberWarning = Color(0xFFFFA000)

// 40 icons, 4 columns = 10 rows; each cell is 56dp size + 4dp padding on each side = 64dp per row
private val IconPickerHeight = (10 * 64).dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditHabitScreen(
    habitId: Long?,
    onSaved: (Long) -> Unit,
    onBack: () -> Unit,
    viewModel: AddEditHabitViewModel
) {
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or denied — show hint in UI if denied (task 9.4) */ }

    LaunchedEffect(viewModel.saved) {
        viewModel.saved.collect { id -> onSaved(id) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (habitId == null) "Add Habit" else "Edit Habit") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // 1. Habit name
            OutlinedTextField(
                value = viewModel.name,
                onValueChange = { viewModel.name = it },
                label = { Text("Habit name") },
                isError = viewModel.nameError != null,
                supportingText = viewModel.nameError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Frequency
            Text(
                text = "Frequency",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            FrequencySelector(
                selected = viewModel.frequency,
                onSelected = { viewModel.frequency = it }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Icon
            Text(
                text = "Icon",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            IconPicker(
                selectedKey = viewModel.iconKey,
                onIconSelected = { viewModel.iconKey = it },
                // Fixed height + disabled internal scroll so it sits inside the outer verticalScroll
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IconPickerHeight),
                userScrollEnabled = false
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Color
            Text(
                text = "Color",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            ColorPicker(
                selectedKey = viewModel.colorKey,
                onColorSelected = { viewModel.colorKey = it }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Start date with error
            Column {
                DatePickerField(
                    date = viewModel.startDate,
                    onDateSelected = { viewModel.onStartDateChange(it) }
                )
                viewModel.startDateError?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 6. Reminder time — request POST_NOTIFICATIONS on Android 13+ when a time is set
            TimePickerField(
                time = viewModel.reminderTime,
                onTimeSelected = { time ->
                    viewModel.reminderTime = time
                    if (time != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val permission = Manifest.permission.POST_NOTIFICATIONS
                        val granted = ContextCompat.checkSelfPermission(context, permission) ==
                                PackageManager.PERMISSION_GRANTED
                        if (!granted) notificationPermissionLauncher.launch(permission)
                    }
                }
            )

            val notificationsGranted = remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(
                        context, Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
            }
            if (viewModel.reminderTime != null && !notificationsGranted) {
                Text(
                    text = "⚠ Notifications are off. Enable them in Settings to receive reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 7. Grace limit — local string state so the user can type freely;
            //    re-keyed on viewModel.graceLimit so an external change (init load) resets the field
            var graceLimitText by remember(viewModel.graceLimit) {
                mutableStateOf(viewModel.graceLimit.toString())
            }
            OutlinedTextField(
                value = graceLimitText,
                onValueChange = { text ->
                    graceLimitText = text
                    val parsed = text.toIntOrNull() ?: 0
                    viewModel.onGraceLimitChange(parsed)
                },
                label = { Text("Grace limit (missed periods covered)") },
                isError = viewModel.graceLimitError != null,
                supportingText = viewModel.graceLimitError?.let { error ->
                    { Text(error) }
                } ?: viewModel.graceLimitWarning?.let { warning ->
                    { Text(warning, color = AmberWarning) }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 8. Save button
            Button(
                onClick = { viewModel.save() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
