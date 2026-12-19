package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val contentJson: String,
    val wordCount: Int,
    val charCount: Int,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "custom_fonts")
data class CustomFontEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val fileName: String,
    val filePath: String,
    val format: String,
    val sizeBytes: Long,
    val createdAt: Long
)
