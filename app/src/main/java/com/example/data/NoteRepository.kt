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
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class AppThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class ReaderTheme(
    val id: String,
    val displayName: String,
    val backgroundArgb: Long,
    val cardArgb: Long,
    val textArgb: Long,
    val accentArgb: Long
) {
    CREAM(
        id = "cream",
        displayName = "Kertas Hangat",
        backgroundArgb = 0xFFFCF9F2,
        cardArgb = 0xFFF7F2E7,
        textArgb = 0xFF2E2822,
        accentArgb = 0xFFB45309
    ),
    PAPER_LIGHT(
        id = "paper_light",
        displayName = "Putih Bersih",
        backgroundArgb = 0xFFF4F6F9,
        cardArgb = 0xFFFFFFFF,
        textArgb = 0xFF1E293B,
        accentArgb = 0xFF2563EB
    ),
    SEPIA(
        id = "sepia",
        displayName = "Sepia Klasik",
        backgroundArgb = 0xFFEFE4CE,
        cardArgb = 0xFFF6EDD9,
        textArgb = 0xFF3E2F1C,
        accentArgb = 0xFF9A3412
    ),
    SAGE(
        id = "sage",
        displayName = "Hijau Lembut",
        backgroundArgb = 0xFFE7EFE9,
        cardArgb = 0xFFF2F7F3,
        textArgb = 0xFF1D3124,
        accentArgb = 0xFF15803D
    ),
    NIGHT(
        id = "night",
        displayName = "Malam Gelap",
        backgroundArgb = 0xFF141821,
        cardArgb = 0xFF1D2330,
        textArgb = 0xFFE2E8F0,
        accentArgb = 0xFF60A5FA
    ),
    AMOLED(
        id = "amoled",
        displayName = "Hitam AMOLED",
        backgroundArgb = 0xFF000000,
        cardArgb = 0xFF0D0F12,
        textArgb = 0xFFD4D4D8,
        accentArgb = 0xFFA78BFA
    );

    companion object {
        fun fromId(id: String?): ReaderTheme {
            return entries.firstOrNull { it.id == id } ?: CREAM
        }
    }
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

    private val _customFolders = MutableStateFlow(loadCustomFolders())
    val customFolders = _customFolders.asStateFlow()

    private val _readerTheme = MutableStateFlow(
        ReaderTheme.fromId(prefs.getString("reader_theme", ReaderTheme.CREAM.id))
    )
    val readerTheme = _readerTheme.asStateFlow()

    private val _readerFontSizeSp = MutableStateFlow(
        prefs.getFloat("reader_font_size_sp", 18f).coerceIn(13f, 28f)
    )
    val readerFontSizeSp = _readerFontSizeSp.asStateFlow()

    private val _readerLineSpacing = MutableStateFlow(
        prefs.getFloat("reader_line_spacing", 1.72f).coerceIn(1.30f, 2.25f)
    )
    val readerLineSpacing = _readerLineSpacing.asStateFlow()

    private val _readerMarginDp = MutableStateFlow(
        prefs.getInt("reader_margin_dp", 24).coerceIn(12, 44)
    )
    val readerMarginDp = _readerMarginDp.asStateFlow()

    private fun loadCustomFolders(): List<String> {
        val saved = prefs.getStringSet("custom_folders", null)
        return (saved ?: setOf("Draf", "Buku", "Catatan"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .sortedBy { it.lowercase() }
    }

    private fun saveCustomFolders(folders: Collection<String>) {
        val cleaned = folders.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sortedBy { it.lowercase() }
        prefs.edit().putStringSet("custom_folders", cleaned.toSet()).apply()
        _customFolders.value = cleaned
    }

    fun addCustomFolder(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        saveCustomFolders(_customFolders.value + trimmed)
    }

    suspend fun renameFolder(oldName: String, newName: String) = withContext(Dispatchers.IO) {
        val trimmedNew = newName.trim()
        if (oldName.isBlank() || trimmedNew.isEmpty() || oldName == trimmedNew) return@withContext
        noteDao.renameFolder(oldName, trimmedNew)
        val updated = _customFolders.value.map { if (it.equals(oldName, ignoreCase = true)) trimmedNew else it } + trimmedNew
        saveCustomFolders(updated)
    }

    suspend fun deleteFolder(folderName: String) = withContext(Dispatchers.IO) {
        if (folderName.isBlank()) return@withContext
        noteDao.renameFolder(folderName, "")
        val updated = _customFolders.value.filterNot { it.equals(folderName, ignoreCase = true) }
        saveCustomFolders(updated)
    }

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

    fun getTrashedNotes(): Flow<List<Note>> = noteDao.getTrashedNotesFlow()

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
        val cleanedFolder = note.folder.trim()
        if (cleanedFolder.isNotEmpty() && cleanedFolder !in _customFolders.value) {
            addCustomFolder(cleanedFolder)
        }
        val normalized = note.copy(
            fileLanguage = detectedLang,
            folder = cleanedFolder,
            tags = Note.formatTags(note.tagList)
        )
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
        noteDao.deleteRevisionsForNote(note.id)
    }

    suspend fun deleteNoteById(id: Long) = withContext(Dispatchers.IO) {
        noteDao.deleteById(id)
        noteDao.deleteRevisionsForNote(id)
    }

    suspend fun deleteNotesPermanently(ids: List<Long>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        noteDao.deleteByIds(ids)
        noteDao.deleteRevisionsForNotes(ids)
    }

    suspend fun moveNotesToTrash(ids: List<Long>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        noteDao.moveToTrash(ids, System.currentTimeMillis())
    }

    suspend fun restoreNotesFromTrash(ids: List<Long>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        noteDao.restoreFromTrash(ids, System.currentTimeMillis())
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        noteDao.emptyTrash()
        noteDao.deleteOrphanedRevisions()
    }

    suspend fun purgeExpiredTrash(retentionDays: Long = 30L) = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(retentionDays)
        noteDao.purgeExpiredTrash(cutoff)
        noteDao.deleteOrphanedRevisions()
    }

    suspend fun moveNotesToFolder(ids: List<Long>, folder: String) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        val trimmed = folder.trim()
        if (trimmed.isNotEmpty()) {
            addCustomFolder(trimmed)
        }
        noteDao.updateFolderForIds(ids, trimmed)
    }

    suspend fun updateNoteFolderAndTags(id: Long, folder: String, tags: Collection<String>) = withContext(Dispatchers.IO) {
        val trimmedFolder = folder.trim()
        if (trimmedFolder.isNotEmpty()) {
            addCustomFolder(trimmedFolder)
        }
        noteDao.updateFolderAndTags(id, trimmedFolder, Note.formatTags(tags))
    }

    suspend fun addTagsToNotes(ids: List<Long>, tagsToAdd: Collection<String>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty() || tagsToAdd.isEmpty()) return@withContext
        val normalizedNew = tagsToAdd.map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() }
        if (normalizedNew.isEmpty()) return@withContext
        for (id in ids) {
            val existing = noteDao.getNoteById(id) ?: continue
            val merged = Note.formatTags(existing.tagList + normalizedNew)
            noteDao.updateTags(id, merged)
        }
    }

    suspend fun setHidden(id: Long, isHidden: Boolean) = withContext(Dispatchers.IO) {
        noteDao.setHidden(id, isHidden)
    }

    suspend fun setHiddenForNotes(ids: List<Long>, isHidden: Boolean) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        noteDao.setHiddenForIds(ids, isHidden)
    }

    suspend fun setPinned(id: Long, isPinned: Boolean) = withContext(Dispatchers.IO) {
        noteDao.setPinned(id, isPinned)
    }

    suspend fun setPinnedForNotes(ids: List<Long>, isPinned: Boolean) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        noteDao.setPinnedForIds(ids, isPinned)
    }

    suspend fun renameNote(id: Long, newTitle: String) = withContext(Dispatchers.IO) {
        noteDao.updateTitle(id, newTitle)
    }

    suspend fun updateWordGoal(id: Long, wordGoal: Int) = withContext(Dispatchers.IO) {
        noteDao.updateWordGoal(id, wordGoal.coerceAtLeast(0))
    }

    suspend fun updateLastReadPage(id: Long, pageIndex: Int) = withContext(Dispatchers.IO) {
        noteDao.updateLastReadPage(id, pageIndex.coerceAtLeast(0))
    }

    suspend fun updateBookmarkedPages(id: Long, pages: Set<Int>) = withContext(Dispatchers.IO) {
        val serialized = pages.filter { it >= 0 }.sorted().joinToString(",")
        noteDao.updateBookmarkedPages(id, serialized)
    }

    // ------------------- VERSION HISTORY / SNAPSHOTS -------------------

    fun getRevisionsForNote(noteId: Long): Flow<List<NoteRevision>> =
        noteDao.getRevisionsForNoteFlow(noteId)

    suspend fun saveNoteRevision(
        noteId: Long,
        title: String,
        content: String,
        label: String = "Otomatis",
        force: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        if (noteId <= 0L) return@withContext false
        val safeTitle = title.ifBlank { "Tanpa Judul" }
        val latest = noteDao.getLatestRevisionForNote(noteId)
        val now = System.currentTimeMillis()

        if (!force && latest != null) {
            if (latest.title == safeTitle && latest.content == content) {
                return@withContext false
            }
            val elapsedMs = now - latest.createdAt
            val charDelta = kotlin.math.abs(content.length - latest.content.length)
            // Avoid spamming snapshots on tiny keystrokes within 2 minutes
            if (elapsedMs < 120_000L && charDelta < 80) {
                return@withContext false
            }
        } else if (force && latest != null && latest.title == safeTitle && latest.content == content && label == "Sebelum Pemulihan") {
            return@withContext false
        }

        noteDao.insertRevision(
            NoteRevision(
                noteId = noteId,
                title = safeTitle,
                content = content,
                label = label.ifBlank { "Snapshot Manual" },
                createdAt = now
            )
        )
        noteDao.trimOldRevisions(noteId, keepCount = 30)
        true
    }

    suspend fun deleteRevision(revisionId: Long) = withContext(Dispatchers.IO) {
        noteDao.deleteRevisionById(revisionId)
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

    fun setReaderTheme(theme: ReaderTheme) {
        prefs.edit().putString("reader_theme", theme.id).apply()
        _readerTheme.value = theme
    }

    fun setReaderFontSizeSp(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(13f, 28f)
        prefs.edit().putFloat("reader_font_size_sp", clamped).apply()
        _readerFontSizeSp.value = clamped
    }

    fun setReaderLineSpacing(multiplier: Float) {
        val clamped = multiplier.coerceIn(1.30f, 2.25f)
        prefs.edit().putFloat("reader_line_spacing", clamped).apply()
        _readerLineSpacing.value = clamped
    }

    fun setReaderMarginDp(marginDp: Int) {
        val clamped = marginDp.coerceIn(12, 44)
        prefs.edit().putInt("reader_margin_dp", clamped).apply()
        _readerMarginDp.value = clamped
    }

    fun resetReaderAppearance() {
        setReaderTheme(ReaderTheme.CREAM)
        setReaderFontSizeSp(18f)
        setReaderLineSpacing(1.72f)
        setReaderMarginDp(24)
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
        val zipFile = File(getBackupsDirectory(), "TeksEditor_Backup_$timestamp.zip")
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
        val allNotes = noteDao.getAllNotesList().filterNot { it.isTrashed }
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
                    put("folder", note.folder)
                    put("tags", note.tags)
                    put("wordGoal", note.wordGoal)
                    put("lastReadPage", note.lastReadPage)
                    put("bookmarkedPages", note.bookmarkedPages)
                    put("entryPath", entryPath)
                }
                manifestArray.put(metaObj)
            }

            val rootManifest = JSONObject().apply {
                put("app", "Teks Editor")
                put("version", 4)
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
                val folder = obj.optString("folder", "").trim()
                val tags = obj.optString("tags", "")
                val wordGoal = obj.optInt("wordGoal", 0)
                val lastReadPage = obj.optInt("lastReadPage", 0)
                val bookmarkedPages = obj.optString("bookmarkedPages", "")

                if (folder.isNotEmpty()) {
                    addCustomFolder(folder)
                }

                val duplicate = existingNotes.firstOrNull {
                    it.title == title && it.content == content && it.isHidden == isHidden && !it.isTrashed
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
                            fileLanguage = fileLanguage,
                            folder = folder,
                            tags = tags,
                            wordGoal = wordGoal,
                            lastReadPage = lastReadPage,
                            bookmarkedPages = bookmarkedPages
                        )
                    )
                    restoredCount++
                }
            }
        } else {
            for ((entryName, content) in rawFiles) {
                val cleanTitle = entryName.substringAfterLast("/")
                val isHidden = entryName.startsWith("hidden/")
                val detectedLang = FileLanguage.detectFromFileNameOrContent(cleanTitle, content)
                val duplicate = existingNotes.firstOrNull {
                    it.title == cleanTitle && it.content == content && !it.isTrashed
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

    suspend fun importExternalFileFromUri(uri: Uri, targetFolder: String = ""): Note? = withContext(Dispatchers.IO) {
        val fileName = resolveDisplayName(uri) ?: "Imported_File.txt"
        val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
        val content = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val language = FileLanguage.detectFromFileNameOrContent(fileName, content)
        val note = Note(
            title = fileName,
            content = content,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            fileLanguage = language.id,
            folder = targetFolder.trim()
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
