package com.example.taskplanner

import android.app.Application
import androidx.room.Room
import com.example.taskplanner.data.local.TaskPlannerDatabase
import com.example.taskplanner.data.repository.ProjectRepository
import com.example.taskplanner.data.repository.TaskRepository

class TaskPlannerApplication : Application() {
    private val database by lazy {
        Room.databaseBuilder(this, TaskPlannerDatabase::class.java, "task-planner.db").build()
    }

    val taskRepository by lazy { TaskRepository(database.taskDao()) }
    val projectRepository by lazy { ProjectRepository(database.projectDao()) }
}
