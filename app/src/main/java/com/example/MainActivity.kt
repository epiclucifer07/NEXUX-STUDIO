package com.example

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.engine.MediaImageEngine
import com.example.engine.PdfAndArchiveEngine
import com.example.model.FileCategory
import com.example.model.StudioTab
import com.example.model.WorkspaceTab
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.NexusStudioTheme
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: StudioViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            NexusStudioTheme(themeMode = uiState.settings.themeMode) {
                NexusStudioRoot(viewModel = viewModel, uiState = uiState)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexusStudioRoot(
    viewModel: StudioViewModel,
    uiState: StudioUiState
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    LaunchedEffect(uiState.snackbarEvent) {
        uiState.snackbarEvent?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Universal SAF Open File launcher
    val universalOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.handleUniversalImport(it) }
    }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.handleUniversalImport(it) }
    }

    // Native Device Save / Export location picker
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        if (uri != null) {
            viewModel.handleExternalExportToUri(uri)
        } else {
            viewModel.clearPendingExport()
        }
    }

    LaunchedEffect(uiState.pendingExternalExportPath, uiState.pendingExternalExportName) {
        val name = uiState.pendingExternalExportName
        if (uiState.pendingExternalExportPath != null && name != null) {
            createDocumentLauncher.launch(name)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 800.dp

        // Ensure drawer never lingers open when transitioning widths or navigating
        LaunchedEffect(isWideScreen) {
            if (isWideScreen && drawerState.isOpen) {
                drawerState.close()
            }
        }

        // Back button closes mobile sidebar drawer first, then navigates back to Home
        BackHandler(enabled = !isWideScreen && drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }
        BackHandler(enabled = (isWideScreen || !drawerState.isOpen) && uiState.activeNavigationTab != StudioTab.HOME) {
            viewModel.selectNavigationTab(StudioTab.HOME)
        }

        val mainContent: @Composable () -> Unit = {
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Column {
                        StudioTopBar(
                            uiState = uiState,
                            isWideScreen = isWideScreen,
                            onToggleSidebar = {
                                if (isWideScreen) {
                                    viewModel.toggleSidebarVisible()
                                } else {
                                    scope.launch {
                                        if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                    }
                                }
                            },
                            onOpenSearch = { viewModel.openSearchDialog(true) },
                            onUniversalOpenFile = { universalOpenLauncher.launch(arrayOf("*/*")) },
                            onQuickCreate = { viewModel.openQuickCreateDialog(true) },
                            onSaveClick = { viewModel.saveActiveTab() },
                            onExportClick = { viewModel.openSaveExportDialog(true) },
                            onToggleAi = { viewModel.selectNavigationTab(StudioTab.NEXUS_AI) },
                            onToggleSimpleMode = { viewModel.toggleSimpleMode() },
                            onToggleDarkMode = { viewModel.toggleDarkMode() },
                            onToggleInspector = { viewModel.toggleInspector() }
                        )
                        WorkspaceTabStrip(
                            tabs = uiState.openTabs,
                            activeTabId = uiState.activeWorkspaceTabId,
                            isSplitScreen = uiState.isSplitScreen,
                            onSelectTab = { viewModel.selectWorkspaceTab(it) },
                            onCloseTab = { viewModel.closeWorkspaceTab(it) },
                            onPinTab = { viewModel.togglePinWorkspaceTab(it) },
                            onMoveTab = { tab, delta -> viewModel.moveWorkspaceTab(tab, delta) },
                            onCloseOthers = { viewModel.closeOtherWorkspaceTabs(it) },
                            onToggleSplit = { viewModel.toggleSplitScreen() },
                            onSaveTab = { viewModel.saveActiveTab() }
                        )
                    }
                },
                bottomBar = {
                    Column {
                        StudioBottomStatusBar(
                            uiState = uiState,
                            applyNavInsets = isWideScreen,
                            onZoomChange = { viewModel.updateActiveTabZoom(it) }
                        )
                        if (!isWideScreen) {
                            MobileBottomNavigation(
                                activeTab = uiState.activeNavigationTab,
                                onSelectTab = { viewModel.selectNavigationTab(it) },
                                onOpenAllTabs = { viewModel.setShowAllTabsSheet(true) }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        AnimatedVisibility(visible = uiState.isSidebarVisible) {
                            Row(modifier = Modifier.fillMaxHeight()) {
                                StudioSidebarContent(
                                    uiState = uiState,
                                    onSelectTab = { viewModel.selectNavigationTab(it) },
                                    onCustomizeSidebar = { viewModel.openSidebarCustomizer(true) },
                                    onOpenShortcut = { sc ->
                                        StudioTab.entries.firstOrNull { it.id == sc.targetTabId }?.let {
                                            viewModel.selectNavigationTab(it)
                                        }
                                    },
                                    onToggleDarkMode = { viewModel.toggleDarkMode() },
                                    onCloseSidebar = { viewModel.toggleSidebarVisible() },
                                    modifier = Modifier.width(236.dp).fillMaxHeight()
                                )
                                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }

                    // Primary Main Area (+ optional Split Screen pane)
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (uiState.isSplitScreen && uiState.openTabs.size >= 2) {
                            val secondary = uiState.openTabs.firstOrNull { it.tabId == uiState.secondarySplitTabId }
                                ?: uiState.openTabs.firstOrNull { it.tabId != uiState.activeWorkspaceTabId }
                            if (isWideScreen) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        ActiveTabContent(
                                            viewModel = viewModel,
                                            uiState = uiState,
                                            onOpenUniversal = { universalOpenLauncher.launch(arrayOf("*/*")) },
                                            onPickImage = {
                                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            onPickVideo = {
                                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                            },
                                            onPickAnyMedia = {
                                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                            }
                                        )
                                    }
                                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    secondary?.let { sec ->
                                        SplitSecondaryPane(
                                            tab = sec,
                                            allTabs = uiState.openTabs,
                                            contentText = uiState.tabTextContents[sec.tabId],
                                            onSelectSecondary = { viewModel.setSecondarySplitTab(it.tabId) },
                                            onSwapPrimary = { viewModel.selectWorkspaceTab(sec) },
                                            modifier = Modifier.weight(0.85f).fillMaxHeight()
                                        )
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        ActiveTabContent(
                                            viewModel = viewModel,
                                            uiState = uiState,
                                            onOpenUniversal = { universalOpenLauncher.launch(arrayOf("*/*")) },
                                            onPickImage = {
                                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            onPickVideo = {
                                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                            },
                                            onPickAnyMedia = {
                                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                            }
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    secondary?.let { sec ->
                                        SplitSecondaryPane(
                                            tab = sec,
                                            allTabs = uiState.openTabs,
                                            contentText = uiState.tabTextContents[sec.tabId],
                                            onSelectSecondary = { viewModel.setSecondarySplitTab(it.tabId) },
                                            onSwapPrimary = { viewModel.selectWorkspaceTab(sec) },
                                            modifier = Modifier.weight(0.6f).fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        } else {
                            ActiveTabContent(
                                viewModel = viewModel,
                                uiState = uiState,
                                onOpenUniversal = { universalOpenLauncher.launch(arrayOf("*/*")) },
                                onPickImage = {
                                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                onPickVideo = {
                                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                },
                                onPickAnyMedia = {
                                    photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                }
                            )
                        }
                    }

                    // Right Contextual Inspector Panel (Wide Screen Side Pane)
                    if (isWideScreen) {
                        AnimatedVisibility(visible = uiState.isInspectorOpen) {
                            Row(modifier = Modifier.fillMaxHeight()) {
                                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                RightInspectorPanel(
                                    uiState = uiState,
                                    onExportClick = { viewModel.openSaveExportDialog(true) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onAskAiAnalyze = {
                                        viewModel.selectNavigationTab(StudioTab.NEXUS_AI)
                                        viewModel.sendAiPrompt("Analyze active file")
                                    },
                                    onClose = { viewModel.toggleInspector() },
                                    modifier = Modifier.width(270.dp).fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isWideScreen) {
            mainContent()
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = true,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.width(288.dp)) {
                        StudioSidebarContent(
                            uiState = uiState,
                            onSelectTab = { tab ->
                                viewModel.selectNavigationTab(tab)
                                scope.launch { drawerState.close() }
                            },
                            onCustomizeSidebar = {
                                scope.launch { drawerState.close() }
                                viewModel.openSidebarCustomizer(true)
                            },
                            onOpenShortcut = { sc ->
                                StudioTab.entries.firstOrNull { it.id == sc.targetTabId }?.let {
                                    viewModel.selectNavigationTab(it)
                                }
                                scope.launch { drawerState.close() }
                            },
                            onToggleDarkMode = { viewModel.toggleDarkMode() },
                            onCloseSidebar = { scope.launch { drawerState.close() } },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                },
                content = mainContent
            )

            // Mobile Inspector as a clean Bottom Sheet instead of squeezing the screen
            if (uiState.isInspectorOpen) {
                ModalBottomSheet(onDismissRequest = { viewModel.toggleInspector() }) {
                    RightInspectorPanel(
                        uiState = uiState,
                        onExportClick = {
                            viewModel.toggleInspector()
                            viewModel.openSaveExportDialog(true)
                        },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onAskAiAnalyze = {
                            viewModel.toggleInspector()
                            viewModel.selectNavigationTab(StudioTab.NEXUS_AI)
                            viewModel.sendAiPrompt("Analyze active file")
                        },
                        onClose = { viewModel.toggleInspector() },
                        modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)
                    )
                }
            }
        }
    }

    // Mobile All-Tabs Switcher Sheet
    if (uiState.showAllTabsSheet) {
        AllTabsBottomSheet(
            uiState = uiState,
            onDismiss = { viewModel.setShowAllTabsSheet(false) },
            onSelectTab = { viewModel.selectNavigationTab(it) },
            onCustomizeSidebar = { viewModel.openSidebarCustomizer(true) }
        )
    }

    // Dialogs
    if (uiState.showQuickCreateDialog) {
        QuickCreateDialog(
            onDismiss = { viewModel.openQuickCreateDialog(false) },
            onCreateFile = { name, ext, folder -> viewModel.createNewFile(name, ext, folder) }
        )
    }

    if (uiState.showSaveExportDialog) {
        UniversalSaveExportDialog(
            uiState = uiState,
            onDismiss = { viewModel.openSaveExportDialog(false) },
            onSaveCurrent = { viewModel.saveActiveTab() },
            onSaveAsLocal = { name, ext, folder -> viewModel.saveAsNewFile(name, ext, folder) },
            onExportToDeviceFolder = { path, name -> viewModel.requestExternalExport(path, name) }
        )
    }

    if (uiState.showSearchDialog) {
        GlobalSearchDialog(
            uiState = uiState,
            onDismiss = { viewModel.openSearchDialog(false) },
            onQueryChange = { viewModel.updateSearchQuery(it) },
            onSelectTab = { viewModel.selectNavigationTab(it) },
            onOpenFile = { viewModel.openFileInTab(it) },
            onOpenTool = { viewModel.openTool(it) }
        )
    }

    if (uiState.showSidebarCustomizer) {
        SidebarCustomizerDialog(
            settings = uiState.settings,
            onDismiss = { viewModel.openSidebarCustomizer(false) },
            onSave = { order, pinned, hidden -> viewModel.updateSidebarCustomization(order, pinned, hidden) }
        )
    }
}

@Composable
private fun ActiveTabContent(
    viewModel: StudioViewModel,
    uiState: StudioUiState,
    onOpenUniversal: () -> Unit,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    onPickAnyMedia: () -> Unit
) {
    val scope = rememberCoroutineScope()

    when (uiState.activeNavigationTab) {
        StudioTab.HOME -> HomeDashboardScreen(
            uiState = uiState,
            onUniversalOpen = onOpenUniversal,
            onQuickCreate = { viewModel.openQuickCreateDialog(true) },
            onOpenFile = { viewModel.openFileInTab(it) },
            onSelectTab = { viewModel.selectNavigationTab(it) },
            onOpenTool = { viewModel.openTool(it) },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onOpenSearch = { viewModel.openSearchDialog(true) }
        )

        StudioTab.FILES -> FilesManagerScreen(
            uiState = uiState,
            onUniversalOpen = onOpenUniversal,
            onPickPhotoMedia = onPickAnyMedia,
            onOpenFile = { viewModel.openFileInTab(it) },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onDeleteFile = { viewModel.deleteFile(it) },
            onRenameFile = { file, next -> viewModel.renameFile(file, next) },
            onCreateFolderAndFile = { folder, name -> viewModel.createNewFile(name, "MD", folder) }
        )

        StudioTab.DOCUMENTS -> DocumentsWorkspaceScreen(
            uiState = uiState,
            onOpenFile = { viewModel.openFileInTab(it, StudioTab.DOCUMENTS) },
            onCreateDoc = { name, ext -> viewModel.createNewFile(name, ext, "Documents") },
            onUpdateContent = { viewModel.updateActiveTextContent(it) },
            onSave = { viewModel.saveActiveTab() },
            onExport = { viewModel.openSaveExportDialog(true) }
        )

        StudioTab.SHEETS -> SheetsWorkspaceScreen(
            uiState = uiState,
            onOpenFile = { viewModel.openFileInTab(it, StudioTab.SHEETS) },
            onCreateSheet = { name -> viewModel.createNewFile(name, "CSV", "Workspace") },
            onUpdateContent = { viewModel.updateActiveTextContent(it) },
            onSave = { viewModel.saveActiveTab() },
            onExport = { viewModel.openSaveExportDialog(true) }
        )

        StudioTab.SLIDES -> SlidesWorkspaceScreen(
            uiState = uiState,
            onOpenFile = { viewModel.openFileInTab(it, StudioTab.SLIDES) },
            onCreateDeck = { name -> viewModel.createNewFile(name, "PPTX", "Workspace") },
            onUpdateContent = { viewModel.updateActiveTextContent(it) },
            onSave = { viewModel.saveActiveTab() },
            onExport = { viewModel.openSaveExportDialog(true) }
        )

        StudioTab.PDF -> PdfWorkspaceScreen(
            uiState = uiState,
            onOpenFile = { viewModel.openFileInTab(it, StudioTab.PDF) },
            onSelectPage = { viewModel.selectPdfPage(it) },
            onSaveAnnotatedPdf = { strokes, note -> viewModel.saveAnnotatedPdf(strokes, note) },
            onMergePdfs = { viewModel.mergePdfFiles(it) },
            onSplitPdf = { path, from, to -> viewModel.splitPdfFile(path, from, to) },
            onCompressPdf = { viewModel.compressPdfFile(it) },
            onCreateBlankPdf = { name -> viewModel.createNewFile(name, "PDF", "Documents") }
        )

        StudioTab.PHOTOS -> PhotosWorkspaceScreen(
            uiState = uiState,
            onPickPhoto = onPickImage,
            onOpenFile = { viewModel.openFileInTab(it, StudioTab.PHOTOS) },
            onUpdatePhotoParams = { viewModel.updatePhotoParams(it) },
            onSaveEditedPhoto = { fmt, q -> viewModel.applyAndSavePhotoEdits(fmt, q) },
            onBatchCompressImages = {
                uiState.files.filter { it.category == FileCategory.IMAGE }.forEach { img ->
                    viewModel.enqueueConversion(img, "WEBP", "Compact Size")
                }
                viewModel.selectNavigationTab(StudioTab.CONVERT)
            }
        )

        StudioTab.VIDEO -> VideoWorkspaceScreen(
            uiState = uiState,
            onPickVideo = onPickVideo,
            onOpenFile = { viewModel.openFileInTab(it, StudioTab.VIDEO) },
            onUpdateVideoParams = { viewModel.updateVideoParams(it) },
            onExportVideo = { fmt -> viewModel.exportTrimmedVideo(fmt) }
        )

        StudioTab.AUDIO -> AudioWorkspaceScreen(
            uiState = uiState,
            onOpenFile = { viewModel.openFileInTab(it, StudioTab.AUDIO) },
            onPlayPause = { viewModel.toggleAudioPlayPause() },
            onStop = { viewModel.stopAudioPlayback() },
            onUpdateAudioParams = { viewModel.updateAudioParams(it) },
            onStartRecord = { viewModel.startWavRecording() },
            onStopRecord = { viewModel.stopWavRecording() },
            onExportAudio = { cutMiddle, fmt -> viewModel.exportEditedAudio(cutMiddle, fmt) },
            onMergeAudio = { paths -> viewModel.mergeAudioFiles(paths) },
            onPermissionDenied = { viewModel.postSnackbar("Microphone permission needed to record WAV audio.") }
        )

        StudioTab.CODE -> CodeWorkspaceScreen(
            uiState = uiState,
            onOpenFile = { viewModel.openFileInTab(it, StudioTab.CODE) },
            onCreateCodeFile = { name, ext -> viewModel.createNewFile(name, ext, "Code") },
            onUpdateContent = { viewModel.updateActiveTextContent(it) },
            onSave = { viewModel.saveActiveTab() }
        )

        StudioTab.CONVERT -> ConvertWorkspaceScreen(
            uiState = uiState,
            onEnqueueConversion = { src, target, preset -> viewModel.enqueueConversion(src, target, preset) },
            onBatchConvertImages = {
                val imgs = uiState.files.filter { it.category == FileCategory.IMAGE }
                if (imgs.isEmpty()) viewModel.postSnackbar("No images found in workspace.")
                else imgs.forEach { viewModel.enqueueConversion(it, "WEBP", "Compact Size") }
            },
            onOpenOutputPath = { path ->
                uiState.files.firstOrNull { it.path == path }?.let { viewModel.openFileInTab(it) }
            }
        )

        StudioTab.TOOLS -> ToolsWorkspaceScreen(
            uiState = uiState,
            onOpenTool = { viewModel.openTool(it) },
            onSelectTab = { viewModel.selectNavigationTab(it) },
            onToggleFavoriteTool = { viewModel.toggleFavoriteTool(it) },
            onOpenFile = { viewModel.openFileInTab(it) },
            onBatchRename = { files, prefix ->
                files.forEach { f -> viewModel.renameFile(f, "$prefix${f.name}") }
            },
            onCompressPdf = { viewModel.compressPdfFile(it) },
            onMergePdfs = { viewModel.mergePdfFiles(it) },
            onSplitPdf = { path, from, to -> viewModel.splitPdfFile(path, from, to) },
            onCreateZip = { paths ->
                scope.launch {
                    val dir = File(viewModel.repository.workspaceRoot, "Archives").apply { mkdirs() }
                    val dest = viewModel.repository.uniqueFile(dir, "Workspace_Bundle.zip")
                    if (PdfAndArchiveEngine.createZip(paths, dest)) {
                        val reg = viewModel.repository.registerPhysicalFile(dest, "Archives")
                        viewModel.postSnackbar("Created ZIP: ${reg.name}")
                    }
                }
            },
            onExtractZip = { zipPath ->
                scope.launch {
                    val outDir = File(viewModel.repository.workspaceRoot, "Extracted").apply { mkdirs() }
                    val list = PdfAndArchiveEngine.extractZip(zipPath, outDir)
                    list.forEach { f -> viewModel.repository.registerPhysicalFile(f, "Extracted") }
                    viewModel.postSnackbar("Extracted ${list.size} file(s) to Extracted/")
                }
            },
            onSaveQrImage = { bmp: Bitmap, fileName: String ->
                scope.launch {
                    val dir = File(viewModel.repository.workspaceRoot, "Media").apply { mkdirs() }
                    val dest = viewModel.repository.uniqueFile(dir, fileName)
                    if (MediaImageEngine.exportBitmap(bmp, dest, "PNG")) {
                        val reg = viewModel.repository.registerPhysicalFile(dest, "Media")
                        viewModel.openFileInTab(reg, StudioTab.PHOTOS)
                        viewModel.postSnackbar("Saved QR code: ${reg.name}")
                    }
                }
            }
        )

        StudioTab.PROJECTS -> ProjectsWorkspaceScreen(
            uiState = uiState,
            onCreateProject = { n, d, t -> viewModel.createProject(n, d, t) },
            onDeleteProject = { viewModel.deleteProject(it) },
            onOpenFile = { viewModel.openFileInTab(it) }
        )

        StudioTab.TEMPLATES -> TemplatesWorkspaceScreen(
            onUseTemplate = { viewModel.createFromTemplate(it) }
        )

        StudioTab.NEXUS_AI -> NexusAiWorkspaceScreen(
            uiState = uiState,
            onSendPrompt = { viewModel.sendAiPrompt(it) }
        )

        StudioTab.SETTINGS -> SettingsWorkspaceScreen(
            uiState = uiState,
            onSetTheme = { viewModel.setThemeMode(it) },
            onToggleSimpleMode = { viewModel.toggleSimpleMode() },
            onSetAutosave = { viewModel.setAutosave(it) },
            onSetLocalAi = { viewModel.setLocalAi(it) },
            onSetPerformance = { viewModel.setPerformanceMode(it) },
            onSetDefaultFolder = { viewModel.setDefaultFolder(it) },
            onClearCache = { viewModel.clearCache() },
            onOpenSidebarCustomizer = { viewModel.openSidebarCustomizer(true) },
            onAddShortcut = { label, tab -> viewModel.addShortcut(label, tab) },
            onRemoveShortcut = { viewModel.removeShortcut(it) },
                            onExportSettings = { viewModel.exportSettingsJson() },
            onImportSettings = { viewModel.importSettingsJson(it) }
        )
    }
}

@Composable
private fun SplitSecondaryPane(
    tab: WorkspaceTab,
    allTabs: List<WorkspaceTab>,
    contentText: String?,
    onSelectSecondary: (WorkspaceTab) -> Unit,
    onSwapPrimary: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pickExpanded by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    TextButton(onClick = { pickExpanded = true }) {
                        Text("Split: ${tab.title} ▾")
                    }
                    DropdownMenu(expanded = pickExpanded, onDismissRequest = { pickExpanded = false }) {
                        allTabs.forEach { candidate ->
                            DropdownMenuItem(
                                text = { Text(candidate.title) },
                                onClick = { pickExpanded = false; onSelectSecondary(candidate) }
                            )
                        }
                    }
                }
                TextButton(onClick = onSwapPrimary) { Text("Focus") }
            }
            HorizontalDivider()
            if (contentText != null) {
                Text(
                    contentText.take(2000),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Text(
                    "Secondary Reference: ${tab.title} (${tab.extension})\nTap 'Focus' to switch into its dedicated editor.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
