package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Entity(
    tableName = "note_revisions",
    indices = [Index(value = ["noteId", "createdAt"])]
)
data class NoteRevision(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val noteId: Long,
    val title: String,
    val content: String,
    val label: String = "Otomatis",
    val createdAt: Long = System.currentTimeMillis()
) {
    val wordCount: Int
        get() = content.trim().takeIf { it.isNotEmpty() }?.split(Regex("\\s+"))?.size ?: 0

    val charCount: Int
        get() = content.length

    val previewSnippet: String
        get() = content
            .replace("\n", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(180)
            .ifBlank { "(Isi catatan kosong)" }

    val formattedDate: String
        get() = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(createdAt))
}
