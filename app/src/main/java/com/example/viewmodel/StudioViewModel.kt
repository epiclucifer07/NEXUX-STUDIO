package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.LocalWorkspaceRepository
import com.example.data.SettingsStore
import com.example.data.StudioDatabase
import com.example.engine.*
import com.example.model.*
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class StudioUiState(
    val activeNavigationTab: StudioTab = StudioTab.HOME,
    val settings: StudioSettings = StudioSettings(),
    val files: List<WorkspaceFile> = emptyList(),
    val openTabs: List<WorkspaceTab> = emptyList(),
    val activeWorkspaceTabId: String? = null,
    val secondarySplitTabId: String? = null,
    val isSplitScreen: Boolean = false,
    val isInspectorOpen: Boolean = false,
    val isSidebarVisible: Boolean = true,
    val showAllTabsSheet: Boolean = false,
    val projects: List<StudioProject> = emptyList(),
    val recentTools: List<String> = emptyList(),
    val activityLog: List<ActivityEntry> = emptyList(),
    val tabTextContents: Map<String, String> = emptyMap(),
    val globalSearchQuery: String = "",
    val showSearchDialog: Boolean = false,
    val showQuickCreateDialog: Boolean = false,
    val showSaveExportDialog: Boolean = false,
    val showSidebarCustomizer: Boolean = false,
    val activeToolId: String? = null,
    val statusMessage: String = "Ready • Local Workspace",
    val processingProgress: Float? = null,
    val localStorageBytes: Long = 0L,
    val photoEditParams: PhotoEditParams = PhotoEditParams(),
    val activePhotoBitmap: Bitmap? = null,
    val audioEditParams: AudioEditParams = AudioEditParams(),
    val videoEditParams: VideoEditParams = VideoEditParams(),
    val videoThumbnails: List<Bitmap> = emptyList(),
    val pdfPageCount: Int = 0,
    val pdfCurrentPage: Int = 0,
    val pdfPageBitmap: Bitmap? = null,
    val conversionJobs: List<ConversionJob> = emptyList(),
    val aiMessages: List<AiChatMessage> = listOf(
        AiChatMessage(
            id = "welcome_ai",
            isUser = false,
            text = "Hi! I'm NEXUS AI running 100% locally on your device. Open any document, spreadsheet, or code file and ask me to summarize, check formulas, inspect code, or analyze formats."
        )
    ),
    val snackbarEvent: String? = null,
    val pendingExternalExportPath: String? = null,
    val pendingExternalExportName: String? = null
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val db = StudioDatabase.getInstance(application)
    private val settingsStore = SettingsStore(application)
    val repository = LocalWorkspaceRepository(application, db.studioDao(), settingsStore)
    val audioEngine = AudioEngine()

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeededWorkspace()
            refreshStorageSize()
        }

        viewModelScope.launch {
            settingsStore.settingsFlow.collect { settings ->
                _uiState.update { state ->
                    val fallbackTab = if (!settings.localAiEnabled && state.activeNavigationTab == StudioTab.NEXUS_AI) {
                        StudioTab.HOME
                    } else state.activeNavigationTab
                    state.copy(settings = settings, activeNavigationTab = fallbackTab)
                }
            }
        }

        viewModelScope.launch {
            repository.filesFlow.collect { files ->
                _uiState.update { it.copy(files = files) }
                refreshStorageSize()
            }
        }

        viewModelScope.launch {
            repository.tabsFlow.collect { tabs ->
                _uiState.update { state ->
                    val nextActive = when {
                        state.activeWorkspaceTabId != null && tabs.any { it.tabId == state.activeWorkspaceTabId } ->
                            state.activeWorkspaceTabId
                        tabs.isNotEmpty() -> tabs.first().tabId
                        else -> null
                    }
                    state.copy(openTabs = tabs, activeWorkspaceTabId = nextActive)
                }
                // Preload content for newly restored tabs
                tabs.forEach { tab ->
                    if (!_uiState.value.tabTextContents.containsKey(tab.tabId)) {
                        loadTabContent(tab)
                    }
                }
            }
        }

        viewModelScope.launch {
            repository.projectsFlow.collect { projects ->
                _uiState.update { it.copy(projects = projects) }
            }
        }

        viewModelScope.launch {
            repository.recentToolsFlow.collect { recent ->
                _uiState.update { it.copy(recentTools = recent) }
            }
        }

        viewModelScope.launch {
            repository.activityFlow.collect { activity ->
                _uiState.update { it.copy(activityLog = activity) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stopPlayback()
    }

    fun selectNavigationTab(tab: StudioTab) {
        if (tab == StudioTab.NEXUS_AI && !_uiState.value.settings.localAiEnabled) {
            postSnackbar("Local AI is disabled in Settings.")
            return
        }
        _uiState.update { it.copy(activeNavigationTab = tab) }
    }

    fun toggleSimpleMode() {
        val next = !_uiState.value.settings.isSimpleMode
        viewModelScope.launch {
            settingsStore.setSimpleMode(next)
            postSnackbar(if (next) "Switched to Simple Mode" else "Switched to Advanced Mode")
        }
    }

    fun toggleDarkMode() {
        val current = _uiState.value.settings.themeMode
        val next = if (current == AppThemeMode.DARK) AppThemeMode.LIGHT else AppThemeMode.DARK
        viewModelScope.launch {
            settingsStore.updateTheme(next)
            postSnackbar(if (next == AppThemeMode.DARK) "Dark Espresso Mode" else "Cream & Brown Mode")
        }
    }

    fun toggleInspector() {
        _uiState.update { it.copy(isInspectorOpen = !it.isInspectorOpen) }
    }

    fun toggleSidebarVisible() {
        _uiState.update { it.copy(isSidebarVisible = !it.isSidebarVisible) }
    }

    fun setShowAllTabsSheet(show: Boolean) {
        _uiState.update { it.copy(showAllTabsSheet = show) }
    }

    fun toggleSplitScreen() {
        _uiState.update { state ->
            val enable = !state.isSplitScreen
            val second = if (enable) {
                state.openTabs.firstOrNull { it.tabId != state.activeWorkspaceTabId }?.tabId
            } else null
            state.copy(isSplitScreen = enable, secondarySplitTabId = second)
        }
    }

    fun setSecondarySplitTab(tabId: String) {
        _uiState.update { it.copy(secondarySplitTabId = tabId, isSplitScreen = true) }
    }

    fun openSearchDialog(show: Boolean) {
        _uiState.update { it.copy(showSearchDialog = show) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(globalSearchQuery = query) }
    }

    fun openQuickCreateDialog(show: Boolean) {
        _uiState.update { it.copy(showQuickCreateDialog = show) }
    }

    fun openSaveExportDialog(show: Boolean) {
        _uiState.update { it.copy(showSaveExportDialog = show) }
    }

    fun openSidebarCustomizer(show: Boolean) {
        _uiState.update { it.copy(showSidebarCustomizer = show) }
    }

    fun openTool(toolId: String?) {
        _uiState.update { it.copy(activeToolId = toolId) }
        if (toolId != null) {
            viewModelScope.launch { repository.recordToolUse(toolId) }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarEvent = null) }
    }

    fun postSnackbar(msg: String) {
        _uiState.update { it.copy(snackbarEvent = msg, statusMessage = msg) }
    }

    fun clearPendingExport() {
        _uiState.update { it.copy(pendingExternalExportPath = null, pendingExternalExportName = null) }
    }

    fun requestExternalExport(path: String, suggestedName: String) {
        _uiState.update { it.copy(pendingExternalExportPath = path, pendingExternalExportName = suggestedName) }
    }

    fun handleUniversalImport(uri: Uri) {
        viewModelScope.launch {
            setBusy(0.2f, "Importing file...")
            val imported = repository.importFromUri(uri)
            setBusy(null, "Ready • Local Workspace")
            if (imported != null) {
                openFileInTab(imported)
                postSnackbar("Opened ${imported.name} (${imported.extension})")
            } else {
                postSnackbar("Could not read the selected file.")
            }
        }
    }

    fun handleExternalExportToUri(destUri: Uri) {
        val path = _uiState.value.pendingExternalExportPath ?: return
        clearPendingExport()
        viewModelScope.launch {
            setBusy(0.4f, "Exporting to chosen folder...")
            val ok = repository.exportToUri(path, destUri)
            setBusy(null, if (ok) "Exported locally" else "Export failed")
            postSnackbar(if (ok) "Exported successfully!" else "Failed to write to destination.")
        }
    }

    fun openFileInTab(file: WorkspaceFile, forceEditorTab: StudioTab? = null) {
        viewModelScope.launch {
            val existing = _uiState.value.openTabs.firstOrNull { it.fileId == file.id }
            if (existing != null) {
                val targetEditor = forceEditorTab ?: existing.editorTab
                _uiState.update {
                    it.copy(
                        activeWorkspaceTabId = existing.tabId,
                        activeNavigationTab = targetEditor,
                        statusMessage = "Viewing ${file.name}"
                    )
                }
                loadActiveMediaState(file)
                return@launch
            }

            val editor = forceEditorTab ?: FormatRegistry.targetWorkspaceForExtension(file.extension)
            val newTab = WorkspaceTab(
                tabId = "tab_${UUID.randomUUID().toString().take(8)}",
                fileId = file.id,
                title = file.name,
                extension = file.extension,
                category = file.category,
                editorTab = editor,
                filePath = file.path,
                orderIndex = _uiState.value.openTabs.size
            )
            repository.upsertTab(newTab)
            loadTabContent(newTab)
            _uiState.update {
                it.copy(
                    activeWorkspaceTabId = newTab.tabId,
                    activeNavigationTab = editor,
                    statusMessage = "Opened ${file.name}"
                )
            }
            loadActiveMediaState(file)
        }
    }

    fun selectWorkspaceTab(tab: WorkspaceTab) {
        _uiState.update {
            it.copy(
                activeWorkspaceTabId = tab.tabId,
                activeNavigationTab = tab.editorTab,
                statusMessage = "Switched to ${tab.title}"
            )
        }
        _uiState.value.files.firstOrNull { it.id == tab.fileId }?.let { file ->
            viewModelScope.launch { loadActiveMediaState(file) }
        }
    }

    fun closeWorkspaceTab(tabId: String) {
        viewModelScope.launch {
            repository.closeTab(tabId)
        }
    }

    fun closeOtherWorkspaceTabs(keepTabId: String) {
        viewModelScope.launch {
            repository.closeOtherTabs(keepTabId)
        }
    }

    fun togglePinWorkspaceTab(tab: WorkspaceTab) {
        viewModelScope.launch {
            repository.upsertTab(tab.copy(isPinned = !tab.isPinned))
        }
    }

    fun moveWorkspaceTab(tab: WorkspaceTab, delta: Int) {
        val current = _uiState.value.openTabs.toMutableList()
        val idx = current.indexOfFirst { it.tabId == tab.tabId }
        val target = idx + delta
        if (idx < 0 || target !in current.indices) return
        val item = current.removeAt(idx)
        current.add(target, item)
        viewModelScope.launch {
            repository.saveTabsOrder(current)
        }
    }

    fun updateActiveTabZoom(zoom: Int) {
        val tab = activeWorkspaceTab() ?: return
        val clamped = zoom.coerceIn(50, 200)
        viewModelScope.launch {
            repository.upsertTab(tab.copy(zoomPercent = clamped))
        }
    }

    private fun loadTabContent(tab: WorkspaceTab) {
        val file = _uiState.value.files.firstOrNull { it.id == tab.fileId }
            ?: WorkspaceFile(
                id = tab.fileId,
                name = tab.title,
                path = tab.filePath,
                extension = tab.extension,
                category = tab.category,
                sizeBytes = File(tab.filePath).length(),
                modifiedAt = File(tab.filePath).lastModified()
            )
        viewModelScope.launch {
            if (file.category in listOf(
                    FileCategory.DOCUMENT, FileCategory.SPREADSHEET,
                    FileCategory.PRESENTATION, FileCategory.CODE
                )
            ) {
                val text = repository.readTextContent(file)
                _uiState.update { state ->
                    state.copy(tabTextContents = state.tabTextContents + (tab.tabId to text))
                }
            }
            if (tab.tabId == _uiState.value.activeWorkspaceTabId) {
                loadActiveMediaState(file)
            }
        }
    }

    private suspend fun loadActiveMediaState(file: WorkspaceFile) {
        when (file.category) {
            FileCategory.IMAGE -> {
                val bmp = MediaImageEngine.loadBitmap(file.path)
                _uiState.update {
                    it.copy(
                        activePhotoBitmap = bmp,
                        photoEditParams = PhotoEditParams(
                            resizeWidth = bmp?.width ?: 0,
                            resizeHeight = bmp?.height ?: 0
                        )
                    )
                }
            }
            FileCategory.PDF -> {
                val count = PdfAndArchiveEngine.getPdfPageCount(file.path)
                val firstPage = if (count > 0) PdfAndArchiveEngine.renderPdfPage(file.path, 0) else null
                _uiState.update {
                    it.copy(pdfPageCount = count, pdfCurrentPage = 0, pdfPageBitmap = firstPage)
                }
            }
            FileCategory.AUDIO -> {
                val (dur, wave) = AudioEngine.extractWaveform(file.path)
                _uiState.update {
                    it.copy(
                        audioEditParams = AudioEditParams(
                            durationMs = dur,
                            waveformSamples = wave
                        )
                    )
                }
            }
            FileCategory.VIDEO -> {
                val info = VideoEngine.inspectVideo(file.path)
                _uiState.update {
                    it.copy(
                        videoThumbnails = info.thumbnails,
                        videoEditParams = VideoEditParams(
                            durationMs = info.durationMs,
                            width = info.width,
                            height = info.height,
                            codecInfo = info.codecSummary,
                            isCodecCompatible = info.isCompatible,
                            compatibilityNote = info.compatibilityExplanation
                        )
                    )
                }
            }
            else -> Unit
        }
    }

    fun updateActiveTextContent(newText: String) {
        val tab = activeWorkspaceTab() ?: return
        _uiState.update { state ->
            state.copy(tabTextContents = state.tabTextContents + (tab.tabId to newText))
        }
        if (!tab.isDirty) {
            viewModelScope.launch { repository.upsertTab(tab.copy(isDirty = true)) }
        }
        if (_uiState.value.settings.autosaveEnabled) {
            saveTab(tab.tabId, newText, silent = true)
        }
    }

    fun saveActiveTab() {
        val tab = activeWorkspaceTab() ?: return
        val text = _uiState.value.tabTextContents[tab.tabId]
        if (text != null) {
            saveTab(tab.tabId, text, silent = false)
        } else {
            postSnackbar("${tab.title} is up to date locally.")
        }
    }

    private fun saveTab(tabId: String, content: String, silent: Boolean) {
        val tab = _uiState.value.openTabs.firstOrNull { it.tabId == tabId } ?: return
        val file = _uiState.value.files.firstOrNull { it.id == tab.fileId } ?: return
        viewModelScope.launch {
            repository.saveTextContent(file, content)
            repository.upsertTab(tab.copy(isDirty = false, lastSavedAt = System.currentTimeMillis()))
            if (!silent) postSnackbar("Saved ${file.name}")
        }
    }

    fun saveAsNewFile(newName: String, formatExt: String, folder: String = _uiState.value.settings.defaultFolder) {
        val tab = activeWorkspaceTab() ?: return
        val cleanBase = newName.substringBeforeLast(".").ifBlank { "Untitled" }
        val finalName = "$cleanBase.${formatExt.lowercase()}"
        val text = _uiState.value.tabTextContents[tab.tabId]

        viewModelScope.launch {
            setBusy(0.3f, "Saving $finalName...")
            val created: WorkspaceFile? = when {
                tab.category == FileCategory.IMAGE && _uiState.value.activePhotoBitmap != null -> {
                    val edited = MediaImageEngine.applyEdits(_uiState.value.activePhotoBitmap!!, _uiState.value.photoEditParams)
                    val dir = File(repository.workspaceRoot, folder).apply { mkdirs() }
                    val dest = repository.uniqueFile(dir, finalName)
                    if (MediaImageEngine.exportBitmap(edited, dest, formatExt)) {
                        repository.registerPhysicalFile(dest, folder)
                    } else null
                }
                formatExt.equals("PDF", true) && text != null -> {
                    val dir = File(repository.workspaceRoot, folder).apply { mkdirs() }
                    val dest = repository.uniqueFile(dir, finalName)
                    if (PdfAndArchiveEngine.createPdfFromText(cleanBase, text, dest)) {
                        repository.registerPhysicalFile(dest, folder)
                    } else null
                }
                text != null -> repository.createTextFile(finalName, folder, null, text)
                else -> {
                    val src = File(tab.filePath)
                    if (src.exists()) {
                        val dir = File(repository.workspaceRoot, folder).apply { mkdirs() }
                        val dest = repository.uniqueFile(dir, finalName)
                        src.copyTo(dest, overwrite = true)
                        repository.registerPhysicalFile(dest, folder)
                    } else null
                }
            }
            setBusy(null, "Ready")
            if (created != null) {
                openFileInTab(created)
                postSnackbar("Saved as ${created.name}")
            } else {
                postSnackbar("Save As failed for $finalName")
            }
        }
    }

    fun createNewFile(name: String, extension: String, folder: String = "Workspace", initialContent: String? = null) {
        viewModelScope.launch {
            val ext = extension.uppercase()
            val fullName = if (name.contains(".")) name else "$name.${ext.lowercase()}"
            val content = initialContent ?: when (ext) {
                "CSV" -> "Column A,Column B,Column C\nSample 1,100,200\nSample 2,150,250\nTotal,=SUM(B2:B3),=SUM(C2:C3)"
                "PPTX", "PPT", "ODP" -> """[{"id":"s1","title":"New Presentation","body":"• Key point one\n• Key point two","notes":"","themeColorHex":4280167998}]"""
                "HTML" -> "<!DOCTYPE html>\n<html>\n<body>\n  <h1>Hello NEXUS Studio</h1>\n  <p>Edit locally and preview live.</p>\n</body>\n</html>"
                "JSON" -> "{\n  \"studio\": \"NEXUS\",\n  \"offline\": true\n}"
                "PY" -> "def main():\n    print(\"Hello from NEXUS Studio\")\n\nif __name__ == \"__main__\":\n    main()"
                else -> "# $name\n\nStart writing locally..."
            }
            val file = if (ext == "PDF") {
                val dir = File(repository.workspaceRoot, folder).apply { mkdirs() }
                val dest = repository.uniqueFile(dir, fullName)
                PdfAndArchiveEngine.createPdfFromText(name.substringBeforeLast("."), content, dest)
                repository.registerPhysicalFile(dest, folder)
            } else {
                repository.createTextFile(fullName, folder, null, content)
            }
            openFileInTab(file)
            postSnackbar("Created ${file.name}")
        }
    }

    fun createFromTemplate(template: StudioTemplate) {
        viewModelScope.launch {
            if (template.starterContent == "POSTER_ASSET") {
                val bmp = BitmapFactory.decodeResource(getApplication<Application>().resources, R.drawable.img_template_poster)
                if (bmp != null) {
                    val dir = File(repository.workspaceRoot, "Templates").apply { mkdirs() }
                    val fileName = "${template.title.replace(" ", "_")}.png"
                    val dest = repository.uniqueFile(dir, fileName)
                    FileOutputStream(dest).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
                    val reg = repository.registerPhysicalFile(dest, "Templates")
                    openFileInTab(reg, template.targetTab)
                    postSnackbar("Created from template: ${reg.name}")
                }
            } else {
                val fileName = "${template.title.replace(" ", "_")}.${template.extension.lowercase()}"
                val created = repository.createTextFile(fileName, "Templates", null, template.starterContent)
                openFileInTab(created, template.targetTab)
                postSnackbar("Opened template ${created.name}")
            }
        }
    }

    // --- Photo Editing ---
    fun updatePhotoParams(transform: (PhotoEditParams) -> PhotoEditParams) {
        _uiState.update { it.copy(photoEditParams = transform(it.photoEditParams)) }
    }

    fun applyAndSavePhotoEdits(exportFormat: String = "PNG", quality: Int = 92) {
        val tab = activeWorkspaceTab() ?: return
        val srcBmp = _uiState.value.activePhotoBitmap ?: return
        viewModelScope.launch {
            setBusy(0.4f, "Processing image edits...")
            val edited = withContext(Dispatchers.Default) {
                MediaImageEngine.applyEdits(srcBmp, _uiState.value.photoEditParams)
            }
            val dir = File(repository.workspaceRoot, "Media").apply { mkdirs() }
            val base = tab.title.substringBeforeLast(".")
            val dest = repository.uniqueFile(dir, "${base}_edited.${exportFormat.lowercase()}")
            val ok = MediaImageEngine.exportBitmap(edited, dest, exportFormat, quality)
            setBusy(null, "Ready")
            if (ok) {
                val reg = repository.registerPhysicalFile(dest, "Media")
                openFileInTab(reg, StudioTab.PHOTOS)
                postSnackbar("Saved edited image: ${reg.name}")
            } else {
                postSnackbar("Image export failed.")
            }
        }
    }

    // --- PDF Tools ---
    fun selectPdfPage(pageIdx: Int) {
        val tab = activeWorkspaceTab() ?: return
        val maxIdx = (_uiState.value.pdfPageCount - 1).coerceAtLeast(0)
        val clamped = pageIdx.coerceIn(0, maxIdx)
        viewModelScope.launch {
            val bmp = PdfAndArchiveEngine.renderPdfPage(tab.filePath, clamped)
            _uiState.update { it.copy(pdfCurrentPage = clamped, pdfPageBitmap = bmp) }
        }
    }

    fun saveAnnotatedPdf(strokes: List<List<Pair<Float, Float>>>, noteText: String) {
        val tab = activeWorkspaceTab() ?: return
        viewModelScope.launch {
            setBusy(0.4f, "Applying PDF annotation & signature...")
            val dir = File(repository.workspaceRoot, "Documents").apply { mkdirs() }
            val dest = repository.uniqueFile(dir, "${tab.title.substringBeforeLast(".")}_signed.pdf")
            val ok = PdfAndArchiveEngine.burnAnnotationToPdf(
                tab.filePath, _uiState.value.pdfCurrentPage, strokes, noteText, dest
            )
            setBusy(null, "Ready")
            if (ok) {
                val reg = repository.registerPhysicalFile(dest, "Documents")
                openFileInTab(reg, StudioTab.PDF)
                postSnackbar("Saved signed PDF: ${reg.name}")
            } else {
                postSnackbar("Failed to annotate PDF.")
            }
        }
    }

    fun mergePdfFiles(paths: List<String>) {
        viewModelScope.launch {
            setBusy(0.4f, "Merging PDFs...")
            val dir = File(repository.workspaceRoot, "Documents").apply { mkdirs() }
            val dest = repository.uniqueFile(dir, "Merged_Document.pdf")
            val ok = PdfAndArchiveEngine.mergePdfs(paths, dest)
            setBusy(null, "Ready")
            if (ok) {
                val reg = repository.registerPhysicalFile(dest, "Documents")
                openFileInTab(reg, StudioTab.PDF)
                postSnackbar("Merged into ${reg.name}")
            } else {
                postSnackbar("Merge failed. Ensure at least 1 valid PDF is selected.")
            }
        }
    }

    fun splitPdfFile(path: String, fromPage: Int, toPage: Int) {
        viewModelScope.launch {
            setBusy(0.4f, "Splitting PDF pages $fromPage-$toPage...")
            val dir = File(repository.workspaceRoot, "Documents").apply { mkdirs() }
            val dest = repository.uniqueFile(dir, "Split_p${fromPage}_${toPage}.pdf")
            val ok = PdfAndArchiveEngine.splitPdf(path, fromPage, toPage, dest)
            setBusy(null, "Ready")
            if (ok) {
                val reg = repository.registerPhysicalFile(dest, "Documents")
                openFileInTab(reg, StudioTab.PDF)
                postSnackbar("Extracted pages into ${reg.name}")
            } else {
                postSnackbar("Split failed. Check page range.")
            }
        }
    }

    fun compressPdfFile(path: String) {
        viewModelScope.launch {
            setBusy(0.5f, "Compressing PDF locally...")
            val dir = File(repository.workspaceRoot, "Documents").apply { mkdirs() }
            val base = File(path).nameWithoutExtension
            val dest = repository.uniqueFile(dir, "${base}_compressed.pdf")
            val ok = PdfAndArchiveEngine.compressPdf(path, dest)
            setBusy(null, "Ready")
            if (ok) {
                val reg = repository.registerPhysicalFile(dest, "Documents")
                openFileInTab(reg, StudioTab.PDF)
                postSnackbar("Compressed PDF saved: ${reg.name}")
            } else {
                postSnackbar("Compression failed.")
            }
        }
    }

    // --- Audio (MP3 & WAV ONLY) ---
    fun toggleAudioPlayPause() {
        val tab = activeWorkspaceTab() ?: return
        val params = _uiState.value.audioEditParams
        if (params.isPlaying) {
            audioEngine.pause()
            _uiState.update { it.copy(audioEditParams = params.copy(isPlaying = false)) }
        } else {
            audioEngine.play(
                path = tab.filePath,
                volume = params.volume,
                onProgress = { pos, dur ->
                    _uiState.update {
                        it.copy(audioEditParams = it.audioEditParams.copy(isPlaying = true, positionMs = pos, durationMs = dur))
                    }
                },
                onCompleted = {
                    _uiState.update {
                        it.copy(audioEditParams = it.audioEditParams.copy(isPlaying = false, positionMs = 0L))
                    }
                },
                onError = { err -> postSnackbar(err) }
            )
        }
    }

    fun stopAudioPlayback() {
        audioEngine.stopPlayback()
        _uiState.update { it.copy(audioEditParams = it.audioEditParams.copy(isPlaying = false, positionMs = 0L)) }
    }

    fun updateAudioParams(transform: (AudioEditParams) -> AudioEditParams) {
        _uiState.update {
            val next = transform(it.audioEditParams)
            audioEngine.setVolume(next.volume)
            it.copy(audioEditParams = next)
        }
    }

    fun startWavRecording() {
        val dir = File(repository.workspaceRoot, "Media").apply { mkdirs() }
        val target = repository.uniqueFile(dir, "Recording_${System.currentTimeMillis() % 10000}.wav")
        _uiState.update { it.copy(audioEditParams = it.audioEditParams.copy(isRecording = true)) }
        audioEngine.startRecordingWav(
            outputFile = target,
            onLiveLevel = { level ->
                val wave = (_uiState.value.audioEditParams.waveformSamples + level).takeLast(64)
                _uiState.update {
                    it.copy(audioEditParams = it.audioEditParams.copy(waveformSamples = wave))
                }
            },
            onError = { err ->
                _uiState.update { it.copy(audioEditParams = it.audioEditParams.copy(isRecording = false)) }
                postSnackbar(err)
            }
        )
        _uiState.update { it.copy(statusMessage = "Recording WAV to ${target.name}...") }
        viewModelScope.launch { pendingRecordedFile = target }
    }

    private var pendingRecordedFile: File? = null

    fun stopWavRecording() {
        viewModelScope.launch {
            audioEngine.stopRecording()
            _uiState.update { it.copy(audioEditParams = it.audioEditParams.copy(isRecording = false)) }
            pendingRecordedFile?.let { file ->
                if (file.exists() && file.length() > 44) {
                    val reg = repository.registerPhysicalFile(file, "Media")
                    openFileInTab(reg, StudioTab.AUDIO)
                    postSnackbar("Saved WAV recording: ${reg.name}")
                }
            }
            pendingRecordedFile = null
        }
    }

    fun exportEditedAudio(cutMiddle: Boolean, targetFormat: String) {
        val tab = activeWorkspaceTab() ?: return
        val params = _uiState.value.audioEditParams
        if (targetFormat !in FormatRegistry.AUDIO_FORMATS) {
            postSnackbar("Only MP3 and WAV formats are supported.")
            return
        }
        viewModelScope.launch {
            setBusy(0.4f, "Processing audio...")
            val dir = File(repository.workspaceRoot, "Media").apply { mkdirs() }
            val base = tab.title.substringBeforeLast(".")
            val wavDest = repository.uniqueFile(dir, "${base}_edited.wav")
            val res = AudioEngine.processWavEdit(
                sourcePath = tab.filePath,
                destFile = wavDest,
                trimStart = params.trimStartFraction,
                trimEnd = params.trimEndFraction,
                cutMiddle = cutMiddle,
                volumeGain = params.volume,
                fadeIn = params.fadeIn,
                fadeOut = params.fadeOut
            )
            setBusy(null, "Ready")
            res.onSuccess { outFile ->
                val reg = repository.registerPhysicalFile(outFile, "Media")
                openFileInTab(reg, StudioTab.AUDIO)
                val note = if (targetFormat == "MP3") {
                    "Saved lossless WAV (${reg.name}). Note: Android encodes PCM to WAV locally without external MP3 patent libs."
                } else {
                    "Exported WAV: ${reg.name}"
                }
                postSnackbar(note)
            }.onFailure { err ->
                postSnackbar(err.localizedMessage ?: "Audio processing failed.")
            }
        }
    }

    fun mergeAudioFiles(paths: List<String>) {
        if (paths.size < 2) {
            postSnackbar("Select at least 2 MP3 or WAV files to merge.")
            return
        }
        viewModelScope.launch {
            setBusy(0.5f, "Merging MP3/WAV tracks...")
            val dir = File(repository.workspaceRoot, "Media").apply { mkdirs() }
            val dest = repository.uniqueFile(dir, "Merged_Audio.wav")
            val res = AudioEngine.mergeAudioFilesToWav(paths, dest)
            setBusy(null, "Ready")
            res.onSuccess { out ->
                val reg = repository.registerPhysicalFile(out, "Media")
                openFileInTab(reg, StudioTab.AUDIO)
                postSnackbar("Merged audio saved: ${reg.name}")
            }.onFailure { err ->
                postSnackbar(err.localizedMessage ?: "Merge failed.")
            }
        }
    }

    // --- Video (MP4, MKV, MOV, MPEG, WEBM ONLY) ---
    fun updateVideoParams(transform: (VideoEditParams) -> VideoEditParams) {
        _uiState.update { it.copy(videoEditParams = transform(it.videoEditParams)) }
    }

    fun exportTrimmedVideo(targetFormat: String) {
        val tab = activeWorkspaceTab() ?: return
        val params = _uiState.value.videoEditParams
        if (targetFormat !in FormatRegistry.VIDEO_FORMATS) {
            postSnackbar("Video export supports MP4, MKV, MOV, MPEG, WEBM.")
            return
        }
        viewModelScope.launch {
            setBusy(0.4f, "Trimming/converting video to $targetFormat...")
            val dir = File(repository.workspaceRoot, "Media").apply { mkdirs() }
            val base = tab.title.substringBeforeLast(".")
            val dest = repository.uniqueFile(dir, "${base}_trimmed.${targetFormat.lowercase()}")
            val startMs = (params.durationMs * params.trimStartFraction).toLong()
            val endMs = (params.durationMs * params.trimEndFraction).toLong()
            val res = VideoEngine.trimOrRemuxVideo(tab.filePath, dest, startMs, endMs)
            setBusy(null, "Ready")
            res.onSuccess { out ->
                val reg = repository.registerPhysicalFile(out, "Media")
                openFileInTab(reg, StudioTab.VIDEO)
                postSnackbar("Video exported: ${reg.name}")
            }.onFailure { err ->
                postSnackbar(err.localizedMessage ?: "Video export compatibility error.")
            }
        }
    }

    // --- Universal Converter ---
    fun enqueueConversion(sourceFile: WorkspaceFile, targetExt: String, preset: String) {
        val job = ConversionJob(
            id = "job_${UUID.randomUUID().toString().take(6)}",
            sourceFileId = sourceFile.id,
            sourceName = sourceFile.name,
            sourceExt = sourceFile.extension,
            targetExt = targetExt,
            presetName = preset,
            progress = 0.1f,
            status = "Running..."
        )
        _uiState.update { it.copy(conversionJobs = listOf(job) + it.conversionJobs) }

        viewModelScope.launch {
            val outDir = File(repository.workspaceRoot, "Converted").apply { mkdirs() }
            val base = sourceFile.name.substringBeforeLast(".")
            val dest = repository.uniqueFile(outDir, "${base}_converted.${targetExt.lowercase()}")
            updateJob(job.id, 0.45f, "Converting...")

            val success: Pair<Boolean, String> = when {
                sourceFile.category == FileCategory.IMAGE -> {
                    val bmp = MediaImageEngine.loadBitmap(sourceFile.path)
                    if (bmp != null) {
                        val q = if (preset.contains("Compact")) 65 else 92
                        MediaImageEngine.exportBitmap(bmp, dest, targetExt, q) to "Converted image"
                    } else false to "Could not decode image"
                }
                sourceFile.category == FileCategory.PDF && targetExt in listOf("PNG", "JPG") -> {
                    val bmp = PdfAndArchiveEngine.renderPdfPage(sourceFile.path, 0)
                    if (bmp != null) MediaImageEngine.exportBitmap(bmp, dest, targetExt, 92) to "Rendered PDF page 1"
                    else false to "PDF render failed"
                }
                sourceFile.category in listOf(FileCategory.DOCUMENT, FileCategory.CODE, FileCategory.SPREADSHEET, FileCategory.PRESENTATION) -> {
                    val text = repository.readTextContent(sourceFile)
                    if (targetExt == "PDF") {
                        PdfAndArchiveEngine.createPdfFromText(base, text, dest) to "Exported to PDF"
                    } else {
                        val convertedText = when (targetExt) {
                            "HTML" -> "<html><body><pre>${text.replace("<", "&lt;")}</pre></body></html>"
                            "JSON" -> JSONObject(mapOf("source" to sourceFile.name, "content" to text)).toString(2)
                            "TSV" -> text.replace(",", "\t")
                            "CSV" -> text.replace("\t", ",")
                            else -> text
                        }
                        dest.writeText(convertedText)
                        true to "Converted text format"
                    }
                }
                sourceFile.category == FileCategory.AUDIO -> {
                    if (targetExt !in FormatRegistry.AUDIO_FORMATS) {
                        false to "Only MP3 and WAV supported"
                    } else {
                        val wavRes = AudioEngine.processWavEdit(sourceFile.path, dest, 0f, 1f)
                        wavRes.isSuccess to (if (wavRes.isSuccess) "Converted audio locally" else "Audio decode failed")
                    }
                }
                sourceFile.category == FileCategory.VIDEO -> {
                    val vRes = VideoEngine.trimOrRemuxVideo(sourceFile.path, dest, 0L, 0L)
                    vRes.isSuccess to (vRes.exceptionOrNull()?.localizedMessage ?: "Converted video")
                }
                else -> {
                    if (targetExt == "ZIP") {
                        PdfAndArchiveEngine.createZip(listOf(sourceFile.path), dest) to "Archived to ZIP"
                    } else false to "Unsupported conversion path"
                }
            }

            if (success.first) {
                val reg = repository.registerPhysicalFile(dest, "Converted")
                updateJob(job.id, 1f, "Done: ${reg.name}", reg.path)
                postSnackbar("Converted -> ${reg.name}")
            } else {
                updateJob(job.id, 0f, "Error: ${success.second}", null)
                postSnackbar(success.second)
            }
        }
    }

    private fun updateJob(id: String, progress: Float, status: String, outPath: String? = null) {
        _uiState.update { state ->
            state.copy(
                conversionJobs = state.conversionJobs.map {
                    if (it.id == id) it.copy(progress = progress, status = status, outputPath = outPath) else it
                }
            )
        }
    }

    // --- Projects, Files & Settings ---
    fun toggleFavorite(file: WorkspaceFile) {
        viewModelScope.launch { repository.toggleFavorite(file) }
    }

    fun deleteFile(file: WorkspaceFile) {
        viewModelScope.launch {
            _uiState.value.openTabs.firstOrNull { it.fileId == file.id }?.let {
                repository.closeTab(it.tabId)
            }
            repository.deleteFile(file)
            postSnackbar("Deleted ${file.name}")
        }
    }

    fun renameFile(file: WorkspaceFile, newName: String) {
        viewModelScope.launch {
            val updated = repository.renameFile(file, newName)
            if (updated != null) {
                _uiState.value.openTabs.firstOrNull { it.fileId == file.id }?.let { tab ->
                    repository.upsertTab(tab.copy(title = updated.name, filePath = updated.path, extension = updated.extension))
                }
                postSnackbar("Renamed to ${updated.name}")
            } else {
                postSnackbar("Rename failed.")
            }
        }
    }

    fun createProject(name: String, desc: String, templateType: String) {
        viewModelScope.launch {
            val proj = repository.createProject(name, desc, templateType)
            repository.createTextFile(
                name = "${proj.folderName}_Notes.md",
                folder = proj.folderName,
                projectId = proj.id,
                content = "# ${proj.name}\n\n${proj.description}\n"
            )
            postSnackbar("Created project: ${proj.name}")
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            postSnackbar("Project removed")
        }
    }

    fun sendAiPrompt(prompt: String) {
        if (prompt.isBlank()) return
        val tab = activeWorkspaceTab()
        val file = _uiState.value.files.firstOrNull { it.id == tab?.fileId }
        val content = tab?.let { _uiState.value.tabTextContents[it.tabId] } ?: ""

        val userMsg = AiChatMessage("u_${System.currentTimeMillis()}", true, prompt)
        val reply = OfflineAiEngine.generateResponse(prompt, tab, content, file)
        val aiMsg = AiChatMessage("a_${System.currentTimeMillis() + 1}", false, reply)

        _uiState.update { state ->
            state.copy(aiMessages = state.aiMessages + userMsg + aiMsg)
        }
    }

    // Settings updates
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { settingsStore.updateTheme(mode) }
    fun setAutosave(enabled: Boolean) = viewModelScope.launch { settingsStore.setAutosave(enabled) }
    fun setLocalAi(enabled: Boolean) = viewModelScope.launch { settingsStore.setLocalAi(enabled) }
    fun setPerformanceMode(mode: String) = viewModelScope.launch { settingsStore.setPerformanceMode(mode) }
    fun setDefaultFolder(folder: String) = viewModelScope.launch { settingsStore.setDefaultFolder(folder) }

    fun updateSidebarCustomization(order: List<String>, pinned: List<String>, hidden: List<String>) {
        viewModelScope.launch { settingsStore.updateSidebarCustomization(order, pinned, hidden) }
    }

    fun toggleFavoriteTool(toolId: String) {
        val current = _uiState.value.settings.favoriteTools.toMutableList()
        if (toolId in current) current.remove(toolId) else current.add(toolId)
        viewModelScope.launch { settingsStore.updateFavoriteTools(current) }
    }

    fun addShortcut(label: String, tab: StudioTab) {
        val sc = CustomShortcut("sc_${System.currentTimeMillis() % 10000}", label, tab.id)
        val next = _uiState.value.settings.shortcuts + sc
        viewModelScope.launch { settingsStore.updateShortcuts(next) }
    }

    fun removeShortcut(id: String) {
        val next = _uiState.value.settings.shortcuts.filterNot { it.id == id }
        viewModelScope.launch { settingsStore.updateShortcuts(next) }
    }

    fun clearCache() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) { repository.clearTempCache() }
            refreshStorageSize()
            postSnackbar("Cleared ${ToolsEngine.formatFileSize(freed)} temp cache")
        }
    }

    fun exportSettingsJson(): String = settingsStore.exportSettingsJson(_uiState.value.settings)

    fun importSettingsJson(json: String) {
        viewModelScope.launch {
            val ok = settingsStore.importSettingsJson(json)
            postSnackbar(if (ok) "Settings imported successfully" else "Invalid settings JSON")
        }
    }

    fun activeWorkspaceTab(): WorkspaceTab? {
        val id = _uiState.value.activeWorkspaceTabId ?: return null
        return _uiState.value.openTabs.firstOrNull { it.tabId == id }
    }

    fun activeWorkspaceFile(): WorkspaceFile? {
        val tab = activeWorkspaceTab() ?: return null
        return _uiState.value.files.firstOrNull { it.id == tab.fileId }
    }

    private fun refreshStorageSize() {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) { repository.calculateLocalStorageBytes() }
            _uiState.update { it.copy(localStorageBytes = bytes) }
        }
    }

    private fun setBusy(progress: Float?, message: String) {
        _uiState.update { it.copy(processingProgress = progress, statusMessage = message) }
    }
}
