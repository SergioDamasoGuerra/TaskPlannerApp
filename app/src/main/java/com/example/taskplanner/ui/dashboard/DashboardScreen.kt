package com.example.taskplanner.ui.dashboard

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.taskplanner.R
import com.example.taskplanner.ui.components.ScreenMessage
import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPriority
import com.example.taskplanner.ui.tasks.formatTaskDate
import com.example.taskplanner.ui.tasks.priorityLabel

@Composable
fun DashboardScreen(
    state: DashboardState,
    onOpenTask: (Long) -> Unit,
    navigation: @Composable () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { navigation() }
        when (state) {
            DashboardState.Loading -> item { CircularProgressIndicator() }
            DashboardState.LoadFailed -> item { ScreenMessage(R.string.tasks_load_failed, isError = true) }
            is DashboardState.Ready -> {
                val summary = state.summary
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CountCard(R.string.dashboard_pending, summary.pendingCount, Modifier.weight(1f))
                        CountCard(R.string.dashboard_completed, summary.completedCount, Modifier.weight(1f))
                    }
                }
                if (summary.pendingCount == 0 && summary.completedCount == 0) {
                    item { ScreenMessage(R.string.tasks_empty) }
                } else {
                    item { PrioritySummary(summary.countsByPriority) }
                    deadlineSection(R.string.dashboard_overdue, R.string.dashboard_no_overdue, summary.overdue, onOpenTask)
                    deadlineSection(R.string.dashboard_upcoming, R.string.dashboard_no_upcoming, summary.upcoming, onOpenTask)
                }
            }
        }
    }
}

@Composable
private fun CountCard(@StringRes label: Int, count: Int, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
            Text(count.toString(), style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun PrioritySummary(counts: Map<TaskPriority, Int>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DashboardHeading(R.string.dashboard_by_priority)
            TaskPriority.entries.asReversed().forEach { priority ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(priorityLabel(priority)))
                    Text((counts[priority] ?: 0).toString())
                }
            }
        }
    }
}

private fun LazyListScope.deadlineSection(
    @StringRes title: Int,
    @StringRes emptyMessage: Int,
    tasks: List<TaskEntity>,
    onOpenTask: (Long) -> Unit
) {
    item { DashboardHeading(title) }
    if (tasks.isEmpty()) {
        item { ScreenMessage(emptyMessage) }
    } else {
        items(tasks, key = { it.id }) { task ->
            Card(onClick = { onOpenTask(task.id) }, modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text(task.title) },
                    supportingContent = {
                        Text(
                            stringResource(
                                R.string.task_due_date_summary,
                                formatTaskDate(requireNotNull(task.dueDate))
                            )
                        )
                    },
                    trailingContent = { Text(stringResource(priorityLabel(task.priority))) }
                )
            }
        }
    }
}

@Composable
private fun DashboardHeading(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleMedium
    )
}
