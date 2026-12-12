package com.example.taskplanner.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import com.example.taskplanner.R
import com.example.taskplanner.data.local.ReminderOffset
import com.example.taskplanner.data.local.ReminderSettings
import java.time.format.DateTimeFormatter

private val reminderTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
internal fun TaskReminderFields(
    settings: ReminderSettings,
    onChange: ((ReminderSettings) -> ReminderSettings) -> Unit,
    enabled: Boolean
) {
    var showTimeInput by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().toggleable(
                value = settings.enabled,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { checked -> onChange { it.copy(enabled = checked) } }
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.task_reminders), modifier = Modifier.weight(1f))
            Switch(checked = settings.enabled, onCheckedChange = null, enabled = enabled)
        }
        if (settings.enabled) {
            OutlinedButton(onClick = { showTimeInput = true }, enabled = enabled) {
                Text(stringResource(R.string.reminder_time_summary, settings.time.format(reminderTimeFormatter)))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReminderOffset.entries.forEach { offset ->
                    FilterChip(
                        selected = settings.includes(offset),
                        onClick = { onChange { it.toggle(offset) } },
                        enabled = enabled,
                        label = {
                            Text(
                                if (offset == ReminderOffset.DUE_DAY) stringResource(R.string.reminder_due_day)
                                else androidx.compose.ui.res.pluralStringResource(
                                    R.plurals.reminder_days_before, offset.days.toInt(), offset.days
                                )
                            )
                        }
                    )
                }
            }
        }
    }
    if (showTimeInput && settings.enabled) {
        var hourText by rememberSaveable { mutableStateOf(settings.time.hour.toString().padStart(2, '0')) }
        var minuteText by rememberSaveable { mutableStateOf(settings.time.minute.toString().padStart(2, '0')) }
        val hour = hourText.toIntOrNull()?.takeIf { it in 0..23 }
        val minute = minuteText.toIntOrNull()?.takeIf { it in 0..59 }
        AlertDialog(
            onDismissRequest = { showTimeInput = false },
            title = { Text(stringResource(R.string.reminder_time_title)) },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeField(hourText, R.string.reminder_hour, hour != null, Modifier.weight(1f)) { hourText = it }
                    TimeField(minuteText, R.string.reminder_minute, minute != null, Modifier.weight(1f)) { minuteText = it }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (hour != null && minute != null) onChange { it.copy(minuteOfDay = hour * 60 + minute) }
                        showTimeInput = false
                    },
                    enabled = hour != null && minute != null
                ) { Text(stringResource(R.string.dialog_accept)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimeInput = false }) { Text(stringResource(R.string.dialog_cancel)) }
            }
        )
    }
}

@Composable
private fun TimeField(
    value: String,
    label: Int,
    isValid: Boolean,
    modifier: Modifier,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> if (input.length <= 2 && input.all { it in '0'..'9' }) onChange(input) },
        modifier = modifier,
        label = { Text(stringResource(label)) },
        isError = value.isNotEmpty() && !isValid,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true
    )
}
