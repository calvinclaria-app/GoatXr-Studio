package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import kotlin.math.min

data class DecodedAudioAsset(
    val displayName: String,
    val originalWavFile: File,
    val pcm: PcmBuffer,
    val waveformPeaks: List<Float>,
    val sourceFormatLabel: String,
)

class AudioDecoder(private val context: Context) {

    private val audioDir: File
        get() = File(context.filesDir, "audio_store").apply { mkdirs() }

    fun queryDisplayName(uri: Uri): String {
        val cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val idx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = it.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "imported_audio.wav"
    }

    /**
     * Decodes MP3, WAV, FLAC, AAC, M4A, or OGG selected via Android SAF OpenDocument
     * into a normalized 44.1kHz stereo PCM WAV file inside private app storage.
     * The user's original source file is never altered.
     */
    suspend fun decodeFromUri(uri: Uri, targetSampleRate: Int = 44100): DecodedAudioAsset =
        withContext(Dispatchers.IO) {
            val displayName = queryDisplayName(uri)
            val ext = displayName.substringAfterLast('.', "audio").uppercase()
            val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val tempInput = File(context.cacheDir, "import_${System.currentTimeMillis()}_$safeName")

            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempInput.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("Unable to read selected audio file.")

                val pcm = if (ext == "WAV") {
                    try {
                        resampleIfNeeded(WavCodec.readWav(tempInput), targetSampleRate)
                    } catch (_: Exception) {
                        decodeWithMediaCodec(tempInput, targetSampleRate)
                    }
                } else {
                    decodeWithMediaCodec(tempInput, targetSampleRate)
                }

                val outFile = File(audioDir, "orig_${System.currentTimeMillis()}_${safeName.substringBeforeLast('.')}.wav")
                WavCodec.writeWav(outFile, pcm.left, pcm.right, pcm.sampleRate, 16)
                val peaks = WavCodec.buildWaveformPeaks(pcm.toMono(), 180)
                DecodedAudioAsset(
                    displayName = displayName,
                    originalWavFile = outFile,
                    pcm = pcm,
                    waveformPeaks = peaks,
                    sourceFormatLabel = ext,
                )
            } finally {
                if (tempInput.exists()) tempInput.delete()
            }
        }

    private fun decodeWithMediaCodec(inputFile: File, targetSampleRate: Int): PcmBuffer {
        val extractor = MediaExtractor()
        extractor.setDataSource(inputFile.absolutePath)

        var trackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val candidate = extractor.getTrackFormat(i)
            val mime = candidate.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) {
                trackIndex = i
                format = candidate
                break
            }
        }
        require(trackIndex >= 0 && format != null) { "No supported audio stream found in file." }

        val mime = format.getString(MediaFormat.KEY_MIME)!!
        val srcSampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val srcChannels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)

        extractor.selectTrack(trackIndex)
        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val leftList = FloatChunkList()
        val rightList = FloatChunkList()
        val maxSamples = srcSampleRate * 180 // Cap single clip decode to 3 minutes for memory safety
        val bufferInfo = MediaCodec.BufferInfo()
        var isInputEos = false
        var isOutputEos = false

        try {
            while (!isOutputEos && leftList.size < maxSamples) {
                if (!isInputEos) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val readSize = extractor.readSampleData(inBuf, 0)
                        if (readSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            isInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, readSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)!!
                        if (bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val shorts = ShortArray(shortBuf.remaining())
                            shortBuf.get(shorts)
                            val frameCount = shorts.size / srcChannels
                            for (f in 0 until frameCount) {
                                if (leftList.size >= maxSamples) break
                                val l = shorts[f * srcChannels] / 32768f
                                val r = if (srcChannels >= 2) shorts[f * srcChannels + 1] / 32768f else l
                                leftList.add(l)
                                rightList.add(r)
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            isOutputEos = true
                        }
                    }
                }
            }
        } finally {
            codec.stop()
            codec.release()
            extractor.release()
        }

        val decoded = PcmBuffer(leftList.toFloatArray(), rightList.toFloatArray(), srcSampleRate)
        require(decoded.frameCount > 0) { "Decoded audio contained zero samples." }
        return resampleIfNeeded(decoded, targetSampleRate)
    }

    fun resampleIfNeeded(input: PcmBuffer, targetSampleRate: Int): PcmBuffer {
        if (input.sampleRate == targetSampleRate || input.frameCount < 2) return input
        val ratio = input.sampleRate.toDouble() / targetSampleRate.toDouble()
        val outLen = (input.frameCount / ratio).toInt().coerceAtLeast(1)
        val outL = FloatArray(outLen)
        val outR = FloatArray(outLen)
        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx = pos.toInt()
            val frac = (pos - idx).toFloat()
            val idx2 = min(idx + 1, input.frameCount - 1)
            outL[i] = input.left[idx] * (1f - frac) + input.left[idx2] * frac
            outR[i] = input.right[idx] * (1f - frac) + input.right[idx2] * frac
        }
        return PcmBuffer(outL, outR, targetSampleRate)
    }

    private class FloatChunkList {
        private var data = FloatArray(44100 * 8)
        var size = 0
            private set

        fun add(value: Float) {
            if (size == data.size) {
                data = data.copyOf(data.size * 2)
            }
            data[size++] = value
        }

        fun toFloatArray(): FloatArray = data.copyOf(size)
    }
}
