package com.example.ui.viewmodel

import android.content.Context
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppThemeMode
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

class NoteViewModel(
    private val repository: NoteRepository
) : ViewModel() {

    val themeMode: StateFlow<AppThemeMode> = repository.themeMode
    val fontSizeSp: StateFlow<Float> = repository.fontSizeSp
    val autoSaveEnabled: StateFlow<Boolean> = repository.autoSaveEnabled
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

    // Dialog states
    val deleteNoteTarget = MutableStateFlow<Note?>(null)
    val renameNoteTarget = MutableStateFlow<Note?>(null)
    val passwordVerifyTarget = MutableStateFlow<Note?>(null)
    val setPasswordTarget = MutableStateFlow<Note?>(null)
    val isSettingsDialogOpen = MutableStateFlow(false)
    val isPinUnlockDialogOpen = MutableStateFlow(false)

    // Note list stream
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

    // Active editor states
    private val _currentNoteId = MutableStateFlow<Long?>(null)
    val currentNoteId = _currentNoteId.asStateFlow()

    private val _editorTitle = MutableStateFlow("")
    val editorTitle = _editorTitle.asStateFlow()

    private val _editorContent = MutableStateFlow(TextFieldValue(""))
    val editorContent = _editorContent.asStateFlow()

    private val _isCurrentNoteHidden = MutableStateFlow(false)
    val isCurrentNoteHidden = _isCurrentNoteHidden.asStateFlow()

    private val _isCurrentNotePinned = MutableStateFlow(false)
    val isCurrentNotePinned = _isCurrentNotePinned.asStateFlow()

    private val _currentNotePassword = MutableStateFlow("")
    val currentNotePassword = _currentNotePassword.asStateFlow()

    private val _saveStatus = MutableStateFlow(SaveStatus.SAVED)
    val saveStatus = _saveStatus.asStateFlow()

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

    fun createNewNote(onReady: () -> Unit) {
        viewModelScope.launch {
            val newNote = Note(
                title = "Catatan Baru",
                content = "",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            val newId = repository.saveNote(newNote)
            loadNote(newId)
            onReady()
        }
    }

    fun openNote(note: Note, onReady: () -> Unit) {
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
            _isCurrentNoteHidden.value = note.isHidden
            _isCurrentNotePinned.value = note.isPinned
            _currentNotePassword.value = note.notePassword
            _saveStatus.value = SaveStatus.SAVED

            undoStack.clear()
            redoStack.clear()
            _canUndo.value = false
            _canRedo.value = false

            isFindReplaceVisible.value = false
            findQuery.value = ""
            replaceQuery.value = ""
            matches.value = emptyList()
            currentMatchIndex.value = 0
            isFullScreen.value = false
            isReaderMode.value = false
            readerCurrentPage.value = 0
        }
    }

    fun onTitleChange(newTitle: String) {
        _editorTitle.value = newTitle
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
            delay(1500)
            saveCurrentNote()
        }
    }

    fun saveCurrentNote(onSaved: (() -> Unit)? = null) {
        val noteId = _currentNoteId.value ?: return
        viewModelScope.launch {
            _saveStatus.value = SaveStatus.SAVING
            val current = repository.getNoteById(noteId)
            val updated = Note(
                id = noteId,
                title = _editorTitle.value.ifBlank { "Tanpa Judul" },
                content = _editorContent.value.text,
                createdAt = current?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                isPinned = _isCurrentNotePinned.value,
                isHidden = _isCurrentNoteHidden.value,
                notePassword = _currentNotePassword.value
            )
            repository.saveNote(updated)
            _saveStatus.value = SaveStatus.SAVED
            onSaved?.invoke()
        }
    }

    fun closeEditor(onClosed: () -> Unit) {
        autoSaveDebounceJob?.cancel()
        if (autoSaveEnabled.value && _saveStatus.value == SaveStatus.UNSAVED) {
            saveCurrentNote {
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

    // Settings actions
    fun setThemeMode(mode: AppThemeMode) = repository.setThemeMode(mode)
    fun setFontSize(sizeSp: Float) = repository.setFontSize(sizeSp)
    fun setAutoSave(enabled: Boolean) = repository.setAutoSave(enabled)
    fun setHiddenNotesPin(pin: String) = repository.setHiddenNotesPin(pin)

    suspend fun exportCurrentNote(context: Context): java.io.File? {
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
