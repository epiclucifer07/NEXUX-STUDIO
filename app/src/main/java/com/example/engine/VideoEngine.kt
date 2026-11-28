package com.example.engine

import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import com.example.model.FormatRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

data class VideoInspectionResult(
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val codecSummary: String,
    val isCompatible: Boolean,
    val compatibilityExplanation: String,
    val thumbnails: List<Bitmap>
)

/**
 * Video Engine focused strictly on the 5 primary formats: MP4, MKV, MOV, MPEG, WEBM.
 */
object VideoEngine {

    suspend fun inspectVideo(path: String): VideoInspectionResult = withContext(Dispatchers.IO) {
        val file = File(path)
        val ext = file.extension.uppercase()
        if (!file.exists()) {
            return@withContext VideoInspectionResult(
                0L, 0, 0, "Missing file", false,
                "The video file could not be found on local storage.", emptyList()
            )
        }
        if (ext !in FormatRegistry.VIDEO_FORMATS) {
            return@withContext VideoInspectionResult(
                0L, 0, 0, "Unsupported container ($ext)", false,
                "NEXUS Studio Video supports MP4, MKV, MOV, MPEG, and WEBM.", emptyList()
            )
        }

        val retriever = MediaMetadataRetriever()
        var duration = 0L
        var width = 0
        var height = 0
        val thumbs = mutableListOf<Bitmap>()

        runCatching {
            retriever.setDataSource(path)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0

            if (duration > 0) {
                val frameCount = 5
                for (i in 0 until frameCount) {
                    val timeUs = (duration * 1000L) * i / frameCount
                    retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let {
                        thumbs.add(Bitmap.createScaledBitmap(it, 160, 90, true))
                    }
                }
            }
        }
        runCatching { retriever.release() }

        val extractor = MediaExtractor()
        val codecs = mutableListOf<String>()
        var hasVideoTrack = false
        runCatching {
            extractor.setDataSource(path)
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: "unknown"
                codecs.add(mime)
                if (mime.startsWith("video/")) hasVideoTrack = true
            }
        }
        runCatching { extractor.release() }

        val codecStr = if (codecs.isEmpty()) "$ext container" else codecs.joinToString(" • ")
        val compatible = when {
            !hasVideoTrack && codecs.isEmpty() -> false
            ext == "MPEG" -> false
            else -> true
        }
        val note = when {
            !hasVideoTrack && codecs.isEmpty() ->
                "Codec compatibility issue: Android MediaExtractor could not read tracks in this $ext file. Try re-encoding to H.264 MP4."
            ext == "MPEG" ->
                "MPEG-1/MPEG-2 containers often use legacy codecs not natively writable by Android MediaMuxer. Preview works if codec is installed; export to MP4 requires H.264/AAC."
            ext in listOf("MKV", "WEBM") ->
                "$ext playback supported. Direct lossless trim/remux works best with MP4 (H.264/AAC) or WEBM (VP8/VP9/Opus)."
            else ->
                "Compatible $ext stream ready for playback, timeline trim, and local export."
        }

        VideoInspectionResult(
            durationMs = duration,
            width = width,
            height = height,
            codecSummary = codecStr,
            isCompatible = compatible,
            compatibilityExplanation = note,
            thumbnails = thumbs
        )
    }

    suspend fun trimOrRemuxVideo(
        sourcePath: String,
        destFile: File,
        startMs: Long,
        endMs: Long
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetExt = destFile.extension.uppercase()
        if (targetExt !in FormatRegistry.VIDEO_FORMATS) {
            return@withContext Result.failure(Exception("Target must be MP4, MKV, MOV, MPEG, or WEBM."))
        }
        if (targetExt in listOf("MKV", "MOV", "MPEG")) {
            return@withContext Result.failure(
                Exception(
                    "Direct on-device muxing to $targetExt is not supported by Android MediaMuxer. " +
                        "Please select MP4 (H.264/AAC) or WEBM (VP8/VP9) for local trim/export."
                )
            )
        }

        val extractor = MediaExtractor()
        return@withContext runCatching {
            extractor.setDataSource(sourcePath)
            val muxerFormat = if (targetExt == "WEBM") {
                MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
            } else {
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            }
            destFile.parentFile?.mkdirs()
            val muxer = MediaMuxer(destFile.absolutePath, muxerFormat)
            val indexMap = HashMap<Int, Int>()
            var maxBufferSize = 256 * 1024

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    val dstIndex = muxer.addTrack(format)
                    indexMap[i] = dstIndex
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        maxBufferSize = maxOf(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                    }
                }
            }

            if (indexMap.isEmpty()) {
                muxer.release()
                extractor.release()
                throw IllegalStateException("No compatible audio/video tracks found for $targetExt muxing.")
            }

            muxer.start()
            val buffer = ByteBuffer.allocate(maxBufferSize)
            val info = MediaCodec.BufferInfo()
            val startUs = startMs * 1000L
            val endUs = endMs * 1000L
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            while (true) {
                val trackIndex = extractor.sampleTrackIndex
                if (trackIndex < 0) break
                val sampleTime = extractor.sampleTime
                if (endUs > startUs && sampleTime > endUs) break

                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                val dstIdx = indexMap[trackIndex]
                if (dstIdx != null && sampleTime >= startUs) {
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = sampleTime - startUs
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstIdx, buffer, info)
                }
                extractor.advance()
            }

            muxer.stop()
            muxer.release()
            extractor.release()
            destFile
        }.onFailure {
            runCatching { extractor.release() }
        }
    }
}
