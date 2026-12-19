package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.local.ClipEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TrackEntity
import com.example.domain.ExportTarget
import com.example.domain.MeterLevels
import com.example.domain.TrackFxSettings
import com.example.domain.TrackType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class RenderedMix(
    val pcm: PcmBuffer,
    val peakDb: Float,
    val limiterReductionDb: Float,
)

class MultitrackEngine {
    private val pcmCache = ConcurrentHashMap<String, PcmBuffer>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _totalDurationMs = MutableStateFlow(0L)
    val totalDurationMs: StateFlow<Long> = _totalDurationMs.asStateFlow()

    private val _meterLevels = MutableStateFlow(MeterLevels())
    val meterLevels: StateFlow<MeterLevels> = _meterLevels.asStateFlow()

    @Volatile
    private var playbackJob: Job? = null

    @Volatile
    private var loopEnabled: Boolean = false

    fun setLooping(loop: Boolean) {
        loopEnabled = loop
    }

    fun invalidateCache(path: String) {
        pcmCache.remove(path)
    }

    fun loadClipPcm(path: String, targetSampleRate: Int = 44100): PcmBuffer? {
        val file = File(path)
        if (!file.exists()) return null
        val key = "$path@${file.lastModified()}@$targetSampleRate"
        return pcmCache.getOrPut(key) {
            val raw = WavCodec.readWav(file)
            if (raw.sampleRate == targetSampleRate) raw else resampleLinear(raw, targetSampleRate)
        }
    }

    private fun resampleLinear(input: PcmBuffer, targetSr: Int): PcmBuffer {
        if (input.sampleRate == targetSr || input.frameCount < 2) return input
        val ratio = input.sampleRate.toDouble() / targetSr.toDouble()
        val outLen = (input.frameCount / ratio).toInt().coerceAtLeast(1)
        val outL = FloatArray(outLen)
        val outR = FloatArray(outLen)
        for (i in 0 until outLen) {
            val pos = i * ratio
            val idx = pos.toInt().coerceIn(0, input.frameCount - 2)
            val frac = (pos - idx).toFloat()
            outL[i] = input.left[idx] * (1f - frac) + input.left[idx + 1] * frac
            outR[i] = input.right[idx] * (1f - frac) + input.right[idx + 1] * frac
        }
        return PcmBuffer(outL, outR, targetSr)
    }

    suspend fun renderMix(
        project: ProjectEntity,
        tracks: List<TrackEntity>,
        clips: List<ClipEntity>,
        target: ExportTarget = ExportTarget.FULL_MIX,
        sampleRate: Int = project.sampleRate,
        specificTrackId: Long? = null,
    ): RenderedMix = withContext(Dispatchers.Default) {
        val anySolo = tracks.any { it.isSolo }
        val activeTracks = tracks.filter { track ->
            if (specificTrackId != null) {
                track.id == specificTrackId
            } else {
                val allowedByTarget = when (target) {
                    ExportTarget.FULL_MIX -> true
                    ExportTarget.INSTRUMENTAL_STEM -> track.trackType == TrackType.BEAT.name ||
                        track.trackType == TrackType.BASS.name ||
                        track.trackType == TrackType.SYNTH.name ||
                        track.trackType == TrackType.DRUMS.name
                    ExportTarget.VOCAL_STEM -> track.trackType == TrackType.VOCAL_LEAD.name ||
                        track.trackType == TrackType.VOCAL_DOUBLE.name ||
                        track.trackType == TrackType.HARMONY.name ||
                        track.trackType == TrackType.ADLIB.name ||
                        track.trackType == TrackType.AI_VOCAL.name ||
                        track.trackType == TrackType.RECORDED_VOCAL.name
                }
                val audible = if (anySolo) track.isSolo else !track.isMuted
                allowedByTarget && audible
            }
        }

        // Compute total duration across all audible clips
        var maxEndMs = 0L
        for (clip in clips) {
            if (activeTracks.none { it.id == clip.trackId }) continue
            val visibleDur = (clip.sourceDurationMs - clip.trimStartMs - clip.trimEndMs).coerceAtLeast(0L)
            maxEndMs = max(maxEndMs, clip.startMs + visibleDur)
        }
        if (maxEndMs <= 0L) {
            val empty = FloatArray(sampleRate / 2)
            return@withContext RenderedMix(PcmBuffer(empty, empty, sampleRate), -96f, 0f)
        }

        val totalFrames = ((maxEndMs * sampleRate) / 1000L).toInt().coerceAtLeast(1)
        val masterL = FloatArray(totalFrames)
        val masterR = FloatArray(totalFrames)

        for (track in activeTracks) {
            val trackClips = clips.filter { it.trackId == track.id }
            if (trackClips.isEmpty()) continue
            val trackL = FloatArray(totalFrames)
            val trackR = FloatArray(totalFrames)

            for (clip in trackClips) {
                val basePcm = loadClipPcm(clip.activeFilePath, sampleRate) ?: continue
                val trimStartFrames = ((clip.trimStartMs * sampleRate) / 1000L).toInt().coerceIn(0, basePcm.frameCount)
                val trimEndFrames = ((clip.trimEndMs * sampleRate) / 1000L).toInt().coerceIn(0, basePcm.frameCount - trimStartFrames)
                val validLen = (basePcm.frameCount - trimStartFrames - trimEndFrames).coerceAtLeast(0)
                if (validLen <= 0) continue

                val startFrame = ((clip.startMs * sampleRate) / 1000L).toInt().coerceAtLeast(0)
                val fadeInFrames = ((clip.fadeInMs * sampleRate) / 1000L).toInt().coerceIn(0, validLen / 2)
                val fadeOutFrames = ((clip.fadeOutMs * sampleRate) / 1000L).toInt().coerceIn(0, validLen / 2)
                val gain = clip.gain.coerceIn(0f, 2f)

                for (i in 0 until validLen) {
                    val dst = startFrame + i
                    if (dst !in 0 until totalFrames) continue
                    var env = gain
                    if (fadeInFrames > 0 && i < fadeInFrames) {
                        env *= i.toFloat() / fadeInFrames.toFloat()
                    }
                    if (fadeOutFrames > 0 && i >= validLen - fadeOutFrames) {
                        env *= (validLen - i).toFloat() / fadeOutFrames.toFloat()
                    }
                    trackL[dst] += basePcm.left[trimStartFrames + i] * env
                    trackR[dst] += basePcm.right[trimStartFrames + i] * env
                }
            }

            // Apply per-track Audio Engine V3 FX chain
            val fx = TrackFxSettings(
                eqLowDb = track.eqLowDb,
                eqMidDb = track.eqMidDb,
                eqHighDb = track.eqHighDb,
                graphicEqBandsDb = DspEffects.parseGraphicEqCsv(track.graphicEqCsv),
                bassEnhance = track.bassEnhance,
                subBassMix = track.subBassMix,
                compThresholdDb = track.compThresholdDb,
                compRatio = track.compRatio,
                compEnabled = track.compEnabled,
                reverbMix = track.reverbMix,
                delayMs = track.delayMs,
                delayFeedback = track.delayFeedback,
                delayMix = track.delayMix,
                chorusMix = track.chorusMix,
                saturationDrive = track.saturationDrive,
                stereoWidth = track.stereoWidth,
                noiseGateDb = track.noiseGateDb,
            )
            DspEffects.applyTrackFx(trackL, trackR, sampleRate, fx)

            // Constant-power stereo pan law + track volume
            val panAngle = ((track.pan.coerceIn(-1f, 1f) + 1f) * 0.25f * PI).toFloat()
            val gainL = cos(panAngle) * track.volume
            val gainR = sin(panAngle) * track.volume
            for (i in 0 until totalFrames) {
                masterL[i] += trackL[i] * gainL
                masterR[i] += trackR[i] * gainR
            }
        }

        // Apply master gain
        val mGain = project.masterGain.coerceIn(0f, 1.8f)
        for (i in 0 until totalFrames) {
            masterL[i] *= mGain
            masterR[i] *= mGain
        }

        // Optional master tempo / pitch shift (only if altered from unity)
        var finalPcm = PcmBuffer(masterL, masterR, sampleRate)
        if (abs(project.masterTempoRatio - 1.0f) >= 0.02f) {
            finalPcm = VocalAlignmentEngine.timeStretchOverlapAdd(finalPcm, project.masterTempoRatio)
        }
        if (abs(project.masterPitchSemitones) >= 0.2f) {
            finalPcm = VocalAlignmentEngine.pitchShift(finalPcm, project.masterPitchSemitones)
        }

        // Master brickwall limiter
        val reductionDb = if (project.masterLimiterEnabled) {
            DspEffects.applyMasterLimiter(finalPcm.left, finalPcm.right, project.masterLimiterCeilingDb)
        } else 0f

        var peak = 0f
        for (i in finalPcm.left.indices) {
            peak = maxOf(peak, abs(finalPcm.left[i]), abs(finalPcm.right[i]))
        }
        RenderedMix(
            pcm = finalPcm,
            peakDb = BeatVocalAnalyzer.toDbfs(peak),
            limiterReductionDb = reductionDb,
        )
    }

    fun playMix(
        project: ProjectEntity,
        tracks: List<TrackEntity>,
        clips: List<ClipEntity>,
        startAtMs: Long = _playheadMs.value,
    ) {
        stop()
        playbackJob = scope.launch {
            val rendered = renderMix(project, tracks, clips, ExportTarget.FULL_MIX, 44100)
            val pcm = rendered.pcm
            _totalDurationMs.value = pcm.durationMs
            if (pcm.frameCount <= 100) return@launch

            val minBuf = AudioTrack.getMinBufferSize(
                pcm.sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(pcm.sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            try {
                track.play()
                _isPlaying.value = true
                val chunkFrames = 1024
                val shortBuf = ShortArray(chunkFrames * 2)
                var framePos = ((startAtMs.coerceIn(0L, pcm.durationMs) * pcm.sampleRate) / 1000L).toInt()
                    .coerceIn(0, max(0, pcm.frameCount - 1))

                while (isActive && _isPlaying.value) {
                    val count = min(chunkFrames, pcm.frameCount - framePos)
                    if (count <= 0) {
                        if (loopEnabled) {
                            framePos = 0
                            continue
                        } else {
                            break
                        }
                    }

                    var sumL = 0f
                    var sumR = 0f
                    var peakL = 0f
                    var peakR = 0f
                    for (i in 0 until count) {
                        val l = pcm.left[framePos + i].coerceIn(-1f, 1f)
                        val r = pcm.right[framePos + i].coerceIn(-1f, 1f)
                        shortBuf[i * 2] = (l * 32767f).toInt().toShort()
                        shortBuf[i * 2 + 1] = (r * 32767f).toInt().toShort()
                        sumL += l * l
                        sumR += r * r
                        if (abs(l) > peakL) peakL = abs(l)
                        if (abs(r) > peakR) peakR = abs(r)
                    }
                    track.write(shortBuf, 0, count * 2)
                    framePos += count
                    _playheadMs.value = (framePos.toLong() * 1000L) / pcm.sampleRate
                    _meterLevels.value = MeterLevels(
                        leftRms = sqrt(sumL / count).coerceIn(0f, 1f),
                        rightRms = sqrt(sumR / count).coerceIn(0f, 1f),
                        peakLeft = peakL,
                        peakRight = peakR,
                        limiterReductionDb = rendered.limiterReductionDb,
                        isClipping = peakL >= 0.99f || peakR >= 0.99f,
                    )
                }
            } finally {
                _isPlaying.value = false
                _meterLevels.value = MeterLevels()
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun previewBuffer(pcm: PcmBuffer) {
        stop()
        playbackJob = scope.launch {
            if (pcm.frameCount <= 32) return@launch
            val minBuf = AudioTrack.getMinBufferSize(
                pcm.sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(pcm.sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            try {
                track.play()
                val chunk = 1024
                val shortBuf = ShortArray(chunk * 2)
                var pos = 0
                while (isActive && pos < pcm.frameCount) {
                    val count = min(chunk, pcm.frameCount - pos)
                    for (i in 0 until count) {
                        shortBuf[i * 2] = (pcm.left[pos + i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                        shortBuf[i * 2 + 1] = (pcm.right[pos + i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    }
                    track.write(shortBuf, 0, count * 2)
                    pos += count
                }
            } finally {
                runCatching { track.stop(); track.release() }
            }
        }
    }

    fun seekTo(ms: Long) {
        _playheadMs.value = ms.coerceAtLeast(0L)
    }

    fun stop() {
        _isPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
        _meterLevels.value = MeterLevels()
    }
}
