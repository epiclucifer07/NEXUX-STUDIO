package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.SpreadsheetEngine
import com.example.engine.ToolsEngine
import com.example.model.FileCategory
import com.example.model.StudioTab
import com.example.model.WorkspaceFile
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioIndigo
import com.example.viewmodel.StudioUiState

@Composable
fun DocumentsWorkspaceScreen(
    uiState: StudioUiState,
    onOpenFile: (WorkspaceFile) -> Unit,
    onCreateDoc: (name: String, ext: String) -> Unit,
    onUpdateContent: (String) -> Unit,
    onSave: () -> Unit,
    onExport: () -> Unit
) {
    val activeTab = uiState.openTabs.firstOrNull {
        it.tabId == uiState.activeWorkspaceTabId && it.editorTab == StudioTab.DOCUMENTS
    }
    val docFiles = remember(uiState.files) {
        uiState.files.filter { it.category == FileCategory.DOCUMENT }
    }
    var previewMode by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Header bar
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column {
                Text(activeTab?.title ?: "Documents Workspace", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Supports PDF, DOCX, DOC, TXT, RTF, MD, ODT, HTML",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(onClick = { onCreateDoc("New_Document", "MD") }) {
                    Icon(Icons.Rounded.NoteAdd, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Doc")
                }
                if (activeTab != null) {
                    FilterChip(
                        selected = previewMode,
                        onClick = { previewMode = !previewMode },
                        label = { Text(if (previewMode) "Edit" else "Preview") }
                    )
                    OutlinedButton(onClick = onSave) {
                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }
                    OutlinedButton(onClick = onExport) {
                        Icon(Icons.Rounded.IosShare, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export")
                    }
                }
            }
        }

        if (activeTab == null) {
            Text("Open or create a document to begin:", style = MaterialTheme.typography.titleMedium)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(docFiles, key = { it.id }) { file ->
                    FileRowCard(file = file, onOpen = { onOpenFile(file) }, onToggleFavorite = {})
                }
            }
        } else {
            val content = uiState.tabTextContents[activeTab.tabId] ?: ""
            val stats = remember(content) { ToolsEngine.countWords(content) }

            // Beginner-friendly formatting toolbar
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Heading" to "\n# Section Title\n",
                    "Bold" to "**bold text**",
                    "Bullet" to "\n- List item",
                    "Quote" to "\n> Key takeaway",
                    "Checklist" to "\n- [ ] Action item"
                ).forEach { (label, snippet) ->
                    AssistChip(
                        onClick = { onUpdateContent(content + snippet) },
                        label = { Text(label) }
                    )
                }
            }

            if (previewMode) {
                Card(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        content.lines().forEach { line ->
                            when {
                                line.startsWith("# ") -> Text(line.removePrefix("# "), style = MaterialTheme.typography.headlineMedium, color = StudioCyan)
                                line.startsWith("## ") -> Text(line.removePrefix("## "), style = MaterialTheme.typography.titleLarge)
                                line.startsWith("> ") -> Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                                    Text(line.removePrefix("> "), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
                                }
                                else -> Text(line, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = content,
                    onValueChange = onUpdateContent,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("document_editor_input"),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    placeholder = { Text("Start writing your document, report, letter, or assignment...") }
                )
            }

            // Footer stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${stats.words} words • ${stats.characters} chars • ~${stats.readingMinutes} min read",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Autosave ${if (uiState.settings.autosaveEnabled) "ON" else "OFF"}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun SheetsWorkspaceScreen(
    uiState: StudioUiState,
    onOpenFile: (WorkspaceFile) -> Unit,
    onCreateSheet: (name: String) -> Unit,
    onUpdateContent: (String) -> Unit,
    onSave: () -> Unit,
    onExport: () -> Unit
) {
    val activeTab = uiState.openTabs.firstOrNull {
        it.tabId == uiState.activeWorkspaceTabId && it.editorTab == StudioTab.SHEETS
    }
    val sheetFiles = remember(uiState.files) {
        uiState.files.filter { it.category == FileCategory.SPREADSHEET }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(activeTab?.title ?: "Sheets Workspace", style = MaterialTheme.typography.headlineSmall)
                Text("XLSX, XLS, CSV, TSV & ODS with live formulas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(onClick = { onCreateSheet("New_Sheet") }) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Sheet")
                }
                if (activeTab != null) {
                    IconButton(onClick = onSave, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Save, "Save sheet")
                    }
                    IconButton(onClick = onExport, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.IosShare, "Export sheet")
                    }
                }
            }
        }

        if (activeTab == null) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sheetFiles, key = { it.id }) { file ->
                    FileRowCard(file = file, onOpen = { onOpenFile(file) }, onToggleFavorite = {})
                }
            }
        } else {
            val raw = uiState.tabTextContents[activeTab.tabId] ?: ""
            val isTsv = activeTab.extension == "TSV"
            val grid = remember(raw, isTsv) { SpreadsheetEngine.parseTable(raw, isTsv) }

            var selectedRow by remember { mutableIntStateOf(0) }
            var selectedCol by remember { mutableIntStateOf(0) }
            val cellRaw = grid.getOrNull(selectedRow)?.getOrNull(selectedCol) ?: ""
            var formulaDraft by remember(selectedRow, selectedCol, raw) { mutableStateOf(cellRaw) }
            var showChart by remember { mutableStateOf(false) }

            // Formula Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        "${('A' + selectedCol)}${selectedRow + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                OutlinedTextField(
                    value = formulaDraft,
                    onValueChange = { formulaDraft = it },
                    label = { Text("Cell / Formula (=SUM, =AVG, =MIN, =MAX)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    val mutable = grid.map { it.toMutableList() }.toMutableList()
                    if (selectedRow in mutable.indices && selectedCol in mutable[selectedRow].indices) {
                        mutable[selectedRow][selectedCol] = formulaDraft
                        onUpdateContent(SpreadsheetEngine.serializeTable(mutable, isTsv))
                    }
                }) {
                    Text("Apply")
                }
            }

            // Quick Actions
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssistChip(
                    onClick = {
                        val cols = grid.firstOrNull()?.size ?: 5
                        val updated = grid + listOf(List(cols) { "" })
                        onUpdateContent(SpreadsheetEngine.serializeTable(updated, isTsv))
                    },
                    label = { Text("+ Row") }
                )
                AssistChip(
                    onClick = {
                        val updated = grid.map { it + "" }
                        onUpdateContent(SpreadsheetEngine.serializeTable(updated, isTsv))
                    },
                    label = { Text("+ Column") }
                )
                FilterChip(
                    selected = showChart,
                    onClick = { showChart = !showChart },
                    label = { Text("Chart View") },
                    leadingIcon = { Icon(Icons.Rounded.BarChart, null, modifier = Modifier.size(16.dp)) }
                )
            }

            if (showChart) {
                // Live Canvas Bar Chart from numeric values in selected column
                val colValues = remember(grid, selectedCol) {
                    grid.mapIndexedNotNull { rIdx, _ ->
                        val v = SpreadsheetEngine.evaluateCell(grid, rIdx, selectedCol).toFloatOrNull()
                        if (v != null) {
                            val label = grid.getOrNull(rIdx)?.getOrNull(0)?.take(10) ?: "R${rIdx + 1}"
                            label to v
                        } else null
                    }
                }
                Card(modifier = Modifier.fillMaxWidth().height(220.dp)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Column ${'A' + selectedCol} Chart", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        if (colValues.isEmpty()) {
                            Text("Select a column containing numeric values to visualize.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            val maxVal = colValues.maxOf { it.second }.coerceAtLeast(1f)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val barW = (size.width / colValues.size) * 0.6f
                                val gap = (size.width / colValues.size) * 0.4f
                                colValues.forEachIndexed { idx, (_, value) ->
                                    val barH = (value / maxVal) * (size.height - 16f)
                                    val left = idx * (barW + gap) + gap / 2f
                                    drawRect(
                                        color = if (idx % 2 == 0) StudioIndigo else StudioCyan,
                                        topLeft = Offset(left, size.height - barH),
                                        size = Size(barW, barH.coerceAtLeast(4f))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Spreadsheet Grid
            Card(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(rememberScrollState())
                        .verticalScroll(rememberScrollState())
                        .padding(6.dp)
                ) {
                    // Column headers
                    Row {
                        Box(modifier = Modifier.width(42.dp).height(34.dp), contentAlignment = Alignment.Center) {
                            Text("#", style = MaterialTheme.typography.labelSmall)
                        }
                        val colCount = grid.firstOrNull()?.size ?: 0
                        for (c in 0 until colCount) {
                            Box(
                                modifier = Modifier
                                    .width(110.dp)
                                    .height(34.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${'A' + c}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    grid.forEachIndexed { rIdx, row ->
                        Row {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(40.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${rIdx + 1}", style = MaterialTheme.typography.labelSmall)
                            }
                            row.forEachIndexed { cIdx, _ ->
                                val isSel = rIdx == selectedRow && cIdx == selectedCol
                                val display = SpreadsheetEngine.evaluateCell(grid, rIdx, cIdx)
                                Box(
                                    modifier = Modifier
                                        .width(110.dp)
                                        .height(40.dp)
                                        .background(if (isSel) StudioIndigo.copy(alpha = 0.18f) else Color.Transparent)
                                        .border(
                                            if (isSel) 1.5.dp else 0.5.dp,
                                            if (isSel) StudioIndigo else MaterialTheme.colorScheme.outlineVariant
                                        )
                                        .clickable {
                                            selectedRow = rIdx
                                            selectedCol = cIdx
                                        }
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        display,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
