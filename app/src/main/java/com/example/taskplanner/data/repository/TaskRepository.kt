package com.example.taskplanner.data.repository

import com.example.taskplanner.data.local.TaskDao
import com.example.taskplanner.data.local.TaskEntity
import java.time.LocalDate

class TaskRepository(private val taskDao: TaskDao) {
    fun observeAll() = taskDao.observeAll()

    fun observeById(id: Long) = taskDao.observeById(id)

    fun observeByProject(projectId: Long) = taskDao.observeByProject(projectId)

    fun observePending() = taskDao.observeByCompletion(isCompleted = false)

    fun observeCompleted() = taskDao.observeByCompletion(isCompleted = true)

    fun observeByDueDateRange(start: LocalDate, end: LocalDate) =
        taskDao.observeByDueDateRange(start, end)

    suspend fun create(task: TaskEntity) = taskDao.insert(task)

    suspend fun update(task: TaskEntity) = taskDao.update(task)

    suspend fun updateDetails(id: Long, details: TaskEntity) =
        taskDao.updateDetails(
            id, details.title, details.description, details.priority, details.dueDate, details.projectId,
            details.reminders.enabled, details.reminders.minuteOfDay, details.reminders.offsetsMask
        )

    suspend fun setCompleted(id: Long, isCompleted: Boolean) =
        taskDao.setCompleted(id, isCompleted)

    suspend fun delete(id: Long) = taskDao.deleteById(id)
}
