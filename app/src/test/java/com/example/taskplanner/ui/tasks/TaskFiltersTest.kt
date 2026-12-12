package com.example.taskplanner.ui.tasks

import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPriority
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskFiltersTest {
    private val today = LocalDate.of(2028, 2, 29)

    @Test
    fun searchesTitleAndDescriptionIgnoringCaseAndOuterSpaces() {
        val byTitle = TaskEntity("REVISIÓN semanal")
        val byDescription = TaskEntity("Informe", description = "Pendiente de Revisión")
        val unrelated = TaskEntity("Reunión")

        assertEquals(
            listOf(byTitle, byDescription),
            filterTasks(listOf(byTitle, byDescription, unrelated), TaskFilters(query = "  revisión "), today)
        )
    }

    @Test
    fun combinesQueryStatusPriorityProjectAndDate() {
        val match = TaskEntity("Informe", projectId = 3, priority = TaskPriority.HIGH, dueDate = today)
        val tasks = listOf(
            match.copy(title = "Factura"),
            match.copy(isCompleted = true),
            match.copy(priority = TaskPriority.MEDIUM),
            match.copy(projectId = null),
            match.copy(dueDate = today.plusDays(1)),
            match
        )
        val filters = TaskFilters(
            query = "INFORME",
            status = TaskStatusFilter.PENDING,
            priority = TaskPriority.HIGH,
            project = TaskProjectFilter.Assigned(3),
            date = TaskDateFilter.TODAY
        )

        assertEquals(listOf(match), filterTasks(tasks, filters, today))
        assertTrue(filterTasks(tasks, filters.copy(query = "ausente"), today).isEmpty())
    }

    @Test
    fun combinesUnassignedCompletedAndUndatedTasks() {
        val match = TaskEntity("Archivada", isCompleted = true)
        val tasks = listOf(match.copy(projectId = 2), match.copy(dueDate = today), match, match.copy(isCompleted = false))
        val filters = TaskFilters(
            status = TaskStatusFilter.COMPLETED,
            project = TaskProjectFilter.Unassigned,
            date = TaskDateFilter.NO_DUE_DATE
        )

        assertEquals(listOf(match), filterTasks(tasks, filters, today))
        assertEquals(tasks, filterTasks(tasks, TaskFilters(), today))
    }

    @Test
    fun dateFiltersSeparateEarlierDatesFromTodayAndIncludeDaySevenOnly() {
        val yesterday = TaskEntity("Ayer", dueDate = today.minusDays(1))
        val current = TaskEntity("Hoy", dueDate = today)
        val daySeven = TaskEntity("Día siete", dueDate = today.plusDays(7))
        val dayEight = TaskEntity("Día ocho", dueDate = today.plusDays(8))
        val tasks = listOf(dayEight, daySeven, current, yesterday, TaskEntity("Sin fecha"))

        assertEquals(listOf(yesterday), filterTasks(tasks, TaskFilters(date = TaskDateFilter.OVERDUE), today))
        assertEquals(listOf(current), filterTasks(tasks, TaskFilters(date = TaskDateFilter.TODAY), today))
        assertEquals(listOf(daySeven, current), filterTasks(tasks, TaskFilters(date = TaskDateFilter.UPCOMING), today))
    }
}
