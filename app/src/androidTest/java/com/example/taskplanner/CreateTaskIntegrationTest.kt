package com.example.taskplanner

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.taskplanner.data.local.TaskPlannerDatabase
import com.example.taskplanner.data.local.TaskPriority
import com.example.taskplanner.data.repository.ProjectRepository
import com.example.taskplanner.data.repository.TaskRepository
import com.example.taskplanner.ui.tasks.TaskEditorViewModel
import com.example.taskplanner.ui.tasks.TaskListViewModel
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CreateTaskIntegrationTest {
    @Test
    fun validSaveUpdatesTheListAndRepeatedSaveDoesNotDuplicateTheTask() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, TaskPlannerDatabase::class.java).build()
        try {
            val repository = TaskRepository(database.taskDao())
            val projects = ProjectRepository(database.projectDao())
            runBlocking(Dispatchers.Main) {
                val store = ViewModelStore()
                val provider = ViewModelProvider.create(store, viewModelFactory {
                    initializer { TaskListViewModel(repository, projects) }
                    initializer { TaskEditorViewModel(repository, projects) }
                })
                val list = provider[TaskListViewModel::class]
                val form = provider[TaskEditorViewModel::class]

                try {
                    withTimeout(10_000) {
                        val updates = list.content.mapNotNull { it.tasks }.produceIn(this)
                        try {
                            assertTrue(updates.receive().isEmpty())
                            form.state.first { it.projects != null }
                            form.save()
                            assertTrue(form.state.value.showTitleError)
                            assertTrue(repository.observeAll().first().isEmpty())

                            val date = LocalDate.of(2028, 2, 29)
                            form.updateDraft {
                                it.copy(title = "  Revisar informe  ", priority = TaskPriority.HIGH, dueDate = date)
                            }
                            form.save()
                            form.save()
                            form.state.first { it.isSaved }
                            form.save()

                            val task = updates.receive().single()
                            assertEquals("Revisar informe", task.title)
                            assertEquals(TaskPriority.HIGH, task.priority)
                            assertEquals(date, task.dueDate)
                            assertEquals(listOf(task), repository.observeAll().first())
                        } finally {
                            updates.cancel()
                        }
                    }
                } finally {
                    store.clear()
                }
            }
        } finally {
            database.close()
        }
    }
}
