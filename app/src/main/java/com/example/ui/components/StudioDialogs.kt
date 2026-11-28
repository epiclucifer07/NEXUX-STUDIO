package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ToolsEngine
import com.example.model.*
import com.example.viewmodel.StudioUiState

@Composable
fun QuickCreateDialog(
    onDismiss: () -> Unit,
    onCreateFile: (name: String, ext: String, folder: String) -> Unit
) {
    var name by remember { mutableStateOf("Untitled") }
    var selectedExt by remember { mutableStateOf("MD") }
    val options = listOf(
        "MD" to "Markdown Note",
        "TXT" to "Plain Text",
        "CSV" to "Spreadsheet Table",
        "PPTX" to "Slide Presentation",
        "PDF" to "PDF Document",
        "HTML" to "Web Page (HTML)",
        "PY" to "Python Script",
        "JSON" to "JSON Data"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Create", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("File Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("quick_create_name_input")
                )
                Text("Choose Format", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (ext, label) ->
                                FilterChip(
                                    selected = selectedExt == ext,
                                    onClick = { selectedExt = ext },
                                    label = { Text("$ext • $label", maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreateFile(name.ifBlank { "Untitled" }, selectedExt, "Workspace")
                    onDismiss()
                },
                modifier = Modifier.testTag("quick_create_confirm")
            ) {
                Text("Create & Open")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun UniversalSaveExportDialog(
    uiState: StudioUiState,
    onDismiss: () -> Unit,
    onSaveCurrent: () -> Unit,
    onSaveAsLocal: (name: String, ext: String, folder: String) -> Unit,
    onExportToDeviceFolder: (path: String, suggestedName: String) -> Unit
) {
    val activeTab = uiState.openTabs.firstOrNull { it.tabId == uiState.activeWorkspaceTabId }
    val activeFile = uiState.files.firstOrNull { it.id == activeTab?.fileId }

    var fileName by remember(activeTab) {
        mutableStateOf(activeTab?.title?.substringBeforeLast(".") ?: "Exported_File")
    }
    val formatOptions = remember(activeTab) {
        when (activeTab?.category) {
            FileCategory.IMAGE -> FormatRegistry.IMAGE_EXPORT_FORMATS
            FileCategory.AUDIO -> FormatRegistry.AUDIO_FORMATS // MP3 & WAV ONLY
            FileCategory.VIDEO -> FormatRegistry.VIDEO_FORMATS // 5 PRIMARY FORMATS ONLY
            FileCategory.SPREADSHEET -> listOf("CSV", "TSV", "JSON", "PDF")
            FileCategory.PRESENTATION -> listOf("PPTX", "PDF", "HTML")
            FileCategory.PDF -> listOf("PDF", "PNG", "JPG")
            else -> listOf("MD", "TXT", "HTML", "PDF", "JSON")
        }
    }
    var selectedExt by remember(formatOptions) {
        mutableStateOf(
            activeTab?.extension?.takeIf { it in formatOptions } ?: formatOptions.first()
        )
    }
    var quality by remember { mutableFloatStateOf(92f) }
    var folder by remember { mutableStateOf(activeFile?.folder ?: uiState.settings.defaultFolder) }
    var confirmOverwrite by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save & Export", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (activeTab == null) {
                    Text("Open a file in a workspace tab first to save or export it.")
                } else {
                    Button(
                        onClick = {
                            onSaveCurrent()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Current (${activeTab.title})")
                    }

                    HorizontalDivider()
                    Text("Save As / Convert Locally", style = MaterialTheme.typography.labelLarge)

                    OutlinedTextField(
                        value = fileName,
                        onValueChange = { fileName = it },
                        label = { Text("File Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = folder,
                        onValueChange = { folder = it },
                        label = { Text("Workspace Folder") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Format", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        formatOptions.take(4).forEach { fmt ->
                            FilterChip(
                                selected = selectedExt == fmt,
                                onClick = { selectedExt = fmt },
                                label = { Text(fmt) }
                            )
                        }
                    }

                    if (activeTab.category == FileCategory.IMAGE || selectedExt == "JPG" || selectedExt == "WEBP") {
                        Text("Export Quality: ${quality.toInt()}%", style = MaterialTheme.typography.labelMedium)
                        Slider(value = quality, onValueChange = { quality = it }, valueRange = 20f..100f)
                    }

                    val existsAlready = uiState.files.any {
                        it.name.equals("$fileName.${selectedExt.lowercase()}", ignoreCase = true)
                    }
                    if (existsAlready) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = confirmOverwrite, onCheckedChange = { confirmOverwrite = it })
                            Text("Confirm creating/updating matching name", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onExportToDeviceFolder(activeTab.filePath, "$fileName.${selectedExt.lowercase()}")
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Choose Device Output Location...")
                    }
                }
            }
        },
        confirmButton = {
            if (activeTab != null) {
                Button(
                    onClick = {
                        onSaveAsLocal(fileName, selectedExt, folder)
                        onDismiss()
                    }
                ) {
                    Text("Save Copy")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun GlobalSearchDialog(
    uiState: StudioUiState,
    onDismiss: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectTab: (StudioTab) -> Unit,
    onOpenFile: (WorkspaceFile) -> Unit,
    onOpenTool: (String) -> Unit
) {
    val q = uiState.globalSearchQuery.trim()
    val matchingTabs = remember(q) {
        StudioTab.entries.filter { q.isEmpty() || it.title.contains(q, true) || it.subtitle.contains(q, true) }
    }
    val matchingFiles = remember(q, uiState.files) {
        uiState.files.filter { q.isEmpty() || it.name.contains(q, true) || it.extension.contains(q, true) }
    }
    val matchingTools = remember(q) {
        StudioCatalog.TOOLS.filter { q.isEmpty() || it.title.contains(q, true) || it.description.contains(q, true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            OutlinedTextField(
                value = uiState.globalSearchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Search files, workspaces, tools...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (matchingFiles.isNotEmpty()) {
                    item { Text("FILES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
                    items(matchingFiles.take(6), key = { it.id }) { file ->
                        ListItem(
                            headlineContent = { Text(file.name) },
                            supportingContent = { Text("${file.extension} • ${ToolsEngine.formatFileSize(file.sizeBytes)}") },
                            leadingContent = { Icon(Icons.Rounded.InsertDriveFile, null) },
                            modifier = Modifier.clickable { onOpenFile(file); onDismiss() }
                        )
                    }
                }
                if (matchingTabs.isNotEmpty()) {
                    item { Text("WORKSPACES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
                    items(matchingTabs.take(6), key = { it.id }) { tab ->
                        ListItem(
                            headlineContent = { Text(tab.title) },
                            supportingContent = { Text(tab.subtitle) },
                            leadingContent = { Icon(tab.activeIcon, null) },
                            modifier = Modifier.clickable { onSelectTab(tab); onDismiss() }
                        )
                    }
                }
                if (matchingTools.isNotEmpty()) {
                    item { Text("TOOLS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
                    items(matchingTools.take(6), key = { it.id }) { tool ->
                        ListItem(
                            headlineContent = { Text(tool.title) },
                            supportingContent = { Text(tool.description) },
                            leadingContent = { Icon(tool.icon, null) },
                            modifier = Modifier.clickable {
                                onSelectTab(StudioTab.TOOLS)
                                onOpenTool(tool.id)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun SidebarCustomizerDialog(
    settings: StudioSettings,
    onDismiss: () -> Unit,
    onSave: (order: List<String>, pinned: List<String>, hidden: List<String>) -> Unit
) {
    var order by remember { mutableStateOf(settings.tabOrder) }
    var pinned by remember { mutableStateOf(settings.pinnedTabs) }
    var hidden by remember { mutableStateOf(settings.hiddenTabs) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize Sidebar", style = MaterialTheme.typography.titleLarge) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(order, key = { it }) { id ->
                    val tab = StudioTab.entries.firstOrNull { it.id == id } ?: return@items
                    val isPinned = id in pinned
                    val isHidden = id in hidden
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(tab.activeIcon, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tab.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)

                            IconButton(
                                onClick = {
                                    val idx = order.indexOf(id)
                                    if (idx > 0) {
                                        val mutable = order.toMutableList()
                                        mutable.removeAt(idx)
                                        mutable.add(idx - 1, id)
                                        order = mutable
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, "Move up", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    val idx = order.indexOf(id)
                                    if (idx < order.lastIndex) {
                                        val mutable = order.toMutableList()
                                        mutable.removeAt(idx)
                                        mutable.add(idx + 1, id)
                                        order = mutable
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, "Move down", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    pinned = if (isPinned) pinned - id else pinned + id
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    "Pin",
                                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (tab != StudioTab.HOME && tab != StudioTab.SETTINGS) {
                                IconButton(
                                    onClick = {
                                        hidden = if (isHidden) hidden - id else hidden + id
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        "Toggle visibility",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(order, pinned, hidden); onDismiss() }) {
                Text("Save Layout")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
