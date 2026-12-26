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
import com.example.data.NoteRevision
import com.example.data.ReaderTheme
import com.example.ui.util.DocumentExporter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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

data class UndoTrashBanner(
    val message: String,
    val trashedIds: List<Long>,
    val timestamp: Long = System.currentTimeMillis()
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
    val readerTheme: StateFlow<ReaderTheme> = repository.readerTheme
    val readerFontSizeSp: StateFlow<Float> = repository.readerFontSizeSp
    val readerLineSpacing: StateFlow<Float> = repository.readerLineSpacing
    val readerMarginDp: StateFlow<Int> = repository.readerMarginDp

    // List screen states
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedTab = MutableStateFlow(NoteListTab.ALL)
    val selectedTab = _selectedTab.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.DATE_MODIFIED_DESC)
    val sortOrder = _sortOrder.asStateFlow()

    private val _isPinUnlocked = MutableStateFlow(false)
    val isPinUnlocked = _isPinUnlocked.asStateFlow()

    // Organization: Folder & Tag filters
    private val _selectedFolder = MutableStateFlow<String?>(null) // null = Semua, "" = Tanpa Folder
    val selectedFolder = _selectedFolder.asStateFlow()

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag = _selectedTag.asStateFlow()

    // Trash Bin state
    private val _isTrashView = MutableStateFlow(false)
    val isTrashView = _isTrashView.asStateFlow()

    val trashedNotes: StateFlow<List<Note>> = repository.getTrashedNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedCount: StateFlow<Int> = trashedNotes
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Multi-Select state
    private val _selectedNoteIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedNoteIds = _selectedNoteIds.asStateFlow()

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode = _isSelectionMode.asStateFlow()

    // Undo trash snackbar event
    private val _undoTrashBanner = MutableStateFlow<UndoTrashBanner?>(null)
    val undoTrashBanner = _undoTrashBanner.asStateFlow()

    // Global Search (across ALL non-trashed notes including hidden notes)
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
    val permanentDeleteTarget = MutableStateFlow<Note?>(null)
    val renameNoteTarget = MutableStateFlow<Note?>(null)
    val passwordVerifyTarget = MutableStateFlow<Note?>(null)
    val setPasswordTarget = MutableStateFlow<Note?>(null)
    val organizeNoteTarget = MutableStateFlow<Note?>(null)
    val isSettingsDialogOpen = MutableStateFlow(false)
    val isPinUnlockDialogOpen = MutableStateFlow(false)
    val isNewFileTemplateDialogOpen = MutableStateFlow(false)
    val isFolderManagerDialogOpen = MutableStateFlow(false)
    val isBatchMoveFolderDialogOpen = MutableStateFlow(false)
    val isBatchTagDialogOpen = MutableStateFlow(false)
    val isEmptyTrashConfirmOpen = MutableStateFlow(false)
    val isPermanentDeleteBatchConfirmOpen = MutableStateFlow(false)

    // Pending search highlight when opening a note from Global Search
    private var pendingHighlightQuery: String? = null

    init {
        viewModelScope.launch {
            repository.purgeExpiredTrash(30L)
        }
    }

    // All available folders (custom folders + any folder used by existing active/hidden notes)
    val availableFolders: StateFlow<List<String>> = combine(
        repository.customFolders,
        repository.getAllNotesFlow()
    ) { custom, allNotes ->
        val noteFolders = allNotes.mapNotNull { it.folder.trim().takeIf { f -> f.isNotEmpty() } }
        (custom + noteFolders).distinct().sortedBy { it.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All available tags from current tab's notes (or all non-trashed notes)
    val availableTags: StateFlow<List<String>> = combine(
        _selectedTab,
        repository.getActiveNotes(),
        repository.getHiddenNotes()
    ) { tab, active, hidden ->
        val source = if (tab == NoteListTab.ALL) active else hidden
        source.flatMap { it.tagList }.distinct().sortedBy { it.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All tags across all non-trashed notes for autocomplete/chips in organize dialogs
    val allKnownTags: StateFlow<List<String>> = repository.getAllNotesFlow()
        .map { notes -> notes.flatMap { it.tagList }.distinct().sortedBy { it.lowercase() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Folder counts for active/hidden tab
    val folderNoteCounts: StateFlow<Map<String, Int>> = combine(
        _selectedTab,
        repository.getActiveNotes(),
        repository.getHiddenNotes()
    ) { tab, active, hidden ->
        val source = if (tab == NoteListTab.ALL) active else hidden
        source.groupingBy { it.folder.trim() }.eachCount()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Standard Note list stream with Folder + Tag + Search + Sort filtering
    private val filterParams = combine(
        _searchQuery,
        _selectedTab,
        _sortOrder,
        _selectedFolder,
        _selectedTag
    ) { query, tab, sort, folder, tag ->
        ListFilterParams(query, tab, sort, folder, tag)
    }

    val notesList: StateFlow<List<Note>> = combine(
        filterParams,
        repository.getActiveNotes(),
        repository.getHiddenNotes()
    ) { params, activeNotes, hiddenNotes ->
        val sourceNotes = if (params.tab == NoteListTab.ALL) activeNotes else hiddenNotes

        val folderFiltered = when (params.folder) {
            null -> sourceNotes
            "" -> sourceNotes.filter { it.folder.isBlank() }
            else -> sourceNotes.filter { it.folder.equals(params.folder, ignoreCase = true) }
        }

        val tagFiltered = if (params.tag.isNullOrBlank()) {
            folderFiltered
        } else {
            folderFiltered.filter { note ->
                note.tagList.any { it.equals(params.tag, ignoreCase = true) }
            }
        }

        val queryFiltered = if (params.query.isBlank()) {
            tagFiltered
        } else {
            tagFiltered.filter {
                it.title.contains(params.query, ignoreCase = true) ||
                    it.content.contains(params.query, ignoreCase = true) ||
                    it.folder.contains(params.query, ignoreCase = true) ||
                    it.tags.contains(params.query, ignoreCase = true)
            }
        }

        when (params.sort) {
            SortOrder.DATE_MODIFIED_DESC -> queryFiltered.sortedWith(
                compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt }
            )
            SortOrder.DATE_CREATED_DESC -> queryFiltered.sortedWith(
                compareByDescending<Note> { it.isPinned }.thenByDescending { it.createdAt }
            )
            SortOrder.TITLE_ASC -> queryFiltered.sortedWith(
                compareByDescending<Note> { it.isPinned }.thenBy { it.title.lowercase() }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Global Search Results stream (searches ALL non-trashed notes, active + hidden)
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
                val tagOrFolderMatch =
                    countOccurrences(note.folder, trimmed) + countOccurrences(note.tags, trimmed)
                val total = titleCount + contentCount + tagOrFolderMatch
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
            return 1 to "Catatan dilindungi password (ditemukan kecocokan teks)"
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

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentNoteRevisions: StateFlow<List<NoteRevision>> = _currentNoteId
        .flatMapLatest { noteId ->
            if (noteId == null) flowOf(emptyList()) else repository.getRevisionsForNote(noteId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _editorTitle = MutableStateFlow("")
    val editorTitle = _editorTitle.asStateFlow()

    private val _editorContent = MutableStateFlow(TextFieldValue(""))
    val editorContent = _editorContent.asStateFlow()

    private val _editorLanguage = MutableStateFlow(FileLanguage.TEXT)
    val editorLanguage = _editorLanguage.asStateFlow()

    private val _editorFolder = MutableStateFlow("")
    val editorFolder = _editorFolder.asStateFlow()

    private val _editorTags = MutableStateFlow<List<String>>(emptyList())
    val editorTags = _editorTags.asStateFlow()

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
    private val _scrollToMatchTrigger = MutableStateFlow(0)
    val scrollToMatchTrigger = _scrollToMatchTrigger.asStateFlow()

    // Outline Jump trigger (char offset + counter)
    private val _outlineJumpOffset = MutableStateFlow<Pair<Int, Int>?>(null)
    val outlineJumpOffset = _outlineJumpOffset.asStateFlow()

    // Long-form writing goal & Flip Book reader persistence
    private val _editorWordGoal = MutableStateFlow(0)
    val editorWordGoal = _editorWordGoal.asStateFlow()

    private val _readerBookmarkedPages = MutableStateFlow<Set<Int>>(emptySet())
    val readerBookmarkedPages = _readerBookmarkedPages.asStateFlow()

    // Fullscreen and Reader mode
    val isFullScreen = MutableStateFlow(false)
    val isReaderMode = MutableStateFlow(false)
    val readerCurrentPage = MutableStateFlow(0)
    val isStatsDialogOpen = MutableStateFlow(false)

    private var autoSaveDebounceJob: Job? = null

    // ------------------- ORGANIZATION & FILTERING ACTIONS -------------------

    fun onSelectFolder(folder: String?) {
        _selectedFolder.value = folder
        clearSelection()
    }

    fun onSelectTag(tag: String?) {
        _selectedTag.value = if (_selectedTag.value == tag) null else tag
        clearSelection()
    }

    fun createFolder(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) {
            repository.addCustomFolder(trimmed)
        }
    }

    fun renameFolder(oldName: String, newName: String) {
        val trimmedNew = newName.trim()
        if (oldName.isBlank() || trimmedNew.isEmpty()) return
        viewModelScope.launch {
            repository.renameFolder(oldName, trimmedNew)
            if (_selectedFolder.value.equals(oldName, ignoreCase = true)) {
                _selectedFolder.value = trimmedNew
            }
            if (_editorFolder.value.equals(oldName, ignoreCase = true)) {
                _editorFolder.value = trimmedNew
            }
        }
    }

    fun deleteFolder(folderName: String) {
        if (folderName.isBlank()) return
        viewModelScope.launch {
            repository.deleteFolder(folderName)
            if (_selectedFolder.value.equals(folderName, ignoreCase = true)) {
                _selectedFolder.value = null
            }
            if (_editorFolder.value.equals(folderName, ignoreCase = true)) {
                _editorFolder.value = ""
            }
        }
    }

    fun updateNoteFolderAndTags(noteId: Long, folder: String, tags: List<String>) {
        viewModelScope.launch {
            repository.updateNoteFolderAndTags(noteId, folder, tags)
            if (_currentNoteId.value == noteId) {
                _editorFolder.value = folder.trim()
                _editorTags.value = Note.formatTags(tags)
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            }
            organizeNoteTarget.value = null
        }
    }

    // ------------------- TRASH BIN ACTIONS -------------------

    fun openTrashView() {
        clearSelection()
        _isTrashView.value = true
    }

    fun closeTrashView() {
        clearSelection()
        _isTrashView.value = false
    }

    fun moveNoteToTrash(note: Note) {
        viewModelScope.launch {
            repository.moveNotesToTrash(listOf(note.id))
            deleteNoteTarget.value = null
            _undoTrashBanner.value = UndoTrashBanner(
                message = "\"${note.title.ifBlank { "Tanpa Judul" }}\" dipindahkan ke Sampah",
                trashedIds = listOf(note.id)
            )
        }
    }

    fun restoreNoteFromTrash(note: Note) {
        viewModelScope.launch {
            repository.restoreNotesFromTrash(listOf(note.id))
        }
    }

    fun deleteNotePermanently(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
            permanentDeleteTarget.value = null
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            clearSelection()
            isEmptyTrashConfirmOpen.value = false
        }
    }

    fun undoLastTrash() {
        val banner = _undoTrashBanner.value ?: return
        _undoTrashBanner.value = null
        viewModelScope.launch {
            repository.restoreNotesFromTrash(banner.trashedIds)
        }
    }

    fun dismissUndoTrashBanner() {
        _undoTrashBanner.value = null
    }

    // ------------------- MULTI-SELECT BATCH ACTIONS -------------------

    fun enterSelectionMode(initialNoteId: Long? = null) {
        _isSelectionMode.value = true
        if (initialNoteId != null) {
            _selectedNoteIds.value = setOf(initialNoteId)
        }
    }

    fun toggleNoteSelection(noteId: Long) {
        val current = _selectedNoteIds.value
        val next = if (noteId in current) current - noteId else current + noteId
        _selectedNoteIds.value = next
        if (next.isEmpty()) {
            _isSelectionMode.value = false
        }
    }

    fun selectAllVisibleNotes(visibleNotes: List<Note>) {
        val visibleIds = visibleNotes.map { it.id }.toSet()
        if (visibleIds.isEmpty()) return
        if (_selectedNoteIds.value.containsAll(visibleIds)) {
            clearSelection()
        } else {
            _isSelectionMode.value = true
            _selectedNoteIds.value = visibleIds
        }
    }

    fun clearSelection() {
        _isSelectionMode.value = false
        _selectedNoteIds.value = emptySet()
    }

    fun moveSelectedNotesToFolder(folder: String) {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.moveNotesToFolder(ids, folder)
            isBatchMoveFolderDialogOpen.value = false
            clearSelection()
        }
    }

    fun addTagsToSelectedNotes(tags: List<String>) {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.addTagsToNotes(ids, tags)
            isBatchTagDialogOpen.value = false
            clearSelection()
        }
    }

    fun togglePinSelectedNotes(visibleNotes: List<Note>) {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        val selectedNotes = visibleNotes.filter { it.id in ids }
        val shouldPin = selectedNotes.any { !it.isPinned }
        viewModelScope.launch {
            repository.setPinnedForNotes(ids, shouldPin)
            clearSelection()
        }
    }

    fun toggleHideSelectedNotes() {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        val shouldHide = _selectedTab.value != NoteListTab.HIDDEN
        viewModelScope.launch {
            repository.setHiddenForNotes(ids, shouldHide)
            clearSelection()
        }
    }

    fun moveSelectedNotesToTrash() {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.moveNotesToTrash(ids)
            clearSelection()
            _undoTrashBanner.value = UndoTrashBanner(
                message = "${ids.size} catatan dipindahkan ke Sampah",
                trashedIds = ids
            )
        }
    }

    fun restoreSelectedNotesFromTrash() {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.restoreNotesFromTrash(ids)
            clearSelection()
        }
    }

    fun deleteSelectedNotesPermanently() {
        val ids = _selectedNoteIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.deleteNotesPermanently(ids)
            isPermanentDeleteBatchConfirmOpen.value = false
            clearSelection()
        }
    }

    // ------------------- SEARCH & HIDDEN VAULT -------------------

    fun onSearchQueryChange(query: String) {
        if (query.length == 6 && query == hiddenNotesPin.value) {
            _searchQuery.value = ""
            _isPinUnlocked.value = true
            _isTrashView.value = false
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
            _isTrashView.value = false
            _selectedTab.value = NoteListTab.HIDDEN
        }
    }

    fun onTabChange(tab: NoteListTab) {
        if (tab == NoteListTab.HIDDEN && !_isPinUnlocked.value) {
            isPinUnlockDialogOpen.value = true
        } else {
            _selectedTab.value = tab
            clearSelection()
        }
    }

    fun unlockPin(pin: String): Boolean {
        return if (pin == hiddenNotesPin.value) {
            _isPinUnlocked.value = true
            _isTrashView.value = false
            _selectedTab.value = NoteListTab.HIDDEN
            true
        } else {
            false
        }
    }

    fun lockHiddenNotes() {
        _isPinUnlocked.value = false
        _selectedTab.value = NoteListTab.ALL
        clearSelection()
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
            val activeFolder = _selectedFolder.value?.takeIf { it.isNotBlank() } ?: ""
            val activeTag = _selectedTag.value?.takeIf { it.isNotBlank() } ?: ""
            val newNote = Note(
                title = defaultTitle,
                content = starterContent,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                fileLanguage = language.id,
                folder = activeFolder,
                tags = activeTag
            )
            val newId = repository.saveNote(newNote)
            loadNote(newId)
            onReady()
        }
    }

    private fun getStarterTemplate(language: FileLanguage): String {
        return when (language) {
            FileLanguage.TEXT -> ""
            FileLanguage.MARKDOWN -> "# Judul Dokumen\n\nDeskripsi singkat proyek atau draf Anda.\n\n## Bab 1\n- Poin pertama\n- Poin kedua\n"
            FileLanguage.HTML -> "<!DOCTYPE html>\n<html lang=\"id\">\n<head>\n  <meta charset=\"UTF-8\">\n  <title>Halaman Web</title>\n</head>\n<body>\n  <h1>Halo Dunia!</h1>\n  <p>Edit kode HTML di sini.</p>\n</body>\n</html>\n"
            FileLanguage.CSS -> "/* Stylesheet Utama */\nbody {\n  font-family: sans-serif;\n  background-color: #f8fafc;\n  color: #0f172a;\n  margin: 0;\n  padding: 24px;\n}\n"
            FileLanguage.JAVASCRIPT -> "// JavaScript Module\nfunction greetUser(name) {\n  const message = `Halo, \${name}!`;\n  console.log(message);\n  return message;\n}\n\ngreetUser(\"Developer\");\n"
            FileLanguage.PYTHON -> "# Python Script\ndef main():\n    items = [\"HTML\", \"CSS\", \"JS\", \"Python\"]\n    for idx, item in enumerate(items, start=1):\n        print(f\"{idx}. Bahasa: {item}\")\n\nif __name__ == \"__main__\":\n    main()\n"
            FileLanguage.KOTLIN -> "package com.example\n\nfun main() {\n    val languages = listOf(\"Kotlin\", \"Python\", \"JavaScript\")\n    languages.forEach { lang ->\n        println(\"Coding in \$lang\")\n    }\n}\n"
            FileLanguage.JSON -> "{\n  \"appName\": \"Teks Editor\",\n  \"version\": \"3.0.0\",\n  \"offlineFirst\": true,\n  \"supportedFormats\": [\n    \"HTML\",\n    \"CSS\",\n    \"JavaScript\",\n    \"Python\",\n    \"JSON\",\n    \"XML\",\n    \"YAML\",\n    \"Markdown\"\n  ]\n}\n"
            FileLanguage.XML -> "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<configuration>\n  <app name=\"TeksEditor\" version=\"3.0\" />\n  <features>\n    <feature enabled=\"true\">SyntaxHighlighting</feature>\n    <feature enabled=\"true\">LineNumbering</feature>\n  </features>\n</configuration>\n"
            FileLanguage.YAML -> "# Konfigurasi YAML\napp:\n  name: Teks Editor\n  version: 3.0\n  offline_first: true\neditor:\n  line_numbers: true\n  syntax_highlighting: true\n  auto_save: true\n"
            FileLanguage.SQL -> "-- Query SQL\nSELECT id, title, folder, tags, updatedAt\nFROM notes\nWHERE isTrashed = 0 AND isHidden = 0\nORDER BY updatedAt DESC;\n"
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
            _editorFolder.value = note.folder
            _editorTags.value = note.tagList
            _editorWordGoal.value = note.wordGoal
            _readerBookmarkedPages.value = note.bookmarkedPageSet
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
                isMarkdownPreviewMode.value = false
                isFindReplaceVisible.value = true
                findQuery.value = queryToHighlight
                replaceQuery.value = ""
                calculateMatches(queryToHighlight, note.content, jumpToMatch = true)
            } else {
                isFindReplaceVisible.value = false
                findQuery.value = ""
                replaceQuery.value = ""
                matches.value = emptyList()
                currentMatchIndex.value = 0
            }

            isFullScreen.value = false
            isReaderMode.value = false
            readerCurrentPage.value = note.lastReadPage.coerceAtLeast(0)

            // Ensure existing notes with content have at least one baseline snapshot
            if (note.content.isNotBlank()) {
                repository.saveNoteRevision(
                    noteId = note.id,
                    title = note.title,
                    content = note.content,
                    label = "Otomatis",
                    force = false
                )
            }
        }
    }

    fun onTitleChange(newTitle: String) {
        _editorTitle.value = newTitle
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
            calculateMatches(findQuery.value, newValue.text, jumpToMatch = false)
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

    fun applyInlineFormatting(prefix: String, suffix: String = prefix, placeholder: String = "teks") {
        val current = _editorContent.value
        val start = current.selection.min.coerceIn(0, current.text.length)
        val end = current.selection.max.coerceIn(0, current.text.length)
        val selected = current.text.substring(start, end)
        val wrapped = if (selected.isNotEmpty()) {
            "$prefix$selected$suffix"
        } else {
            "$prefix$placeholder$suffix"
        }
        val newText = current.text.substring(0, start) + wrapped + current.text.substring(end)
        val newSelection = if (selected.isNotEmpty()) {
            TextRange(start + wrapped.length)
        } else {
            TextRange(start + prefix.length, start + prefix.length + placeholder.length)
        }
        onContentChange(TextFieldValue(newText, newSelection))
    }

    fun applyLinePrefix(prefix: String) {
        val current = _editorContent.value
        val text = current.text
        val cursor = current.selection.min.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let {
            if (it == -1 || cursor == 0) 0 else it + 1
        }
        val newText = text.substring(0, lineStart) + prefix + text.substring(lineStart)
        val newCursor = (cursor + prefix.length).coerceIn(0, newText.length)
        onContentChange(TextFieldValue(newText, TextRange(newCursor)))
    }

    fun jumpToOutlineOffset(charOffset: Int) {
        isMarkdownPreviewMode.value = false
        val safeOffset = charOffset.coerceIn(0, _editorContent.value.text.length)
        _editorContent.value = _editorContent.value.copy(selection = TextRange(safeOffset))
        val nextCounter = (_outlineJumpOffset.value?.second ?: 0) + 1
        _outlineJumpOffset.value = safeOffset to nextCounter
    }

    fun setCurrentNoteWordGoal(goal: Int) {
        val cleaned = goal.coerceAtLeast(0)
        _editorWordGoal.value = cleaned
        val noteId = _currentNoteId.value ?: return
        viewModelScope.launch {
            repository.updateWordGoal(noteId, cleaned)
        }
    }

    fun onReaderPageChanged(pageIndex: Int) {
        val safePage = pageIndex.coerceAtLeast(0)
        readerCurrentPage.value = safePage
        val noteId = _currentNoteId.value ?: return
        viewModelScope.launch {
            repository.updateLastReadPage(noteId, safePage)
        }
    }

    fun toggleBookmarkPage(pageIndex: Int) {
        val safePage = pageIndex.coerceAtLeast(0)
        val currentSet = _readerBookmarkedPages.value
        val updated = if (safePage in currentSet) currentSet - safePage else currentSet + safePage
        _readerBookmarkedPages.value = updated
        val noteId = _currentNoteId.value ?: return
        viewModelScope.launch {
            repository.updateBookmarkedPages(noteId, updated)
        }
    }

    fun exportCurrentNoteAsPdf(context: Context, uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = try {
                DocumentExporter.exportToPdfUri(
                    context = context,
                    uri = uri,
                    title = _editorTitle.value,
                    content = _editorContent.value.text,
                    folder = _editorFolder.value,
                    tags = _editorTags.value
                )
            } catch (_: Exception) {
                false
            }
            onResult(ok)
        }
    }

    fun exportCurrentNoteAsMarkdown(context: Context, uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = try {
                DocumentExporter.exportToMarkdownUri(
                    context = context,
                    uri = uri,
                    title = _editorTitle.value,
                    content = _editorContent.value.text,
                    folder = _editorFolder.value,
                    tags = _editorTags.value
                )
            } catch (_: Exception) {
                false
            }
            onResult(ok)
        }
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
                fileLanguage = _editorLanguage.value.id,
                folder = _editorFolder.value,
                tags = Note.formatTags(_editorTags.value),
                isTrashed = current?.isTrashed ?: false,
                trashedAt = current?.trashedAt,
                wordGoal = _editorWordGoal.value,
                lastReadPage = readerCurrentPage.value,
                bookmarkedPages = _readerBookmarkedPages.value.sorted().joinToString(",")
            )
            repository.saveNote(updated)
            if (updated.content.isNotBlank()) {
                repository.saveNoteRevision(
                    noteId = noteId,
                    title = updated.title,
                    content = updated.content,
                    label = "Otomatis",
                    force = false
                )
            }
            _saveStatus.value = SaveStatus.SAVED
            _lastAutoSaveTimeText.value = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(now))
            onSaved?.invoke()
        }
    }

    fun createManualSnapshot(customLabel: String = "", onSaved: (Boolean) -> Unit = {}) {
        val noteId = _currentNoteId.value ?: return
        viewModelScope.launch {
            val saved = repository.saveNoteRevision(
                noteId = noteId,
                title = _editorTitle.value,
                content = _editorContent.value.text,
                label = customLabel.trim().ifBlank { "Snapshot Manual" },
                force = true
            )
            onSaved(saved)
        }
    }

    fun restoreRevision(revision: NoteRevision, onRestored: () -> Unit = {}) {
        val noteId = _currentNoteId.value ?: return
        viewModelScope.launch {
            // Preserve current draft safely before restoring an older snapshot
            val currentText = _editorContent.value.text
            val currentTitle = _editorTitle.value
            if (currentText != revision.content || currentTitle != revision.title) {
                repository.saveNoteRevision(
                    noteId = noteId,
                    title = currentTitle,
                    content = currentText,
                    label = "Sebelum Pemulihan",
                    force = true
                )
                if (undoStack.size > 50) undoStack.removeAt(0)
                undoStack.add(_editorContent.value)
                redoStack.clear()
                _canUndo.value = true
                _canRedo.value = false
            }

            _editorTitle.value = revision.title
            _editorContent.value = TextFieldValue(
                text = revision.content,
                selection = TextRange(revision.content.length)
            )
            _saveStatus.value = SaveStatus.UNSAVED
            saveCurrentNote {
                onRestored()
            }
        }
    }

    fun deleteRevision(revisionId: Long) {
        viewModelScope.launch {
            repository.deleteRevision(revisionId)
        }
    }

    fun setReaderTheme(theme: ReaderTheme) = repository.setReaderTheme(theme)
    fun setReaderFontSizeSp(sizeSp: Float) = repository.setReaderFontSizeSp(sizeSp)
    fun setReaderLineSpacing(multiplier: Float) = repository.setReaderLineSpacing(multiplier)
    fun setReaderMarginDp(marginDp: Int) = repository.setReaderMarginDp(marginDp)
    fun resetReaderAppearance() = repository.resetReaderAppearance()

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
        val nextVisible = !isFindReplaceVisible.value
        isFindReplaceVisible.value = nextVisible
        if (nextVisible) {
            isMarkdownPreviewMode.value = false
            if (findQuery.value.isNotEmpty()) {
                calculateMatches(findQuery.value, _editorContent.value.text, jumpToMatch = true)
            }
        }
    }

    fun onFindQueryChange(query: String) {
        findQuery.value = query
        if (query.isNotEmpty()) {
            isMarkdownPreviewMode.value = false
        }
        currentMatchIndex.value = 0
        calculateMatches(query, _editorContent.value.text, jumpToMatch = true)
    }

    fun onReplaceQueryChange(query: String) {
        replaceQuery.value = query
    }

    private fun calculateMatches(query: String, text: String, jumpToMatch: Boolean = true) {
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
            currentMatchIndex.value = 0
        }
        if (jumpToMatch && found.isNotEmpty()) {
            highlightCurrentMatch()
        }
    }

    private fun highlightCurrentMatch() {
        val list = matches.value
        val idx = currentMatchIndex.value
        if (list.isNotEmpty() && idx in list.indices) {
            val range = list[idx]
            _editorContent.value = _editorContent.value.copy(
                selection = TextRange(range.first, range.last + 1)
            )
            _scrollToMatchTrigger.value += 1
        }
    }

    fun findNext() {
        val list = matches.value
        if (list.isNotEmpty()) {
            isMarkdownPreviewMode.value = false
            currentMatchIndex.value = (currentMatchIndex.value + 1) % list.size
            highlightCurrentMatch()
        }
    }

    fun findPrevious() {
        val list = matches.value
        if (list.isNotEmpty()) {
            isMarkdownPreviewMode.value = false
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
            calculateMatches(target, newText, jumpToMatch = true)
        }
    }

    fun replaceAll() {
        val target = findQuery.value
        val replacement = replaceQuery.value
        val text = _editorContent.value.text
        if (target.isEmpty()) return

        val newText = text.replace(target, replacement, ignoreCase = true)
        onContentChange(TextFieldValue(newText))
        calculateMatches(target, newText, jumpToMatch = false)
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

    // Note actions from list (soft-delete moves to Trash!)
    fun deleteNote(note: Note) {
        moveNoteToTrash(note)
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
            val activeFolder = _selectedFolder.value?.takeIf { it.isNotBlank() } ?: ""
            val importedNote = repository.importExternalFileFromUri(uri, targetFolder = activeFolder)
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

private data class ListFilterParams(
    val query: String,
    val tab: NoteListTab,
    val sort: SortOrder,
    val folder: String?,
    val tag: String?
)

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
