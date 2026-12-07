package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppThemeMode
import com.example.data.BackupArchiveInfo
import com.example.data.FileLanguage
import com.example.data.Note
import com.example.data.NoteRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NoteListTab {
    ALL, HIDDEN
}

enum class SortOrder {
    DATE_MODIFIED_DESC,
    DATE_CREATED_DESC,
    TITLE_ASC
}

enum class SaveStatus {
    SAVED, UNSAVED, SAVING
}

data class GlobalSearchMatch(
    val note: Note,
    val titleMatchCount: Int,
    val contentMatchCount: Int,
    val totalMatches: Int,
    val matchLineNumber: Int,
    val matchedSnippet: String
)

class NoteViewModel(
    private val repository: NoteRepository
) : ViewModel() {

    val themeMode: StateFlow<AppThemeMode> = repository.themeMode
    val fontSizeSp: StateFlow<Float> = repository.fontSizeSp
    val autoSaveEnabled: StateFlow<Boolean> = repository.autoSaveEnabled
    val showLineNumbers: StateFlow<Boolean> = repository.showLineNumbers
    val syntaxHighlightEnabled: StateFlow<Boolean> = repository.syntaxHighlightEnabled
    val hiddenNotesPin: StateFlow<String> = repository.hiddenNotesPin

    // List screen states
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedTab = MutableStateFlow(NoteListTab.ALL)
    val selectedTab = _selectedTab.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.DATE_MODIFIED_DESC)
    val sortOrder = _sortOrder.asStateFlow()

    private val _isPinUnlocked = MutableStateFlow(false)
    val isPinUnlocked = _isPinUnlocked.asStateFlow()

    // Global Search (across ALL notes including hidden notes)
    val isGlobalSearchDialogOpen = MutableStateFlow(false)
    private val _globalSearchQuery = MutableStateFlow("")
    val globalSearchQuery = _globalSearchQuery.asStateFlow()

    // Backup & Restore Dialog state
    val isBackupDialogOpen = MutableStateFlow(false)
    private val _localBackups = MutableStateFlow<List<BackupArchiveInfo>>(emptyList())
    val localBackups = _localBackups.asStateFlow()
    private val _backupStatusMessage = MutableStateFlow<String?>(null)
    val backupStatusMessage = _backupStatusMessage.asStateFlow()

    // Dialog states
    val deleteNoteTarget = MutableStateFlow<Note?>(null)
    val renameNoteTarget = MutableStateFlow<Note?>(null)
    val passwordVerifyTarget = MutableStateFlow<Note?>(null)
    val setPasswordTarget = MutableStateFlow<Note?>(null)
    val isSettingsDialogOpen = MutableStateFlow(false)
    val isPinUnlockDialogOpen = MutableStateFlow(false)
    val isNewFileTemplateDialogOpen = MutableStateFlow(false)

    // Pending search highlight when opening a note from Global Search
    private var pendingHighlightQuery: String? = null

    // Standard Note list stream
    val notesList: StateFlow<List<Note>> = combine(
        _searchQuery,
        _selectedTab,
        _sortOrder
    ) { query, tab, sort ->
        Triple(query, tab, sort)
    }.combine(
        combine(
            repository.getActiveNotes(),
            repository.getHiddenNotes()
        ) { active, hidden -> Pair(active, hidden) }
    ) { (query, tab, sort), (activeNotes, hiddenNotes) ->
        val sourceNotes = if (tab == NoteListTab.ALL) activeNotes else hiddenNotes
        val filtered = if (query.isBlank()) {
            sourceNotes
        } else {
            sourceNotes.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.content.contains(query, ignoreCase = true)
            }
        }

        when (sort) {
            SortOrder.DATE_MODIFIED_DESC -> filtered.sortedWith(
                compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt }
            )
            SortOrder.DATE_CREATED_DESC -> filtered.sortedWith(
                compareByDescending<Note> { it.isPinned }.thenByDescending { it.createdAt }
            )
            SortOrder.TITLE_ASC -> filtered.sortedWith(
                compareByDescending<Note> { it.isPinned }.thenBy { it.title.lowercase() }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Global Search Results stream (searches ALL notes, active + hidden, displaying title & context snippet)
    val globalSearchResults: StateFlow<List<GlobalSearchMatch>> = combine(
        _globalSearchQuery,
        repository.getAllNotesFlow()
    ) { query, allNotes ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            emptyList()
        } else {
            allNotes.mapNotNull { note ->
                val titleCount = countOccurrences(note.title, trimmed)
                val contentCount = countOccurrences(note.content, trimmed)
                val total = titleCount + contentCount
                if (total == 0) {
                    null
                } else {
                    val (lineNum, snippet) = buildMatchSnippet(note, trimmed)
                    GlobalSearchMatch(
                        note = note,
                        titleMatchCount = titleCount,
                        contentMatchCount = contentCount,
                        totalMatches = total,
                        matchLineNumber = lineNum,
                        matchedSnippet = snippet
                    )
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun countOccurrences(source: String, target: String): Int {
        if (source.isEmpty() || target.isEmpty()) return 0
        var count = 0
        var idx = 0
        while (idx < source.length) {
            val found = source.indexOf(target, idx, ignoreCase = true)
            if (found == -1) break
            count++
            idx = found + target.length
        }
        return count
    }

    private fun buildMatchSnippet(note: Note, query: String): Pair<Int, String> {
        if (note.notePassword.isNotBlank()) {
            return 1 to "🔒 Catatan dilindungi password (ditemukan kecocokan teks)"
        }
        val content = note.content
        val firstIdx = content.indexOf(query, ignoreCase = true)
        if (firstIdx == -1) {
            return 1 to note.previewSnippet
        }
        val lineNum = content.substring(0, firstIdx).count { it == '\n' } + 1
        val start = (firstIdx - 40).coerceAtLeast(0)
        val end = (firstIdx + query.length + 60).coerceAtMost(content.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < content.length) "…" else ""
        val rawSnippet = content.substring(start, end).replace("\n", " ")
        return lineNum to "$prefix$rawSnippet$suffix"
    }

    // Active editor states
    private val _currentNoteId = MutableStateFlow<Long?>(null)
    val currentNoteId = _currentNoteId.asStateFlow()

    private val _editorTitle = MutableStateFlow("")
    val editorTitle = _editorTitle.asStateFlow()

    private val _editorContent = MutableStateFlow(TextFieldValue(""))
    val editorContent = _editorContent.asStateFlow()

    private val _editorLanguage = MutableStateFlow(FileLanguage.TEXT)
    val editorLanguage = _editorLanguage.asStateFlow()

    private val _isCurrentNoteHidden = MutableStateFlow(false)
    val isCurrentNoteHidden = _isCurrentNoteHidden.asStateFlow()

    private val _isCurrentNotePinned = MutableStateFlow(false)
    val isCurrentNotePinned = _isCurrentNotePinned.asStateFlow()

    private val _currentNotePassword = MutableStateFlow("")
    val currentNotePassword = _currentNotePassword.asStateFlow()

    private val _saveStatus = MutableStateFlow(SaveStatus.SAVED)
    val saveStatus = _saveStatus.asStateFlow()

    private val _lastAutoSaveTimeText = MutableStateFlow("")
    val lastAutoSaveTimeText = _lastAutoSaveTimeText.asStateFlow()

    val isMarkdownPreviewMode = MutableStateFlow(false)

    // Undo / Redo history
    private val undoStack = mutableListOf<TextFieldValue>()
    private val redoStack = mutableListOf<TextFieldValue>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo = _canRedo.asStateFlow()

    // Find and Replace
    val isFindReplaceVisible = MutableStateFlow(false)
    val findQuery = MutableStateFlow("")
    val replaceQuery = MutableStateFlow("")
    val currentMatchIndex = MutableStateFlow(0)
    val matches = MutableStateFlow<List<IntRange>>(emptyList())

    // Fullscreen and Reader mode
    val isFullScreen = MutableStateFlow(false)
    val isReaderMode = MutableStateFlow(false)
    val readerCurrentPage = MutableStateFlow(0)
    val isStatsDialogOpen = MutableStateFlow(false)

    private var autoSaveDebounceJob: Job? = null

    fun onSearchQueryChange(query: String) {
        if (query.length == 6 && query == hiddenNotesPin.value) {
            _searchQuery.value = ""
            _isPinUnlocked.value = true
            _selectedTab.value = NoteListTab.HIDDEN
        } else {
            _searchQuery.value = query
        }
    }

    fun onGlobalSearchQueryChange(query: String) {
        _globalSearchQuery.value = query
    }

    fun onSwipeDownRevealHidden() {
        if (!_isPinUnlocked.value) {
            isPinUnlockDialogOpen.value = true
        } else {
            _selectedTab.value = NoteListTab.HIDDEN
        }
    }

    fun onTabChange(tab: NoteListTab) {
        if (tab == NoteListTab.HIDDEN && !_isPinUnlocked.value) {
            isPinUnlockDialogOpen.value = true
        } else {
            _selectedTab.value = tab
        }
    }

    fun unlockPin(pin: String): Boolean {
        return if (pin == hiddenNotesPin.value) {
            _isPinUnlocked.value = true
            _selectedTab.value = NoteListTab.HIDDEN
            true
        } else {
            false
        }
    }

    fun lockHiddenNotes() {
        _isPinUnlocked.value = false
        _selectedTab.value = NoteListTab.ALL
    }

    fun onSortOrderChange(order: SortOrder) {
        _sortOrder.value = order
    }

    fun createNewNote(
        language: FileLanguage = FileLanguage.TEXT,
        initialTitle: String? = null,
        initialContent: String? = null,
        onReady: () -> Unit
    ) {
        viewModelScope.launch {
            val defaultTitle = initialTitle ?: when (language) {
                FileLanguage.TEXT -> "Catatan Baru"
                FileLanguage.MARKDOWN -> "README.md"
                FileLanguage.HTML -> "index.html"
                FileLanguage.CSS -> "styles.css"
                FileLanguage.JAVASCRIPT -> "script.js"
                FileLanguage.PYTHON -> "main.py"
                FileLanguage.KOTLIN -> "Main.kt"
                FileLanguage.JSON -> "config.json"
                FileLanguage.XML -> "config.xml"
                FileLanguage.YAML -> "config.yaml"
                FileLanguage.SQL -> "query.sql"
            }
            val starterContent = initialContent ?: getStarterTemplate(language)
            val newNote = Note(
                title = defaultTitle,
                content = starterContent,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                fileLanguage = language.id
            )
            val newId = repository.saveNote(newNote)
            loadNote(newId)
            onReady()
        }
    }

    private fun getStarterTemplate(language: FileLanguage): String {
        return when (language) {
            FileLanguage.TEXT -> ""
            FileLanguage.MARKDOWN -> "# Judul Dokumen\n\nDeskripsi singkat proyek atau catatan Anda.\n\n## Fitur\n- Item pertama\n- Item kedua\n\n```kotlin\nfun main() {\n    println(\"Hello Markdown!\")\n}\n```\n"
            FileLanguage.HTML -> "<!DOCTYPE html>\n<html lang=\"id\">\n<head>\n  <meta charset=\"UTF-8\">\n  <title>Halaman Web</title>\n</head>\n<body>\n  <h1>Halo Dunia!</h1>\n  <p>Edit kode HTML di sini.</p>\n</body>\n</html>\n"
            FileLanguage.CSS -> "/* Stylesheet Utama */\nbody {\n  font-family: sans-serif;\n  background-color: #f8fafc;\n  color: #0f172a;\n  margin: 0;\n  padding: 24px;\n}\n"
            FileLanguage.JAVASCRIPT -> "// JavaScript Module\nfunction greetUser(name) {\n  const message = `Halo, \${name}!`;\n  console.log(message);\n  return message;\n}\n\ngreetUser(\"Developer\");\n"
            FileLanguage.PYTHON -> "# Python Script\ndef main():\n    items = [\"HTML\", \"CSS\", \"JS\", \"Python\"]\n    for idx, item in enumerate(items, start=1):\n        print(f\"{idx}. Bahasa: {item}\")\n\nif __name__ == \"__main__\":\n    main()\n"
            FileLanguage.KOTLIN -> "package com.example\n\nfun main() {\n    val languages = listOf(\"Kotlin\", \"Python\", \"JavaScript\")\n    languages.forEach { lang ->\n        println(\"Coding in \$lang\")\n    }\n}\n"
            FileLanguage.JSON -> "{\n  \"appName\": \"Text Editor\",\n  \"version\": \"2.0.0\",\n  \"offlineFirst\": true,\n  \"supportedFormats\": [\n    \"HTML\",\n    \"CSS\",\n    \"JavaScript\",\n    \"Python\",\n    \"JSON\",\n    \"XML\",\n    \"YAML\",\n    \"Markdown\"\n  ]\n}\n"
            FileLanguage.XML -> "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<configuration>\n  <app name=\"TextEditor\" version=\"2.0\" />\n  <features>\n    <feature enabled=\"true\">SyntaxHighlighting</feature>\n    <feature enabled=\"true\">LineNumbering</feature>\n  </features>\n</configuration>\n"
            FileLanguage.YAML -> "# Konfigurasi YAML\napp:\n  name: Text Editor\n  version: 2.0\n  offline_first: true\neditor:\n  line_numbers: true\n  syntax_highlighting: true\n  auto_save: true\n"
            FileLanguage.SQL -> "-- Query SQL\nSELECT id, title, fileLanguage, updatedAt\nFROM notes\nWHERE isHidden = 0\nORDER BY updatedAt DESC;\n"
        }
    }

    fun openNote(note: Note, highlightQuery: String? = null, onReady: () -> Unit) {
        pendingHighlightQuery = highlightQuery
        loadNote(note.id)
        onReady()
    }

    fun verifyNotePassword(note: Note, enteredPassword: String): Boolean {
        return if (enteredPassword == note.notePassword) {
            passwordVerifyTarget.value = null
            loadNote(note.id)
            true
        } else {
            false
        }
    }

    fun setNotePassword(note: Note, password: String) {
        viewModelScope.launch {
            val updated = note.copy(notePassword = password, updatedAt = System.currentTimeMillis())
            repository.saveNote(updated)
            if (_currentNoteId.value == note.id) {
                _currentNotePassword.value = password
            }
            setPasswordTarget.value = null
        }
    }

    fun removeNotePassword(note: Note) {
        viewModelScope.launch {
            val updated = note.copy(notePassword = "", updatedAt = System.currentTimeMillis())
            repository.saveNote(updated)
            if (_currentNoteId.value == note.id) {
                _currentNotePassword.value = ""
            }
            setPasswordTarget.value = null
        }
    }

    private fun loadNote(id: Long) {
        viewModelScope.launch {
            val note = repository.getNoteById(id) ?: return@launch
            _currentNoteId.value = note.id
            _editorTitle.value = note.title
            _editorContent.value = TextFieldValue(note.content, selection = TextRange(note.content.length))
            _editorLanguage.value = note.languageEnum
            _isCurrentNoteHidden.value = note.isHidden
            _isCurrentNotePinned.value = note.isPinned
            _currentNotePassword.value = note.notePassword
            _saveStatus.value = SaveStatus.SAVED
            _lastAutoSaveTimeText.value = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(note.updatedAt))
            isMarkdownPreviewMode.value = false

            undoStack.clear()
            redoStack.clear()
            _canUndo.value = false
            _canRedo.value = false

            val queryToHighlight = pendingHighlightQuery
            pendingHighlightQuery = null
            if (!queryToHighlight.isNullOrBlank()) {
                isFindReplaceVisible.value = true
                findQuery.value = queryToHighlight
                replaceQuery.value = ""
                calculateMatches(queryToHighlight, note.content)
            } else {
                isFindReplaceVisible.value = false
                findQuery.value = ""
                replaceQuery.value = ""
                matches.value = emptyList()
                currentMatchIndex.value = 0
            }

            isFullScreen.value = false
            isReaderMode.value = false
            readerCurrentPage.value = 0
        }
    }

    fun onTitleChange(newTitle: String) {
        _editorTitle.value = newTitle
        // Auto-detect language if user renames extension (e.g., index.html, config.json, README.md)
        val detected = FileLanguage.detectFromFileNameOrContent(newTitle, _editorContent.value.text)
        if (detected != FileLanguage.TEXT) {
            _editorLanguage.value = detected
        }
        _saveStatus.value = SaveStatus.UNSAVED
        scheduleDebounceAutoSave()
    }

    fun onLanguageChange(language: FileLanguage) {
        _editorLanguage.value = language
        _saveStatus.value = SaveStatus.UNSAVED
        scheduleDebounceAutoSave()
    }

    fun onContentChange(newValue: TextFieldValue) {
        val oldValue = _editorContent.value
        if (oldValue.text != newValue.text) {
            if (undoStack.size > 50) undoStack.removeAt(0)
            undoStack.add(oldValue)
            redoStack.clear()
            _canUndo.value = true
            _canRedo.value = false
            _saveStatus.value = SaveStatus.UNSAVED
            scheduleDebounceAutoSave()
        }
        _editorContent.value = newValue
        if (isFindReplaceVisible.value && findQuery.value.isNotEmpty()) {
            calculateMatches(findQuery.value, newValue.text)
        }
    }

    fun insertCodeSnippet(snippet: String) {
        val current = _editorContent.value
        val start = current.selection.min.coerceIn(0, current.text.length)
        val end = current.selection.max.coerceIn(0, current.text.length)
        val newText = current.text.substring(0, start) + snippet + current.text.substring(end)
        val newCursor = start + snippet.length
        onContentChange(TextFieldValue(newText, TextRange(newCursor)))
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            val prev = undoStack.removeAt(undoStack.lastIndex)
            redoStack.add(_editorContent.value)
            _editorContent.value = prev
            _canUndo.value = undoStack.isNotEmpty()
            _canRedo.value = true
            _saveStatus.value = SaveStatus.UNSAVED
            scheduleDebounceAutoSave()
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            val next = redoStack.removeAt(redoStack.lastIndex)
            undoStack.add(_editorContent.value)
            _editorContent.value = next
            _canUndo.value = true
            _canRedo.value = redoStack.isNotEmpty()
            _saveStatus.value = SaveStatus.UNSAVED
            scheduleDebounceAutoSave()
        }
    }

    fun clearEditorText() {
        onContentChange(TextFieldValue(""))
    }

    private fun scheduleDebounceAutoSave() {
        if (!autoSaveEnabled.value) return
        autoSaveDebounceJob?.cancel()
        autoSaveDebounceJob = viewModelScope.launch {
            delay(800)
            saveCurrentNote()
        }
    }

    fun flushAutoSaveImmediate() {
        autoSaveDebounceJob?.cancel()
        if (_currentNoteId.value != null && _saveStatus.value == SaveStatus.UNSAVED) {
            saveCurrentNote()
        }
    }

    fun saveCurrentNote(onSaved: (() -> Unit)? = null) {
        val noteId = _currentNoteId.value ?: return
        viewModelScope.launch {
            _saveStatus.value = SaveStatus.SAVING
            val current = repository.getNoteById(noteId)
            val now = System.currentTimeMillis()
            val updated = Note(
                id = noteId,
                title = _editorTitle.value.ifBlank { "Tanpa Judul" },
                content = _editorContent.value.text,
                createdAt = current?.createdAt ?: now,
                updatedAt = now,
                isPinned = _isCurrentNotePinned.value,
                isHidden = _isCurrentNoteHidden.value,
                notePassword = _currentNotePassword.value,
                fileLanguage = _editorLanguage.value.id
            )
            repository.saveNote(updated)
            _saveStatus.value = SaveStatus.SAVED
            _lastAutoSaveTimeText.value = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(now))
            onSaved?.invoke()
        }
    }

    fun closeEditor(onClosed: () -> Unit) {
        autoSaveDebounceJob?.cancel()
        if (_currentNoteId.value != null && (autoSaveEnabled.value || _saveStatus.value == SaveStatus.UNSAVED)) {
            if (_saveStatus.value == SaveStatus.UNSAVED) {
                saveCurrentNote {
                    _currentNoteId.value = null
                    onClosed()
                }
            } else {
                _currentNoteId.value = null
                onClosed()
            }
        } else {
            _currentNoteId.value = null
            onClosed()
        }
    }

    fun toggleCurrentNoteHidden() {
        val noteId = _currentNoteId.value ?: return
        val newHidden = !_isCurrentNoteHidden.value
        _isCurrentNoteHidden.value = newHidden
        viewModelScope.launch {
            repository.setHidden(noteId, newHidden)
        }
    }

    fun toggleCurrentNotePinned() {
        val noteId = _currentNoteId.value ?: return
        val newPinned = !_isCurrentNotePinned.value
        _isCurrentNotePinned.value = newPinned
        viewModelScope.launch {
            repository.setPinned(noteId, newPinned)
        }
    }

    // Find and replace operations
    fun toggleFindReplace() {
        isFindReplaceVisible.value = !isFindReplaceVisible.value
        if (isFindReplaceVisible.value && findQuery.value.isNotEmpty()) {
            calculateMatches(findQuery.value, _editorContent.value.text)
        }
    }

    fun onFindQueryChange(query: String) {
        findQuery.value = query
        calculateMatches(query, _editorContent.value.text)
    }

    fun onReplaceQueryChange(query: String) {
        replaceQuery.value = query
    }

    private fun calculateMatches(query: String, text: String) {
        if (query.isEmpty() || text.isEmpty()) {
            matches.value = emptyList()
            currentMatchIndex.value = 0
            return
        }
        val found = mutableListOf<IntRange>()
        var index = 0
        while (index < text.length) {
            val start = text.indexOf(query, index, ignoreCase = true)
            if (start == -1) break
            found.add(start until (start + query.length))
            index = start + query.length
        }
        matches.value = found
        if (currentMatchIndex.value >= found.size) {
            currentMatchIndex.value = if (found.isNotEmpty()) 0 else 0
        }
        highlightCurrentMatch()
    }

    private fun highlightCurrentMatch() {
        val list = matches.value
        val idx = currentMatchIndex.value
        if (list.isNotEmpty() && idx in list.indices) {
            val range = list[idx]
            _editorContent.value = _editorContent.value.copy(
                selection = TextRange(range.first, range.last + 1)
            )
        }
    }

    fun findNext() {
        val list = matches.value
        if (list.isNotEmpty()) {
            currentMatchIndex.value = (currentMatchIndex.value + 1) % list.size
            highlightCurrentMatch()
        }
    }

    fun findPrevious() {
        val list = matches.value
        if (list.isNotEmpty()) {
            currentMatchIndex.value = if (currentMatchIndex.value - 1 < 0) list.size - 1 else currentMatchIndex.value - 1
            highlightCurrentMatch()
        }
    }

    fun replaceCurrent() {
        val list = matches.value
        val idx = currentMatchIndex.value
        val target = findQuery.value
        val replacement = replaceQuery.value
        val text = _editorContent.value.text

        if (list.isNotEmpty() && idx in list.indices) {
            val range = list[idx]
            val newText = text.substring(0, range.first) + replacement + text.substring(range.last + 1)
            val newSelection = TextRange(range.first + replacement.length)
            onContentChange(TextFieldValue(newText, newSelection))
            calculateMatches(target, newText)
        }
    }

    fun replaceAll() {
        val target = findQuery.value
        val replacement = replaceQuery.value
        val text = _editorContent.value.text
        if (target.isEmpty()) return

        val newText = text.replace(target, replacement, ignoreCase = true)
        onContentChange(TextFieldValue(newText))
        calculateMatches(target, newText)
    }

    // Flip Book Pages Generation
    fun getBookPages(): List<String> {
        val text = _editorContent.value.text
        if (text.isBlank()) return listOf("Halaman ini kosong.")

        val paragraphs = text.split("\n")
        val pages = mutableListOf<String>()
        val currentPage = StringBuilder()

        for (para in paragraphs) {
            if (currentPage.length + para.length > 750 && currentPage.isNotEmpty()) {
                pages.add(currentPage.toString().trim())
                currentPage.clear()
            }
            if (currentPage.isNotEmpty()) currentPage.append("\n\n")
            currentPage.append(para)
        }
        if (currentPage.isNotEmpty()) {
            pages.add(currentPage.toString().trim())
        }
        return if (pages.isEmpty()) listOf("Halaman ini kosong.") else pages
    }

    // Note actions from list
    fun deleteNote(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
            deleteNoteTarget.value = null
        }
    }

    fun renameNote(note: Note, newTitle: String) {
        viewModelScope.launch {
            repository.renameNote(note.id, newTitle.ifBlank { "Tanpa Judul" })
            renameNoteTarget.value = null
        }
    }

    fun toggleHideNote(note: Note) {
        viewModelScope.launch {
            repository.setHidden(note.id, !note.isHidden)
        }
    }

    fun togglePinNote(note: Note) {
        viewModelScope.launch {
            repository.setPinned(note.id, !note.isPinned)
        }
    }

    // Backup & Restore operations
    fun refreshLocalBackups() {
        viewModelScope.launch {
            _localBackups.value = repository.listLocalBackupArchives()
        }
    }

    fun createLocalBackupArchive() {
        viewModelScope.launch {
            try {
                val info = repository.createLocalBackupZip()
                _localBackups.value = repository.listLocalBackupArchives()
                _backupStatusMessage.value = "Backup berhasil dibuat: ${info.name} (${info.formattedSize})"
            } catch (e: Exception) {
                _backupStatusMessage.value = "Gagal membuat backup: ${e.localizedMessage}"
            }
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val ok = repository.exportBackupZipToUri(uri)
                _backupStatusMessage.value = if (ok) {
                    "File arsip backup (.zip) berhasil disimpan ke perangkat!"
                } else {
                    "Gagal menulis file arsip backup."
                }
            } catch (e: Exception) {
                _backupStatusMessage.value = "Gagal mengekspor backup: ${e.localizedMessage}"
            }
        }
    }

    fun restoreBackupFromFile(file: File) {
        viewModelScope.launch {
            try {
                val count = repository.restoreFromBackupFile(file)
                _backupStatusMessage.value = if (count > 0) {
                    "Berhasil memulihkan $count catatan dari ${file.name}!"
                } else {
                    "Semua catatan di dalam arsip ${file.name} sudah ada di daftar."
                }
            } catch (e: Exception) {
                _backupStatusMessage.value = "Gagal memulihkan arsip: ${e.localizedMessage}"
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val count = repository.restoreFromBackupUri(uri)
                _backupStatusMessage.value = if (count > 0) {
                    "Berhasil memulihkan $count catatan dari file arsip!"
                } else {
                    "Semua catatan di dalam arsip tersebut sudah ada di daftar."
                }
            } catch (e: Exception) {
                _backupStatusMessage.value = "Format arsip tidak didukung atau rusak: ${e.localizedMessage}"
            }
        }
    }

    fun deleteLocalBackup(file: File) {
        viewModelScope.launch {
            repository.deleteLocalBackup(file)
            _localBackups.value = repository.listLocalBackupArchives()
            _backupStatusMessage.value = "Arsip ${file.name} dihapus."
        }
    }

    fun clearBackupStatusMessage() {
        _backupStatusMessage.value = null
    }

    // Import external source code / config / markdown file
    fun importExternalFile(uri: Uri, onImported: () -> Unit) {
        viewModelScope.launch {
            val importedNote = repository.importExternalFileFromUri(uri)
            if (importedNote != null) {
                loadNote(importedNote.id)
                onImported()
            }
        }
    }

    // Settings actions
    fun setThemeMode(mode: AppThemeMode) = repository.setThemeMode(mode)
    fun setFontSize(sizeSp: Float) = repository.setFontSize(sizeSp)
    fun setAutoSave(enabled: Boolean) = repository.setAutoSave(enabled)
    fun setShowLineNumbers(enabled: Boolean) = repository.setShowLineNumbers(enabled)
    fun setSyntaxHighlightEnabled(enabled: Boolean) = repository.setSyntaxHighlightEnabled(enabled)
    fun setHiddenNotesPin(pin: String) = repository.setHiddenNotesPin(pin)

    suspend fun exportCurrentNote(context: Context): File? {
        val noteId = _currentNoteId.value ?: return null
        val note = repository.getNoteById(noteId) ?: return null
        return repository.exportNoteToFile(note)
    }
}

class NoteViewModelFactory(
    private val repository: NoteRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NoteViewModel::class.java)) {
            return NoteViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
