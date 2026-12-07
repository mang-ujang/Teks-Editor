package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ReaderDarkBackground
import com.example.ui.theme.ReaderDarkText
import com.example.ui.theme.ReaderWarmBackground
import com.example.ui.theme.ReaderWarmText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlipBookReaderScreen(
    title: String,
    pages: List<String>,
    initialPage: Int = 0,
    isDarkTheme: Boolean = false,
    onClose: () -> Unit
) {
    val totalPages = pages.size.coerceAtLeast(1)
    var currentPageIndex by remember { mutableIntStateOf(initialPage.coerceIn(0, totalPages - 1)) }
    var readerFontSizeSp by remember { mutableFloatStateOf(18f) }
    var isWarmPaperMode by remember { mutableStateOf(!isDarkTheme) }

    val bgColor = when {
        isWarmPaperMode -> ReaderWarmBackground
        isDarkTheme -> ReaderDarkBackground
        else -> MaterialTheme.colorScheme.background
    }

    val textColor = when {
        isWarmPaperMode -> ReaderWarmText
        isDarkTheme -> ReaderDarkText
        else -> MaterialTheme.colorScheme.onBackground
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = title.ifBlank { "Mode Baca Buku" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = "Halaman ${currentPageIndex + 1} dari $totalPages • Ketuk layar untuk ganti halaman",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.7f)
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
                    // Font size down
                    IconButton(
                        onClick = { readerFontSizeSp = (readerFontSizeSp - 2f).coerceAtLeast(12f) },
                        modifier = Modifier.size(36.dp).testTag("reader_font_decrease")
                    ) {
                        Text("A-", fontWeight = FontWeight.Bold, color = textColor)
                    }

                    // Font size up
                    IconButton(
                        onClick = { readerFontSizeSp = (readerFontSizeSp + 2f).coerceAtMost(28f) },
                        modifier = Modifier.size(36.dp).testTag("reader_font_increase")
                    ) {
                        Text("A+", fontWeight = FontWeight.Bold, color = textColor)
                    }

                    // Paper tone toggle
                    IconButton(
                        onClick = { isWarmPaperMode = !isWarmPaperMode },
                        modifier = Modifier.size(36.dp).testTag("reader_tone_toggle")
                    ) {
                        Icon(
                            Icons.Default.AutoStories,
                            contentDescription = "Ganti Warna Kertas",
                            tint = if (isWarmPaperMode) Color(0xFFD97706) else textColor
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
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { (currentPageIndex + 1).toFloat() / totalPages.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = textColor.copy(alpha = 0.15f)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                if (currentPageIndex > 0) currentPageIndex--
                            },
                            enabled = currentPageIndex > 0,
                            modifier = Modifier.testTag("reader_prev_page_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Halaman Sebelumnya")
                        }

                        Text(
                            text = "Halaman ${currentPageIndex + 1} / $totalPages",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = textColor
                        )

                        FilledTonalIconButton(
                            onClick = {
                                if (currentPageIndex < totalPages - 1) currentPageIndex++
                            },
                            enabled = currentPageIndex < totalPages - 1,
                            modifier = Modifier.testTag("reader_next_page_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Halaman Berikutnya")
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
            // Main page content with book page flip animation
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

                Card(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isWarmPaperMode) Color(0xFFF7F3E9) else MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = pageText,
                            fontSize = readerFontSizeSp.sp,
                            lineHeight = (readerFontSizeSp * 1.6f).sp,
                            fontFamily = FontFamily.Serif,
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
}
