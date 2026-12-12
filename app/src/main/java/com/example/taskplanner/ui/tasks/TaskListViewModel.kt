package com.example.taskplanner.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskplanner.data.local.ProjectEntity
import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.repository.ProjectRepository
import com.example.taskplanner.data.repository.TaskRepository
import com.example.taskplanner.ui.components.localDates
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TaskActionError { MISSING, DELETE_FAILED, COMPLETION_FAILED }

data class TaskListActions(
    val busyIds: Set<Long> = emptySet(),
    val error: TaskActionError? = null,
    val loadFailed: Boolean = false
)

data class TaskListContent(
    val tasks: List<TaskEntity>? = null,
    val projects: List<ProjectEntity>? = null,
    val filters: TaskFilters = TaskFilters()
)

class TaskListViewModel(
    private val repository: TaskRepository,
    projectRepository: ProjectRepository
) : ViewModel() {
    private val mutableActions = MutableStateFlow(TaskListActions())
    val actions = mutableActions.asStateFlow()

    private val filters = MutableStateFlow(TaskFilters())
    val content: StateFlow<TaskListContent> = combine(
        repository.observeAll(), projectRepository.observeAll(), filters, localDates()
    ) { tasks, projects, requestedFilters, today ->
        val project = requestedFilters.project
        val activeFilters = if (project is TaskProjectFilter.Assigned && projects.none { it.id == project.id }) {
            requestedFilters.copy(project = TaskProjectFilter.All)
        } else {
            requestedFilters
        }
        TaskListContent(
            tasks = filterTasks(tasks, activeFilters, today),
            projects = projects,
            filters = activeFilters
        )
    }.onEach {
        if (mutableActions.value.loadFailed) mutableActions.update { it.copy(loadFailed = false) }
    }.catch {
        mutableActions.update { it.copy(loadFailed = true) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TaskListContent()
    )

    fun updateFilters(transform: (TaskFilters) -> TaskFilters) {
        filters.update(transform)
    }

    fun delete(id: Long) = performTaskAction(id, TaskActionError.DELETE_FAILED) {
        repository.delete(id)
    }

    fun setCompleted(id: Long, isCompleted: Boolean) =
        performTaskAction(id, TaskActionError.COMPLETION_FAILED) {
            repository.setCompleted(id, isCompleted)
        }

    fun dismissError() {
        mutableActions.update { it.copy(error = null) }
    }

    private fun performTaskAction(id: Long, failure: TaskActionError, operation: suspend () -> Int) {
        if (id in mutableActions.value.busyIds) return
        mutableActions.update { it.copy(busyIds = it.busyIds + id, error = null) }
        viewModelScope.launch {
            try {
                if (operation() == 0) {
                    mutableActions.update { it.copy(error = TaskActionError.MISSING) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableActions.update { it.copy(error = failure) }
            } finally {
                mutableActions.update { it.copy(busyIds = it.busyIds - id) }
            }
        }
    }
}