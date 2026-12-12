package com.example.taskplanner

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.taskplanner.data.local.TaskPlannerDatabase
import com.example.taskplanner.data.repository.ProjectRepository
import com.example.taskplanner.data.repository.TaskRepository
import com.example.taskplanner.ui.projects.ProjectListViewModel
import com.example.taskplanner.ui.tasks.TaskEditorAvailability
import com.example.taskplanner.ui.tasks.TaskEditorViewModel
import com.example.taskplanner.ui.tasks.TaskListViewModel
import com.example.taskplanner.ui.tasks.TaskProjectFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectManagementIntegrationTest {
    @Test
    fun projectEditorValidatesNameAndRenamesTheExistingProject() = withRepositories { projects, _ ->
        val store = ViewModelStore()
        try {
            val model = ViewModelProvider.create(store, viewModelFactory {
                initializer { ProjectListViewModel(projects) }
            })[ProjectListViewModel::class]

            model.state.first { it.projects != null }
            model.openEditor()
            model.changeName("  ")
            model.save()
            assertTrue(model.state.value.showNameError)
            assertTrue(projects.observeAll().first().isEmpty())

            model.changeName("  Trabajo  ")
            model.save()
            val created = model.state.first { it.draft == null && it.projects?.size == 1 }
                .projects.orEmpty().single()
            assertEquals("Trabajo", created.name)

            model.openEditor(created)
            assertEquals("Trabajo", model.state.value.draft?.name)
            model.changeName("Personal")
            model.save()
            val renamed = model.state.first { it.projects?.singleOrNull()?.name == "Personal" }
                .projects.orEmpty().single()
            assertEquals(created.copy(name = "Personal"), renamed)
        } finally {
            store.clear()
        }
    }

    @Test
    fun taskAssignmentAndReassignmentUpdateTheFilterAndProjectDeletionClearsSelection() =
        withRepositories { projects, tasks ->
            val store = ViewModelStore()
            try {
                val model = ViewModelProvider.create(store, viewModelFactory {
                    initializer { ProjectListViewModel(projects) }
                    initializer { TaskListViewModel(tasks, projects) }
                    initializer { TaskEditorViewModel(tasks, projects) }
                })
                val projectList = model[ProjectListViewModel::class]
                val taskList = model[TaskListViewModel::class]
                val create = model[TaskEditorViewModel::class]

                projectList.openEditor()
                projectList.changeName("Trabajo")
                projectList.save()
                val work = projectList.state.first { it.draft == null && it.projects?.size == 1 }
                    .projects.orEmpty().single()
                projectList.openEditor()
                projectList.changeName("Personal")
                projectList.save()
                val personal = projectList.state.first { it.draft == null && it.projects?.size == 2 }
                    .projects.orEmpty().first { it.id != work.id }

                create.state.first { it.projects?.size == 2 }
                create.updateDraft { it.copy(title = "Informe", projectId = work.id) }
                create.save()
                create.state.first { it.isSaved }
                val task = taskList.content.first { it.tasks?.size == 1 }.tasks.orEmpty().single()
                assertEquals(work.id, task.projectId)

                val projectFilter = TaskProjectFilter.Assigned(personal.id)
                taskList.updateFilters { it.copy(project = projectFilter) }
                taskList.content.first { it.filters.project == projectFilter && it.tasks?.isEmpty() == true }

                val editor = ViewModelProvider.create(store, viewModelFactory {
                    initializer { TaskEditorViewModel(tasks, projects, task.id) }
                })["edit", TaskEditorViewModel::class]
                val initial = editor.state.first {
                    it.availability == TaskEditorAvailability.READY && it.projects?.size == 2
                }
                assertEquals(work.id, initial.draft.projectId)
                editor.updateDraft { it.copy(projectId = personal.id) }
                editor.save()
                val reassigned = taskList.content.first {
                    it.filters.project == projectFilter && it.tasks?.size == 1
                }.tasks.orEmpty().single()
                assertEquals(task.copy(projectId = personal.id), reassigned)

                projectList.requestDeletion(personal)
                projectList.confirmDeletion()
                val afterDeletion = taskList.content.first {
                    it.filters.project == TaskProjectFilter.All && it.projects?.size == 1 &&
                        it.tasks?.singleOrNull()?.projectId == null && it.tasks?.size == 1
                }
                val unassigned = afterDeletion.tasks.orEmpty().single()
                assertEquals(task.id, unassigned.id)
                assertNull(unassigned.projectId)
            } finally {
                store.clear()
            }
        }

    private fun withRepositories(block: suspend (ProjectRepository, TaskRepository) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, TaskPlannerDatabase::class.java).build()
        try {
            runBlocking(Dispatchers.Main) {
                withTimeout(10_000) {
                    block(ProjectRepository(database.projectDao()), TaskRepository(database.taskDao()))
                }
            }
        } finally {
            database.close()
        }
    }
}
