# Architecture Overview

NEXUS Studio follows an **MVVM + Local Engine** architecture designed for strict offline reliability and fast multi-tab state synchronization.

```text
+-------------------------------------------------------------------+
|                        UI Layer (Compose M3)                      |
|  MainActivity -> StudioChrome (TopBar, Drawer/Rail, TabStrip)     |
|               -> 16 Workspace Screens + Theme (Cream/Dark)        |
+---------------------------------+---------------------------------+
                                  | StateFlow<StudioUiState>
                                  v
+-------------------------------------------------------------------+
|                     ViewModel Layer                               |
|  StudioViewModel (open tabs, active split pane, autosave, UI ops) |
+----------------+--------------------------------+-----------------+
                 |                                |
                 v                                v
+--------------------------------+  +-------------------------------+
|        Data Layer              |  |      On-Device Engines        |
|  LocalWorkspaceRepository      |  |  AudioEngine (MP3/WAV)        |
|  StudioDatabase (Room + KSP)   |  |  VideoEngine (5 formats)      |
|  SettingsStore (DataStore)     |  |  MediaImageEngine (Bitmaps)   |
+--------------------------------+  |  PdfAndArchiveEngine (PDF/ZIP)|
                                    |  SpreadsheetEngine (Formulas) |
                                    |  ToolsEngine & OfflineAiEngine|
                                    +-------------------------------+
```

## Module Responsibilities
- **`model/`**: Immutable UI models, `StudioTab` (16 workspaces), `FileCategory` Cream & Brown / Dark Espresso badge palettes, and `FormatRegistry`.
- **`data/`**: Room entities/DAOs (`StudioDatabase`), DataStore preferences (`SettingsStore`), and SAF import/export + sandbox file lifecycle (`LocalWorkspaceRepository`).
- **`engine/`**: Stateless, testable domain engines operating strictly on local files and streams.
- **`viewmodel/`**: Single source of truth coordinating tabs, active text/table buffers, tool execution, and progress feedback.
- **`ui/`**: Adaptive Material 3 layouts (`HomeAndFilesScreens`, `DocumentAndSheetScreens`, `SlidesAndPdfScreens`, `PhotosWorkspaceScreen`, `AudioAndVideoScreens`, `CodeConvertToolsScreens`, `ProjectsTemplatesAiSettingsScreens`).
