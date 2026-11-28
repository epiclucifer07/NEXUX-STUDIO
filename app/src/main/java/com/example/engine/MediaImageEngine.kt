package com.example.engine

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.Build
import com.example.model.PhotoEditParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object MediaImageEngine {

    suspend fun loadBitmap(path: String, maxDim: Int = 1600): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                file.extension.lowercase() in listOf("heic", "heif", "webp", "gif", "png", "jpg", "jpeg", "bmp")
            ) {
                val source = ImageDecoder.createSource(file)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val w = info.size.width
                    val h = info.size.height
                    if (w > maxDim || h > maxDim) {
                        val scale = maxDim.toFloat() / maxOf(w, h)
                        decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, opts)
                var sample = 1
                while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeFile(path, decodeOpts)
            }
        }.getOrNull()
    }

    fun applyEdits(source: Bitmap, params: PhotoEditParams): Bitmap {
        var working = source

        // 1. Crop aspect ratio
        if (params.cropRatio != "Original") {
            val targetRatio = when (params.cropRatio) {
                "1:1" -> 1f
                "4:3" -> 4f / 3f
                "16:9" -> 16f / 9f
                "3:4" -> 3f / 4f
                else -> working.width.toFloat() / working.height.toFloat()
            }
            val currentRatio = working.width.toFloat() / working.height.toFloat()
            val cropW: Int
            val cropH: Int
            if (currentRatio > targetRatio) {
                cropH = working.height
                cropW = (cropH * targetRatio).toInt().coerceIn(1, working.width)
            } else {
                cropW = working.width
                cropH = (cropW / targetRatio).toInt().coerceIn(1, working.height)
            }
            val x = ((working.width - cropW) / 2).coerceAtLeast(0)
            val y = ((working.height - cropH) / 2).coerceAtLeast(0)
            working = Bitmap.createBitmap(working, x, y, cropW, cropH)
        }

        // 2. Rotate & Flip
        if (params.rotationDeg != 0 || params.flipHorizontal) {
            val matrix = Matrix().apply {
                if (params.rotationDeg != 0) postRotate(params.rotationDeg.toFloat())
                if (params.flipHorizontal) postScale(-1f, 1f)
            }
            working = Bitmap.createBitmap(working, 0, 0, working.width, working.height, matrix, true)
        }

        // 3. Resize if specified
        if (params.resizeWidth > 32 && params.resizeHeight > 32) {
            working = Bitmap.createScaledBitmap(
                working,
                params.resizeWidth.coerceIn(32, 4096),
                params.resizeHeight.coerceIn(32, 4096),
                true
            )
        }

        // 4. ColorMatrix Filter
        val out = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cm = buildColorMatrix(params)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(working, 0f, 0f, paint)
        return out
    }

    private fun buildColorMatrix(params: PhotoEditParams): ColorMatrix {
        val result = ColorMatrix()

        when (params.filterPreset) {
            "B&W" -> result.setSaturation(0f)
            "Vivid" -> result.setSaturation(1.45f)
            "Sepia" -> {
                result.setSaturation(0f)
                val sepia = ColorMatrix(
                    floatArrayOf(
                        1.0f, 0f, 0f, 0f, 28f,
                        0f, 0.92f, 0f, 0f, 16f,
                        0f, 0f, 0.72f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                result.postConcat(sepia)
            }
            "Warm" -> {
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.08f, 0f, 0f, 0f, 10f,
                            0f, 1.02f, 0f, 0f, 4f,
                            0f, 0f, 0.90f, 0f, 0f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            "Cool" -> {
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            0.92f, 0f, 0f, 0f, 0f,
                            0f, 1.0f, 0f, 0f, 4f,
                            0f, 0f, 1.12f, 0f, 14f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        }

        if (params.saturation != 1f && params.filterPreset == "Original") {
            val sat = ColorMatrix().apply { setSaturation(params.saturation) }
            result.postConcat(sat)
        }

        // Contrast & Brightness
        val c = params.contrast
        val b = params.brightness
        val t = (1f - c) / 2f * 255f + b
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(bcMatrix)
        return result
    }

    suspend fun exportBitmap(
        bitmap: Bitmap,
        destFile: File,
        formatExt: String,
        quality: Int = 92
    ): Boolean = withContext(Dispatchers.IO) {
        destFile.parentFile?.mkdirs()
        val ext = formatExt.uppercase()
        runCatching {
            if (ext == "PDF") {
                val doc = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
                val page = doc.startPage(pageInfo)
                page.canvas.drawBitmap(bitmap, 0f, 0f, null)
                doc.finishPage(page)
                FileOutputStream(destFile).use { doc.writeTo(it) }
                doc.close()
                true
            } else {
                val compressFormat = when (ext) {
                    "JPG", "JPEG" -> Bitmap.CompressFormat.JPEG
                    "WEBP" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Bitmap.CompressFormat.WEBP_LOSSY
                    } else {
                        @Suppress("DEPRECATION")
                        Bitmap.CompressFormat.WEBP
                    }
                    else -> Bitmap.CompressFormat.PNG
                }
                FileOutputStream(destFile).use { out ->
                    bitmap.compress(compressFormat, quality.coerceIn(10, 100), out)
                }
                true
            }
        }.getOrDefault(false)
    }

    suspend fun compressImageToSize(
        sourcePath: String,
        destFile: File,
        quality: Int,
        maxDimension: Int = 1920
    ): Boolean = withContext(Dispatchers.IO) {
        val bmp = loadBitmap(sourcePath, maxDimension) ?: return@withContext false
        val targetExt = destFile.extension.uppercase().let { if (it in listOf("PNG", "WEBP")) it else "JPG" }
        exportBitmap(bmp, destFile, targetExt, quality)
    }
}
