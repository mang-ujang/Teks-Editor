package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

@Composable
fun FolderAndTagFilterStrip(
    folders: List<String>,
    folderCounts: Map<String, Int>,
    selectedFolder: String?,
    onSelectFolder: (String?) -> Unit,
    onManageFolders: () -> Unit,
    tags: List<String>,
    selectedTag: String?,
    onSelectTag: (String?) -> Unit
) {
    val totalCount = folderCounts.values.sum()
    val uncategorizedCount = folderCounts[""] ?: 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
    ) {
        // Folder filter row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("folder_filter_row")
        ) {
            item(key = "folder_all") {
                FilterChip(
                    selected = selectedFolder == null,
                    onClick = { onSelectFolder(null) },
                    label = { Text("Semua ($totalCount)", fontSize = 12.sp) },
                    modifier = Modifier.testTag("folder_chip_all")
                )
            }

            if (uncategorizedCount > 0) {
                item(key = "folder_uncategorized") {
                    FilterChip(
                        selected = selectedFolder == "",
                        onClick = { onSelectFolder("") },
                        label = { Text("Tanpa Folder ($uncategorizedCount)", fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.FolderOff,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        modifier = Modifier.testTag("folder_chip_none")
                    )
                }
            }

            items(folders, key = { "folder_$it" }) { folder ->
                val count = folderCounts[folder] ?: 0
                val isSelected = selectedFolder != null && selectedFolder.equals(folder, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectFolder(if (isSelected) null else folder) },
                    label = { Text("$folder ($count)", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Folder,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    modifier = Modifier.testTag("folder_chip_$folder")
                )
            }

            item(key = "folder_manage") {
                AssistChip(
                    onClick = onManageFolders,
                    label = { Text("Folder", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.CreateNewFolder,
                            contentDescription = "Kelola Folder",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("manage_folders_chip")
                )
            }
        }

        // Tag filter row (shown whenever tags exist)
        if (tags.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .testTag("tag_filter_row")
            ) {
                items(tags, key = { "tag_$it" }) { tag ->
                    val isSelected = selectedTag != null && selectedTag.equals(tag, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectTag(tag) },
                        label = { Text("#$tag", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("tag_chip_$tag")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionTopAppBar(
    selectedCount: Int,
    allSelected: Boolean,
    onCloseSelection: () -> Unit,
    onToggleSelectAll: () -> Unit
) {
    TopAppBar(
        title = {
            Text(
                text = "$selectedCount dipilih",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onCloseSelection,
                modifier = Modifier.testTag("selection_close_button")
            ) {
                Icon(Icons.Default.Close, contentDescription = "Batal Pilih")
            }
        },
        actions = {
            TextButton(
                onClick = onToggleSelectAll,
                modifier = Modifier.testTag("selection_select_all_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SelectAll,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (allSelected) "Batal Semua" else "Pilih Semua")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            titleContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
fun SelectionBottomActionBar(
    isTrashMode: Boolean,
    isHiddenTab: Boolean,
    onMoveFolder: () -> Unit,
    onAddTag: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHide: () -> Unit,
    onDeleteOrTrash: () -> Unit,
    onRestoreFromTrash: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("selection_bottom_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isTrashMode) {
                BatchActionButton(
                    icon = Icons.Default.RestoreFromTrash,
                    label = stringResource(R.string.action_restore),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onRestoreFromTrash,
                    tag = "batch_restore_button"
                )
                BatchActionButton(
                    icon = Icons.Default.DeleteForever,
                    label = stringResource(R.string.action_delete_forever),
                    tint = MaterialTheme.colorScheme.error,
                    onClick = onDeleteOrTrash,
                    tag = "batch_permanent_delete_button"
                )
            } else {
                BatchActionButton(
                    icon = Icons.Default.DriveFileMove,
                    label = stringResource(R.string.action_move_folder),
                    onClick = onMoveFolder,
                    tag = "batch_move_folder_button"
                )
                BatchActionButton(
                    icon = Icons.Default.Label,
                    label = stringResource(R.string.action_add_tag),
                    onClick = onAddTag,
                    tag = "batch_tag_button"
                )
                BatchActionButton(
                    icon = Icons.Default.PushPin,
                    label = stringResource(R.string.action_pin),
                    onClick = onTogglePin,
                    tag = "batch_pin_button"
                )
                BatchActionButton(
                    icon = if (isHiddenTab) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    label = if (isHiddenTab) "Tampil" else stringResource(R.string.action_hide),
                    onClick = onToggleHide,
                    tag = "batch_hide_button"
                )
                BatchActionButton(
                    icon = Icons.Default.Delete,
                    label = stringResource(R.string.action_trash),
                    tint = MaterialTheme.colorScheme.error,
                    onClick = onDeleteOrTrash,
                    tag = "batch_trash_button"
                )
            }
        }
    }
}

@Composable
private fun BatchActionButton(
    icon: ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.testTag(tag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun TrashRetentionBanner(
    count: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (count == 0) {
                    "Catatan yang dihapus akan tersimpan di Sampah selama 30 hari."
                } else {
                    "$count catatan di Sampah akan dihapus otomatis setelah 30 hari. Tekan lama untuk memilih banyak."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
