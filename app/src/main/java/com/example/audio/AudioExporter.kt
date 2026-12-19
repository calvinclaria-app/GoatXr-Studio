package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import androidx.core.content.FileProvider
import com.example.data.local.ClipEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TrackEntity
import com.example.domain.ExportFormat
import com.example.domain.ExportResult
import com.example.domain.ExportTarget
import com.example.domain.NormalizationMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.min

class AudioExporter(
    private val context: Context,
    private val engine: MultitrackEngine,
) {
    private val exportDir: File
        get() = File(context.filesDir, "exports").apply { mkdirs() }

    suspend fun exportProject(
        project: ProjectEntity,
        tracks: List<TrackEntity>,
        clips: List<ClipEntity>,
        format: ExportFormat,
        target: ExportTarget,
        sampleRate: Int = 44100,
        bitrateKbps: Int = 256,
        mono: Boolean = false,
        normalization: NormalizationMode = NormalizationMode.NONE,
        specificTrackId: Long? = null,
    ): ExportResult = withContext(Dispatchers.IO) {
        val rendered = engine.renderMix(project, tracks, clips, target, sampleRate, specificTrackId)
        val outL = if (mono) rendered.pcm.toMono() else rendered.pcm.left.copyOf()
        val outR = if (mono) outL.copyOf() else rendered.pcm.right.copyOf()

        if (normalization != NormalizationMode.NONE && normalization.targetDbOrLufs != null) {
            DspEffects.normalizeLoudness(
                left = outL,
                right = outR,
                targetDb = normalization.targetDbOrLufs,
                isPeakMode = normalization == NormalizationMode.PEAK_MINUS_1,
            )
        }

        val finalPcm = PcmBuffer(outL, outR, sampleRate)
        var peakAfter = 0f
        for (i in outL.indices) peakAfter = maxOf(peakAfter, abs(outL[i]), abs(outR[i]))

        val safeProj = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "GOAT_Mix" }
        val targetTag = if (specificTrackId != null) {
            val tName = tracks.firstOrNull { it.id == specificTrackId }?.name ?: "track"
            tName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
        } else {
            when (target) {
                ExportTarget.FULL_MIX -> "master"
                ExportTarget.VOCAL_STEM -> "vocals"
                ExportTarget.INSTRUMENTAL_STEM -> "instrumental"
            }
        }
        val chTag = if (mono) "mono" else "stereo"
        val fileName = "${safeProj}_${targetTag}_${chTag}_${System.currentTimeMillis() / 1000}.${format.extension}"
        val outFile = File(exportDir, fileName)

        when (format) {
            ExportFormat.WAV_16 -> WavCodec.writeWav(outFile, finalPcm.left, finalPcm.right, sampleRate, 16)
            ExportFormat.WAV_24 -> WavCodec.writeWav(outFile, finalPcm.left, finalPcm.right, sampleRate, 24)
            ExportFormat.FLAC -> WavCodec.writeFlac(outFile, finalPcm.left, finalPcm.right, sampleRate, 16)
            ExportFormat.M4A_AAC -> encodeAacM4a(outFile, finalPcm, bitrateKbps * 1000)
        }

        ExportResult(
            filePath = outFile.absolutePath,
            fileName = fileName,
            format = format,
            target = target,
            sampleRate = sampleRate,
            bitrateKbps = if (format == ExportFormat.M4A_AAC) bitrateKbps else null,
            durationMs = finalPcm.durationMs,
            fileSizeBytes = outFile.length(),
            peakAfterLimitDb = BeatVocalAnalyzer.toDbfs(peakAfter),
        )
    }

    private fun encodeAacM4a(outFile: File, pcm: PcmBuffer, bitRateBps: Int) {
        val mime = MediaFormat.MIMETYPE_AUDIO_AAC
        val format = MediaFormat.createAudioFormat(mime, pcm.sampleRate, 2).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, bitRateBps.coerceIn(64_000, 320_000))
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }

        val codec = MediaCodec.createEncoderByType(mime)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerTrackIdx = -1
        var muxerStarted = false

        val totalFrames = pcm.frameCount
        var frameOffset = 0
        val info = MediaCodec.BufferInfo()
        var inputEos = false
        var outputEos = false

        try {
            while (!outputEos) {
                if (!inputEos) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        inBuf.clear()
                        val maxFrames = inBuf.remaining() / 4
                        val count = min(maxFrames, totalFrames - frameOffset)
                        if (count <= 0) {
                            val pts = (frameOffset.toLong() * 1_000_000L) / pcm.sampleRate
                            codec.queueInputBuffer(inIdx, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputEos = true
                        } else {
                            val shortBuf = inBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            for (i in 0 until count) {
                                shortBuf.put((pcm.left[frameOffset + i].coerceIn(-1f, 1f) * 32767f).toInt().toShort())
                                shortBuf.put((pcm.right[frameOffset + i].coerceIn(-1f, 1f) * 32767f).toInt().toShort())
                            }
                            val pts = (frameOffset.toLong() * 1_000_000L) / pcm.sampleRate
                            codec.queueInputBuffer(inIdx, 0, count * 4, pts, 0)
                            frameOffset += count
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            muxerTrackIdx = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)!!
                        if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            info.size = 0
                        }
                        if (info.size > 0 && muxerStarted) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(muxerTrackIdx, outBuf, info)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputEos = true
                        }
                    }
                }
            }
        } finally {
            runCatching { codec.stop(); codec.release() }
            runCatching { if (muxerStarted) muxer.stop(); muxer.release() }
        }
    }

    fun buildShareIntent(filePath: String, mimeType: String): Intent {
        val file = File(filePath)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
