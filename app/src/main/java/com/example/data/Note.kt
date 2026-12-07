package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val isHidden: Boolean = false,
    val notePassword: String = ""
) {
    val wordCount: Int
        get() {
            if (content.isBlank()) return 0
            return content.trim().split("\\s+".toRegex()).count { it.isNotEmpty() }
        }

    val charCount: Int
        get() = content.length

    val charCountNoSpaces: Int
        get() = content.count { !it.isWhitespace() }

    val readingTimeMinutes: Int
        get() {
            val words = wordCount
            return if (words == 0) 0 else ceil(words / 200.0).toInt().coerceAtLeast(1)
        }

    val formattedDate: String
        get() {
            val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            return sdf.format(Date(updatedAt))
        }

    val previewSnippet: String
        get() {
            if (notePassword.isNotBlank()) return "🔒 Catatan ini dilindungi password"
            if (content.isBlank()) return "Catatan kosong"
            val cleaned = content.trim().replace("\\s+".toRegex(), " ")
            return if (cleaned.length > 140) cleaned.take(140) + "…" else cleaned
        }
}
