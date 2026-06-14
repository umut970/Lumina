package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "parsed_methods")
data class ParsedMethodEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val classId: Long,
    val name: String,
    val returnType: String,
    val modifiers: String,
    val offset: String, // Hex string e.g., 0x1A2B3C
    val parameters: String // comma separated or serialized
)
