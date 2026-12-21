package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LoraFontFamily
import com.example.ui.util.ChapterOutlineItem
import java.text.NumberFormat
import java.util.Locale

private data class FormatToolbarAction(
    val id: String,
    val label: String,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val onTrigger: () -> Unit
)

@Composable
fun WritingFormatToolbar(
    onLinePrefix: (String) -> Unit,
    onInlineFormat: (prefix: String, suffix: String, placeholder: String) -> Unit,
    onInsertSnippet: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val actions = remember(onLinePrefix, onInlineFormat, onInsertSnippet) {
        listOf(
            FormatToolbarAction("h1", "H1", isBold = true) { onLinePrefix("# ") },
            FormatToolbarAction("h2", "H2", isBold = true) { onLinePrefix("## ") },
            FormatToolbarAction("h3", "H3", isBold = true) { onLinePrefix("### ") },
            FormatToolbarAction("bold", "B", isBold = true) { onInlineFormat("**", "**", "tebal") },
            FormatToolbarAction("italic", "I", isItalic = true) { onInlineFormat("*", "*", "miring") },
            FormatToolbarAction("quote", "Kutipan") { onLinePrefix("> ") },
            FormatToolbarAction("bullet", "• Daftar") { onLinePrefix("- ") },
            FormatToolbarAction("checklist", "☐ Ceklis") { onLinePrefix("- [ ] ") },
            FormatToolbarAction("divider", "— Bab") { onInsertSnippet("\n---\n") },
            FormatToolbarAction("code", "`Kode`") { onInlineFormat("`", "`", "kode") },
            FormatToolbarAction("tab", "Tab") { onInsertSnippet("  ") }
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .testTag("writing_format_toolbar"),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        actions.forEach { action ->
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = action.onTrigger)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("format_btn_${action.id}"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (action.isBold) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontStyle = if (action.isItalic) FontStyle.Italic else FontStyle.Normal,
                            fontSize = 12.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun WordGoalProgressBar(
    currentWords: Int,
    wordGoal: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (wordGoal <= 0) return

    val progress = (currentWords.toFloat() / wordGoal.toFloat()).coerceIn(0f, 1f)
    val percent = ((currentWords.toFloat() / wordGoal.toFloat()) * 100f).toInt().coerceAtLeast(0)
    val reached = currentWords >= wordGoal
    val formatter = remember { NumberFormat.getIntegerInstance(Locale("id", "ID")) }

    Surface(
        color = if (reached) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("word_goal_progress_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (reached) Icons.Default.CheckCircle else Icons.Default.Flag,
                        contentDescription = "Target Jumlah Kata",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (reached) {
                            "Target tercapai! ${formatter.format(currentWords)} / ${formatter.format(wordGoal)} kata"
                        } else {
                            "Target: ${formatter.format(currentWords)} / ${formatter.format(wordGoal)} kata ($percent%)"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "Ubah",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordGoalDialog(
    currentWords: Int,
    currentGoal: Int,
    onSaveGoal: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var inputText by remember(currentGoal) {
        mutableStateOf(if (currentGoal > 0) currentGoal.toString() else "1000")
    }
    val presets = listOf(500, 1000, 2000, 5000, 10000)
    val formatter = remember { NumberFormat.getIntegerInstance(Locale("id", "ID")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Flag, contentDescription = null) },
        title = { Text("Target Jumlah Kata") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Saat ini naskah Anda memiliki ${formatter.format(currentWords)} kata. Tetapkan target agar progres menulis terpantau.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = inputText.toIntOrNull() == preset
                        FilterChip(
                            selected = selected,
                            onClick = { inputText = preset.toString() },
                            label = { Text("${formatter.format(preset)} kata") },
                            modifier = Modifier.testTag("word_goal_preset_$preset")
                        )
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        inputText = raw.filter { it.isDigit() }.take(7)
                    },
                    label = { Text("Jumlah target kata") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("word_goal_input")
                )

                if (currentGoal > 0) {
                    OutlinedButton(
                        onClick = { onSaveGoal(0) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("word_goal_clear_button")
                    ) {
                        Text("Hapus Target Kata")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = inputText.toIntOrNull() ?: 0
                    onSaveGoal(parsed.coerceAtLeast(0))
                },
                enabled = (inputText.toIntOrNull() ?: 0) > 0,
                modifier = Modifier.testTag("word_goal_save_button")
            ) {
                Text("Simpan Target")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterOutlineSheet(
    items: List<ChapterOutlineItem>,
    onSelectChapter: (ChapterOutlineItem) -> Unit,
    onInsertNewChapter: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("chapter_outline_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daftar Isi & Bab",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = LoraFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = if (items.isEmpty()) {
                            "Belum ada heading atau bab terdeteksi"
                        } else {
                            "${items.size} bagian • Ketuk untuk lompat langsung"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = {
                        onInsertNewChapter()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("outline_insert_chapter_button")
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Bab Baru")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(10.dp))

            if (items.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "Gunakan # Judul Bab, ## Subbab, atau awali baris dengan \"Bab 1\" agar struktur tulisan Anda tampil otomatis di sini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            onInsertNewChapter()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("outline_create_first_chapter_button")
                    ) {
                        Text("Sisipkan Bab Pertama")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(items, key = { "${it.lineNumber}_${it.charOffset}" }) { item ->
                        val startIndent = when (item.level) {
                            1 -> 0.dp
                            2 -> 16.dp
                            else -> 32.dp
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (item.level == 1) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = startIndent)
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onSelectChapter(item)
                                    onDismiss()
                                }
                                .testTag("outline_item_${item.lineNumber}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(
                                            alpha = if (item.level == 1) 0.16f else 0.09f
                                        )
                                    ) {
                                        Text(
                                            text = "H${item.level}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = item.title,
                                        style = when (item.level) {
                                            1 -> MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = LoraFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                            2 -> MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            else -> MaterialTheme.typography.bodyMedium
                                        },
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Text(
                                    text = "Brs ${item.lineNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExportDocumentDialog(
    noteTitle: String,
    wordCount: Int,
    onExportPdf: () -> Unit,
    onExportMarkdown: () -> Unit,
    onDismiss: () -> Unit
) {
    val formatter = remember { NumberFormat.getIntegerInstance(Locale("id", "ID")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ekspor Catatan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "\"${noteTitle.ifBlank { "Tanpa Judul" }}\" • ${formatter.format(wordCount)} kata",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            onExportPdf()
                        }
                        .testTag("export_pdf_option")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Ekspor ke PDF",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dokumen PDF (.pdf)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Layout A4 rapi dengan tipografi buku, heading, kutipan, dan nomor halaman.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onDismiss()
                            onExportMarkdown()
                        }
                        .testTag("export_markdown_option")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = "Ekspor ke Markdown",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Markdown (.md)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "File teks terstruktur lengkap dengan judul, folder, dan daftar #tag.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
