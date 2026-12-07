package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.FindReplaceBar
import com.example.ui.components.NoteStatsDialog
import com.example.ui.viewmodel.NoteViewModel
import com.example.ui.viewmodel.SaveStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEditorScreen(
    viewModel: NoteViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val editorTitle by viewModel.editorTitle.collectAsState()
    val editorContent by viewModel.editorContent.collectAsState()
    val saveStatus by viewModel.saveStatus.collectAsState()
    val fontSizeSp by viewModel.fontSizeSp.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val canRedo by viewModel.canRedo.collectAsState()
    val isCurrentNoteHidden by viewModel.isCurrentNoteHidden.collectAsState()
    val isCurrentNotePinned by viewModel.isCurrentNotePinned.collectAsState()

    val isFindReplaceVisible by viewModel.isFindReplaceVisible.collectAsState()
    val findQuery by viewModel.findQuery.collectAsState()
    val replaceQuery by viewModel.replaceQuery.collectAsState()
    val matches by viewModel.matches.collectAsState()
    val currentMatchIndex by viewModel.currentMatchIndex.collectAsState()

    val isFullScreen by viewModel.isFullScreen.collectAsState()
    val isReaderMode by viewModel.isReaderMode.collectAsState()
    val isStatsDialogOpen by viewModel.isStatsDialogOpen.collectAsState()

    var showMenu by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    // Intercept hardware and gesture back to trigger auto-save properly
    BackHandler {
        if (isReaderMode) {
            viewModel.isReaderMode.value = false
        } else if (isFullScreen) {
            viewModel.isFullScreen.value = false
        } else {
            viewModel.closeEditor {
                onBack()
            }
        }
    }

    // Flip Book Reader Mode Screen
    if (isReaderMode) {
        val pages = viewModel.getBookPages()
        FlipBookReaderScreen(
            title = editorTitle,
            pages = pages,
            onClose = { viewModel.isReaderMode.value = false }
        )
        return
    }

    Scaffold(
        topBar = {
            if (!isFullScreen) {
                TopAppBar(
                    title = {
                        BasicTextField(
                            value = editorTitle,
                            onValueChange = { viewModel.onTitleChange(it) },
                            textStyle = TextStyle(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            singleLine = true,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { innerTextField ->
                                if (editorTitle.isEmpty()) {
                                    Text(
                                        text = "Judul Catatan",
                                        style = TextStyle(
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    )
                                }
                                innerTextField()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_title_input")
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                viewModel.closeEditor {
                                    onBack()
                                }
                            },
                            modifier = Modifier.testTag("editor_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali ke Daftar Catatan"
                            )
                        }
                    },
                    actions = {
                        // Save Button with visual status indicator
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = when (saveStatus) {
                                SaveStatus.SAVED -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                SaveStatus.UNSAVED -> MaterialTheme.colorScheme.primary
                                SaveStatus.SAVING -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .testTag("editor_save_button")
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        viewModel.saveCurrentNote {
                                            Toast.makeText(context, "Catatan tersimpan", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = if (saveStatus == SaveStatus.SAVED) Icons.Default.Check else Icons.Default.Save,
                                        contentDescription = "Simpan",
                                        tint = if (saveStatus == SaveStatus.UNSAVED) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when (saveStatus) {
                                        SaveStatus.SAVED -> "Tersimpan"
                                        SaveStatus.UNSAVED -> "Simpan"
                                        SaveStatus.SAVING -> "Menyimpan…"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (saveStatus == SaveStatus.UNSAVED) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Undo
                        IconButton(
                            onClick = { viewModel.undo() },
                            enabled = canUndo,
                            modifier = Modifier.size(36.dp).testTag("editor_undo_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo",
                                tint = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                            )
                        }

                        // Redo
                        IconButton(
                            onClick = { viewModel.redo() },
                            enabled = canRedo,
                            modifier = Modifier.size(36.dp).testTag("editor_redo_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Redo,
                                contentDescription = "Redo",
                                tint = if (canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                            )
                        }

                        // Flip Book Reading Mode
                        IconButton(
                            onClick = { viewModel.isReaderMode.value = true },
                            modifier = Modifier.size(36.dp).testTag("editor_reader_mode_button")
                        ) {
                            Icon(
                                Icons.Default.AutoStories,
                                contentDescription = "Mode Baca Flip Book",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Dropdown Menu
                        Box {
                            IconButton(
                                onClick = { showMenu = true },
                                modifier = Modifier.size(36.dp).testTag("editor_menu_button")
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Menu Lainnya")
                            }

                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Cari & Ganti") },
                                    leadingIcon = { Icon(Icons.Default.FindReplace, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        viewModel.toggleFindReplace()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Statistik Catatan") },
                                    leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        viewModel.isStatsDialogOpen.value = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Layar Penuh (Fokus)") },
                                    leadingIcon = { Icon(Icons.Default.Fullscreen, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        viewModel.isFullScreen.value = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Salin Semua Teks") },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = ClipData.newPlainText("Note Content", "${editorTitle}\n\n${editorContent.text}")
                                        clipboard.setPrimaryClip(clip)
                                        Toast.makeText(context, "Teks berhasil disalin ke clipboard", Toast.LENGTH_SHORT).show()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Bagikan Catatan") },
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_SUBJECT, editorTitle)
                                            putExtra(Intent.EXTRA_TEXT, "${editorTitle}\n\n${editorContent.text}")
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Catatan via"))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isCurrentNotePinned) "Lepas Sematan" else "Sematkan") },
                                    leadingIcon = {
                                        Icon(
                                            if (isCurrentNotePinned) Icons.Outlined.PushPin else Icons.Filled.PushPin,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        viewModel.toggleCurrentNotePinned()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isCurrentNoteHidden) "Tampilkan ke Publik" else "Sembunyikan Catatan") },
                                    leadingIcon = {
                                        Icon(
                                            if (isCurrentNoteHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        viewModel.toggleCurrentNoteHidden()
                                        Toast.makeText(
                                            context,
                                            if (isCurrentNoteHidden) "Catatan sekarang tampil di daftar utama" else "Catatan disembunyikan",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Kosongkan Teks", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.ClearAll,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        showClearConfirmDialog = true
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        floatingActionButton = {
            if (isFullScreen) {
                // Exit fullscreen button
                FloatingActionButton(
                    onClick = { viewModel.isFullScreen.value = false },
                    modifier = Modifier.testTag("exit_fullscreen_button"),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Icon(Icons.Default.FullscreenExit, contentDescription = "Keluar Layar Penuh")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // Find and Replace Bar
            FindReplaceBar(
                visible = isFindReplaceVisible && !isFullScreen,
                findQuery = findQuery,
                onFindQueryChange = { viewModel.onFindQueryChange(it) },
                replaceQuery = replaceQuery,
                onReplaceQueryChange = { viewModel.onReplaceQueryChange(it) },
                matchCount = matches.size,
                currentMatchIndex = currentMatchIndex,
                onNextMatch = { viewModel.findNext() },
                onPrevMatch = { viewModel.findPrevious() },
                onReplaceCurrent = { viewModel.replaceCurrent() },
                onReplaceAll = { viewModel.replaceAll() },
                onClose = { viewModel.isFindReplaceVisible.value = false }
            )

            // Main Editor Canvas (scrollable, responsive, multiline)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                val scrollState = rememberScrollState()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                ) {
                    BasicTextField(
                        value = editorContent,
                        onValueChange = { viewModel.onContentChange(it) },
                        textStyle = TextStyle(
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.55f).sp,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(600.dp.coerceAtLeast(800.dp))
                            .testTag("editor_content_input"),
                        decorationBox = { innerTextField ->
                            if (editorContent.text.isEmpty()) {
                                Text(
                                    text = "Mulai menulis catatan atau ide Anda di sini…\n\nTips:\n• Tekan ikon buku di kanan atas untuk Mode Baca Flip Book.\n• Gunakan menu (...) untuk Cari & Ganti kata, Statistik, dan Layar Penuh.",
                                    style = TextStyle(
                                        fontSize = fontSizeSp.sp,
                                        lineHeight = (fontSizeSp * 1.55f).sp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                                    )
                                )
                            }
                            innerTextField()
                        }
                    )
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }
    }

    // Clear Confirmation Dialog
    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Kosongkan Teks?") },
            text = { Text("Semua teks dalam catatan ini akan dihapus. Anda tetap dapat menggunakan tombol Undo untuk mengembalikannya.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearEditorText()
                        showClearConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Kosongkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Stats Dialog
    if (isStatsDialogOpen) {
        NoteStatsDialog(
            title = editorTitle,
            content = editorContent.text,
            onDismiss = { viewModel.isStatsDialogOpen.value = false }
        )
    }
}
