package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.HiddenNotesPinDialog
import com.example.ui.components.NoteItemCard
import com.example.ui.components.NotePasswordDialog
import com.example.ui.components.RenameDialog
import com.example.ui.components.SetNotePasswordDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.viewmodel.NoteListTab
import com.example.ui.viewmodel.NoteViewModel
import com.example.ui.viewmodel.SortOrder
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteListScreen(
    viewModel: NoteViewModel,
    onOpenNote: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val notes by viewModel.notesList.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val isPinUnlocked by viewModel.isPinUnlocked.collectAsState()

    val deleteTarget by viewModel.deleteNoteTarget.collectAsState()
    val renameTarget by viewModel.renameNoteTarget.collectAsState()
    val passwordVerifyTarget by viewModel.passwordVerifyTarget.collectAsState()
    val setPasswordTarget by viewModel.setPasswordTarget.collectAsState()
    val isSettingsOpen by viewModel.isSettingsDialogOpen.collectAsState()
    val isPinUnlockOpen by viewModel.isPinUnlockDialogOpen.collectAsState()

    val themeMode by viewModel.themeMode.collectAsState()
    val fontSizeSp by viewModel.fontSizeSp.collectAsState()
    val autoSaveEnabled by viewModel.autoSaveEnabled.collectAsState()
    val hiddenPin by viewModel.hiddenNotesPin.collectAsState()

    var isSearchExpanded by remember { mutableStateOf(false) }
    var isSortMenuExpanded by remember { mutableStateOf(false) }

    // Collapse search bar automatically when secret code unlocks hidden menu
    LaunchedEffect(isPinUnlocked) {
        if (isPinUnlocked) {
            isSearchExpanded = false
        }
    }

    // Pressing back while inside Hidden Notes locks and hides the menu again
    BackHandler(enabled = selectedTab == NoteListTab.HIDDEN) {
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

    val swipeDownConnection = remember(isPinUnlocked, selectedTab) {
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
                if (!isPinUnlocked && selectedTab == NoteListTab.ALL &&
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
                if (pullOffsetPx >= triggerThresholdPx && !isPinUnlocked) {
                    viewModel.onSwipeDownRevealHidden()
                }
                pullOffsetPx = 0f
                return Velocity.Zero
            }
        }
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Text Editor",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                )
                            )
                        }
                    },
                    actions = {
                        // Search icon button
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

                        // Sort Menu
                        Box {
                            IconButton(
                                onClick = { isSortMenuExpanded = true },
                                modifier = Modifier.testTag("sort_menu_button")
                            ) {
                                Icon(Icons.Default.Sort, contentDescription = "Urutkan Catatan")
                            }

                            DropdownMenu(
                                expanded = isSortMenuExpanded,
                                onDismissRequest = { isSortMenuExpanded = false }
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

                        // Lock status icon shown ONLY when hidden menu is unlocked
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

                        // Settings button
                        IconButton(
                            onClick = { viewModel.isSettingsDialogOpen.value = true },
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Pengaturan")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Expandable Search Bar (supports searching OR entering 6-digit secret code)
                AnimatedVisibility(visible = isSearchExpanded) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.onSearchQueryChange(it) },
                            placeholder = { Text("Cari judul atau isi catatan…") },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Hapus teks pencarian")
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
                    }
                }

                // Menu "Tersembunyi" disembunyikan secara default; hanya tampil setelah dibuka lewat swipe-down atau kode 6 angka
                AnimatedVisibility(
                    visible = isPinUnlocked,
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
            }
        },
        floatingActionButton = {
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
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .nestedScroll(swipeDownConnection)
        ) {
            if (notes.isEmpty()) {
                // Scrollable Empty state so swipe-down gesture works even when list is empty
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
                                imageVector = if (selectedTab == NoteListTab.HIDDEN) Icons.Default.VisibilityOff else Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = if (searchQuery.isNotEmpty()) {
                            "Tidak ada catatan yang cocok"
                        } else if (selectedTab == NoteListTab.HIDDEN) {
                            "Belum ada catatan tersembunyi"
                        } else {
                            "Belum ada catatan"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (searchQuery.isNotEmpty()) {
                            "Coba ubah kata kunci pencarian Anda"
                        } else if (selectedTab == NoteListTab.HIDDEN) {
                            "Anda dapat menyembunyikan catatan penting melalui menu catatan di daftar utama"
                        } else {
                            "Tekan tombol \"Catatan Baru\" (+) di bawah untuk mulai menulis catatan atau ide Anda"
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
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        NoteItemCard(
                            note = note,
                            onClick = {
                                if (note.notePassword.isNotBlank()) {
                                    viewModel.passwordVerifyTarget.value = note
                                } else {
                                    viewModel.openNote(note) {
                                        onOpenNote()
                                    }
                                }
                            },
                            onDelete = {
                                viewModel.deleteNoteTarget.value = note
                            },
                            onRename = {
                                viewModel.renameNoteTarget.value = note
                            },
                            onTogglePin = {
                                viewModel.togglePinNote(note)
                            },
                            onToggleHide = {
                                viewModel.toggleHideNote(note)
                            },
                            onShare = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_SUBJECT, note.title)
                                    putExtra(Intent.EXTRA_TEXT, "${note.title}\n\n${note.content}")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Bagikan Catatan via"))
                            },
                            onSetPassword = {
                                viewModel.setPasswordTarget.value = note
                            }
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

    // Dialogs
    deleteTarget?.let { note ->
        DeleteConfirmDialog(
            note = note,
            onDismiss = { viewModel.deleteNoteTarget.value = null },
            onConfirm = { viewModel.deleteNote(note) }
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
            onDismiss = { viewModel.passwordVerifyTarget.value = null },
            onVerify = { password -> viewModel.verifyNotePassword(note, password) }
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
            onDismiss = { viewModel.isSettingsDialogOpen.value = false }
        )
    }
}
