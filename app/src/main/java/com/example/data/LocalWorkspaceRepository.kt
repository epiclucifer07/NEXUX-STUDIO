package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import com.example.R
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.PI
import kotlin.math.sin

class LocalWorkspaceRepository(
    private val context: Context,
    private val dao: StudioDao,
    private val settingsStore: SettingsStore
) {
    val workspaceRoot: File by lazy {
        File(context.filesDir, "nexus_workspace").apply { mkdirs() }
    }

    val filesFlow: Flow<List<WorkspaceFile>> = dao.observeFiles().map { list ->
        list.map { it.toModel() }
    }

    val tabsFlow: Flow<List<WorkspaceTab>> = dao.observeTabs().map { list ->
        list.map { it.toModel() }
    }

    val projectsFlow: Flow<List<StudioProject>> = dao.observeProjects().map { list ->
        list.map { it.toModel() }
    }

    val recentToolsFlow: Flow<List<String>> = dao.observeRecentTools().map { list ->
        list.map { it.toolId }
    }

    val activityFlow: Flow<List<ActivityEntry>> = dao.observeActivity().map { list ->
        list.map { ActivityEntry(it.id, it.title, it.detail, it.timestamp) }
    }

    suspend fun ensureSeededWorkspace() = withContext(Dispatchers.IO) {
        if (settingsStore.isSeededFlow.first()) return@withContext

        val starterProjectId = "proj_launch_kit"
        dao.upsertProject(
            StudioProjectEntity(
                id = starterProjectId,
                name = "Creative Launch Kit",
                description = "Starter project with a welcome guide, budget sheet, pitch slides, studio poster, and sample audio.",
                templateType = "Creative Studio",
                folderName = "LaunchKit",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )

        // 1. Markdown document
        createTextFileInternal(
            name = "Welcome_Guide.md",
            folder = "Workspace",
            projectId = starterProjectId,
            content = """
                # Welcome to NEXUS Studio
                
                NEXUS Studio is your **100% offline** creative & productivity workspace.
                
                ## Quick Tips
                - Tap **Open File** in the top bar to open almost any file on your device.
                - Switch between **Simple Mode** and **Advanced Mode** anytime.
                - Open multiple files simultaneously in desktop-style workspace tabs.
                - Audio tools support **MP3** and **WAV** cleanly without clutter.
                - Video tools focus on **MP4, MKV, MOV, MPEG, and WEBM**.
                
                > Made by **epic_lucifer45** — everything is stored locally on your device.
            """.trimIndent(),
            isFavorite = true
        )

        // 2. CSV Spreadsheet
        createTextFileInternal(
            name = "Monthly_Budget.csv",
            folder = "LaunchKit",
            projectId = starterProjectId,
            content = """
                Item,Category,Planned,Actual,Difference
                Studio Gear,Hardware,1200,1150,50
                Cloud Backup,Software,0,0,0
                Design Fonts,Assets,150,120,30
                Audio Mic,Hardware,350,340,10
                Total,,=SUM(C2:C5),=SUM(D2:D5),=SUM(E2:E5)
            """.trimIndent(),
            isFavorite = true
        )

        // 3. Presentation deck (JSON-backed PPTX-compatible)
        val slidesJson = """
            [
              {"id":"s1","title":"NEXUS Studio Deck","body":"All-in-one offline workspace\n• Documents, Sheets & Slides\n• Photos, PDF, Video & Audio\n• Code & Local AI","notes":"Welcome slide for presentation mode","themeColorHex":4280167998},
              {"id":"s2","title":"Simple & Fast Workflow","body":"1. Open any file with one tap\n2. Edit with beginner-friendly controls\n3. Export locally in your chosen format","notes":"Explain Simple vs Advanced mode","themeColorHex":4279973198},
              {"id":"s3","title":"100% Private & Local","body":"Zero cloud dependency.\nYour projects, recordings, and edits stay directly on your device.","notes":"Closing summary","themeColorHex":4281214034}
            ]
        """.trimIndent()
        createTextFileInternal(
            name = "Studio_Pitch.pptx",
            folder = "LaunchKit",
            projectId = starterProjectId,
            content = slidesJson,
            isFavorite = false
        )

        // 4. Code snippet
        createTextFileInternal(
            name = "hello_studio.py",
            folder = "Code",
            projectId = null,
            content = """
                # Offline Python Helper
                def summarize_budget(planned, actual):
                    saved = planned - actual
                    print(f"Total saved locally: ${'$'}{saved}")
                    return saved
                
                if __name__ == "__main__":
                    summarize_budget(1700, 1610)
            """.trimIndent(),
            isFavorite = false
        )

        // 5. Real Sample Poster PNG from drawable
        val posterBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_template_poster)
        if (posterBitmap != null) {
            val posterFile = File(File(workspaceRoot, "Media").apply { mkdirs() }, "Studio_Poster.png")
            FileOutputStream(posterFile).use { out ->
                posterBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            registerPhysicalFile(posterFile, "Media", starterProjectId, isFavorite = true)
        }

        // 6. Real Generated PDF Document
        val pdfFile = File(File(workspaceRoot, "Documents").apply { mkdirs() }, "NEXUS_QuickStart.pdf")
        generateSamplePdf(pdfFile)
        registerPhysicalFile(pdfFile, "Documents", starterProjectId, isFavorite = false)

        // 7. Real Sample WAV Audio (1.5s gentle chord chime so Audio workspace plays real audio immediately!)
        val wavFile = File(File(workspaceRoot, "Media").apply { mkdirs() }, "Studio_Chime.wav")
        generateSampleWav(wavFile)
        registerPhysicalFile(wavFile, "Media", starterProjectId, isFavorite = false)

        logActivity("Workspace Ready", "Created starter Creative Launch Kit locally")
        settingsStore.markSeeded()
    }

    suspend fun createTextFile(
        name: String,
        folder: String = "Workspace",
        projectId: String? = null,
        content: String = "",
        isFavorite: Boolean = false
    ): WorkspaceFile = withContext(Dispatchers.IO) {
        val created = createTextFileInternal(name, folder, projectId, content, isFavorite)
        logActivity("Created File", "${created.name} in $folder")
        created
    }

    private suspend fun createTextFileInternal(
        name: String,
        folder: String,
        projectId: String?,
        content: String,
        isFavorite: Boolean
    ): WorkspaceFile {
        val dir = File(workspaceRoot, folder).apply { mkdirs() }
        val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = uniqueFile(dir, safeName)
        target.writeText(content)
        return registerPhysicalFile(target, folder, projectId, isFavorite)
    }

    suspend fun registerPhysicalFile(
        file: File,
        folder: String = "Workspace",
        projectId: String? = null,
        isFavorite: Boolean = false
    ): WorkspaceFile = withContext(Dispatchers.IO) {
        val ext = file.extension.uppercase().ifBlank { "TXT" }
        val category = FormatRegistry.detectCategory(ext)
        val id = "file_${UUID.randomUUID().toString().take(8)}"
        val entity = WorkspaceFileEntity(
            id = id,
            name = file.name,
            path = file.absolutePath,
            extension = ext,
            categoryName = category.name,
            sizeBytes = file.length(),
            modifiedAt = file.lastModified(),
            folder = folder,
            projectId = projectId,
            isFavorite = isFavorite,
            isEditable = ext in FormatRegistry.EDITABLE_DOC_FORMATS ||
                ext in FormatRegistry.CODE_FORMATS ||
                ext in FormatRegistry.SPREADSHEET_FORMATS ||
                ext in FormatRegistry.PRESENTATION_FORMATS ||
                ext in FormatRegistry.IMAGE_FORMATS ||
                ext in FormatRegistry.AUDIO_FORMATS ||
                ext in FormatRegistry.VIDEO_FORMATS ||
                ext == "PDF"
        )
        dao.upsertFile(entity)
        entity.toModel()
    }

    suspend fun importFromUri(uri: Uri, folder: String = "Imports"): WorkspaceFile? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "imported_${System.currentTimeMillis()}"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
            }
        }
        val dir = File(workspaceRoot, folder).apply { mkdirs() }
        val target = uniqueFile(dir, displayName)
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
        } ?: return@withContext null

        val file = registerPhysicalFile(target, folder, null, false)
        logActivity("Imported File", "${file.name} (${file.extension})")
        file
    }

    suspend fun readTextContent(file: WorkspaceFile): String = withContext(Dispatchers.IO) {
        val physical = File(file.path)
        if (!physical.exists()) return@withContext ""
        runCatching {
            if (physical.length() > 1_500_000L) {
                physical.bufferedReader().use { reader ->
                    val buf = CharArray(50_000)
                    val read = reader.read(buf)
                    if (read > 0) String(buf, 0, read) + "\n\n... (Preview truncated at 50k chars)" else ""
                }
            } else {
                physical.readText()
            }
        }.getOrDefault("")
    }

    suspend fun saveTextContent(file: WorkspaceFile, content: String): WorkspaceFile = withContext(Dispatchers.IO) {
        val physical = File(file.path)
        physical.parentFile?.mkdirs()
        physical.writeText(content)
        val updated = file.copy(
            sizeBytes = physical.length(),
            modifiedAt = System.currentTimeMillis()
        )
        dao.upsertFile(updated.toEntity())
        logActivity("Saved File", updated.name)
        updated
    }

    suspend fun exportToUri(sourcePath: String, destUri: Uri): Boolean = withContext(Dispatchers.IO) {
        val source = File(sourcePath)
        if (!source.exists()) return@withContext false
        runCatching {
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                source.inputStream().use { input -> input.copyTo(out) }
            } ?: return@withContext false
            logActivity("Exported File", source.name)
            true
        }.getOrDefault(false)
    }

    suspend fun deleteFile(file: WorkspaceFile) = withContext(Dispatchers.IO) {
        runCatching { File(file.path).delete() }
        dao.deleteFileById(file.id)
        logActivity("Deleted File", file.name)
    }

    suspend fun renameFile(file: WorkspaceFile, newName: String): WorkspaceFile? = withContext(Dispatchers.IO) {
        val oldPhysical = File(file.path)
        if (!oldPhysical.exists()) return@withContext null
        val sanitized = newName.trim().ifBlank { return@withContext null }
        val newPhysical = File(oldPhysical.parentFile, sanitized)
        if (!oldPhysical.renameTo(newPhysical)) return@withContext null
        val ext = newPhysical.extension.uppercase().ifBlank { file.extension }
        val updated = file.copy(
            name = newPhysical.name,
            path = newPhysical.absolutePath,
            extension = ext,
            category = FormatRegistry.detectCategory(ext),
            modifiedAt = System.currentTimeMillis()
        )
        dao.upsertFile(updated.toEntity())
        logActivity("Renamed File", "${file.name} -> ${updated.name}")
        updated
    }

    suspend fun toggleFavorite(file: WorkspaceFile) {
        dao.setFileFavorite(file.id, !file.isFavorite)
    }

    suspend fun upsertTab(tab: WorkspaceTab) {
        dao.upsertTab(tab.toEntity())
    }

    suspend fun saveTabsOrder(tabs: List<WorkspaceTab>) {
        dao.upsertTabs(tabs.mapIndexed { idx, t -> t.copy(orderIndex = idx).toEntity() })
    }

    suspend fun closeTab(tabId: String) {
        dao.deleteTab(tabId)
    }

    suspend fun closeOtherTabs(keepTabId: String) {
        dao.closeOtherTabs(keepTabId)
    }

    suspend fun createProject(name: String, description: String, templateType: String): StudioProject {
        val id = "proj_${UUID.randomUUID().toString().take(8)}"
        val folder = name.replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "Project" }
        File(workspaceRoot, folder).mkdirs()
        val now = System.currentTimeMillis()
        val project = StudioProject(id, name, description, templateType, folder, now, now)
        dao.upsertProject(project.toEntity())
        logActivity("New Project", name)
        return project
    }

    suspend fun deleteProject(projectId: String) {
        dao.deleteProject(projectId)
    }

    suspend fun recordToolUse(toolId: String) {
        dao.recordToolUse(RecentToolEntity(toolId, System.currentTimeMillis()))
    }

    suspend fun logActivity(title: String, detail: String) {
        dao.insertActivity(
            ActivityLogEntity(
                id = "act_${UUID.randomUUID().toString().take(8)}",
                title = title,
                detail = detail,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    fun calculateLocalStorageBytes(): Long {
        return workspaceRoot.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun clearTempCache(): Long {
        val tempDir = File(workspaceRoot, "Temp").apply { mkdirs() }
        val freed = tempDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        tempDir.deleteRecursively()
        tempDir.mkdirs()
        return freed
    }

    fun uniqueFile(dir: File, desiredName: String): File {
        var candidate = File(dir, desiredName)
        if (!candidate.exists()) return candidate
        val base = desiredName.substringBeforeLast(".")
        val ext = desiredName.substringAfterLast(".", "")
        var idx = 1
        while (candidate.exists()) {
            val next = if (ext.isNotEmpty()) "${base}_$idx.$ext" else "${base}_$idx"
            candidate = File(dir, next)
            idx++
        }
        return candidate
    }

    private fun generateSamplePdf(dest: File) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        val bgPaint = Paint().apply { color = Color.rgb(15, 23, 42) }
        canvas.drawRect(0f, 0f, 595f, 160f, bgPaint)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 28f
            isFakeBoldText = true
            isAntiAlias = true
        }
        canvas.drawText("NEXUS STUDIO", 48f, 75f, titlePaint)

        val subPaint = Paint().apply {
            color = Color.rgb(103, 232, 249)
            textSize = 14f
            isAntiAlias = true
        }
        canvas.drawText("Made by epic_lucifer45 • Offline PDF Workspace Guide", 48f, 110f, subPaint)

        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 14f
            isAntiAlias = true
        }
        val lines = listOf(
            "1. View multi-page PDFs with crisp page rendering.",
            "2. Draw signatures or annotations directly on any page.",
            "3. Merge multiple PDFs into a single clean document.",
            "4. Split specific page ranges into separate files.",
            "5. Compress PDFs locally to reduce file size.",
            "6. Print directly via the Android Print Manager."
        )
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, 48f, 220f + idx * 36f, bodyPaint)
        }
        doc.finishPage(page)
        FileOutputStream(dest).use { doc.writeTo(it) }
        doc.close()
    }

    private fun generateSampleWav(dest: File) {
        val sampleRate = 44100
        val durationSec = 1.5
        val numSamples = (sampleRate * durationSec).toInt()
        val pcm = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val env = (1.0 - t / durationSec).coerceIn(0.0, 1.0)
            val s = 0.25 * env * (sin(2.0 * PI * 440.0 * t) + 0.6 * sin(2.0 * PI * 554.37 * t) + 0.4 * sin(2.0 * PI * 659.25 * t))
            pcm[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcmToWav(dest, pcm, sampleRate, 1)
    }

    companion object {
        fun writePcmToWav(dest: File, samples: ShortArray, sampleRate: Int = 44100, channels: Int = 1) {
            val byteRate = sampleRate * channels * 2
            val dataSize = samples.size * 2
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray())
                putInt(36 + dataSize)
                put("WAVE".toByteArray())
                put("fmt ".toByteArray())
                putInt(16) // PCM chunk size
                putShort(1.toShort()) // PCM format
                putShort(channels.toShort())
                putInt(sampleRate)
                putInt(byteRate)
                putShort((channels * 2).toShort())
                putShort(16.toShort())
                put("data".toByteArray())
                putInt(dataSize)
            }.array()

            FileOutputStream(dest).use { out ->
                out.write(header)
                val buf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
                samples.forEach { buf.putShort(it) }
                out.write(buf.array())
            }
        }
    }
}

private fun WorkspaceFileEntity.toModel() = WorkspaceFile(
    id = id,
    name = name,
    path = path,
    extension = extension,
    category = runCatching { FileCategory.valueOf(categoryName) }.getOrDefault(FileCategory.OTHER),
    sizeBytes = sizeBytes,
    modifiedAt = modifiedAt,
    folder = folder,
    projectId = projectId,
    isFavorite = isFavorite,
    isEditable = isEditable
)

private fun WorkspaceFile.toEntity() = WorkspaceFileEntity(
    id = id,
    name = name,
    path = path,
    extension = extension,
    categoryName = category.name,
    sizeBytes = sizeBytes,
    modifiedAt = modifiedAt,
    folder = folder,
    projectId = projectId,
    isFavorite = isFavorite,
    isEditable = isEditable
)

private fun WorkspaceTabEntity.toModel() = WorkspaceTab(
    tabId = tabId,
    fileId = fileId,
    title = title,
    extension = extension,
    category = runCatching { FileCategory.valueOf(categoryName) }.getOrDefault(FileCategory.OTHER),
    editorTab = StudioTab.entries.firstOrNull { it.id == editorTabId } ?: StudioTab.DOCUMENTS,
    filePath = filePath,
    isPinned = isPinned,
    isDirty = isDirty,
    zoomPercent = zoomPercent,
    lastSavedAt = lastSavedAt,
    orderIndex = orderIndex
)

private fun WorkspaceTab.toEntity() = WorkspaceTabEntity(
    tabId = tabId,
    fileId = fileId,
    title = title,
    extension = extension,
    categoryName = category.name,
    editorTabId = editorTab.id,
    filePath = filePath,
    isPinned = isPinned,
    isDirty = isDirty,
    zoomPercent = zoomPercent,
    lastSavedAt = lastSavedAt,
    orderIndex = orderIndex
)

private fun StudioProjectEntity.toModel() = StudioProject(
    id = id, name = name, description = description, templateType = templateType,
    folderName = folderName, createdAt = createdAt, updatedAt = updatedAt
)

private fun StudioProject.toEntity() = StudioProjectEntity(
    id = id, name = name, description = description, templateType = templateType,
    folderName = folderName, createdAt = createdAt, updatedAt = updatedAt
)
