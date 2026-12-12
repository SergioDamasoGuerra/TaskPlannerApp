package com.example.taskplanner.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskplanner.data.local.ProjectEntity
import com.example.taskplanner.data.local.ReminderSettings
import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPriority
import com.example.taskplanner.data.repository.ProjectRepository
import com.example.taskplanner.data.repository.TaskRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskDraft(
    val title: String = "",
    val description: String = "",
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueDate: LocalDate? = null,
    val projectId: Long? = null,
    val reminders: ReminderSettings = ReminderSettings()
) {
    fun toTaskOrNull(): TaskEntity? {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return null

        return TaskEntity(
            title = trimmedTitle,
            description = description.trim().ifEmpty { null },
            priority = priority,
            dueDate = dueDate,
            projectId = projectId,
            reminders = reminders
        )
    }
}

enum class TaskEditorAvailability { LOADING, READY, MISSING, LOAD_FAILED }

data class TaskEditorState(
    val availability: TaskEditorAvailability = TaskEditorAvailability.READY,
    val draft: TaskDraft = TaskDraft(),
    val projects: List<ProjectEntity>? = null,
    val projectsLoadFailed: Boolean = false,
    val showTitleError: Boolean = false,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val isSaved: Boolean = false
)

class TaskEditorViewModel(
    private val repository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val taskId: Long? = null,
    initialDueDate: LocalDate? = null
) : ViewModel() {
    private val mutableState = MutableStateFlow(
        TaskEditorState(
            availability = if (taskId == null) TaskEditorAvailability.READY
            else TaskEditorAvailability.LOADING,
            draft = TaskDraft(dueDate = initialDueDate)
        )
    )
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            projectRepository.observeAll()
                .catch { mutableState.update { it.copy(projectsLoadFailed = true) } }
                .collect { projects ->
                    mutableState.update { current ->
                        val projectId = current.draft.projectId?.takeIf { id -> projects.any { it.id == id } }
                        current.copy(projects = projects, draft = current.draft.copy(projectId = projectId))
                    }
                }
        }
        if (taskId != null) {
            viewModelScope.launch {
                repository.observeById(taskId)
                    .catch {
                        mutableState.update { it.copy(availability = TaskEditorAvailability.LOAD_FAILED) }
                    }
                    .collect { task ->
                        mutableState.update { current ->
                            when {
                                task == null -> current.copy(availability = TaskEditorAvailability.MISSING)
                                current.availability == TaskEditorAvailability.LOADING -> current.copy(
                                    availability = TaskEditorAvailability.READY,
                                    draft = TaskDraft(
                                        title = task.title,
                                        description = task.description.orEmpty(),
                                        priority = task.priority,
                                        dueDate = task.dueDate,
                                        reminders = task.reminders,
                                        projectId = task.projectId?.takeIf { id ->
                                            current.projects?.any { it.id == id } != false
                                        }
                                    )
                                )
                                else -> current
                            }
                        }
                    }
            }
        }
    }

    fun updateDraft(transform: (TaskDraft) -> TaskDraft) {
        mutableState.update { current ->
            if (current.availability != TaskEditorAvailability.READY || current.isSaving || current.isSaved) {
                current
            } else {
                val draft = transform(current.draft)
                current.copy(
                    draft = draft,
                    showTitleError = current.showTitleError && draft.title.isBlank(),
                    saveFailed = false
                )
            }
        }
    }

    fun save() {
        val current = mutableState.value
        if (current.availability != TaskEditorAvailability.READY || current.isSaving || current.isSaved) return

        if (current.projects == null) return

        val task = current.draft.toTaskOrNull()
        if (task == null) {
            mutableState.value = current.copy(showTitleError = true)
            return
        }

        mutableState.value = current.copy(isSaving = true, saveFailed = false)
        viewModelScope.launch {
            try {
                val saved = if (taskId == null) {
                    repository.create(task)
                    true
                } else {
                    repository.updateDetails(taskId, task) > 0
                }
                mutableState.update {
                    if (saved) it.copy(isSaving = false, isSaved = true)
                    else it.copy(isSaving = false, availability = TaskEditorAvailability.MISSING)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }
}