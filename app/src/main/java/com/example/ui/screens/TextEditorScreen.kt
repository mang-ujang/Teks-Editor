package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.AppThemeMode
import com.example.data.FileLanguage
import com.example.data.Note
import com.example.ui.components.ChapterOutlineSheet
import com.example.ui.components.ExportDocumentDialog
import com.example.ui.components.FindReplaceBar
import com.example.ui.components.NoteOrganizeDialog
import com.example.ui.components.NoteStatsDialog
import com.example.ui.components.SetNotePasswordDialog
import com.example.ui.components.VersionHistorySheet
import com.example.ui.components.WordGoalDialog
import com.example.ui.components.WordGoalProgressBar
import com.example.ui.components.WritingFormatToolbar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LoraFontFamily
import com.example.ui.util.DocumentExporter
import com.example.ui.util.SyntaxHighlightTransformation
import com.example.ui.viewmodel.NoteViewModel
import com.example.ui.viewmodel.SaveStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEditorScreen(
    viewModel: NoteViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentNoteId by viewModel.currentNoteId.collectAsState()
    val editorTitle by viewModel.editorTitle.collectAsState()
    val editorContent by viewModel.editorContent.collectAsState()
    val editorLanguage by viewModel.editorLanguage.collectAsState()
    val editorFolder by viewModel.editorFolder.collectAsState()
    val editorTags by viewModel.editorTags.collectAsState()
    val availableFolders by viewModel.availableFolders.collectAsState()
    val allKnownTags by viewModel.allKnownTags.collectAsState()
    val saveStatus by viewModel.saveStatus.collectAsState()
    val lastAutoSaveTimeText by viewModel.lastAutoSaveTimeText.collectAsState()
    val fontSizeSp by viewModel.fontSizeSp.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val showLineNumbers by viewModel.showLineNumbers.collectAsState()
    val syntaxHighlightEnabled by viewModel.syntaxHighlightEnabled.collectAsState()
    val autoSaveEnabled by viewModel.autoSaveEnabled.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val canRedo by viewModel.canRedo.collectAsState()
    val isCurrentNoteHidden by viewModel.isCurrentNoteHidden.collectAsState()
    val isCurrentNotePinned by viewModel.isCurrentNotePinned.collectAsState()
    val currentNotePassword by viewModel.currentNotePassword.collectAsState()
    val isMarkdownPreview by viewModel.isMarkdownPreviewMode.collectAsState()

    val isFindReplaceVisible by viewModel.isFindReplaceVisible.collectAsState()
    val findQuery by viewModel.findQuery.collectAsState()
    val replaceQuery by viewModel.replaceQuery.collectAsState()
    val matches by viewModel.matches.collectAsState()
    val currentMatchIndex by viewModel.currentMatchIndex.collectAsState()
    val scrollToMatchTrigger by viewModel.scrollToMatchTrigger.collectAsState()

    val isFullScreen by viewModel.isFullScreen.collectAsState()
    val isReaderMode by viewModel.isReaderMode.collectAsState()
    val isStatsDialogOpen by viewModel.isStatsDialogOpen.collectAsState()
    val editorWordGoal by viewModel.editorWordGoal.collectAsState()
    val readerCurrentPage by viewModel.readerCurrentPage.collectAsState()
    val readerBookmarkedPages by viewModel.readerBookmarkedPages.collectAsState()
    val outlineJumpOffset by viewModel.outlineJumpOffset.collectAsState()
    val currentNoteRevisions by viewModel.currentNoteRevisions.collectAsState()
    val readerTheme by viewModel.readerTheme.collectAsState()
    val readerFontSizeSp by viewModel.readerFontSizeSp.collectAsState()
    val readerLineSpacing by viewModel.readerLineSpacing.collectAsState()
    val readerMarginDp by viewModel.readerMarginDp.collectAsState()

    var showMenu by remember { mutableStateOf(false) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showEditorPasswordDialog by remember { mutableStateOf(false) }
    var showEditorOrganizeDialog by remember { mutableStateOf(false) }
    var showOutlineSheet by remember { mutableStateOf(false) }
    var showWordGoalDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showVersionHistorySheet by remember { mutableStateOf(false) }

    val chapterOutline = remember(editorContent.text) {
        DocumentExporter.parseChapterOutline(editorContent.text)
    }
    val currentWordCount = remember(editorContent.text) {
        editorContent.text.trim().takeIf { it.isNotEmpty() }?.split(Regex("\\s+"))?.size ?: 0
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCurrentNoteAsPdf(context, uri) { success ->
                Toast.makeText(
                    context,
                    if (success) "Berhasil mengekspor PDF" else "Gagal mengekspor PDF",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val exportMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCurrentNoteAsMarkdown(context, uri) { success ->
                Toast.makeText(
                    context,
                    if (success) "Berhasil mengekspor Markdown (.md)" else "Gagal mengekspor Markdown",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    // Flush autosave immediately whenever app pauses/stops or screen disposes so zero data is ever lost
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.flushAutoSaveImmediate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.flushAutoSaveImmediate()
        }
    }

    // Intercept hardware and gesture back to trigger auto-save properly
    BackHandler {
        if (isReaderMode) {
            viewModel.isReaderMode.value = false
        } else if (isMarkdownPreview) {
            viewModel.isMarkdownPreviewMode.value = false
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
            initialPage = readerCurrentPage,
            bookmarkedPages = readerBookmarkedPages,
            readerTheme = readerTheme,
            fontSizeSp = readerFontSizeSp,
            lineSpacingMultiplier = readerLineSpacing,
            horizontalMarginDp = readerMarginDp,
            onReaderThemeChange = { viewModel.setReaderTheme(it) },
            onFontSizeChange = { viewModel.setReaderFontSizeSp(it) },
            onLineSpacingChange = { viewModel.setReaderLineSpacing(it) },
            onMarginChange = { viewModel.setReaderMarginDp(it) },
            onResetAppearance = { viewModel.resetReaderAppearance() },
            onPageChanged = { pageIdx -> viewModel.onReaderPageChanged(pageIdx) },
            onToggleBookmark = { pageIdx -> viewModel.toggleBookmarkPage(pageIdx) },
            onClose = { viewModel.isReaderMode.value = false }
        )
        return
    }

    val activeSearchMatches = if (isFindReplaceVisible && findQuery.isNotEmpty()) matches else emptyList()
    val activeMatchLine = remember(activeSearchMatches, currentMatchIndex, editorContent.text) {
        if (activeSearchMatches.isNotEmpty() && currentMatchIndex in activeSearchMatches.indices) {
            val offset = activeSearchMatches[currentMatchIndex].first.coerceIn(0, editorContent.text.length)
            editorContent.text.substring(0, offset).count { it == '\n' } + 1
        } else {
            null
        }
    }

    val visualTransformation = remember(
        editorLanguage,
        isDark,
        syntaxHighlightEnabled,
        activeSearchMatches,
        currentMatchIndex
    ) {
        if ((syntaxHighlightEnabled && editorLanguage != FileLanguage.TEXT) || activeSearchMatches.isNotEmpty()) {
            SyntaxHighlightTransformation(
                language = editorLanguage,
                isDarkTheme = isDark,
                syntaxHighlightEnabled = syntaxHighlightEnabled,
                searchMatches = activeSearchMatches,
                activeMatchIndex = if (activeSearchMatches.isNotEmpty()) currentMatchIndex else -1
            )
        } else {
            VisualTransformation.None
        }
    }

    val editorFontFamily = if (editorLanguage.isCodeFormat) JetBrainsMonoFontFamily else LoraFontFamily

    // Compute current cursor line & column and total logical lines
    val cursorOffset = editorContent.selection.start.coerceIn(0, editorContent.text.length)
    val textBeforeCursor = editorContent.text.substring(0, cursorOffset)
    val currentLineNumber = textBeforeCursor.count { it == '\n' } + 1
    val lastNewlineIdx = textBeforeCursor.lastIndexOf('\n')
    val currentColumnNumber = if (lastNewlineIdx == -1) cursorOffset + 1 else cursorOffset - lastNewlineIdx
    val logicalLines = remember(editorContent.text) {
        editorContent.text.split('\n')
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
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            singleLine = true,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { innerTextField ->
                                if (editorTitle.isEmpty()) {
                                    Text(
                                        text = "Judul File / Catatan",
                                        style = TextStyle(
                                            fontSize = 17.sp,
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
                        // Language / Syntax Selector Chip
                        Box {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .clickable { showLanguageMenu = true }
                                    .testTag("editor_language_selector")
                            ) {
                                Text(
                                    text = editorLanguage.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showLanguageMenu,
                                onDismissRequest = { showLanguageMenu = false }
                            ) {
                                FileLanguage.entries.forEach { lang ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = lang.displayName,
                                                fontWeight = if (lang == editorLanguage) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            showLanguageMenu = false
                                            viewModel.onLanguageChange(lang)
                                        }
                                    )
                                }
                            }
                        }

                        // Save Button with visual status indicator
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = when (saveStatus) {
                                SaveStatus.SAVED -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                SaveStatus.UNSAVED -> MaterialTheme.colorScheme.primary
                                SaveStatus.SAVING -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .clickable {
                                    viewModel.saveCurrentNote {
                                        Toast.makeText(context, "Catatan tersimpan", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .testTag("editor_save_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (saveStatus == SaveStatus.SAVED) Icons.Default.Check else Icons.Default.Save,
                                    contentDescription = "Simpan",
                                    tint = if (saveStatus == SaveStatus.UNSAVED) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = when (saveStatus) {
                                        SaveStatus.SAVED -> "Tersimpan"
                                        SaveStatus.UNSAVED -> "Simpan"
                                        SaveStatus.SAVING -> "Menyimpan…"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (saveStatus == SaveStatus.UNSAVED) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Undo
                        IconButton(
                            onClick = { viewModel.undo() },
                            enabled = canUndo,
                            modifier = Modifier.size(32.dp).testTag("editor_undo_button")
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
                            modifier = Modifier.size(32.dp).testTag("editor_redo_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Redo,
                                contentDescription = "Redo",
                                tint = if (canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                            )
                        }

                        // Markdown Preview toggle (when editing Markdown/README)
                        if (editorLanguage == FileLanguage.MARKDOWN) {
                            IconButton(
                                onClick = {
                                    viewModel.isMarkdownPreviewMode.value = !isMarkdownPreview
                                },
                                modifier = Modifier.size(32.dp).testTag("editor_markdown_preview_button")
                            ) {
                                Icon(
                                    imageVector = if (isMarkdownPreview) Icons.Default.Edit else Icons.Default.Preview,
                                    contentDescription = "Pratinjau Markdown",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Flip Book Reading Mode
                        IconButton(
                            onClick = { viewModel.isReaderMode.value = true },
                            modifier = Modifier.size(32.dp).testTag("editor_reader_mode_button")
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
                                modifier = Modifier.size(34.dp).testTag("editor_menu_button")
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Menu Lainnya")
                            }

                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Daftar Isi / Outline (${chapterOutline.size})") },
                                    leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showOutlineSheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (editorWordGoal > 0) {
                                                "Target Kata ($currentWordCount/$editorWordGoal)"
                                            } else {
                                                "Target Jumlah Kata"
                                            }
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showWordGoalDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Riwayat Versi (${currentNoteRevisions.size})") },
                                    leadingIcon = { Icon(Icons.Default.History, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showVersionHistorySheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Ekspor ke PDF / Markdown") },
                                    leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showExportDialog = true
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Atur Folder & Tag") },
                                    leadingIcon = { Icon(Icons.Default.Label, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showEditorOrganizeDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Pilih Bahasa / Format Sintaks (${editorLanguage.badge})") },
                                    leadingIcon = { Icon(Icons.Default.Code, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showLanguageMenu = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (showLineNumbers) "Sembunyikan Nomor Baris" else "Tampilkan Nomor Baris") },
                                    leadingIcon = { Icon(Icons.Default.FormatListNumbered, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        viewModel.setShowLineNumbers(!showLineNumbers)
                                    }
                                )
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
                                    text = { Text(if (currentNotePassword.isNotBlank()) "Ubah/Hapus Password Catatan" else "Beri Password Catatan") },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showEditorPasswordDialog = true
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
                activeMatchLine = activeMatchLine,
                onNextMatch = { viewModel.findNext() },
                onPrevMatch = { viewModel.findPrevious() },
                onReplaceCurrent = { viewModel.replaceCurrent() },
                onReplaceAll = { viewModel.replaceAll() },
                onClose = { viewModel.isFindReplaceVisible.value = false }
            )

            // Compact Folder & Tags Metadata Strip for quick organization while writing
            if (!isFullScreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (editorFolder.isNotBlank()) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        },
                        modifier = Modifier
                            .clickable { showEditorOrganizeDialog = true }
                            .testTag("editor_folder_tag_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = "Atur Folder dan Tag",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = editorFolder.ifBlank { "Tambah Folder / Tag" },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    editorTags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.clickable { showEditorOrganizeDialog = true }
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Quick Chapter Outline chip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier
                            .clickable { showOutlineSheet = true }
                            .testTag("editor_outline_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = "Buka Daftar Isi",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (chapterOutline.isNotEmpty()) {
                                    "Daftar Isi (${chapterOutline.size})"
                                } else {
                                    "Daftar Isi"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Quick Word Goal chip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (editorWordGoal > 0) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        },
                        modifier = Modifier
                            .clickable { showWordGoalDialog = true }
                            .testTag("editor_word_goal_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = "Atur Target Kata",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (editorWordGoal > 0) {
                                    "$currentWordCount/$editorWordGoal kata"
                                } else {
                                    "Target Kata"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Quick Version History chip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .clickable { showVersionHistorySheet = true }
                            .testTag("editor_version_history_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Riwayat Versi",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (currentNoteRevisions.isNotEmpty()) {
                                    "Riwayat (${currentNoteRevisions.size})"
                                } else {
                                    "Riwayat"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Quick Export PDF / Markdown chip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .clickable { showExportDialog = true }
                            .testTag("editor_export_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "Ekspor Catatan",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Ekspor",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))

                // Per-Note Word Count Goal Progress Bar
                if (editorWordGoal > 0) {
                    WordGoalProgressBar(
                        currentWords = currentWordCount,
                        wordGoal = editorWordGoal,
                        onClick = { showWordGoalDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                }
            }

            // Quick Formatting Toolbar (prose & Markdown) or Coding Symbol Bar (code languages)
            if (!isMarkdownPreview && !isFullScreen) {
                if (editorLanguage == FileLanguage.TEXT || editorLanguage == FileLanguage.MARKDOWN) {
                    WritingFormatToolbar(
                        onLinePrefix = { prefix -> viewModel.applyLinePrefix(prefix) },
                        onInlineFormat = { prefix, suffix, placeholder ->
                            viewModel.applyInlineFormatting(prefix, suffix, placeholder)
                        },
                        onInsertSnippet = { snippet -> viewModel.insertCodeSnippet(snippet) }
                    )
                } else {
                    CodeQuickSymbolBar(
                        onInsertSymbol = { symbol -> viewModel.insertCodeSnippet(symbol) }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            }

            // Main Editor / Markdown Preview area
            var editorViewportHeightPx by remember { mutableIntStateOf(0) }
            val density = LocalDensity.current
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { editorViewportHeightPx = it.height }
            ) {
                if (isMarkdownPreview && editorLanguage == FileLanguage.MARKDOWN) {
                    MarkdownReaderPreview(
                        markdownText = editorContent.text,
                        fontSizeSp = fontSizeSp
                    )
                } else {
                    val scrollState = rememberScrollState()
                    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
                    val lineHeightSp = (fontSizeSp * if (editorLanguage.isCodeFormat) 1.55f else 1.68f).sp
                    val topPaddingPx = remember(density) { with(density) { 8.dp.toPx() } }

                    // Automatically scroll the active search match into clear view on screen
                    LaunchedEffect(
                        scrollToMatchTrigger,
                        textLayoutResult != null,
                        editorViewportHeightPx
                    ) {
                        val layout = textLayoutResult ?: return@LaunchedEffect
                        if (!isFindReplaceVisible || activeSearchMatches.isEmpty()) return@LaunchedEffect
                        if (currentMatchIndex !in activeSearchMatches.indices) return@LaunchedEffect

                        val targetRange = activeSearchMatches[currentMatchIndex]
                        val textLength = layout.layoutInput.text.length
                        if (textLength == 0) return@LaunchedEffect

                        val safeOffset = targetRange.first.coerceIn(0, textLength - 1)
                        val matchBox = layout.getBoundingBox(safeOffset)
                        val matchTopY = topPaddingPx + matchBox.top
                        val desiredOffsetFromTop = if (editorViewportHeightPx > 0) {
                            editorViewportHeightPx * 0.30f
                        } else {
                            120f
                        }
                        val targetScrollY = (matchTopY - desiredOffsetFromTop)
                            .toInt()
                            .coerceIn(0, scrollState.maxValue)
                        scrollState.animateScrollTo(targetScrollY)
                    }

                    // Smoothly scroll to the selected chapter from Daftar Isi / Outline
                    LaunchedEffect(
                        outlineJumpOffset,
                        textLayoutResult != null,
                        editorViewportHeightPx
                    ) {
                        val jump = outlineJumpOffset ?: return@LaunchedEffect
                        val layout = textLayoutResult ?: return@LaunchedEffect
                        val textLength = layout.layoutInput.text.length
                        if (textLength == 0) return@LaunchedEffect

                        val safeOffset = jump.first.coerceIn(0, textLength - 1)
                        val chapterBox = layout.getBoundingBox(safeOffset)
                        val chapterTopY = topPaddingPx + chapterBox.top
                        val desiredTopMargin = if (editorViewportHeightPx > 0) {
                            editorViewportHeightPx * 0.14f
                        } else {
                            64f
                        }
                        val targetScrollY = (chapterTopY - desiredTopMargin)
                            .toInt()
                            .coerceIn(0, scrollState.maxValue)
                        scrollState.animateScrollTo(targetScrollY)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(vertical = 8.dp)
                    ) {
                        // Synchronized Line Numbering Gutter
                        if (showLineNumbers) {
                            LineNumberGutter(
                                text = editorContent.text,
                                logicalLineCount = logicalLines.size,
                                currentLineNumber = currentLineNumber,
                                textLayoutResult = textLayoutResult,
                                fontSizeSp = fontSizeSp,
                                lineHeightSp = lineHeightSp
                            )

                            VerticalDivider(
                                modifier = Modifier
                                    .width(1.dp)
                                    .heightIn(min = 700.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            )
                        }

                        // Main Text / Code Field with Syntax Highlighting
                        BasicTextField(
                            value = editorContent,
                            onValueChange = { viewModel.onContentChange(it) },
                            visualTransformation = visualTransformation,
                            onTextLayout = { layoutResult ->
                                textLayoutResult = layoutResult
                            },
                            textStyle = TextStyle(
                                fontSize = fontSizeSp.sp,
                                lineHeight = lineHeightSp,
                                fontFamily = editorFontFamily,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .padding(
                                    start = if (showLineNumbers) 10.dp else 18.dp,
                                    end = 16.dp,
                                    bottom = 120.dp
                                )
                                .heightIn(min = 680.dp)
                                .testTag("editor_content_input"),
                            decorationBox = { innerTextField ->
                                if (editorContent.text.isEmpty()) {
                                    Text(
                                        text = "Mulai menulis catatan atau kode (${editorLanguage.displayName}) di sini…\n\nTips:\n• Tekan chip [${editorLanguage.badge}] di atas untuk memilih sintaks HTML, CSS, JS, Python, JSON, XML, YAML, atau Markdown.\n• Nomor baris & Syntax Highlighting aktif otomatis.",
                                        style = TextStyle(
                                            fontSize = fontSizeSp.sp,
                                            lineHeight = lineHeightSp,
                                            fontFamily = editorFontFamily,
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                        )
                                    )
                                }
                                innerTextField()
                            }
                        )
                    }
                }
            }

            // Bottom Editor Status Bar (Line:Col, Total Lines, Language, Auto-Save Timestamp)
            if (!isFullScreen) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Brs $currentLineNumber, Kol $currentColumnNumber • $currentWordCount kata • ${logicalLines.size} baris",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = buildString {
                                append(editorLanguage.badge)
                                if (autoSaveEnabled) {
                                    append(" • Auto-save")
                                    if (lastAutoSaveTimeText.isNotBlank()) {
                                        append(" ($lastAutoSaveTimeText)")
                                    }
                                }
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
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

    // Note Password Dialog directly inside Editor
    if (showEditorPasswordDialog && currentNoteId != null) {
        val tempNote = Note(
            id = currentNoteId ?: 0L,
            title = editorTitle,
            content = editorContent.text,
            isPinned = isCurrentNotePinned,
            isHidden = isCurrentNoteHidden,
            notePassword = currentNotePassword,
            fileLanguage = editorLanguage.id
        )
        SetNotePasswordDialog(
            note = tempNote,
            onDismiss = { showEditorPasswordDialog = false },
            onSavePassword = { pw ->
                viewModel.setNotePassword(tempNote, pw)
                showEditorPasswordDialog = false
                Toast.makeText(context, "Password catatan disimpan", Toast.LENGTH_SHORT).show()
            },
            onRemovePassword = {
                viewModel.removeNotePassword(tempNote)
                showEditorPasswordDialog = false
                Toast.makeText(context, "Password catatan dihapus", Toast.LENGTH_SHORT).show()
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

    // Folder & Tags Organizer Dialog
    if (showEditorOrganizeDialog) {
        val noteId = currentNoteId
        if (noteId != null) {
            NoteOrganizeDialog(
                noteTitle = editorTitle,
                initialFolder = editorFolder,
                initialTags = editorTags,
                availableFolders = availableFolders,
                availableTags = allKnownTags,
                onSave = { folder, tags ->
                    viewModel.updateNoteFolderAndTags(noteId, folder, tags)
                    showEditorOrganizeDialog = false
                },
                onDismiss = { showEditorOrganizeDialog = false }
            )
        }
    }

    // Chapter Outline Bottom Sheet
    if (showOutlineSheet) {
        ChapterOutlineSheet(
            items = chapterOutline,
            onSelectChapter = { item ->
                viewModel.jumpToOutlineOffset(item.charOffset)
            },
            onInsertNewChapter = {
                val nextNum = chapterOutline.count { it.level == 1 } + 1
                val prefix = if (editorContent.text.isEmpty() || editorContent.text.endsWith("\n\n")) {
                    "# Bab $nextNum: "
                } else if (editorContent.text.endsWith("\n")) {
                    "\n# Bab $nextNum: "
                } else {
                    "\n\n# Bab $nextNum: "
                }
                viewModel.insertCodeSnippet(prefix)
            },
            onDismiss = { showOutlineSheet = false }
        )
    }

    // Word Goal Picker Dialog
    if (showWordGoalDialog) {
        WordGoalDialog(
            currentWords = currentWordCount,
            currentGoal = editorWordGoal,
            onSaveGoal = { newGoal ->
                viewModel.setCurrentNoteWordGoal(newGoal)
                showWordGoalDialog = false
                Toast.makeText(
                    context,
                    if (newGoal > 0) "Target $newGoal kata disimpan" else "Target kata dihapus",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = { showWordGoalDialog = false }
        )
    }

    // Single-Note Export Dialog (PDF / Markdown)
    if (showExportDialog) {
        ExportDocumentDialog(
            noteTitle = editorTitle,
            wordCount = currentWordCount,
            onExportPdf = {
                val fileName = DocumentExporter.buildSafeFileName(editorTitle, "pdf")
                exportPdfLauncher.launch(fileName)
            },
            onExportMarkdown = {
                val fileName = DocumentExporter.buildSafeFileName(editorTitle, "md")
                exportMarkdownLauncher.launch(fileName)
            },
            onDismiss = { showExportDialog = false }
        )
    }

    // Note Version History / Draft Snapshots Sheet
    if (showVersionHistorySheet) {
        VersionHistorySheet(
            revisions = currentNoteRevisions,
            currentTitle = editorTitle,
            currentContent = editorContent.text,
            onCreateSnapshot = { label ->
                viewModel.createManualSnapshot(label) { saved ->
                    Toast.makeText(
                        context,
                        if (saved) "Snapshot berhasil disimpan" else "Tidak ada perubahan baru",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onRestoreRevision = { revision ->
                viewModel.restoreRevision(revision) {
                    Toast.makeText(context, "Versi catatan berhasil dipulihkan", Toast.LENGTH_SHORT).show()
                }
            },
            onDeleteRevision = { revId ->
                viewModel.deleteRevision(revId)
            },
            onDismiss = { showVersionHistorySheet = false }
        )
    }
}

@Composable
private fun LineNumberGutter(
    text: String,
    logicalLineCount: Int,
    currentLineNumber: Int,
    textLayoutResult: TextLayoutResult?,
    fontSizeSp: Float,
    lineHeightSp: androidx.compose.ui.unit.TextUnit
) {
    // Calculate how many visual wrapped lines each logical line occupies so gutter stays aligned
    val wrappedCounts = remember(text, textLayoutResult) {
        val layout = textLayoutResult
        if (layout == null || text.isEmpty()) {
            IntArray(logicalLineCount.coerceAtLeast(1)) { 1 }
        } else {
            val counts = IntArray(logicalLineCount.coerceAtLeast(1)) { 1 }
            var lineIdx = 0
            var charStart = 0
            val length = text.length
            while (lineIdx < counts.size && charStart <= length) {
                val nextNewline = text.indexOf('\n', charStart)
                val charEnd = if (nextNewline == -1) length else nextNewline
                val safeStart = charStart.coerceIn(0, length)
                val safeEnd = charEnd.coerceIn(safeStart, length)
                val startVisualLine = layout.getLineForOffset(safeStart)
                val endVisualLine = layout.getLineForOffset(safeEnd)
                counts[lineIdx] = (endVisualLine - startVisualLine + 1).coerceAtLeast(1)
                if (nextNewline == -1) break
                charStart = nextNewline + 1
                lineIdx++
            }
            counts
        }
    }

    Column(
        modifier = Modifier
            .widthIn(min = 38.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(horizontal = 6.dp)
            .testTag("editor_line_numbers_gutter"),
        horizontalAlignment = Alignment.End
    ) {
        for (i in 0 until logicalLineCount.coerceAtLeast(1)) {
            val lineNum = i + 1
            val isCurrent = lineNum == currentLineNumber
            val visualLines = wrappedCounts.getOrElse(i) { 1 }

            Text(
                text = buildString {
                    append(lineNum)
                    repeat(visualLines - 1) {
                        append("\n ")
                    }
                },
                style = TextStyle(
                    fontSize = fontSizeSp.sp,
                    lineHeight = lineHeightSp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    color = if (isCurrent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                    textAlign = TextAlign.End
                )
            )
        }
    }
}

@Composable
private fun CodeQuickSymbolBar(
    onInsertSymbol: (String) -> Unit
) {
    val symbols = listOf(
        "  " to "Tab",
        "{" to "{",
        "}" to "}",
        "(" to "(",
        ")" to ")",
        "[" to "[",
        "]" to "]",
        "<" to "<",
        ">" to ">",
        "/" to "/",
        "=" to "=",
        ":" to ":",
        ";" to ";",
        "\"" to "\"",
        "'" to "'",
        "#" to "#",
        "-" to "-",
        "_" to "_"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("code_quick_symbol_bar"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        symbols.forEach { (insertVal, label) ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.clickable { onInsertSymbol(insertVal) }
            ) {
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun MarkdownReaderPreview(
    markdownText: String,
    fontSizeSp: Float
) {
    val lines = remember(markdownText) { markdownText.split("\n") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("markdown_preview_container"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        var inCodeBlock = false
        val codeBuffer = StringBuilder()

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("```")) {
                if (inCodeBlock) {
                    // Render accumulated code block
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = codeBuffer.toString().trimEnd(),
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = (fontSizeSp - 1f).sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    codeBuffer.clear()
                    inCodeBlock = false
                } else {
                    inCodeBlock = true
                }
                continue
            }

            if (inCodeBlock) {
                codeBuffer.appendLine(line)
                continue
            }

            when {
                trimmed.startsWith("# ") -> {
                    Text(
                        text = trimmed.removePrefix("# "),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = trimmed.removePrefix("## "),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
                trimmed.startsWith("### ") -> {
                    Text(
                        text = trimmed.removePrefix("### "),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    Row(modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            text = "•  ",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = fontSizeSp.sp
                        )
                        Text(
                            text = trimmed.substring(2),
                            fontSize = fontSizeSp.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                trimmed.startsWith("> ") -> {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = trimmed.removePrefix("> "),
                            fontStyle = FontStyle.Italic,
                            fontSize = fontSizeSp.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                trimmed.isEmpty() -> {
                    Spacer(modifier = Modifier.height(4.dp))
                }
                else -> {
                    Text(
                        text = line,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.5f).sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}
