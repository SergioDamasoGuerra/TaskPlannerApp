package com.example.taskplanner.ui.dashboard

import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPriority
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardSummaryTest {
    private val today = LocalDate.of(2028, 2, 27)

    @Test
    fun countsAllTasksByStatusAndPriorityEvenWithoutDeadlines() {
        val tasks = listOf(
            task(1, priority = TaskPriority.HIGH),
            task(2, priority = TaskPriority.MEDIUM),
            task(3, priority = TaskPriority.HIGH, completed = true),
            task(4, priority = TaskPriority.LOW, completed = true)
        )

        val summary = summarizeTasks(tasks, today)

        assertEquals(2, summary.pendingCount)
        assertEquals(2, summary.completedCount)
        assertEquals(
            mapOf(TaskPriority.HIGH to 2, TaskPriority.MEDIUM to 1, TaskPriority.LOW to 1),
            summary.countsByPriority
        )
        assertTrue(summary.overdue.isEmpty())
        assertTrue(summary.upcoming.isEmpty())
    }

    @Test
    fun includesTodayAndDaySevenButExcludesDayEightAndCompletedTasks() {
        val tasks = listOf(
            task(1, daysFromToday = 8),
            task(2, daysFromToday = 7),
            task(3, daysFromToday = 0),
            task(4, daysFromToday = -1),
            task(5, daysFromToday = -2, completed = true),
            task(6, daysFromToday = 2, completed = true),
            task(7, daysFromToday = 1),
            task(8)
        )

        val summary = summarizeTasks(tasks, today)

        assertEquals(listOf(4L), summary.overdue.map { it.id })
        assertEquals(listOf(3L, 7L, 2L), summary.upcoming.map { it.id })
    }

    @Test
    fun usesDeadlineAndThenIdForAStableOrder() {
        val tasks = listOf(
            task(4, daysFromToday = 2),
            task(5, daysFromToday = -1),
            task(2, daysFromToday = 2),
            task(1, daysFromToday = 1),
            task(6, daysFromToday = -3)
        )

        val summary = summarizeTasks(tasks, today)

        assertEquals(listOf(6L, 5L), summary.overdue.map { it.id })
        assertEquals(listOf(1L, 2L, 4L), summary.upcoming.map { it.id })
    }

    @Test
    fun emptyTaskListHasZeroCountsAndNoDeadlines() {
        val summary = summarizeTasks(emptyList(), today)

        assertEquals(0, summary.pendingCount)
        assertEquals(0, summary.completedCount)
        assertTrue(summary.countsByPriority.isEmpty())
        assertTrue(summary.overdue.isEmpty())
        assertTrue(summary.upcoming.isEmpty())
    }

    private fun task(
        id: Long,
        daysFromToday: Long? = null,
        priority: TaskPriority = TaskPriority.MEDIUM,
        completed: Boolean = false
    ) = TaskEntity(
        title = "Task $id",
        id = id,
        dueDate = daysFromToday?.let(today::plusDays),
        priority = priority,
        isCompleted = completed
    )
}
