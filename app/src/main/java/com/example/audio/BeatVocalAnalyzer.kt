package com.example.audio

import com.example.domain.AudioAnalysisReport
import com.example.domain.SongSection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Genuine on-device DSP music intelligence engine:
 * - RMS / Peak dBFS & dynamic range metering
 * - Adaptive onset detection (energy flux)
 * - Autocorrelation BPM tempo estimation + beat grid synthesis
 * - Goertzel chromagram + Krumhansl-Schmuckler major/minor key detection
 * - Energy-based song section segmentation (Intro/Verse/Chorus/Bridge/Outro)
 * - Autocorrelation vocal F0 pitch tracking
 */
object BeatVocalAnalyzer {

    private val PITCH_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    // Krumhansl-Schmuckler key profiles
    private val MAJOR_PROFILE = doubleArrayOf(6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88)
    private val MINOR_PROFILE = doubleArrayOf(6.33, 2.68, 3.52, 5.38, 2.60, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17)

    fun analyze(pcm: PcmBuffer, isVocal: Boolean = false): AudioAnalysisReport {
        val mono = pcm.toMono()
        val sr = pcm.sampleRate
        val durationMs = pcm.durationMs

        // 1. Amplitude stats
        var peak = 0f
        var sumSq = 0.0
        for (s in mono) {
            val a = abs(s)
            if (a > peak) peak = a
            sumSq += (s * s).toDouble()
        }
        val rms = sqrt(sumSq / max(1, mono.size)).toFloat()
        val peakDb = toDbfs(peak)
        val rmsDb = toDbfs(rms)
        val dynamicRangeDb = (peakDb - rmsDb).coerceAtLeast(0f)

        // 2. Energy envelope (10ms hop, 25ms window)
        val hop = max(64, sr / 100)
        val win = max(hop * 2, sr / 40)
        val envFrames = max(1, (mono.size - win) / hop)
        val energy = FloatArray(envFrames)
        for (f in 0 until envFrames) {
            val start = f * hop
            var e = 0.0
            for (i in 0 until win) {
                val s = mono[start + i]
                e += s * s
            }
            energy[f] = sqrt(e / win).toFloat()
        }

        // 3. Onset novelty curve (positive half-wave energy flux)
        val flux = FloatArray(envFrames)
        for (f in 1 until envFrames) {
            flux[f] = max(0f, energy[f] - energy[f - 1])
        }
        val onsetTimesMs = detectOnsets(flux, hop, sr, isVocal)

        // 4. Autocorrelation BPM detection (64..182 BPM)
        val (bpm, bpmConf) = estimateBpm(flux, hop, sr)

        // 5. Beat grid anchored to strongest initial onset phase
        val beatGridMs = buildBeatGrid(bpm, durationMs, onsetTimesMs)

        // 6. Musical Key & Scale detection (Goertzel chroma)
        val (key, scale, keyConf) = detectKey(mono, sr)

        // 7. Song section segmentation
        val sections = segmentSections(energy, onsetTimesMs, durationMs)

        // 8. Pitch contour (sampled sparsely for vocal inspection)
        val pitchContour = if (isVocal) estimatePitchContour(mono, sr, 24) else emptyList()

        // 9. Waveform peaks
        val peaks = WavCodec.buildWaveformPeaks(mono, 180)

        return AudioAnalysisReport(
            bpm = bpm,
            bpmConfidence = bpmConf,
            musicalKey = key,
            scale = scale,
            keyConfidence = keyConf,
            timeSignature = "4/4",
            durationMs = durationMs,
            peakDb = peakDb,
            rmsDb = rmsDb,
            dynamicRangeDb = dynamicRangeDb,
            sampleRate = sr,
            channels = 2,
            onsetTimesMs = onsetTimesMs,
            beatGridMs = beatGridMs,
            sections = sections,
            pitchContourHz = pitchContour,
            waveformPeaks = peaks,
        )
    }

    private fun detectOnsets(flux: FloatArray, hop: Int, sr: Int, isVocal: Boolean): List<Long> {
        if (flux.size < 4) return emptyList()
        val mean = flux.average().toFloat()
        var variance = 0f
        for (v in flux) {
            val d = v - mean
            variance += d * d
        }
        val std = sqrt(variance / flux.size)
        val threshold = mean + std * (if (isVocal) 1.05f else 1.25f)
        val minGapFrames = if (isVocal) 12 else 14 // ~120–140ms minimum spacing
        val onsets = mutableListOf<Long>()
        var lastFrame = -minGapFrames
        for (i in 1 until flux.size - 1) {
            val isLocalMax = flux[i] >= flux[i - 1] && flux[i] >= flux[i + 1]
            if (isLocalMax && flux[i] > threshold && (i - lastFrame) >= minGapFrames) {
                val ms = (i.toLong() * hop * 1000L) / sr
                onsets.add(ms)
                lastFrame = i
            }
        }
        return onsets
    }

    private fun estimateBpm(flux: FloatArray, hop: Int, sr: Int): Pair<Float, Float> {
        val framesPerSec = sr.toDouble() / hop.toDouble()
        val minLag = (framesPerSec * 60.0 / 182.0).roundToInt().coerceAtLeast(1)
        val maxLag = (framesPerSec * 60.0 / 64.0).roundToInt().coerceAtMost(flux.size / 2)
        if (maxLag <= minLag) return 120f to 0.1f

        val mean = flux.average()
        val centered = DoubleArray(flux.size) { flux[it] - mean }
        val scores = DoubleArray(maxLag - minLag + 1)
        var bestScore = -1.0
        var bestLag = minLag
        var sumScore = 0.0

        for (lag in minLag..maxLag) {
            var corr = 0.0
            val count = centered.size - lag
            for (i in 0 until count) {
                corr += centered[i] * centered[i + lag]
            }
            val norm = corr / max(1, count)
            // Slight perceptual preference around 90–140 BPM to reduce octave ambiguity
            val candBpm = 60.0 * framesPerSec / lag
            val prior = 1.0 - 0.12 * abs(candBpm - 118.0) / 70.0
            val weighted = norm * prior
            scores[lag - minLag] = weighted
            sumScore += max(0.0, weighted)
            if (weighted > bestScore) {
                bestScore = weighted
                bestLag = lag
            }
        }

        val rawBpm = (60.0 * framesPerSec / bestLag).toFloat()
        val roundedBpm = ((rawBpm * 2f).roundToInt() / 2f).coerceIn(60f, 185f)
        val avgPositive = sumScore / max(1, scores.size)
        val conf = if (avgPositive > 1e-6) {
            ((bestScore / (avgPositive * 2.8)).coerceIn(0.25, 0.99)).toFloat()
        } else 0.2f
        return roundedBpm to conf
    }

    private fun buildBeatGrid(bpm: Float, durationMs: Long, onsets: List<Long>): List<Long> {
        if (durationMs <= 0 || bpm <= 0f) return emptyList()
        val periodMs = 60_000.0 / bpm.toDouble()
        // Pick optimal phase offset aligning grid to maximum onsets
        var bestPhase = 0.0
        if (onsets.isNotEmpty()) {
            var bestScore = -1.0
            val steps = 24
            for (s in 0 until steps) {
                val phase = (s.toDouble() / steps) * periodMs
                var score = 0.0
                for (o in onsets) {
                    val mod = ((o - phase) % periodMs + periodMs) % periodMs
                    val dist = min(mod, periodMs - mod)
                    if (dist < 45.0) score += (45.0 - dist)
                }
                if (score > bestScore) {
                    bestScore = score
                    bestPhase = phase
                }
            }
        }
        val grid = mutableListOf<Long>()
        var t = bestPhase
        while (t < durationMs.toDouble()) {
            grid.add(t.toLong())
            t += periodMs
        }
        return grid
    }

    private fun detectKey(mono: FloatArray, sr: Int): Triple<String, String, Float> {
        if (mono.size < sr / 2) return Triple("A", "Minor", 0.2f)
        // Analyze up to 16 seconds evenly across the clip for speed & balance
        val maxSamples = min(mono.size, sr * 16)
        val step = max(1, mono.size / maxSamples)
        val sampled = FloatArray(maxSamples) { mono[min(mono.lastIndex, it * step)] }
        val effSr = sr.toDouble() / step.toDouble()

        val chroma = DoubleArray(12)
        // Sum Goertzel energy across octaves 2..5 (MIDI 36..83)
        for (midi in 36..83) {
            val freq = 440.0 * 2.0.pow((midi - 69) / 12.0)
            if (freq >= effSr * 0.45) continue
            val mag = goertzelPower(sampled, effSr, freq)
            chroma[midi % 12] += mag
        }

        val maxChroma = chroma.maxOrNull()?.coerceAtLeast(1e-9) ?: 1.0
        for (i in 0 until 12) chroma[i] /= maxChroma

        var bestKey = 0
        var bestScale = "Major"
        var bestCorr = -999.0
        var secondCorr = -999.0

        for (root in 0 until 12) {
            val majCorr = pearsonRotate(chroma, MAJOR_PROFILE, root)
            if (majCorr > bestCorr) {
                secondCorr = bestCorr
                bestCorr = majCorr
                bestKey = root
                bestScale = "Major"
            } else if (majCorr > secondCorr) {
                secondCorr = majCorr
            }

            val minCorr = pearsonRotate(chroma, MINOR_PROFILE, root)
            if (minCorr > bestCorr) {
                secondCorr = bestCorr
                bestCorr = minCorr
                bestKey = root
                bestScale = "Minor"
            } else if (minCorr > secondCorr) {
                secondCorr = minCorr
            }
        }

        val confidence = ((bestCorr - secondCorr) * 2.5 + 0.55).coerceIn(0.25, 0.98).toFloat()
        return Triple(PITCH_NAMES[bestKey], bestScale, confidence)
    }

    private fun goertzelPower(samples: FloatArray, sr: Double, targetFreq: Double): Double {
        val n = samples.size
        val omega = 2.0 * PI * targetFreq / sr
        val coeff = 2.0 * cos(omega)
        var s1 = 0.0
        var s2 = 0.0
        for (i in 0 until n) {
            val s0 = samples[i] + coeff * s1 - s2
            s2 = s1
            s1 = s0
        }
        return max(0.0, s1 * s1 + s2 * s2 - coeff * s1 * s2)
    }

    private fun pearsonRotate(chroma: DoubleArray, profile: DoubleArray, shift: Int): Double {
        var meanC = 0.0
        var meanP = 0.0
        for (i in 0 until 12) {
            meanC += chroma[(i + shift) % 12]
            meanP += profile[i]
        }
        meanC /= 12.0
        meanP /= 12.0
        var num = 0.0
        var denC = 0.0
        var denP = 0.0
        for (i in 0 until 12) {
            val dc = chroma[(i + shift) % 12] - meanC
            val dp = profile[i] - meanP
            num += dc * dp
            denC += dc * dc
            denP += dp * dp
        }
        val denom = sqrt(denC * denP)
        return if (denom > 1e-9) num / denom else 0.0
    }

    private fun segmentSections(energy: FloatArray, onsets: List<Long>, durationMs: Long): List<SongSection> {
        if (durationMs <= 4000L) {
            return listOf(SongSection("Full Loop", 0L, durationMs, toDbfs(energy.average().toFloat()), onsets.size / max(1f, durationMs / 1000f)))
        }
        val count = when {
            durationMs < 20_000L -> 3
            durationMs < 60_000L -> 4
            else -> 5
        }
        val segLenMs = durationMs / count
        val segEnergies = FloatArray(count)
        for (s in 0 until count) {
            val fStart = (s * energy.size) / count
            val fEnd = (((s + 1) * energy.size) / count).coerceAtLeast(fStart + 1)
            var sum = 0f
            for (f in fStart until min(energy.size, fEnd)) sum += energy[f]
            segEnergies[s] = sum / max(1, fEnd - fStart)
        }
        val peakIdx = segEnergies.indices.maxByOrNull { segEnergies[it] } ?: (count / 2)
        return (0 until count).map { idx ->
            val start = idx * segLenMs
            val end = if (idx == count - 1) durationMs else (idx + 1) * segLenMs
            val density = onsets.count { it in start..end } / max(1f, (end - start) / 1000f)
            val label = when {
                idx == 0 -> "Intro"
                idx == count - 1 -> "Outro"
                idx == peakIdx -> "Chorus"
                idx < peakIdx -> "Verse"
                else -> "Bridge"
            }
            SongSection(
                label = label,
                startMs = start,
                endMs = end,
                energyDb = toDbfs(segEnergies[idx]),
                onsetDensity = density,
            )
        }
    }

    private fun estimatePitchContour(mono: FloatArray, sr: Int, points: Int): List<Float> {
        if (mono.size < 2048) return emptyList()
        val win = 2048
        val minLag = sr / 650 // ~650 Hz
        val maxLag = sr / 85  // ~85 Hz
        val out = ArrayList<Float>(points)
        for (p in 0 until points) {
            val start = (p.toLong() * (mono.size - win) / max(1, points - 1)).toInt()
            var energy = 0f
            for (i in 0 until win) energy += mono[start + i] * mono[start + i]
            if (energy / win < 0.0005f) {
                out.add(0f)
                continue
            }
            var bestCorr = 0f
            var bestLag = minLag
            for (lag in minLag..min(maxLag, win / 2)) {
                var corr = 0f
                for (i in 0 until win / 2) {
                    corr += mono[start + i] * mono[start + i + lag]
                }
                if (corr > bestCorr) {
                    bestCorr = corr
                    bestLag = lag
                }
            }
            out.add(if (bestCorr > 0f) sr.toFloat() / bestLag else 0f)
        }
        return out
    }

    fun toDbfs(linear: Float): Float {
        if (linear <= 1e-6f) return -96f
        return (20f * log10(linear.toDouble())).toFloat().coerceIn(-96f, 6f)
    }
}
