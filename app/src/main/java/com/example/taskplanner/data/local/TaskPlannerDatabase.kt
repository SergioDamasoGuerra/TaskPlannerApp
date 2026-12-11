package com.example.taskplanner.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [TaskEntity::class, ProjectEntity::class], version = 1)
@TypeConverters(TaskConverters::class)
abstract class TaskPlannerDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun projectDao(): ProjectDao
}
