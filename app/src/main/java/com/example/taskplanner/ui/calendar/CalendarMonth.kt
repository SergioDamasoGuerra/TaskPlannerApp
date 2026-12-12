package com.example.taskplanner.ui.calendar

import com.example.taskplanner.data.local.TaskEntity
import java.time.LocalDate
import java.time.YearMonth

internal fun monthWeeks(month: YearMonth): List<List<LocalDate?>> {
    val leadingDays = month.atDay(1).dayOfWeek.value - 1
    val slots = leadingDays + month.lengthOfMonth()
    return List((slots + 6) / 7 * 7) { index ->
        val day = index - leadingDays + 1
        if (day in 1..month.lengthOfMonth()) month.atDay(day) else null
    }.chunked(7)
}

internal fun groupTasksByDate(tasks: List<TaskEntity>): Map<LocalDate, List<TaskEntity>> =
    tasks.mapNotNull { task -> task.dueDate?.let { date -> date to task } }
        .groupBy({ it.first }, { it.second })
