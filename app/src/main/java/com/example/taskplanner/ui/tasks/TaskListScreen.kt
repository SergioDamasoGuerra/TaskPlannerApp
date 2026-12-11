package com.example.taskplanner.ui.tasks

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.taskplanner.R
import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPriority
import com.example.taskplanner.ui.components.ScreenMessage
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun TaskListScreen(tasks: List<TaskEntity>?, onCreateTask: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = onCreateTask,
            modifier = Modifier.align(Alignment.End).padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(stringResource(R.string.screen_task_editor))
        }

        when {
            tasks == null -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(24.dp)
            )
            tasks.isEmpty() -> ScreenMessage(R.string.tasks_empty)
            else -> LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    TaskCard(task)
                }
            }
        }
    }
}

@Composable
private fun TaskCard(task: TaskEntity) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(task.title, style = MaterialTheme.typography.titleMedium)
            task.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text(
                stringResource(R.string.task_priority_summary, stringResource(priorityLabel(task.priority))),
                style = MaterialTheme.typography.bodySmall
            )
            task.dueDate?.let { dueDate ->
                Text(
                    stringResource(R.string.task_due_date_summary, formatTaskDate(dueDate)),
                    style = MaterialTheme.typography.bodySmall
                )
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