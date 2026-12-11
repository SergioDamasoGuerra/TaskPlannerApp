package com.example.taskplanner.ui.tasks

import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPriority
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskDraftTest {
    @Test
    fun rejectsEmptyAndWhitespaceOnlyTitles() {
        assertNull(TaskDraft().toTaskOrNull())
        assertNull(TaskDraft(title = " \t\n ").toTaskOrNull())
    }

    @Test
    fun trimsTitleAndLeavesBlankOptionalFieldsUnset() {
        val task = TaskDraft(title = "  Comprar pan  ", description = "  ").toTaskOrNull()

        assertEquals(TaskEntity(title = "Comprar pan"), task)
    }

    @Test
    fun keepsSelectedPriorityAndDueDate() {
        val date = LocalDate.of(2028, 2, 29)
        val task = TaskDraft(
            title = "Revisar informe",
            description = "  Revisar cifras  ",
            priority = TaskPriority.HIGH,
            dueDate = date
        ).toTaskOrNull()

        assertEquals(
            TaskEntity("Revisar informe", "Revisar cifras", priority = TaskPriority.HIGH, dueDate = date),
            task
        )
    }
}