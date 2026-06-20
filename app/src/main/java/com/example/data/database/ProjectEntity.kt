package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // "python", "web", "typescript", "react", "react_ts", "react_native", "pwa"
    val applicationId: String,
    val versionCode: Int = 1,
    val versionName: String = "1.0.0",
    val keystoreAlias: String = "hyper_key",
    val keystorePass: String = "hyper123",
    val createdTime: Long = System.currentTimeMillis()
)

@Entity(tableName = "files")
data class FileEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val projectId: Int,
    val filePath: String, // Relative path from project root, e.g., "main.py", "src/App.tsx", "index.html"
    val fileName: String, // e.g., "main.py", "App.tsx", "index.html"
    val content: String,
    val isTabOpen: Boolean = false,
    val isCurrentTab: Boolean = false,
    val lastModified: Long = System.currentTimeMillis()
)
