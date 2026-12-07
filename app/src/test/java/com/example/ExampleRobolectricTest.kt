package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.FileLanguage
import com.example.data.Note
import com.example.data.NoteRepository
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
        assertEquals("Text Editor", appName)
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
}
