package com.example.taskplanner.ui.tasks

import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPriority
import java.time.LocalDate

enum class TaskStatusFilter { ALL, PENDING, COMPLETED }

enum class TaskDateFilter { ALL, OVERDUE, TODAY, UPCOMING, NO_DUE_DATE }

sealed interface TaskProjectFilter {
    data object All : TaskProjectFilter
    data object Unassigned : TaskProjectFilter
    data class Assigned(val id: Long) : TaskProjectFilter
}

data class TaskFilters(
    val query: String = "",
    val status: TaskStatusFilter = TaskStatusFilter.ALL,
    val priority: TaskPriority? = null,
    val project: TaskProjectFilter = TaskProjectFilter.All,
    val date: TaskDateFilter = TaskDateFilter.ALL
) {
    val hasFilters: Boolean
        get() = status != TaskStatusFilter.ALL || priority != null ||
            project != TaskProjectFilter.All || date != TaskDateFilter.ALL

    val isActive: Boolean get() = query.isNotBlank() || hasFilters
}

internal fun filterTasks(tasks: List<TaskEntity>, filters: TaskFilters, today: LocalDate): List<TaskEntity> {
    if (!filters.isActive) return tasks

    val query = filters.query.trim()
    val upcomingRange = today..today.plusDays(7)
    return tasks.filter { task ->
        val matchesSearch = query.isEmpty() || task.title.contains(query, ignoreCase = true) ||
            task.description?.contains(query, ignoreCase = true) == true
        val matchesStatus = when (filters.status) {
            TaskStatusFilter.ALL -> true
            TaskStatusFilter.PENDING -> !task.isCompleted
            TaskStatusFilter.COMPLETED -> task.isCompleted
        }
        val matchesProject = when (val project = filters.project) {
            TaskProjectFilter.All -> true
            TaskProjectFilter.Unassigned -> task.projectId == null
            is TaskProjectFilter.Assigned -> task.projectId == project.id
        }
        val dueDate = task.dueDate
        val matchesDate = when (filters.date) {
            TaskDateFilter.ALL -> true
            TaskDateFilter.OVERDUE -> dueDate != null && dueDate < today
            TaskDateFilter.TODAY -> dueDate == today
            TaskDateFilter.UPCOMING -> dueDate != null && dueDate in upcomingRange
            TaskDateFilter.NO_DUE_DATE -> dueDate == null
        }
        matchesSearch && matchesStatus && matchesProject && matchesDate &&
            (filters.priority == null || task.priority == filters.priority)
    }
}
