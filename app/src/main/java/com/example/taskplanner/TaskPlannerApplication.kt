package com.example.taskplanner

import android.app.Application
import androidx.room.Room
import com.example.taskplanner.data.local.TaskPlannerDatabase
import com.example.taskplanner.data.repository.NotificationPreferences
import com.example.taskplanner.data.repository.ProjectRepository
import com.example.taskplanner.data.repository.TaskRepository
import com.example.taskplanner.notifications.ReminderScheduler
import com.example.taskplanner.notifications.TaskNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TaskPlannerApplication : Application() {
    private val database by lazy {
        Room.databaseBuilder(this, TaskPlannerDatabase::class.java, "task-planner.db").build()
    }

    internal val reminderScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val taskNotifications by lazy { TaskNotifications(this) }
    internal val reminderScheduler by lazy {
        ReminderScheduler(this, taskRepository, notificationPreferences, taskNotifications)
    }

    override fun onCreate() {
        super.onCreate()
        reminderScheduler.observeChanges(reminderScope)
    }

    val notificationPreferences by lazy { NotificationPreferences(this) }
    val taskRepository by lazy { TaskRepository(database.taskDao()) }
    val projectRepository by lazy { ProjectRepository(database.projectDao()) }
}
