package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.AppThemeMode

enum class StudioTab(
    val id: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val defaultPinned: Boolean = true
) {
    HOME("home", "Home", "Home", "Recent files, quick create & overview", Icons.Rounded.Home, Icons.Outlined.Home, true),
    FILES("files", "Files", "Files", "Universal local file browser & manager", Icons.Rounded.Folder, Icons.Outlined.Folder, true),
    DOCUMENTS("documents", "Documents", "Docs", "Word docs, Markdown, notes & reports", Icons.Rounded.Description, Icons.Outlined.Description, true),
    SHEETS("sheets", "Sheets", "Sheets", "Tables, CSV, formulas & charts", Icons.Rounded.TableChart, Icons.Outlined.TableChart, true),
    SLIDES("slides", "Slides", "Slides", "Presentations, decks & presenter mode", Icons.Rounded.Slideshow, Icons.Outlined.Slideshow, true),
    PDF("pdf", "PDF", "PDF", "View, sign, merge, split & print PDFs", Icons.Rounded.PictureAsPdf, Icons.Outlined.PictureAsPdf, true),
    PHOTOS("photos", "Photos", "Photos", "View, crop, filter, resize & convert images", Icons.Rounded.Image, Icons.Outlined.Image, true),
    VIDEO("video", "Video", "Video", "MP4, MKV, MOV, MPEG & WEBM editor", Icons.Rounded.Movie, Icons.Outlined.Movie, true),
    AUDIO("audio", "Audio", "Audio", "Minimal MP3 & WAV player, recorder & editor", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, true),
    CODE("code", "Code", "Code", "Syntax editor, file tree, preview & terminal", Icons.Rounded.Code, Icons.Outlined.Code, true),
    CONVERT("convert", "Convert", "Convert", "Universal format conversion & presets", Icons.Rounded.SwapHoriz, Icons.Outlined.SwapHoriz, true),
    TOOLS("tools", "Tools", "Tools", "16 offline utility & batch tools", Icons.Rounded.Build, Icons.Outlined.Build, true),
    PROJECTS("projects", "Projects", "Projects", "Organize folders, templates & activity", Icons.Rounded.Workspaces, Icons.Outlined.Workspaces, true),
    TEMPLATES("templates", "Templates", "Templates", "Ready-to-use docs, decks, sheets & posters", Icons.Rounded.DashboardCustomize, Icons.Outlined.DashboardCustomize, true),
    NEXUS_AI("nexus_ai", "NEXUS AI", "AI", "Optional 100% offline local assistant", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, true),
    SETTINGS("settings", "Settings", "Settings", "Theme, sidebar, autosave & storage", Icons.Rounded.Settings, Icons.Outlined.Settings, true)
}

enum class FileCategory(
    val label: String,
    val accentHex: Long,
    val badgeBgHex: Long,
    val darkAccentHex: Long,
    val darkBgHex: Long
) {
    IMAGE("Image", 0xFF8D5B4C, 0xFFF3E4D7, 0xFFF2D7C4, 0xFF422C23),
    DOCUMENT("Document", 0xFF6D4C3D, 0xFFEDE0D4, 0xFFEBD3BE, 0xFF3C2820),
    SPREADSHEET("Spreadsheet", 0xFF7F6A44, 0xFFF2EAD9, 0xFFE9DAB8, 0xFF3B3122),
    PRESENTATION("Presentation", 0xFFA47148, 0xFFF5E6D3, 0xFFF4D5B8, 0xFF442E20),
    PDF("PDF", 0xFF9C4B3B, 0xFFF6DFD8, 0xFFF5C9BC, 0xFF472721),
    AUDIO("Audio", 0xFF7B5342, 0xFFEFE1D6, 0xFFEED2BE, 0xFF3E2921),
    VIDEO("Video", 0xFF5C4033, 0xFFE9DAD0, 0xFFE5CABB, 0xFF36241D),
    CODE("Code", 0xFF6E5A4F, 0xFFECE3DA, 0xFFE8D5C5, 0xFF3A2D26),
    ARCHIVE("Archive", 0xFF9B724B, 0xFFF4E8D6, 0xFFF1D7B8, 0xFF423020),
    MODEL_3D("3D Model", 0xFF835E4A, 0xFFEEE2D8, 0xFFECD2BF, 0xFF3D2A21),
    FONT("Font", 0xFF754C3C, 0xFFECDDD4, 0xFFEACBB9, 0xFF3C261F),
    EBOOK("eBook", 0xFF8A6F4E, 0xFFF2E8D8, 0xFFEDD9BF, 0xFF3E3122),
    OTHER("File", 0xFF7D6B5D, 0xFFEEE7DE, 0xFFE6D8CB, 0xFF382E28);

    fun badgeBgColor(isDark: Boolean): Long = if (isDark) darkBgHex else badgeBgHex
    fun badgeTextColor(isDark: Boolean): Long = if (isDark) darkAccentHex else accentHex
}

object FormatRegistry {
    val IMAGE_FORMATS = listOf("JPG", "JPEG", "PNG", "WEBP", "GIF", "SVG", "BMP", "TIFF", "ICO", "HEIC", "HEIF")
    val IMAGE_EXPORT_FORMATS = listOf("PNG", "JPG", "WEBP", "PDF")

    val DOCUMENT_FORMATS = listOf("PDF", "DOCX", "DOC", "TXT", "RTF", "MD", "ODT", "HTML")
    val EDITABLE_DOC_FORMATS = listOf("TXT", "MD", "HTML", "RTF", "DOCX", "DOC", "ODT")

    val SPREADSHEET_FORMATS = listOf("XLSX", "XLS", "CSV", "TSV", "ODS")

    val PRESENTATION_FORMATS = listOf("PPTX", "PPT", "ODP")

    // STRICTLY ONLY TWO AUDIO FORMATS
    val AUDIO_FORMATS = listOf("MP3", "WAV")

    // STRICTLY ONLY FIVE PRIMARY VIDEO FORMATS
    val VIDEO_FORMATS = listOf("MP4", "MKV", "MOV", "MPEG", "WEBM")

    val CODE_FORMATS = listOf("HTML", "CSS", "JS", "TS", "PY", "JSON", "XML", "YAML", "YML", "MD", "SQL", "KT", "JAVA")
    val ARCHIVE_FORMATS = listOf("ZIP")
    val MODEL_3D_FORMATS = listOf("GLB", "GLTF", "OBJ", "STL")
    val FONT_FORMATS = listOf("TTF", "OTF")
    val EBOOK_FORMATS = listOf("EPUB")

    val ALL_SUPPORTED_FORMATS: List<String> = (
        IMAGE_FORMATS + DOCUMENT_FORMATS + SPREADSHEET_FORMATS + PRESENTATION_FORMATS +
            AUDIO_FORMATS + VIDEO_FORMATS + CODE_FORMATS + ARCHIVE_FORMATS +
            MODEL_3D_FORMATS + FONT_FORMATS + EBOOK_FORMATS
        ).distinct()

    fun detectCategory(extension: String): FileCategory {
        val ext = extension.trim().uppercase()
        return when {
            ext == "PDF" -> FileCategory.PDF
            ext in IMAGE_FORMATS -> FileCategory.IMAGE
            ext in SPREADSHEET_FORMATS -> FileCategory.SPREADSHEET
            ext in PRESENTATION_FORMATS -> FileCategory.PRESENTATION
            ext in AUDIO_FORMATS -> FileCategory.AUDIO
            ext in VIDEO_FORMATS -> FileCategory.VIDEO
            ext in listOf("HTML", "MD") -> FileCategory.DOCUMENT // can open in Docs or Code
            ext in DOCUMENT_FORMATS -> FileCategory.DOCUMENT
            ext in CODE_FORMATS -> FileCategory.CODE
            ext in ARCHIVE_FORMATS -> FileCategory.ARCHIVE
            ext in MODEL_3D_FORMATS -> FileCategory.MODEL_3D
            ext in FONT_FORMATS -> FileCategory.FONT
            ext in EBOOK_FORMATS -> FileCategory.EBOOK
            else -> FileCategory.OTHER
        }
    }

    fun targetWorkspaceForExtension(extension: String): StudioTab {
        val ext = extension.trim().uppercase()
        return when {
            ext == "PDF" -> StudioTab.PDF
            ext in IMAGE_FORMATS -> StudioTab.PHOTOS
            ext in SPREADSHEET_FORMATS -> StudioTab.SHEETS
            ext in PRESENTATION_FORMATS -> StudioTab.SLIDES
            ext in AUDIO_FORMATS -> StudioTab.AUDIO
            ext in VIDEO_FORMATS -> StudioTab.VIDEO
            ext in listOf("TXT", "MD", "RTF", "DOC", "DOCX", "ODT") -> StudioTab.DOCUMENTS
            ext in CODE_FORMATS -> StudioTab.CODE
            ext == "ZIP" -> StudioTab.TOOLS
            else -> StudioTab.FILES
        }
    }

    fun compatibleTargetsFor(sourceExt: String): List<String> {
        val ext = sourceExt.trim().uppercase()
        return when {
            ext in IMAGE_FORMATS -> listOf("PNG", "JPG", "WEBP", "BMP", "PDF")
            ext == "PDF" -> listOf("PNG", "JPG", "TXT", "PDF")
            ext in DOCUMENT_FORMATS -> listOf("TXT", "MD", "HTML", "RTF", "PDF")
            ext in SPREADSHEET_FORMATS -> listOf("CSV", "TSV", "JSON", "HTML", "PDF")
            ext in PRESENTATION_FORMATS -> listOf("PDF", "HTML", "TXT")
            ext in AUDIO_FORMATS -> listOf("WAV", "MP3")
            ext in VIDEO_FORMATS -> listOf("MP4", "MKV", "MOV", "MPEG", "WEBM")
            ext in CODE_FORMATS -> listOf("TXT", "HTML", "JSON", "MD")
            else -> listOf("TXT", "ZIP")
        }.filter { it != ext }
    }

    fun mimeTypeFor(extension: String): String {
        return when (extension.trim().uppercase()) {
            "JPG", "JPEG" -> "image/jpeg"
            "PNG" -> "image/png"
            "WEBP" -> "image/webp"
            "GIF" -> "image/gif"
            "SVG" -> "image/svg+xml"
            "BMP" -> "image/bmp"
            "TIFF" -> "image/tiff"
            "ICO" -> "image/x-icon"
            "HEIC", "HEIF" -> "image/heic"
            "PDF" -> "application/pdf"
            "TXT" -> "text/plain"
            "MD" -> "text/markdown"
            "HTML" -> "text/html"
            "CSS" -> "text/css"
            "JS" -> "application/javascript"
            "TS" -> "application/typescript"
            "JSON" -> "application/json"
            "XML" -> "application/xml"
            "CSV" -> "text/csv"
            "TSV" -> "text/tab-separated-values"
            "MP3" -> "audio/mpeg"
            "WAV" -> "audio/wav"
            "MP4" -> "video/mp4"
            "MKV" -> "video/x-matroska"
            "MOV" -> "video/quicktime"
            "MPEG" -> "video/mpeg"
            "WEBM" -> "video/webm"
            "ZIP" -> "application/zip"
            else -> "application/octet-stream"
        }
    }
}

data class WorkspaceFile(
    val id: String,
    val name: String,
    val path: String,
    val extension: String,
    val category: FileCategory,
    val sizeBytes: Long,
    val modifiedAt: Long,
    val folder: String = "Workspace",
    val projectId: String? = null,
    val isFavorite: Boolean = false,
    val isEditable: Boolean = true
)

data class WorkspaceTab(
    val tabId: String,
    val fileId: String,
    val title: String,
    val extension: String,
    val category: FileCategory,
    val editorTab: StudioTab,
    val filePath: String,
    val isPinned: Boolean = false,
    val isDirty: Boolean = false,
    val zoomPercent: Int = 100,
    val lastSavedAt: Long = System.currentTimeMillis(),
    val orderIndex: Int = 0
)

data class StudioProject(
    val id: String,
    val name: String,
    val description: String,
    val templateType: String,
    val folderName: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class ActivityEntry(
    val id: String,
    val title: String,
    val detail: String,
    val timestamp: Long
)

data class SlideData(
    val id: String,
    val title: String,
    val body: String,
    val notes: String = "",
    val themeColorHex: Long = 0xFF1E293B
)

data class PhotoEditParams(
    val brightness: Float = 0f,     // -100..100
    val contrast: Float = 1f,       // 0.5..2.0
    val saturation: Float = 1f,     // 0..2.0
    val rotationDeg: Int = 0,       // 0, 90, 180, 270
    val flipHorizontal: Boolean = false,
    val filterPreset: String = "Original",
    val cropRatio: String = "Original",
    val resizeWidth: Int = 0,
    val resizeHeight: Int = 0
)

data class AudioEditParams(
    val isPlaying: Boolean = false,
    val isRecording: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val trimStartFraction: Float = 0f,
    val trimEndFraction: Float = 1f,
    val volume: Float = 1f,
    val fadeIn: Boolean = false,
    val fadeOut: Boolean = false,
    val waveformSamples: List<Float> = emptyList()
)

data class VideoEditParams(
    val trimStartFraction: Float = 0f,
    val trimEndFraction: Float = 1f,
    val splitFraction: Float = 0.5f,
    val cropPreset: String = "16:9",
    val transitionPreset: String = "Crossfade",
    val captionText: String = "",
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val codecInfo: String = "Detecting...",
    val isCodecCompatible: Boolean = true,
    val compatibilityNote: String = ""
)

data class ConversionJob(
    val id: String,
    val sourceFileId: String,
    val sourceName: String,
    val sourceExt: String,
    val targetExt: String,
    val presetName: String,
    val progress: Float = 0f,
    val status: String = "Queued",
    val outputPath: String? = null
)

data class StudioTemplate(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val extension: String,
    val targetTab: StudioTab,
    val description: String,
    val starterContent: String
)

data class StudioToolItem(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val badge: String
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class CustomShortcut(
    val id: String,
    val label: String,
    val targetTabId: String
)

data class StudioSettings(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val isSimpleMode: Boolean = true,
    val autosaveEnabled: Boolean = true,
    val localAiEnabled: Boolean = true,
    val performanceMode: String = "Balanced",
    val defaultFolder: String = "Workspace",
    val pinnedTabs: List<String> = StudioTab.entries.map { it.id },
    val hiddenTabs: List<String> = emptyList(),
    val tabOrder: List<String> = StudioTab.entries.map { it.id },
    val favoriteTools: List<String> = listOf("img_compress", "pdf_merge", "qr_gen", "word_count"),
    val shortcuts: List<CustomShortcut> = listOf(
        CustomShortcut("sc1", "Quick Note", StudioTab.DOCUMENTS.id),
        CustomShortcut("sc2", "Audio Recorder", StudioTab.AUDIO.id),
        CustomShortcut("sc3", "Convert File", StudioTab.CONVERT.id)
    ),
    val defaultFileAssociations: Map<String, String> = mapOf(
        "MD" to "Documents",
        "HTML" to "Code",
        "CSV" to "Sheets",
        "MP3/WAV" to "Audio",
        "MP4/MKV/MOV/MPEG/WEBM" to "Video"
    )
)

enum class FileSortMode(val label: String) {
    MODIFIED_DESC("Newest first"),
    NAME_ASC("Name A-Z"),
    SIZE_DESC("Largest first"),
    TYPE_ASC("File type")
}
