package com.example.taskplanner.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskplanner.data.repository.TaskRepository
import com.example.taskplanner.ui.components.localDates
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

sealed interface DashboardState {
    data object Loading : DashboardState
    data object LoadFailed : DashboardState
    data class Ready(val summary: DashboardSummary) : DashboardState
}

class DashboardViewModel(repository: TaskRepository) : ViewModel() {
    val state = combine(repository.observeAll(), localDates()) { tasks, today ->
        val ready: DashboardState = DashboardState.Ready(summarizeTasks(tasks, today))
        ready
    }.catch {
        emit(DashboardState.LoadFailed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardState.Loading)
}
