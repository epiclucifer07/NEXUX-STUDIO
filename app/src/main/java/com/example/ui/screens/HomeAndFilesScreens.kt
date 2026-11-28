package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.ToolsEngine
import com.example.model.*
import com.example.ui.theme.LocalIsDarkStudioTheme
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioIndigo
import com.example.viewmodel.StudioUiState

@Composable
fun HomeDashboardScreen(
    uiState: StudioUiState,
    onUniversalOpen: () -> Unit,
    onQuickCreate: () -> Unit,
    onOpenFile: (WorkspaceFile) -> Unit,
    onSelectTab: (StudioTab) -> Unit,
    onOpenTool: (String) -> Unit,
    onToggleFavorite: (WorkspaceFile) -> Unit,
    onOpenSearch: () -> Unit
) {
    val favorites = remember(uiState.files) { uiState.files.filter { it.isFavorite } }
    val recentFiles = remember(uiState.files) { uiState.files.take(6) }
    val folders = remember(uiState.files) { uiState.files.map { it.folder }.distinct() }
    val isSimple = uiState.settings.isSimpleMode

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_studio_hero),
                    contentDescription = "NEXUS Studio workspace banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xEC2C1E16),
                                    Color(0xC24E342E),
                                    Color(0x706D4C3D)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Surface(
                            color = Color(0x3DF5E6D3),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "PURE OFFLINE • MADE BY epic_lucifer45",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFDF6EC),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "NEXUS Studio",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFFFFBF5),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Open any file, edit easily, and keep everything 100% offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFEAD6C3)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onUniversalOpen,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("home_open_file_button")
                        ) {
                            Icon(Icons.Rounded.FileOpen, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open File")
                        }
                        FilledTonalButton(
                            onClick = onQuickCreate,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("home_quick_create_button")
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Quick Create")
                        }
                    }
                }
            }
        }

        // Quick Search & Quick Access Folders
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedCard(
                    onClick = onOpenSearch,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text("Search files, tools, or templates...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Quick Start Workspaces (Guided Beginner Cards)
        item {
            Text("Start Creating", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            val quickSpaces = listOf(
                StudioTab.DOCUMENTS, StudioTab.SHEETS, StudioTab.SLIDES,
                StudioTab.PDF, StudioTab.PHOTOS, StudioTab.VIDEO,
                StudioTab.AUDIO, StudioTab.CODE, StudioTab.CONVERT
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(quickSpaces, key = { it.id }) { tab ->
                    ElevatedCard(
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.width(142.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                tab.activeIcon,
                                contentDescription = tab.title,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(tab.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                tab.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Favorite Files
        if (favorites.isNotEmpty()) {
            item {
                Text("Favorite Files", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(favorites, key = { it.id }) { file ->
                        FileMiniCard(file = file, onClick = { onOpenFile(file) }, onToggleFav = { onToggleFavorite(file) })
                    }
                }
            }
        }

        // Recent Files
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Files", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { onSelectTab(StudioTab.FILES) }) {
                    Text("Browse All")
                }
            }
        }
        items(recentFiles, key = { it.id }) { file ->
            FileRowCard(
                file = file,
                onOpen = { onOpenFile(file) },
                onToggleFavorite = { onToggleFavorite(file) }
            )
        }

        // Quick Access Folders
        item {
            Text("Quick Access Folders", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                folders.forEach { folder ->
                    AssistChip(
                        onClick = { onSelectTab(StudioTab.FILES) },
                        label = { Text(folder) },
                        leadingIcon = { Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }

        // Recent Projects & Recently Used Tools
        if (uiState.projects.isNotEmpty()) {
            item {
                Text("Recent Projects", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(uiState.projects, key = { it.id }) { proj ->
                        Card(
                            onClick = { onSelectTab(StudioTab.PROJECTS) },
                            modifier = Modifier.width(220.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Workspaces, null, tint = StudioIndigo, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(proj.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    proj.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!isSimple || uiState.recentTools.isNotEmpty()) {
            item {
                Text("Recently Used Tools", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                val toolIds = uiState.recentTools.ifEmpty { uiState.settings.favoriteTools }
                val tools = toolIds.mapNotNull { id -> StudioCatalog.TOOLS.firstOrNull { it.id == id } }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tools.forEach { tool ->
                        SuggestionChip(
                            onClick = {
                                onSelectTab(StudioTab.TOOLS)
                                onOpenTool(tool.id)
                            },
                            label = { Text(tool.title) },
                            icon = { Icon(tool.icon, null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FilesManagerScreen(
    uiState: StudioUiState,
    onUniversalOpen: () -> Unit,
    onPickPhotoMedia: () -> Unit,
    onOpenFile: (WorkspaceFile) -> Unit,
    onToggleFavorite: (WorkspaceFile) -> Unit,
    onDeleteFile: (WorkspaceFile) -> Unit,
    onRenameFile: (WorkspaceFile, String) -> Unit,
    onCreateFolderAndFile: (folder: String, name: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedFolder by remember { mutableStateOf("All") }
    var sortMode by remember { mutableStateOf(FileSortMode.MODIFIED_DESC) }
    var isGridView by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<WorkspaceFile?>(null) }

    val folders = remember(uiState.files) { listOf("All") + uiState.files.map { it.folder }.distinct().sorted() }
    val filters = listOf("All", "Favorites", "Documents", "Media", "Code", "Other")

    val filteredFiles = remember(uiState.files, searchQuery, selectedFilter, selectedFolder, sortMode) {
        uiState.files
            .filter { file ->
                val matchesSearch = searchQuery.isBlank() ||
                    file.name.contains(searchQuery, true) ||
                    file.extension.contains(searchQuery, true)
                val matchesFolder = selectedFolder == "All" || file.folder == selectedFolder
                val matchesFilter = when (selectedFilter) {
                    "Favorites" -> file.isFavorite
                    "Documents" -> file.category in listOf(FileCategory.DOCUMENT, FileCategory.PDF, FileCategory.SPREADSHEET, FileCategory.PRESENTATION)
                    "Media" -> file.category in listOf(FileCategory.IMAGE, FileCategory.AUDIO, FileCategory.VIDEO)
                    "Code" -> file.category == FileCategory.CODE
                    "Other" -> file.category in listOf(FileCategory.ARCHIVE, FileCategory.MODEL_3D, FileCategory.FONT, FileCategory.EBOOK, FileCategory.OTHER)
                    else -> true
                }
                matchesSearch && matchesFolder && matchesFilter
            }
            .let { list ->
                when (sortMode) {
                    FileSortMode.MODIFIED_DESC -> list.sortedByDescending { it.modifiedAt }
                    FileSortMode.NAME_ASC -> list.sortedBy { it.name.lowercase() }
                    FileSortMode.SIZE_DESC -> list.sortedByDescending { it.sizeBytes }
                    FileSortMode.TYPE_ASC -> list.sortedBy { it.extension }
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Header actions (mobile-friendly stacked layout)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Files", style = MaterialTheme.typography.headlineSmall)
                    Text("${filteredFiles.size} local files", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { isGridView = !isGridView }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(if (isGridView) Icons.Rounded.ViewList else Icons.Rounded.GridView, "Toggle grid or list")
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(onClick = onUniversalOpen, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.FileOpen, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Any File")
                }
                OutlinedButton(onClick = onPickPhotoMedia, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Photos/Video")
                }
                OutlinedButton(onClick = { showNewFolderDialog = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.CreateNewFolder, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Folder")
                }
            }
        }

        // Search + Sort
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter files by name or extension...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            var sortExpanded by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { sortExpanded = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Sort, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sort")
                }
                DropdownMenu(expanded = sortExpanded, onDismissRequest = { sortExpanded = false }) {
                    FileSortMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(mode.label) },
                            onClick = { sortMode = mode; sortExpanded = false }
                        )
                    }
                }
            }
        }

        // Filter & Folder chips
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            filters.forEach { f ->
                FilterChip(selected = selectedFilter == f, onClick = { selectedFilter = f }, label = { Text(f) })
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            folders.forEach { folder ->
                AssistChip(
                    onClick = { selectedFolder = folder },
                    label = { Text(folder) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Folder, null,
                            tint = if (selectedFolder == folder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }

        if (filteredFiles.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("No files match your filter", style = MaterialTheme.typography.titleMedium)
                    Text("Tap Import or Quick Create to add files locally.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else if (isGridView) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filteredFiles.chunked(2)) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { file ->
                            Box(modifier = Modifier.weight(1f)) {
                                FileMiniCard(file = file, onClick = { onOpenFile(file) }, onToggleFav = { onToggleFavorite(file) }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredFiles, key = { it.id }) { file ->
                    FileRowCard(
                        file = file,
                        onOpen = { onOpenFile(file) },
                        onToggleFavorite = { onToggleFavorite(file) },
                        onRename = { renameTarget = file },
                        onDelete = { onDeleteFile(file) }
                    )
                }
            }
        }
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("Notes") }
        var starterFile by remember { mutableStateOf("Readme.md") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create Workspace Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = folderName, onValueChange = { folderName = it }, label = { Text("Folder Name") })
                    OutlinedTextField(value = starterFile, onValueChange = { starterFile = it }, label = { Text("Starter File") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateFolderAndFile(folderName.ifBlank { "Folder" }, starterFile.ifBlank { "Notes.md" })
                    showNewFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") } }
        )
    }

    renameTarget?.let { target ->
        var nextName by remember(target) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename File") },
            text = { OutlinedTextField(value = nextName, onValueChange = { nextName = it }, label = { Text("New File Name") }) },
            confirmButton = {
                Button(onClick = {
                    onRenameFile(target, nextName)
                    renameTarget = null
                }) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun FileMiniCard(
    file: WorkspaceFile,
    onClick: () -> Unit,
    onToggleFav: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        onClick = onClick,
        modifier = modifier.widthIn(min = 160.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isDarkTheme = LocalIsDarkStudioTheme.current
                Surface(
                    color = Color(file.category.badgeBgColor(isDarkTheme)),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color(file.category.badgeTextColor(isDarkTheme)).copy(alpha = 0.3f)
                    )
                ) {
                    Text(
                        file.extension,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(file.category.badgeTextColor(isDarkTheme)),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                IconButton(onClick = onToggleFav, modifier = Modifier.size(28.dp)) {
                    Icon(
                        if (file.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Toggle favorite",
                        tint = if (file.isFavorite) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${file.folder} • ${ToolsEngine.formatFileSize(file.sizeBytes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun FileRowCard(
    file: WorkspaceFile,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRename: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    Card(
        onClick = onOpen,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isDarkTheme = LocalIsDarkStudioTheme.current
            Surface(
                modifier = Modifier.size(42.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color(file.category.badgeBgColor(isDarkTheme)),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Color(file.category.badgeTextColor(isDarkTheme)).copy(alpha = 0.28f)
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        file.extension.take(4),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(file.category.badgeTextColor(isDarkTheme)),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${file.category.label} • ${file.folder} • ${ToolsEngine.formatFileSize(file.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onToggleFavorite, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(
                    if (file.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Favorite",
                    tint = if (file.isFavorite) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (onRename != null || onDelete != null) {
                var menu by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "File actions")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        onRename?.let {
                            DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; it() })
                        }
                        onDelete?.let {
                            DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; it() })
                        }
                    }
                }
            }
        }
    }
}
