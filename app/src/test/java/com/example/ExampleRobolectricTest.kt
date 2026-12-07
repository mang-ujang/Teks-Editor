package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.Note
import com.example.data.NoteRepository
import com.example.ui.viewmodel.NoteListTab
import com.example.ui.viewmodel.NoteViewModel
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

    // Default should be locked and on ALL tab
    assertFalse(vm.isPinUnlocked.value)
    assertEquals(NoteListTab.ALL, vm.selectedTab.value)
    assertEquals("123456", vm.hiddenNotesPin.value)

    // Valid 6-digit code should be saved
    vm.setHiddenNotesPin("654321")
    assertEquals("654321", vm.hiddenNotesPin.value)

    // Entering secret code in search bar unlocks and switches to HIDDEN tab
    vm.onSearchQueryChange("654321")
    assertTrue(vm.isPinUnlocked.value)
    assertEquals(NoteListTab.HIDDEN, vm.selectedTab.value)

    // Locking hides it again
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
}
