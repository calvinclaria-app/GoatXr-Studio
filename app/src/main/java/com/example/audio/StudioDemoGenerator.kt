package com.example.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates real, playable synthesized studio reference audio (beats & melodic vocal guides)
 * so users can immediately test BPM/Key detection, Vocal-Beat Alignment, Multitrack FX, and Export.
 * Always labeled transparently in the UI as synthesized reference tones.
 */
object StudioDemoGenerator {

    private val noteSemitones = mapOf(
        "C" to 0, "C#" to 1, "D" to 2, "D#" to 3, "E" to 4, "F" to 5,
        "F#" to 6, "G" to 7, "G#" to 8, "A" to 9, "A#" to 10, "B" to 11,
    )

    private fun freqForMidi(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    fun generateInstrumentalBeat(
        bpm: Float = 124f,
        key: String = "A",
        scale: String = "Minor",
        bars: Int = 8,
        sampleRate: Int = 44100,
    ): PcmBuffer {
        val beatSec = 60.0 / bpm
        val totalSec = beatSec * 4.0 * bars
        val totalFrames = (totalSec * sampleRate).toInt()
        val left = FloatArray(totalFrames)
        val right = FloatArray(totalFrames)

        val rootOffset = noteSemitones[key] ?: 9
        val scaleIntervals = if (scale.equals("Major", ignoreCase = true)) {
            intArrayOf(0, 2, 4, 5, 7, 9, 11)
        } else {
            intArrayOf(0, 2, 3, 5, 7, 8, 10)
        }
        val chordDegrees = intArrayOf(0, 5, 3, 4) // i - VI - iv - v (or I - vi - IV - V)
        val rng = Random(42)

        // 1. Lush pad progression (intro quieter, chorus fuller)
        for (bar in 0 until bars) {
            val barStartSec = bar * 4.0 * beatSec
            val barEndSec = (bar + 1) * 4.0 * beatSec
            val startIdx = (barStartSec * sampleRate).toInt()
            val endIdx = (barEndSec * sampleRate).toInt().coerceAtMost(totalFrames)
            val deg = chordDegrees[bar % chordDegrees.size]
            val midiRoot = 48 + rootOffset + scaleIntervals[deg % scaleIntervals.size]
            val midiThird = 48 + rootOffset + scaleIntervals[(deg + 2) % scaleIntervals.size] + (if (deg + 2 >= 7) 12 else 0)
            val midiFifth = 48 + rootOffset + scaleIntervals[(deg + 4) % scaleIntervals.size] + (if (deg + 4 >= 7) 12 else 0)

            val f1 = freqForMidi(midiRoot)
            val f2 = freqForMidi(midiThird)
            val f3 = freqForMidi(midiFifth)
            val barAmp = when {
                bar == 0 -> 0.14f
                bar in 4..6 -> 0.23f
                else -> 0.18f
            }
            for (i in startIdx until endIdx) {
                val t = (i - startIdx).toDouble() / sampleRate
                val env = (1.0 - exp(-t * 14.0)) * (1.0 - exp(-((barEndSec - barStartSec) - t).coerceAtLeast(0.0) * 10.0))
                val s1 = sin(2.0 * PI * f1 * t)
                val s2 = sin(2.0 * PI * f2 * t)
                val s3 = sin(2.0 * PI * f3 * t)
                val chorusL = sin(2.0 * PI * (f2 * 1.003) * t)
                val chorusR = sin(2.0 * PI * (f3 * 0.997) * t)
                left[i] += ((s1 * 0.45 + s2 * 0.28 + s3 * 0.18 + chorusL * 0.14) * env * barAmp).toFloat()
                right[i] += ((s1 * 0.45 + s2 * 0.18 + s3 * 0.28 + chorusR * 0.14) * env * barAmp).toFloat()
            }
        }

        // 2. Kick, snare, hi-hat, and 808 bass
        val totalBeats = bars * 4
        for (beat in 0 until totalBeats) {
            val beatTime = beat * beatSec
            val bar = beat / 4
            val posInBar = beat % 4
            val energy = if (bar == 0) 0.55f else if (bar in 4..6) 1.0f else 0.85f

            // Kick on 0, 2 (and syncopation on 2.5 in chorus bars)
            if (posInBar == 0 || posInBar == 2) {
                mixKick(left, right, (beatTime * sampleRate).toInt(), sampleRate, 0.72f * energy)
            }
            if (bar >= 2 && posInBar == 2) {
                mixKick(left, right, ((beatTime + beatSec * 0.75) * sampleRate).toInt(), sampleRate, 0.45f * energy)
            }

            // Crisp snare on 1 and 3
            if (posInBar == 1 || posInBar == 3) {
                mixSnare(left, right, (beatTime * sampleRate).toInt(), sampleRate, 0.42f * energy, rng)
            }

            // 8th-note hi-hats
            for (sub in 0..1) {
                val hatTime = beatTime + sub * (beatSec * 0.5)
                mixHat(left, right, (hatTime * sampleRate).toInt(), sampleRate, (if (sub == 0) 0.16f else 0.10f) * energy, rng)
            }

            // Warm 808 bass on beat 0 of every bar
            if (posInBar == 0) {
                val deg = chordDegrees[bar % chordDegrees.size]
                val bassMidi = 36 + rootOffset + scaleIntervals[deg % scaleIntervals.size]
                mixBass(left, right, (beatTime * sampleRate).toInt(), (beatSec * 2.5 * sampleRate).toInt(), sampleRate, freqForMidi(bassMidi), 0.36f * energy)
            }
        }

        // Normalize safely to -1 dBFS
        var peak = 0.001f
        for (i in 0 until totalFrames) {
            peak = maxOf(peak, abs(left[i]), abs(right[i]))
        }
        val norm = 0.88f / peak
        for (i in 0 until totalFrames) {
            left[i] *= norm
            right[i] *= norm
        }
        return PcmBuffer(left, right, sampleRate)
    }

    /**
     * Generates a melodic vocal-guide synth stem deliberately slightly off-tempo & shifted
     * so users can run Automatic Vocal-Beat Alignment and hear/measure real ms correction!
     */
    fun generateMisalignedVocalGuide(
        targetBeatBpm: Float = 124f,
        key: String = "A",
        scale: String = "Minor",
        deliberateShiftMs: Long = 165L,
        deliberateTempoDriftRatio: Float = 0.96f, // ~4% slower than beat
        sampleRate: Int = 44100,
    ): PcmBuffer {
        val vocalBpm = targetBeatBpm * deliberateTempoDriftRatio
        val beatSec = 60.0 / vocalBpm
        val rootOffset = noteSemitones[key] ?: 9
        val scaleIntervals = if (scale.equals("Major", ignoreCase = true)) {
            intArrayOf(0, 2, 4, 5, 7, 9, 11)
        } else {
            intArrayOf(0, 2, 3, 5, 7, 8, 10)
        }

        // Melodic phrase degrees & durations (in beats) — sings over bars 1..6
        val phrases = listOf(
            // (beatStart, durationBeats, scaleDegree, octaveBoost)
            Triple(4.0, 1.4, 0 to 12),
            Triple(5.5, 1.2, 2 to 12),
            Triple(7.0, 0.8, 3 to 12),
            Triple(8.0, 1.5, 4 to 12),
            Triple(10.0, 1.4, 3 to 12),
            Triple(11.5, 1.0, 2 to 12),
            Triple(12.75, 1.1, 0 to 12),
            Triple(16.0, 1.3, 4 to 12),
            Triple(17.5, 1.3, 5 to 12),
            Triple(19.0, 0.9, 6 to 12),
            Triple(20.0, 1.8, 0 to 24),
            Triple(22.0, 1.2, 5 to 12),
            Triple(24.0, 1.6, 4 to 12),
            Triple(26.0, 2.2, 2 to 12),
        )

        val totalFrames = ((beatSec * 30.0 + deliberateShiftMs / 1000.0) * sampleRate).toInt()
        val left = FloatArray(totalFrames)
        val right = FloatArray(totalFrames)
        val shiftSamples = (deliberateShiftMs * sampleRate / 1000L).toInt()

        for ((beatStart, durBeats, pitchInfo) in phrases) {
            val (degree, octBoost) = pitchInfo
            val midi = 48 + rootOffset + scaleIntervals[degree % scaleIntervals.size] + octBoost
            val f0 = freqForMidi(midi)
            val startIdx = (beatStart * beatSec * sampleRate).toInt() + shiftSamples
            val len = (durBeats * beatSec * sampleRate).toInt()
            for (i in 0 until len) {
                val idx = startIdx + i
                if (idx !in 0 until totalFrames) continue
                val t = i.toDouble() / sampleRate
                val dur = durBeats * beatSec
                // Formant-like melodic vocal contour with subtle vibrato & crisp attack transient
                val vib = 1.0 + 0.008 * sin(2.0 * PI * 5.2 * t)
                val attack = (1.0 - exp(-t * 48.0))
                val release = (1.0 - exp(-(dur - t).coerceAtLeast(0.0) * 20.0))
                val env = attack * release
                val f = f0 * vib
                val v = (sin(2.0 * PI * f * t) * 0.55 +
                    sin(2.0 * PI * f * 2.0 * t) * 0.25 +
                    sin(2.0 * PI * f * 3.0 * t) * 0.12 +
                    sin(2.0 * PI * f * 4.0 * t) * 0.05) * env * 0.62
                left[idx] += v.toFloat()
                right[idx] += v.toFloat()
            }
        }
        return PcmBuffer(left, right, sampleRate)
    }

    private fun mixKick(left: FloatArray, right: FloatArray, start: Int, sr: Int, gain: Float) {
        val len = (sr * 0.28).toInt()
        var phase = 0.0
        for (i in 0 until len) {
            val idx = start + i
            if (idx !in left.indices) break
            val t = i.toDouble() / sr
            val freq = 48.0 + 135.0 * exp(-t * 28.0)
            phase += 2.0 * PI * freq / sr
            val env = exp(-t * 11.5)
            val s = (sin(phase) * env * gain).toFloat()
            left[idx] += s
            right[idx] += s
        }
    }

    private fun mixSnare(left: FloatArray, right: FloatArray, start: Int, sr: Int, gain: Float, rng: Random) {
        val len = (sr * 0.18).toInt()
        for (i in 0 until len) {
            val idx = start + i
            if (idx !in left.indices) break
            val t = i.toDouble() / sr
            val body = sin(2.0 * PI * 195.0 * t) * exp(-t * 24.0)
            val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 18.0)
            val s = ((body * 0.45 + noise * 0.65) * gain).toFloat()
            left[idx] += s
            right[idx] += s * 0.96f
        }
    }

    private fun mixHat(left: FloatArray, right: FloatArray, start: Int, sr: Int, gain: Float, rng: Random) {
        val len = (sr * 0.055).toInt()
        var prev = 0.0
        for (i in 0 until len) {
            val idx = start + i
            if (idx !in left.indices) break
            val t = i.toDouble() / sr
            val n = rng.nextDouble() * 2.0 - 1.0
            val hp = n - prev * 0.85 // simple high-pass shimmer
            prev = n
            val s = (hp * exp(-t * 55.0) * gain).toFloat()
            left[idx] += s * 0.9f
            right[idx] += s
        }
    }

    private fun mixBass(left: FloatArray, right: FloatArray, start: Int, len: Int, sr: Int, freq: Double, gain: Float) {
        for (i in 0 until len) {
            val idx = start + i
            if (idx !in left.indices) break
            val t = i.toDouble() / sr
            val env = (1.0 - exp(-t * 45.0)) * exp(-t * 2.6)
            val s = ((sin(2.0 * PI * freq * t) * 0.85 + sin(2.0 * PI * freq * 2.0 * t) * 0.15) * env * gain).toFloat()
            left[idx] += s
            right[idx] += s
        }
    }
}
