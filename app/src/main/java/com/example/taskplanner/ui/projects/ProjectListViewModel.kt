package com.example.taskplanner.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskplanner.data.local.ProjectEntity
import com.example.taskplanner.data.repository.ProjectRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProjectDraft(val id: Long? = null, val name: String = "") {
    fun toProjectOrNull(): ProjectEntity? {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return null
        return ProjectEntity(name = trimmedName, id = id ?: 0)
    }
}

enum class ProjectError { LOAD, SAVE, DELETE, MISSING }

data class ProjectListState(
    val projects: List<ProjectEntity>? = null,
    val draft: ProjectDraft? = null,
    val pendingDeletion: ProjectEntity? = null,
    val showNameError: Boolean = false,
    val isWorking: Boolean = false,
    val error: ProjectError? = null
)

class ProjectListViewModel(private val repository: ProjectRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(ProjectListState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeAll()
                .catch { mutableState.update { it.copy(error = ProjectError.LOAD) } }
                .collect { projects -> mutableState.update { it.copy(projects = projects) } }
        }
    }

    fun openEditor(project: ProjectEntity? = null) {
        mutableState.update {
            it.copy(draft = ProjectDraft(project?.id, project?.name.orEmpty()), showNameError = false, error = null)
        }
    }

    fun changeName(name: String) {
        mutableState.update {
            it.copy(draft = it.draft?.copy(name = name), showNameError = it.showNameError && name.isBlank())
        }
    }

    fun requestDeletion(project: ProjectEntity) {
        mutableState.update { it.copy(pendingDeletion = project, error = null) }
    }

    fun dismissDialog() {
        mutableState.update {
            if (it.isWorking) it else it.copy(draft = null, pendingDeletion = null, error = null)
        }
    }

    fun save() {
        val draft = mutableState.value.draft ?: return
        val project = draft.toProjectOrNull()
        if (project == null) {
            mutableState.update { it.copy(showNameError = true) }
            return
        }
        runOperation(ProjectError.SAVE) {
            if (draft.id == null) {
                repository.create(project)
                true
            } else {
                repository.update(project) > 0
            }
        }
    }

    fun confirmDeletion() {
        val project = mutableState.value.pendingDeletion ?: return
        runOperation(ProjectError.DELETE) { repository.delete(project.id) > 0 }
    }

    private fun runOperation(failure: ProjectError, operation: suspend () -> Boolean) {
        if (mutableState.value.isWorking) return
        mutableState.update { it.copy(isWorking = true, error = null) }
        viewModelScope.launch {
            try {
                val error = if (operation()) null else ProjectError.MISSING
                mutableState.update {
                    it.copy(draft = null, pendingDeletion = null, isWorking = false, error = error)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(isWorking = false, error = failure) }
            }
        }
    }
}
