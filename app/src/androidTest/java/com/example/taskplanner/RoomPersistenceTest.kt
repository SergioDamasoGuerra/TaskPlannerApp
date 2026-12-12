package com.example.taskplanner

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.taskplanner.data.local.ProjectEntity
import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPlannerDatabase
import com.example.taskplanner.data.local.TaskPriority
import com.example.taskplanner.data.repository.ProjectRepository
import com.example.taskplanner.data.repository.TaskRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomPersistenceTest {
    @Test
    fun rejectsAssignmentToDeletedProjectWithoutPartiallyUpdatingTask() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, TaskPlannerDatabase::class.java).build()
        try {
            val projects = ProjectRepository(database.projectDao())
            val tasks = TaskRepository(database.taskDao())
            runBlocking {
                withTimeout(10_000) {
                    val deletedProjectId = projects.create(ProjectEntity(name = "Proyecto eliminado"))
                    val id = tasks.create(TaskEntity(title = "Original", projectId = deletedProjectId))
                    projects.delete(deletedProjectId)

                    val error = runCatching {
                        tasks.updateDetails(id, TaskEntity(title = "Cambio inválido", projectId = deletedProjectId))
                    }.exceptionOrNull()
                    assertTrue("Expected a foreign-key constraint failure but got $error", error is SQLiteConstraintException)
                    assertEquals(TaskEntity(title = "Original", id = id), tasks.observeById(id).first())
                }
            }
        } finally {
            database.close()
        }
    }

    @Test
    fun deletingProjectPublishesUnassignedTaskAndPreservesItsDueDate() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, TaskPlannerDatabase::class.java).build()
        try {
            val projects = ProjectRepository(database.projectDao())
            val tasks = TaskRepository(database.taskDao())

            runBlocking {
                withTimeout(10_000) {
                    val projectId = projects.create(ProjectEntity(name = "Proyecto"))
                    val dueDate = LocalDate.of(2028, 2, 29)
                    val task = TaskEntity(
                        title = "Tarea",
                        projectId = projectId,
                        priority = TaskPriority.HIGH,
                        dueDate = dueDate
                    )
                    val taskId = tasks.create(task)
                    tasks.create(TaskEntity(title = "Sin fecha"))
                    tasks.create(TaskEntity(title = "Fuera del intervalo", dueDate = dueDate.plusDays(1)))
                    val savedTask = task.copy(id = taskId)

                    val updates = tasks.observeById(taskId).produceIn(this)
                    try {
                        assertEquals(savedTask, updates.receive())
                        assertEquals(listOf(savedTask), tasks.observeByProject(projectId).first())
                        assertEquals(1, projects.delete(projectId))
                        val unassignedTask = savedTask.copy(projectId = null)
                        assertEquals(unassignedTask, updates.receive())
                        assertEquals(emptyList<TaskEntity>(), tasks.observeByProject(projectId).first())
                        assertEquals(listOf(unassignedTask), tasks.observeByDueDateRange(dueDate, dueDate).first())

                        assertEquals(1, tasks.setCompleted(taskId, true))
                        assertEquals(listOf(unassignedTask.copy(isCompleted = true)), tasks.observeCompleted().first())
                        assertEquals(2, tasks.observePending().first().size)
                    } finally {
                        updates.cancel()
                    }
                }
            }
        } finally {
            database.close()
        }
    }
}
