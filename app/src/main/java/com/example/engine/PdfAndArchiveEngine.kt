package com.example.engine

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object PdfAndArchiveEngine {

    suspend fun getPdfPageCount(path: String): Int = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext 0
        runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        }.getOrDefault(0)
    }

    suspend fun renderPdfPage(path: String, pageIndex: Int, scaleWidth: Int = 1080): Bitmap? =
        withContext(Dispatchers.IO) {
            val file = File(path)
            if (!file.exists()) return@withContext null
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex !in 0 until renderer.pageCount) return@withContext null
                        renderer.openPage(pageIndex).use { page ->
                            val ratio = page.height.toFloat() / page.width.coerceAtLeast(1)
                            val targetW = scaleWidth.coerceIn(360, 1800)
                            val targetH = (targetW * ratio).toInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        }
                    }
                }
            }.getOrNull()
        }

    suspend fun createPdfFromText(title: String, body: String, destFile: File): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val doc = PdfDocument()
                val pageWidth = 595
                val pageHeight = 842
                val margin = 44f
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(15, 23, 42)
                    textSize = 20f
                    isFakeBoldText = true
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(51, 65, 85)
                    textSize = 12.5f
                }

                val lines = wrapText(body, bodyPaint, pageWidth - margin * 2)
                var lineIdx = 0
                var pageNum = 1
                while (lineIdx < lines.size || pageNum == 1) {
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                    val page = doc.startPage(pageInfo)
                    var y = 60f
                    if (pageNum == 1) {
                        page.canvas.drawText(title, margin, y, titlePaint)
                        y += 32f
                    }
                    while (lineIdx < lines.size && y < pageHeight - 48f) {
                        page.canvas.drawText(lines[lineIdx], margin, y, bodyPaint)
                        y += 19f
                        lineIdx++
                    }
                    doc.finishPage(page)
                    pageNum++
                    if (lineIdx >= lines.size) break
                }
                destFile.parentFile?.mkdirs()
                FileOutputStream(destFile).use { doc.writeTo(it) }
                doc.close()
                true
            }.getOrDefault(false)
        }

    suspend fun burnAnnotationToPdf(
        sourcePdfPath: String,
        pageIndex: Int,
        strokes: List<List<Pair<Float, Float>>>,
        noteText: String,
        destFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        val src = File(sourcePdfPath)
        if (!src.exists()) return@withContext false
        runCatching {
            ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val outDoc = PdfDocument()
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val w = page.width
                            val h = page.height
                            val bmp = Bitmap.createBitmap(w * 2, h * 2, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                            val outInfo = PdfDocument.PageInfo.Builder(w, h, i + 1).create()
                            val outPage = outDoc.startPage(outInfo)
                            val canvas = outPage.canvas
                            canvas.drawBitmap(bmp, null, Rect(0, 0, w, h), null)

                            if (i == pageIndex) {
                                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = Color.rgb(79, 70, 229)
                                    strokeWidth = 3f
                                    style = Paint.Style.STROKE
                                    strokeCap = Paint.Cap.ROUND
                                    strokeJoin = Paint.Join.ROUND
                                }
                                strokes.forEach { pts ->
                                    if (pts.size > 1) {
                                        val path = Path()
                                        path.moveTo(pts[0].first * w, pts[0].second * h)
                                        for (p in 1 until pts.size) {
                                            path.lineTo(pts[p].first * w, pts[p].second * h)
                                        }
                                        canvas.drawPath(path, strokePaint)
                                    }
                                }
                                if (noteText.isNotBlank()) {
                                    val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = Color.rgb(225, 29, 72)
                                        textSize = 12f
                                        isFakeBoldText = true
                                    }
                                    canvas.drawText(noteText, 32f, h - 32f, notePaint)
                                }
                            }
                            outDoc.finishPage(outPage)
                        }
                    }
                    destFile.parentFile?.mkdirs()
                    FileOutputStream(destFile).use { outDoc.writeTo(it) }
                    outDoc.close()
                }
            }
            true
        }.getOrDefault(false)
    }

    suspend fun mergePdfs(sourcePaths: List<String>, destFile: File): Boolean =
        withContext(Dispatchers.IO) {
            if (sourcePaths.isEmpty()) return@withContext false
            runCatching {
                val outDoc = PdfDocument()
                var pageCounter = 1
                for (path in sourcePaths) {
                    val f = File(path)
                    if (!f.exists()) continue
                    ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            for (i in 0 until renderer.pageCount) {
                                renderer.openPage(i).use { page ->
                                    val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                                    bmp.eraseColor(Color.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                    val info = PdfDocument.PageInfo.Builder(page.width, page.height, pageCounter++).create()
                                    val outPage = outDoc.startPage(info)
                                    outPage.canvas.drawBitmap(bmp, null, Rect(0, 0, page.width, page.height), null)
                                    outDoc.finishPage(outPage)
                                }
                            }
                        }
                    }
                }
                if (pageCounter == 1) {
                    outDoc.close()
                    return@withContext false
                }
                destFile.parentFile?.mkdirs()
                FileOutputStream(destFile).use { outDoc.writeTo(it) }
                outDoc.close()
                true
            }.getOrDefault(false)
        }

    suspend fun splitPdf(
        sourcePath: String,
        fromPage1Based: Int,
        toPage1Based: Int,
        destFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        val src = File(sourcePath)
        if (!src.exists()) return@withContext false
        runCatching {
            ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val startIdx = (fromPage1Based - 1).coerceIn(0, renderer.pageCount - 1)
                    val endIdx = (toPage1Based - 1).coerceIn(startIdx, renderer.pageCount - 1)
                    val outDoc = PdfDocument()
                    var num = 1
                    for (i in startIdx..endIdx) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val info = PdfDocument.PageInfo.Builder(page.width, page.height, num++).create()
                            val outPage = outDoc.startPage(info)
                            outPage.canvas.drawBitmap(bmp, null, Rect(0, 0, page.width, page.height), null)
                            outDoc.finishPage(outPage)
                        }
                    }
                    destFile.parentFile?.mkdirs()
                    FileOutputStream(destFile).use { outDoc.writeTo(it) }
                    outDoc.close()
                }
            }
            true
        }.getOrDefault(false)
    }

    suspend fun compressPdf(sourcePath: String, destFile: File, scaleFactor: Float = 0.7f): Boolean =
        withContext(Dispatchers.IO) {
            val src = File(sourcePath)
            if (!src.exists()) return@withContext false
            runCatching {
                ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val outDoc = PdfDocument()
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val w = (page.width * scaleFactor).toInt().coerceAtLeast(240)
                                val h = (page.height * scaleFactor).toInt().coerceAtLeast(320)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
                                bmp.eraseColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                val info = PdfDocument.PageInfo.Builder(page.width, page.height, i + 1).create()
                                val outPage = outDoc.startPage(info)
                                outPage.canvas.drawBitmap(bmp, null, Rect(0, 0, page.width, page.height), null)
                                outDoc.finishPage(outPage)
                            }
                        }
                        destFile.parentFile?.mkdirs()
                        FileOutputStream(destFile).use { outDoc.writeTo(it) }
                        outDoc.close()
                    }
                }
                true
            }.getOrDefault(false)
        }

    fun printPdf(context: Context, pdfPath: String, jobName: String) {
        val file = File(pdfPath)
        if (!file.exists()) return
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                runCatching {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure {
                    callback.onWriteFailed(it.localizedMessage)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    suspend fun extractZip(zipPath: String, outputDir: File): List<File> = withContext(Dispatchers.IO) {
        val extracted = mutableListOf<File>()
        outputDir.mkdirs()
        runCatching {
            ZipInputStream(FileInputStream(zipPath)).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    val safeName = File(entry.name).name
                    if (!entry.isDirectory && safeName.isNotBlank()) {
                        val outFile = File(outputDir, safeName)
                        FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                        extracted.add(outFile)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        extracted
    }

    suspend fun createZip(sourcePaths: List<String>, destZip: File): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            destZip.parentFile?.mkdirs()
            ZipOutputStream(FileOutputStream(destZip)).use { zos ->
                sourcePaths.forEach { path ->
                    val f = File(path)
                    if (f.exists() && f.isFile) {
                        zos.putNextEntry(ZipEntry(f.name))
                        FileInputStream(f).use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        text.lines().forEach { paragraph ->
            if (paragraph.isBlank()) {
                result.add("")
            } else {
                var current = ""
                paragraph.split(" ").forEach { word ->
                    val test = if (current.isEmpty()) word else "$current $word"
                    if (paint.measureText(test) <= maxWidth) {
                        current = test
                    } else {
                        if (current.isNotEmpty()) result.add(current)
                        current = word
                    }
                }
                if (current.isNotEmpty()) result.add(current)
            }
        }
        return result
    }
}
