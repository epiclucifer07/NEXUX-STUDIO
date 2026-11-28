package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.ToolsEngine
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.StudioUiState

@Composable
fun StudioTopBar(
    uiState: StudioUiState,
    isWideScreen: Boolean,
    onToggleSidebar: () -> Unit,
    onOpenSearch: () -> Unit,
    onUniversalOpenFile: () -> Unit,
    onQuickCreate: () -> Unit,
    onSaveClick: () -> Unit,
    onExportClick: () -> Unit,
    onToggleAi: () -> Unit,
    onToggleSimpleMode: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleInspector: () -> Unit
) {
    val isDark = LocalIsDarkStudioTheme.current
    var overflowMenu by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onToggleSidebar,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sidebar_menu_button")
                ) {
                    Icon(
                        if (isWideScreen && uiState.isSidebarVisible) Icons.Rounded.MenuOpen else Icons.Rounded.Menu,
                        contentDescription = "Toggle navigation sidebar"
                    )
                }

                // Brand & Current Tab Title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = if (isWideScreen) Modifier.padding(end = 6.dp) else Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.linearGradient(listOf(StudioIndigo, StudioCyan))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "N",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            if (isWideScreen) "NEXUS Studio" else uiState.activeNavigationTab.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isWideScreen) {
                            Text(
                                "NEXUS • ${if (uiState.settings.isSimpleMode) "Simple" else "Pro"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioCyan,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (isWideScreen) {
                    Surface(
                        onClick = onOpenSearch,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("global_search_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = "Search files, tools, tabs",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Search files, tools, tabs...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = onUniversalOpenFile,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 42.dp).testTag("universal_open_button")
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = "Open any file", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open", style = MaterialTheme.typography.labelLarge)
                    }

                    IconButton(onClick = onQuickCreate, modifier = Modifier.minimumInteractiveComponentSize().testTag("quick_create_button")) {
                        Icon(Icons.Rounded.AddBox, contentDescription = "Quick create new file")
                    }
                    IconButton(onClick = onSaveClick, modifier = Modifier.minimumInteractiveComponentSize().testTag("top_save_button")) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save active file")
                    }
                    IconButton(onClick = onExportClick, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.IosShare, contentDescription = "Save As or Export")
                    }

                    FilterChip(
                        selected = !uiState.settings.isSimpleMode,
                        onClick = onToggleSimpleMode,
                        label = { Text(if (uiState.settings.isSimpleMode) "Simple" else "Pro", style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("mode_toggle_chip")
                    )

                    if (uiState.settings.localAiEnabled) {
                        IconButton(onClick = onToggleAi, modifier = Modifier.minimumInteractiveComponentSize().testTag("top_ai_button")) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = "NEXUS Offline AI",
                                tint = if (uiState.activeNavigationTab == StudioTab.NEXUS_AI) StudioCyan else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    IconButton(onClick = onToggleDarkMode, modifier = Modifier.minimumInteractiveComponentSize().testTag("top_theme_toggle")) {
                        Icon(
                            if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle Dark Mode"
                        )
                    }

                    IconButton(onClick = onToggleInspector, modifier = Modifier.minimumInteractiveComponentSize().testTag("inspector_toggle_button")) {
                        Icon(
                            Icons.Rounded.ViewSidebar,
                            contentDescription = "Toggle Inspector Panel",
                            tint = if (uiState.isInspectorOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    // Clean, uncrowded mobile phone top actions
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("global_search_button")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search")
                    }

                    FilledTonalButton(
                        onClick = onUniversalOpenFile,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 38.dp).testTag("universal_open_button")
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = "Open file", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open", style = MaterialTheme.typography.labelMedium)
                    }

                    IconButton(
                        onClick = onQuickCreate,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("quick_create_button")
                    ) {
                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Quick create")
                    }

                    Box {
                        IconButton(
                            onClick = { overflowMenu = true },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("mobile_more_actions")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More workspace actions")
                        }
                        DropdownMenu(expanded = overflowMenu, onDismissRequest = { overflowMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Save Active File") },
                                leadingIcon = { Icon(Icons.Rounded.Save, null) },
                                onClick = { overflowMenu = false; onSaveClick() }
                            )
                            DropdownMenuItem(
                                text = { Text("Save As / Export") },
                                leadingIcon = { Icon(Icons.Rounded.IosShare, null) },
                                onClick = { overflowMenu = false; onExportClick() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (uiState.settings.isSimpleMode) "Switch to Pro Mode" else "Switch to Simple Mode") },
                                leadingIcon = { Icon(Icons.Rounded.Tune, null) },
                                onClick = { overflowMenu = false; onToggleSimpleMode() }
                            )
                            if (uiState.settings.localAiEnabled) {
                                DropdownMenuItem(
                                    text = { Text("NEXUS AI (Offline)") },
                                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null) },
                                    onClick = { overflowMenu = false; onToggleAi() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (isDark) "Switch to Cream & Brown" else "Switch to Dark Espresso") },
                                leadingIcon = { Icon(if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, null) },
                                onClick = { overflowMenu = false; onToggleDarkMode() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (uiState.isInspectorOpen) "Hide Inspector" else "Show File Inspector") },
                                leadingIcon = { Icon(Icons.Rounded.ViewSidebar, null) },
                                onClick = { overflowMenu = false; onToggleInspector() }
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
fun MobileBottomNavigation(
    activeTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit,
    onOpenAllTabs: () -> Unit
) {
    val primaryTabs = listOf(
        StudioTab.HOME,
        StudioTab.FILES,
        StudioTab.DOCUMENTS,
        StudioTab.TOOLS
    )
    val isInMore = activeTab !in primaryTabs

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        primaryTabs.forEach { tab ->
            val selected = activeTab == tab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        if (selected) tab.activeIcon else tab.inactiveIcon,
                        contentDescription = tab.title
                    )
                },
                label = { Text(tab.shortTitle, maxLines = 1) },
                modifier = Modifier.testTag("bottom_nav_${tab.id}")
            )
        }
        NavigationBarItem(
            selected = isInMore,
            onClick = onOpenAllTabs,
            icon = {
                Icon(
                    if (isInMore) Icons.Rounded.GridView else Icons.Outlined.GridView,
                    contentDescription = "All 16 tabs"
                )
            },
            label = { Text(if (isInMore) activeTab.shortTitle else "Tabs", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.testTag("bottom_nav_all_tabs")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllTabsBottomSheet(
    uiState: StudioUiState,
    onDismiss: () -> Unit,
    onSelectTab: (StudioTab) -> Unit,
    onCustomizeSidebar: () -> Unit
) {
    val settings = uiState.settings
    val orderedTabs = remember(settings.tabOrder, settings.hiddenTabs, settings.localAiEnabled) {
        settings.tabOrder
            .mapNotNull { id -> StudioTab.entries.firstOrNull { it.id == id } }
            .filter { it.id !in settings.hiddenTabs }
            .filter { settings.localAiEnabled || it != StudioTab.NEXUS_AI }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("All Workspaces", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Switch to any dedicated studio tab", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { onDismiss(); onCustomizeSidebar() }) {
                    Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Customize")
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 420.dp)
            ) {
                items(orderedTabs, key = { it.id }) { tab ->
                    val selected = tab == uiState.activeNavigationTab
                    Surface(
                        onClick = {
                            onSelectTab(tab)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.testTag("sheet_tab_${tab.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                if (selected) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = tab.title,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                tab.shortTitle,
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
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

@Composable
fun WorkspaceTabStrip(
    tabs: List<WorkspaceTab>,
    activeTabId: String?,
    isSplitScreen: Boolean,
    onSelectTab: (WorkspaceTab) -> Unit,
    onCloseTab: (String) -> Unit,
    onPinTab: (WorkspaceTab) -> Unit,
    onMoveTab: (WorkspaceTab, Int) -> Unit,
    onCloseOthers: (String) -> Unit,
    onToggleSplit: () -> Unit,
    onSaveTab: () -> Unit
) {
    if (tabs.isEmpty()) return

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        var showMenu by remember { mutableStateOf(false) }
                        val isActive = tab.tabId == activeTabId
                        val bg = if (isActive) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                        val borderColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                                    .clickable { onSelectTab(tab) }
                                    .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                                    .testTag("workspace_tab_${tab.title}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (tab.isPinned) {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = "Pinned",
                                        modifier = Modifier.size(12.dp),
                                        tint = StudioAmber
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                val isDarkTheme = LocalIsDarkStudioTheme.current
                                Surface(
                                    color = Color(tab.category.badgeBgColor(isDarkTheme)),
                                    shape = RoundedCornerShape(5.dp)
                                ) {
                                    Text(
                                        tab.extension,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(tab.category.badgeTextColor(isDarkTheme)),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    tab.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 120.dp)
                                )
                                if (tab.isDirty) {
                                    Spacer(Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(StudioCyan)
                                    )
                                }
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Tab options", modifier = Modifier.size(14.dp))
                                }
                                IconButton(
                                    onClick = { onCloseTab(tab.tabId) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close tab", modifier = Modifier.size(14.dp))
                                }
                            }

                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (tab.isPinned) "Unpin Tab" else "Pin Tab") },
                                    leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                                    onClick = { showMenu = false; onPinTab(tab) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Save") },
                                    leadingIcon = { Icon(Icons.Rounded.Save, null) },
                                    onClick = { showMenu = false; onSelectTab(tab); onSaveTab() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Move Left") },
                                    leadingIcon = { Icon(Icons.Rounded.ChevronLeft, null) },
                                    onClick = { showMenu = false; onMoveTab(tab, -1) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Move Right") },
                                    leadingIcon = { Icon(Icons.Rounded.ChevronRight, null) },
                                    onClick = { showMenu = false; onMoveTab(tab, 1) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Close Other Tabs") },
                                    leadingIcon = { Icon(Icons.Rounded.ClearAll, null) },
                                    onClick = { showMenu = false; onCloseOthers(tab.tabId) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Close Tab") },
                                    leadingIcon = { Icon(Icons.Rounded.Close, null) },
                                    onClick = { showMenu = false; onCloseTab(tab.tabId) }
                                )
                            }
                        }
                    }
                }

                if (tabs.size >= 2) {
                    Spacer(Modifier.width(6.dp))
                    FilterChip(
                        selected = isSplitScreen,
                        onClick = onToggleSplit,
                        label = { Text("Split", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = { Icon(Icons.Rounded.VerticalSplit, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        modifier = Modifier.testTag("split_screen_toggle")
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
fun StudioSidebarContent(
    uiState: StudioUiState,
    onSelectTab: (StudioTab) -> Unit,
    onCustomizeSidebar: () -> Unit,
    onOpenShortcut: (CustomShortcut) -> Unit,
    onToggleDarkMode: () -> Unit,
    onCloseSidebar: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkStudioTheme.current
    val settings = uiState.settings
    val orderedTabs = remember(settings.tabOrder, settings.hiddenTabs, settings.localAiEnabled) {
        settings.tabOrder
            .mapNotNull { id -> StudioTab.entries.firstOrNull { it.id == id } }
            .filter { it.id !in settings.hiddenTabs }
            .filter { settings.localAiEnabled || it != StudioTab.NEXUS_AI }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header with Theme toggle, Customize & explicit Close/Collapse button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("NEXUS STUDIO", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Made by epic_lucifer45",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioCyan
                    )
                }
                Row {
                    IconButton(
                        onClick = onToggleDarkMode,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("sidebar_theme_toggle")
                    ) {
                        Icon(
                            if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle dark mode"
                        )
                    }
                    IconButton(
                        onClick = onCustomizeSidebar,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("customize_sidebar_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Customize sidebar tabs")
                    }
                    onCloseSidebar?.let { close ->
                        IconButton(
                            onClick = close,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("close_sidebar_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close sidebar")
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (settings.shortcuts.isNotEmpty()) {
                    item {
                        Text(
                            "QUICK ACCESS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    items(settings.shortcuts, key = { it.id }) { sc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenShortcut(sc) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(sc.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        }
                    }
                    item {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }

                item {
                    Text(
                        "WORKSPACES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }

                items(orderedTabs, key = { it.id }) { tab ->
                    val selected = tab == uiState.activeNavigationTab
                    val container = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(container)
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("nav_tab_${tab.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                            contentDescription = tab.title,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                tab.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor
                            )
                        }
                        if (tab.id in settings.pinnedTabs && !settings.isSimpleMode) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RightInspectorPanel(
    uiState: StudioUiState,
    onExportClick: () -> Unit,
    onToggleFavorite: (WorkspaceFile) -> Unit,
    onAskAiAnalyze: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTab = uiState.openTabs.firstOrNull { it.tabId == uiState.activeWorkspaceTabId }
    val activeFile = uiState.files.firstOrNull { it.id == activeTab?.fileId }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Inspector", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close inspector")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (activeFile == null) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("No Active File", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Open any file or pick a workspace tab to inspect properties, compatible formats, and quick actions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(activeFile.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Format: ${activeFile.extension} (${activeFile.category.label})", style = MaterialTheme.typography.bodySmall)
                        Text("Size: ${ToolsEngine.formatFileSize(activeFile.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                        Text("Folder: ${activeFile.folder}", style = MaterialTheme.typography.bodySmall)
                    }
                }

                val targets = FormatRegistry.compatibleTargetsFor(activeFile.extension)
                if (targets.isNotEmpty()) {
                    Text("Compatible Exports", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        targets.forEach { fmt ->
                            AssistChip(onClick = onExportClick, label = { Text(fmt) })
                        }
                    }
                }

                Button(
                    onClick = onExportClick,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.IosShare, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save As / Export")
                }

                OutlinedButton(
                    onClick = { onToggleFavorite(activeFile) },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                ) {
                    Icon(
                        if (activeFile.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                        null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (activeFile.isFavorite) "Remove Favorite" else "Add to Favorites")
                }

                if (uiState.settings.localAiEnabled) {
                    OutlinedButton(
                        onClick = onAskAiAnalyze,
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Analyze with Local AI")
                    }
                }
            }
        }
    }
}

@Composable
fun StudioBottomStatusBar(
    uiState: StudioUiState,
    applyNavInsets: Boolean,
    onZoomChange: (Int) -> Unit
) {
    val activeTab = uiState.openTabs.firstOrNull { it.tabId == uiState.activeWorkspaceTabId }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = if (applyNavInsets) Modifier.navigationBarsPadding() else Modifier) {
            AnimatedVisibility(visible = uiState.processingProgress != null) {
                LinearProgressIndicator(
                    progress = { uiState.processingProgress ?: 0f },
                    modifier = Modifier.fillMaxWidth().height(3.dp)
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val isDarkTheme = LocalIsDarkStudioTheme.current
                    Surface(
                        color = activeTab?.let { Color(it.category.badgeBgColor(isDarkTheme)) } ?: MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            (activeTab?.let { Color(it.category.badgeTextColor(isDarkTheme)) } ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.28f)
                        )
                    ) {
                        Text(
                            text = activeTab?.extension ?: uiState.activeNavigationTab.shortTitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = activeTab?.let { Color(it.category.badgeTextColor(isDarkTheme)) } ?: MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        Icons.Rounded.CloudOff,
                        contentDescription = "Pure offline",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (activeTab == null) "Made by epic_lucifer45 • Offline • ${ToolsEngine.formatFileSize(uiState.localStorageBytes)}"
                        else if (activeTab.isDirty) "Unsaved • ${uiState.statusMessage}"
                        else "Offline • Saved • ${ToolsEngine.formatFileSize(uiState.localStorageBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (activeTab != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val zoom = activeTab.zoomPercent
                        IconButton(onClick = { onZoomChange(zoom - 10) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", modifier = Modifier.size(14.dp))
                        }
                        Text("$zoom%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 4.dp))
                        IconButton(onClick = { onZoomChange(zoom + 10) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = "Zoom in", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}
