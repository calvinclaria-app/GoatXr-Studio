package com.example.audio

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min

data class PcmBuffer(
    val left: FloatArray,
    val right: FloatArray,
    val sampleRate: Int,
) {
    val frameCount: Int get() = left.size
    val durationMs: Long get() = if (sampleRate > 0) (frameCount * 1000L) / sampleRate else 0L

    fun toMono(): FloatArray {
        val out = FloatArray(frameCount)
        for (i in 0 until frameCount) {
            out[i] = 0.5f * (left[i] + right[i])
        }
        return out
    }
}

object WavCodec {

    fun writeWav(
        file: File,
        left: FloatArray,
        right: FloatArray,
        sampleRate: Int,
        bitDepth: Int = 16,
    ) {
        require(left.size == right.size) { "Left and right channel lengths must match" }
        val channels = 2
        val frames = left.size
        val bytesPerSample = if (bitDepth == 24) 3 else 2
        val blockAlign = channels * bytesPerSample
        val dataSize = frames.toLong() * blockAlign
        val byteRate = sampleRate.toLong() * blockAlign

        file.parentFile?.mkdirs()
        BufferedOutputStream(FileOutputStream(file), 64 * 1024).use { out ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray(Charsets.US_ASCII))
            header.putInt((36L + dataSize).coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
            header.put("WAVE".toByteArray(Charsets.US_ASCII))
            header.put("fmt ".toByteArray(Charsets.US_ASCII))
            header.putInt(16) // PCM fmt chunk size
            header.putShort(1) // PCM format tag
            header.putShort(channels.toShort())
            header.putInt(sampleRate)
            header.putInt(byteRate.toInt())
            header.putShort(blockAlign.toShort())
            header.putShort((bytesPerSample * 8).toShort())
            header.put("data".toByteArray(Charsets.US_ASCII))
            header.putInt(dataSize.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
            out.write(header.array())

            val chunkFrames = 2048
            val buf = ByteArray(chunkFrames * blockAlign)
            var offset = 0
            while (offset < frames) {
                val count = min(chunkFrames, frames - offset)
                var p = 0
                if (bytesPerSample == 2) {
                    for (i in 0 until count) {
                        val l = (left[offset + i].coerceIn(-1f, 1f) * 32767f).toInt()
                        val r = (right[offset + i].coerceIn(-1f, 1f) * 32767f).toInt()
                        buf[p++] = (l and 0xFF).toByte()
                        buf[p++] = ((l shr 8) and 0xFF).toByte()
                        buf[p++] = (r and 0xFF).toByte()
                        buf[p++] = ((r shr 8) and 0xFF).toByte()
                    }
                } else {
                    for (i in 0 until count) {
                        val l = (left[offset + i].coerceIn(-1f, 1f) * 8388607f).toInt()
                        val r = (right[offset + i].coerceIn(-1f, 1f) * 8388607f).toInt()
                        buf[p++] = (l and 0xFF).toByte()
                        buf[p++] = ((l shr 8) and 0xFF).toByte()
                        buf[p++] = ((l shr 16) and 0xFF).toByte()
                        buf[p++] = (r and 0xFF).toByte()
                        buf[p++] = ((r shr 8) and 0xFF).toByte()
                        buf[p++] = ((r shr 16) and 0xFF).toByte()
                    }
                }
                out.write(buf, 0, p)
                offset += count
            }
        }
    }

    fun readWav(file: File): PcmBuffer {
        DataInputStream(BufferedInputStream(FileInputStream(file), 64 * 1024)).use { input ->
            val riff = ByteArray(4)
            input.readFully(riff)
            require(String(riff, Charsets.US_ASCII) == "RIFF") { "Not a valid RIFF WAV file" }
            input.skipBytes(4) // chunk size
            val wave = ByteArray(4)
            input.readFully(wave)
            require(String(wave, Charsets.US_ASCII) == "WAVE") { "Not a valid WAVE file" }

            var channels = 2
            var sampleRate = 44100
            var bitsPerSample = 16
            var audioFormat = 1
            var dataBytes: ByteArray? = null

            while (input.available() >= 8) {
                val idBytes = ByteArray(4)
                val read = input.read(idBytes)
                if (read < 4) break
                val id = String(idBytes, Charsets.US_ASCII)
                val sizeBytes = ByteArray(4)
                input.readFully(sizeBytes)
                val chunkSize = ByteBuffer.wrap(sizeBytes).order(ByteOrder.LITTLE_ENDIAN).int
                if (chunkSize < 0) break

                when (id) {
                    "fmt " -> {
                        val fmt = ByteArray(chunkSize)
                        input.readFully(fmt)
                        val bb = ByteBuffer.wrap(fmt).order(ByteOrder.LITTLE_ENDIAN)
                        audioFormat = bb.short.toInt() and 0xFFFF
                        channels = (bb.short.toInt() and 0xFFFF).coerceAtLeast(1)
                        sampleRate = bb.int.coerceAtLeast(8000)
                        bb.int // byte rate
                        bb.short // block align
                        bitsPerSample = (bb.short.toInt() and 0xFFFF).coerceAtLeast(8)
                    }
                    "data" -> {
                        val data = ByteArray(chunkSize)
                        input.readFully(data)
                        dataBytes = data
                        break
                    }
                    else -> {
                        val toSkip = chunkSize.toLong() + (chunkSize and 1)
                        var skipped = 0L
                        while (skipped < toSkip) {
                            val s = input.skip(toSkip - skipped)
                            if (s <= 0) break
                            skipped += s
                        }
                    }
                }
            }

            val raw = dataBytes ?: ByteArray(0)
            val bytesPerSample = max(1, bitsPerSample / 8)
            val frameSize = channels * bytesPerSample
            val frames = if (frameSize > 0) raw.size / frameSize else 0
            val left = FloatArray(frames)
            val right = FloatArray(frames)

            val bb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frames) {
                val l = readSample(bb, bitsPerSample, audioFormat)
                val r = if (channels >= 2) {
                    val sampleR = readSample(bb, bitsPerSample, audioFormat)
                    for (c in 2 until channels) {
                        readSample(bb, bitsPerSample, audioFormat)
                    }
                    sampleR
                } else l
                left[i] = l.coerceIn(-1f, 1f)
                right[i] = r.coerceIn(-1f, 1f)
            }
            return PcmBuffer(left, right, sampleRate)
        }
    }

    private fun readSample(bb: ByteBuffer, bitsPerSample: Int, audioFormat: Int): Float {
        if (bb.remaining() < bitsPerSample / 8) return 0f
        return when {
            audioFormat == 3 && bitsPerSample == 32 -> bb.float
            bitsPerSample == 8 -> ((bb.get().toInt() and 0xFF) - 128) / 128f
            bitsPerSample == 16 -> bb.short / 32768f
            bitsPerSample == 24 -> {
                val b0 = bb.get().toInt() and 0xFF
                val b1 = bb.get().toInt() and 0xFF
                val b2 = bb.get().toInt() // signed MSB
                ((b2 shl 16) or (b1 shl 8) or b0) / 8388608f
            }
            bitsPerSample == 32 -> bb.int / 2147483648f
            else -> bb.short / 32768f
        }
    }

    /**
     * Writes a valid RFC 9639 lossless FLAC stream using uncompressed VERBATIM subframes.
     * Guaranteed lossless & playable in standard decoders with zero external native binaries.
     */
    fun writeFlac(
        file: File,
        left: FloatArray,
        right: FloatArray,
        sampleRate: Int,
        bitDepth: Int = 16,
    ) {
        require(left.size == right.size)
        val totalSamples = left.size
        val blockSize = 4096
        val channels = 2
        val bps = if (bitDepth == 24) 24 else 16

        file.parentFile?.mkdirs()
        BufferedOutputStream(FileOutputStream(file), 64 * 1024).use { out ->
            // fLaC magic
            out.write("fLaC".toByteArray(Charsets.US_ASCII))

            // STREAMINFO metadata block (isLast = true, type = 0, length = 34)
            out.write(0x80)
            out.write(0x00)
            out.write(0x00)
            out.write(34)

            val streamInfo = ByteArray(34)
            val minBlock = min(blockSize, max(16, totalSamples))
            // min block size (16-bit BE)
            streamInfo[0] = ((minBlock shr 8) and 0xFF).toByte()
            streamInfo[1] = (minBlock and 0xFF).toByte()
            // max block size (16-bit BE)
            streamInfo[2] = ((blockSize shr 8) and 0xFF).toByte()
            streamInfo[3] = (blockSize and 0xFF).toByte()
            // min/max frame size = 0 (unknown) -> bytes 4..9 remain 0
            // 20-bit sample rate | 3-bit (channels-1) | 5-bit (bps-1) | 36-bit total samples
            val sr = sampleRate.coerceIn(1, 0xFFFFF)
            val chMinus1 = channels - 1
            val bpsMinus1 = bps - 1
            val ts = totalSamples.toLong()
            streamInfo[10] = ((sr shr 12) and 0xFF).toByte()
            streamInfo[11] = ((sr shr 4) and 0xFF).toByte()
            streamInfo[12] = (((sr and 0x0F) shl 4) or ((chMinus1 and 0x07) shl 1) or ((bpsMinus1 shr 4) and 0x01)).toByte()
            streamInfo[13] = (((bpsMinus1 and 0x0F) shl 4) or ((ts shr 32) and 0x0FL).toInt()).toByte()
            streamInfo[14] = ((ts shr 24) and 0xFFL).toByte()
            streamInfo[15] = ((ts shr 16) and 0xFFL).toByte()
            streamInfo[16] = ((ts shr 8) and 0xFFL).toByte()
            streamInfo[17] = (ts and 0xFFL).toByte()
            // MD5 left as zeros (allowed per spec)
            out.write(streamInfo)

            var frameIndex = 0L
            var offset = 0
            while (offset < totalSamples) {
                val n = min(blockSize, totalSamples - offset)
                val frameOut = java.io.ByteArrayOutputStream(n * channels * (bps / 8) + 32)

                // Frame header: sync code 0x3FFE (14 bits) + reserved(0) + variable-block(0)
                val headerBytes = java.io.ByteArrayOutputStream(16)
                headerBytes.write(0xFF)
                headerBytes.write(0xF8) // fixed block size

                // Block size code (4 bits) | Sample rate code (4 bits)
                val bsCode = if (n == 4096) 0x0C else 0x07 // 0x07 = 16-bit (n-1) at end of header
                val srCode = when (sampleRate) {
                    44100 -> 0x09
                    48000 -> 0x0A
                    else -> 0x0D // 16-bit sr in Hz at end of header
                }
                headerBytes.write((bsCode shl 4) or srCode)

                // Channel assignment (0x01 = independent stereo) | Sample size code | reserved(0)
                val bpsCode = if (bps == 24) 0x06 else 0x04
                headerBytes.write((0x01 shl 4) or (bpsCode shl 1))

                // UTF-8 coded frame number
                writeUtf8Number(headerBytes, frameIndex)

                if (bsCode == 0x07) {
                    val v = n - 1
                    headerBytes.write((v shr 8) and 0xFF)
                    headerBytes.write(v and 0xFF)
                }
                if (srCode == 0x0D) {
                    headerBytes.write((sampleRate shr 8) and 0xFF)
                    headerBytes.write(sampleRate and 0xFF)
                }
                val hdrArr = headerBytes.toByteArray()
                frameOut.write(hdrArr)
                frameOut.write(crc8(hdrArr))

                // Subframe 0 (Left) & Subframe 1 (Right) - VERBATIM (type = 0b000001 -> byte 0x02)
                val maxVal = if (bps == 24) 8388607f else 32767f
                frameOut.write(0x02)
                for (i in 0 until n) {
                    val s = (left[offset + i].coerceIn(-1f, 1f) * maxVal).toInt()
                    if (bps == 24) {
                        frameOut.write((s shr 16) and 0xFF)
                        frameOut.write((s shr 8) and 0xFF)
                        frameOut.write(s and 0xFF)
                    } else {
                        frameOut.write((s shr 8) and 0xFF)
                        frameOut.write(s and 0xFF)
                    }
                }
                frameOut.write(0x02)
                for (i in 0 until n) {
                    val s = (right[offset + i].coerceIn(-1f, 1f) * maxVal).toInt()
                    if (bps == 24) {
                        frameOut.write((s shr 16) and 0xFF)
                        frameOut.write((s shr 8) and 0xFF)
                        frameOut.write(s and 0xFF)
                    } else {
                        frameOut.write((s shr 8) and 0xFF)
                        frameOut.write(s and 0xFF)
                    }
                }

                // Subframes are already byte-aligned for 16-bit and 24-bit verbatim
                val frameBody = frameOut.toByteArray()
                val c16 = crc16(frameBody)
                out.write(frameBody)
                out.write((c16 shr 8) and 0xFF)
                out.write(c16 and 0xFF)

                offset += n
                frameIndex++
            }
        }
    }

    private fun writeUtf8Number(out: java.io.ByteArrayOutputStream, value: Long) {
        when {
            value < 0x80L -> out.write(value.toInt())
            value < 0x800L -> {
                out.write((0xC0 or (value shr 6).toInt()))
                out.write((0x80 or (value and 0x3FL).toInt()))
            }
            value < 0x10000L -> {
                out.write((0xE0 or (value shr 12).toInt()))
                out.write((0x80 or ((value shr 6) and 0x3FL).toInt()))
                out.write((0x80 or (value and 0x3FL).toInt()))
            }
            else -> {
                out.write((0xF0 or (value shr 18).toInt()))
                out.write((0x80 or ((value shr 12) and 0x3FL).toInt()))
                out.write((0x80 or ((value shr 6) and 0x3FL).toInt()))
                out.write((0x80 or (value and 0x3FL).toInt()))
            }
        }
    }

    private fun crc8(bytes: ByteArray): Int {
        var crc = 0
        for (b in bytes) {
            crc = crc xor (b.toInt() and 0xFF)
            repeat(8) {
                crc = if ((crc and 0x80) != 0) ((crc shl 1) xor 0x07) and 0xFF else (crc shl 1) and 0xFF
            }
        }
        return crc
    }

    private fun crc16(bytes: ByteArray): Int {
        var crc = 0
        for (b in bytes) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) ((crc shl 1) xor 0x8005) and 0xFFFF else (crc shl 1) and 0xFFFF
            }
        }
        return crc
    }

    fun buildWaveformPeaks(samples: FloatArray, buckets: Int = 180): List<Float> {
        if (samples.isEmpty() || buckets <= 0) return List(buckets.coerceAtLeast(1)) { 0.05f }
        val step = max(1, samples.size / buckets)
        val out = ArrayList<Float>(buckets)
        var maxPeak = 0.001f
        for (b in 0 until buckets) {
            val start = b * step
            val end = min(samples.size, start + step)
            var peak = 0f
            for (i in start until end) {
                val a = kotlin.math.abs(samples[i])
                if (a > peak) peak = a
            }
            if (peak > maxPeak) maxPeak = peak
            out.add(peak)
        }
        return out.map { (it / maxPeak).coerceIn(0.03f, 1f) }
    }
}
