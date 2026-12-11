package com.example.taskplanner.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    val name: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)
