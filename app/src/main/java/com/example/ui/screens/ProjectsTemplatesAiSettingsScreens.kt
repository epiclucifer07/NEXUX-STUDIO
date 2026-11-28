package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.ToolsEngine
import com.example.model.*
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioIndigo
import com.example.viewmodel.StudioUiState

@Composable
fun ProjectsWorkspaceScreen(
    uiState: StudioUiState,
    onCreateProject: (name: String, desc: String, templateType: String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onOpenFile: (WorkspaceFile) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Projects", style = MaterialTheme.typography.headlineSmall)
                Text("Organize files, folders & recent studio activity", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = { showCreate = true }) {
                Icon(Icons.Rounded.CreateNewFolder, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("New Project")
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
            items(uiState.projects, key = { it.id }) { proj ->
                val projFiles = uiState.files.filter { it.projectId == proj.id || it.folder == proj.folderName }
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proj.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${proj.templateType} • Folder: ${proj.folderName}", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                            }
                            IconButton(onClick = { onDeleteProject(proj.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete project")
                            }
                        }
                        Text(proj.description, style = MaterialTheme.typography.bodySmall)
                        if (projFiles.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                projFiles.forEach { file ->
                                    AssistChip(onClick = { onOpenFile(file) }, label = { Text(file.name) })
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.activityLog.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("Recent Activity", style = MaterialTheme.typography.titleMedium)
                }
                items(uiState.activityLog.take(8), key = { it.id }) { act ->
                    ListItem(
                        headlineContent = { Text(act.title) },
                        supportingContent = { Text(act.detail) },
                        leadingContent = { Icon(Icons.Rounded.History, null) }
                    )
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("My Studio Project") }
        var desc by remember { mutableStateOf("Organized local folder for documents and media") }
        var tpl by remember { mutableStateOf("Creative Studio") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project Name") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Creative Studio", "School Course", "App Code", "Video Production").forEach { t ->
                            FilterChip(selected = tpl == t, onClick = { tpl = t }, label = { Text(t) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateProject(name.ifBlank { "Project" }, desc, tpl)
                    showCreate = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun TemplatesWorkspaceScreen(
    onUseTemplate: (StudioTemplate) -> Unit
) {
    var selectedCat by remember { mutableStateOf("All") }
    val categories = listOf("All", "Reports", "School", "Resumes", "Spreadsheets", "Presentations", "Posters", "Social", "Video")
    val filtered = remember(selectedCat) {
        if (selectedCat == "All") StudioCatalog.TEMPLATES
        else StudioCatalog.TEMPLATES.filter { it.categoryLabel == selectedCat }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Templates Gallery", style = MaterialTheme.typography.headlineSmall)
        Text("Pick a ready-to-use template to start fast.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { cat ->
                FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(cat) })
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { tpl ->
                ElevatedCard(onClick = { onUseTemplate(tpl) }, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (tpl.starterContent == "POSTER_ASSET") {
                            Image(
                                painter = painterResource(id = R.drawable.img_template_poster),
                                contentDescription = tpl.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioIndigo.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(tpl.extension, style = MaterialTheme.typography.titleSmall, color = StudioIndigo, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(tpl.title, style = MaterialTheme.typography.titleMedium)
                            Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(tpl.categoryLabel, style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                        }
                        FilledTonalButton(onClick = { onUseTemplate(tpl) }) {
                            Text("Use")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NexusAiWorkspaceScreen(
    uiState: StudioUiState,
    onSendPrompt: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val activeTab = uiState.openTabs.firstOrNull { it.tabId == uiState.activeWorkspaceTabId }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Offline AI Header
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.img_offline_ai_orb),
                    contentDescription = "Offline NEXUS AI emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("NEXUS AI (Offline Local Engine)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        if (activeTab != null) "Context attached: ${activeTab.title}"
                        else "Optional & 100% local — zero cloud calls",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioCyan
                    )
                }
            }
        }

        // Quick Local AI Actions
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "Summarize active file",
                "Analyze file formats",
                "Improve writing tone",
                "Check code syntax",
                "Help with sheet formulas"
            ).forEach { prompt ->
                AssistChip(onClick = { onSendPrompt(prompt) }, label = { Text(prompt) })
            }
        }

        // Chat Feed
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(uiState.aiMessages, key = { it.id }) { msg ->
                val align = if (msg.isUser) Alignment.End else Alignment.Start
                val bg = if (msg.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart) {
                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.widthIn(max = 520.dp)
                    ) {
                        Text(
                            msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask local AI about your active document, code, or sheet...") },
                modifier = Modifier.weight(1f).testTag("ai_prompt_input")
            )
            Button(
                onClick = {
                    if (input.isNotBlank()) {
                        onSendPrompt(input)
                        input = ""
                    }
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("ai_send_button")
            ) {
                Icon(Icons.Rounded.Send, "Send prompt")
            }
        }
    }
}

@Composable
fun SettingsWorkspaceScreen(
    uiState: StudioUiState,
    onSetTheme: (AppThemeMode) -> Unit,
    onToggleSimpleMode: () -> Unit,
    onSetAutosave: (Boolean) -> Unit,
    onSetLocalAi: (Boolean) -> Unit,
    onSetPerformance: (String) -> Unit,
    onSetDefaultFolder: (String) -> Unit,
    onClearCache: () -> Unit,
    onOpenSidebarCustomizer: () -> Unit,
    onAddShortcut: (String, StudioTab) -> Unit,
    onRemoveShortcut: (String) -> Unit,
    onExportSettings: () -> String,
    onImportSettings: (String) -> Unit
) {
    val settings = uiState.settings
    var showJsonDialog by remember { mutableStateOf(false) }
    var showShortcutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)

        // Appearance & Mode
        Card {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Theme & Interface", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            AppThemeMode.LIGHT -> "Cream & Brown"
                            AppThemeMode.DARK -> "Dark Espresso"
                            AppThemeMode.SYSTEM -> "System"
                        }
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetTheme(mode) },
                            label = { Text(label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Simple Beginner Mode", style = MaterialTheme.typography.titleSmall)
                        Text("Hides dense controls inside expandable panels", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = settings.isSimpleMode, onCheckedChange = { onToggleSimpleMode() })
                }
            }
        }

        // Sidebar & Quick Access Customization
        Card {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sidebar & Custom Shortcuts", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenSidebarCustomizer) { Text("Pin / Reorder / Hide Tabs") }
                    OutlinedButton(onClick = { showShortcutDialog = true }) { Text("+ Shortcut") }
                }
                settings.shortcuts.forEach { sc ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⚡ ${sc.label} -> ${sc.targetTabId}", style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { onRemoveShortcut(sc.id) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, "Remove shortcut", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Autosave, Local AI & Performance
        Card {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Workspace Behavior", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Autosave", style = MaterialTheme.typography.titleSmall)
                        Text("Automatically save text, code & sheet edits locally", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = settings.autosaveEnabled, onCheckedChange = onSetAutosave)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Optional Local AI (NEXUS AI)", style = MaterialTheme.typography.titleSmall)
                        Text("Show offline AI workspace tab", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = settings.localAiEnabled, onCheckedChange = onSetLocalAi)
                }
                Text("Performance Profile", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Battery Saver", "Balanced", "High Performance").forEach { perf ->
                        FilterChip(selected = settings.performanceMode == perf, onClick = { onSetPerformance(perf) }, label = { Text(perf) })
                    }
                }
                var folderDraft by remember(settings.defaultFolder) { mutableStateOf(settings.defaultFolder) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = folderDraft,
                        onValueChange = { folderDraft = it },
                        label = { Text("Default Workspace Folder") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSetDefaultFolder(folderDraft.ifBlank { "Workspace" }) }) { Text("Set") }
                }
            }
        }

        // Storage, File Associations & Backup
        Card {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Storage & File Associations", style = MaterialTheme.typography.titleMedium)
                Text("Local Workspace Used: ${ToolsEngine.formatFileSize(uiState.localStorageBytes)}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Audio: MP3 & WAV • Video: MP4, MKV, MOV, MPEG, WEBM • Images: JPG, PNG, WEBP, GIF, SVG, BMP, TIFF, ICO, HEIC",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onClearCache) { Text("Clear Temp Cache") }
                    Button(onClick = { showJsonDialog = true }) { Text("Import / Export Settings") }
                }
            }
        }

        // About & Creator
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("About NEXUS Studio", style = MaterialTheme.typography.titleMedium)
                    Text("Made by epic_lucifer45", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("100% Offline • On-Device Creative & Productivity Suite", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Rounded.Verified, contentDescription = "Made by epic_lucifer45", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }

    if (showJsonDialog) {
        var jsonText by remember { mutableStateOf(onExportSettings()) }
        AlertDialog(
            onDismissRequest = { showJsonDialog = false },
            title = { Text("Import / Export Settings JSON") },
            text = {
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = { onImportSettings(jsonText); showJsonDialog = false }) { Text("Apply JSON") }
            },
            dismissButton = { TextButton(onClick = { showJsonDialog = false }) { Text("Close") } }
        )
    }

    if (showShortcutDialog) {
        var label by remember { mutableStateOf("Quick PDF") }
        var target by remember { mutableStateOf(StudioTab.PDF) }
        AlertDialog(
            onDismissRequest = { showShortcutDialog = false },
            title = { Text("Add Custom Shortcut") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Shortcut Name") })
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioTab.entries.take(10).forEach { tab ->
                            FilterChip(selected = target == tab, onClick = { target = tab }, label = { Text(tab.shortTitle) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddShortcut(label.ifBlank { target.title }, target)
                    showShortcutDialog = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showShortcutDialog = false }) { Text("Cancel") } }
        )
    }
}
