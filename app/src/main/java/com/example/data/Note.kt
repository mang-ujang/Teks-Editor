package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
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
    val notePassword: String = "",
    val fileLanguage: String = "text",
    val folder: String = "",
    val tags: String = "",
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null,
    val wordGoal: Int = 0,
    val lastReadPage: Int = 0,
    val bookmarkedPages: String = ""
) {
    val languageEnum: FileLanguage
        get() {
            val saved = FileLanguage.fromId(fileLanguage)
            return if (saved != FileLanguage.TEXT) {
                saved
            } else {
                FileLanguage.detectFromFileNameOrContent(title, content)
            }
        }

    val tagList: List<String>
        get() = tags.split(",")
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
            .distinct()

    val bookmarkedPageSet: Set<Int>
        get() = bookmarkedPages.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it >= 0 }
            .toSet()

    val daysLeftInTrash: Int
        get() {
            val deletedTime = trashedAt ?: return 30
            val elapsedDays = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - deletedTime).toInt()
            return (30 - elapsedDays).coerceIn(0, 30)
        }

    val wordCount: Int
        get() {
            if (content.isBlank()) return 0
            return content.trim().split("\\s+".toRegex()).count { it.isNotEmpty() }
        }

    val lineCount: Int
        get() {
            if (content.isEmpty()) return 1
            return content.count { it == '\n' } + 1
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
            if (notePassword.isNotBlank()) return "Catatan ini dilindungi password"
            if (content.isBlank()) return "Catatan kosong"
            val cleaned = content.trim().replace("\\s+".toRegex(), " ")
            return if (cleaned.length > 140) cleaned.take(140) + "…" else cleaned
        }

    companion object {
        fun formatTags(tags: Collection<String>): String {
            return tags.map { it.trim().removePrefix("#") }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString(", ")
        }
    }
}
