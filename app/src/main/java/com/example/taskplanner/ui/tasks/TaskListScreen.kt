package com.example.taskplanner.ui.tasks

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.taskplanner.R
import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPriority
import com.example.taskplanner.ui.components.DeleteButton
import com.example.taskplanner.ui.components.ScreenMessage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun TaskListScreen(
    content: TaskListContent,
    actions: TaskListActions,
    onCreateTask: () -> Unit,
    onChangeFilters: ((TaskFilters) -> TaskFilters) -> Unit,
    onEditTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onSetCompleted: (Long, Boolean) -> Unit,
    onDismissError: () -> Unit
) {
    val tasks = content.tasks
    val filters = content.filters
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val projectNames = content.projects.orEmpty().associate { it.id to it.name }
    var deleteCandidateId by rememberSaveable { mutableStateOf<Long?>(null) }
    val deleteCandidate = tasks?.find { it.id == deleteCandidateId }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        Button(
            onClick = onCreateTask,
            modifier = Modifier.align(Alignment.End).padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(stringResource(R.string.screen_task_editor))
        }

        if (!actions.loadFailed && tasks != null) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    value = filters.query,
                    onValueChange = { query -> onChangeFilters { it.copy(query = query) } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.tasks_search)) }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filters.hasFilters,
                        onClick = { showFilters = true },
                        label = { Text(stringResource(R.string.tasks_filters)) }
                    )
                    if (filters.query.isNotEmpty() || filters.hasFilters) {
                        TextButton(onClick = { onChangeFilters { TaskFilters() } }) {
                            Text(stringResource(R.string.tasks_clear_filters))
                        }
                    }
                }
            }
        }

        when {
            actions.loadFailed -> ScreenMessage(R.string.tasks_load_failed, Modifier.padding(16.dp), isError = true)
            tasks == null -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(24.dp)
            )
            tasks.isEmpty() -> ScreenMessage(
                if (filters.isActive) R.string.tasks_no_results else R.string.tasks_empty,
                Modifier.padding(16.dp)
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        projectName = projectNames[task.projectId],
                        enabled = task.id !in actions.busyIds,
                        onEdit = { onEditTask(task.id) },
                        onDelete = { deleteCandidateId = task.id },
                        onSetCompleted = { onSetCompleted(task.id, it) }
                    )
                }
            }
        }
    }
    if (showFilters) {
        TaskFilterDialog(filters, content.projects.orEmpty(), onChangeFilters) { showFilters = false }
    }
    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidateId = null },
            title = { Text(stringResource(R.string.task_delete_title)) },
            text = { Text(stringResource(R.string.task_delete_confirmation, deleteCandidate.title)) },
            confirmButton = {
                DeleteButton(onClick = {
                    deleteCandidateId = null
                    onDeleteTask(deleteCandidate.id)
                })
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidateId = null }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }

    actions.error?.let { error ->
        val message = when (error) {
            TaskActionError.MISSING -> R.string.task_missing
            TaskActionError.DELETE_FAILED -> R.string.task_delete_failed
            TaskActionError.COMPLETION_FAILED -> R.string.task_completion_failed
        }
        AlertDialog(
            onDismissRequest = onDismissError,
            text = { Text(stringResource(message)) },
            confirmButton = {
                TextButton(onClick = onDismissError) { Text(stringResource(R.string.dialog_accept)) }
            }
        )
    }
}

@Composable
private fun TaskCard(
    task: TaskEntity,
    projectName: String?,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSetCompleted: (Boolean) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().toggleable(
                    value = task.isCompleted,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = onSetCompleted
                ).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = task.isCompleted, onCheckedChange = null, enabled = enabled)
                Text(task.title, style = MaterialTheme.typography.titleMedium)
            }
            task.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text(
                stringResource(R.string.task_priority_summary, stringResource(priorityLabel(task.priority))),
                style = MaterialTheme.typography.bodySmall
            )
            projectName?.let {
                Text(
                    stringResource(R.string.task_project_summary, it),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            task.dueDate?.let { dueDate ->
                Text(
                    stringResource(R.string.task_due_date_summary, formatTaskDate(dueDate)),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onEdit, enabled = enabled) {
                    Text(stringResource(R.string.action_edit))
                }
                DeleteButton(onClick = onDelete, enabled = enabled)
            }
        }
    }
}

@StringRes
internal fun priorityLabel(priority: TaskPriority): Int = when (priority) {
    TaskPriority.LOW -> R.string.task_priority_low
    TaskPriority.MEDIUM -> R.string.task_priority_medium
    TaskPriority.HIGH -> R.string.task_priority_high
}

private val taskDateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    .withLocale(Locale.forLanguageTag("es"))

internal fun formatTaskDate(date: LocalDate): String = date.format(taskDateFormatter)