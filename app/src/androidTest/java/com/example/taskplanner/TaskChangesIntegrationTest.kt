package com.example.taskplanner

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.taskplanner.data.local.ProjectEntity
import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPlannerDatabase
import com.example.taskplanner.data.local.TaskPriority
import com.example.taskplanner.data.repository.TaskRepository
import com.example.taskplanner.ui.tasks.TaskActionError
import com.example.taskplanner.ui.tasks.TaskEditorAvailability
import com.example.taskplanner.ui.tasks.TaskEditorViewModel
import com.example.taskplanner.ui.tasks.TaskListViewModel
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskChangesIntegrationTest {
    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun editAndCompletionUpdateTheListAndSurviveReopeningTheDatabase() {
        val databaseName = "task-changes-${UUID.randomUUID()}.db"
        val database = openDatabase(databaseName)
        val dueDate = LocalDate.of(2028, 2, 29)
        try {
            val expected = runBlocking(Dispatchers.Main) {
                val repository = TaskRepository(database.taskDao())
                val projectId = database.projectDao().insert(ProjectEntity("Proyecto"))
                val original = TaskEntity("Original", "Descripción", projectId, dueDate = dueDate)
                val id = repository.create(original)
                withViewModels(repository, id) { list, editor ->
                    val updates = list.tasks.filterNotNull().produceIn(this)
                    try {
                        assertEquals(listOf(original.copy(id = id)), updates.receive())
                        val loaded = editor.state.first { it.availability == TaskEditorAvailability.READY }
                        assertEquals("Original", loaded.draft.title)
                        assertEquals(dueDate, loaded.draft.dueDate)
                        editor.updateDraft { it.copy(title = "Editada", priority = TaskPriority.HIGH, dueDate = null) }

                        list.setCompleted(id, true)
                        val completed = original.copy(id = id, isCompleted = true)
                        assertEquals(listOf(completed), updates.receive())

                        editor.save()
                        editor.state.first { it.isSaved }
                        val edited = completed.copy(title = "Editada", priority = TaskPriority.HIGH, dueDate = null)
                        assertEquals(listOf(edited), updates.receive())

                        list.actions.first { id !in it.busyIds }
                        list.setCompleted(id, false)
                        val reopened = edited.copy(isCompleted = false)
                        assertEquals(listOf(reopened), updates.receive())
                        reopened
                    } finally {
                        updates.cancel()
                    }
                }
            }

            database.close()
            val reopenedDatabase = openDatabase(databaseName)
            try {
                runBlocking {
                    withTimeout(10_000) {
                        val repository = TaskRepository(reopenedDatabase.taskDao())
                        assertEquals(listOf(expected), repository.observeAll().first())
                        assertEquals(1, repository.delete(expected.id))
                    }
                }
            } finally {
                reopenedDatabase.close()
            }
            val afterDelete = openDatabase(databaseName)
            try {
                runBlocking {
                    withTimeout(10_000) {
                        assertEquals(emptyList<TaskEntity>(), afterDelete.taskDao().observeAll().first())
                    }
                }
            } finally {
                afterDelete.close()
            }
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun deletingAnOpenTaskUpdatesTheListAndPreventsRecreatingItFromTheEditor() {
        val database = Room.inMemoryDatabaseBuilder(context, TaskPlannerDatabase::class.java).build()
        try {
            runBlocking(Dispatchers.Main) {
                val repository = TaskRepository(database.taskDao())
                val id = repository.create(TaskEntity("Pendiente"))
                withViewModels(repository, id) { list, editor ->
                    val updates = list.tasks.filterNotNull().produceIn(this)
                    try {
                        assertEquals(id, updates.receive().single().id)
                        editor.state.first { it.availability == TaskEditorAvailability.READY }
                        list.delete(id)
                        assertEquals(emptyList<TaskEntity>(), updates.receive())
                        editor.state.first { it.availability == TaskEditorAvailability.MISSING }
                        editor.save()
                        assertNull(repository.observeById(id).first())

                        list.actions.first { id !in it.busyIds }
                        list.setCompleted(id, true)
                        assertEquals(TaskActionError.MISSING, list.actions.first { it.error != null }.error)
                        list.actions.first { id !in it.busyIds }
                        list.delete(id)
                        assertEquals(TaskActionError.MISSING, list.actions.first { it.error != null }.error)
                    } finally {
                        updates.cancel()
                    }
                }
                withViewModels(repository, id) { _, editor ->
                    editor.state.first { it.availability == TaskEditorAvailability.MISSING }
                }
            }
        } finally {
            database.close()
        }
    }

    private fun openDatabase(name: String): TaskPlannerDatabase =
        Room.databaseBuilder(context, TaskPlannerDatabase::class.java, name).build()

    private suspend fun <T> withViewModels(
        repository: TaskRepository,
        taskId: Long,
        block: suspend kotlinx.coroutines.CoroutineScope.(TaskListViewModel, TaskEditorViewModel) -> T
    ): T {
        val store = ViewModelStore()
        val provider = ViewModelProvider.create(store, viewModelFactory {
            initializer { TaskListViewModel(repository) }
            initializer { TaskEditorViewModel(repository, taskId) }
        })
        try {
            return withTimeout(10_000) {
                block(provider[TaskListViewModel::class], provider[TaskEditorViewModel::class])
            }
        } finally {
            store.clear()
        }
    }
}
