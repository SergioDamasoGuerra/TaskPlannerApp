package com.example.taskplanner.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("projectId")]
)
data class TaskEntity(
    val title: String,
    val description: String? = null,
    val projectId: Long? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueDate: LocalDate? = null,
    val isCompleted: Boolean = false,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @Embedded(prefix = "reminder_") val reminders: ReminderSettings = ReminderSettings()
)
