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
import com.example.taskplanner.ui.calendar.CalendarViewModel
import com.example.taskplanner.ui.tasks.TaskEditorViewModel
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalendarIntegrationTest {
    @Test
    fun editorUsesSelectedLeapDayAndCalendarUpdatesAfterSaving() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, TaskPlannerDatabase::class.java).build()
        try {
            runBlocking(Dispatchers.Main) {
                val store = ViewModelStore()
                val tasks = TaskRepository(database.taskDao())
                val projects = ProjectRepository(database.projectDao())
                val leapDay = LocalDate.of(2028, 2, 29)
                val models = ViewModelProvider.create(store, viewModelFactory {
                    initializer { CalendarViewModel(tasks) }
                    initializer { TaskEditorViewModel(tasks, projects, initialDueDate = leapDay) }
                })
                val calendar = models[CalendarViewModel::class]
                val editor = models[TaskEditorViewModel::class]
                val subscription = launch { calendar.state.collect {} }
                try {
                    withTimeout(10_000) {
                        calendar.selectDate(LocalDate.of(2028, 1, 31))
                        calendar.state.first { it.selectedDate == LocalDate.of(2028, 1, 31) && !it.isLoading }
                        calendar.moveMonth(1)
                        val february = calendar.state.first { it.selectedDate == leapDay && !it.isLoading }
                        assertTrue(february.tasksByDate.isEmpty())

                        val draft = editor.state.first { it.projects != null }.draft
                        assertEquals(february.selectedDate, draft.dueDate)
                        editor.updateDraft { it.copy(title = "Tarea bisiesta") }
                        editor.save()
                        editor.state.first { it.isSaved }
                        val updated = calendar.state.first { it.tasksByDate[leapDay]?.isNotEmpty() == true }
                        assertEquals("Tarea bisiesta", updated.tasksByDate.getValue(leapDay).single().title)

                        calendar.moveMonth(1)
                        val march = calendar.state.first { it.month == YearMonth.of(2028, 3) && !it.isLoading }
                        assertTrue(march.tasksByDate.isEmpty())
                    }
                } finally {
                    subscription.cancel()
                    store.clear()
                }
            }
        } finally {
            database.close()
        }
    }
}
