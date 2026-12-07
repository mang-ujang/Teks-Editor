package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class AppThemeMode {
    SYSTEM, LIGHT, DARK
}

data class BackupArchiveInfo(
    val file: File,
    val name: String,
    val sizeBytes: Long,
    val createdAt: Long
) {
    val formattedDate: String
        get() = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault()).format(Date(createdAt))

    val formattedSize: String
        get() {
            return if (sizeBytes < 1024) {
                "$sizeBytes B"
            } else if (sizeBytes < 1024 * 1024) {
                String.format(Locale.US, "%.1f KB", sizeBytes / 1024.0)
            } else {
                String.format(Locale.US, "%.2f MB", sizeBytes / (1024.0 * 1024.0))
            }
        }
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

    private val _showLineNumbers = MutableStateFlow(prefs.getBoolean("show_line_numbers", true))
    val showLineNumbers = _showLineNumbers.asStateFlow()

    private val _syntaxHighlightEnabled = MutableStateFlow(prefs.getBoolean("syntax_highlight", true))
    val syntaxHighlightEnabled = _syntaxHighlightEnabled.asStateFlow()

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

    fun getAllNotesFlow(): Flow<List<Note>> = noteDao.getAllNotesFlow()

    fun searchAllNotesFlow(query: String): Flow<List<Note>> {
        return if (query.isBlank()) {
            noteDao.getAllNotesFlow()
        } else {
            noteDao.searchAllNotesFlow(query.trim())
        }
    }

    fun getNoteByIdFlow(id: Long): Flow<Note?> = noteDao.getNoteByIdFlow(id)

    suspend fun getNoteById(id: Long): Note? = withContext(Dispatchers.IO) {
        noteDao.getNoteById(id)
    }

    suspend fun getAllNotesList(): List<Note> = withContext(Dispatchers.IO) {
        noteDao.getAllNotesList()
    }

    suspend fun saveNote(note: Note): Long = withContext(Dispatchers.IO) {
        val detectedLang = if (note.fileLanguage.isBlank() || note.fileLanguage == "text") {
            FileLanguage.detectFromFileNameOrContent(note.title, note.content).id
        } else {
            note.fileLanguage
        }
        val normalized = note.copy(fileLanguage = detectedLang)
        if (normalized.id == 0L) {
            noteDao.insert(
                normalized.copy(
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            noteDao.update(normalized.copy(updatedAt = System.currentTimeMillis()))
            normalized.id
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

    fun setShowLineNumbers(enabled: Boolean) {
        prefs.edit().putBoolean("show_line_numbers", enabled).apply()
        _showLineNumbers.value = enabled
    }

    fun setSyntaxHighlightEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("syntax_highlight", enabled).apply()
        _syntaxHighlightEnabled.value = enabled
    }

    fun setHiddenNotesPin(pin: String) {
        if (pin.length == 6 && pin.all { it.isDigit() }) {
            prefs.edit().putString("hidden_notes_pin", pin).apply()
            _hiddenNotesPin.value = pin
        }
    }

    suspend fun exportNoteToFile(note: Note): File = withContext(Dispatchers.IO) {
        val lang = note.languageEnum
        val ext = lang.defaultExtension
        val rawTitle = note.title.ifBlank { "Untitled_Note" }
        val baseTitle = if (rawTitle.contains(".")) {
            rawTitle.replace("[^a-zA-Z0-9_.-]".toRegex(), "_")
        } else {
            "${rawTitle.replace("[^a-zA-Z0-9_.-]".toRegex(), "_")}.$ext"
        }
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, baseTitle)
        file.writeText(note.content)
        file
    }

    // ------------------- LOCAL BACKUP ARCHIVE (.ZIP) -------------------

    private fun getBackupsDirectory(): File {
        return File(context.filesDir, "backups").apply { mkdirs() }
    }

    suspend fun listLocalBackupArchives(): List<BackupArchiveInfo> = withContext(Dispatchers.IO) {
        val dir = getBackupsDirectory()
        val files = dir.listFiles { f -> f.isFile && (f.name.endsWith(".zip", true) || f.name.endsWith(".rar", true)) }
            ?: emptyArray()
        files.map { file ->
            BackupArchiveInfo(
                file = file,
                name = file.name,
                sizeBytes = file.length(),
                createdAt = file.lastModified()
            )
        }.sortedByDescending { it.createdAt }
    }

    suspend fun createLocalBackupZip(): BackupArchiveInfo = withContext(Dispatchers.IO) {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val zipFile = File(getBackupsDirectory(), "TextEditor_Backup_$timestamp.zip")
        FileOutputStream(zipFile).use { fos ->
            writeBackupZipToStream(fos)
        }
        BackupArchiveInfo(
            file = zipFile,
            name = zipFile.name,
            sizeBytes = zipFile.length(),
            createdAt = zipFile.lastModified()
        )
    }

    suspend fun exportBackupZipToUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val outputStream = context.contentResolver.openOutputStream(uri) ?: return@withContext false
        outputStream.use { os ->
            writeBackupZipToStream(os)
        }
        true
    }

    suspend fun copyLocalBackupToUri(backupFile: File, targetUri: Uri): Boolean = withContext(Dispatchers.IO) {
        if (!backupFile.exists()) return@withContext false
        val outputStream = context.contentResolver.openOutputStream(targetUri) ?: return@withContext false
        outputStream.use { os ->
            FileInputStream(backupFile).use { fis ->
                fis.copyTo(os)
            }
        }
        true
    }

    suspend fun deleteLocalBackup(backupFile: File): Boolean = withContext(Dispatchers.IO) {
        if (backupFile.exists()) backupFile.delete() else false
    }

    private suspend fun writeBackupZipToStream(outputStream: OutputStream) {
        val allNotes = noteDao.getAllNotesList()
        val manifestArray = JSONArray()

        ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
            val usedNames = mutableSetOf<String>()

            for (note in allNotes) {
                val lang = note.languageEnum
                val ext = lang.defaultExtension
                val rawTitle = note.title.ifBlank { "note_${note.id}" }
                val cleanBase = rawTitle.replace("[^a-zA-Z0-9_.-]".toRegex(), "_")
                var candidateName = if (cleanBase.contains(".")) cleanBase else "$cleanBase.$ext"
                if (candidateName in usedNames) {
                    candidateName = "${note.id}_$candidateName"
                }
                usedNames.add(candidateName)

                val folderPrefix = if (note.isHidden) "hidden/" else "notes/"
                val entryPath = "$folderPrefix$candidateName"

                val entry = ZipEntry(entryPath)
                entry.time = note.updatedAt
                zos.putNextEntry(entry)
                zos.write(note.content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                val metaObj = JSONObject().apply {
                    put("id", note.id)
                    put("title", note.title)
                    put("content", note.content)
                    put("createdAt", note.createdAt)
                    put("updatedAt", note.updatedAt)
                    put("isPinned", note.isPinned)
                    put("isHidden", note.isHidden)
                    put("notePassword", note.notePassword)
                    put("fileLanguage", note.fileLanguage)
                    put("entryPath", entryPath)
                }
                manifestArray.put(metaObj)
            }

            val rootManifest = JSONObject().apply {
                put("app", "Text Editor")
                put("version", 2)
                put("exportedAt", System.currentTimeMillis())
                put("noteCount", allNotes.size)
                put("notes", manifestArray)
            }

            val manifestEntry = ZipEntry("backup_metadata.json")
            zos.putNextEntry(manifestEntry)
            zos.write(rootManifest.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
    }

    suspend fun restoreFromBackupFile(file: File): Int = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext 0
        FileInputStream(file).use { fis ->
            restoreFromZipStream(fis)
        }
    }

    suspend fun restoreFromBackupUri(uri: Uri): Int = withContext(Dispatchers.IO) {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext 0
        inputStream.use { ins ->
            restoreFromZipStream(ins)
        }
    }

    private suspend fun restoreFromZipStream(inputStream: InputStream): Int {
        var manifestJsonString: String? = null
        val rawFiles = mutableListOf<Pair<String, String>>()

        ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = entry.name
                    val bytes = readCurrentEntryBytes(zis)
                    val text = bytes.toString(Charsets.UTF_8)
                    if (name == "backup_metadata.json" || name.endsWith("/backup_metadata.json")) {
                        manifestJsonString = text
                    } else {
                        rawFiles.add(name to text)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val existingNotes = noteDao.getAllNotesList()
        var restoredCount = 0

        if (!manifestJsonString.isNullOrBlank()) {
            val root = JSONObject(manifestJsonString!!)
            val notesArray = root.optJSONArray("notes") ?: JSONArray()
            for (i in 0 until notesArray.length()) {
                val obj = notesArray.getJSONObject(i)
                val title = obj.optString("title", "Catatan Pulihan")
                val content = obj.optString("content", "")
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                val updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                val isPinned = obj.optBoolean("isPinned", false)
                val isHidden = obj.optBoolean("isHidden", false)
                val notePassword = obj.optString("notePassword", "")
                val fileLanguage = obj.optString(
                    "fileLanguage",
                    FileLanguage.detectFromFileNameOrContent(title, content).id
                )

                val duplicate = existingNotes.firstOrNull {
                    it.title == title && it.content == content && it.isHidden == isHidden
                }
                if (duplicate == null) {
                    noteDao.insert(
                        Note(
                            title = title,
                            content = content,
                            createdAt = createdAt,
                            updatedAt = updatedAt,
                            isPinned = isPinned,
                            isHidden = isHidden,
                            notePassword = notePassword,
                            fileLanguage = fileLanguage
                        )
                    )
                    restoredCount++
                }
            }
        } else {
            // Fallback: ZIP archive without backup_metadata.json (e.g., standard zip of source code or text files)
            for ((entryName, content) in rawFiles) {
                val cleanTitle = entryName.substringAfterLast("/")
                val isHidden = entryName.startsWith("hidden/")
                val detectedLang = FileLanguage.detectFromFileNameOrContent(cleanTitle, content)
                val duplicate = existingNotes.firstOrNull {
                    it.title == cleanTitle && it.content == content
                }
                if (duplicate == null) {
                    noteDao.insert(
                        Note(
                            title = cleanTitle.ifBlank { "Imported_File.txt" },
                            content = content,
                            createdAt = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis(),
                            isHidden = isHidden,
                            fileLanguage = detectedLang.id
                        )
                    )
                    restoredCount++
                }
            }
        }

        return restoredCount
    }

    private fun readCurrentEntryBytes(zis: ZipInputStream): ByteArray {
        val buffer = ByteArrayOutputStream()
        val data = ByteArray(4096)
        var count: Int
        while (zis.read(data).also { count = it } != -1) {
            buffer.write(data, 0, count)
        }
        return buffer.toByteArray()
    }

    // ------------------- IMPORT / OPEN EXTERNAL CODE & CONFIG FILES -------------------

    suspend fun importExternalFileFromUri(uri: Uri): Note? = withContext(Dispatchers.IO) {
        val fileName = resolveDisplayName(uri) ?: "Imported_File.txt"
        val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
        val content = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val language = FileLanguage.detectFromFileNameOrContent(fileName, content)
        val note = Note(
            title = fileName,
            content = content,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            fileLanguage = language.id
        )
        val newId = noteDao.insert(note)
        noteDao.getNoteById(newId)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        var displayName: String? = null
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1 && cursor.moveToFirst()) {
                displayName = cursor.getString(nameIndex)
            }
        }
        if (displayName.isNullOrBlank()) {
            displayName = uri.lastPathSegment?.substringAfterLast("/")
        }
        return displayName
    }
}
