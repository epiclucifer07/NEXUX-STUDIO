package com.example

import com.example.engine.ToolsEngine
import com.example.model.FileCategory
import com.example.model.FormatRegistry
import com.example.model.StudioCatalog
import com.example.model.StudioTab
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class RepositoryAndThemeModelsTest {

    @Test
    fun `studio exposes all 16 dedicated tabs and 16 tools`() {
        assertEquals(16, StudioTab.entries.size)
        assertEquals(16, StudioCatalog.TOOLS.size)
        assertEquals(8, StudioCatalog.TEMPLATES.size)
    }

    @Test
    fun `cream brown light and dark espresso extension badges remain distinct`() {
        FileCategory.entries.forEach { category ->
            assertNotEquals(category.badgeBgColor(false), category.badgeBgColor(true))
            assertNotEquals(category.badgeBgColor(false), category.badgeTextColor(false))
            assertNotEquals(category.badgeBgColor(true), category.badgeTextColor(true))
        }
    }

    @Test
    fun `tools engine formats text and hashes files deterministically`() = runBlocking {
        assertEquals("Nexus Studio", ToolsEngine.formatText("nexus studio", "Title Case"))
        assertEquals("a\nb", ToolsEngine.formatText("b\na\na", "Sort Lines").lines().distinct().joinToString("\n"))

        val temp = File.createTempFile("nexus_hash_", ".txt")
        try {
            temp.writeText("epiclucifer07-nexus-offline")
            val hash1 = ToolsEngine.sha256(temp.absolutePath)
            val hash2 = ToolsEngine.sha256(temp.absolutePath)
            assertEquals(64, hash1.length)
            assertEquals(hash1, hash2)
        } finally {
            temp.delete()
        }
    }

    @Test
    fun `format registry detects broad image and code formats`() {
        listOf("JPG", "PNG", "WEBP", "GIF", "SVG", "BMP", "TIFF", "ICO", "HEIC").forEach { ext ->
            assertEquals(FileCategory.IMAGE, FormatRegistry.detectCategory(ext))
        }
        listOf("PY", "JS", "TS", "JSON", "YAML", "SQL", "KT").forEach { ext ->
            assertEquals(FileCategory.CODE, FormatRegistry.detectCategory(ext))
        }
    }
}
