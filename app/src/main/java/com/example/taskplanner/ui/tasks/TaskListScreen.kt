package com.example.taskplanner.ui.tasks

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.taskplanner.ui.components.ProjectPicker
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
    onSelectProject: (Long?) -> Unit,
    onEditTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onSetCompleted: (Long, Boolean) -> Unit,
    onDismissError: () -> Unit
) {
    val tasks = content.tasks
    val projectNames = content.projects.orEmpty().associate { it.id to it.name }
    var deleteCandidateId by rememberSaveable { mutableStateOf<Long?>(null) }
    val deleteCandidate = tasks?.find { it.id == deleteCandidateId }

    Column(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = onCreateTask,
            modifier = Modifier.align(Alignment.End).padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(stringResource(R.string.screen_task_editor))
        }

        if (!actions.loadFailed && !content.projects.isNullOrEmpty()) {
            ProjectPicker(
                label = stringResource(R.string.tasks_project_filter),
                noneLabel = stringResource(R.string.tasks_all_projects),
                projects = content.projects,
                selectedId = content.selectedProjectId,
                onSelect = onSelectProject,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        when {
            actions.loadFailed -> ScreenMessage(R.string.tasks_load_failed)
            tasks == null -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(24.dp)
            )
            tasks.isEmpty() -> ScreenMessage(
                if (content.selectedProjectId == null) R.string.tasks_empty else R.string.tasks_project_empty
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
    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidateId = null },
            title = { Text(stringResource(R.string.task_delete_title)) },
            text = { Text(stringResource(R.string.task_delete_confirmation, deleteCandidate.title)) },
            confirmButton = {
                TextButton(onClick = {
                    deleteCandidateId = null
                    onDeleteTask(deleteCandidate.id)
                }) { Text(stringResource(R.string.action_delete)) }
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onEdit, enabled = enabled) {
                    Text(stringResource(R.string.action_edit))
                }
                TextButton(onClick = onDelete, enabled = enabled) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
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