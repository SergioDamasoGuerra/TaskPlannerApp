package com.example.taskplanner.ui.calendar

import com.example.taskplanner.data.local.TaskEntity
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarMonthTest {
    @Test
    fun groupsOnlyDatedTasksAndKeepsDistinctDaysAcrossMonthAndYearBoundaries() {
        val december = LocalDate.of(2027, 12, 31)
        val january = december.plusDays(1)
        val february = LocalDate.of(2028, 2, 1)
        val first = TaskEntity("Primera", dueDate = december)
        val second = TaskEntity("Segunda", dueDate = december, isCompleted = true)
        val newYear = TaskEntity("Año nuevo", dueDate = january)
        val nextMonth = TaskEntity("Febrero", dueDate = february)

        assertEquals(
            mapOf(december to listOf(first, second), january to listOf(newYear), february to listOf(nextMonth)),
            groupTasksByDate(listOf(first, newYear, TaskEntity("Sin fecha"), second, nextMonth))
        )
        assertTrue(groupTasksByDate(emptyList()).isEmpty())
    }

    @Test
    fun gridUsesMondayFirstAndExcludesDatesFromAdjacentMonths() {
        val december = monthWeeks(YearMonth.of(2027, 12))
        val january = monthWeeks(YearMonth.of(2028, 1))

        assertEquals(LocalDate.of(2027, 12, 1), december.first()[2])
        assertEquals(LocalDate.of(2027, 12, 31), december.last()[4])
        assertEquals(listOf(null, null), december.last().takeLast(2))
        assertEquals(List(5) { null }, january.first().take(5))
        assertEquals(LocalDate.of(2028, 1, 1), january.first()[5])
        assertEquals((1..31).toList(), january.flatten().filterNotNull().map { it.dayOfMonth })
        assertTrue(january.all { it.size == 7 })
    }

    @Test
    fun leapDayAppearsOnlyInLeapYearsAndKeepsItsOwnTaskGroup() {
        val leapDay = LocalDate.of(2028, 2, 29)
        val task = TaskEntity("Bisiesto", dueDate = leapDay)

        val leapFebruary = monthWeeks(YearMonth.of(2028, 2)).flatten().filterNotNull()
        val regularFebruary = monthWeeks(YearMonth.of(2027, 2)).flatten().filterNotNull()
        assertEquals(29, leapFebruary.size)
        assertEquals(leapDay, leapFebruary.last())
        assertEquals(28, regularFebruary.size)
        assertEquals(mapOf(leapDay to listOf(task)), groupTasksByDate(listOf(task)))
    }
}
