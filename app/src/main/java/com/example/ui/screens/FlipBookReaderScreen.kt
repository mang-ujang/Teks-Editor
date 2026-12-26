package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.LastPage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ReaderTheme
import com.example.ui.components.ReaderAppearanceSheet
import com.example.ui.theme.LoraFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlipBookReaderScreen(
    title: String,
    pages: List<String>,
    initialPage: Int = 0,
    bookmarkedPages: Set<Int> = emptySet(),
    readerTheme: ReaderTheme = ReaderTheme.CREAM,
    fontSizeSp: Float = 18f,
    lineSpacingMultiplier: Float = 1.72f,
    horizontalMarginDp: Int = 24,
    onReaderThemeChange: (ReaderTheme) -> Unit = {},
    onFontSizeChange: (Float) -> Unit = {},
    onLineSpacingChange: (Float) -> Unit = {},
    onMarginChange: (Int) -> Unit = {},
    onResetAppearance: () -> Unit = {},
    onPageChanged: (Int) -> Unit = {},
    onToggleBookmark: (Int) -> Unit = {},
    onClose: () -> Unit
) {
    val totalPages = pages.size.coerceAtLeast(1)
    var currentPageIndex by remember { mutableIntStateOf(initialPage.coerceIn(0, totalPages - 1)) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }

    LaunchedEffect(totalPages) {
        if (currentPageIndex >= totalPages) {
            currentPageIndex = (totalPages - 1).coerceAtLeast(0)
        }
    }

    LaunchedEffect(currentPageIndex) {
        onPageChanged(currentPageIndex)
    }

    val validBookmarks = remember(bookmarkedPages, totalPages) {
        bookmarkedPages.filter { it in 0 until totalPages }.sorted()
    }
    val isCurrentBookmarked = currentPageIndex in bookmarkedPages
    val progressPercent = (((currentPageIndex + 1).toFloat() / totalPages.toFloat()) * 100f)
        .roundToInt()
        .coerceIn(1, 100)

    val bgColor = Color(readerTheme.backgroundArgb)
    val cardColor = Color(readerTheme.cardArgb)
    val textColor = Color(readerTheme.textArgb)
    val accentColor = Color(readerTheme.accentArgb)
    val verticalPaddingDp = (horizontalMarginDp * 0.85f).roundToInt().coerceIn(14, 34)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = title.ifBlank { "Mode Baca Buku" },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = LoraFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Halaman ${currentPageIndex + 1} dari $totalPages • $progressPercent%",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.72f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("reader_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup Mode Baca")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onToggleBookmark(currentPageIndex) },
                        modifier = Modifier.testTag("reader_bookmark_toggle")
                    ) {
                        Icon(
                            imageVector = if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (isCurrentBookmarked) "Hapus Penanda Halaman" else "Tandai Halaman",
                            tint = if (isCurrentBookmarked) accentColor else textColor
                        )
                    }

                    IconButton(
                        onClick = { showBookmarksDialog = true },
                        modifier = Modifier.testTag("reader_bookmarks_list_button")
                    ) {
                        if (validBookmarks.isNotEmpty()) {
                            BadgedBox(
                                badge = {
                                    Badge {
                                        Text(validBookmarks.size.toString())
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bookmarks,
                                    contentDescription = "Daftar Penanda Halaman",
                                    tint = textColor
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.Bookmarks,
                                contentDescription = "Daftar Penanda Halaman",
                                tint = textColor
                            )
                        }
                    }

                    IconButton(
                        onClick = { showAppearanceSheet = true },
                        modifier = Modifier.testTag("reader_appearance_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Atur Tema, Margin dan Spasi Baca",
                            tint = textColor
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = bgColor,
                    titleContentColor = textColor,
                    navigationIconContentColor = textColor,
                    actionIconContentColor = textColor
                )
            )
        },
        bottomBar = {
            Surface(
                color = bgColor,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    if (totalPages > 1) {
                        Slider(
                            value = currentPageIndex.toFloat(),
                            onValueChange = { raw ->
                                currentPageIndex = raw.roundToInt().coerceIn(0, totalPages - 1)
                            },
                            valueRange = 0f..(totalPages - 1).toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = textColor.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .testTag("reader_page_slider")
                        )
                    } else {
                        LinearProgressIndicator(
                            progress = { 1f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .height(4.dp)
                                .clip(CircleShape),
                            color = accentColor,
                            trackColor = textColor.copy(alpha = 0.15f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { currentPageIndex = 0 },
                                enabled = currentPageIndex > 0,
                                modifier = Modifier.testTag("reader_first_page_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FirstPage,
                                    contentDescription = "Ke Halaman Pertama",
                                    tint = if (currentPageIndex > 0) textColor else textColor.copy(alpha = 0.35f)
                                )
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    if (currentPageIndex > 0) currentPageIndex--
                                },
                                enabled = currentPageIndex > 0,
                                modifier = Modifier.testTag("reader_prev_page_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Halaman Sebelumnya")
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Hal ${currentPageIndex + 1} / $totalPages",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (validBookmarks.isNotEmpty()) {
                                    "$progressPercent% • ${validBookmarks.size} penanda"
                                } else {
                                    "$progressPercent% dibaca"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalIconButton(
                                onClick = {
                                    if (currentPageIndex < totalPages - 1) currentPageIndex++
                                },
                                enabled = currentPageIndex < totalPages - 1,
                                modifier = Modifier.testTag("reader_next_page_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Halaman Berikutnya")
                            }

                            IconButton(
                                onClick = { currentPageIndex = totalPages - 1 },
                                enabled = currentPageIndex < totalPages - 1,
                                modifier = Modifier.testTag("reader_last_page_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LastPage,
                                    contentDescription = "Ke Halaman Terakhir",
                                    tint = if (currentPageIndex < totalPages - 1) textColor else textColor.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }
            }
        },
        containerColor = bgColor
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentPageIndex,
                transitionSpec = {
                    if (targetState > initialState) {
                        slideInHorizontally { width -> width } togetherWith
                            slideOutHorizontally { width -> -width }
                    } else {
                        slideInHorizontally { width -> -width } togetherWith
                            slideOutHorizontally { width -> width }
                    }
                },
                label = "page_transition",
                modifier = Modifier.fillMaxSize()
            ) { pageIdx ->
                val pageText = pages.getOrElse(pageIdx) { "" }
                val pageBookmarked = pageIdx in bookmarkedPages

                Card(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                horizontal = horizontalMarginDp.dp,
                                vertical = verticalPaddingDp.dp
                            )
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (pageBookmarked) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accentColor.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Bookmark,
                                            contentDescription = "Halaman Ditandai",
                                            tint = accentColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Ditandai",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = accentColor
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = pageText,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * lineSpacingMultiplier).sp,
                            fontFamily = LoraFontFamily,
                            color = textColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Left invisible tap zone to flip to previous page
            Box(
                modifier = Modifier
                    .fillMaxSize(0.35f)
                    .align(Alignment.CenterStart)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (currentPageIndex > 0) currentPageIndex--
                    }
            )

            // Right invisible tap zone to flip to next page with one tap
            Box(
                modifier = Modifier
                    .fillMaxSize(0.65f)
                    .align(Alignment.CenterEnd)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (currentPageIndex < totalPages - 1) currentPageIndex++
                    }
            )
        }
    }

    if (showAppearanceSheet) {
        ReaderAppearanceSheet(
            selectedTheme = readerTheme,
            fontSizeSp = fontSizeSp,
            lineSpacingMultiplier = lineSpacingMultiplier,
            horizontalMarginDp = horizontalMarginDp,
            onThemeSelect = onReaderThemeChange,
            onFontSizeChange = onFontSizeChange,
            onLineSpacingChange = onLineSpacingChange,
            onMarginChange = onMarginChange,
            onResetDefaults = onResetAppearance,
            onDismiss = { showAppearanceSheet = false }
        )
    }

    if (showBookmarksDialog) {
        ReaderBookmarksDialog(
            bookmarkedPages = validBookmarks,
            pages = pages,
            currentPageIndex = currentPageIndex,
            onJumpToPage = { pageIdx ->
                currentPageIndex = pageIdx.coerceIn(0, totalPages - 1)
                showBookmarksDialog = false
            },
            onRemoveBookmark = { pageIdx ->
                onToggleBookmark(pageIdx)
            },
            onDismiss = { showBookmarksDialog = false }
        )
    }
}

@Composable
private fun ReaderBookmarksDialog(
    bookmarkedPages: List<Int>,
    pages: List<String>,
    currentPageIndex: Int,
    onJumpToPage: (Int) -> Unit,
    onRemoveBookmark: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Bookmarks, contentDescription = null) },
        title = { Text("Penanda Halaman (${bookmarkedPages.size})") },
        text = {
            if (bookmarkedPages.isEmpty()) {
                Text(
                    text = "Belum ada halaman yang ditandai. Ketuk ikon pita di bilah atas saat membaca untuk menyimpan halaman penting.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(bookmarkedPages, key = { it }) { pageIdx ->
                        val preview = pages.getOrElse(pageIdx) { "" }
                            .replace("\n", " ")
                            .trim()
                            .ifBlank { "(Halaman kosong)" }
                        val isCurrent = pageIdx == currentPageIndex

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onJumpToPage(pageIdx) }
                                .testTag("reader_bookmark_item_${pageIdx + 1}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isCurrent) {
                                            "Halaman ${pageIdx + 1} (Sedang dibaca)"
                                        } else {
                                            "Halaman ${pageIdx + 1}"
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = preview,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = LoraFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = { onRemoveBookmark(pageIdx) },
                                    modifier = Modifier.testTag("reader_bookmark_remove_${pageIdx + 1}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Hapus Penanda Halaman ${pageIdx + 1}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
