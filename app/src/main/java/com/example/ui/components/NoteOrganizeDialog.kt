package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Label
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteOrganizeDialog(
    noteTitle: String,
    initialFolder: String,
    initialTags: List<String>,
    availableFolders: List<String>,
    availableTags: List<String>,
    onSave: (folder: String, tags: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedFolder by remember(initialFolder) { mutableStateOf(initialFolder.trim()) }
    var newFolderInput by remember { mutableStateOf("") }
    var selectedTags by remember(initialTags) { mutableStateOf(initialTags.distinct()) }
    var newTagInput by remember { mutableStateOf("") }

    val allFolders = remember(availableFolders, selectedFolder) {
        (availableFolders + listOfNotNull(selectedFolder.takeIf { it.isNotEmpty() }))
            .distinct()
            .sortedBy { it.lowercase() }
    }

    val suggestedTags = remember(availableTags, selectedTags) {
        availableTags.filterNot { candidate ->
            selectedTags.any { it.equals(candidate, ignoreCase = true) }
        }
    }

    fun appendTagInput() {
        val parsed = newTagInput.split(",")
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
        if (parsed.isNotEmpty()) {
            selectedTags = (selectedTags + parsed).distinctBy { it.lowercase() }
            newTagInput = ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Label,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Atur Folder & Tag",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = noteTitle.ifBlank { "Tanpa Judul" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Folder section
                Text(
                    text = "Folder",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedFolder.isEmpty(),
                        onClick = { selectedFolder = "" },
                        label = { Text("Tanpa Folder") },
                        leadingIcon = if (selectedFolder.isEmpty()) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                    allFolders.forEach { folder ->
                        val isSelected = selectedFolder.equals(folder, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFolder = folder },
                            label = { Text(folder) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.Check else Icons.Default.Folder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newFolderInput,
                        onValueChange = { newFolderInput = it },
                        label = { Text("Folder baru") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("organize_new_folder_input")
                    )
                    FilledTonalIconButton(
                        onClick = {
                            if (newFolderInput.isNotBlank()) {
                                selectedFolder = newFolderInput.trim()
                                newFolderInput = ""
                            }
                        },
                        enabled = newFolderInput.isNotBlank(),
                        modifier = Modifier.testTag("organize_add_folder_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah Folder")
                    }
                }

                HorizontalDivider()

                // Tags section
                Text(
                    text = "Tag (#label)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                if (selectedTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        selectedTags.forEach { tag ->
                            InputChip(
                                selected = true,
                                onClick = { selectedTags = selectedTags - tag },
                                label = { Text("#$tag") },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Hapus tag $tag",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTagInput,
                        onValueChange = { newTagInput = it },
                        label = { Text("Tambah tag (pisah koma)") },
                        placeholder = { Text("bab-1, revisi") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("organize_new_tag_input")
                    )
                    FilledTonalIconButton(
                        onClick = { appendTagInput() },
                        enabled = newTagInput.isNotBlank(),
                        modifier = Modifier.testTag("organize_add_tag_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah Tag")
                    }
                }

                if (suggestedTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tag tersimpan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestedTags.forEach { tag ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    selectedTags = (selectedTags + tag).distinctBy { it.lowercase() }
                                },
                                label = { Text("#$tag") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pendingTags = newTagInput.split(",")
                        .map { it.trim().removePrefix("#") }
                        .filter { it.isNotEmpty() }
                    val finalTags = (selectedTags + pendingTags).distinctBy { it.lowercase() }
                    val finalFolder = if (newFolderInput.isNotBlank()) newFolderInput.trim() else selectedFolder
                    onSave(finalFolder, finalTags)
                },
                modifier = Modifier.testTag("organize_save_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchTagDialog(
    selectedCount: Int,
    availableTags: List<String>,
    onApplyTags: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var chosenTags by remember { mutableStateOf<List<String>>(emptyList()) }
    var tagInput by remember { mutableStateOf("") }

    fun addFromInput() {
        val parsed = tagInput.split(",")
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
        if (parsed.isNotEmpty()) {
            chosenTags = (chosenTags + parsed).distinctBy { it.lowercase() }
            tagInput = ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Label,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Tambah Tag ke $selectedCount Catatan",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = { tagInput = it },
                        label = { Text("Tag baru (pisah koma)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("batch_tag_input")
                    )
                    FilledTonalIconButton(
                        onClick = { addFromInput() },
                        enabled = tagInput.isNotBlank(),
                        modifier = Modifier.testTag("batch_add_tag_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah Tag")
                    }
                }

                if (chosenTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        chosenTags.forEach { tag ->
                            InputChip(
                                selected = true,
                                onClick = { chosenTags = chosenTags - tag },
                                label = { Text("#$tag") },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Hapus tag $tag",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                val remaining = availableTags.filterNot { avail ->
                    chosenTags.any { it.equals(avail, ignoreCase = true) }
                }
                if (remaining.isNotEmpty()) {
                    Text(
                        text = "Pilih dari tag yang ada",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        remaining.forEach { tag ->
                            FilterChip(
                                selected = false,
                                onClick = { chosenTags = (chosenTags + tag).distinctBy { it.lowercase() } },
                                label = { Text("#$tag") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pending = tagInput.split(",")
                        .map { it.trim().removePrefix("#") }
                        .filter { it.isNotEmpty() }
                    val all = (chosenTags + pending).distinctBy { it.lowercase() }
                    if (all.isNotEmpty()) {
                        onApplyTags(all)
                    }
                },
                enabled = chosenTags.isNotEmpty() || tagInput.isNotBlank(),
                modifier = Modifier.testTag("batch_tag_apply_button")
            ) {
                Text("Terapkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}
