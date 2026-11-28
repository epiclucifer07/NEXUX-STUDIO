package com.example.engine

import kotlin.math.max
import kotlin.math.min

object SpreadsheetEngine {

    fun parseTable(raw: String, isTsv: Boolean = false): List<List<String>> {
        val delimiter = if (isTsv) '\t' else ','
        val rows = raw.lines()
            .filter { it.isNotEmpty() }
            .map { parseRow(it, delimiter) }
        if (rows.isEmpty()) {
            return List(6) { List(5) { "" } }
        }
        val maxCols = max(5, rows.maxOf { it.size })
        return rows.map { row ->
            if (row.size < maxCols) row + List(maxCols - row.size) { "" } else row
        }
    }

    fun serializeTable(grid: List<List<String>>, isTsv: Boolean = false): String {
        val sep = if (isTsv) "\t" else ","
        return grid.joinToString("\n") { row ->
            row.joinToString(sep) { cell ->
                if (!isTsv && (cell.contains(',') || cell.contains('"'))) {
                    "\"${cell.replace("\"", "\"\"")}\""
                } else {
                    cell
                }
            }
        }
    }

    fun evaluateCell(grid: List<List<String>>, rowIdx: Int, colIdx: Int, depth: Int = 0): String {
        if (depth > 8) return "#REF!"
        val raw = grid.getOrNull(rowIdx)?.getOrNull(colIdx)?.trim() ?: return ""
        if (!raw.startsWith("=")) return raw

        val expr = raw.substring(1).trim().uppercase()
        return runCatching {
            when {
                expr.startsWith("SUM(") && expr.endsWith(")") -> {
                    val vals = extractRangeValues(grid, expr.removeSurrounding("SUM(", ")"), depth + 1)
                    formatNumber(vals.sum())
                }
                expr.startsWith("AVG(") && expr.endsWith(")") -> {
                    val vals = extractRangeValues(grid, expr.removeSurrounding("AVG(", ")"), depth + 1)
                    if (vals.isEmpty()) "0" else formatNumber(vals.average())
                }
                expr.startsWith("MIN(") && expr.endsWith(")") -> {
                    val vals = extractRangeValues(grid, expr.removeSurrounding("MIN(", ")"), depth + 1)
                    formatNumber(vals.minOrNull() ?: 0.0)
                }
                expr.startsWith("MAX(") && expr.endsWith(")") -> {
                    val vals = extractRangeValues(grid, expr.removeSurrounding("MAX(", ")"), depth + 1)
                    formatNumber(vals.maxOrNull() ?: 0.0)
                }
                expr.startsWith("COUNT(") && expr.endsWith(")") -> {
                    val vals = extractRangeValues(grid, expr.removeSurrounding("COUNT(", ")"), depth + 1)
                    vals.size.toString()
                }
                else -> evaluateSimpleArithmetic(grid, expr, depth + 1)
            }
        }.getOrDefault("#ERR")
    }

    private fun extractRangeValues(grid: List<List<String>>, rangeStr: String, depth: Int): List<Double> {
        val parts = rangeStr.split(":")
        if (parts.size == 2) {
            val start = parseCellRef(parts[0].trim()) ?: return emptyList()
            val end = parseCellRef(parts[1].trim()) ?: return emptyList()
            val out = mutableListOf<Double>()
            for (r in min(start.first, end.first)..max(start.first, end.first)) {
                for (c in min(start.second, end.second)..max(start.second, end.second)) {
                    evaluateCell(grid, r, c, depth).toDoubleOrNull()?.let { out.add(it) }
                }
            }
            return out
        }
        return rangeStr.split(",").mapNotNull { token ->
            val ref = parseCellRef(token.trim())
            if (ref != null) {
                evaluateCell(grid, ref.first, ref.second, depth).toDoubleOrNull()
            } else {
                token.trim().toDoubleOrNull()
            }
        }
    }

    private fun evaluateSimpleArithmetic(grid: List<List<String>>, expr: String, depth: Int): String {
        val op = listOf('+', '-', '*', '/').firstOrNull { expr.contains(it) } ?: run {
            val ref = parseCellRef(expr)
            return if (ref != null) evaluateCell(grid, ref.first, ref.second, depth) else expr
        }
        val pieces = expr.split(op, limit = 2)
        if (pieces.size != 2) return "#ERR"
        val left = resolveOperand(grid, pieces[0].trim(), depth) ?: return "#ERR"
        val right = resolveOperand(grid, pieces[1].trim(), depth) ?: return "#ERR"
        val res = when (op) {
            '+' -> left + right
            '-' -> left - right
            '*' -> left * right
            '/' -> if (right == 0.0) return "#DIV/0!" else left / right
            else -> 0.0
        }
        return formatNumber(res)
    }

    private fun resolveOperand(grid: List<List<String>>, token: String, depth: Int): Double? {
        val ref = parseCellRef(token)
        return if (ref != null) {
            evaluateCell(grid, ref.first, ref.second, depth).toDoubleOrNull()
        } else {
            token.toDoubleOrNull()
        }
    }

    private fun parseCellRef(ref: String): Pair<Int, Int>? {
        val clean = ref.trim().uppercase()
        if (clean.length < 2) return null
        val colChar = clean[0]
        if (colChar !in 'A'..'Z') return null
        val rowNum = clean.substring(1).toIntOrNull() ?: return null
        return (rowNum - 1) to (colChar - 'A')
    }

    private fun formatNumber(v: Double): String {
        return if (v % 1.0 == 0.0) v.toLong().toString() else String.format("%.2f", v)
    }

    private fun parseRow(line: String, delimiter: Char): List<String> {
        val cells = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    cells.add(sb.toString().trim())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        cells.add(sb.toString().trim())
        return cells
    }
}
