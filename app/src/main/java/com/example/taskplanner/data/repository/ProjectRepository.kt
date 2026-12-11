package com.example.taskplanner.data.repository

import com.example.taskplanner.data.local.ProjectDao
import com.example.taskplanner.data.local.ProjectEntity

class ProjectRepository(private val projectDao: ProjectDao) {
    fun observeAll() = projectDao.observeAll()

    fun observeById(id: Long) = projectDao.observeById(id)

    suspend fun create(project: ProjectEntity) = projectDao.insert(project)

    suspend fun update(project: ProjectEntity) = projectDao.update(project)

    suspend fun delete(id: Long) = projectDao.deleteById(id)
}
