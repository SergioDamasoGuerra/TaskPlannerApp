package com.example.taskplanner.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.taskplanner.R
import com.example.taskplanner.data.local.TaskPriority
import com.example.taskplanner.ui.components.ProjectPicker
import com.example.taskplanner.ui.components.ScreenMessage
import java.time.LocalDate
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorScreen(
    state: TaskEditorState,
    onDraftChange: ((TaskDraft) -> TaskDraft) -> Unit,
    onSave: () -> Unit
) {
    when (state.availability) {
        TaskEditorAvailability.LOADING -> {
            CircularProgressIndicator(modifier = Modifier.padding(24.dp))
            return
        }
        TaskEditorAvailability.MISSING -> {
            ScreenMessage(R.string.task_missing, Modifier.padding(16.dp))
            return
        }
        TaskEditorAvailability.LOAD_FAILED -> {
            ScreenMessage(R.string.task_load_failed, Modifier.padding(16.dp), isError = true)
            return
        }
        TaskEditorAvailability.READY -> Unit
    }

    val draft = state.draft
    val enabled = !state.isSaving && !state.isSaved
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    val titleField = remember { BringIntoViewRequester() }
    LaunchedEffect(state.showTitleError) {
        if (state.showTitleError) titleField.bringIntoView()
    }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = draft.title,
                onValueChange = { title -> onDraftChange { it.copy(title = title) } },
                modifier = Modifier.fillMaxWidth().bringIntoViewRequester(titleField),
                label = { Text(stringResource(R.string.task_title)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                isError = state.showTitleError,
                supportingText = if (state.showTitleError) {
                    { Text(stringResource(R.string.task_title_required)) }
                } else null,
                enabled = enabled
            )
            OutlinedTextField(
                value = draft.description,
                onValueChange = { description -> onDraftChange { it.copy(description = description) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.task_description_optional)) },
                minLines = 3,
                maxLines = 5,
                enabled = enabled
            )

            Column {
                Text(stringResource(R.string.task_priority), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { priority ->
                        FilterChip(
                            selected = draft.priority == priority,
                            onClick = { onDraftChange { it.copy(priority = priority) } },
                            label = { Text(stringResource(priorityLabel(priority))) },
                            enabled = enabled
                        )
                    }
                }
            }

            Column {
                Text(stringResource(R.string.task_due_date_optional), style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = { showDatePicker = true }, enabled = enabled) {
                    Text(draft.dueDate?.let(::formatTaskDate) ?: stringResource(R.string.task_pick_date))
                }
                if (draft.dueDate != null) {
                    TextButton(onClick = { onDraftChange { it.copy(dueDate = null) } }, enabled = enabled) {
                        Text(stringResource(R.string.task_clear_date))
                    }
                }
            }

            if (draft.dueDate != null) {
                TaskReminderFields(
                    settings = draft.reminders,
                    onChange = { change -> onDraftChange { it.copy(reminders = change(it.reminders)) } },
                    enabled = enabled
                )
            }

            if (state.projectsLoadFailed) {
                ScreenMessage(R.string.projects_load_failed, isError = true)
            } else {
                ProjectPicker(
                    label = stringResource(R.string.task_project),
                    noneLabel = stringResource(R.string.task_no_project),
                    projects = state.projects,
                    selectedId = draft.projectId,
                    onSelect = { id -> onDraftChange { it.copy(projectId = id) } },
                    enabled = enabled
                )
            }
        }
        HorizontalDivider()
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.saveFailed) ScreenMessage(R.string.task_save_failed, isError = true)
                Button(onClick = onSave, enabled = enabled && state.projects != null, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (state.isSaving) R.string.task_saving else R.string.task_save))
                }
            }
        }
    }

    if (showDatePicker) {
        // Material 3 represents calendar dates as UTC midnight in milliseconds.
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = draft.dueDate?.toEpochDay()?.let(TimeUnit.DAYS::toMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedDateMillis != null,
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val date = LocalDate.ofEpochDay(TimeUnit.MILLISECONDS.toDays(millis))
                            onDraftChange { it.copy(dueDate = date) }
                            showDatePicker = false
                        }
                    }
                ) {
                    Text(stringResource(R.string.dialog_accept))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}