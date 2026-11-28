package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.engine.PdfAndArchiveEngine
import com.example.model.*
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioIndigo
import com.example.viewmodel.StudioUiState
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Composable
fun SlidesWorkspaceScreen(
    uiState: StudioUiState,
    onOpenFile: (WorkspaceFile) -> Unit,
    onCreateDeck: (String) -> Unit,
    onUpdateContent: (String) -> Unit,
    onSave: () -> Unit,
    onExport: () -> Unit
) {
    val activeTab = uiState.openTabs.firstOrNull {
        it.tabId == uiState.activeWorkspaceTabId && it.editorTab == StudioTab.SLIDES
    }
    val deckFiles = remember(uiState.files) {
        uiState.files.filter { it.category == FileCategory.PRESENTATION }
    }
    var presenterMode by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column {
                Text(activeTab?.title ?: "Slides Workspace", style = MaterialTheme.typography.headlineSmall)
                Text("PPTX, PPT & ODP decks with Presenter Mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(onClick = { onCreateDeck("New_Presentation") }) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Deck")
                }
                if (activeTab != null) {
                    FilterChip(
                        selected = presenterMode,
                        onClick = { presenterMode = !presenterMode },
                        label = { Text(if (presenterMode) "Exit Present" else "Present") },
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp)) }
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
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(deckFiles, key = { it.id }) { file ->
                    FileRowCard(file = file, onOpen = { onOpenFile(file) }, onToggleFavorite = {})
                }
            }
        } else {
            val raw = uiState.tabTextContents[activeTab.tabId] ?: "[]"
            val slides = remember(raw) { parseSlidesJson(raw) }
            var currentIdx by remember { mutableIntStateOf(0) }
            val safeIdx = currentIdx.coerceIn(0, (slides.size - 1).coerceAtLeast(0))
            val currentSlide = slides.getOrNull(safeIdx)

            fun saveSlides(next: List<SlideData>) {
                onUpdateContent(serializeSlidesJson(next))
            }

            if (presenterMode && currentSlide != null) {
                // Full-width Presenter Stage
                Card(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(currentSlide.themeColorHex))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(28.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                currentSlide.title,
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                currentSlide.body,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (safeIdx > 0) currentIdx = safeIdx - 1 },
                                enabled = safeIdx > 0
                            ) { Text("Previous") }
                            Text("Slide ${safeIdx + 1} / ${slides.size}", color = Color.White)
                            Button(
                                onClick = { if (safeIdx < slides.lastIndex) currentIdx = safeIdx + 1 },
                                enabled = safeIdx < slides.lastIndex
                            ) { Text("Next") }
                        }
                    }
                }
            } else {
                // Slide Strip
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(slides, key = { _, s -> s.id }) { idx, slide ->
                        Surface(
                            onClick = { currentIdx = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(slide.themeColorHex),
                            border = if (idx == safeIdx) androidx.compose.foundation.BorderStroke(2.dp, StudioCyan) else null,
                            modifier = Modifier.width(120.dp).height(68.dp)
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                                Text(slide.title, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
                            }
                        }
                    }
                    item {
                        OutlinedCard(
                            onClick = {
                                val next = slides + SlideData("s_${UUID.randomUUID().toString().take(5)}", "New Slide", "• Add bullet point")
                                saveSlides(next)
                                currentIdx = next.lastIndex
                            },
                            modifier = Modifier.width(100.dp).height(68.dp)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, "Add slide")
                            }
                        }
                    }
                }

                if (currentSlide != null) {
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Slide Preview Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(currentSlide.themeColorHex)),
                            modifier = Modifier.fillMaxWidth().height(170.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(currentSlide.title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                Text(currentSlide.body, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE2E8F0))
                            }
                        }

                        OutlinedTextField(
                            value = currentSlide.title,
                            onValueChange = { newTitle ->
                                saveSlides(slides.mapIndexed { i, s -> if (i == safeIdx) s.copy(title = newTitle) else s })
                            },
                            label = { Text("Slide Title") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = currentSlide.body,
                            onValueChange = { newBody ->
                                saveSlides(slides.mapIndexed { i, s -> if (i == safeIdx) s.copy(body = newBody) else s })
                            },
                            label = { Text("Slide Content") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Theme Swatches
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Slide Theme:", style = MaterialTheme.typography.labelMedium)
                            listOf(0xFF1E293B, 0xFF1E1B4B, 0xFF0F3D3E, 0xFF3F1D38).forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(hex))
                                        .clickable {
                                            saveSlides(slides.mapIndexed { i, s -> if (i == safeIdx) s.copy(themeColorHex = hex) else s })
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseSlidesJson(raw: String): List<SlideData> {
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            SlideData(
                id = obj.optString("id", "s_$i"),
                title = obj.optString("title", "Slide ${i + 1}"),
                body = obj.optString("body", ""),
                notes = obj.optString("notes", ""),
                themeColorHex = obj.optLong("themeColorHex", 0xFF1E293B)
            )
        }
    }.getOrElse {
        listOf(SlideData("s0", "Imported Presentation", raw.take(300)))
    }
}

private fun serializeSlidesJson(slides: List<SlideData>): String {
    val arr = JSONArray()
    slides.forEach { s ->
        arr.put(JSONObject().apply {
            put("id", s.id)
            put("title", s.title)
            put("body", s.body)
            put("notes", s.notes)
            put("themeColorHex", s.themeColorHex)
        })
    }
    return arr.toString(2)
}

@Composable
fun PdfWorkspaceScreen(
    uiState: StudioUiState,
    onOpenFile: (WorkspaceFile) -> Unit,
    onSelectPage: (Int) -> Unit,
    onSaveAnnotatedPdf: (strokes: List<List<Pair<Float, Float>>>, note: String) -> Unit,
    onMergePdfs: (List<String>) -> Unit,
    onSplitPdf: (path: String, from: Int, to: Int) -> Unit,
    onCompressPdf: (path: String) -> Unit,
    onCreateBlankPdf: (String) -> Unit
) {
    val context = LocalContext.current
    val activeTab = uiState.openTabs.firstOrNull {
        it.tabId == uiState.activeWorkspaceTabId && it.editorTab == StudioTab.PDF
    }
    val pdfFiles = remember(uiState.files) { uiState.files.filter { it.category == FileCategory.PDF } }

    var signMode by remember { mutableStateOf(false) }
    var strokes by remember { mutableStateOf<List<List<Pair<Float, Float>>>>(emptyList()) }
    var currentStroke by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var annotationNote by remember { mutableStateOf("") }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var showMergeDialog by remember { mutableStateOf(false) }
    var showSplitDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(activeTab?.title ?: "PDF Workspace", style = MaterialTheme.typography.headlineSmall)
                Text("View, Sign, Annotate, Merge, Split, Compress & Print", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton(onClick = { onCreateBlankPdf("New_PDF_Note") }) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New PDF")
                }
            }
        }

        if (activeTab == null) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pdfFiles, key = { it.id }) { file ->
                    FileRowCard(file = file, onOpen = { onOpenFile(file) }, onToggleFavorite = {})
                }
            }
        } else {
            // PDF Action Strip
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = signMode,
                    onClick = { signMode = !signMode },
                    label = { Text(if (signMode) "Drawing Sign/Note" else "Sign & Annotate") },
                    leadingIcon = { Icon(Icons.Rounded.Draw, null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = { showMergeDialog = true },
                    label = { Text("Merge") },
                    leadingIcon = { Icon(Icons.Rounded.MergeType, null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = { showSplitDialog = true },
                    label = { Text("Split") },
                    leadingIcon = { Icon(Icons.Rounded.CallSplit, null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = { onCompressPdf(activeTab.filePath) },
                    label = { Text("Compress") },
                    leadingIcon = { Icon(Icons.Rounded.Compress, null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = { PdfAndArchiveEngine.printPdf(context, activeTab.filePath, activeTab.title) },
                    label = { Text("Print") },
                    leadingIcon = { Icon(Icons.Rounded.Print, null, modifier = Modifier.size(16.dp)) }
                )
            }

            if (signMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = annotationNote,
                        onValueChange = { annotationNote = it },
                        label = { Text("Annotation / Stamp Text") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = { strokes = emptyList(); annotationNote = "" }) {
                        Text("Clear")
                    }
                    Button(onClick = {
                        onSaveAnnotatedPdf(strokes, annotationNote)
                        strokes = emptyList()
                        signMode = false
                    }) {
                        Text("Save Signed")
                    }
                }
            }

            // PDF Page Canvas
            Card(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = uiState.pdfPageBitmap
                    if (bmp != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(bmp.width.toFloat() / bmp.height.coerceAtLeast(1))
                                .onSizeChanged { canvasSize = it }
                                .then(
                                    if (signMode) {
                                        Modifier.pointerInput(Unit) {
                                            detectDragGestures(
                                                onDragStart = { offset ->
                                                    val nx = (offset.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    val ny = (offset.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    currentStroke = listOf(nx to ny)
                                                },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    val nx = (change.position.x / canvasSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    val ny = (change.position.y / canvasSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    currentStroke = currentStroke + (nx to ny)
                                                },
                                                onDragEnd = {
                                                    if (currentStroke.size > 1) strokes = strokes + listOf(currentStroke)
                                                    currentStroke = emptyList()
                                                }
                                            )
                                        }
                                    } else Modifier
                                )
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "PDF Page ${uiState.pdfCurrentPage + 1}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                (strokes + listOf(currentStroke)).forEach { pts ->
                                    if (pts.size > 1) {
                                        val path = Path().apply {
                                            moveTo(pts[0].first * size.width, pts[0].second * size.height)
                                            for (i in 1 until pts.size) {
                                                lineTo(pts[i].first * size.width, pts[i].second * size.height)
                                            }
                                        }
                                        drawPath(
                                            path = path,
                                            color = StudioIndigo,
                                            style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text("Rendering PDF page...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Pagination Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onSelectPage(uiState.pdfCurrentPage - 1) },
                    enabled = uiState.pdfCurrentPage > 0
                ) { Icon(Icons.Rounded.ChevronLeft, "Previous page") }
                Text(
                    "Page ${uiState.pdfCurrentPage + 1} of ${uiState.pdfPageCount.coerceAtLeast(1)}",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                IconButton(
                    onClick = { onSelectPage(uiState.pdfCurrentPage + 1) },
                    enabled = uiState.pdfCurrentPage < uiState.pdfPageCount - 1
                ) { Icon(Icons.Rounded.ChevronRight, "Next page") }
            }
        }
    }

    if (showMergeDialog) {
        var selectedIds by remember { mutableStateOf(pdfFiles.take(2).map { it.path }.toSet()) }
        AlertDialog(
            onDismissRequest = { showMergeDialog = false },
            title = { Text("Merge PDFs") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(pdfFiles, key = { it.id }) { f ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedIds = if (f.path in selectedIds) selectedIds - f.path else selectedIds + f.path
                            }
                        ) {
                            Checkbox(checked = f.path in selectedIds, onCheckedChange = {
                                selectedIds = if (f.path in selectedIds) selectedIds - f.path else selectedIds + f.path
                            })
                            Text(f.name)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onMergePdfs(selectedIds.toList()); showMergeDialog = false }) { Text("Merge Selected") }
            },
            dismissButton = { TextButton(onClick = { showMergeDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSplitDialog && activeTab != null) {
        var fromStr by remember { mutableStateOf("1") }
        var toStr by remember { mutableStateOf(uiState.pdfPageCount.coerceAtLeast(1).toString()) }
        AlertDialog(
            onDismissRequest = { showSplitDialog = false },
            title = { Text("Split PDF Page Range") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fromStr, onValueChange = { fromStr = it }, label = { Text("From") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = toStr, onValueChange = { toStr = it }, label = { Text("To") }, modifier = Modifier.weight(1f))
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSplitPdf(activeTab.filePath, fromStr.toIntOrNull() ?: 1, toStr.toIntOrNull() ?: 1)
                    showSplitDialog = false
                }) { Text("Extract Range") }
            },
            dismissButton = { TextButton(onClick = { showSplitDialog = false }) { Text("Cancel") } }
        )
    }
}
