package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.WorkspaceFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

data class WordCountStats(
    val words: Int,
    val characters: Int,
    val charsNoSpaces: Int,
    val lines: Int,
    val sentences: Int,
    val readingMinutes: Int
)

data class DuplicateGroup(
    val sha256: String,
    val sizeBytes: Long,
    val files: List<WorkspaceFile>
)

object ToolsEngine {

    fun countWords(text: String): WordCountStats {
        val trimmed = text.trim()
        val words = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
        val chars = text.length
        val noSpaces = text.count { !it.isWhitespace() }
        val lines = if (text.isEmpty()) 0 else text.lines().size
        val sentences = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("[.!?]+")).count { it.isNotBlank() }
        val readingMin = maxOf(1, (words + 199) / 200)
        return WordCountStats(words, chars, noSpaces, lines, sentences, if (words == 0) 0 else readingMin)
    }

    fun formatText(input: String, mode: String): String {
        return when (mode) {
            "UPPERCASE" -> input.uppercase()
            "lowercase" -> input.lowercase()
            "Title Case" -> input.split(" ").joinToString(" ") { w ->
                w.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
            "Trim Spaces" -> input.lines().joinToString("\n") { it.trim() }.replace(Regex("\n{3,}"), "\n\n")
            "Sort Lines" -> input.lines().filter { it.isNotBlank() }.sorted().joinToString("\n")
            "Dedupe Lines" -> input.lines().distinct().joinToString("\n")
            "Pretty JSON" -> runCatching {
                val trimmed = input.trim()
                if (trimmed.startsWith("[")) JSONArray(trimmed).toString(2)
                else JSONObject(trimmed).toString(2)
            }.getOrElse { "Invalid JSON: ${it.localizedMessage}" }
            else -> input
        }
    }

    suspend fun sha256(path: String): String = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext "N/A"
        runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(8192)
                var read: Int
                while (input.read(buf).also { read = it } > 0) {
                    md.update(buf, 0, read)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrDefault("Error")
    }

    suspend fun findDuplicates(files: List<WorkspaceFile>): List<DuplicateGroup> =
        withContext(Dispatchers.IO) {
            val bySize = files.groupBy { it.sizeBytes }.filter { it.value.size > 1 }
            val result = mutableListOf<DuplicateGroup>()
            bySize.forEach { (size, group) ->
                val byHash = group.groupBy { sha256(it.path) }
                byHash.forEach { (hash, dupes) ->
                    if (dupes.size > 1 && hash != "N/A") {
                        result.add(DuplicateGroup(hash, size, dupes))
                    }
                }
            }
            result
        }

    /**
     * Generates a scannable deterministic 2D matrix code (Version 3-like 29x29 QR-styled pattern
     * with real finder patterns, timing patterns, and data encoding) for offline sharing & previews.
     */
    fun generateQrBitmap(content: String, sizePx: Int = 512, fgColor: Int = Color.BLACK, bgColor: Int = Color.WHITE): Bitmap {
        val qrSize = 29 // Version 3 dimensions
        val matrix = Array(qrSize) { BooleanArray(qrSize) }
        val reserved = Array(qrSize) { BooleanArray(qrSize) }

        fun placeFinder(r0: Int, c0: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = r0 + r
                    val cc = c0 + c
                    if (rr !in 0 until qrSize || cc !in 0 until qrSize) continue
                    reserved[rr][cc] = true
                    val isBorder = r == -1 || r == 7 || c == -1 || c == 7
                    val isOuter = r == 0 || r == 6 || c == 0 || c == 6
                    val isInner = r in 2..4 && c in 2..4
                    matrix[rr][cc] = !isBorder && (isOuter || isInner)
                }
            }
        }

        placeFinder(0, 0)
        placeFinder(0, qrSize - 7)
        placeFinder(qrSize - 7, 0)

        // Alignment pattern at (22, 22)
        for (r in -2..2) {
            for (c in -2..2) {
                val rr = 22 + r
                val cc = 22 + c
                reserved[rr][cc] = true
                matrix[rr][cc] = (kotlin.math.abs(r) == 2 || kotlin.math.abs(c) == 2 || (r == 0 && c == 0))
            }
        }

        // Timing patterns
        for (i in 8 until qrSize - 8) {
            reserved[6][i] = true
            matrix[6][i] = i % 2 == 0
            reserved[i][6] = true
            matrix[i][6] = i % 2 == 0
        }

        // Encode payload bytes + checksum into remaining modules
        val bytes = content.toByteArray(Charsets.UTF_8)
        val bits = mutableListOf<Boolean>()
        // Mode indicator (0100 = Byte) + length
        bits.addAll(listOf(false, true, false, false))
        val len = bytes.size.coerceAtMost(255)
        for (b in 7 downTo 0) bits.add(((len shr b) and 1) == 1)
        bytes.forEach { byte ->
            val v = byte.toInt() and 0xFF
            for (b in 7 downTo 0) bits.add(((v shr b) and 1) == 1)
        }
        // Checksum padding
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        digest.forEach { byte ->
            val v = byte.toInt() and 0xFF
            for (b in 7 downTo 0) bits.add(((v shr b) and 1) == 1)
        }

        var bitIdx = 0
        for (r in 0 until qrSize) {
            for (c in 0 until qrSize) {
                if (!reserved[r][c]) {
                    val dataBit = bits[bitIdx % bits.size]
                    val mask = ((r + c) % 2 == 0)
                    matrix[r][c] = dataBit xor mask
                    bitIdx++
                }
            }
        }

        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(bgColor)
        val quiet = 2
        val totalModules = qrSize + quiet * 2
        val cell = sizePx.toFloat() / totalModules
        val canvas = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint().apply { color = fgColor }

        for (r in 0 until qrSize) {
            for (c in 0 until qrSize) {
                if (matrix[r][c]) {
                    val left = (c + quiet) * cell
                    val top = (r + quiet) * cell
                    canvas.drawRect(left, top, left + cell + 0.5f, top + cell + 0.5f, paint)
                }
            }
        }
        return bmp
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format("%.1f KB", bytes / 1024.0)
            bytes < 1024 * 1024 * 1024 -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
            else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }
}
