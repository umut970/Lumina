package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "parsed_classes")
data class ParsedClassEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val projectId: Long,
    val name: String,
    val namespace: String,
    val modifiers: String,
    val parentClass: String?,
    val offset: String? // Some classes might have sizes or offsets
)
