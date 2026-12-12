package com.example.taskplanner.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.taskplanner.R
import com.example.taskplanner.data.local.ProjectEntity
import com.example.taskplanner.data.local.TaskPriority

@Composable
internal fun TaskFilterDialog(
    filters: TaskFilters,
    projects: List<ProjectEntity>,
    onChange: ((TaskFilters) -> TaskFilters) -> Unit,
    onDismiss: () -> Unit
) {
    val all = stringResource(R.string.tasks_filter_all)
    val projectOptions = listOf(
        TaskProjectFilter.All to all,
        TaskProjectFilter.Unassigned to stringResource(R.string.task_no_project)
    ) + projects.map { TaskProjectFilter.Assigned(it.id) to it.name }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tasks_filters)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilterMenu(
                    label = stringResource(R.string.tasks_filter_status),
                    selected = filters.status,
                    options = listOf(
                        TaskStatusFilter.ALL to all,
                        TaskStatusFilter.PENDING to stringResource(R.string.dashboard_pending),
                        TaskStatusFilter.COMPLETED to stringResource(R.string.dashboard_completed)
                    ),
                    onSelect = { status -> onChange { it.copy(status = status) } }
                )
                FilterMenu(
                    label = stringResource(R.string.task_priority),
                    selected = filters.priority,
                    options = listOf(null to all) + TaskPriority.entries.map {
                        it to stringResource(priorityLabel(it))
                    },
                    onSelect = { priority -> onChange { it.copy(priority = priority) } }
                )
                FilterMenu(
                    label = stringResource(R.string.tasks_filter_project),
                    selected = filters.project,
                    options = projectOptions,
                    onSelect = { project -> onChange { it.copy(project = project) } }
                )
                FilterMenu(
                    label = stringResource(R.string.tasks_filter_date),
                    selected = filters.date,
                    options = listOf(
                        TaskDateFilter.ALL to all,
                        TaskDateFilter.OVERDUE to stringResource(R.string.tasks_filter_overdue),
                        TaskDateFilter.TODAY to stringResource(R.string.calendar_today),
                        TaskDateFilter.UPCOMING to stringResource(R.string.tasks_filter_upcoming),
                        TaskDateFilter.NO_DUE_DATE to stringResource(R.string.tasks_filter_no_due_date)
                    ),
                    onSelect = { date -> onChange { it.copy(date = date) } }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_accept)) }
        }
    )
}

@Composable
private fun <T> FilterMenu(
    label: String,
    selected: T,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(options.firstOrNull { it.first == selected }?.second ?: options.first().second)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (value, text) ->
                    DropdownMenuItem(
                        text = { Text(text) },
                        onClick = {
                            expanded = false
                            onSelect(value)
                        }
                    )
                }
            }
        }
    }
}
