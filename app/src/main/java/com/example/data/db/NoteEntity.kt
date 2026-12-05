package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notes",
    indices = [Index(value = ["noteUuid"], unique = true)]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val noteUuid: String,
    val title: String,
    val content: String,
    val category: String = DEFAULT_NOTE_CATEGORY,
    val tagsCsv: String = "",
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun parsedTags(): List<String> =
        tagsCsv.split(",")
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

    companion object {
        const val DEFAULT_NOTE_CATEGORY = "Genel Notlar"
    }
}
