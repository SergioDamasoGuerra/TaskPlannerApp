package com.example.taskplanner.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.taskplanner.R
import com.example.taskplanner.ui.components.ScreenMessage
import com.example.taskplanner.ui.tasks.formatTaskDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val spanish = Locale.forLanguageTag("es")
private val monthFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", spanish)
private val weekdayLabels = DayOfWeek.entries.map { it.getDisplayName(TextStyle.SHORT, spanish) }

@Composable
fun CalendarScreen(
    state: CalendarState,
    onMoveMonth: (Long) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onOpenTask: (Long) -> Unit,
    onCreateTask: (LocalDate) -> Unit
) {
    val selectedTasks = state.tasksByDate[state.selectedDate].orEmpty()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    MonthGrid(state, onMoveMonth, onSelectDate)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = formatTaskDate(state.selectedDate),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium
                )
                Button(onClick = { onCreateTask(state.selectedDate) }) {
                    Text(stringResource(R.string.screen_task_editor))
                }
            }
        }
        when {
            state.loadFailed -> item { ScreenMessage(R.string.tasks_load_failed, isError = true) }
            state.isLoading -> item { CircularProgressIndicator() }
            selectedTasks.isEmpty() -> item { ScreenMessage(R.string.calendar_no_tasks) }
            else -> items(selectedTasks, key = { it.id }) { task ->
                Card(onClick = { onOpenTask(task.id) }, modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text(task.title) },
                        supportingContent = {
                            Text(stringResource(
                                if (task.isCompleted) R.string.calendar_task_completed else R.string.calendar_task_pending
                            ))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(
    state: CalendarState,
    onMoveMonth: (Long) -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    val month = state.month
    val weeks = remember(month) { monthWeeks(month) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonthArrow("‹", stringResource(R.string.calendar_previous_month)) { onMoveMonth(-1) }
            Text(
                text = month.format(monthFormatter).replaceFirstChar { it.titlecase(spanish) },
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            MonthArrow("›", stringResource(R.string.calendar_next_month)) { onMoveMonth(1) }
        }
        Row {
            weekdayLabels.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
        weeks.forEach { week ->
            Row {
                week.forEach { date ->
                    val cell = Modifier.weight(1f)
                    if (date == null) {
                        Spacer(cell)
                    } else {
                        DayCell(
                            date = date,
                            isToday = date == state.today,
                            isSelected = date == state.selectedDate,
                            hasTasks = state.tasksByDate.containsKey(date),
                            onSelect = { onSelectDate(date) },
                            modifier = cell
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthArrow(symbol: String, description: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = description }) {
        Text(symbol, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    hasTasks: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val today = stringResource(R.string.calendar_today)
    val withTasks = stringResource(R.string.calendar_has_tasks)
    val dateLabel = formatTaskDate(date)
    val status = when {
        isToday && hasTasks -> stringResource(R.string.calendar_today_with_tasks)
        isToday -> today
        hasTasks -> withTasks
        else -> null
    }
    Surface(
        onClick = onSelect,
        modifier = modifier.padding(horizontal = 1.dp).heightIn(min = 48.dp).semantics {
            contentDescription = dateLabel
            selected = isSelected
            if (status != null) stateDescription = status
        },
        shape = CircleShape,
        color = if (isSelected) colors.primaryContainer else colors.surface,
        contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
        border = if (isToday) BorderStroke(2.dp, colors.primary) else null
    ) {
        Column(
            modifier = Modifier.padding(vertical = 5.dp).clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium)
            if (hasTasks) {
                Box(Modifier.size(5.dp).background(
                    if (isSelected) colors.onPrimaryContainer else colors.primary, CircleShape
                ))
            } else {
                Spacer(Modifier.size(5.dp))
            }
        }
    }
}
