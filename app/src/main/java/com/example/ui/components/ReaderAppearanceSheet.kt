package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ReaderTheme
import com.example.ui.theme.LoraFontFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReaderAppearanceSheet(
    selectedTheme: ReaderTheme,
    fontSizeSp: Float,
    lineSpacingMultiplier: Float,
    horizontalMarginDp: Int,
    onThemeSelect: (ReaderTheme) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onMarginChange: (Int) -> Unit,
    onResetDefaults: () -> Unit,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("reader_appearance_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tampilan Baca",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
                TextButton(
                    onClick = onResetDefaults,
                    modifier = Modifier.testTag("reader_appearance_reset")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Reset")
                }
            }

            // Custom Reading Themes
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Tema Kertas",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 3
                ) {
                    ReaderTheme.entries.forEach { theme ->
                        val isSelected = theme == selectedTheme
                        val cardColor = Color(theme.cardArgb)
                        val textColor = Color(theme.textArgb)
                        val accentColor = Color(theme.accentArgb)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cardColor,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onThemeSelect(theme) }
                                .testTag("reader_theme_${theme.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Aa",
                                        fontFamily = LoraFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = textColor
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Terpilih",
                                            tint = accentColor,
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = theme.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = textColor.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

            // Font Size
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ukuran Huruf",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "${fontSizeSp.roundToInt()} sp",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { onFontSizeChange((fontSizeSp - 1f).coerceAtLeast(13f)) },
                        enabled = fontSizeSp > 13f,
                        modifier = Modifier.testTag("reader_font_decrease")
                    ) {
                        Text("A-", fontWeight = FontWeight.Bold)
                    }

                    Slider(
                        value = fontSizeSp,
                        onValueChange = { onFontSizeChange(it.roundToInt().toFloat()) },
                        valueRange = 13f..28f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reader_font_size_slider")
                    )

                    IconButton(
                        onClick = { onFontSizeChange((fontSizeSp + 1f).coerceAtMost(28f)) },
                        enabled = fontSizeSp < 28f,
                        modifier = Modifier.testTag("reader_font_increase")
                    ) {
                        Text("A+", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Line Spacing
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Spasi Baris",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.2f", lineSpacingMultiplier)}x",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val spacingPresets = listOf(
                        "Rapat" to 1.40f,
                        "Nyaman" to 1.72f,
                        "Lega" to 2.05f
                    )
                    spacingPresets.forEach { (label, value) ->
                        FilterChip(
                            selected = abs(lineSpacingMultiplier - value) < 0.06f,
                            onClick = { onLineSpacingChange(value) },
                            label = { Text(label) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reader_spacing_preset_${label.lowercase()}")
                        )
                    }
                }

                Slider(
                    value = lineSpacingMultiplier,
                    onValueChange = { raw ->
                        val stepped = (raw * 20f).roundToInt() / 20f
                        onLineSpacingChange(stepped)
                    },
                    valueRange = 1.30f..2.25f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reader_line_spacing_slider")
                )
            }

            // Horizontal Page Margins
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Margin Halaman",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "$horizontalMarginDp dp",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val marginPresets = listOf(
                        "Sempit" to 14,
                        "Sedang" to 24,
                        "Lebar" to 36
                    )
                    marginPresets.forEach { (label, dpVal) ->
                        FilterChip(
                            selected = abs(horizontalMarginDp - dpVal) <= 2,
                            onClick = { onMarginChange(dpVal) },
                            label = { Text(label) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reader_margin_preset_${label.lowercase()}")
                        )
                    }
                }

                Slider(
                    value = horizontalMarginDp.toFloat(),
                    onValueChange = { onMarginChange(it.roundToInt()) },
                    valueRange = 12f..44f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reader_margin_slider")
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
