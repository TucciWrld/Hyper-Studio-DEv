package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY createdTime DESC")
    fun getAllProjectsFlow(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectById(id: Int): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)

    // --- Files ---
    @Query("SELECT * FROM files WHERE projectId = :projectId ORDER BY filePath ASC")
    fun getFilesByProjectFlow(projectId: Int): Flow<List<FileEntity>>

    @Query("SELECT * FROM files WHERE projectId = :projectId ORDER BY filePath ASC")
    suspend fun getFilesByProject(projectId: Int): List<FileEntity>

    @Query("SELECT * FROM files WHERE id = :id")
    suspend fun getFileById(id: Int): FileEntity?

    @Query("SELECT * FROM files WHERE projectId = :projectId AND filePath = :filePath")
    suspend fun getFileByPath(projectId: Int, filePath: String): FileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: FileEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFiles(files: List<FileEntity>)

    @Update
    suspend fun updateFile(file: FileEntity)

    @Delete
    suspend fun deleteFile(file: FileEntity)

    @Query("DELETE FROM files WHERE projectId = :projectId")
    suspend fun deleteFilesByProject(projectId: Int)

    // Helper to control active tabs
    @Query("UPDATE files SET isCurrentTab = 0 WHERE projectId = :projectId")
    suspend fun clearCurrentTab(projectId: Int)

    @Query("SELECT * FROM files WHERE projectId = :projectId AND isTabOpen = 1")
    fun getOpenTabsFlow(projectId: Int): Flow<List<FileEntity>>
}
