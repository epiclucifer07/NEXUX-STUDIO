package com.example.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.engine.*
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.StudioUiState
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

@Composable
fun CodeWorkspaceScreen(
    uiState: StudioUiState,
    onOpenFile: (WorkspaceFile) -> Unit,
    onCreateCodeFile: (name: String, ext: String) -> Unit,
    onUpdateContent: (String) -> Unit,
    onSave: () -> Unit
) {
    val activeTab = uiState.openTabs.firstOrNull {
        it.tabId == uiState.activeWorkspaceTabId && it.editorTab == StudioTab.CODE
    }
    val codeFiles = remember(uiState.files) {
        uiState.files.filter { it.category == FileCategory.CODE || it.extension in FormatRegistry.CODE_FORMATS }
    }
    var showPreviewOrTerminal by remember { mutableStateOf(false) }
    var terminalLog by remember { mutableStateOf("NEXUS Local Terminal Ready.\nTap 'Run Check' to validate syntax.") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(activeTab?.title ?: "Code Workspace", style = MaterialTheme.typography.headlineSmall)
                Text("HTML, CSS, JS, TS, Python, JSON, XML, YAML, SQL, MD", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(onClick = { onCreateCodeFile("script", "PY") }) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Code")
                }
                if (activeTab != null) {
                    IconButton(onClick = onSave) { Icon(Icons.Rounded.Save, "Save code") }
                }
            }
        }

        if (activeTab == null) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(codeFiles, key = { it.id }) { file ->
                    FileRowCard(file = file, onOpen = { onOpenFile(file) }, onToggleFavorite = {})
                }
            }
        } else {
            val content = uiState.tabTextContents[activeTab.tabId] ?: ""

            // File tree quick switcher + Terminal / Preview controls
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                codeFiles.take(5).forEach { f ->
                    AssistChip(onClick = { onOpenFile(f) }, label = { Text(f.name) })
                }
                FilterChip(
                    selected = showPreviewOrTerminal,
                    onClick = { showPreviewOrTerminal = !showPreviewOrTerminal },
                    label = { Text(if (showPreviewOrTerminal) "Editor" else "Terminal & Highlight") }
                )
                Button(onClick = {
                    showPreviewOrTerminal = true
                    terminalLog = runLocalCodeCheck(activeTab.extension, content)
                }) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Run Check")
                }
            }

            if (showPreviewOrTerminal) {
                // Syntax Highlighted Readout + Terminal Output
                Card(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF231813))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)
                    ) {
                        Text("SYNTAX HIGHLIGHTED VIEW (${activeTab.extension})", style = MaterialTheme.typography.labelSmall, color = LatteGold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = highlightSyntax(content),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                        )
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A120E))
                ) {
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp)) {
                        Text("LOCAL OFFLINE TERMINAL", style = MaterialTheme.typography.labelSmall, color = LatteGold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            terminalLog,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = Color(0xFFF5EBDC)
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = content,
                    onValueChange = onUpdateContent,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
        }
    }
}

private fun runLocalCodeCheck(ext: String, code: String): String {
    val lines = code.lines().size
    val openB = code.count { it == '{' }
    val closeB = code.count { it == '}' }
    val openP = code.count { it == '(' }
    val closeP = code.count { it == ')' }
    val sb = StringBuilder("$ check --lang=$ext ($lines lines)\n")
    if (ext == "JSON") {
        runCatching {
            if (code.trim().startsWith("[")) JSONArray(code) else JSONObject(code)
            sb.appendLine("✓ Valid JSON syntax")
        }.onFailure {
            sb.appendLine("✗ JSON Parse Error: ${it.localizedMessage}")
        }
    } else {
        if (openB != closeB) sb.appendLine("⚠ Mismatched braces: {=$openB vs }=$closeB")
        if (openP != closeP) sb.appendLine("⚠ Mismatched parens: (=$openP vs )=$closeP")
        if (openB == closeB && openP == closeP) sb.appendLine("✓ Structure & delimiter check passed")
    }
    return sb.toString().trim()
}

private fun highlightSyntax(code: String) = buildAnnotatedString {
    val keywords = setOf("def", "fun", "val", "var", "if", "else", "return", "import", "class", "function", "const", "let", "SELECT", "FROM", "WHERE")
    code.lines().forEach { line ->
        val trimmed = line.trimStart()
        when {
            trimmed.startsWith("#") || trimmed.startsWith("//") -> {
                withStyle(SpanStyle(color = Color(0xFF64748B))) { append(line) }
            }
            else -> {
                line.split(Regex("(?<=\\s)|(?=\\s)")).forEach { token ->
                    when {
                        token.trim() in keywords -> withStyle(SpanStyle(color = Color(0xFF818CF8), fontWeight = FontWeight.Bold)) { append(token) }
                        token.startsWith("\"") || token.startsWith("'") -> withStyle(SpanStyle(color = Color(0xFF34D399))) { append(token) }
                        token.trim().all { it.isDigit() } && token.isNotBlank() -> withStyle(SpanStyle(color = Color(0xFFFBBF24))) { append(token) }
                        else -> withStyle(SpanStyle(color = Color(0xFFE2E8F0))) { append(token) }
                    }
                }
            }
        }
        append("\n")
    }
}

@Composable
fun ConvertWorkspaceScreen(
    uiState: StudioUiState,
    onEnqueueConversion: (source: WorkspaceFile, targetExt: String, preset: String) -> Unit,
    onBatchConvertImages: () -> Unit,
    onOpenOutputPath: (String) -> Unit
) {
    var selectedFile by remember(uiState.files) { mutableStateOf(uiState.files.firstOrNull()) }
    val targets = remember(selectedFile) {
        selectedFile?.let { FormatRegistry.compatibleTargetsFor(it.extension) } ?: emptyList()
    }
    var selectedTarget by remember(targets) { mutableStateOf(targets.firstOrNull() ?: "PNG") }
    var selectedPreset by remember { mutableStateOf("Balanced Quality") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Universal Conversion Center", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Convert Documents, Images, Sheets, MP3/WAV Audio, and 5 Video Formats locally.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Source Picker
        Card {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Source File", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.files.forEach { file ->
                        FilterChip(
                            selected = selectedFile?.id == file.id,
                            onClick = { selectedFile = file },
                            label = { Text("${file.name} (${file.extension})") }
                        )
                    }
                }

                Text("2. Destination Format", style = MaterialTheme.typography.titleSmall)
                if (targets.isEmpty()) {
                    Text("No direct conversion targets for this file type.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        targets.forEach { fmt ->
                            FilterChip(selected = selectedTarget == fmt, onClick = { selectedTarget = fmt }, label = { Text(fmt) })
                        }
                    }
                }

                Text("3. Preset", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Balanced Quality", "Compact Size", "High Fidelity").forEach { preset ->
                        FilterChip(selected = selectedPreset == preset, onClick = { selectedPreset = preset }, label = { Text(preset) })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            selectedFile?.let { onEnqueueConversion(it, selectedTarget, selectedPreset) }
                        },
                        enabled = selectedFile != null && targets.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Convert Now")
                    }
                    OutlinedButton(onClick = onBatchConvertImages) {
                        Text("Batch Images -> WEBP")
                    }
                }
            }
        }

        Text("Conversion Queue (${uiState.conversionJobs.size})", style = MaterialTheme.typography.titleMedium)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(uiState.conversionJobs, key = { it.id }) { job ->
                Card {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${job.sourceName} -> ${job.targetExt}", style = MaterialTheme.typography.titleSmall)
                            Text(job.status, style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                        }
                        LinearProgressIndicator(progress = { job.progress }, modifier = Modifier.fillMaxWidth())
                        job.outputPath?.let { path ->
                            TextButton(onClick = { onOpenOutputPath(path) }) {
                                Text("Open Converted Output")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ToolsWorkspaceScreen(
    uiState: StudioUiState,
    onOpenTool: (String?) -> Unit,
    onSelectTab: (StudioTab) -> Unit,
    onToggleFavoriteTool: (String) -> Unit,
    onOpenFile: (WorkspaceFile) -> Unit,
    onBatchRename: (files: List<WorkspaceFile>, prefix: String) -> Unit,
    onCompressPdf: (String) -> Unit,
    onMergePdfs: (List<String>) -> Unit,
    onSplitPdf: (String, Int, Int) -> Unit,
    onCreateZip: (List<String>) -> Unit,
    onExtractZip: (String) -> Unit,
    onSaveQrImage: (Bitmap, String) -> Unit
) {
    val activeTool = StudioCatalog.TOOLS.firstOrNull { it.id == uiState.activeToolId }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Tools Library", style = MaterialTheme.typography.headlineSmall)
                Text("16 offline utilities — simple & ready to run", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (activeTool != null) {
            ToolRunnerDialog(
                tool = activeTool,
                uiState = uiState,
                onDismiss = { onOpenTool(null) },
                onSelectTab = onSelectTab,
                onBatchRename = onBatchRename,
                onCompressPdf = onCompressPdf,
                onMergePdfs = onMergePdfs,
                onSplitPdf = onSplitPdf,
                onCreateZip = onCreateZip,
                onExtractZip = onExtractZip,
                onSaveQrImage = onSaveQrImage,
                onOpenFile = onOpenFile
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(StudioCatalog.TOOLS.chunked(2)) { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { tool ->
                        val isFav = tool.id in uiState.settings.favoriteTools
                        ElevatedCard(
                            onClick = { onOpenTool(tool.id) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(tool.icon, null, tint = MaterialTheme.colorScheme.primary)
                                    IconButton(
                                        onClick = { onToggleFavoriteTool(tool.id) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            "Favorite tool",
                                            tint = if (isFav) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(tool.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(tool.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ToolRunnerDialog(
    tool: StudioToolItem,
    uiState: StudioUiState,
    onDismiss: () -> Unit,
    onSelectTab: (StudioTab) -> Unit,
    onBatchRename: (List<WorkspaceFile>, String) -> Unit,
    onCompressPdf: (String) -> Unit,
    onMergePdfs: (List<String>) -> Unit,
    onSplitPdf: (String, Int, Int) -> Unit,
    onCreateZip: (List<String>) -> Unit,
    onExtractZip: (String) -> Unit,
    onSaveQrImage: (Bitmap, String) -> Unit,
    onOpenFile: (WorkspaceFile) -> Unit
) {
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tool.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tool.id) {
                    "qr_gen" -> {
                        var qrInput by remember { mutableStateOf("https://nexus.studio/offline") }
                        val bmp = remember(qrInput) { ToolsEngine.generateQrBitmap(qrInput.ifBlank { "NEXUS" }) }
                        OutlinedTextField(value = qrInput, onValueChange = { qrInput = it }, label = { Text("Text or URL") }, modifier = Modifier.fillMaxWidth())
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "Generated QR code", modifier = Modifier.size(180.dp).align(Alignment.CenterHorizontally))
                        Button(onClick = { onSaveQrImage(bmp, "QR_${System.currentTimeMillis() % 1000}.png"); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Save QR as PNG")
                        }
                    }
                    "text_format" -> {
                        var txt by remember { mutableStateOf("  hello   nexus studio\n  banana\n  apple\n  apple  ") }
                        OutlinedTextField(value = txt, onValueChange = { txt = it }, label = { Text("Input Text") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("UPPERCASE", "lowercase", "Title Case", "Trim Spaces", "Sort Lines", "Dedupe Lines", "Pretty JSON").forEach { mode ->
                                AssistChip(onClick = { txt = ToolsEngine.formatText(txt, mode) }, label = { Text(mode) })
                            }
                        }
                    }
                    "word_count" -> {
                        var txt by remember { mutableStateOf("NEXUS Studio helps you write, design, and organize locally.") }
                        val stats = remember(txt) { ToolsEngine.countWords(txt) }
                        OutlinedTextField(value = txt, onValueChange = { txt = it }, label = { Text("Paste text to count") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                        Text("Words: ${stats.words} | Chars: ${stats.characters} | Sentences: ${stats.sentences} | ~${stats.readingMinutes} min read", style = MaterialTheme.typography.bodyMedium)
                    }
                    "color_picker" -> {
                        var r by remember { mutableFloatStateOf(99f) }
                        var g by remember { mutableFloatStateOf(102f) }
                        var b by remember { mutableFloatStateOf(241f) }
                        val hex = String.format("#%02X%02X%02X", r.toInt(), g.toInt(), b.toInt())
                        Box(modifier = Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(12.dp)).background(Color(r.toInt(), g.toInt(), b.toInt())))
                        Text("HEX: $hex  •  RGB(${r.toInt()}, ${g.toInt()}, ${b.toInt()})", style = MaterialTheme.typography.titleSmall)
                        Slider(value = r, onValueChange = { r = it }, valueRange = 0f..255f)
                        Slider(value = g, onValueChange = { g = it }, valueRange = 0f..255f)
                        Slider(value = b, onValueChange = { b = it }, valueRange = 0f..255f)
                    }
                    "file_info" -> {
                        var selected by remember { mutableStateOf(uiState.files.firstOrNull()) }
                        var hash by remember { mutableStateOf("Calculating...") }
                        LaunchedEffect(selected) {
                            hash = selected?.let { ToolsEngine.sha256(it.path) } ?: "N/A"
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            uiState.files.take(6).forEach { f ->
                                FilterChip(selected = selected?.id == f.id, onClick = { selected = f }, label = { Text(f.name) })
                            }
                        }
                        selected?.let { f ->
                            Text("Name: ${f.name}\nType: ${f.extension} (${FormatRegistry.mimeTypeFor(f.extension)})\nSize: ${ToolsEngine.formatFileSize(f.sizeBytes)}\nSHA-256: ${hash.take(24)}...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    "dupe_finder" -> {
                        var dupes by remember { mutableStateOf<List<DuplicateGroup>>(emptyList()) }
                        var scanned by remember { mutableStateOf(false) }
                        Button(onClick = {
                            scope.launch {
                                dupes = ToolsEngine.findDuplicates(uiState.files)
                                scanned = true
                            }
                        }) { Text("Scan Local Workspace Now") }
                        if (scanned) {
                            if (dupes.isEmpty()) Text("No duplicate files detected!")
                            else dupes.forEach { g ->
                                Text("${g.files.size} identical files (${ToolsEngine.formatFileSize(g.sizeBytes)}): ${g.files.joinToString { it.name }}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    "file_rename" -> {
                        var prefix by remember { mutableStateOf("NX_") }
                        OutlinedTextField(value = prefix, onValueChange = { prefix = it }, label = { Text("Prefix for workspace files") })
                        Button(onClick = {
                            onBatchRename(uiState.files.take(3), prefix)
                            onDismiss()
                        }) { Text("Prefix Top 3 Files") }
                    }
                    "zip_extract" -> {
                        val zips = uiState.files.filter { it.extension == "ZIP" }
                        Button(onClick = {
                            onCreateZip(uiState.files.take(3).map { it.path })
                            onDismiss()
                        }, modifier = Modifier.fillMaxWidth()) { Text("Create Backup ZIP (Top 3 Files)") }
                        zips.forEach { z ->
                            OutlinedButton(onClick = { onExtractZip(z.path); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Extract ${z.name}")
                            }
                        }
                    }
                    "pdf_compress", "pdf_merge", "pdf_split" -> {
                        val pdfs = uiState.files.filter { it.category == FileCategory.PDF }
                        if (pdfs.isEmpty()) {
                            Text("No PDFs in workspace yet.")
                        } else {
                            Button(onClick = {
                                when (tool.id) {
                                    "pdf_compress" -> onCompressPdf(pdfs.first().path)
                                    "pdf_merge" -> onMergePdfs(pdfs.map { it.path })
                                    "pdf_split" -> onSplitPdf(pdfs.first().path, 1, 1)
                                }
                                onDismiss()
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text("Run ${tool.title} on Workspace PDF(s)")
                            }
                            TextButton(onClick = { onDismiss(); onOpenFile(pdfs.first()); onSelectTab(StudioTab.PDF) }) {
                                Text("Open PDF Workspace")
                            }
                        }
                    }
                    else -> {
                        Text(tool.description)
                        Button(onClick = {
                            onDismiss()
                            val dest = when (tool.badge) {
                                "Photos" -> StudioTab.PHOTOS
                                "Video" -> StudioTab.VIDEO
                                "PDF" -> StudioTab.PDF
                                else -> StudioTab.CONVERT
                            }
                            onSelectTab(dest)
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text("Open ${tool.badge} Workspace")
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
