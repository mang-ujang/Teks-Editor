package com.example

import android.content.Context
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.FileLanguage
import com.example.data.Note
import com.example.data.NoteRepository
import com.example.data.ReaderTheme
import com.example.ui.util.DocumentExporter
import com.example.ui.util.SyntaxHighlighter
import com.example.ui.viewmodel.NoteListTab
import com.example.ui.viewmodel.NoteViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Teks Editor", appName)
    }

    @Test
    fun `verify note statistics calculation`() {
        val testNote = Note(
            title = "Test Judul",
            content = "Halo dunia, ini adalah pengujian aplikasi Text Editor offline untuk Android."
        )
        assertEquals(11, testNote.wordCount)
        assertTrue(testNote.charCount > 0)
        assertEquals(1, testNote.readingTimeMinutes)
    }

    @Test
    fun `verify hidden menu secret 6-digit code via search`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val repo = NoteRepository(context, db.noteDao())
        val vm = NoteViewModel(repo)

        assertFalse(vm.isPinUnlocked.value)
        assertEquals(NoteListTab.ALL, vm.selectedTab.value)
        assertEquals("123456", vm.hiddenNotesPin.value)

        vm.setHiddenNotesPin("654321")
        assertEquals("654321", vm.hiddenNotesPin.value)

        vm.onSearchQueryChange("654321")
        assertTrue(vm.isPinUnlocked.value)
        assertEquals(NoteListTab.HIDDEN, vm.selectedTab.value)

        vm.lockHiddenNotes()
        assertFalse(vm.isPinUnlocked.value)
        assertEquals(NoteListTab.ALL, vm.selectedTab.value)
    }

    @Test
    fun `verify individual note password protection`() {
        val protectedNote = Note(
            title = "Rahasia",
            content = "Isi rahasia",
            notePassword = "mypassword"
        )
        assertTrue(protectedNote.previewSnippet.contains("dilindungi password"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val repo = NoteRepository(context, db.noteDao())
        val vm = NoteViewModel(repo)

        assertFalse(vm.verifyNotePassword(protectedNote, "wrongpass"))
        assertTrue(vm.verifyNotePassword(protectedNote, "mypassword"))
    }

    @Test
    fun `verify global search finds active and hidden notes and zip backup restore works`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = AppDatabase.getDatabase(context)
            val repo = NoteRepository(context, db.noteDao())

            val activeNoteId = repo.saveNote(
                Note(
                    title = "index.html",
                    content = "<html><body><h1>SECRET_TOKEN_ALPHA</h1></body></html>",
                    isHidden = false,
                    fileLanguage = FileLanguage.HTML.id
                )
            )
            val hiddenNoteId = repo.saveNote(
                Note(
                    title = "secret_config.yaml",
                    content = "api_key: SECRET_TOKEN_ALPHA\nmode: production",
                    isHidden = true,
                    fileLanguage = FileLanguage.YAML.id
                )
            )

            // Global search in repository must return both active and hidden notes
            val allMatches = repo.searchAllNotesFlow("SECRET_TOKEN_ALPHA").first()
            val matchedTitles = allMatches.map { it.title }
            assertTrue(matchedTitles.contains("index.html"))
            assertTrue(matchedTitles.contains("secret_config.yaml"))

            // Create local ZIP backup archive
            val backupInfo = repo.createLocalBackupZip()
            assertTrue(backupInfo.file.exists())
            assertTrue(backupInfo.sizeBytes > 0)

            // Delete one note and restore from ZIP archive
            repo.deleteNoteById(hiddenNoteId)
            val restoredCount = repo.restoreFromBackupFile(backupInfo.file)
            assertEquals(1, restoredCount)

            // Clean up test notes
            repo.deleteNoteById(activeNoteId)
            repo.deleteLocalBackup(backupInfo.file)
        }
    }

    @Test
    fun `verify language detection and syntax highlighting`() {
        assertEquals(FileLanguage.HTML, FileLanguage.detectFromFileNameOrContent("index.html"))
        assertEquals(FileLanguage.CSS, FileLanguage.detectFromFileNameOrContent("styles.css"))
        assertEquals(FileLanguage.JAVASCRIPT, FileLanguage.detectFromFileNameOrContent("app.js"))
        assertEquals(FileLanguage.PYTHON, FileLanguage.detectFromFileNameOrContent("script.py"))
        assertEquals(FileLanguage.JSON, FileLanguage.detectFromFileNameOrContent("package.json"))
        assertEquals(FileLanguage.XML, FileLanguage.detectFromFileNameOrContent("AndroidManifest.xml"))
        assertEquals(FileLanguage.YAML, FileLanguage.detectFromFileNameOrContent("docker-compose.yaml"))
        assertEquals(FileLanguage.MARKDOWN, FileLanguage.detectFromFileNameOrContent("README.md"))

        val highlightedPy = SyntaxHighlighter.highlight(
            source = "def hello():\n    return \"world\"",
            language = FileLanguage.PYTHON,
            isDarkTheme = false
        )
        assertEquals("def hello():\n    return \"world\"", highlightedPy.text)
        assertTrue(highlightedPy.spanStyles.isNotEmpty())
    }

    @Test
    fun `verify folders tags trash bin and batch move operations`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = AppDatabase.getDatabase(context)
            val repo = NoteRepository(context, db.noteDao())

            val id1 = repo.saveNote(
                Note(
                    title = "Bab 1 - Pembuka",
                    content = "Draf novel pertama.",
                    folder = "Novel",
                    tags = "fiksi, bab-1"
                )
            )
            val id2 = repo.saveNote(
                Note(
                    title = "Bab 2 - Konflik",
                    content = "Draf lanjutan.",
                    folder = "Draf",
                    tags = "fiksi"
                )
            )

            // Batch move both notes to "Buku Baru" and add tag "revisi"
            repo.moveNotesToFolder(listOf(id1, id2), "Buku Baru")
            repo.addTagsToNotes(listOf(id1, id2), listOf("revisi"))

            val moved1 = repo.getNoteById(id1)!!
            val moved2 = repo.getNoteById(id2)!!
            assertEquals("Buku Baru", moved1.folder)
            assertEquals("Buku Baru", moved2.folder)
            assertTrue(moved1.tagList.contains("revisi"))
            assertTrue(moved2.tagList.contains("revisi"))

            // Move to trash and confirm excluded from active list and present in trash
            repo.moveNotesToTrash(listOf(id1, id2))
            val activeIds = repo.getActiveNotes().first().map { it.id }
            val trashedIds = repo.getTrashedNotes().first().map { it.id }
            assertFalse(activeIds.contains(id1))
            assertTrue(trashedIds.contains(id1))
            assertTrue(trashedIds.contains(id2))

            // Restore one note and permanently delete the other
            repo.restoreNotesFromTrash(listOf(id1))
            val restoredIds = repo.getActiveNotes().first().map { it.id }
            assertTrue(restoredIds.contains(id1))

            repo.deleteNotesPermanently(listOf(id1, id2))
        }
    }

    @Test
    fun `verify chapter outline parser formatting tools and reading progress persistence`() {
        runBlocking {
            val sampleDoc = """
                # Pendahuluan
                Paragraf pembuka cerita.
                ## Latar Belakang
                Detail cerita panjang.
                Bab 1: Pertemuan Pertama
                ### Catatan Kaki
            """.trimIndent()

            val outline = DocumentExporter.parseChapterOutline(sampleDoc)
            assertEquals(4, outline.size)
            assertEquals("Pendahuluan", outline[0].title)
            assertEquals(1, outline[0].level)
            assertEquals(1, outline[0].lineNumber)
            assertEquals("Latar Belakang", outline[1].title)
            assertEquals(2, outline[1].level)
            assertEquals("Bab 1: Pertemuan Pertama", outline[2].title)
            assertEquals(1, outline[2].level)
            assertEquals("Catatan Kaki", outline[3].title)
            assertEquals(3, outline[3].level)

            assertEquals("Novel_Baru.pdf", DocumentExporter.buildSafeFileName("Novel Baru.txt", "pdf"))
            assertEquals("Novel_Baru.md", DocumentExporter.buildSafeFileName("Novel Baru", "md"))

            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = AppDatabase.getDatabase(context)
            val repo = NoteRepository(context, db.noteDao())
            val vm = NoteViewModel(repo)

            // Verify formatting helpers on selected text and line prefixes
            vm.onContentChange(TextFieldValue("Halo dunia indah", TextRange(5, 10)))
            vm.applyInlineFormatting("**", "**")
            assertEquals("Halo **dunia** indah", vm.editorContent.value.text)

            vm.applyLinePrefix("# ")
            assertEquals("# Halo **dunia** indah", vm.editorContent.value.text)

            // Verify wordGoal, lastReadPage, and bookmarkedPages persist to Room
            val noteId = repo.saveNote(
                Note(
                    title = "Naskah Novel",
                    content = sampleDoc
                )
            )
            repo.updateWordGoal(noteId, 2000)
            repo.updateLastReadPage(noteId, 3)
            repo.updateBookmarkedPages(noteId, setOf(1, 3, 5))

            val saved = repo.getNoteById(noteId)!!
            assertEquals(2000, saved.wordGoal)
            assertEquals(3, saved.lastReadPage)
            assertEquals(setOf(1, 3, 5), saved.bookmarkedPageSet)

            repo.deleteNoteById(noteId)
        }
    }

    @Test
    fun `verify note revision snapshots and reader appearance persistence`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = AppDatabase.getDatabase(context)
            val repo = NoteRepository(context, db.noteDao())

            val noteId = repo.saveNote(
                Note(
                    title = "Draf Cerita",
                    content = "Versi pertama draf panjang untuk pengujian riwayat versi."
                )
            )

            // First auto snapshot saves cleanly
            val savedFirst = repo.saveNoteRevision(
                noteId = noteId,
                title = "Draf Cerita",
                content = "Versi pertama draf panjang untuk pengujian riwayat versi.",
                label = "Otomatis",
                force = false
            )
            assertTrue(savedFirst)

            // Identical auto snapshot is deduplicated
            val savedDuplicate = repo.saveNoteRevision(
                noteId = noteId,
                title = "Draf Cerita",
                content = "Versi pertama draf panjang untuk pengujian riwayat versi.",
                label = "Otomatis",
                force = false
            )
            assertFalse(savedDuplicate)

            // Manual snapshot with custom label saves immediately
            val savedManual = repo.saveNoteRevision(
                noteId = noteId,
                title = "Draf Cerita",
                content = "Versi kedua setelah revisi dialog utama.",
                label = "Revisi Bab 1",
                force = true
            )
            assertTrue(savedManual)

            val revisions = repo.getRevisionsForNote(noteId).first()
            assertEquals(2, revisions.size)
            assertEquals("Revisi Bab 1", revisions[0].label)

            // Deleting the note permanently cleans up its revisions
            repo.deleteNoteById(noteId)
            val afterDelete = repo.getRevisionsForNote(noteId).first()
            assertTrue(afterDelete.isEmpty())

            // Verify custom reader theme, font size, line spacing, and margins persist
            repo.setReaderTheme(ReaderTheme.SEPIA)
            repo.setReaderFontSizeSp(21f)
            repo.setReaderLineSpacing(2.0f)
            repo.setReaderMarginDp(36)

            assertEquals(ReaderTheme.SEPIA, repo.readerTheme.value)
            assertEquals(21f, repo.readerFontSizeSp.value, 0.01f)
            assertEquals(2.0f, repo.readerLineSpacing.value, 0.01f)
            assertEquals(36, repo.readerMarginDp.value)

            repo.resetReaderAppearance()
            assertEquals(ReaderTheme.CREAM, repo.readerTheme.value)
            assertEquals(24, repo.readerMarginDp.value)
        }
    }
}
