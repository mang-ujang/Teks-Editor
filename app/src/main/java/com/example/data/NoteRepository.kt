package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

enum class AppThemeMode {
    SYSTEM, LIGHT, DARK
}

class NoteRepository(private val context: Context, private val noteDao: NoteDao) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("text_editor_settings", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        AppThemeMode.entries.getOrElse(prefs.getInt("theme_mode", 0)) { AppThemeMode.SYSTEM }
    )
    val themeMode = _themeMode.asStateFlow()

    private val _fontSizeSp = MutableStateFlow(prefs.getFloat("font_size_sp", 16f))
    val fontSizeSp = _fontSizeSp.asStateFlow()

    private val _autoSaveEnabled = MutableStateFlow(prefs.getBoolean("auto_save", true))
    val autoSaveEnabled = _autoSaveEnabled.asStateFlow()

    private val _hiddenNotesPin = MutableStateFlow(
        prefs.getString("hidden_notes_pin", "123456").let { saved ->
            if (saved.isNullOrBlank() || saved == "1234") "123456" else saved
        }
    )
    val hiddenNotesPin = _hiddenNotesPin.asStateFlow()

    fun getActiveNotes(query: String = ""): Flow<List<Note>> {
        return if (query.isBlank()) {
            noteDao.getActiveNotesFlow()
        } else {
            noteDao.searchActiveNotesFlow(query.trim())
        }
    }

    fun getHiddenNotes(query: String = ""): Flow<List<Note>> {
        return if (query.isBlank()) {
            noteDao.getHiddenNotesFlow()
        } else {
            noteDao.searchHiddenNotesFlow(query.trim())
        }
    }

    fun getNoteByIdFlow(id: Long): Flow<Note?> = noteDao.getNoteByIdFlow(id)

    suspend fun getNoteById(id: Long): Note? = withContext(Dispatchers.IO) {
        noteDao.getNoteById(id)
    }

    suspend fun saveNote(note: Note): Long = withContext(Dispatchers.IO) {
        if (note.id == 0L) {
            noteDao.insert(note.copy(createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
        } else {
            noteDao.update(note.copy(updatedAt = System.currentTimeMillis()))
            note.id
        }
    }

    suspend fun deleteNote(note: Note) = withContext(Dispatchers.IO) {
        noteDao.delete(note)
    }

    suspend fun deleteNoteById(id: Long) = withContext(Dispatchers.IO) {
        noteDao.deleteById(id)
    }

    suspend fun setHidden(id: Long, isHidden: Boolean) = withContext(Dispatchers.IO) {
        noteDao.setHidden(id, isHidden)
    }

    suspend fun setPinned(id: Long, isPinned: Boolean) = withContext(Dispatchers.IO) {
        noteDao.setPinned(id, isPinned)
    }

    suspend fun renameNote(id: Long, newTitle: String) = withContext(Dispatchers.IO) {
        noteDao.updateTitle(id, newTitle)
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putInt("theme_mode", mode.ordinal).apply()
        _themeMode.value = mode
    }

    fun setFontSize(sizeSp: Float) {
        prefs.edit().putFloat("font_size_sp", sizeSp).apply()
        _fontSizeSp.value = sizeSp
    }

    fun setAutoSave(enabled: Boolean) {
        prefs.edit().putBoolean("auto_save", enabled).apply()
        _autoSaveEnabled.value = enabled
    }

    fun setHiddenNotesPin(pin: String) {
        if (pin.length == 6 && pin.all { it.isDigit() }) {
            prefs.edit().putString("hidden_notes_pin", pin).apply()
            _hiddenNotesPin.value = pin
        }
    }

    suspend fun exportNoteToFile(note: Note): File = withContext(Dispatchers.IO) {
        val safeTitle = note.title.ifBlank { "Untitled_Note" }.replace("[^a-zA-Z0-9_.-]".toRegex(), "_")
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "${safeTitle}_${note.id}.txt")
        file.writeText("${note.title}\n\n${note.content}")
        file
    }
}
