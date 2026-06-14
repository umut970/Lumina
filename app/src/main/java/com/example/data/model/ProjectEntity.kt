package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val dumpFilePath: String?,
    val binaryFilePath: String?,
    val createdAt: Long = System.currentTimeMillis()
)
