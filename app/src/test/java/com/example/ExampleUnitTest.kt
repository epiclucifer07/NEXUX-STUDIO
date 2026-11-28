package com.example

import com.example.engine.OfflineAiEngine
import com.example.engine.SpreadsheetEngine
import com.example.engine.ToolsEngine
import com.example.model.FormatRegistry
import com.example.model.StudioTab
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `audio format registry contains only MP3 and WAV`() {
        assertEquals(listOf("MP3", "WAV"), FormatRegistry.AUDIO_FORMATS)
        assertFalse("FLAC" in FormatRegistry.AUDIO_FORMATS)
        assertFalse("OGG" in FormatRegistry.AUDIO_FORMATS)
        assertFalse("AAC" in FormatRegistry.AUDIO_FORMATS)
        assertFalse("M4A" in FormatRegistry.AUDIO_FORMATS)
    }

    @Test
    fun `video format registry prioritizes only five formats`() {
        assertEquals(listOf("MP4", "MKV", "MOV", "MPEG", "WEBM"), FormatRegistry.VIDEO_FORMATS)
    }

    @Test
    fun `universal format routing maps files to dedicated workspaces`() {
        assertEquals(StudioTab.AUDIO, FormatRegistry.targetWorkspaceForExtension("mp3"))
        assertEquals(StudioTab.AUDIO, FormatRegistry.targetWorkspaceForExtension("wav"))
        assertEquals(StudioTab.VIDEO, FormatRegistry.targetWorkspaceForExtension("mkv"))
        assertEquals(StudioTab.PDF, FormatRegistry.targetWorkspaceForExtension("pdf"))
        assertEquals(StudioTab.PHOTOS, FormatRegistry.targetWorkspaceForExtension("heic"))
        assertEquals(StudioTab.SHEETS, FormatRegistry.targetWorkspaceForExtension("csv"))
        assertEquals(StudioTab.SLIDES, FormatRegistry.targetWorkspaceForExtension("pptx"))
        assertEquals(StudioTab.CODE, FormatRegistry.targetWorkspaceForExtension("py"))
    }

    @Test
    fun `spreadsheet engine evaluates SUM AVG and arithmetic`() {
        val csv = """
            Item,Qty,Price,Total
            Pen,2,5,=B2*C2
            Book,3,10,=B3*C3
            Sum,,,=SUM(D2:D3)
            Avg,,,=AVG(D2:D3)
        """.trimIndent()
        val grid = SpreadsheetEngine.parseTable(csv)
        assertEquals("10", SpreadsheetEngine.evaluateCell(grid, 1, 3))
        assertEquals("30", SpreadsheetEngine.evaluateCell(grid, 2, 3))
        assertEquals("40", SpreadsheetEngine.evaluateCell(grid, 3, 3))
        assertEquals("20", SpreadsheetEngine.evaluateCell(grid, 4, 3))
    }

    @Test
    fun `tools and offline ai engines process text locally`() {
        val stats = ToolsEngine.countWords("Hello NEXUS Studio. Offline editing works great!")
        assertEquals(7, stats.words)
        assertEquals(2, stats.sentences)

        val summary = OfflineAiEngine.summarizeContent(
            tab = null,
            content = "# Guide\nNEXUS Studio runs locally on your device. It supports documents, spreadsheets, photos, audio, and video.",
            file = null
        )
        assertTrue(summary.contains("Offline Summary"))
    }
}
