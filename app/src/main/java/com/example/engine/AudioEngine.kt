package com.example.engine

import android.annotation.SuppressLint
import android.media.*
import com.example.data.LocalWorkspaceRepository
import kotlinx.coroutines.*
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.min

/**
 * Minimal Audio Engine supporting ONLY MP3 and WAV formats.
 */
class AudioEngine {
    private var mediaPlayer: MediaPlayer? = null
    private var audioRecord: AudioRecord? = null
    private var recordJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun play(
        path: String,
        volume: Float = 1f,
        onProgress: (Long, Long) -> Unit,
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    ) {
        stopPlayback()
        val file = File(path)
        if (!file.exists()) {
            onError("Audio file not found.")
            return
        }
        val ext = file.extension.uppercase()
        if (ext !in listOf("MP3", "WAV")) {
            onError("Only MP3 and WAV audio files are supported in the Audio workspace.")
            return
        }
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(path)
                setVolume(volume, volume)
                prepare()
                start()
                setOnCompletionListener {
                    onCompleted()
                }
            }
            mediaPlayer = mp
            scope.launch {
                while (mediaPlayer != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                    val dur = runCatching { mp.duration.toLong() }.getOrDefault(0L)
                    withContext(Dispatchers.Main) {
                        onProgress(pos, dur)
                    }
                    delay(120)
                }
            }
        }.onFailure {
            onError("Unable to play $ext file: ${it.localizedMessage ?: "Unsupported encoding"}")
        }
    }

    fun pause() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        }
    }

    fun resume() {
        runCatching {
            mediaPlayer?.start()
        }
    }

    fun setVolume(volume: Float) {
        runCatching {
            mediaPlayer?.setVolume(volume.coerceIn(0f, 1.5f), volume.coerceIn(0f, 1.5f))
        }
    }

    fun seekTo(ms: Long) {
        runCatching {
            mediaPlayer?.seekTo(ms.toInt())
        }
    }

    fun stopPlayback() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    @SuppressLint("MissingPermission")
    fun startRecordingWav(
        outputFile: File,
        onLiveLevel: (Float) -> Unit,
        onError: (String) -> Unit
    ) {
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
        recordJob?.cancel()
        recordJob = null
        val sampleRate = 44100
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            onError("Device microphone buffer unavailable.")
            return
        }
        runCatching {
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                onError("Microphone initialization failed. Check permission.")
                return
            }
            audioRecord = recorder
            recorder.startRecording()

            recordJob = scope.launch {
                val samples = mutableListOf<Short>()
                val buf = ShortArray(minBuf / 2)
                while (isActive && audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) {
                        var peak = 0
                        for (i in 0 until read) {
                            samples.add(buf[i])
                            val a = abs(buf[i].toInt())
                            if (a > peak) peak = a
                        }
                        val norm = (peak / 32767f).coerceIn(0f, 1f)
                        withContext(Dispatchers.Main) { onLiveLevel(norm) }
                    }
                }
                outputFile.parentFile?.mkdirs()
                LocalWorkspaceRepository.writePcmToWav(outputFile, samples.toShortArray(), sampleRate, 1)
            }
        }.onFailure {
            onError("Recording failed: ${it.localizedMessage}")
        }
    }

    suspend fun stopRecording() {
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
        recordJob?.join()
        recordJob = null
    }

    companion object {
        suspend fun extractWaveform(path: String, bars: Int = 64): Pair<Long, List<Float>> =
            withContext(Dispatchers.IO) {
                val file = File(path)
                if (!file.exists()) return@withContext 0L to List(bars) { 0.1f }

                val retriever = MediaMetadataRetriever()
                val durationMs = runCatching {
                    retriever.setDataSource(path)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                }.getOrDefault(0L).also { runCatching { retriever.release() } }

                if (file.extension.equals("wav", ignoreCase = true) && file.length() > 44) {
                    val samples = readWavPcmSamples(file)
                    if (samples.isNotEmpty()) {
                        val step = (samples.size / bars).coerceAtLeast(1)
                        val wave = (0 until bars).map { b ->
                            val start = b * step
                            val end = min(start + step, samples.size)
                            var maxAmp = 0
                            for (i in start until end) {
                                val v = abs(samples[i].toInt())
                                if (v > maxAmp) maxAmp = v
                            }
                            (maxAmp / 32767f).coerceIn(0.08f, 1f)
                        }
                        return@withContext durationMs to wave
                    }
                }

                // Fallback deterministic envelope from MP3 bytes for clean waveform visualization
                val bytes = runCatching { file.readBytes() }.getOrDefault(ByteArray(0))
                if (bytes.isEmpty()) return@withContext durationMs to List(bars) { 0.15f }
                val step = (bytes.size / bars).coerceAtLeast(1)
                val wave = (0 until bars).map { b ->
                    val idx = (b * step).coerceAtMost(bytes.lastIndex)
                    val v = abs(bytes[idx].toInt()) / 128f
                    v.coerceIn(0.12f, 0.95f)
                }
                durationMs to wave
            }

        fun readWavPcmSamples(file: File): ShortArray {
            if (!file.exists() || file.length() <= 44) return ShortArray(0)
            return runCatching {
                val bytes = file.readBytes()
                val dataOffset = 44
                val count = (bytes.size - dataOffset) / 2
                val buf = ByteBuffer.wrap(bytes, dataOffset, count * 2).order(ByteOrder.LITTLE_ENDIAN)
                ShortArray(count) { buf.short }
            }.getOrDefault(ShortArray(0))
        }

        suspend fun processWavEdit(
            sourcePath: String,
            destFile: File,
            trimStart: Float,
            trimEnd: Float,
            cutMiddle: Boolean = false,
            volumeGain: Float = 1f,
            fadeIn: Boolean = false,
            fadeOut: Boolean = false
        ): Result<File> = withContext(Dispatchers.IO) {
            val src = File(sourcePath)
            if (!src.exists()) return@withContext Result.failure(Exception("Source audio missing."))

            val pcm: ShortArray = if (src.extension.equals("wav", ignoreCase = true)) {
                readWavPcmSamples(src)
            } else {
                decodeToMonoPcm16(sourcePath)
                    ?: return@withContext Result.failure(
                        Exception("Could not decode ${src.extension.uppercase()} to PCM on this device.")
                    )
            }

            if (pcm.isEmpty()) return@withContext Result.failure(Exception("Audio contains no samples."))

            val startIdx = (trimStart.coerceIn(0f, 0.95f) * pcm.size).toInt()
            val endIdx = (trimEnd.coerceIn(trimStart + 0.02f, 1f) * pcm.size).toInt().coerceAtMost(pcm.size)

            val sliced = if (cutMiddle) {
                val left = pcm.copyOfRange(0, startIdx)
                val right = pcm.copyOfRange(endIdx, pcm.size)
                left + right
            } else {
                pcm.copyOfRange(startIdx, endIdx)
            }

            val fadeSamples = min(44100 / 2, sliced.size / 4)
            val processed = ShortArray(sliced.size) { i ->
                var gain = volumeGain
                if (fadeIn && fadeSamples > 0 && i < fadeSamples) {
                    gain *= i.toFloat() / fadeSamples
                }
                if (fadeOut && fadeSamples > 0 && i >= sliced.size - fadeSamples) {
                    gain *= (sliced.size - i).toFloat() / fadeSamples
                }
                (sliced[i] * gain).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }

            destFile.parentFile?.mkdirs()
            LocalWorkspaceRepository.writePcmToWav(destFile, processed, 44100, 1)
            Result.success(destFile)
        }

        suspend fun mergeAudioFilesToWav(
            paths: List<String>,
            destFile: File
        ): Result<File> = withContext(Dispatchers.IO) {
            val combined = mutableListOf<Short>()
            for (path in paths) {
                val f = File(path)
                val samples = if (f.extension.equals("wav", true)) {
                    readWavPcmSamples(f)
                } else {
                    decodeToMonoPcm16(path) ?: return@withContext Result.failure(
                        Exception("Failed to decode ${f.name} for merging.")
                    )
                }
                samples.forEach { combined.add(it) }
            }
            if (combined.isEmpty()) return@withContext Result.failure(Exception("No valid audio samples to merge."))
            destFile.parentFile?.mkdirs()
            LocalWorkspaceRepository.writePcmToWav(destFile, combined.toShortArray(), 44100, 1)
            Result.success(destFile)
        }

        private fun decodeToMonoPcm16(path: String): ShortArray? {
            return runCatching {
                val extractor = MediaExtractor()
                extractor.setDataSource(path)
                var trackIdx = -1
                var format: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val f = extractor.getTrackFormat(i)
                    if (f.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) {
                        trackIdx = i
                        format = f
                        break
                    }
                }
                if (trackIdx < 0 || format == null) {
                    extractor.release()
                    return null
                }
                extractor.selectTrack(trackIdx)
                val mime = format.getString(MediaFormat.KEY_MIME)!!
                val codec = MediaCodec.createDecoderByType(mime)
                codec.configure(format, null, null, 0)
                codec.start()

                val outputSamples = mutableListOf<Short>()
                val info = MediaCodec.BufferInfo()
                var sawInputEOS = false
                var sawOutputEOS = false

                while (!sawOutputEOS) {
                    if (!sawInputEOS) {
                        val inIdx = codec.dequeueInputBuffer(5000)
                        if (inIdx >= 0) {
                            val buf = codec.getInputBuffer(inIdx)!!
                            val sampleSize = extractor.readSampleData(buf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEOS = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                    val outIdx = codec.dequeueOutputBuffer(info, 5000)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            while (shortBuf.hasRemaining()) {
                                outputSamples.add(shortBuf.get())
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEOS = true
                        }
                    }
                }
                codec.stop()
                codec.release()
                extractor.release()
                outputSamples.toShortArray()
            }.getOrNull()
        }
    }
}
