package com.example.taskplanner.ui.dashboard

import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPriority
import java.time.LocalDate

data class DashboardSummary(
    val pendingCount: Int,
    val completedCount: Int,
    val countsByPriority: Map<TaskPriority, Int>,
    val overdue: List<TaskEntity>,
    val upcoming: List<TaskEntity>
)

internal fun summarizeTasks(tasks: List<TaskEntity>, today: LocalDate): DashboardSummary {
    val completedCount = tasks.count { it.isCompleted }
    val lastUpcomingDay = today.plusDays(7)
    val outstandingWithDeadlines = tasks
        .filter { !it.isCompleted && it.dueDate != null }
        .sortedWith(compareBy<TaskEntity> { it.dueDate }.thenBy { it.id })

    return DashboardSummary(
        pendingCount = tasks.size - completedCount,
        completedCount = completedCount,
        countsByPriority = tasks.groupingBy { it.priority }.eachCount(),
        overdue = outstandingWithDeadlines.filter { requireNotNull(it.dueDate) < today },
        upcoming = outstandingWithDeadlines.filter { requireNotNull(it.dueDate) in today..lastUpcomingDay }
    )
}
