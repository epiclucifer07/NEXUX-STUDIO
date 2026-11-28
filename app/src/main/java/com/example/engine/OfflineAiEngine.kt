package com.example.engine

import com.example.model.FileCategory
import com.example.model.FormatRegistry
import com.example.model.WorkspaceFile
import com.example.model.WorkspaceTab

/**
 * 100% Offline Local AI Engine.
 * Performs deterministic extractive summarization, code diagnostics, formula suggestions,
 * writing analysis, and file metadata inspection completely on-device without network access.
 */
object OfflineAiEngine {

    fun generateResponse(
        prompt: String,
        activeTab: WorkspaceTab?,
        activeContent: String,
        activeFile: WorkspaceFile?
    ): String {
        val q = prompt.trim().lowercase()

        return when {
            q.contains("summar") || q.contains("tldr") || q.contains("key point") ->
                summarizeContent(activeTab, activeContent, activeFile)

            q.contains("formula") || q.contains("sheet") || q.contains("excel") || q.contains("csv") ->
                assistFormulas(q, activeContent)

            q.contains("code") || q.contains("bug") || q.contains("syntax") || q.contains("explain") ->
                assistCode(activeTab, activeContent, activeFile)

            q.contains("write") || q.contains("tone") || q.contains("grammar") || q.contains("improve") || q.contains("polish") ->
                assistWriting(activeContent)

            q.contains("file") || q.contains("analy") || q.contains("format") || q.contains("convert") ->
                analyzeFile(activeFile, activeContent)

            else -> generalHelp(prompt, activeTab, activeFile, activeContent)
        }
    }

    fun summarizeContent(tab: WorkspaceTab?, content: String, file: WorkspaceFile?): String {
        if (content.isBlank()) {
            return if (file != null) {
                "The active file (${file.name}, ${ToolsEngine.formatFileSize(file.sizeBytes)}) is a ${file.extension} ${file.category.label}. Open a text, Markdown, CSV, or code file for a full extractive summary."
            } else {
                "No active file content to summarize yet. Open a document or paste text into your prompt!"
            }
        }

        val sentences = content
            .replace("\n", ". ")
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim().removePrefix("#").trim() }
            .filter { it.length > 20 }

        val stats = ToolsEngine.countWords(content)
        if (sentences.isEmpty()) {
            return "Document overview (${stats.words} words, ${stats.lines} lines):\n• ${content.take(180)}"
        }

        // Simple TF scoring to rank top 3 informative sentences
        val wordFreq = content.lowercase()
            .split(Regex("\\W+"))
            .filter { it.length > 3 }
            .groupingBy { it }
            .eachCount()

        val ranked = sentences.mapIndexed { idx, s ->
            val score = s.lowercase().split(Regex("\\W+")).sumOf { wordFreq[it] ?: 0 } +
                if (idx == 0) 5 else 0
            idx to score
        }.sortedByDescending { it.second }.take(3).sortedBy { it.first }

        val bullets = ranked.joinToString("\n") { "• ${sentences[it.first]}" }
        val title = tab?.title ?: file?.name ?: "Active Document"
        return "Offline Summary of $title (${stats.words} words, ~${stats.readingMinutes} min read):\n\n$bullets"
    }

    private fun assistFormulas(q: String, content: String): String {
        val sb = StringBuilder()
        sb.appendLine("Local Formula Assistant (Sheets Workspace):")
        sb.appendLine("• Sum a column: =SUM(C2:C10)")
        sb.appendLine("• Average values: =AVG(D2:D10)")
        sb.appendLine("• Highest / Lowest: =MAX(C2:C10) or =MIN(C2:C10)")
        sb.appendLine("• Count numeric entries: =COUNT(C2:C10)")
        sb.appendLine("• Cell arithmetic: =C2-D2 or =B2*C2")

        if (content.contains(",") && content.lines().size > 1) {
            val rows = SpreadsheetEngine.parseTable(content)
            sb.appendLine("\nDetected ${rows.size} rows × ${rows.firstOrNull()?.size ?: 0} columns in your active sheet.")
            if (q.contains("total") || q.contains("sum")) {
                sb.appendLine("Tip: Put `=SUM(C2:C${rows.size})` in the bottom cell of column C.")
            }
        }
        return sb.toString().trim()
    }

    private fun assistCode(tab: WorkspaceTab?, content: String, file: WorkspaceFile?): String {
        val target = content.ifBlank { return "Open a file in the Code workspace or Documents tab so I can analyze its structure locally." }
        val lines = target.lines()
        val ext = file?.extension ?: tab?.extension ?: "CODE"
        val functions = lines.count { it.trim().startsWith("fun ") || it.trim().startsWith("def ") || it.trim().startsWith("function ") }
        val todos = lines.count { it.contains("TODO", ignoreCase = true) || it.contains("FIXME", ignoreCase = true) }
        val openBraces = target.count { it == '{' }
        val closeBraces = target.count { it == '}' }
        val openParens = target.count { it == '(' }
        val closeParens = target.count { it == ')' }

        val issues = mutableListOf<String>()
        if (openBraces != closeBraces) issues.add("Unbalanced curly braces: $openBraces '{' vs $closeBraces '}'.")
        if (openParens != closeParens) issues.add("Unbalanced parentheses: $openParens '(' vs $closeParens ')'.")
        if (todos > 0) issues.add("Found $todos TODO/FIXME markers.")

        val diag = if (issues.isEmpty()) "No bracket or structural syntax issues detected." else issues.joinToString("\n• ", prefix = "• ")
        return "Offline Code Inspection ($ext • ${lines.size} lines, $functions functions):\n$diag"
    }

    private fun assistWriting(content: String): String {
        if (content.isBlank()) {
            return "Writing Assistant Ready:\n• Tip: Lead with a clear 1-sentence takeaway.\n• Keep sentences under 20 words for crisp readability.\n• Open a note or document and ask me to review its tone or clarity!"
        }
        val stats = ToolsEngine.countWords(content)
        val avgWordsPerSentence = if (stats.sentences > 0) stats.words.toFloat() / stats.sentences else stats.words.toFloat()
        val readability = when {
            avgWordsPerSentence <= 14 -> "Crisp & Easy to Read"
            avgWordsPerSentence <= 22 -> "Balanced Professional Tone"
            else -> "Dense — consider splitting long sentences"
        }
        return buildString {
            appendLine("Offline Writing Analysis:")
            appendLine("• Words: ${stats.words} | Sentences: ${stats.sentences} | Read time: ~${stats.readingMinutes} min")
            appendLine("• Style Assessment: $readability (avg ${String.format("%.1f", avgWordsPerSentence)} words/sentence)")
            append("• Quick Tip: Use Markdown `# Headings` and `- Bullet lists` to make key ideas scannable.")
        }
    }

    private fun analyzeFile(file: WorkspaceFile?, content: String): String {
        if (file == null) {
            return "Select or open any file first! I can inspect file size, format compatibility, conversion targets, and content statistics completely offline."
        }
        val targets = FormatRegistry.compatibleTargetsFor(file.extension)
        val targetInfo = if (targets.isEmpty()) "Viewer / Inspector mode" else targets.joinToString(", ")
        return buildString {
            appendLine("Local File Analysis — ${file.name}")
            appendLine("• Category: ${file.category.label} (${file.extension})")
            appendLine("• Size: ${ToolsEngine.formatFileSize(file.sizeBytes)}")
            appendLine("• Recommended Workspace: ${FormatRegistry.targetWorkspaceForExtension(file.extension).title}")
            appendLine("• Compatible Export Formats: $targetInfo")
            if (file.category == FileCategory.AUDIO) {
                append("• Note: Audio workspace stays streamlined to MP3 & WAV.")
            } else if (file.category == FileCategory.VIDEO) {
                append("• Note: Video workspace supports MP4, MKV, MOV, MPEG, and WEBM.")
            } else if (content.isNotBlank()) {
                val stats = ToolsEngine.countWords(content)
                append("• Text Stats: ${stats.words} words across ${stats.lines} lines.")
            }
        }
    }

    private fun generalHelp(prompt: String, tab: WorkspaceTab?, file: WorkspaceFile?, content: String): String {
        val activeName = tab?.title ?: file?.name ?: "none"
        return buildString {
            appendLine("NEXUS AI (100% Offline Local Engine)")
            appendLine("Active tab: $activeName")
            appendLine("\nI can help right now with:")
            appendLine("• \"Summarize this file\" — extractive key takeaways")
            appendLine("• \"Check my code\" — local syntax & bracket diagnostics")
            appendLine("• \"Help with sheet formulas\" — SUM, AVG, MIN, MAX builders")
            appendLine("• \"Improve writing\" — readability & structure feedback")
            append("• \"Analyze file\" — format compatibility & export options")
            if (prompt.length > 10 && content.isNotBlank()) {
                append("\n\nPreview check: Your active file currently has ${ToolsEngine.countWords(content).words} words.")
            }
        }
    }
}
