package com.example.taskplanner.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY id DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observeById(id: Long): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE projectId = :projectId ORDER BY id DESC")
    fun observeByProject(projectId: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE isCompleted = :isCompleted ORDER BY id DESC")
    fun observeByCompletion(isCompleted: Boolean): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dueDate BETWEEN :start AND :end ORDER BY dueDate, id")
    fun observeByDueDateRange(start: LocalDate, end: LocalDate): Flow<List<TaskEntity>>

    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity): Int

    @Query("""
        UPDATE tasks SET title = :title, description = :description,
            priority = :priority, dueDate = :dueDate, projectId = :projectId,
            reminder_enabled = :remindersEnabled, reminder_minuteOfDay = :minuteOfDay,
            reminder_offsetsMask = :offsetsMask
        WHERE id = :id
    """)
    suspend fun updateDetails(
        id: Long,
        title: String,
        description: String?,
        priority: TaskPriority,
        dueDate: LocalDate?,
        projectId: Long?,
        remindersEnabled: Boolean,
        minuteOfDay: Int,
        offsetsMask: Int
    ): Int

    @Query("UPDATE tasks SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun setCompleted(id: Long, isCompleted: Boolean): Int

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}
