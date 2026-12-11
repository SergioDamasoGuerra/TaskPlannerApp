package com.example.taskplanner.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPriority
import com.example.taskplanner.data.repository.TaskRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskDraft(
    val title: String = "",
    val description: String = "",
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueDate: LocalDate? = null
) {
    fun toTaskOrNull(): TaskEntity? {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return null

        return TaskEntity(
            title = trimmedTitle,
            description = description.trim().ifEmpty { null },
            priority = priority,
            dueDate = dueDate
        )
    }
}

data class CreateTaskState(
    val draft: TaskDraft = TaskDraft(),
    val showTitleError: Boolean = false,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val isSaved: Boolean = false
)

class CreateTaskViewModel(private val repository: TaskRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(CreateTaskState())
    val state = mutableState.asStateFlow()

    fun updateDraft(transform: (TaskDraft) -> TaskDraft) {
        mutableState.update { current ->
            if (current.isSaving || current.isSaved) {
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
        if (current.isSaving || current.isSaved) return

        val task = current.draft.toTaskOrNull()
        if (task == null) {
            mutableState.value = current.copy(showTitleError = true)
            return
        }

        mutableState.value = current.copy(isSaving = true, saveFailed = false)
        viewModelScope.launch {
            try {
                repository.create(task)
                mutableState.update { it.copy(isSaving = false, isSaved = true) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }
}