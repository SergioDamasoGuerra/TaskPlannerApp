package com.example.taskplanner

import android.database.sqlite.SQLiteDatabase
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.taskplanner.data.local.ReminderOffset
import com.example.taskplanner.data.local.ReminderSettings
import com.example.taskplanner.data.local.TaskEntity
import com.example.taskplanner.data.local.TaskPlannerDatabase
import com.example.taskplanner.data.repository.NotificationPreferences
import com.example.taskplanner.data.repository.ProjectRepository
import com.example.taskplanner.data.repository.TaskRepository
import com.example.taskplanner.ui.tasks.TaskEditorAvailability
import com.example.taskplanner.ui.tasks.TaskEditorViewModel
import java.time.LocalDate
import java.util.UUID
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderConfigurationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun migratesVersionOneAndPreservesLegacyTaskAndProject() {
        val name = "migration-${UUID.randomUUID()}.db"
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        val date = LocalDate.of(2028, 2, 29)
        try {
            val schema = instrumentation.context.assets.open(
                "com.example.taskplanner.data.local.TaskPlannerDatabase/1.json"
            ).bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
            SQLiteDatabase.openOrCreateDatabase(file, null).use { legacy ->
                val tables = schema.getJSONArray("entities")
                for (index in 0 until tables.length()) {
                    val table = tables.getJSONObject(index)
                    val tableName = table.getString("tableName")
                    legacy.execSQL(table.getString("createSql").replace("\${TABLE_NAME}", tableName))
                    val indices = table.optJSONArray("indices") ?: continue
                    for (i in 0 until indices.length()) {
                        legacy.execSQL(indices.getJSONObject(i).getString("createSql").replace("\${TABLE_NAME}", tableName))
                    }
                }
                val setup = schema.getJSONArray("setupQueries")
                for (i in 0 until setup.length()) legacy.execSQL(setup.getString(i))
                legacy.execSQL("INSERT INTO projects (id, name) VALUES (9, 'Proyecto')")
                legacy.execSQL(
                    "INSERT INTO tasks (id, title, description, projectId, priority, dueDate, isCompleted) " +
                        "VALUES (7, 'Anterior', 'Descripción', 9, 2, ?, 1)",
                    arrayOf(date.toEpochDay())
                )
                legacy.version = 1
            }

            val database = Room.databaseBuilder(context, TaskPlannerDatabase::class.java, name).build()
            try {
                runBlocking {
                    withTimeout(10_000) {
                        val task = requireNotNull(database.taskDao().observeById(7).first())
                        assertEquals("Anterior", task.title)
                        assertEquals("Descripción", task.description)
                        assertEquals(9L, task.projectId)
                        assertEquals(date, task.dueDate)
                        assertEquals(com.example.taskplanner.data.local.TaskPriority.HIGH, task.priority)
                        assertTrue(task.isCompleted)
                        assertEquals(ReminderSettings(), task.reminders)
                        assertEquals("Proyecto", database.projectDao().observeById(9).first()?.name)
                    }
                }
            } finally {
                database.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun createsAndEditsTaskReminderSettingsThroughTheEditor() {
        val name = "reminders-${UUID.randomUUID()}.db"
        try {
            val expected = saveAndEditReminderSettings(name)
            val reopened = Room.databaseBuilder(context, TaskPlannerDatabase::class.java, name).build()
            try {
                runBlocking {
                    withTimeout(10_000) {
                        assertEquals(listOf(expected), reopened.taskDao().observeAll().first())
                    }
                }
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private fun saveAndEditReminderSettings(name: String): TaskEntity {
        val database = Room.databaseBuilder(context, TaskPlannerDatabase::class.java, name).build()
        try {
            return runBlocking(Dispatchers.Main) {
                val store = ViewModelStore()
                val tasks = TaskRepository(database.taskDao())
                val projects = ProjectRepository(database.projectDao())
                val date = LocalDate.of(2028, 2, 29)
                val firstSettings = ReminderSettings(true, 485, ReminderOffset.THREE_DAYS.bit or ReminderOffset.DUE_DAY.bit)
                val secondSettings = ReminderSettings(true, 1070, ReminderOffset.WEEK.bit or ReminderOffset.ONE_DAY.bit)
                try {
                    withTimeout(10_000) {
                        val provider = ViewModelProvider.create(store, viewModelFactory {
                            initializer { TaskEditorViewModel(tasks, projects, initialDueDate = date) }
                        })
                        val create = provider[TaskEditorViewModel::class]
                        create.state.first { it.projects != null }
                        create.updateDraft { it.copy(title = "Recordatorio", reminders = firstSettings) }
                        create.save()
                        create.state.first { it.isSaved }
                        val created = tasks.observeAll().first().single()
                        assertEquals(firstSettings, created.reminders)

                        val edit = ViewModelProvider.create(store, viewModelFactory {
                            initializer { TaskEditorViewModel(tasks, projects, created.id) }
                        })["edit", TaskEditorViewModel::class]
                        val state = edit.state.first {
                            it.projects != null && it.availability == TaskEditorAvailability.READY
                        }
                        assertEquals(firstSettings, state.draft.reminders)
                        edit.updateDraft { it.copy(dueDate = null, reminders = secondSettings) }
                        edit.save()
                        edit.state.first { it.isSaved }
                        val edited = created.copy(dueDate = null, reminders = secondSettings)
                        assertEquals(edited, tasks.observeAll().first().single())
                        edited
                    }
                } finally {
                    store.clear()
                }
            }
        } finally {
            database.close()
        }
    }

    @Test
    fun savesGlobalPreferenceForAnotherRepositoryInstance() = runBlocking {
        withTimeout(10_000) {
            val preferences = NotificationPreferences(context)
            val previous = preferences.enabled.first()
            try {
                preferences.setEnabled(!previous)
                assertEquals(!previous, NotificationPreferences(context).enabled.first())
                val file = File(context.filesDir, "datastore/notification_settings.preferences_pb")
                assertTrue(file.length() > 0)
            } finally {
                preferences.setEnabled(previous)
            }
        }
    }
}
