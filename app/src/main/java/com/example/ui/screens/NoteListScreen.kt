package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.BackupRestoreDialog
import com.example.ui.components.BatchTagDialog
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.FolderAndTagFilterStrip
import com.example.ui.components.FolderManagerDialog
import com.example.ui.components.FolderPickerDialog
import com.example.ui.components.GlobalSearchDialog
import com.example.ui.components.HiddenNotesPinDialog
import com.example.ui.components.NewFileTemplateDialog
import com.example.ui.components.NoteItemCard
import com.example.ui.components.NoteOrganizeDialog
import com.example.ui.components.NotePasswordDialog
import com.example.ui.components.PermanentDeleteConfirmDialog
import com.example.ui.components.RenameDialog
import com.example.ui.components.SelectionBottomActionBar
import com.example.ui.components.SelectionTopAppBar
import com.example.ui.components.SetNotePasswordDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.TrashRetentionBanner
import com.example.ui.theme.LoraFontFamily
import com.example.ui.viewmodel.NoteListTab
import com.example.ui.viewmodel.NoteViewModel
import com.example.ui.viewmodel.SortOrder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteListScreen(
    viewModel: NoteViewModel,
    onOpenNote: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val notes by viewModel.notesList.collectAsState()
    val trashedNotes by viewModel.trashedNotes.collectAsState()
    val trashedCount by viewModel.trashedCount.collectAsState()
    val isTrashView by viewModel.isTrashView.collectAsState()

    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val isPinUnlocked by viewModel.isPinUnlocked.collectAsState()

    val selectedFolder by viewModel.selectedFolder.collectAsState()
    val selectedTag by viewModel.selectedTag.collectAsState()
    val availableFolders by viewModel.availableFolders.collectAsState()
    val availableTags by viewModel.availableTags.collectAsState()
    val allKnownTags by viewModel.allKnownTags.collectAsState()
    val folderNoteCounts by viewModel.folderNoteCounts.collectAsState()

    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val selectedNoteIds by viewModel.selectedNoteIds.collectAsState()
    val undoTrashBanner by viewModel.undoTrashBanner.collectAsState()

    val isGlobalSearchOpen by viewModel.isGlobalSearchDialogOpen.collectAsState()
    val globalSearchQuery by viewModel.globalSearchQuery.collectAsState()
    val globalSearchResults by viewModel.globalSearchResults.collectAsState()

    val isBackupDialogOpen by viewModel.isBackupDialogOpen.collectAsState()
    val localBackups by viewModel.localBackups.collectAsState()
    val backupStatusMessage by viewModel.backupStatusMessage.collectAsState()

    val isNewFileTemplateOpen by viewModel.isNewFileTemplateDialogOpen.collectAsState()
    val isFolderManagerOpen by viewModel.isFolderManagerDialogOpen.collectAsState()
    val isBatchMoveFolderOpen by viewModel.isBatchMoveFolderDialogOpen.collectAsState()
    val isBatchTagOpen by viewModel.isBatchTagDialogOpen.collectAsState()
    val isEmptyTrashConfirmOpen by viewModel.isEmptyTrashConfirmOpen.collectAsState()
    val isPermanentDeleteBatchConfirmOpen by viewModel.isPermanentDeleteBatchConfirmOpen.collectAsState()

    val deleteTarget by viewModel.deleteNoteTarget.collectAsState()
    val permanentDeleteTarget by viewModel.permanentDeleteTarget.collectAsState()
    val renameTarget by viewModel.renameNoteTarget.collectAsState()
    val organizeTarget by viewModel.organizeNoteTarget.collectAsState()
    val passwordVerifyTarget by viewModel.passwordVerifyTarget.collectAsState()
    val setPasswordTarget by viewModel.setPasswordTarget.collectAsState()
    val isSettingsOpen by viewModel.isSettingsDialogOpen.collectAsState()
    val isPinUnlockOpen by viewModel.isPinUnlockDialogOpen.collectAsState()

    val themeMode by viewModel.themeMode.collectAsState()
    val fontSizeSp by viewModel.fontSizeSp.collectAsState()
    val autoSaveEnabled by viewModel.autoSaveEnabled.collectAsState()
    val showLineNumbers by viewModel.showLineNumbers.collectAsState()
    val syntaxHighlightEnabled by viewModel.syntaxHighlightEnabled.collectAsState()
    val hiddenPin by viewModel.hiddenNotesPin.collectAsState()

    var isSearchExpanded by remember { mutableStateOf(false) }
    var isSortMenuExpanded by remember { mutableStateOf(false) }
    var isOverflowMenuExpanded by remember { mutableStateOf(false) }
    var pendingHighlightAfterPassword by remember { mutableStateOf<String?>(null) }

    val displayedNotes = if (isTrashView) trashedNotes else notes
    val allDisplayedSelected = displayedNotes.isNotEmpty() &&
        displayedNotes.all { it.id in selectedNoteIds }

    // Undo snackbar whenever notes are moved to Trash
    LaunchedEffect(undoTrashBanner) {
        val banner = undoTrashBanner ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = banner.message,
            actionLabel = "Urungkan",
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoLastTrash()
        } else {
            viewModel.dismissUndoTrashBanner()
        }
    }

    // SAF Launcher to open/import external source code, JSON, XML, YAML, Markdown, or text file
    val openExternalFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importExternalFile(uri) {
                viewModel.isNewFileTemplateDialogOpen.value = false
                onOpenNote()
            }
        }
    }

    // SAF Launcher to export ZIP backup archive to user-selected device location
    val exportBackupZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    // SAF Launcher to restore/import ZIP archive from user-selected device location
    val importBackupZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreBackupFromUri(uri)
        }
    }

    LaunchedEffect(isPinUnlocked) {
        if (isPinUnlocked) {
            isSearchExpanded = false
        }
    }

    // Back button handling across multi-select, Trash view, and Hidden Notes tab
    BackHandler(enabled = isSelectionMode) {
        viewModel.clearSelection()
    }
    BackHandler(enabled = !isSelectionMode && isTrashView) {
        viewModel.closeTrashView()
    }
    BackHandler(enabled = !isSelectionMode && !isTrashView && selectedTab == NoteListTab.HIDDEN) {
        viewModel.lockHiddenNotes()
    }

    // Pull-down (swipe down) threshold to trigger hidden menu PIN dialog
    val triggerThresholdPx = remember(density) { with(density) { 88.dp.toPx() } }
    val maxPullPx = remember(density) { with(density) { 140.dp.toPx() } }
    var pullOffsetPx by remember { mutableFloatStateOf(0f) }
    val animatedPullOffset by animateFloatAsState(
        targetValue = pullOffsetPx,
        label = "pull_down_offset"
    )

    val swipeDownConnection = remember(isPinUnlocked, selectedTab, isTrashView, isSelectionMode) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pullOffsetPx > 0f && available.y < 0f && source == NestedScrollSource.UserInput) {
                    val consumedY = available.y.coerceAtLeast(-pullOffsetPx)
                    pullOffsetPx = (pullOffsetPx + consumedY).coerceAtLeast(0f)
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!isPinUnlocked && !isTrashView && !isSelectionMode && selectedTab == NoteListTab.ALL &&
                    source == NestedScrollSource.UserInput && available.y > 0f
                ) {
                    val newOffset = (pullOffsetPx + available.y * 0.55f).coerceAtMost(maxPullPx)
                    val delta = newOffset - pullOffsetPx
                    pullOffsetPx = newOffset
                    return Offset(0f, delta)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullOffsetPx >= triggerThresholdPx && !isPinUnlocked && !isTrashView && !isSelectionMode) {
                    viewModel.onSwipeDownRevealHidden()
                }
                pullOffsetPx = 0f
                return Velocity.Zero
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                when {
                    isSelectionMode -> {
                        SelectionTopAppBar(
                            selectedCount = selectedNoteIds.size,
                            allSelected = allDisplayedSelected,
                            onCloseSelection = { viewModel.clearSelection() },
                            onToggleSelectAll = { viewModel.selectAllVisibleNotes(displayedNotes) }
                        )
                    }

                    isTrashView -> {
                        TopAppBar(
                            title = {
                                Text(
                                    text = stringResource(R.string.menu_trash_bin),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = LoraFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { viewModel.closeTrashView() },
                                    modifier = Modifier.testTag("trash_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Kembali"
                                    )
                                }
                            },
                            actions = {
                                if (trashedNotes.isNotEmpty()) {
                                    TextButton(
                                        onClick = { viewModel.isEmptyTrashConfirmOpen.value = true },
                                        modifier = Modifier.testTag("empty_trash_button")
                                    ) {
                                        Text(
                                            text = "Kosongkan",
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    }

                    else -> {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = LoraFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp
                                        )
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        isSearchExpanded = !isSearchExpanded
                                        if (!isSearchExpanded) viewModel.onSearchQueryChange("")
                                    },
                                    modifier = Modifier.testTag("search_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (isSearchExpanded) Icons.Default.Clear else Icons.Default.Search,
                                        contentDescription = "Pencarian Catatan"
                                    )
                                }

                                Box {
                                    IconButton(
                                        onClick = { isSortMenuExpanded = true },
                                        modifier = Modifier.testTag("sort_menu_button")
                                    ) {
                                        Icon(Icons.Default.Sort, contentDescription = "Urutkan Catatan")
                                    }

                                    DropdownMenu(
                                        expanded = isSortMenuExpanded,
                                        onDismissRequest = { isSortMenuExpanded = false },
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "Terbaru Diubah",
                                                    fontWeight = if (sortOrder == SortOrder.DATE_MODIFIED_DESC) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                viewModel.onSortOrderChange(SortOrder.DATE_MODIFIED_DESC)
                                                isSortMenuExpanded = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "Terbaru Dibuat",
                                                    fontWeight = if (sortOrder == SortOrder.DATE_CREATED_DESC) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                viewModel.onSortOrderChange(SortOrder.DATE_CREATED_DESC)
                                                isSortMenuExpanded = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "Nama Judul (A-Z)",
                                                    fontWeight = if (sortOrder == SortOrder.TITLE_ASC) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                viewModel.onSortOrderChange(SortOrder.TITLE_ASC)
                                                isSortMenuExpanded = false
                                            }
                                        )
                                    }
                                }

                                if (isPinUnlocked) {
                                    IconButton(
                                        onClick = { viewModel.lockHiddenNotes() },
                                        modifier = Modifier.testTag("lock_hidden_notes_button")
                                    ) {
                                        Icon(
                                            Icons.Default.LockOpen,
                                            contentDescription = "Kunci & Sembunyikan Menu Rahasia",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Box {
                                    IconButton(
                                        onClick = { isOverflowMenuExpanded = true },
                                        modifier = Modifier.testTag("more_options_menu_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = stringResource(R.string.menu_more_options)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = isOverflowMenuExpanded,
                                        onDismissRequest = { isOverflowMenuExpanded = false },
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_settings)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Settings,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            onClick = {
                                                isOverflowMenuExpanded = false
                                                viewModel.isSettingsDialogOpen.value = true
                                            },
                                            modifier = Modifier.testTag("menu_item_settings")
                                        )

                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_global_search)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.ManageSearch,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            },
                                            onClick = {
                                                isOverflowMenuExpanded = false
                                                viewModel.isGlobalSearchDialogOpen.value = true
                                            },
                                            modifier = Modifier.testTag("menu_item_global_search")
                                        )

                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_manage_folders)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.CreateNewFolder,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            onClick = {
                                                isOverflowMenuExpanded = false
                                                viewModel.isFolderManagerDialogOpen.value = true
                                            },
                                            modifier = Modifier.testTag("menu_item_manage_folders")
                                        )

                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_multi_select)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.CheckBox,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            onClick = {
                                                isOverflowMenuExpanded = false
                                                if (displayedNotes.isNotEmpty()) {
                                                    viewModel.enterSelectionMode()
                                                }
                                            },
                                            modifier = Modifier.testTag("menu_item_multi_select")
                                        )

                                        DropdownMenuItem(
                                            text = {
                                                val label = stringResource(R.string.menu_trash_bin)
                                                Text(if (trashedCount > 0) "$label ($trashedCount)" else label)
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = if (trashedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            onClick = {
                                                isOverflowMenuExpanded = false
                                                viewModel.openTrashView()
                                            },
                                            modifier = Modifier.testTag("menu_item_trash_bin")
                                        )

                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_backup)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.FolderZip,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            onClick = {
                                                isOverflowMenuExpanded = false
                                                viewModel.clearBackupStatusMessage()
                                                viewModel.refreshLocalBackups()
                                                viewModel.isBackupDialogOpen.value = true
                                            },
                                            modifier = Modifier.testTag("menu_item_backup")
                                        )

                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_file_manager)) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.FolderOpen,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            onClick = {
                                                isOverflowMenuExpanded = false
                                                openExternalFileLauncher.launch(arrayOf("*/*"))
                                            },
                                            modifier = Modifier.testTag("menu_item_file_manager")
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    }
                }

                // Expandable Search Bar (supports searching OR entering 6-digit secret code)
                AnimatedVisibility(visible = isSearchExpanded && !isTrashView && !isSelectionMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.onSearchQueryChange(it) },
                            placeholder = { Text("Cari judul, isi, folder, atau #tag…") },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Hapus teks pencarian")
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (searchQuery.isNotBlank()) {
                                                viewModel.onGlobalSearchQueryChange(searchQuery)
                                            }
                                            viewModel.isGlobalSearchDialogOpen.value = true
                                        },
                                        modifier = Modifier.testTag("open_global_search_from_bar")
                                    ) {
                                        Icon(
                                            Icons.Default.ManageSearch,
                                            contentDescription = "Cari ke Seluruh Teks (Termasuk Tersembunyi)",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                focusedContainerColor = MaterialTheme.colorScheme.surface
                            )
                        )

                        if (searchQuery.isNotBlank()) {
                            val trimmed = searchQuery.trim()
                            val totalQuickMatches = remember(notes, trimmed) {
                                notes.sumOf { n ->
                                    countQuickSearchMatches(n.title, trimmed) +
                                        countQuickSearchMatches(n.content, trimmed)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (notes.isNotEmpty()) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                }
                            ) {
                                Text(
                                    text = if (notes.isNotEmpty()) {
                                        "Ditemukan $totalQuickMatches kecocokan pada ${notes.size} catatan"
                                    } else {
                                        "0 hasil ditemukan untuk \"$trimmed\""
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (notes.isNotEmpty()) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("quick_search_count_text")
                                )
                            }
                        }
                    }
                }

                // Hidden notes TabRow when PIN is unlocked
                AnimatedVisibility(
                    visible = isPinUnlocked && !isTrashView,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    TabRow(
                        selectedTabIndex = selectedTab.ordinal,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    ) {
                        Tab(
                            selected = selectedTab == NoteListTab.ALL,
                            onClick = { viewModel.onTabChange(NoteListTab.ALL) },
                            text = {
                                Text(
                                    "Semua Catatan",
                                    fontWeight = if (selectedTab == NoteListTab.ALL) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.testTag("tab_all_notes")
                        )
                        Tab(
                            selected = selectedTab == NoteListTab.HIDDEN,
                            onClick = { viewModel.onTabChange(NoteListTab.HIDDEN) },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.LockOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Tersembunyi",
                                        fontWeight = if (selectedTab == NoteListTab.HIDDEN) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            },
                            modifier = Modifier.testTag("tab_hidden_notes")
                        )
                    }
                }

                // Folder & Tag Filter Strip (hidden during Trash view or multi-select)
                AnimatedVisibility(visible = !isTrashView && !isSelectionMode) {
                    FolderAndTagFilterStrip(
                        folders = availableFolders,
                        folderCounts = folderNoteCounts,
                        selectedFolder = selectedFolder,
                        onSelectFolder = { viewModel.onSelectFolder(it) },
                        onManageFolders = { viewModel.isFolderManagerDialogOpen.value = true },
                        tags = availableTags,
                        selectedTag = selectedTag,
                        onSelectTag = { viewModel.onSelectTag(it) }
                    )
                }

                if (isTrashView && !isSelectionMode) {
                    TrashRetentionBanner(count = trashedNotes.size)
                }
            }
        },
        bottomBar = {
            if (isSelectionMode && selectedNoteIds.isNotEmpty()) {
                SelectionBottomActionBar(
                    isTrashMode = isTrashView,
                    isHiddenTab = selectedTab == NoteListTab.HIDDEN,
                    onMoveFolder = { viewModel.isBatchMoveFolderDialogOpen.value = true },
                    onAddTag = { viewModel.isBatchTagDialogOpen.value = true },
                    onTogglePin = { viewModel.togglePinSelectedNotes(displayedNotes) },
                    onToggleHide = { viewModel.toggleHideSelectedNotes() },
                    onDeleteOrTrash = {
                        if (isTrashView) {
                            viewModel.isPermanentDeleteBatchConfirmOpen.value = true
                        } else {
                            viewModel.moveSelectedNotesToTrash()
                        }
                    },
                    onRestoreFromTrash = { viewModel.restoreSelectedNotesFromTrash() }
                )
            }
        },
        floatingActionButton = {
            if (!isSelectionMode && !isTrashView) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = { viewModel.isNewFileTemplateDialogOpen.value = true },
                        modifier = Modifier.testTag("create_code_template_fab"),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Icon(Icons.Default.Code, contentDescription = "Buat File Kode / Config / Markdown")
                    }

                    ExtendedFloatingActionButton(
                        onClick = {
                            viewModel.createNewNote {
                                onOpenNote()
                            }
                        },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("Catatan Baru", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("create_note_fab"),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .nestedScroll(swipeDownConnection)
        ) {
            if (displayedNotes.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.size(80.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    isTrashView -> Icons.Default.DeleteOutline
                                    selectedTab == NoteListTab.HIDDEN -> Icons.Default.VisibilityOff
                                    else -> Icons.Default.Description
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = when {
                            isTrashView -> "Tong Sampah kosong"
                            searchQuery.isNotEmpty() -> "Tidak ada catatan yang cocok"
                            selectedFolder != null || selectedTag != null -> "Belum ada catatan di filter ini"
                            selectedTab == NoteListTab.HIDDEN -> "Belum ada catatan tersembunyi"
                            else -> "Belum ada catatan"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = LoraFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = when {
                            isTrashView -> "Catatan yang Anda hapus akan muncul di sini selama 30 hari agar aman dipulihkan."
                            searchQuery.isNotEmpty() -> "Coba gunakan Pencarian Seluruh Teks di menu dropdown (⋮) untuk mencari termasuk di dalam catatan tersembunyi"
                            selectedFolder != null || selectedTag != null -> "Tekan \"Catatan Baru\" untuk menulis langsung di sini, atau ubah filter folder dan tag di atas."
                            selectedTab == NoteListTab.HIDDEN -> "Anda dapat menyembunyikan catatan penting melalui menu catatan di daftar utama"
                            else -> "Tekan \"Catatan Baru\" (+) untuk mulai menulis draf, buku, atau catatan. Tekan lama kartu untuk memilih beberapa catatan sekaligus."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset { IntOffset(0, (animatedPullOffset * 0.35f).roundToInt()) }
                        .testTag("notes_lazy_column"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(displayedNotes, key = { it.id }) { note ->
                        val isSelected = note.id in selectedNoteIds
                        val activeListSearchQuery = if (!isTrashView && isSearchExpanded) searchQuery.trim() else ""
                        NoteItemCard(
                            note = note,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            isTrashMode = isTrashView,
                            highlightQuery = activeListSearchQuery,
                            onLongClick = {
                                if (!isSelectionMode) {
                                    viewModel.enterSelectionMode(note.id)
                                } else {
                                    viewModel.toggleNoteSelection(note.id)
                                }
                            },
                            onClick = {
                                when {
                                    isSelectionMode -> viewModel.toggleNoteSelection(note.id)
                                    isTrashView -> {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(
                                                message = "Pulihkan catatan terlebih dahulu untuk membukanya",
                                                actionLabel = "Pulihkan",
                                                duration = SnackbarDuration.Short
                                            ).let { res ->
                                                if (res == SnackbarResult.ActionPerformed) {
                                                    viewModel.restoreNoteFromTrash(note)
                                                }
                                            }
                                        }
                                    }
                                    note.notePassword.isNotBlank() -> {
                                        pendingHighlightAfterPassword = activeListSearchQuery.takeIf { it.isNotEmpty() }
                                        viewModel.passwordVerifyTarget.value = note
                                    }
                                    else -> {
                                        viewModel.openNote(
                                            note = note,
                                            highlightQuery = activeListSearchQuery.takeIf { it.isNotEmpty() }
                                        ) {
                                            onOpenNote()
                                        }
                                    }
                                }
                            },
                            onOrganize = { viewModel.organizeNoteTarget.value = note },
                            onRestore = { viewModel.restoreNoteFromTrash(note) },
                            onDelete = {
                                if (isTrashView) {
                                    viewModel.permanentDeleteTarget.value = note
                                } else {
                                    viewModel.deleteNoteTarget.value = note
                                }
                            },
                            onRename = { viewModel.renameNoteTarget.value = note },
                            onTogglePin = { viewModel.togglePinNote(note) },
                            onToggleHide = { viewModel.toggleHideNote(note) },
                            onShare = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_SUBJECT, note.title)
                                    putExtra(Intent.EXTRA_TEXT, "${note.title}\n\n${note.content}")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Catatan via"))
                            },
                            onSetPassword = { viewModel.setPasswordTarget.value = note }
                        )
                    }
                }
            }

            // Discreet pull-down lock indicator shown only while dragging down
            if (animatedPullOffset > 10f) {
                val progress = (animatedPullOffset / triggerThresholdPx).coerceIn(0f, 1f)
                val isReady = animatedPullOffset >= triggerThresholdPx
                Surface(
                    shape = CircleShape,
                    color = if (isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 4.dp,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .offset { IntOffset(0, (animatedPullOffset * 0.25f).roundToInt()) }
                        .alpha(progress)
                        .size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isReady) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isReady) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    // ------------------- DIALOGS -------------------

    if (isFolderManagerOpen) {
        FolderManagerDialog(
            folders = availableFolders,
            folderCounts = folderNoteCounts,
            onCreateFolder = { viewModel.createFolder(it) },
            onRenameFolder = { oldName, newName -> viewModel.renameFolder(oldName, newName) },
            onDeleteFolder = { viewModel.deleteFolder(it) },
            onDismiss = { viewModel.isFolderManagerDialogOpen.value = false }
        )
    }

    if (isBatchMoveFolderOpen) {
        FolderPickerDialog(
            title = "Pindahkan ${selectedNoteIds.size} Catatan ke Folder",
            folders = availableFolders,
            onSelectFolder = { folder -> viewModel.moveSelectedNotesToFolder(folder) },
            onCreateAndSelectFolder = { newFolder -> viewModel.moveSelectedNotesToFolder(newFolder) },
            onDismiss = { viewModel.isBatchMoveFolderDialogOpen.value = false }
        )
    }

    if (isBatchTagOpen) {
        BatchTagDialog(
            selectedCount = selectedNoteIds.size,
            availableTags = allKnownTags,
            onApplyTags = { tags -> viewModel.addTagsToSelectedNotes(tags) },
            onDismiss = { viewModel.isBatchTagDialogOpen.value = false }
        )
    }

    organizeTarget?.let { note ->
        NoteOrganizeDialog(
            noteTitle = note.title,
            initialFolder = note.folder,
            initialTags = note.tagList,
            availableFolders = availableFolders,
            availableTags = allKnownTags,
            onSave = { folder, tags ->
                viewModel.updateNoteFolderAndTags(note.id, folder, tags)
            },
            onDismiss = { viewModel.organizeNoteTarget.value = null }
        )
    }

    if (isGlobalSearchOpen) {
        GlobalSearchDialog(
            query = globalSearchQuery,
            onQueryChange = { viewModel.onGlobalSearchQueryChange(it) },
            results = globalSearchResults,
            onSelectNote = { note, matchedQuery ->
                viewModel.isGlobalSearchDialogOpen.value = false
                if (note.notePassword.isNotBlank()) {
                    pendingHighlightAfterPassword = matchedQuery
                    viewModel.passwordVerifyTarget.value = note
                } else {
                    viewModel.openNote(note, highlightQuery = matchedQuery) {
                        onOpenNote()
                    }
                }
            },
            onDismiss = { viewModel.isGlobalSearchDialogOpen.value = false }
        )
    }

    if (isBackupDialogOpen) {
        BackupRestoreDialog(
            localBackups = localBackups,
            statusMessage = backupStatusMessage,
            onCreateLocalBackup = { viewModel.createLocalBackupArchive() },
            onExportBackupZipToDevice = {
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                exportBackupZipLauncher.launch("TeksEditor_Backup_$timestamp.zip")
            },
            onImportBackupZipFromDevice = {
                importBackupZipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*"))
            },
            onRestoreLocalBackup = { file -> viewModel.restoreBackupFromFile(file) },
            onDeleteLocalBackup = { file -> viewModel.deleteLocalBackup(file) },
            onDismiss = { viewModel.isBackupDialogOpen.value = false }
        )
    }

    if (isNewFileTemplateOpen) {
        NewFileTemplateDialog(
            onSelectTemplate = { language ->
                viewModel.isNewFileTemplateDialogOpen.value = false
                viewModel.createNewNote(language = language) {
                    onOpenNote()
                }
            },
            onOpenExternalFile = {
                openExternalFileLauncher.launch(arrayOf("*/*"))
            },
            onDismiss = { viewModel.isNewFileTemplateDialogOpen.value = false }
        )
    }

    deleteTarget?.let { note ->
        DeleteConfirmDialog(
            note = note,
            isPermanent = false,
            onDismiss = { viewModel.deleteNoteTarget.value = null },
            onConfirm = { viewModel.moveNoteToTrash(note) }
        )
    }

    permanentDeleteTarget?.let { note ->
        DeleteConfirmDialog(
            note = note,
            isPermanent = true,
            onDismiss = { viewModel.permanentDeleteTarget.value = null },
            onConfirm = { viewModel.deleteNotePermanently(note) }
        )
    }

    if (isPermanentDeleteBatchConfirmOpen) {
        PermanentDeleteConfirmDialog(
            title = "Hapus ${selectedNoteIds.size} Catatan Permanen?",
            message = "Catatan yang dipilih akan dihapus selamanya dan tidak dapat dipulihkan kembali.",
            confirmLabel = "Hapus Permanen",
            onDismiss = { viewModel.isPermanentDeleteBatchConfirmOpen.value = false },
            onConfirm = { viewModel.deleteSelectedNotesPermanently() }
        )
    }

    if (isEmptyTrashConfirmOpen) {
        PermanentDeleteConfirmDialog(
            title = "Kosongkan Tong Sampah?",
            message = "Seluruh ${trashedNotes.size} catatan di dalam Sampah akan dihapus selamanya.",
            confirmLabel = "Kosongkan",
            onDismiss = { viewModel.isEmptyTrashConfirmOpen.value = false },
            onConfirm = { viewModel.emptyTrash() }
        )
    }

    renameTarget?.let { note ->
        RenameDialog(
            note = note,
            onDismiss = { viewModel.renameNoteTarget.value = null },
            onConfirm = { newTitle -> viewModel.renameNote(note, newTitle) }
        )
    }

    passwordVerifyTarget?.let { note ->
        NotePasswordDialog(
            note = note,
            onDismiss = {
                pendingHighlightAfterPassword = null
                viewModel.passwordVerifyTarget.value = null
            },
            onVerify = { password ->
                val ok = viewModel.verifyNotePassword(note, password)
                if (ok) {
                    val highlight = pendingHighlightAfterPassword
                    pendingHighlightAfterPassword = null
                    viewModel.openNote(note, highlightQuery = highlight) {
                        onOpenNote()
                    }
                }
                ok
            }
        )
    }

    setPasswordTarget?.let { note ->
        SetNotePasswordDialog(
            note = note,
            onDismiss = { viewModel.setPasswordTarget.value = null },
            onSavePassword = { password -> viewModel.setNotePassword(note, password) },
            onRemovePassword = { viewModel.removeNotePassword(note) }
        )
    }

    if (isPinUnlockOpen) {
        HiddenNotesPinDialog(
            currentPin = hiddenPin,
            onDismiss = { viewModel.isPinUnlockDialogOpen.value = false },
            onVerify = { pin -> viewModel.unlockPin(pin) },
            onUpdatePin = { newPin -> viewModel.setHiddenNotesPin(newPin) }
        )
    }

    if (isSettingsOpen) {
        SettingsDialog(
            currentTheme = themeMode,
            onThemeChange = { viewModel.setThemeMode(it) },
            currentFontSizeSp = fontSizeSp,
            onFontSizeChange = { viewModel.setFontSize(it) },
            autoSaveEnabled = autoSaveEnabled,
            onAutoSaveChange = { viewModel.setAutoSave(it) },
            showLineNumbers = showLineNumbers,
            onShowLineNumbersChange = { viewModel.setShowLineNumbers(it) },
            syntaxHighlightEnabled = syntaxHighlightEnabled,
            onSyntaxHighlightChange = { viewModel.setSyntaxHighlightEnabled(it) },
            onDismiss = { viewModel.isSettingsDialogOpen.value = false }
        )
    }
}

private fun countQuickSearchMatches(source: String, query: String): Int {
    if (source.isEmpty() || query.isEmpty()) return 0
    var count = 0
    var idx = 0
    while (idx < source.length) {
        val found = source.indexOf(query, idx, ignoreCase = true)
        if (found == -1) break
        count++
        idx = found + query.length
    }
    return count
}
