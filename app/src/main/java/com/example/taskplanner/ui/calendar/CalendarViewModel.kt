package com.example.taskplanner.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.repository.TaskRepository
import com.example.taskplanner.ui.components.localDates
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class CalendarState(
    val selectedDate: LocalDate,
    val today: LocalDate,
    val tasksByDate: Map<LocalDate, List<TaskEntity>> = emptyMap(),
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false
) {
    val month: YearMonth get() = YearMonth.from(selectedDate)
}

private data class MonthTasks(
    val month: YearMonth,
    val tasksByDate: Map<LocalDate, List<TaskEntity>> = emptyMap(),
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(repository: TaskRepository) : ViewModel() {
    private val initialDate = LocalDate.now()
    private val selectedDate = MutableStateFlow(initialDate)
    private val monthTasks = selectedDate
        .map { YearMonth.from(it) }
        .distinctUntilChanged()
        .flatMapLatest { month ->
            repository.observeByDueDateRange(month.atDay(1), month.atEndOfMonth())
                .map { MonthTasks(month, groupTasksByDate(it)) }
                .onStart { emit(MonthTasks(month, isLoading = true)) }
                .catch { emit(MonthTasks(month, loadFailed = true)) }
        }

    val state = combine(selectedDate, localDates(), monthTasks) { date, today, month ->
        if (YearMonth.from(date) == month.month) {
            CalendarState(date, today, month.tasksByDate, month.isLoading, month.loadFailed)
        } else {
            CalendarState(date, today)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarState(initialDate, initialDate))

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
    }

    fun moveMonth(months: Long) {
        selectedDate.update { it.plusMonths(months) }
    }
}
