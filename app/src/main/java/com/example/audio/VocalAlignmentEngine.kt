package com.example.audio

import com.example.domain.AlignmentPhraseResult
import com.example.domain.AlignmentReport
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

data class AlignmentOutput(
    val alignedFile: File,
    val alignedPcm: PcmBuffer,
    val report: AlignmentReport,
)

/**
 * Non-destructive Automatic Vocal-Beat Alignment Engine.
 * Uses beat-grid onset matching + Hann-windowed Overlap-Add (WSOLA-lite) time-stretching
 * + optional pitch shifting without overwriting the original vocal file.
 */
object VocalAlignmentEngine {

    fun alignVocalToBeat(
        beatPcm: PcmBuffer,
        vocalPcm: PcmBuffer,
        originalClipId: Long,
        outputFile: File,
        targetPitchSemitones: Float = 0f,
        manualShiftOffsetMs: Long = 0L,
        preserveTempoLock: Boolean = true,
        targetBpmOverride: Float? = null,
    ): AlignmentOutput {
        val beatAnalysis = BeatVocalAnalyzer.analyze(beatPcm, isVocal = false)
        val vocalAnalysis = BeatVocalAnalyzer.analyze(vocalPcm, isVocal = true)

        val targetBpm = targetBpmOverride ?: beatAnalysis.bpm
        val detectedVocalBpm = vocalAnalysis.bpm

        // Compute tempo stretch ratio (keep inside safe musical range 0.80..1.25)
        var rawRatio = if (preserveTempoLock && detectedVocalBpm > 40f) {
            // Check half/double tempo equivalence
            val candidates = listOf(detectedVocalBpm, detectedVocalBpm * 2f, detectedVocalBpm * 0.5f)
            val closest = candidates.minByOrNull { abs(it - targetBpm) } ?: detectedVocalBpm
            (closest / targetBpm).coerceIn(0.80f, 1.25f)
        } else {
            1.0f
        }
        // Only apply stretch when drift exceeds 1%
        if (abs(rawRatio - 1.0f) < 0.01f) rawRatio = 1.0f

        // 1. Measure pre-alignment phrase timing error against beat grid
        val beforeErrors = measurePhraseOffsets(vocalAnalysis.onsetTimesMs, beatAnalysis.beatGridMs)
        val avgBeforeMs = if (beforeErrors.isNotEmpty()) {
            beforeErrors.map { abs(it.offsetBeforeMs) }.average().toFloat()
        } else 0f

        // 2. Apply WSOLA-lite time-stretch to match vocal tempo to instrumental tempo
        var processed = if (abs(rawRatio - 1.0f) >= 0.01f) {
            timeStretchOverlapAdd(vocalPcm, stretchRatio = rawRatio)
        } else {
            vocalPcm
        }

        // 3. Apply optional pitch shift (resampling + inverse time-stretch compensation)
        if (abs(targetPitchSemitones) >= 0.1f) {
            processed = pitchShift(processed, targetPitchSemitones)
        }

        // 4. Re-detect onsets on stretched vocal and find optimal global shift in [-450ms..+450ms]
        val postStretchAnalysis = BeatVocalAnalyzer.analyze(processed, isVocal = true)
        val globalShiftMs = findBestGlobalShiftMs(
            vocalOnsets = postStretchAnalysis.onsetTimesMs,
            beatGrid = beatAnalysis.beatGridMs,
            maxShiftMs = 450L,
        ) + manualShiftOffsetMs

        // 5. Measure post-alignment error
        val shiftedOnsets = postStretchAnalysis.onsetTimesMs.map { it + globalShiftMs }
        val afterPhraseErrors = measurePhraseOffsets(shiftedOnsets, beatAnalysis.beatGridMs)
        val avgAfterMs = if (afterPhraseErrors.isNotEmpty()) {
            afterPhraseErrors.map { abs(it.offsetBeforeMs) }.average().toFloat()
        } else 0f

        val combinedPhrases = beforeErrors.take(12).mapIndexed { idx, before ->
            val after = afterPhraseErrors.getOrNull(idx)
            AlignmentPhraseResult(
                phraseIndex = idx + 1,
                originalStartMs = before.originalStartMs,
                nearestBeatMs = before.nearestBeatMs,
                offsetBeforeMs = before.offsetBeforeMs,
                offsetAfterMs = after?.offsetBeforeMs ?: 0f,
                confidence = before.confidence,
            )
        }

        // Save non-destructive copy (never touches original file!)
        WavCodec.writeWav(outputFile, processed.left, processed.right, processed.sampleRate, 16)

        val improvement = (avgBeforeMs - avgAfterMs).coerceAtLeast(0f)
        val summary = buildString {
            append("Matched ${"%.1f".format(detectedVocalBpm)} -> ${"%.1f".format(targetBpm)} BPM")
            append(" (stretch ${"%.2f".format(rawRatio)}x, shift ${if (globalShiftMs >= 0) "+" else ""}${globalShiftMs} ms). ")
            append("Avg onset error reduced from ${"%.1f".format(avgBeforeMs)} ms to ${"%.1f".format(avgAfterMs)} ms")
            if (improvement > 0.5f) append(" (${"%.1f".format(improvement)} ms tighter).") else append(".")
        }

        val report = AlignmentReport(
            originalVocalClipId = originalClipId,
            alignedVocalClipId = 0L,
            detectedBeatBpm = targetBpm,
            detectedVocalBpm = detectedVocalBpm,
            appliedStretchRatio = rawRatio,
            appliedGlobalShiftMs = globalShiftMs,
            avgErrorBeforeMs = avgBeforeMs,
            avgErrorAfterMs = avgAfterMs,
            targetKey = "${beatAnalysis.musicalKey} ${beatAnalysis.scale}",
            pitchShiftSemitones = targetPitchSemitones,
            phrases = combinedPhrases,
            summary = summary,
        )
        return AlignmentOutput(outputFile, processed, report)
    }

    /**
     * Hann-windowed Overlap-Add time stretch (WSOLA-inspired cross-correlation search).
     * `stretchRatio > 1.0` speeds up audio (shortens duration); `< 1.0` slows down audio.
     */
    fun timeStretchOverlapAdd(input: PcmBuffer, stretchRatio: Float): PcmBuffer {
        val ratio = stretchRatio.coerceIn(0.5f, 2.0f)
        if (abs(ratio - 1f) < 0.005f || input.frameCount < 4096) return input

        val sr = input.sampleRate
        val winSize = (sr * 0.04).toInt().coerceAtLeast(512) // 40ms window
        val synHop = winSize / 4 // 75% overlap
        val searchTol = winSize / 6
        val hann = DoubleArray(winSize) { i -> 0.5 * (1.0 - cos(2.0 * PI * i / (winSize - 1))) }

        val outLen = (input.frameCount / ratio).toInt() + winSize
        val outL = DoubleArray(outLen)
        val outR = DoubleArray(outLen)
        val norm = DoubleArray(outLen)

        var outPos = 0
        var lastAnaPos = 0
        val monoRef = input.toMono()

        while (outPos + winSize < outLen) {
            val expectedAnaPos = (outPos * ratio).toInt()
            if (expectedAnaPos + winSize >= input.frameCount) break

            // Search locally for phase-aligned overlap frame using dot-product similarity
            var bestPos = expectedAnaPos
            if (outPos > 0) {
                var bestCorr = -1e18
                val refStart = (lastAnaPos + synHop).coerceIn(0, input.frameCount - winSize)
                val lo = max(0, expectedAnaPos - searchTol)
                val hi = min(input.frameCount - winSize - 1, expectedAnaPos + searchTol)
                var pos = lo
                while (pos <= hi) {
                    var corr = 0.0
                    var i = 0
                    while (i < winSize / 2) {
                        corr += monoRef[refStart + i] * monoRef[pos + i]
                        i += 4
                    }
                    if (corr > bestCorr) {
                        bestCorr = corr
                        bestPos = pos
                    }
                    pos += 8
                }
            }

            for (i in 0 until winSize) {
                val w = hann[i]
                outL[outPos + i] += input.left[bestPos + i] * w
                outR[outPos + i] += input.right[bestPos + i] * w
                norm[outPos + i] += w
            }
            lastAnaPos = bestPos
            outPos += synHop
        }

        val finalLen = (input.frameCount / ratio).toInt().coerceAtLeast(1)
        val resL = FloatArray(finalLen)
        val resR = FloatArray(finalLen)
        for (i in 0 until finalLen) {
            val denom = if (norm[i] > 1e-4) norm[i] else 1.0
            resL[i] = (outL[i] / denom).toFloat().coerceIn(-1f, 1f)
            resR[i] = (outR[i] / denom).toFloat().coerceIn(-1f, 1f)
        }
        return PcmBuffer(resL, resR, sr)
    }

    fun pitchShift(input: PcmBuffer, semitones: Float): PcmBuffer {
        if (abs(semitones) < 0.05f || input.frameCount < 4) return input
        val pitchFactor = 2.0.pow(semitones / 12.0).toFloat()
        // Resample changes both pitch & duration -> then WSOLA restores original duration
        val stretchedLen = (input.frameCount / pitchFactor).toInt().coerceAtLeast(2)
        val resL = FloatArray(stretchedLen)
        val resR = FloatArray(stretchedLen)
        for (i in 0 until stretchedLen) {
            val pos = i * pitchFactor
            val idx = pos.toInt().coerceIn(0, input.frameCount - 2)
            val frac = pos - idx
            resL[i] = input.left[idx] * (1f - frac) + input.left[idx + 1] * frac
            resR[i] = input.right[idx] * (1f - frac) + input.right[idx + 1] * frac
        }
        return timeStretchOverlapAdd(PcmBuffer(resL, resR, input.sampleRate), 1f / pitchFactor)
    }

    private fun findBestGlobalShiftMs(
        vocalOnsets: List<Long>,
        beatGrid: List<Long>,
        maxShiftMs: Long,
    ): Long {
        if (vocalOnsets.isEmpty() || beatGrid.isEmpty()) return 0L
        var bestShift = 0L
        var bestError = Double.MAX_VALUE
        var shift = -maxShiftMs
        while (shift <= maxShiftMs) {
            var errSum = 0.0
            for (v in vocalOnsets) {
                val shifted = v + shift
                val nearest = beatGrid.minByOrNull { abs(it - shifted) } ?: shifted
                errSum += abs(shifted - nearest).toDouble()
            }
            val avg = errSum / vocalOnsets.size
            if (avg < bestError) {
                bestError = avg
                bestShift = shift
            }
            shift += 5L
        }
        return bestShift
    }

    private fun measurePhraseOffsets(
        onsets: List<Long>,
        beatGrid: List<Long>,
    ): List<AlignmentPhraseResult> {
        if (onsets.isEmpty() || beatGrid.isEmpty()) return emptyList()
        return onsets.mapIndexed { idx, onset ->
            val nearest = beatGrid.minByOrNull { abs(it - onset) } ?: onset
            val diff = (onset - nearest).toFloat()
            val conf = (1f - abs(diff) / 350f).coerceIn(0.25f, 0.99f)
            AlignmentPhraseResult(
                phraseIndex = idx + 1,
                originalStartMs = onset,
                nearestBeatMs = nearest,
                offsetBeforeMs = diff,
                offsetAfterMs = diff,
                confidence = conf,
            )
        }
    }

    /**
     * Real self-evaluation benchmark executed in Model Lab.
     * Synthesizes beat + shifted vocal guide pairs and measures genuine alignment reduction.
     */
    fun runSelfBenchmark(): Pair<Float, Float> {
        val tempDir = kotlin.io.path.createTempDirectory("goat_bench").toFile()
        try {
            val beat = StudioDemoGenerator.generateInstrumentalBeat(bpm = 120f, key = "A", scale = "Minor", bars = 4)
            val vocal = StudioDemoGenerator.generateMisalignedVocalGuide(
                targetBeatBpm = 120f,
                key = "A",
                scale = "Minor",
                deliberateShiftMs = 140L,
                deliberateTempoDriftRatio = 0.95f,
            )
            val out = alignVocalToBeat(
                beatPcm = beat,
                vocalPcm = vocal,
                originalClipId = -1L,
                outputFile = File(tempDir, "bench_out.wav"),
            )
            return out.report.avgErrorBeforeMs to out.report.avgErrorAfterMs
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
